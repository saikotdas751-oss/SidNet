package com.sidnet.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sidnet.app.data.HistoryExporter
import com.sidnet.app.domain.model.UsagePeriod
import com.sidnet.app.ui.components.BarChart
import com.sidnet.app.ui.components.ChipRow
import com.sidnet.app.ui.components.Divider
import com.sidnet.app.ui.components.GlassCard
import com.sidnet.app.ui.components.Hint
import com.sidnet.app.ui.components.InfoRow
import com.sidnet.app.ui.components.LineChart
import com.sidnet.app.ui.components.LoadingDots
import com.sidnet.app.ui.components.MetricTile
import com.sidnet.app.ui.components.NeonButton
import com.sidnet.app.ui.components.ScreenScaffold
import com.sidnet.app.ui.components.SectionTitle
import com.sidnet.app.ui.components.SettingToggleRow
import com.sidnet.app.ui.components.entrance
import com.sidnet.app.ui.components.pressable
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.ui.util.RepeatWhileResumed
import com.sidnet.app.ui.util.fmtBytes
import com.sidnet.app.ui.util.fmtDateTime
import com.sidnet.app.ui.util.fmtMbps
import com.sidnet.app.ui.util.fmtMs
import com.sidnet.app.ui.util.shareFile
import com.sidnet.app.ui.util.shareText
import com.sidnet.app.ui.viewmodel.HistoryViewModel
import com.sidnet.app.ui.viewmodel.IpInfoViewModel
import com.sidnet.app.ui.viewmodel.LanScanViewModel
import com.sidnet.app.ui.viewmodel.MonitorViewModel
import com.sidnet.app.ui.viewmodel.NetworkViewModel
import com.sidnet.app.ui.viewmodel.UsageViewModel
import com.sidnet.app.ui.viewmodel.appViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IpInfoScreen(netVm: NetworkViewModel, onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val vm: IpInfoViewModel = appViewModel()
    val info by vm.info.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val net by netVm.snapshot.collectAsStateWithLifecycle()

    ScreenScaffold("IP Info", onBack = onBack) {
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            SectionTitle("On this device")
            InfoRow("Local IP", net.ipv4)
            InfoRow("Gateway", net.gateway)
            InfoRow("VPN", if (net.vpnActive) "Active (public IP may be the VPN's)" else "Off", copy = false)
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth().entrance(1)) {
            SectionTitle("Public IP and location")
            Hint("This contacts a public lookup service (ipwho.is, or ipify as a backup) only when you tap the button. That service will see your public IP address. The location is an approximate guess made from the IP, not your GPS.")
            Spacer(Modifier.height(10.dp))
            NeonButton(if (loading) "LOOKING UP..." else "LOOK UP MY PUBLIC IP", { vm.fetch() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Public, enabled = !loading && net.connected)
            info?.let { i ->
                Spacer(Modifier.height(10.dp))
                if (i.error != null) Text(i.error, color = p.bad, style = MaterialTheme.typography.bodyMedium)
                InfoRow("Public IP", i.publicIp)
                InfoRow("ISP / network", i.isp)
                InfoRow("City", i.city, copy = false)
                InfoRow("Region", i.region, copy = false)
                InfoRow("Country", i.country, copy = false)
                InfoRow("Time zone", i.timezone, copy = false)
            }
        }
    }
}

@Composable
fun MonitorScreen(onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val vm: MonitorViewModel = appViewModel()
    val ui by vm.ui.collectAsStateWithLifecycle()
    RepeatWhileResumed(1000, "monitor") { vm.tick() }

    ScreenScaffold("Real-time Monitor", onBack = onBack) {
        if (!ui.supported) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Not supported on this phone", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Hint("Android did not provide traffic counters for this device.")
            }
            return@ScreenScaffold
        }
        GlassCard(Modifier.fillMaxWidth().entrance(0), glow = ui.running) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(Icons.Rounded.ArrowDownward, "Download", if (ui.running) ui.rxNow else null, "Mbps", Modifier.weight(1f))
                MetricTile(Icons.Rounded.ArrowUpward, "Upload", if (ui.running) ui.txNow else null, "Mbps", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            NeonButton(if (ui.running) "STOP" else "START MONITOR", { vm.toggle() }, Modifier.fillMaxWidth(), icon = if (ui.running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, filled = !ui.running)
            Hint("Shows all traffic on this phone, from every app, once per second. It pauses when SidNet is in the background.")
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth().entrance(1)) {
            SectionTitle("Download")
            LineChart(values = ui.rx, height = 110.dp, animate = false, unit = " Mbps", emptyText = "Press START MONITOR")
            Spacer(Modifier.height(10.dp))
            SectionTitle("Upload")
            LineChart(values = ui.tx, height = 110.dp, animate = false, unit = " Mbps", emptyText = "Press START MONITOR", color = p.accent2)
        }
        if (ui.running) {
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth().entrance(2)) {
                InfoRow("Peak download", "${fmtMbps(ui.rxPeak)} Mbps", copy = false)
                InfoRow("Peak upload", "${fmtMbps(ui.txPeak)} Mbps", copy = false)
                InfoRow("Received this session", fmtBytes(ui.sessionRx), copy = false)
                InfoRow("Sent this session", fmtBytes(ui.sessionTx), copy = false)
                ui.rssi?.let { InfoRow("WiFi signal", "$it dBm", copy = false) }
                ui.linkMbps?.let { InfoRow("WiFi link speed", "$it Mbps", copy = false) }
            }
        }
    }
}

