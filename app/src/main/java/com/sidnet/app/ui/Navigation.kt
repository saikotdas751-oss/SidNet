package com.sidnet.app.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sidnet.app.R
import com.sidnet.app.data.feedback.Sfx
import com.sidnet.app.domain.model.Transport
import com.sidnet.app.ui.components.AmbientBackground
import com.sidnet.app.ui.components.neonGlow
import com.sidnet.app.ui.components.pressable
import com.sidnet.app.ui.screens.DataUsageScreen
import com.sidnet.app.ui.screens.DiagnosticsScreen
import com.sidnet.app.ui.screens.DnsScreen
import com.sidnet.app.ui.screens.HistoryDetailScreen
import com.sidnet.app.ui.screens.HistoryScreen
import com.sidnet.app.ui.screens.HomeScreen
import com.sidnet.app.ui.screens.IpInfoScreen
import com.sidnet.app.ui.screens.LanScanScreen
import com.sidnet.app.ui.screens.MonitorScreen
import com.sidnet.app.ui.screens.NetworkInfoScreen
import com.sidnet.app.ui.screens.PingScreen
import com.sidnet.app.ui.screens.SettingsScreen
import com.sidnet.app.ui.screens.SignalAnalyzerScreen
import com.sidnet.app.ui.screens.SpeedTestScreen
import com.sidnet.app.ui.screens.StabilityScreen
import com.sidnet.app.ui.screens.ToolsScreen
import com.sidnet.app.ui.screens.WifiManagerScreen
import com.sidnet.app.ui.theme.LocalFeedback
import com.sidnet.app.ui.theme.LocalMotion
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.ui.viewmodel.NetworkViewModel
import com.sidnet.app.ui.viewmodel.SpeedTestViewModel
import com.sidnet.app.ui.viewmodel.appActivityViewModel

object Routes {
    const val HOME = "home"
    const val SPEED = "speed"
    const val WIFI = "wifi"
    const val TOOLS = "tools"
    const val SETTINGS = "settings"

    const val NETINFO = "tool/netinfo"
    const val SIGNAL = "tool/signal"
    const val PING = "tool/ping"
    const val DNS = "tool/dns"
    const val STABILITY = "tool/stability"
    const val DIAG = "tool/diagnostics"
    const val IPINFO = "tool/ip"
    const val MONITOR = "tool/monitor"
    const val USAGE = "tool/usage"
    const val HISTORY = "tool/history"
    const val LAN = "tool/lan"
    const val DETAIL = "tool/history/{id}"
    fun detail(id: Long) = "tool/history/$id"
}

private fun NavController.goTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { inclusive = false }
        launchSingleTop = true
    }
}

private fun NavController.push(route: String) {
    navigate(route) { launchSingleTop = true }
}

