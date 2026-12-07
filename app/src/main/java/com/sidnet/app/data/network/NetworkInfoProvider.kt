package com.sidnet.app.data.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.LinkProperties
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.sidnet.app.domain.model.NetworkSnapshot
import com.sidnet.app.domain.model.ScanEntry
import com.sidnet.app.domain.model.Transport
import com.sidnet.app.domain.model.WifiDetails
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import java.net.Inet4Address
import java.net.Inet6Address

// ───────── helpers shared with the UI ─────────

fun bandOf(freqMhz: Int): String = when {
    freqMhz in 2400..2500 -> "2.4 GHz"
    freqMhz in 4900..5895 -> "5 GHz"
    freqMhz in 5925..7125 -> "6 GHz"
    else -> "Unknown"
}

fun channelOf(freqMhz: Int): Int? = when {
    freqMhz == 2484 -> 14
    freqMhz in 2400..2500 -> (freqMhz - 2407) / 5
    freqMhz in 4900..5895 -> (freqMhz - 5000) / 5
    freqMhz in 5925..7125 -> (freqMhz - 5950) / 5
    else -> null
}

fun signalPercentOf(rssi: Int): Int = ((rssi + 100) * 2).coerceIn(0, 100)

fun signalQualityOf(rssi: Int): String = when {
    rssi >= -50 -> "Excellent"
    rssi >= -60 -> "Very good"
    rssi >= -70 -> "Good"
    rssi >= -80 -> "Weak"
    else -> "Very weak"
}

/** 0..4 bars. */
fun signalLevelOf(rssi: Int): Int = when {
    rssi >= -55 -> 4
    rssi >= -65 -> 3
    rssi >= -75 -> 2
    rssi >= -85 -> 1
    else -> 0
}

