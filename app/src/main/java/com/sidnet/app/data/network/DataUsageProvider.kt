package com.sidnet.app.data.network

import android.app.AppOpsManager
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.TrafficStats
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.sidnet.app.domain.model.DayUsage
import com.sidnet.app.domain.model.UsagePeriod
import com.sidnet.app.domain.model.UsageReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * Network usage from Android's own statistics (NetworkStatsManager).
 * Limits: the user must grant "Usage access"; Android only keeps a limited history; mobile totals
 * may be unavailable on some phones / Android versions; totals are for the whole phone, not just SidNet.
 * Without the permission only the "since last reboot" counters from TrafficStats are shown.
 */
class DataUsageProvider(context: Context) {

    private val ctx = context.applicationContext

    fun hasAccess(): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun accessSettingsIntent(): Intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    suspend fun report(period: UsagePeriod): UsageReport = withContext(Dispatchers.IO) {
        if (!hasAccess()) return@withContext sinceBoot()
        val nsm = ctx.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(period.days - 1))
        }
        var wifiRx = 0L; var wifiTx = 0L; var mobRx = 0L; var mobTx = 0L
        var mobileSeen = false
        val days = ArrayList<DayUsage>()
        repeat(period.days) {
            val from = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val to = minOf(cal.timeInMillis, System.currentTimeMillis())
            val w = bucket(nsm, ConnectivityManager.TYPE_WIFI, from, to)
            val m = bucket(nsm, ConnectivityManager.TYPE_MOBILE, from, to)
            if (w != null) { wifiRx += w.first; wifiTx += w.second }
            if (m != null) { mobRx += m.first; mobTx += m.second; mobileSeen = true }
            days.add(DayUsage(from, (w?.first ?: 0L) + (w?.second ?: 0L), (m?.first ?: 0L) + (m?.second ?: 0L)))
        }
        UsageReport(
            wifiRx = wifiRx, wifiTx = wifiTx, mobileRx = mobRx, mobileTx = mobTx,
            perDay = days, accessGranted = true, sinceBootOnly = false,
            note = if (!mobileSeen) "Android did not return mobile data statistics on this phone." else null,
        )
    }

    private fun bucket(nsm: NetworkStatsManager, type: Int, from: Long, to: Long): Pair<Long, Long>? = try {
        @Suppress("DEPRECATION")
        val b = nsm.querySummaryForDevice(type, null, from, to)
        b.rxBytes to b.txBytes
    } catch (e: Exception) {
        null
    }

    private fun sinceBoot(): UsageReport {
        val totalRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val totalTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        val mobRx = TrafficStats.getMobileRxBytes().coerceAtLeast(0L)
        val mobTx = TrafficStats.getMobileTxBytes().coerceAtLeast(0L)
        return UsageReport(
            wifiRx = (totalRx - mobRx).coerceAtLeast(0L), wifiTx = (totalTx - mobTx).coerceAtLeast(0L),
            mobileRx = mobRx, mobileTx = mobTx,
            perDay = emptyList(), accessGranted = false, sinceBootOnly = true,
            note = "Showing totals since the phone last restarted. Allow Usage access for daily history.",
        )
    }
}

/** Live device-wide byte counters (used by the real-time monitor). */
class TrafficReader {
    fun totals(): Pair<Long, Long> = TrafficStats.getTotalRxBytes() to TrafficStats.getTotalTxBytes()
    fun supported(): Boolean = TrafficStats.getTotalRxBytes() != TrafficStats.UNSUPPORTED.toLong()
}
