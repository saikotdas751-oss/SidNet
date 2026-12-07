package com.sidnet.app

import android.app.Application
import androidx.room.Room
import com.sidnet.app.data.HistoryRepository
import com.sidnet.app.data.feedback.FeedbackManager
import com.sidnet.app.data.local.AppDatabase
import com.sidnet.app.data.network.DataUsageProvider
import com.sidnet.app.data.network.DiagnosticsTool
import com.sidnet.app.data.network.DnsTool
import com.sidnet.app.data.network.IpInfoTool
import com.sidnet.app.data.network.LanScanner
import com.sidnet.app.data.network.LatencyProbe
import com.sidnet.app.data.network.NetworkInfoProvider
import com.sidnet.app.data.network.PingTool
import com.sidnet.app.data.network.SpeedTestEngine
import com.sidnet.app.data.network.StabilityTool
import com.sidnet.app.data.network.TrafficReader
import com.sidnet.app.data.settings.AppSettings
import com.sidnet.app.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import okhttp3.OkHttpClient

/** Simple manual dependency container (no DI framework needed). Everything is created lazily. */
class AppContainer(val app: Application) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", "SidNet/1.0 (Android)").build())
            }
            .build()
    }

    val settingsRepository by lazy { SettingsRepository(app) }
    val settingsState: StateFlow<AppSettings> by lazy {
        settingsRepository.settings.stateIn(appScope, SharingStarted.Eagerly, AppSettings())
    }

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(app, AppDatabase::class.java, "sidnet.db").fallbackToDestructiveMigration().build()
    }
    val historyRepository by lazy { HistoryRepository(database.speedTestDao()) }

    val feedback by lazy { FeedbackManager(app, settingsState) }
    val networkInfo by lazy { NetworkInfoProvider(app) }
    val speedEngine by lazy { SpeedTestEngine(okHttp) }

    val pingTool by lazy { PingTool() }
    val dnsTool by lazy { DnsTool() }
    val ipInfoTool by lazy { IpInfoTool(okHttp) }
    private val latencyProbe by lazy { LatencyProbe(okHttp) }
    val stabilityTool by lazy { StabilityTool(latencyProbe) }
    val diagnosticsTool by lazy { DiagnosticsTool(pingTool, dnsTool, latencyProbe) }
    val lanScanner by lazy { LanScanner() }
    val dataUsage by lazy { DataUsageProvider(app) }
    val trafficReader by lazy { TrafficReader() }
}

class SidNetApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.settingsState // start loading settings right away
    }
}
