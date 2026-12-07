package com.sidnet.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sidnet.app.data.network.signalQualityOf
import com.sidnet.app.domain.model.DiagStatus
import com.sidnet.app.ui.components.ChipRow
import com.sidnet.app.ui.components.Divider
import com.sidnet.app.ui.components.GlassCard
import com.sidnet.app.ui.components.Hint
import com.sidnet.app.ui.components.InfoRow
import com.sidnet.app.ui.components.LineChart
import com.sidnet.app.ui.components.LoadingDots
import com.sidnet.app.ui.components.NeonButton
import com.sidnet.app.ui.components.ScoreRing
import com.sidnet.app.ui.components.ScreenScaffold
import com.sidnet.app.ui.components.SectionTitle
import com.sidnet.app.ui.components.SignalBars
import com.sidnet.app.ui.components.entrance
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.data.network.signalLevelOf
import com.sidnet.app.ui.util.RepeatWhileResumed
import com.sidnet.app.ui.util.fmtMs
import com.sidnet.app.ui.util.rememberLocationAccess
import com.sidnet.app.ui.viewmodel.DiagnosticsViewModel
import com.sidnet.app.ui.viewmodel.DnsViewModel
import com.sidnet.app.ui.viewmodel.NetworkViewModel
import com.sidnet.app.ui.viewmodel.PingViewModel
import com.sidnet.app.ui.viewmodel.SignalViewModel
import com.sidnet.app.ui.viewmodel.StabilityViewModel
import com.sidnet.app.ui.viewmodel.appViewModel

@Composable
fun NetworkInfoScreen(netVm: NetworkViewModel, onBack: () -> Unit) {
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    ScreenScaffold("Network Info", onBack = onBack) {
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            InfoRow("Status", if (!net.connected) "Offline" else if (net.validated) "Online" else "Connected, no internet", copy = false)
            InfoRow("Type", transportTitle(net), copy = false)
            InfoRow("Metered", if (net.metered) "Yes" else "No", copy = false)
            InfoRow("VPN", if (net.vpnActive) "Active" else "Off", copy = false)
            net.wifi?.let {
                InfoRow("SSID", it.ssid ?: "Hidden by Android")
                InfoRow("BSSID", it.bssid ?: "Hidden by Android")
                InfoRow("Signal", "${it.rssi} dBm (${it.signalPercent}%)", copy = false)
                InfoRow("Band / channel", "${it.band}  ch ${it.channel ?: "--"}", copy = false)
                InfoRow("Link speed", it.linkSpeedMbps?.let { l -> "$l Mbps" }, copy = false)
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth().entrance(1)) {
            SectionTitle("Addressing")
            AddressingRows(net)
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth().entrance(2)) {
            SectionTitle("Capabilities")
            CapabilityRows(net)
        }
    }
}

@Composable
fun SignalAnalyzerScreen(netVm: NetworkViewModel, onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val vm: SignalViewModel = appViewModel()
    val rssi by vm.rssi.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    val access = rememberLocationAccess()

    RepeatWhileResumed(1000, "signal") { vm.tick() }
    RepeatWhileResumed(15000, access.ok) { if (access.ok) vm.refreshScan() }

    ScreenScaffold("Signal Analyzer", onBack = onBack) {
        val wifi = net.wifi
        GlassCard(Modifier.fillMaxWidth().entrance(0), glow = wifi != null) {
            if (wifi == null) {
                Text("Not connected to WiFi", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Hint("Connect to a WiFi network to see its live signal.")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${wifi.rssi} dBm", style = MaterialTheme.typography.displaySmall, color = signalColor(wifi.rssi))
                        Text("${signalQualityOf(wifi.rssi)} | ${wifi.signalPercent}%", style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
                    }
                    SignalBars(signalLevelOf(wifi.rssi), Modifier.size(width = 44.dp, height = 32.dp))
                }
                Spacer(Modifier.height(10.dp))
                LineChart(
                    values = rssi.map { it.toFloat() }, height = 130.dp, yMin = -100f, yMax = -30f, unit = " dBm",
                    emptyText = "Collecting...",
                )
                Hint("Last ${rssi.size} seconds. Closer to -30 is stronger; below -80 is weak.")
            }
        }
        Spacer(Modifier.height(12.dp))
        LocationPermissionCard(access)
        if (access.ok) {
            GlassCard(Modifier.fillMaxWidth().entrance(1)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Nearby networks", style = MaterialTheme.typography.titleMedium, color = p.textPrimary, modifier = Modifier.weight(1f))
                    if (scanning) LoadingDots()
                }
                Hint("Android limits how often apps may scan, so results can be a little old.")
                Spacer(Modifier.height(8.dp))
                if (scan.isEmpty()) Hint(if (scanning) "Scanning..." else "No networks found yet.")
                scan.sortedByDescending { it.rssi }.forEachIndexed { i, e ->
                    if (i > 0) Divider()
                    Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.ssid.ifBlank { "(hidden network)" }, style = MaterialTheme.typography.bodyLarge, color = p.textPrimary, maxLines = 1)
                            Hint("${e.band} ch ${e.channel ?: "--"} | ${e.security}")
                        }
                        Text("${e.rssi} dBm", style = MaterialTheme.typography.labelLarge, color = signalColor(e.rssi))
                    }
                }
                Spacer(Modifier.height(10.dp))
                NeonButton("SCAN NOW", { vm.refreshScan() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Refresh, enabled = !scanning, filled = false, height = 46.dp)
            }
        }
    }
}

