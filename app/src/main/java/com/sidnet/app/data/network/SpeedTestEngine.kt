package com.sidnet.app.data.network

import com.sidnet.app.domain.model.SpeedServer
import com.sidnet.app.domain.model.SpeedTestState
import com.sidnet.app.domain.model.TestPhase
import com.sidnet.app.domain.model.TestProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.random.Random

/**
 * Real speed test: every number comes from bytes that were actually transferred and the time it took.
 *
 *  - Ping / jitter: timed HTTPS round trips (time until response headers arrive). The first request
 *    (DNS + TCP + TLS setup) is discarded. Jitter = mean absolute difference of consecutive pings.
 *  - Download / upload: several parallel HTTP/1.1 connections (one TCP connection each) for a fixed
 *    time. The first moments (TCP slow-start) are excluded from the final average.
 *    Mbps = bits transferred / seconds / 1,000,000.
 *  - Data use is capped by [TestProfile]; the test stops as soon as the time or byte cap is reached.
 */
class SpeedTestEngine(baseClient: OkHttpClient) {

    class TestException(message: String) : Exception(message)

    private val client: OkHttpClient = baseClient.newBuilder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .connectionPool(ConnectionPool(8, 30, TimeUnit.SECONDS))
        .build()

    private val pingClient: OkHttpClient = client.newBuilder()
        .callTimeout(3, TimeUnit.SECONDS)
        .build()

    private class PingResult(val avg: Double, val jitter: Double)
    private class TransferResult(val mbps: Double, val bytes: Long)

    fun run(selected: SpeedServer?, profile: TestProfile, isOnline: () -> Boolean): Flow<SpeedTestState> = channelFlow {
        var s = SpeedTestState(phase = TestPhase.INITIALIZING, progress = 0.02f)
        suspend fun push(n: SpeedTestState) {
            s = n
            send(n)
        }

        try {
            push(s)
            if (!isOnline()) throw TestException("No internet connection. Connect to WiFi or mobile data and try again.")

            // 2. Find server
            push(s.copy(phase = TestPhase.FINDING_SERVER, progress = 0.06f))
            val server = chooseServer(selected)
            push(s.copy(serverName = server.name, serverLocation = server.location, progress = 0.14f))

            // 3. Ping + jitter
            push(s.copy(phase = TestPhase.PING, progress = 0.15f))
            val ping = measurePing(server, 12) { i ->
                push(s.copy(progress = 0.15f + 0.10f * (i / 12f)))
            }
            push(s.copy(pingMs = ping.avg, jitterMs = ping.jitter, progress = 0.25f))

            // 4. Download
            push(s.copy(phase = TestPhase.DOWNLOAD, liveMbps = 0.0, samples = emptyList(), progress = 0.25f))
            val live = ArrayList<Float>()
            val down = transfer(false, server, profile) { mbps, frac, bytes ->
                live.add(mbps.toFloat())
                push(s.copy(liveMbps = mbps, downloadedBytes = bytes, samples = live.toList(), progress = 0.25f + 0.37f * frac))
            }
            push(s.copy(downloadMbps = down.mbps, downloadedBytes = down.bytes, liveMbps = down.mbps, progress = 0.62f))

            // 5. Upload
            live.clear()
            push(s.copy(phase = TestPhase.UPLOAD, liveMbps = 0.0, samples = emptyList(), progress = 0.62f))
            val up = transfer(true, server, profile) { mbps, frac, bytes ->
                live.add(mbps.toFloat())
                push(s.copy(liveMbps = mbps, uploadedBytes = bytes, samples = live.toList(), progress = 0.62f + 0.33f * frac))
            }
            push(s.copy(uploadMbps = up.mbps, uploadedBytes = up.bytes, liveMbps = up.mbps, progress = 0.95f))

            // 6/7. Calculate + final report
            push(s.copy(phase = TestPhase.CALCULATING, progress = 0.97f))
            push(s.copy(phase = TestPhase.DONE, progress = 1f))
        } catch (e: CancellationException) {
            throw e
        } catch (e: TestException) {
            push(s.copy(phase = TestPhase.ERROR, error = e.message))
        } catch (e: UnknownHostException) {
            push(s.copy(phase = TestPhase.ERROR, error = "Could not find the test server. Check your internet connection or DNS."))
        } catch (e: SocketTimeoutException) {
            push(s.copy(phase = TestPhase.ERROR, error = "The connection timed out. Your network may be very slow or blocked."))
        } catch (e: Exception) {
            push(s.copy(phase = TestPhase.ERROR, error = "Test failed: ${e.message ?: e.javaClass.simpleName}"))
        }
    }

