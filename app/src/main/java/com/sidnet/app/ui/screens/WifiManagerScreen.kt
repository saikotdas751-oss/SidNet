package com.sidnet.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sidnet.app.R
import com.sidnet.app.data.network.signalLevelOf
import com.sidnet.app.data.network.signalQualityOf
import com.sidnet.app.domain.model.Transport
import com.sidnet.app.ui.components.ExpandableCard
import com.sidnet.app.ui.components.GlassCard
import com.sidnet.app.ui.components.Hint
import com.sidnet.app.ui.components.InfoRow
import com.sidnet.app.ui.components.NeonButton
import com.sidnet.app.ui.components.ScreenScaffold
import com.sidnet.app.ui.components.SignalBars
import com.sidnet.app.ui.components.StatusChip
import com.sidnet.app.ui.components.WifiWaves
import com.sidnet.app.ui.components.entrance
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.ui.util.openWifiSettings
import com.sidnet.app.ui.util.rememberLocationAccess
import com.sidnet.app.ui.viewmodel.NetworkViewModel

@Composable
fun WifiManagerScreen(netVm: NetworkViewModel) {
    val p = MaterialTheme.sid
    val context = LocalContext.current
    val net by netVm.snapshot.collectAsStateWithLifecycle()
    val access = rememberLocationAccess()
    val wifi = net.wifi

    ScreenScaffold(title = stringResource(R.string.title_wifi_manager)) {
        GlassCard(Modifier.fillMaxWidth().entrance(0), glow = net.connected && wifi != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WifiWaves(Modifier.size(56.dp), animated = wifi != null, dim = wifi == null)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when {
                            wifi == null && net.transport == Transport.CELLULAR -> "Using mobile data"
                            wifi == null -> "Not connected to WiFi"
                            else -> wifi.ssid ?: "Hidden by Android"
                        },
                        style = MaterialTheme.typography.titleLarge, color = p.textPrimary, maxLines = 1,
                    )
                    if (wifi != null) Hint("${signalQualityOf(wifi.rssi)} signal | ${wifi.band}")
                    else Hint("Connect to a WiFi network to see its details")
                }
                if (wifi != null) SignalBars(signalLevelOf(wifi.rssi))
            }
            Spacer(Modifier.height(14.dp))
            NeonButton(
                "OPEN WIFI SETTINGS", { context.openWifiSettings() }, Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Settings, filled = wifi == null, height = 48.dp,
            )
            Hint("Joining, forgetting or changing networks is done in Android's own WiFi settings. SidNet never sees or stores WiFi passwords.")
        }
        Spacer(Modifier.height(14.dp))

        LocationPermissionCard(access, Modifier.entrance(1))
        if (!access.ok) Spacer(Modifier.height(14.dp))

        if (wifi != null) {
            ExpandableCard("Connection", Icons.Rounded.Wifi, Modifier.entrance(2), subtitle = "Signal, band, speed", initiallyExpanded = true) {
                InfoRow("SSID", wifi.ssid ?: "Hidden by Android")
                InfoRow("BSSID", wifi.bssid ?: "Hidden by Android")
                InfoRow("Signal", "${wifi.rssi} dBm (${wifi.signalPercent}%)", valueColor = signalColor(wifi.rssi), copy = false)
                InfoRow("Frequency", "${wifi.frequencyMhz} MHz", copy = false)
                InfoRow("Band", wifi.band, copy = false)
                InfoRow("Channel", wifi.channel?.toString(), copy = false)
                InfoRow("Link speed", wifi.linkSpeedMbps?.let { "$it Mbps" }, copy = false)
                InfoRow("Receive link speed", wifi.rxLinkMbps?.let { "$it Mbps" }, copy = false)
                InfoRow("Transmit link speed", wifi.txLinkMbps?.let { "$it Mbps" }, copy = false)
                InfoRow("WiFi standard", wifi.standard, copy = false)
                InfoRow("Network ID", wifi.networkId?.takeIf { it >= 0 }?.toString(), copy = false)
                Hint("Link speed is the radio rate to your router. For real internet speed, run the Speed Test.")
            }
            Spacer(Modifier.height(12.dp))
        }

        if (net.connected) {
            ExpandableCard("Addressing", Icons.Rounded.Lan, Modifier.entrance(3), subtitle = "IP, gateway, subnet, DNS") {
                AddressingRows(net)
            }
            Spacer(Modifier.height(12.dp))
            ExpandableCard("Capabilities", Icons.Rounded.Shield, Modifier.entrance(4), subtitle = "What Android reports about this network") {
                CapabilityRows(net)
            }
            Spacer(Modifier.height(12.dp))
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Rounded.Dns, null, tint = p.accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("About this screen", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
            }
            Spacer(Modifier.height(6.dp))
            Hint(
                "Everything shown here is read from Android for the network you are already connected to. " +
                    "Android 10 and newer do not let apps connect, disconnect or forget WiFi networks, " +
                    "so those actions are handled by the system settings.",
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