@Composable
fun PingScreen(netVm: NetworkViewModel, onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val vm: PingViewModel = appViewModel()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    var host by rememberSaveable { mutableStateOf("1.1.1.1") }
    var countIdx by rememberSaveable { mutableStateOf(1) }
    val counts = listOf(10, 20, 50)

    ScreenScaffold("Ping", onBack = onBack) {
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            NeonField(host, { host = it }, "Host or IP address", Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            ChipRow(listOf("1.1.1.1", "8.8.8.8", "Gateway"), -1, { i ->
                host = when (i) { 0 -> "1.1.1.1"; 1 -> "8.8.8.8"; else -> net.gateway ?: host }
            })
            Spacer(Modifier.height(10.dp))
            Text("Packets", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Spacer(Modifier.height(6.dp))
            ChipRow(counts.map { it.toString() }, countIdx, { countIdx = it }, enabled = !ui.running)
            Spacer(Modifier.height(12.dp))
            if (ui.running) NeonButton("STOP", { vm.stop() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Stop, filled = false)
            else NeonButton("START PING", { vm.start(host.trim(), counts[countIdx]) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow, enabled = host.isNotBlank())
        }
        Spacer(Modifier.height(12.dp))
        ui.error?.let { Hint(it, Modifier.fillMaxWidth(), color = p.bad); Spacer(Modifier.height(8.dp)) }
        GlassCard(Modifier.fillMaxWidth().entrance(1)) {
            LineChart(values = ui.updates.map { it.rttMs?.toFloat() }, height = 130.dp, unit = " ms", animate = false, emptyText = "Press START PING")
            ui.method?.let { Hint("Method: $it") }
        }
        ui.stats?.let { s ->
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth().entrance(2)) {
                InfoRow("Sent / received", "${s.sent} / ${s.received}", copy = false)
                InfoRow("Packet loss", "${fmtMs(s.lossPercent)} %", valueColor = if (s.lossPercent > 0) p.warn else p.ok, copy = false)
                InfoRow("Min", "${fmtMs(s.minMs)} ms", copy = false)
                InfoRow("Average", "${fmtMs(s.avgMs)} ms", copy = false)
                InfoRow("Max", "${fmtMs(s.maxMs)} ms", copy = false)
                InfoRow("Jitter", "${fmtMs(s.jitterMs)} ms", copy = false)
            }
        }
    }
}

@Composable
fun DnsScreen(netVm: NetworkViewModel, onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val vm: DnsViewModel = appViewModel()
    val results by vm.results.collectAsStateWithLifecycle()
    val running by vm.running.collectAsStateWithLifecycle()
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    var custom by rememberSaveable { mutableStateOf("") }

    ScreenScaffold("DNS Lookup", onBack = onBack) {
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            Hint("Your DNS servers: ${if (net.dnsServers.isEmpty()) "not available" else net.dnsServers.joinToString()}")
            Spacer(Modifier.height(10.dp))
            NeonField(custom, { custom = it }, "Optional: your own domain", Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            NeonButton(if (running) "RESOLVING..." else "RUN DNS TEST", { vm.run(custom.trim()) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow, enabled = !running)
        }
        Spacer(Modifier.height(12.dp))
        if (results.isNotEmpty()) {
            GlassCard(Modifier.fillMaxWidth().entrance(1)) {
                results.forEachIndexed { i, r ->
                    if (i > 0) Divider()
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row {
                            Text(r.host, style = MaterialTheme.typography.bodyLarge, color = p.textPrimary, modifier = Modifier.weight(1f))
                            Text(
                                if (r.error != null) "FAILED" else "${fmtMs(r.timeMs)} ms",
                                style = MaterialTheme.typography.labelLarge, color = if (r.error != null) p.bad else p.ok,
                            )
                        }
                        Hint(if (r.error != null) r.error else r.addresses.take(4).joinToString())
                    }
                }
            }
        } else Hint("Resolves a few well-known names and times each lookup. Slow DNS makes pages feel slow even when speed is high.")
    }
}

@Composable
fun StabilityScreen(onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val vm: StabilityViewModel = appViewModel()
    val ui by vm.ui.collectAsStateWithLifecycle()
    var idx by rememberSaveable { mutableStateOf(0) }
    val durations = listOf(30, 60, 120)

    ScreenScaffold("Connection Stability", onBack = onBack) {
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            Text("Duration", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Spacer(Modifier.height(6.dp))
            ChipRow(durations.map { "${it}s" }, idx, { idx = it }, enabled = !ui.running)
            Spacer(Modifier.height(12.dp))
            if (ui.running) {
                NeonButton("STOP (${ui.elapsedSec}/${ui.totalSec}s)", { vm.stop() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Stop, filled = false)
            } else NeonButton("START TEST", { vm.start(durations[idx]) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow)
            Hint("Sends a tiny request about twice a second and records delay and drops. Uses almost no data.")
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth().entrance(1)) {
            LineChart(values = ui.latencies, height = 140.dp, unit = " ms", animate = false, emptyText = "Press START TEST")
            Hint("Gaps in the line are lost or timed-out probes.")
        }
        if (ui.sent > 0) {
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth().entrance(2)) {
                ui.score?.let {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        ScoreRing(it, "STABILITY")
                    }
                    Spacer(Modifier.height(8.dp))
                }
                InfoRow("Probes sent", ui.sent.toString(), copy = false)
                InfoRow("Lost", "${ui.lost}", valueColor = if (ui.lost > 0) p.warn else p.ok, copy = false)
                InfoRow("Average delay", ui.avgMs?.let { "${fmtMs(it)} ms" }, copy = false)
                InfoRow("Worst delay", ui.maxMs?.let { "${fmtMs(it)} ms" }, copy = false)
                InfoRow("Jitter", ui.jitterMs?.let { "${fmtMs(it)} ms" }, copy = false)
            }
        }
    }
}

@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val vm: DiagnosticsViewModel = appViewModel()
    val steps by vm.steps.collectAsStateWithLifecycle()
    val running by vm.running.collectAsStateWithLifecycle()

    ScreenScaffold("Diagnostics", onBack = onBack) {
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            Hint("Checks your connection step by step and tells you where a problem is, in plain words.")
            Spacer(Modifier.height(10.dp))
            NeonButton(if (running) "CHECKING..." else if (steps.isEmpty()) "RUN DIAGNOSTICS" else "RUN AGAIN", { vm.run() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow, enabled = !running)
        }
        Spacer(Modifier.height(12.dp))
        steps.forEach { s ->
            val color = when (s.status) {
                DiagStatus.PASS -> p.ok
                DiagStatus.WARN -> p.warn
                DiagStatus.FAIL -> p.bad
                else -> p.textSecondary
            }
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary, modifier = Modifier.weight(1f))
                    when (s.status) {
                        DiagStatus.RUNNING -> LoadingDots()
                        else -> Text(s.status.name, style = MaterialTheme.typography.labelMedium, color = color)
                    }
                }
                if (s.detail.isNotBlank()) Hint(s.detail)
                s.advice?.let { Spacer(Modifier.height(4.dp)); Text(it, style = MaterialTheme.typography.bodyMedium, color = p.warn) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
