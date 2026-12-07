package com.sidnet.app.domain.model

// ───────────────────────── Speed test ─────────────────────────

enum class TestPhase { IDLE, INITIALIZING, FINDING_SERVER, PING, DOWNLOAD, UPLOAD, CALCULATING, DONE, ERROR, CANCELLED }

/** How long / how much data a speed test may use. Smaller = less data and battery. */
enum class TestProfile(
    val label: String,
    val durationSec: Int,
    val maxDownloadBytes: Long,
    val maxUploadBytes: Long,
    val connections: Int,
) {
    LIGHT("Light", 5, 40_000_000L, 15_000_000L, 3),
    STANDARD("Standard", 8, 120_000_000L, 40_000_000L, 4),
    THOROUGH("Thorough", 12, 250_000_000L, 80_000_000L, 6);

    /** Upper bound of data one test can use, in megabytes. */
    val maxDataMb: Int get() = ((maxDownloadBytes + maxUploadBytes) / 1_000_000L).toInt()
}

data class SpeedServer(
    val id: String,
    val name: String,
    val location: String,
    val pingUrl: String,
    val pingWithHead: Boolean,
    /** May contain {bytes}, which is replaced by the size of one download request. */
    val downloadUrl: String,
    /** null = server has no upload endpoint; the engine then uploads to the default server. */
    val uploadUrl: String?,
) {
    fun downloadRequestUrl(bytes: Long): String = downloadUrl.replace("{bytes}", bytes.toString())
}

data class SpeedTestState(
    val phase: TestPhase = TestPhase.IDLE,
    val progress: Float = 0f,
    val liveMbps: Double = 0.0,
    val pingMs: Double? = null,
    val jitterMs: Double? = null,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val serverName: String? = null,
    val serverLocation: String? = null,
    val downloadedBytes: Long = 0L,
    val uploadedBytes: Long = 0L,
    val samples: List<Float> = emptyList(),
    val error: String? = null,
) {
    val isRunning: Boolean
        get() = when (phase) {
            TestPhase.IDLE, TestPhase.DONE, TestPhase.ERROR, TestPhase.CANCELLED -> false
            else -> true
        }
}

data class SpeedTestRecord(
    val id: Long,
    val timestamp: Long,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double,
    val server: String,
    val connectionType: String,
    val downloadedBytes: Long,
    val uploadedBytes: Long,
)

// ───────────────────────── Network / WiFi ─────────────────────────

enum class Transport { WIFI, CELLULAR, ETHERNET, OTHER, NONE }

data class WifiDetails(
    val ssid: String?,
    val bssid: String?,
    val rssi: Int,
    val signalPercent: Int,
    val frequencyMhz: Int,
    val band: String,
    val channel: Int?,
    val linkSpeedMbps: Int?,
    val rxLinkMbps: Int?,
    val txLinkMbps: Int?,
    val standard: String?,
    val networkId: Int?,
    /** True when Android hides SSID/BSSID (no location permission or Location switched off). */
    val identityHidden: Boolean,
)

data class NetworkSnapshot(
    val transport: Transport = Transport.NONE,
    val connected: Boolean = false,
    val validated: Boolean = false,
    val metered: Boolean = false,
    val vpnActive: Boolean = false,
    val wifi: WifiDetails? = null,
    val ipv4: String? = null,
    val ipv6: List<String> = emptyList(),
    val gateway: String? = null,
    val prefixLength: Int? = null,
    val subnetMask: String? = null,
    val dnsServers: List<String> = emptyList(),
    val privateDnsActive: Boolean = false,
    val privateDnsName: String? = null,
    val domains: String? = null,
    val mtu: Int? = null,
    val interfaceName: String? = null,
    val downstreamKbps: Int? = null,
    val upstreamKbps: Int? = null,
    val capabilities: List<Pair<String, Boolean>> = emptyList(),
    val timestamp: Long = 0L,
)

data class ScanEntry(
    val ssid: String,
    val bssid: String,
    val rssi: Int,
    val frequencyMhz: Int,
    val band: String,
    val channel: Int?,
    val security: String,
)

// ───────────────────────── Tools ─────────────────────────

data class PingUpdate(val seq: Int, val rttMs: Double?, val method: String)

data class PingStats(
    val sent: Int,
    val received: Int,
    val minMs: Double,
    val avgMs: Double,
    val maxMs: Double,
    val jitterMs: Double,
) {
    val lossPercent: Double get() = if (sent == 0) 0.0 else (sent - received) * 100.0 / sent
}

data class DnsLookup(val host: String, val timeMs: Double?, val addresses: List<String>, val error: String?)

data class IpInfo(
    val publicIp: String? = null,
    val city: String? = null,
    val region: String? = null,
    val country: String? = null,
    val isp: String? = null,
    val timezone: String? = null,
    val error: String? = null,
)

data class StabilityState(
    val running: Boolean = false,
    val finished: Boolean = false,
    val elapsedSec: Int = 0,
    val totalSec: Int = 0,
    /** One entry per probe; null = lost / timed out. */
    val latencies: List<Float?> = emptyList(),
    val sent: Int = 0,
    val lost: Int = 0,
    val avgMs: Double? = null,
    val maxMs: Double? = null,
    val jitterMs: Double? = null,
    val score: Int? = null,
)

enum class DiagStatus { PENDING, RUNNING, PASS, WARN, FAIL, SKIP }

data class DiagStep(
    val id: String,
    val title: String,
    val status: DiagStatus = DiagStatus.PENDING,
    val detail: String = "",
    val advice: String? = null,
)

data class LanHost(val ip: String, val hostname: String?, val isSelf: Boolean, val isGateway: Boolean, val via: String)

data class LanScanProgress(val done: Int, val total: Int, val hosts: List<LanHost>, val finished: Boolean)

// ───────────────────────── Data usage ─────────────────────────

enum class UsagePeriod(val label: String, val days: Int) { TODAY("Today", 1), WEEK("7 days", 7), MONTH("30 days", 30) }

data class DayUsage(val dayStartMs: Long, val wifiBytes: Long, val mobileBytes: Long)

data class UsageReport(
    val wifiRx: Long,
    val wifiTx: Long,
    val mobileRx: Long,
    val mobileTx: Long,
    val perDay: List<DayUsage>,
    val accessGranted: Boolean,
    val sinceBootOnly: Boolean,
    val note: String?,
)