    // ───────────── server selection ─────────────

    private suspend fun chooseServer(selected: SpeedServer?): SpeedServer {
        if (selected != null) {
            val ms = withContext(Dispatchers.IO) { probe(selected, 2) }
            if (ms == null) throw TestException("${selected.name} is not reachable right now. Try Auto or another server.")
            return selected
        }
        val results = coroutineScope {
            SpeedServers.all.map { sv -> async(Dispatchers.IO) { sv to probe(sv, 3) } }.awaitAll()
        }
        return results.filter { it.second != null }.minByOrNull { it.second!! }?.first
            ?: throw TestException("No test server could be reached. Check that your internet works, then try again.")
    }

    /** Median round-trip in ms over [count] requests, or null when the server never answered. */
    private fun probe(server: SpeedServer, count: Int): Double? {
        val times = ArrayList<Double>()
        repeat(count + 1) { i ->
            val ms = timedPing(server)
            if (ms != null && i > 0) times.add(ms)
        }
        if (times.isEmpty()) return null
        times.sort()
        return times[times.size / 2]
    }

    // ───────────── ping ─────────────

    private fun timedPing(server: SpeedServer): Double? = try {
        val builder = Request.Builder().url(server.pingUrl)
            .header("Cache-Control", "no-cache")
            .header("Accept-Encoding", "identity")
        if (server.pingWithHead) builder.head() else builder.get()
        val t0 = System.nanoTime()
        pingClient.newCall(builder.build()).execute().use { r ->
            val ms = (System.nanoTime() - t0) / 1e6
            if (r.isSuccessful) ms else null
        }
    } catch (e: IOException) {
        null
    }

    private suspend fun measurePing(server: SpeedServer, count: Int, onProgress: suspend (Int) -> Unit): PingResult =
        withContext(Dispatchers.IO) {
            val times = ArrayList<Double>()
            var failures = 0
            for (i in 0..count) {
                ensureActive()
                val ms = timedPing(server)
                if (ms == null) failures++ else if (i > 0) times.add(ms) // request 0 pays DNS/TCP/TLS setup
                onProgress(i)
            }
            if (times.size < 3) throw TestException("Could not measure latency ($failures requests failed).")
            val jitter = times.zipWithNext { a, b -> abs(a - b) }.average()
            PingResult(times.average(), jitter)
        }

    // ───────────── download / upload ─────────────

    private class CountingBody(
        private val size: Long,
        private val counter: AtomicLong,
        private val stop: AtomicBoolean,
    ) : RequestBody() {
        private val chunk = ByteArray(16 * 1024).also { Random.nextBytes(it) } // incompressible data

        override fun contentType() = "application/octet-stream".toMediaType()
        override fun contentLength() = size

        override fun writeTo(sink: BufferedSink) {
            var remaining = size
            while (remaining > 0) {
                if (stop.get()) throw IOException("stopped")
                val n = minOf(remaining, chunk.size.toLong()).toInt()
                sink.write(chunk, 0, n)
                sink.flush() // push to the socket so the counted bytes match what really left the phone
                counter.addAndGet(n.toLong())
                remaining -= n
            }
        }
    }

