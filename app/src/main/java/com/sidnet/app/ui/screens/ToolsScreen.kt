package com.sidnet.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sidnet.app.R
import com.sidnet.app.ui.Routes
import com.sidnet.app.ui.components.GlassCard
import com.sidnet.app.ui.components.Hint
import com.sidnet.app.ui.components.ScreenScaffold
import com.sidnet.app.ui.components.entrance
import com.sidnet.app.ui.theme.sid

private data class ToolItem(val route: String, val icon: ImageVector, val title: String, val subtitle: String)

private val tools = listOf(
    ToolItem(Routes.NETINFO, Icons.Rounded.Info, "Network Info", "IP, gateway, subnet, DNS, capabilities"),
    ToolItem(Routes.SIGNAL, Icons.Rounded.Radar, "Signal Analyzer", "Live signal graph and nearby networks"),
    ToolItem(Routes.PING, Icons.Rounded.Timer, "Ping", "Latency, loss and jitter to any host"),
    ToolItem(Routes.DNS, Icons.Rounded.Dns, "DNS Lookup", "Resolve names and time the lookup"),
    ToolItem(Routes.STABILITY, Icons.Rounded.Timeline, "Connection Stability", "Probe for drops over 30 to 120 seconds"),
    ToolItem(Routes.DIAG, Icons.Rounded.HealthAndSafety, "Diagnostics", "Step-by-step connection checkup"),
    ToolItem(Routes.IPINFO, Icons.Rounded.Language, "IP Info", "Your public IP and approximate location"),
    ToolItem(Routes.MONITOR, Icons.Rounded.Monitor, "Real-time Monitor", "Live download and upload traffic"),
    ToolItem(Routes.USAGE, Icons.Rounded.DataUsage, "Data Usage", "WiFi and mobile data totals"),
    ToolItem(Routes.LAN, Icons.Rounded.Lan, "Local Network Scan", "Find devices on your own network"),
    ToolItem(Routes.HISTORY, Icons.Rounded.History, "History", "Past speed tests, charts and export"),
)

@Composable
fun ToolsScreen(onOpen: (String) -> Unit) {
    val p = MaterialTheme.sid
    ScreenScaffold(title = stringResource(R.string.title_tools)) {
        tools.forEachIndexed { i, t ->
            GlassCard(Modifier.fillMaxWidth().entrance(i), onClick = { onOpen(t.route) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(t.icon, null, tint = p.accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                        Hint(t.subtitle)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = p.textSecondary)
                }
            }
            Spacer(Modifier.size(10.dp))
        }
    }
}