private fun maskFromPrefix(prefix: Int): String {
    val mask = if (prefix <= 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
    return "${(mask shr 24) and 255}.${(mask shr 16) and 255}.${(mask shr 8) and 255}.${mask and 255}"
}

private fun wifiStandardName(code: Int): String? = when (code) {
    1 -> "Legacy (802.11a/b/g)"
    4 -> "Wi-Fi 4 (802.11n)"
    5 -> "Wi-Fi 5 (802.11ac)"
    6 -> "Wi-Fi 6 (802.11ax)"
    7 -> "802.11ad"
    8 -> "Wi-Fi 7 (802.11be)"
    else -> null
}

/**
 * Reads connection details through Android's public APIs only. Android hides some fields
 * (WiFi name / BSSID / nearby networks) unless the app has location permission and Location
 * is switched on; in that case those fields are reported as unavailable instead of guessed.
 */
class NetworkInfoProvider(context: Context) {

    private val appContext = context.applicationContext
    private val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wm = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun isLocationEnabled(): Boolean = try {
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        LocationManagerCompat.isLocationEnabled(lm)
    } catch (e: Exception) {
        true
    }

    fun isConnected(): Boolean {
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Emits a new snapshot whenever Android reports a change. Registered only while collected. */
    fun observe(): Flow<NetworkSnapshot> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(snapshot()) }
            override fun onLost(network: Network) { trySend(snapshot()) }
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) { trySend(snapshot()) }
            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) { trySend(snapshot()) }
        }
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (e: Exception) {
            // Registration can fail on some OEM builds; polling in the ViewModel still keeps data fresh.
        }
        trySend(snapshot())
        awaitClose {
            try { cm.unregisterNetworkCallback(callback) } catch (_: Exception) { }
        }
    }.conflate()

    fun snapshot(): NetworkSnapshot {
        val net = cm.activeNetwork ?: return NetworkSnapshot()
        val caps = cm.getNetworkCapabilities(net) ?: return NetworkSnapshot()
        val lp = cm.getLinkProperties(net)

        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Transport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Transport.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Transport.ETHERNET
            else -> Transport.OTHER
        }

        var ipv4: String? = null
        var prefix: Int? = null
        val ipv6 = ArrayList<String>()
        lp?.linkAddresses?.forEach { la ->
            val a = la.address
            when (a) {
                is Inet4Address -> if (ipv4 == null) {
                    ipv4 = a.hostAddress
                    prefix = la.prefixLength
                }
                is Inet6Address -> a.hostAddress?.substringBefore('%')?.let { ipv6.add(it) }
                else -> Unit
            }
        }

        val routes = lp?.routes.orEmpty().filter { it.isDefaultRoute }
        val gateway = (routes.firstOrNull { it.gateway is Inet4Address } ?: routes.firstOrNull())
            ?.gateway?.hostAddress?.substringBefore('%')

        val privateActive = if (Build.VERSION.SDK_INT >= 28) lp?.isPrivateDnsActive ?: false else false
        val privateName = if (Build.VERSION.SDK_INT >= 28) lp?.privateDnsServerName else null
        val mtu = if (Build.VERSION.SDK_INT >= 29) lp?.mtu?.takeIf { it > 0 } else null

        val capList = listOf(
            "Internet access" to caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
            "Validated by Android" to caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            "Not metered" to caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            "Not roaming" to caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING),
            "Unrestricted" to caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED),
            "Trusted network" to caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED),
            "Captive portal detected" to caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL),
        )

        return NetworkSnapshot(
            transport = transport,
            connected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
            validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            vpnActive = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            wifi = if (transport == Transport.WIFI) readWifi() else null,
            ipv4 = ipv4,
            ipv6 = ipv6,
            gateway = gateway,
            prefixLength = prefix,
            subnetMask = prefix?.let { maskFromPrefix(it) },
            dnsServers = lp?.dnsServers.orEmpty().mapNotNull { it.hostAddress?.substringBefore('%') },
            privateDnsActive = privateActive,
            privateDnsName = privateName,
            domains = lp?.domains?.takeIf { it.isNotBlank() },
            mtu = mtu,
            interfaceName = lp?.interfaceName,
            downstreamKbps = caps.linkDownstreamBandwidthKbps.takeIf { it > 0 },
            upstreamKbps = caps.linkUpstreamBandwidthKbps.takeIf { it > 0 },
            capabilities = capList,
        )
    }

    @Suppress("DEPRECATION")
    private fun readWifi(): WifiDetails? {
        val info: WifiInfo = try { wm.connectionInfo } catch (e: SecurityException) { null } ?: return null
        val rssi = info.rssi
        if (rssi <= -127 && info.networkId == -1) return null

        val ssid = info.ssid?.removeSurrounding("\"")?.takeIf { it.isNotBlank() && it != WifiManager.UNKNOWN_SSID }
        val bssid = info.bssid?.takeIf { it.isNotBlank() && it != "02:00:00:00:00:00" }
        val freq = info.frequency

        return WifiDetails(
            ssid = ssid,
            bssid = bssid,
            rssi = rssi,
            signalPercent = signalPercentOf(rssi),
            frequencyMhz = freq,
            band = bandOf(freq),
            channel = channelOf(freq),
            linkSpeedMbps = info.linkSpeed.takeIf { it > 0 },
            rxLinkMbps = if (Build.VERSION.SDK_INT >= 29) info.rxLinkSpeedMbps.takeIf { it > 0 } else null,
            txLinkMbps = if (Build.VERSION.SDK_INT >= 29) info.txLinkSpeedMbps.takeIf { it > 0 } else null,
            standard = if (Build.VERSION.SDK_INT >= 30) wifiStandardName(info.wifiStandard) else null,
            networkId = info.networkId.takeIf { it >= 0 },
            identityHidden = ssid == null,
        )
    }

    /** Nearby networks from Android's own scan cache. Needs location permission; throttled by Android. */
    @Suppress("DEPRECATION")
    fun scanResults(): List<ScanEntry> = try {
        wm.scanResults.map { r ->
            val caps = r.capabilities.orEmpty()
            val security = when {
                caps.contains("SAE") || caps.contains("WPA3") -> "WPA3"
                caps.contains("WPA2") -> "WPA2"
                caps.contains("WPA") -> "WPA"
                caps.contains("WEP") -> "WEP"
                caps.contains("OWE") -> "Open (encrypted)"
                else -> "Open"
            }
            ScanEntry(
                ssid = r.SSID.orEmpty().ifBlank { "(hidden network)" },
                bssid = r.BSSID.orEmpty(),
                rssi = r.level,
                frequencyMhz = r.frequency,
                band = bandOf(r.frequency),
                channel = channelOf(r.frequency),
                security = security,
            )
        }.sortedByDescending { it.rssi }
    } catch (e: SecurityException) {
        emptyList()
    }

    /** Asks Android to refresh the scan list. Android limits how often this is allowed. */
    @Suppress("DEPRECATION")
    fun requestScan(): Boolean = try { wm.startScan() } catch (e: SecurityException) { false }
}