@Composable
fun MainApp() {
    val nav = rememberNavController()
    val speedVm: SpeedTestViewModel = appActivityViewModel()
    val netVm: NetworkViewModel = appActivityViewModel()
    val feedback = LocalFeedback.current
    val reduced = LocalMotion.current.reduced

    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val tab = when {
        route == null -> Routes.HOME
        route.startsWith("tool/") -> Routes.TOOLS
        else -> route
    }

    // WiFi connection sound: only when WiFi comes back while the app is open.
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    val onWifi = net.connected && net.transport == Transport.WIFI
    var wasOnWifi by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(onWifi) {
        if (wasOnWifi == false && onWifi) feedback?.play(Sfx.WIFI)
        wasOnWifi = onWifi
    }

    Box(Modifier.fillMaxSize()) {
        AmbientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                SidBottomBar(current = tab) { dest ->
                    if (dest != tab || route?.startsWith("tool/") == true) nav.goTab(dest)
                }
            },
        ) { inner ->
            NavHost(
                navController = nav,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(inner),
                enterTransition = {
                    when {
                        reduced -> EnterTransition.None
                        targetState.destination.route?.startsWith("tool/") == true ->
                            slideInHorizontally(tween(300)) { it / 5 } + fadeIn(tween(300))
                        else -> fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.97f)
                    }
                },
                exitTransition = { if (reduced) ExitTransition.None else fadeOut(tween(160)) },
                popEnterTransition = { if (reduced) EnterTransition.None else fadeIn(tween(260)) },
                popExitTransition = {
                    if (reduced) ExitTransition.None else slideOutHorizontally(tween(260)) { it / 5 } + fadeOut(tween(200))
                },
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        speedVm = speedVm,
                        netVm = netVm,
                        onStartTest = {
                            nav.goTab(Routes.SPEED)
                            speedVm.start()
                        },
                        onOpenTab = { nav.goTab(it) },
                        onOpen = { nav.push(it) },
                    )
                }
                composable(Routes.SPEED) { SpeedTestScreen(speedVm, netVm, onOpenHistory = { nav.push(Routes.HISTORY) }) }
                composable(Routes.WIFI) { WifiManagerScreen(netVm) }
                composable(Routes.TOOLS) { ToolsScreen(onOpen = { nav.push(it) }) }
                composable(Routes.SETTINGS) { SettingsScreen() }

                composable(Routes.NETINFO) { NetworkInfoScreen(netVm, onBack = { nav.popBackStack() }) }
                composable(Routes.SIGNAL) { SignalAnalyzerScreen(netVm, onBack = { nav.popBackStack() }) }
                composable(Routes.PING) { PingScreen(netVm, onBack = { nav.popBackStack() }) }
                composable(Routes.DNS) { DnsScreen(netVm, onBack = { nav.popBackStack() }) }
                composable(Routes.STABILITY) { StabilityScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.DIAG) { DiagnosticsScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.IPINFO) { IpInfoScreen(netVm, onBack = { nav.popBackStack() }) }
                composable(Routes.MONITOR) { MonitorScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.USAGE) { DataUsageScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.LAN) { LanScanScreen(netVm, onBack = { nav.popBackStack() }) }
                composable(Routes.HISTORY) {
                    HistoryScreen(onBack = { nav.popBackStack() }, onOpenDetail = { nav.push(Routes.detail(it)) })
                }
                composable(Routes.DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                    HistoryDetailScreen(id = e.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() })
                }
            }
        }
    }
}

private data class TabItem(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    TabItem(Routes.HOME, R.string.nav_home, Icons.Rounded.Home),
    TabItem(Routes.SPEED, R.string.nav_speed, Icons.Rounded.Speed),
    TabItem(Routes.WIFI, R.string.nav_wifi, Icons.Rounded.Wifi),
    TabItem(Routes.TOOLS, R.string.nav_tools, Icons.Rounded.Build),
    TabItem(Routes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings),
)

/** Floating glass navigation bar with a sliding neon indicator. */
@Composable
fun SidBottomBar(current: String, onSelect: (String) -> Unit) {
    val p = MaterialTheme.sid
    val reduced = LocalMotion.current.reduced
    val shape = RoundedCornerShape(30.dp)
    Box(Modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .neonGlow(p.accent, 10.dp, 30.dp, 0.22f)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(p.glassTop, p.surface)))
                .border(1.dp, Brush.horizontalGradient(listOf(p.accent.copy(alpha = 0.5f), p.stroke, p.accent.copy(alpha = 0.5f))), shape)
        ) {
            val itemW = maxWidth / tabs.size
            val idx = tabs.indexOfFirst { it.route == current }.coerceAtLeast(0)
            val x by animateDpAsState(
                targetValue = itemW * idx,
                animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "navIndicator",
            )
            Box(
                Modifier
                    .offset(x = x)
                    .width(itemW)
                    .height(64.dp)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(p.accent.copy(alpha = 0.16f))
                    .border(1.dp, p.accent.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
            )
            Row(Modifier.fillMaxWidth().height(64.dp)) {
                tabs.forEach { t ->
                    val selected = t.route == current
                    val scale by animateFloatAsState(
                        if (selected) 1.16f else 1f,
                        if (reduced) tween(0) else spring(dampingRatio = 0.5f, stiffness = 400f),
                        label = "navScale",
                    )
                    val tint by animateColorAsState(if (selected) p.accent else p.textSecondary, tween(220), label = "navTint")
                    Column(
                        Modifier.weight(1f).height(64.dp).pressable(sfx = Sfx.NAV) { onSelect(t.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        Icon(t.icon, null, tint = tint, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = scale; scaleY = scale })
                        Text(stringResource(t.label), style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
                    }
                }
            }
        }
    }
}
