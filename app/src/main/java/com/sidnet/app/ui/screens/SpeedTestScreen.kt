package com.sidnet.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sidnet.app.R
import com.sidnet.app.domain.model.TestPhase
import com.sidnet.app.domain.model.TestProfile
import com.sidnet.app.ui.components.CountUpText
import com.sidnet.app.ui.components.ChipFlow
import com.sidnet.app.ui.components.ErrorMark
import com.sidnet.app.ui.components.ExpandableCard
import com.sidnet.app.ui.components.GlassCard
import com.sidnet.app.ui.components.Hint
import com.sidnet.app.ui.components.LineChart
import com.sidnet.app.ui.components.MetricTile
import com.sidnet.app.ui.components.NeonButton
import com.sidnet.app.ui.components.NeonProgressBar
import com.sidnet.app.ui.components.ScreenScaffold
import com.sidnet.app.ui.components.SectionTitle
import com.sidnet.app.ui.components.SpeedGauge
import com.sidnet.app.ui.components.SuccessBurst
import com.sidnet.app.ui.components.entrance
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.ui.util.fmtBytes
import com.sidnet.app.ui.util.fmtMbps
import com.sidnet.app.ui.util.fmtMs
import com.sidnet.app.ui.util.shareText
import com.sidnet.app.ui.viewmodel.NetworkViewModel
import com.sidnet.app.ui.viewmodel.SpeedTestViewModel

private val STEPS = listOf(
    "Initializing", "Finding server", "Ping", "Download", "Upload", "Calculating", "Report",
)

private fun stepIndex(phase: TestPhase): Int = when (phase) {
    TestPhase.IDLE -> -1
    TestPhase.INITIALIZING -> 0
    TestPhase.FINDING_SERVER -> 1
    TestPhase.PING -> 2
    TestPhase.DOWNLOAD -> 3
    TestPhase.UPLOAD -> 4
    TestPhase.CALCULATING -> 5
    TestPhase.DONE -> 6
    else -> -1
}

