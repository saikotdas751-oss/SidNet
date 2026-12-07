package com.sidnet.app.ui.util

import com.sidnet.app.domain.model.Transport
import java.text.DateFormat
import java.util.Date
import java.util.Locale

fun fmtMbps(v: Double?): String = when {
    v == null -> "--"
    v >= 100 -> String.format(Locale.US, "%.0f", v)
    v >= 10 -> String.format(Locale.US, "%.1f", v)
    else -> String.format(Locale.US, "%.2f", v)
}

fun fmtMs(v: Double?): String = when {
    v == null -> "--"
    v >= 100 -> String.format(Locale.US, "%.0f", v)
    else -> String.format(Locale.US, "%.1f", v)
}

fun fmtBytes(bytes: Long): String {
    val b = bytes.toDouble()
    return when {
        b >= 1024.0 * 1024 * 1024 -> String.format(Locale.US, "%.2f GB", b / (1024.0 * 1024 * 1024))
        b >= 1024.0 * 1024 -> String.format(Locale.US, "%.1f MB", b / (1024.0 * 1024))
        b >= 1024.0 -> String.format(Locale.US, "%.0f KB", b / 1024.0)
        else -> "$bytes B"
    }
}

fun fmtDate(ts: Long): String = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ts))
fun fmtTime(ts: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ts))
fun fmtDateTime(ts: Long): String = "${fmtDate(ts)}  ${fmtTime(ts)}"

fun transportLabel(t: Transport): String = when (t) {
    Transport.WIFI -> "WiFi"
    Transport.CELLULAR -> "Mobile data"
    Transport.ETHERNET -> "Ethernet"
    Transport.OTHER -> "Other"
    Transport.NONE -> "Offline"
}
