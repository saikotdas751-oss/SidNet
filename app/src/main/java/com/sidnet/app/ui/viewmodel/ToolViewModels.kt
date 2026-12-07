package com.sidnet.app.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sidnet.app.AppContainer
import com.sidnet.app.data.settings.AppSettings
import com.sidnet.app.data.settings.ThemeMode
import com.sidnet.app.domain.model.DiagStep
import com.sidnet.app.domain.model.DnsLookup
import com.sidnet.app.domain.model.IpInfo
import com.sidnet.app.domain.model.LanScanProgress
import com.sidnet.app.domain.model.NetworkSnapshot
import com.sidnet.app.domain.model.PingStats
import com.sidnet.app.domain.model.PingUpdate
import com.sidnet.app.domain.model.ScanEntry
import com.sidnet.app.domain.model.SpeedTestRecord
import com.sidnet.app.domain.model.StabilityState
import com.sidnet.app.domain.model.TestProfile
import com.sidnet.app.domain.model.UsagePeriod
import com.sidnet.app.domain.model.UsageReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Activity-scoped: one shared, battery-friendly connection observer for Home, WiFi and Tools. */
class NetworkViewModel(private val c: AppContainer) : ViewModel() {
    val snapshot: StateFlow<NetworkSnapshot> = merge(
        c.networkInfo.observe(),
        flow {
            while (true) {
                delay(3000)
                emit(c.networkInfo.snapshot())
            }
        }
    ).flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), c.networkInfo.snapshot())
}

class SignalViewModel(private val c: AppContainer) : ViewModel() {
    private val _rssi = MutableStateFlow<List<Int>>(emptyList())
    val rssi: StateFlow<List<Int>> = _rssi.asStateFlow()
    private val _scan = MutableStateFlow<List<ScanEntry>>(emptyList())
    val scan: StateFlow<List<ScanEntry>> = _scan.asStateFlow()
    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    suspend fun tick() {
        val v = withContext(Dispatchers.Default) { c.networkInfo.snapshot().wifi?.rssi }
        if (v != null) _rssi.update { (it + v).takeLast(60) }
    }

    fun refreshScan() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            withContext(Dispatchers.IO) { c.networkInfo.requestScan() }
            delay(2500)
            _scan.value = withContext(Dispatchers.IO) { c.networkInfo.scanResults() }
            _scanning.value = false
        }
    }

    fun loadCached() {
        viewModelScope.launch { _scan.value = withContext(Dispatchers.IO) { c.networkInfo.scanResults() } }
    }
}

data class PingUi(
    val running: Boolean = false,
    val updates: List<PingUpdate> = emptyList(),
    val stats: PingStats? = null,
    val method: String? = null,
    val error: String? = null,
)

class PingViewModel(private val c: AppContainer) : ViewModel() {
    private val _ui = MutableStateFlow(PingUi())
    val ui: StateFlow<PingUi> = _ui.asStateFlow()
    private var job: Job? = null

    fun start(host: String, count: Int) {
        if (host.isBlank() || job?.isActive == true) return
        _ui.value = PingUi(running = true)
        job = viewModelScope.launch {
            try {
                c.pingTool.ping(host, count).collect { u ->
                    val list = _ui.value.updates + u
                    _ui.value = PingUi(running = true, updates = list, stats = statsOf(list), method = u.method)
                }
                _ui.update { it.copy(running = false) }
            } catch (e: CancellationException) {
                _ui.update { it.copy(running = false) }
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(running = false, error = e.message ?: "Ping failed") }
            }
        }
    }

    fun stop() {
        job?.cancel()
    }

    private fun statsOf(list: List<PingUpdate>): PingStats? {
        val ok = list.mapNotNull { it.rttMs }
        if (ok.isEmpty()) return PingStats(list.size, 0, 0.0, 0.0, 0.0, 0.0)
        val jitter = if (ok.size > 1) ok.zipWithNext { a, b -> abs(a - b) }.average() else 0.0
        return PingStats(list.size, ok.size, ok.min(), ok.average(), ok.max(), jitter)
    }
}

