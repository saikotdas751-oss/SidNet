package com.sidnet.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sidnet.app.R
import com.sidnet.app.domain.model.TestPhase
import com.sidnet.app.domain.model.Transport
import com.sidnet.app.ui.Routes
import com.sidnet.app.ui.components.CountUpText
import com.sidnet.app.ui.components.GlassCard
import com.sidnet.app.ui.components.Hint
import com.sidnet.app.ui.components.MetricTile
import com.sidnet.app.ui.components.NeonButton
import com.sidnet.app.ui.components.SectionTitle
import com.sidnet.app.ui.components.SignalBars
import com.sidnet.app.ui.components.SpeedGauge
import com.sidnet.app.ui.components.StatusChip
import com.sidnet.app.ui.components.WifiWaves
import com.sidnet.app.ui.components.entrance
import com.sidnet.app.ui.components.pressable
import com.sidnet.app.data.network.signalLevelOf
import com.sidnet.app.data.network.signalQualityOf
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.ui.util.fmtDateTime
import com.sidnet.app.ui.util.fmtMs
import com.sidnet.app.ui.util.rememberLocationAccess
import com.sidnet.app.ui.viewmodel.NetworkViewModel
import com.sidnet.app.ui.viewmodel.SpeedTestViewModel

@Composable
fun HomeScreen(
    speedVm: SpeedTestViewModel,
    netVm: NetworkViewModel,
    onStartTest: () -> Unit,
    onOpenTab: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    val p = MaterialTheme.sid
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    val last by speedVm.lastResult.collectAsStateWithLifecycle()
    val test by speedVm.state.collectAsStateWithLifecycle()
    val access = rememberLocationAccess()
    val running = test.isRunning

    Column(
        Modifier.statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // header
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(R.drawable.sidnet_logo), "SidNet",
                Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text("SidNet", style = MaterialTheme.typography.headlineMedium, color = p.textPrimary)
                Hint(stringResource(R.string.tagline))
            }
        }

        // connection card
        val wifi = net.wifi
        GlassCard(Modifier.fillMaxWidth().entrance(0), glow = net.connected) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WifiWaves(Modifier.size(54.dp), color = if (net.connected) p.accent else p.textSecondary, animated = net.connected, dim = !net.connected)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when {
                            !net.connected -> "No connection"
                            net.transport == Transport.WIFI -> wifi?.ssid ?: "WiFi connected"
                            else -> transportTitle(net)
                        },
                        style = MaterialTheme.typography.titleLarge, color = p.textPrimary, maxLines = 1,
                    )
                    Hint(
                        when {
                            !net.connected -> "Turn on WiFi or mobile data"
                            net.transport == Transport.WIFI && wifi?.ssid == null -> "Network name hidden by Android"
                            net.transport == Transport.WIFI -> "WiFi network"
                            else -> "Connection type: ${transportTitle(net)}"
                        },
                    )
                }
                when {
                    !net.connected -> StatusChip("OFFLINE", p.bad)
                    !net.validated -> StatusChip("LIMITED", p.warn)
                    else -> StatusChip("ONLINE", p.ok)
                }
            }
            if (net.connected) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatBlock("Type", transportTitle(net))
                    if (wifi != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SIGNAL", style = MaterialTheme.typography.labelSmall, color = p.textSecondary, letterSpacing = 1.sp)
                            Spacer(Modifier.height(4.dp))
                            SignalBars(signalLevelOf(wifi.rssi))
                        }
                        StatBlock("Strength", "${wifi.rssi} dBm", signalColor(wifi.rssi))
                        StatBlock("Band", wifi.band)
                    } else {
                        StatBlock("Metered", if (net.metered) "Yes" else "No")
                        StatBlock("VPN", if (net.vpnActive) "On" else "Off")
                    }
                }
                if (wifi != null) {
                    Spacer(Modifier.height(8.dp))
                    Hint("Signal is ${signalQualityOf(wifi.rssi).lowercase()} (${wifi.signalPercent}%). WiFi link speed ${wifi.linkSpeedMbps ?: "--"} Mbps is the radio speed to your router, not your internet speed.")
                }
            }
        }

        LocationPermissionCard(access, Modifier.entrance(1))

        // speedometer card
        GlassCard(Modifier.fillMaxWidth().entrance(2)) {
            val liveValue = if (running && (test.phase == TestPhase.DOWNLOAD || test.phase == TestPhase.UPLOAD)) test.liveMbps else (last?.downloadMbps ?: 0.0)
            SpeedGauge(mbps = liveValue, active = running || last != null, modifier = Modifier.padding(horizontal = 10.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CountUpText(
                        value = if (running || last != null) liveValue else null,
                        style = MaterialTheme.typography.displaySmall, color = p.textPrimary,
                    )
                    Text("Mbps", style = MaterialTheme.typography.labelMedium, color = p.accent)
                    Text(
                        text = if (running) "LIVE" else if (last != null) "LAST DOWNLOAD" else "READY",
                        style = MaterialTheme.typography.labelSmall, color = p.textSecondary, letterSpacing = 1.5.sp,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            NeonButton(
                text = stringResource(if (running) R.string.view_test else R.string.start_test),
                onClick = onStartTest,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.PlayArrow,
                pulse = !running,
                height = 58.dp,
            )
            Spacer(Modifier.height(6.dp))
            Hint(
                if (last == null) stringResource(R.string.no_test_yet)
                else "${stringResource(R.string.last_test)}: ${fmtDateTime(last!!.timestamp)}  |  ${last!!.server}  |  ${last!!.connectionType}",
                Modifier.fillMaxWidth(),
            )
        }

        // metrics
        Row(Modifier.fillMaxWidth().entrance(3), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Icons.Rounded.ArrowDownward, stringResource(R.string.download), last?.downloadMbps, "Mbps", Modifier.weight(1f))
            MetricTile(Icons.Rounded.ArrowUpward, stringResource(R.string.upload), last?.uploadMbps, "Mbps", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().entrance(4), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(Icons.Rounded.Bolt, stringResource(R.string.ping), last?.pingMs, "ms", Modifier.weight(1f), format = { fmtMs(it) })
            MetricTile(Icons.Rounded.Timeline, stringResource(R.string.jitter), last?.jitterMs, "ms", Modifier.weight(1f), format = { fmtMs(it) })
        }

        // quick tools
        SectionTitle(stringResource(R.string.quick_tools))
        Row(Modifier.fillMaxWidth().entrance(5), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTool(Icons.Rounded.Timer, "Ping", Modifier.weight(1f)) { onOpen(Routes.PING) }
            QuickTool(Icons.Rounded.HealthAndSafety, "Diagnose", Modifier.weight(1f)) { onOpen(Routes.DIAG) }
            QuickTool(Icons.Rounded.Radar, "Signal", Modifier.weight(1f)) { onOpen(Routes.SIGNAL) }
            QuickTool(Icons.Rounded.History, "History", Modifier.weight(1f)) { onOpen(Routes.HISTORY) }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatBlock(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.sid.textPrimary) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.sid.textSecondary, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor, maxLines = 1)
    }
}

@Composable
private fun QuickTool(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier, padding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp, horizontal = 4.dp), onClick = onClick) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = MaterialTheme.sid.accent, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.sid.textPrimary, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}
