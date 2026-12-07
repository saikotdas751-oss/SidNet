package com.sidnet.app.data.network

import com.sidnet.app.domain.model.DiagStatus
import com.sidnet.app.domain.model.DiagStep
import com.sidnet.app.domain.model.DnsLookup
import com.sidnet.app.domain.model.IpInfo
import com.sidnet.app.domain.model.LanHost
import com.sidnet.app.domain.model.LanScanProgress
import com.sidnet.app.domain.model.NetworkSnapshot
import com.sidnet.app.domain.model.PingUpdate
import com.sidnet.app.domain.model.StabilityState
import com.sidnet.app.domain.model.Transport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private val netScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/** Runs blocking code and gives up waiting after [ms]. Returns null on timeout. */
internal suspend fun <T> blockingWithTimeout(ms: Long, block: () -> T): Result<T>? {
    val job = netScope.async { runCatching(block) }
    return withTimeoutOrNull(ms) { job.await() }
}

// ─────────────────────────── Ping ───────────────────────────

class PingTool {

    private class IcmpUnavailable : Exception()

    /** Resolves a host name or IP. Prefers IPv4. */
    suspend fun resolve(host: String): String {
        val r = blockingWithTimeout(5000) { InetAddress.getAllByName(host.trim()).toList() }
            ?: throw IOException("DNS lookup timed out")
        val list = r.getOrElse { throw IOException("Could not resolve \"$host\"") }
        val pick = list.firstOrNull { it is Inet4Address } ?: list.firstOrNull() ?: throw IOException("Could not resolve \"$host\"")
        return pick.hostAddress ?: throw IOException("Could not resolve \"$host\"")
    }