@Composable
fun DataUsageScreen(onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val context = LocalContext.current
    val vm: UsageViewModel = appViewModel()
    val period by vm.period.collectAsStateWithLifecycle()
    val report by vm.report.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    var access by remember { mutableStateOf(vm.hasAccess()) }

    RepeatWhileResumed(60_000, period) { access = vm.hasAccess(); vm.load() }

    ScreenScaffold("Data Usage", onBack = onBack) {
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            ChipRow(UsagePeriod.values().map { it.label }, period.ordinal, { vm.select(UsagePeriod.values()[it]) })
        }
        Spacer(Modifier.height(12.dp))
        if (!access) {
            GlassCard(Modifier.fillMaxWidth(), glow = true) {
                Text("Usage Access needed for full totals", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Hint("Android keeps per-period data totals behind a special permission called Usage Access. Turn it on for SidNet in the screen below. SidNet only reads the totals for WiFi and mobile data, never what you do in apps.")
                Spacer(Modifier.height(10.dp))
                NeonButton("OPEN USAGE ACCESS SETTINGS", { runCatching { context.startActivity(vm.settingsIntent()) } }, Modifier.fillMaxWidth(), height = 46.dp)
            }
            Spacer(Modifier.height(12.dp))
        }
        val r = report
        if (r == null) {
            if (loading) LoadingDots()
        } else {
            GlassCard(Modifier.fillMaxWidth().entrance(1)) {
                SectionTitle("WiFi")
                InfoRow("Downloaded", fmtBytes(r.wifiRx), copy = false)
                InfoRow("Uploaded", fmtBytes(r.wifiTx), copy = false)
                Divider()
                SectionTitle("Mobile data")
                InfoRow("Downloaded", fmtBytes(r.mobileRx), copy = false)
                InfoRow("Uploaded", fmtBytes(r.mobileTx), copy = false)
            }
            if (r.perDay.size > 1) {
                Spacer(Modifier.height(12.dp))
                GlassCard(Modifier.fillMaxWidth().entrance(2)) {
                    SectionTitle("Per day (WiFi + mobile, MB)")
                    val fmt = SimpleDateFormat("d", Locale.getDefault())
                    BarChart(
                        values = r.perDay.map { (it.wifiBytes + it.mobileBytes) / 1_000_000f },
                        labels = r.perDay.map { fmt.format(Date(it.dayStartMs)) },
                        height = 130.dp,
                    )
                }
            }
            r.note?.let { Spacer(Modifier.height(10.dp)); Hint(it) }
            if (r.sinceBootOnly) Hint("Without Usage Access Android only reports totals since the phone last restarted.")
        }
    }
}

