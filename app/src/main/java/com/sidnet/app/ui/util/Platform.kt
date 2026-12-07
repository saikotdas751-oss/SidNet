package com.sidnet.app.ui.util

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import com.sidnet.app.ui.viewmodel.rememberContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

fun Context.findActivity(): ComponentActivity {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is ComponentActivity) return c
        c = c.baseContext
    }
    throw IllegalStateException("No ComponentActivity found")
}

/**
 * Runs [block] every [intervalMs] but only while the app is visible (RESUMED).
 * Polling stops automatically in the background, which keeps battery use low.
 */
@Composable
fun RepeatWhileResumed(intervalMs: Long, key: Any? = null, block: suspend () -> Unit) {
    val owner = LocalContext.current.findActivity()
    val current by rememberUpdatedState(block)
    LaunchedEffect(owner, key) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                current()
                delay(intervalMs)
            }
        }
    }
}

class LocationAccessState(
    val permissionGranted: Boolean,
    val locationEnabled: Boolean,
    val request: () -> Unit,
    val openLocationSettings: () -> Unit,
) {
    /** True when Android will reveal WiFi name (SSID/BSSID) and nearby networks. */
    val ok: Boolean get() = permissionGranted && locationEnabled
}

@Composable
fun rememberLocationAccess(): LocationAccessState {
    val ctx = LocalContext.current
    val provider = rememberContainer().networkInfo
    val owner = ctx.findActivity()
    var tick by remember { mutableIntStateOf(0) }

    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    val perm = remember(tick) { provider.hasLocationPermission() }
    val enabled = remember(tick) { provider.isLocationEnabled() }
    return LocationAccessState(
        permissionGranted = perm,
        locationEnabled = enabled,
        request = { launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
        openLocationSettings = {
            runCatching { ctx.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        },
    )
}

fun Context.openWifiSettings() {
    val intent = Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }.onFailure {
        runCatching { startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

fun Context.shareText(title: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

fun Context.shareFile(title: String, uri: Uri, mime: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("report", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
