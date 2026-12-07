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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sidnet.app.domain.model.NetworkSnapshot
import com.sidnet.app.domain.model.Transport
import com.sidnet.app.ui.components.Divider
import com.sidnet.app.ui.components.GlassCard
import com.sidnet.app.ui.components.Hint
import com.sidnet.app.ui.components.InfoRow
import com.sidnet.app.ui.components.NeonButton
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.ui.util.LocationAccessState
import com.sidnet.app.ui.util.fmtMs

@Composable
fun signalColor(rssi: Int): Color {
    val p = MaterialTheme.sid
    return when {
        rssi >= -65 -> p.ok
        rssi >= -78 -> p.warn
        else -> p.bad
    }
}

/** Explains (and requests) the Location permission Android requires before it reveals the WiFi name. */
@Composable
fun LocationPermissionCard(access: LocationAccessState, modifier: Modifier = Modifier) {
    if (access.ok) return
    val p = MaterialTheme.sid
    GlassCard(modifier.fillMaxWidth(), glow = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocationOn, null, tint = p.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text("WiFi name is hidden by Android", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
        }
        Spacer(Modifier.height(8.dp))
        Hint(
            "Android only shows the WiFi name (SSID), router address (BSSID) and nearby networks to apps that have " +
                "Location permission, with the phone's Location switch turned on. SidNet never reads or stores your " +
                "location; the permission is used only for these WiFi details.",
        )
        Spacer(Modifier.height(12.dp))
        if (!access.permissionGranted) {
            NeonButton("ALLOW LOCATION ACCESS", access.request, Modifier.fillMaxWidth(), height = 46.dp)
        } else {
            NeonButton("TURN ON LOCATION", access.openLocationSettings, Modifier.fillMaxWidth(), height = 46.dp)
        }
        Spacer(Modifier.height(4.dp))
        Hint("You can skip this. Speed tests and all other tools work without it.")
    }
}

@Composable
fun AddressingRows(net: NetworkSnapshot) {
    InfoRow("Local IP (IPv4)", net.ipv4)
    InfoRow("Subnet mask", net.subnetMask)
    InfoRow("Prefix length", net.prefixLength?.let { "/$it" })
    InfoRow("Gateway (router)", net.gateway)
    if (net.ipv6.isNotEmpty()) net.ipv6.take(3).forEachIndexed { i, a -> InfoRow(if (i == 0) "IPv6" else "", a) } else InfoRow("IPv6", null)
    if (net.dnsServers.isEmpty()) InfoRow("DNS servers", null)
    else net.dnsServers.forEachIndexed { i, d -> InfoRow(if (i == 0) "DNS servers" else "", d) }
    InfoRow(
        "Private DNS",
        when {
            net.privateDnsActive && net.privateDnsName != null -> "On (${net.privateDnsName})"
            net.privateDnsActive -> "On (automatic)"
            else -> "Off"
        },
        copy = false,
    )
    InfoRow("Search domains", net.domains)
    InfoRow("MTU", net.mtu?.toString())
    InfoRow("Interface", net.interfaceName)
}

@Composable
fun CapabilityRows(net: NetworkSnapshot) {
    val p = MaterialTheme.sid
    net.capabilities.forEach { (name, on) ->
        Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary, modifier = Modifier.weight(1f))
            Icon(
                if (on) Icons.Rounded.Check else Icons.Rounded.Close, null,
                tint = if (on) p.ok else p.textSecondary.copy(alpha = 0.5f), modifier = Modifier.size(18.dp),
            )
        }
    }
    Divider()
    InfoRow("Reported downstream", net.downstreamKbps?.let { "${fmtMs(it / 1000.0)} Mbps (estimate)" }, copy = false)
    InfoRow("Reported upstream", net.upstreamKbps?.let { "${fmtMs(it / 1000.0)} Mbps (estimate)" }, copy = false)
    Hint("These two numbers are Android's rough estimate for the network type, not a measurement. Use the Speed Test for real speeds.")
}

fun transportTitle(net: NetworkSnapshot): String = when {
    !net.connected && net.transport == Transport.NONE -> "Offline"
    net.transport == Transport.WIFI -> "WiFi"
    net.transport == Transport.CELLULAR -> "Mobile data"
    net.transport == Transport.ETHERNET -> "Ethernet"
    else -> "Network"
}