    /** Real ICMP echo through Android's own ping binary; falls back to TCP connect timing if unavailable. */
    fun ping(host: String, count: Int, intervalMs: Long = 800L): Flow<PingUpdate> = flow {
        val ip = resolve(host)
        var icmp = !ip.contains(':')
        for (i in 1..count) {
            var rtt: Double? = null
            var method = "ICMP"
            if (icmp) {
                try { rtt = icmpOnce(ip) } catch (e: IcmpUnavailable) { icmp = false }
            }
            if (!icmp) {
                method = "TCP"
                rtt = tcpOnce(ip)
            }
            emit(PingUpdate(i, rtt, method))
            if (i < count) delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    /** One quick reachability check: returns (rtt or null, method). */
    suspend fun quick(ip: String): Pair<Double?, String> = withContext(Dispatchers.IO) {
        if (!ip.contains(':')) {
            try {
                return@withContext icmpOnce(ip) to "ICMP"
            } catch (e: IcmpUnavailable) {
                // fall through to TCP
            }
        }
        tcpOnce(ip) to "TCP"
    }

    private fun icmpOnce(ip: String): Double? {
        val process = try {
            ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", ip).redirectErrorStream(true).start()
        } catch (e: IOException) {
            throw IcmpUnavailable()
        }
        try {
            val out = process.inputStream.bufferedReader().readText()
            if (!process.waitFor(4, TimeUnit.SECONDS)) return null
            val m = Regex("time[=<]\\s*([0-9.]+)\\s*ms").find(out)
            if (m != null) return m.groupValues[1].toDoubleOrNull()
            val bad = process.exitValue() >= 2 || out.contains("not permitted", true) ||
                out.contains("unknown option", true) || out.contains("usage", true)
            if (bad) throw IcmpUnavailable()
            return null // no reply
        } finally {
            process.destroy()
        }
    }

    private fun tcpOnce(ip: String): Double? {
        for (port in intArrayOf(443, 80)) {
            val t0 = System.nanoTime()
            try {
                Socket().use { it.connect(InetSocketAddress(ip, port), 2000) }
                return (System.nanoTime() - t0) / 1e6
            } catch (e: ConnectException) {
                // A refused connection still proves the host answered; use its round-trip time.
                if (e.message?.contains("refused", ignoreCase = true) == true) return (System.nanoTime() - t0) / 1e6
            } catch (e: IOException) {
                // try next port
            }
        }
        return null
    }
}

// ─────────────────────────── DNS ───────────────────────────

class DnsTool {
    suspend fun lookup(host: String): DnsLookup {
        val t0 = System.nanoTime()
        val r = blockingWithTimeout(5000) { InetAddress.getAllByName(host).mapNotNull { it.hostAddress } }
        val ms = (System.nanoTime() - t0) / 1e6
        return when {
            r == null -> DnsLookup(host, null, emptyList(), "Timed out")
            r.isFailure -> {
                val e = r.exceptionOrNull()
                DnsLookup(host, null, emptyList(), if (e is UnknownHostException) "Host not found" else (e?.message ?: "Lookup failed"))
            }
            else -> DnsLookup(host, ms, r.getOrThrow().distinct(), null)
        }
    }
}

// ─────────────────────────── Public IP ───────────────────────────

class IpInfoTool(private val client: OkHttpClient) {

    private fun JSONObject.str(key: String): String? = optString(key, "").takeIf { it.isNotBlank() && it != "null" }

    /** Only runs when the user asks for it. Uses ipwho.is (free, no account) and falls back to ipify. */
    suspend fun fetch(): IpInfo = withContext(Dispatchers.IO) {
        val c = client.newBuilder().callTimeout(8, TimeUnit.SECONDS).build()
        try {
            c.newCall(Request.Builder().url("https://ipwho.is/").build()).execute().use { r ->
                if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                val j = JSONObject(r.body?.string().orEmpty())
                if (!j.optBoolean("success", true)) throw IOException(j.optString("message", "Lookup failed"))
                IpInfo(
                    publicIp = j.str("ip"),
                    city = j.str("city"),
                    region = j.str("region"),
                    country = j.str("country"),
                    isp = j.optJSONObject("connection")?.str("isp"),
                    timezone = j.optJSONObject("timezone")?.str("id"),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                c.newCall(Request.Builder().url("https://api.ipify.org?format=json").build()).execute().use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    IpInfo(publicIp = JSONObject(r.body?.string().orEmpty()).str("ip"))
                }
            } catch (e2: CancellationException) {
                throw e2
            } catch (e2: Exception) {
                IpInfo(error = "Could not look up your public IP. Check your internet connection.")
            }
        }
    }
}

// ─────────────────────────── Connection stability ───────────────────────────

fun stabilityScore(avg: Double?, jitter: Double?, lossPercent: Double): Int {
    if (avg == null) return 0
    var s = 100.0
    s -= min(60.0, lossPercent * 3)
    s -= min(25.0, (jitter ?: 0.0) / 2)
    if (avg > 100) s -= min(15.0, (avg - 100) / 20)
    return s.roundToInt().coerceIn(0, 100)
}

class LatencyProbe(client: OkHttpClient) {
    private val http = client.newBuilder().callTimeout(1500, TimeUnit.MILLISECONDS).build()
    private val urls = listOf("https://cp.cloudflare.com/generate_204", "https://www.gstatic.com/generate_204")

    /** Round-trip time in ms of a tiny HTTPS request, or null if nothing answered. */
    fun once(): Double? {
        for (u in urls) {
            try {
                val t0 = System.nanoTime()
                http.newCall(Request.Builder().url(u).header("Cache-Control", "no-cache").build()).execute().use { r ->
                    val ms = (System.nanoTime() - t0) / 1e6
                    if (r.code in 200..299) return ms
                }
            } catch (e: IOException) {
                // try the next endpoint
            }
        }
        return null
    }
}

class StabilityTool(private val probe: LatencyProbe) {

    fun run(totalSec: Int): Flow<StabilityState> = flow {
        val lat = ArrayList<Float?>()
        var lost = 0
        emit(StabilityState(running = true, totalSec = totalSec))
        for (i in 1..totalSec) {
            val t0 = System.nanoTime()
            val ms = withContext(Dispatchers.IO) { probe.once() }
            lat.add(ms?.toFloat())
            if (ms == null) lost++
            val ok = lat.filterNotNull()
            val avg = if (ok.isEmpty()) null else ok.average()
            val jitter = if (ok.size > 1) ok.zipWithNext { a, b -> abs((a - b).toDouble()) }.average() else null
            val loss = lost * 100.0 / lat.size
            emit(
                StabilityState(
                    running = i < totalSec,
                    finished = i == totalSec,
                    elapsedSec = i,
                    totalSec = totalSec,
                    latencies = lat.toList(),
                    sent = lat.size,
                    lost = lost,
                    avgMs = avg,
                    maxMs = ok.maxOrNull()?.toDouble(),
                    jitterMs = jitter,
                    score = stabilityScore(avg, jitter, loss),
                )
            )
            val spent = (System.nanoTime() - t0) / 1_000_000
            if (i < totalSec) delay((1000 - spent).coerceAtLeast(50))
        }
    }
}

// ─────────────────────────── Diagnostics ───────────────────────────

class DiagnosticsTool(
    private val pingTool: PingTool,
    private val dnsTool: DnsTool,
    private val probe: LatencyProbe,
) {
    fun run(snapshot: () -> NetworkSnapshot): Flow<List<DiagStep>> = flow {
        val steps = mutableListOf(
            DiagStep("conn", "Network connection"),
            DiagStep("valid", "Internet validation"),
            DiagStep("signal", "WiFi signal"),
            DiagStep("gateway", "Router (gateway)"),
            DiagStep("dns", "DNS resolution"),
            DiagStep("https", "HTTPS connection"),
            DiagStep("latency", "Latency & packet loss"),
            DiagStep("extras", "VPN & data limits"),
        )
        emit(steps.toList())

        suspend fun set(id: String, status: DiagStatus, detail: String = "", advice: String? = null) {
            val i = steps.indexOfFirst { it.id == id }
            steps[i] = steps[i].copy(status = status, detail = detail, advice = advice)
            emit(steps.toList())
        }

        // 1. connection
        set("conn", DiagStatus.RUNNING)
        val snap = snapshot()
        if (!snap.connected) {
            set("conn", DiagStatus.FAIL, "No active network.", "Turn on WiFi or mobile data, then run the diagnostics again.")
            steps.filter { it.status == DiagStatus.PENDING }.forEach { set(it.id, DiagStatus.SKIP, "Skipped: no connection.") }
            return@flow
        }
        val via = when (snap.transport) {
            Transport.WIFI -> "WiFi"
            Transport.CELLULAR -> "Mobile data"
            Transport.ETHERNET -> "Ethernet"
            else -> "Other network"
        }
        set("conn", DiagStatus.PASS, "Connected via $via.")

        // 2. validation
        set("valid", DiagStatus.RUNNING)
        if (snap.validated) {
            set("valid", DiagStatus.PASS, "Android confirmed this network has working internet.")
        } else {
            set(
                "valid", DiagStatus.WARN, "Android could not confirm internet access.",
                "The network may need a login page (captive portal) or the router has no internet. Open a browser to check."
            )
        }

        // 3. signal
        set("signal", DiagStatus.RUNNING)
        val w = snap.wifi
        if (w == null) {
            set("signal", DiagStatus.SKIP, "Not connected to WiFi.")
        } else when {
            w.rssi >= -70 -> set("signal", DiagStatus.PASS, "${w.rssi} dBm (${w.signalPercent}%) on ${w.band}.")
            w.rssi >= -80 -> set("signal", DiagStatus.WARN, "${w.rssi} dBm (${w.signalPercent}%) on ${w.band}.", "Move closer to the router or remove obstacles between you and it.")
            else -> set("signal", DiagStatus.FAIL, "${w.rssi} dBm (${w.signalPercent}%) on ${w.band}.", "Signal is very weak. Move closer to the router; 5 GHz is faster but has shorter range than 2.4 GHz.")
        }

        // 4. gateway
        set("gateway", DiagStatus.RUNNING)
        val gw = snap.gateway
        if (gw == null) {
            set("gateway", DiagStatus.SKIP, "No gateway reported (normal on mobile data).")
        } else {
            val (rtt, method) = pingTool.quick(gw)
            if (rtt != null) {
                set("gateway", DiagStatus.PASS, "$gw answered in ${"%.0f".format(rtt)} ms ($method).")
            } else {
                set("gateway", DiagStatus.WARN, "$gw did not answer.", "Some routers ignore pings. If other checks fail too, restart the router.")
            }
        }

        // 5. DNS
        set("dns", DiagStatus.RUNNING)
        val dns = dnsTool.lookup("example.com")
        when {
            dns.error != null -> set("dns", DiagStatus.FAIL, "Could not resolve example.com: ${dns.error}.", "Try switching Private DNS to Automatic, or restart the router.")
            (dns.timeMs ?: 0.0) > 400 -> set("dns", DiagStatus.WARN, "Resolved in ${"%.0f".format(dns.timeMs)} ms (slow).", "A faster DNS server can make pages start loading sooner.")
            else -> set("dns", DiagStatus.PASS, "Resolved in ${"%.0f".format(dns.timeMs)} ms.")
        }

        // 6. HTTPS
        set("https", DiagStatus.RUNNING)
        val https = withContext(Dispatchers.IO) { probe.once() }
        if (https != null) {
            set("https", DiagStatus.PASS, "Secure connection worked (${"%.0f".format(https)} ms).")
        } else {
            set("https", DiagStatus.FAIL, "Could not open a secure connection to the internet.", "Check that the router is online, and that no firewall or VPN is blocking traffic.")
        }

        // 7. latency + loss
        set("latency", DiagStatus.RUNNING)
        val times = ArrayList<Double>()
        var lost = 0
        repeat(8) {
            val ms = withContext(Dispatchers.IO) { probe.once() }
            if (ms == null) lost++ else times.add(ms)
            delay(200)
        }
        if (times.isEmpty()) {
            set("latency", DiagStatus.FAIL, "All 8 test requests failed.", "The connection is down or heavily blocked.")
        } else {
            val avg = times.average()
            val detail = "Average ${"%.0f".format(avg)} ms, $lost of 8 lost."
            when {
                lost >= 2 -> set("latency", DiagStatus.FAIL, detail, "Packet loss is high. Restart the router, move closer, or try another network.")
                lost == 1 || avg > 150 -> set("latency", DiagStatus.WARN, detail, "Connection quality is uneven. Run the Connection Stability Test for a longer check.")
                else -> set("latency", DiagStatus.PASS, detail)
            }
        }

        // 8. extras
        set("extras", DiagStatus.RUNNING)
        val notes = buildList {
            if (snap.vpnActive) add("VPN is active (speeds may be lower)")
            if (snap.metered) add("connection is metered (data limits may apply)")
        }
        if (notes.isEmpty()) set("extras", DiagStatus.PASS, "No VPN, not metered.")
        else set("extras", DiagStatus.WARN, notes.joinToString("; ").replaceFirstChar { it.uppercase() } + ".")
    }
}

// ─────────────────────────── Local network scan ───────────────────────────

/**
 * Looks for devices on the SAME subnet you are connected to, using ordinary ping/TCP probes.
 * Android 10+ blocks apps from reading MAC addresses, and many devices ignore probes or are isolated
 * by the router, so the result is always a partial list. Only scan networks you are allowed to inspect.
 */
class LanScanner {

    private fun ipToLong(ip: String): Long =
        ip.split('.').fold(0L) { acc, part -> (acc shl 8) or part.toLong() }

    private fun longToIp(v: Long): String = "${(v shr 24) and 255}.${(v shr 16) and 255}.${(v shr 8) and 255}.${v and 255}"

    fun scan(snap: NetworkSnapshot): Flow<LanScanProgress> = channelFlow {
        val own = snap.ipv4 ?: throw IOException("No IPv4 address. Connect to a WiFi network first.")
        if (snap.transport != Transport.WIFI && snap.transport != Transport.ETHERNET) {
            throw IOException("Connect to a WiFi network to scan it.")
        }
        val ownL = ipToLong(own)
        val prefix = snap.prefixLength ?: 24
        val mask = if (prefix <= 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        var first = (ownL and mask) + 1
        var last = (ownL or (mask.inv() and 0xFFFFFFFFL)) - 1
        if (last - first + 1 > 254) { // big subnet: scan the /24 around this phone only
            first = (ownL and 0xFFFFFF00L) + 1
            last = first + 253
        }
        val targets = (first..last).filter { it != ownL }
        val total = targets.size

        val found = ArrayList<LanHost>()
        found.add(LanHost(own, null, isSelf = true, isGateway = own == snap.gateway, via = "This phone"))
        val done = AtomicInteger(0)
        val gate = Semaphore(40)
        send(LanScanProgress(0, total, found.toList(), false))

        coroutineScope {
            targets.forEach { t ->
                launch(Dispatchers.IO) {
                    val ip = longToIp(t)
                    val via = gate.withPermit { probeHost(ip) }
                    if (via != null) {
                        val name = blockingWithTimeout(1200) { InetAddress.getByName(ip).canonicalHostName }
                            ?.getOrNull()?.takeIf { it != ip }
                        synchronized(found) { found.add(LanHost(ip, name, false, ip == snap.gateway, via)) }
                    }
                    val d = done.incrementAndGet()
                    val list = synchronized(found) { found.sortedBy { ipToLong(it.ip) } }
                    send(LanScanProgress(d, total, list, false))
                }
            }
        }
        val list = synchronized(found) { found.sortedBy { ipToLong(it.ip) } }
        send(LanScanProgress(total, total, list, true))
    }

    private fun probeHost(ip: String): String? {
        try {
            if (InetAddress.getByName(ip).isReachable(250)) return "Ping"
        } catch (e: IOException) {
            // continue with TCP probes
        }
        for (port in intArrayOf(80, 443, 53)) {
            try {
                Socket().use { it.connect(InetSocketAddress(ip, port), 150) }
                return "TCP $port"
            } catch (e: ConnectException) {
                if (e.message?.contains("refused", ignoreCase = true) == true) return "TCP $port (closed)"
            } catch (e: IOException) {
                // no answer on this port
            }
        }
        return null
    }
}