@Composable
fun SpeedTestScreen(speedVm: SpeedTestViewModel, netVm: NetworkViewModel, onOpenHistory: () -> Unit) {
    val p = MaterialTheme.sid
    val context = LocalContext.current
    val st by speedVm.state.collectAsStateWithLifecycle()
    val settings by speedVm.settings.collectAsStateWithLifecycle()
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    val banner by speedVm.banner.collectAsStateWithLifecycle()

    val running = st.isRunning
    val done = st.phase == TestPhase.DONE
    val failed = st.phase == TestPhase.ERROR
    val step = stepIndex(st.phase)

    ScreenScaffold(
        title = stringResource(R.string.nav_speed),
        actions = {
            com.sidnet.app.ui.components.IconButtonNeon(Icons.Rounded.History, "History", onOpenHistory)
        },
    ) {
        // achievement banner
        AnimatedVisibility(visible = banner != null) {
            GlassCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), glow = true, onClick = speedVm::dismissBanner) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = p.warn, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Achievement unlocked", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                        Hint(banner ?: "")
                    }
                    Icon(Icons.Rounded.Close, null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // gauge
        GlassCard(Modifier.fillMaxWidth().entrance(0), glow = running) {
            val live = when (st.phase) {
                TestPhase.DOWNLOAD, TestPhase.UPLOAD -> st.liveMbps
                TestPhase.DONE -> st.downloadMbps ?: 0.0
                else -> 0.0
            }
            SpeedGauge(mbps = live, active = running || done, modifier = Modifier.padding(horizontal = 8.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        done -> SuccessBurst(size = 56.dp)
                        failed -> ErrorMark(size = 56.dp)
                        else -> CountUpText(
                            value = if (running && (st.phase == TestPhase.DOWNLOAD || st.phase == TestPhase.UPLOAD)) live else null,
                            style = MaterialTheme.typography.displaySmall,
                        )
                    }
                    Text(
                        text = when {
                            done -> "COMPLETE"
                            failed -> "FAILED"
                            st.phase == TestPhase.DOWNLOAD -> "DOWNLOAD Mbps"
                            st.phase == TestPhase.UPLOAD -> "UPLOAD Mbps"
                            running -> "PLEASE WAIT"
                            st.phase == TestPhase.CANCELLED -> "CANCELLED"
                            else -> "READY"
                        },
                        style = MaterialTheme.typography.labelSmall, color = p.textSecondary, letterSpacing = 1.5.sp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (running) {
                NeonProgressBar(st.progress, Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                NeonButton(stringResource(R.string.cancel_test), speedVm::cancel, Modifier.fillMaxWidth(), icon = Icons.Rounded.Close, filled = false)
            } else {
                NeonButton(
                    text = if (done || failed || st.phase == TestPhase.CANCELLED) stringResource(R.string.test_again) else stringResource(R.string.start_test),
                    onClick = speedVm::start,
                    modifier = Modifier.fillMaxWidth(),
                    icon = if (done || failed) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                    pulse = !done && !failed,
                    height = 58.dp,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // steps
        if (st.phase != TestPhase.IDLE && st.phase != TestPhase.CANCELLED) {
            GlassCard(Modifier.fillMaxWidth().entrance(1)) {
                STEPS.forEachIndexed { i, label ->
                    val state = when {
                        failed && i == maxOf(step, 0) -> 3
                        i < step || done -> 2
                        i == step -> 1
                        else -> 0
                    }
                    StepRow(label, state)
                }
                if (failed) {
                    Spacer(Modifier.height(8.dp))
                    Text(st.error ?: "The test could not be completed.", style = MaterialTheme.typography.bodyMedium, color = p.bad)
                }
                if (st.serverName != null) {
                    Spacer(Modifier.height(8.dp))
                    Hint("Server: ${st.serverName}${st.serverLocation?.let { " ($it)" } ?: ""}")
                }
            }
            Spacer(Modifier.height(14.dp))
        } else if (st.phase == TestPhase.CANCELLED) {
            Hint("Test cancelled. Nothing was saved.", Modifier.fillMaxWidth(), color = p.warn)
            Spacer(Modifier.height(14.dp))
        }

        // live graph
        if (running || done) {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("Live throughput")
                LineChart(
                    values = st.samples, height = 120.dp, animate = false, unit = " Mbps",
                    emptyText = "Waiting for data...",
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        // results
        val hasAny = st.pingMs != null || st.downloadMbps != null || st.uploadMbps != null
        if (hasAny) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(Icons.Rounded.ArrowDownward, stringResource(R.string.download), st.downloadMbps, "Mbps", Modifier.weight(1f))
                MetricTile(Icons.Rounded.ArrowUpward, stringResource(R.string.upload), st.uploadMbps, "Mbps", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(Icons.Rounded.Bolt, stringResource(R.string.ping), st.pingMs, "ms", Modifier.weight(1f), format = { fmtMs(it) })
                MetricTile(Icons.Rounded.Timeline, stringResource(R.string.jitter), st.jitterMs, "ms", Modifier.weight(1f), format = { fmtMs(it) })
            }
            Spacer(Modifier.height(12.dp))
        }

        if (done) {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("Report")
                com.sidnet.app.ui.components.InfoRow("Server", st.serverName, copy = false)
                com.sidnet.app.ui.components.InfoRow("Data downloaded", fmtBytes(st.downloadedBytes), copy = false)
                com.sidnet.app.ui.components.InfoRow("Data uploaded", fmtBytes(st.uploadedBytes), copy = false)
                net.wifi?.let {
                    com.sidnet.app.ui.components.InfoRow("WiFi link speed", it.linkSpeedMbps?.let { l -> "$l Mbps" }, copy = false)
                }
                Spacer(Modifier.height(6.dp))
                Hint(
                    "Internet speed (above) is measured by transferring real data to a server. WiFi link speed is only the radio " +
                        "rate between your phone and router. The two are different, and internet speed is usually lower.",
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonButton(
                        "SHARE", {
                            context.shareText(
                                "SidNet speed test",
                                "SidNet speed test\nDownload: ${fmtMbps(st.downloadMbps)} Mbps\nUpload: ${fmtMbps(st.uploadMbps)} Mbps\n" +
                                    "Ping: ${fmtMs(st.pingMs)} ms\nJitter: ${fmtMs(st.jitterMs)} ms\nServer: ${st.serverName}",
                            )
                        },
                        Modifier.weight(1f), icon = Icons.Rounded.Share, filled = false, height = 46.dp,
                    )
                    NeonButton("HISTORY", onOpenHistory, Modifier.weight(1f), icon = Icons.Rounded.History, filled = false, height = 46.dp)
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // settings
        ExpandableCard(
            title = "Test options", icon = Icons.Rounded.Tune,
            subtitle = "Server and test size",
        ) {
            Text("Server", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Spacer(Modifier.height(6.dp))
            val serverNames = listOf("Auto (fastest ping)") + speedVm.servers.map { it.name }
            val serverIds = listOf("auto") + speedVm.servers.map { it.id }
            val selIndex = serverIds.indexOf(settings.serverId).coerceAtLeast(0)
            ChipFlow(serverNames, selIndex, { if (!running) speedVm.selectServer(serverIds[it]) })
            Spacer(Modifier.height(12.dp))
            Text("Test size", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Spacer(Modifier.height(6.dp))
            val profiles = TestProfile.values().toList()
            ChipFlow(profiles.map { it.label }, profiles.indexOf(settings.profile).coerceAtLeast(0), { if (!running) speedVm.selectProfile(profiles[it]) })
            Spacer(Modifier.height(6.dp))
            Hint("Uses up to about ${settings.profile.maxDataMb} MB of data. Use Light on mobile data.")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StepRow(label: String, state: Int) {
    val p = MaterialTheme.sid
    // 0 pending, 1 active, 2 done, 3 failed
    val dot by animateColorAsState(
        when (state) { 3 -> p.bad; 2 -> p.ok; 1 -> p.accent; else -> p.stroke }, label = "stepDot",
    )
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (state == 0) p.textSecondary else p.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (state == 1) com.sidnet.app.ui.components.LoadingDots()
    }
}