class DnsViewModel(private val c: AppContainer) : ViewModel() {
    private val _results = MutableStateFlow<List<DnsLookup>>(emptyList())
    val results: StateFlow<List<DnsLookup>> = _results.asStateFlow()
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    fun run(custom: String) {
        if (_running.value) return
        val hosts = buildList {
            if (custom.isNotBlank()) add(custom.trim())
            addAll(listOf("google.com", "cloudflare.com", "wikipedia.org", "github.com"))
        }.distinct()
        viewModelScope.launch {
            _running.value = true
            _results.value = emptyList()
            for (h in hosts) _results.update { it + c.dnsTool.lookup(h) }
            _running.value = false
        }
    }
}

class StabilityViewModel(private val c: AppContainer) : ViewModel() {
    private val _ui = MutableStateFlow(StabilityState())
    val ui: StateFlow<StabilityState> = _ui.asStateFlow()
    private var job: Job? = null

    fun start(seconds: Int) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            try {
                c.stabilityTool.run(seconds).collect { _ui.value = it }
            } catch (e: CancellationException) {
                _ui.update { it.copy(running = false) }
                throw e
            }
        }
    }

    fun stop() {
        job?.cancel()
    }
}

class DiagnosticsViewModel(private val c: AppContainer) : ViewModel() {
    private val _steps = MutableStateFlow<List<DiagStep>>(emptyList())
    val steps: StateFlow<List<DiagStep>> = _steps.asStateFlow()
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()
    private var job: Job? = null

    fun run() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _running.value = true
            try {
                c.diagnosticsTool.run { c.networkInfo.snapshot() }.collect { _steps.value = it }
            } finally {
                _running.value = false
            }
        }
    }
}

class IpInfoViewModel(private val c: AppContainer) : ViewModel() {
    private val _info = MutableStateFlow<IpInfo?>(null)
    val info: StateFlow<IpInfo?> = _info.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    fun fetch() {
        if (_loading.value) return
        viewModelScope.launch {
            _loading.value = true
            _info.value = c.ipInfoTool.fetch()
            _loading.value = false
        }
    }
}

data class MonitorUi(
    val running: Boolean = false,
    val supported: Boolean = true,
    val rx: List<Float> = emptyList(),
    val tx: List<Float> = emptyList(),
    val rxNow: Double = 0.0,
    val txNow: Double = 0.0,
    val rxPeak: Double = 0.0,
    val txPeak: Double = 0.0,
    val sessionRx: Long = 0L,
    val sessionTx: Long = 0L,
    val rssi: Int? = null,
    val linkMbps: Int? = null,
)

class MonitorViewModel(private val c: AppContainer) : ViewModel() {
    private val _ui = MutableStateFlow(MonitorUi(supported = c.trafficReader.supported()))
    val ui: StateFlow<MonitorUi> = _ui.asStateFlow()
    private var lastRx = -1L
    private var lastTx = -1L
    private var lastT = 0L
    private var startRx = 0L
    private var startTx = 0L

    fun toggle() {
        val running = !_ui.value.running
        lastRx = -1L
        _ui.value = if (running) MonitorUi(running = true, supported = _ui.value.supported) else _ui.value.copy(running = false)
    }