    private suspend fun transfer(
        upload: Boolean,
        server: SpeedServer,
        profile: TestProfile,
        onSample: suspend (mbps: Double, fraction: Float, bytes: Long) -> Unit,
    ): TransferResult = coroutineScope {
        val total = AtomicLong(0)
        val stop = AtomicBoolean(false)
        val calls = ConcurrentLinkedQueue<Call>()
        val failure = AtomicReference<Throwable?>(null)
        val maxBytes = if (upload) profile.maxUploadBytes else profile.maxDownloadBytes
        val uploadUrl = server.uploadUrl ?: SpeedServers.cloudflare.uploadUrl!!

        val workers = (1..profile.connections).map {
            launch(Dispatchers.IO) {
                val buf = ByteArray(64 * 1024)
                var errors = 0
                while (!stop.get() && isActive) {
                    val request = if (upload) {
                        Request.Builder().url(uploadUrl)
                            .header("Cache-Control", "no-store")
                            .post(CountingBody(UPLOAD_CHUNK, total, stop))
                            .build()
                    } else {
                        Request.Builder().url(server.downloadRequestUrl(DOWNLOAD_CHUNK))
                            .header("Cache-Control", "no-cache")
                            .header("Accept-Encoding", "identity") // no gzip: count real bytes
                            .build()
                    }
                    val call = client.newCall(request)
                    calls.add(call)
                    try {
                        call.execute().use { resp ->
                            if (!resp.isSuccessful) throw IOException("Server replied HTTP ${resp.code}")
                            if (!upload) {
                                val src = resp.body?.byteStream() ?: throw IOException("Empty response")
                                while (!stop.get()) {
                                    val n = src.read(buf)
                                    if (n < 0) break
                                    total.addAndGet(n.toLong())
                                }
                            }
                        }
                        errors = 0
                    } catch (e: IOException) {
                        if (stop.get()) break
                        failure.set(e)
                        errors++
                        if (errors >= 2) break
                    } finally {
                        calls.remove(call)
                    }
                }
            }
        }

        val start = System.nanoTime()
        val durationNs = profile.durationSec * 1_000_000_000L
        val warmupNs = if (profile.durationSec <= 5) 1_000_000_000L else 1_500_000_000L
        var lastBytes = 0L
        var lastT = start
        var ema = 0.0
        var warmBytes = -1L
        var warmT = start
        var finalNow = start
        var finalBytes = 0L

        try {
            while (true) {
                delay(200)
                val now = System.nanoTime()
                val bytes = total.get()
                val dt = (now - lastT) / 1e9
                val inst = if (dt > 0) (bytes - lastBytes) * 8.0 / dt / 1e6 else 0.0
                ema = if (ema == 0.0) inst else ema * 0.7 + inst * 0.3
                lastBytes = bytes
                lastT = now
                if (warmBytes < 0 && now - start >= warmupNs) {
                    warmBytes = bytes
                    warmT = now
                }
                val frac = ((now - start).toDouble() / durationNs).toFloat().coerceIn(0f, 1f)
                onSample(ema, frac, bytes)
                finalNow = now
                finalBytes = bytes
                val allDone = workers.all { it.isCompleted }
                if (now - start >= durationNs || bytes >= maxBytes || allDone) break
                if (bytes == 0L && now - start > 5_000_000_000L) break
            }
        } finally {
            stop.set(true)
            calls.forEach { it.cancel() }
        }
        workers.joinAll()

        if (finalBytes <= 0L) {
            throw TestException(failure.get()?.message?.let { "No data could be transferred ($it)." } ?: "No data could be transferred.")
        }
        val windowSec = (finalNow - warmT) / 1e9
        val mbps = if (warmBytes >= 0 && windowSec >= 1.0) {
            (finalBytes - warmBytes) * 8.0 / windowSec / 1e6
        } else {
            val sec = ((finalNow - start) / 1e9).coerceAtLeast(0.001)
            finalBytes * 8.0 / sec / 1e6
        }
        TransferResult(mbps, finalBytes)
    }

    private companion object {
        const val DOWNLOAD_CHUNK = 25_000_000L
        const val UPLOAD_CHUNK = 2_000_000L
    }
}
