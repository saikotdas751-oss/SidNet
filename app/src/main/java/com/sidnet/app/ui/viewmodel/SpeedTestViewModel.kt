package com.sidnet.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sidnet.app.AppContainer
import com.sidnet.app.data.feedback.Haptic
import com.sidnet.app.data.feedback.Sfx
import com.sidnet.app.data.network.SpeedServers
import com.sidnet.app.domain.model.SpeedTestRecord
import com.sidnet.app.domain.model.SpeedTestState
import com.sidnet.app.domain.model.TestPhase
import com.sidnet.app.domain.model.TestProfile
import com.sidnet.app.ui.util.transportLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Activity-scoped, so a running test keeps going while you switch tabs. */
class SpeedTestViewModel(private val c: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(SpeedTestState())
    val state: StateFlow<SpeedTestState> = _state.asStateFlow()

    val settings = c.settingsState
    val servers = SpeedServers.all

    val lastResult: StateFlow<SpeedTestRecord?> =
        c.historyRepository.latest.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        val s = c.settingsState.value
        val server = SpeedServers.byId(s.serverId) // null = Auto
        _state.value = SpeedTestState(phase = TestPhase.INITIALIZING, progress = 0.01f)
        job = viewModelScope.launch {
            c.feedback.tap(Sfx.START, Haptic.CLICK)
            var last = SpeedTestState()
            try {
                c.speedEngine.run(server, s.profile) { c.networkInfo.isConnected() }.collect {
                    last = it
                    _state.value = it
                }
            } catch (e: CancellationException) {
                _state.value = SpeedTestState(phase = TestPhase.CANCELLED)
                throw e
            }
            when (last.phase) {
                TestPhase.DONE -> onFinished(last)
                TestPhase.ERROR -> c.feedback.tap(Sfx.ERROR, Haptic.HEAVY)
                else -> Unit
            }
        }
    }

    fun cancel() {
        job?.cancel()
    }

    fun reset() {
        if (job?.isActive != true) _state.value = SpeedTestState()
    }

    fun selectServer(id: String) {
        viewModelScope.launch { c.settingsRepository.setServer(id) }
    }

    fun selectProfile(p: TestProfile) {
        viewModelScope.launch { c.settingsRepository.setProfile(p) }
    }

    fun dismissBanner() {
        _banner.value = null
    }

    private suspend fun onFinished(r: SpeedTestState) {
        val record = SpeedTestRecord(
            id = 0,
            timestamp = System.currentTimeMillis(),
            downloadMbps = r.downloadMbps ?: 0.0,
            uploadMbps = r.uploadMbps ?: 0.0,
            pingMs = r.pingMs ?: 0.0,
            jitterMs = r.jitterMs ?: 0.0,
            server = r.serverName ?: "Unknown",
            connectionType = transportLabel(c.networkInfo.snapshot().transport),
            downloadedBytes = r.downloadedBytes,
            uploadedBytes = r.uploadedBytes,
        )
        c.feedback.play(Sfx.COMPLETE)
        c.feedback.haptic(Haptic.HEAVY)
        val outcome = c.historyRepository.save(record)
        if (outcome.achievements.isNotEmpty()) {
            _banner.value = outcome.achievements.first()
            delay(900)
            c.feedback.play(Sfx.ACHIEVEMENT)
        }
    }
}