    /** Called once per second by the screen, only while it is visible. */
    suspend fun tick() {
        if (!_ui.value.running) return
        val (rx, tx, wifi) = withContext(Dispatchers.Default) {
            val t = c.trafficReader.totals()
            Triple(t.first, t.second, c.networkInfo.snapshot().wifi)
        }
        val now = SystemClock.elapsedRealtime()
        if (rx < 0 || tx < 0) return
        if (lastRx < 0) {
            lastRx = rx; lastTx = tx; lastT = now; startRx = rx; startTx = tx
            return
        }
        val dt = ((now - lastT) / 1000.0).coerceAtLeast(0.2)
        val rxMbps = ((rx - lastRx).coerceAtLeast(0) * 8.0 / dt / 1e6)
        val txMbps = ((tx - lastTx).coerceAtLeast(0) * 8.0 / dt / 1e6)
        lastRx = rx; lastTx = tx; lastT = now
        _ui.update {
            it.copy(
                rx = (it.rx + rxMbps.toFloat()).takeLast(60),
                tx = (it.tx + txMbps.toFloat()).takeLast(60),
                rxNow = rxMbps, txNow = txMbps,
                rxPeak = maxOf(it.rxPeak, rxMbps), txPeak = maxOf(it.txPeak, txMbps),
                sessionRx = rx - startRx, sessionTx = tx - startTx,
                rssi = wifi?.rssi, linkMbps = wifi?.linkSpeedMbps,
            )
        }
    }
}

class UsageViewModel(private val c: AppContainer) : ViewModel() {
    private val _period = MutableStateFlow(UsagePeriod.WEEK)
    val period: StateFlow<UsagePeriod> = _period.asStateFlow()
    private val _report = MutableStateFlow<UsageReport?>(null)
    val report: StateFlow<UsageReport?> = _report.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    fun hasAccess(): Boolean = c.dataUsage.hasAccess()
    fun settingsIntent() = c.dataUsage.accessSettingsIntent()

    fun select(p: UsagePeriod) {
        _period.value = p
        load()
    }

    fun load() {
        viewModelScope.launch {
            _loading.value = true
            _report.value = c.dataUsage.report(_period.value)
            _loading.value = false
        }
    }
}

class HistoryViewModel(private val c: AppContainer) : ViewModel() {
    val records: StateFlow<List<SpeedTestRecord>> =
        c.historyRepository.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observe(id: Long): Flow<SpeedTestRecord?> = c.historyRepository.observe(id)
    fun delete(id: Long) { viewModelScope.launch { c.historyRepository.delete(id) } }
    fun clearAll() { viewModelScope.launch { c.historyRepository.clear() } }
}

class LanScanViewModel(private val c: AppContainer) : ViewModel() {
    private val _progress = MutableStateFlow<LanScanProgress?>(null)
    val progress: StateFlow<LanScanProgress?> = _progress.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        _error.value = null
        job = viewModelScope.launch {
            _scanning.value = true
            try {
                c.lanScanner.scan(c.networkInfo.snapshot()).flowOn(Dispatchers.IO).collect { _progress.value = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: "Scan failed"
            } finally {
                _scanning.value = false
            }
        }
    }

    fun stop() {
        job?.cancel()
    }
}

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings> = c.settingsState
    private val repo = c.settingsRepository

    fun setTheme(v: ThemeMode) { viewModelScope.launch { repo.setTheme(v) } }
    fun setSoundMaster(v: Boolean) { viewModelScope.launch { repo.setSoundMaster(v) } }
    fun setSoundUi(v: Boolean) { viewModelScope.launch { repo.setSoundUi(v) } }
    fun setSoundEvents(v: Boolean) { viewModelScope.launch { repo.setSoundEvents(v) } }
    fun setVolume(v: Float) { viewModelScope.launch { repo.setVolume(v) } }
    fun setHaptics(v: Boolean) { viewModelScope.launch { repo.setHaptics(v) } }
    fun setReducedMotion(v: Boolean) { viewModelScope.launch { repo.setReducedMotion(v) } }
    fun setParticles(v: Boolean) { viewModelScope.launch { repo.setParticles(v) } }
    fun setProfile(p: TestProfile) { viewModelScope.launch { repo.setProfile(p) } }
    fun setOnboardingDone() { viewModelScope.launch { repo.setOnboardingDone(true) } }
    fun clearHistory() { viewModelScope.launch { c.historyRepository.clear() } }
}
