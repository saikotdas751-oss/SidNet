package com.sidnet.app.ui.viewmodel

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sidnet.app.AppContainer
import com.sidnet.app.SidNetApp
import com.sidnet.app.ui.util.findActivity

class AppViewModelFactory(private val c: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        SpeedTestViewModel::class.java -> SpeedTestViewModel(c)
        NetworkViewModel::class.java -> NetworkViewModel(c)
        SignalViewModel::class.java -> SignalViewModel(c)
        PingViewModel::class.java -> PingViewModel(c)
        DnsViewModel::class.java -> DnsViewModel(c)
        StabilityViewModel::class.java -> StabilityViewModel(c)
        DiagnosticsViewModel::class.java -> DiagnosticsViewModel(c)
        IpInfoViewModel::class.java -> IpInfoViewModel(c)
        MonitorViewModel::class.java -> MonitorViewModel(c)
        UsageViewModel::class.java -> UsageViewModel(c)
        HistoryViewModel::class.java -> HistoryViewModel(c)
        LanScanViewModel::class.java -> LanScanViewModel(c)
        SettingsViewModel::class.java -> SettingsViewModel(c)
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    } as T
}

@Composable
fun rememberContainer(): AppContainer = (LocalContext.current.applicationContext as SidNetApp).container

/** A ViewModel that lives as long as the screen (destination) that uses it. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(): VM = viewModel(factory = AppViewModelFactory(rememberContainer()))

/** A ViewModel that lives as long as the whole activity (shared by all tabs). */
@Composable
inline fun <reified VM : ViewModel> appActivityViewModel(): VM {
    val owner: ComponentActivity = LocalContext.current.findActivity()
    return viewModel(viewModelStoreOwner = owner, factory = AppViewModelFactory(rememberContainer()))
}