@Composable
fun LanScanScreen(netVm: NetworkViewModel, onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val vm: LanScanViewModel = appViewModel()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    var authorized by rememberSaveable { mutableStateOf(false) }
    val canScan = net.ipv4 != null && net.connected

    ScreenScaffold("Local Network Scan", onBack = onBack) {
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            Hint("Checks which addresses on your own WiFi subnet answer, so you can see devices that are online. It does not break into anything and cannot see every device: phones that hide from probes will not show up.")
            Spacer(Modifier.height(8.dp))
            SettingToggleRow(Icons.Rounded.Radar, "I own or am authorized to scan this network", null, authorized, enabled = !scanning) { authorized = it }
            Spacer(Modifier.height(8.dp))
            if (scanning) NeonButton("STOP", { vm.stop() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Stop, filled = false)
            else NeonButton("START SCAN", { vm.start() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow, enabled = authorized && canScan)
            if (!canScan) Hint("Connect to WiFi first.", color = p.warn)
        }
        error?.let { Spacer(Modifier.height(8.dp)); Hint(it, Modifier.fillMaxWidth(), color = p.bad) }
        progress?.let { pr ->
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth().entrance(1)) {
                Text(
                    "${pr.hosts.size} device(s) responded | checked ${pr.done}/${pr.total}" + if (pr.finished) " | done" else "",
                    style = MaterialTheme.typography.titleSmall, color = p.textPrimary,
                )
                com.sidnet.app.ui.components.NeonProgressBar(if (pr.total == 0) 0f else pr.done / pr.total.toFloat(), Modifier.fillMaxWidth().padding(vertical = 8.dp))
                pr.hosts.forEachIndexed { i, h ->
                    if (i > 0) Divider()
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text(h.ip + if (h.isSelf) "  (this phone)" else if (h.isGateway) "  (router)" else "", style = MaterialTheme.typography.bodyLarge, color = p.textPrimary)
                        Hint((h.hostname ?: "name unknown") + " | found via ${h.via}")
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(onBack: () -> Unit, onOpenDetail: (Long) -> Unit) {
    val p = MaterialTheme.sid
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: HistoryViewModel = appViewModel()
    val records by vm.records.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }

    ScreenScaffold("History", onBack = onBack) {
        if (records.isEmpty()) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("No tests yet", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Hint("Run a speed test and it will be saved here, on this phone only.")
            }
            return@ScreenScaffold
        }
        val chrono = records.sortedBy { it.timestamp }.takeLast(30)
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            SectionTitle("Download (Mbps), last ${chrono.size} tests")
            LineChart(
                values = chrono.map { it.downloadMbps.toFloat() }, secondary = chrono.map { it.uploadMbps.toFloat() },
                height = 140.dp, unit = " Mbps",
            )
            Hint("Red line: download. Grey line: upload.")
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonButton("EXPORT CSV", {
                scope.launch {
                    val uri = HistoryExporter.exportCsv(context, records)
                    context.shareFile("SidNet history", uri, "text/csv")
                }
            }, Modifier.weight(1f), icon = Icons.Rounded.FileDownload, filled = false, height = 46.dp)
            NeonButton("CLEAR ALL", { confirm = true }, Modifier.weight(1f), icon = Icons.Rounded.DeleteForever, filled = false, height = 46.dp)
        }
        Spacer(Modifier.height(12.dp))
        records.forEachIndexed { i, r ->
            GlassCard(Modifier.fillMaxWidth().entrance(minOf(i, 6)), onClick = { onOpenDetail(r.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(fmtDateTime(r.timestamp), style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text("${fmtMbps(r.downloadMbps)} down  |  ${fmtMbps(r.uploadMbps)} up Mbps", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                        Hint("Ping ${fmtMs(r.pingMs)} ms | ${r.connectionType}")
                    }
                    androidx.compose.material3.IconButton(onClick = { vm.delete(r.id) }) {
                        androidx.compose.material3.Icon(Icons.Rounded.Delete, "Delete", tint = p.textSecondary)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = p.surfaceHigh,
            title = { Text("Clear all history?", color = p.textPrimary) },
            text = { Text("This permanently deletes every saved speed test.", color = p.textSecondary) },
            confirmButton = { TextButton(onClick = { vm.clearAll(); confirm = false }) { Text("DELETE ALL", color = p.accent) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("CANCEL", color = p.textSecondary) } },
        )
    }
}

@Composable
fun HistoryDetailScreen(id: Long, onBack: () -> Unit) {
    val p = MaterialTheme.sid
    val context = LocalContext.current
    val vm: HistoryViewModel = appViewModel()
    val record by vm.observe(id).collectAsStateWithLifecycle(initialValue = null)

    ScreenScaffold("Test details", onBack = onBack) {
        val r = record
        if (r == null) {
            Hint("This test is no longer available.")
            return@ScreenScaffold
        }
        GlassCard(Modifier.fillMaxWidth().entrance(0), glow = true) {
            Text(fmtDateTime(r.timestamp), style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(Icons.Rounded.ArrowDownward, "Download", r.downloadMbps, "Mbps", Modifier.weight(1f))
                MetricTile(Icons.Rounded.ArrowUpward, "Upload", r.uploadMbps, "Mbps", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(Icons.Rounded.Bolt, "Ping", r.pingMs, "ms", Modifier.weight(1f), format = { fmtMs(it) })
                MetricTile(Icons.Rounded.Timeline, "Jitter", r.jitterMs, "ms", Modifier.weight(1f), format = { fmtMs(it) })
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth().entrance(1)) {
            InfoRow("Server", r.server, copy = false)
            InfoRow("Connection", r.connectionType, copy = false)
            InfoRow("Data downloaded", fmtBytes(r.downloadedBytes), copy = false)
            InfoRow("Data uploaded", fmtBytes(r.uploadedBytes), copy = false)
        }
        Spacer(Modifier.height(12.dp))
        NeonButton("SHARE", {
            context.shareText(
                "SidNet speed test",
                "SidNet speed test (${fmtDateTime(r.timestamp)})\nDownload: ${fmtMbps(r.downloadMbps)} Mbps\nUpload: ${fmtMbps(r.uploadMbps)} Mbps\nPing: ${fmtMs(r.pingMs)} ms\nJitter: ${fmtMs(r.jitterMs)} ms\nServer: ${r.server}",
            )
        }, Modifier.fillMaxWidth(), filled = false, height = 48.dp)
    }
}
