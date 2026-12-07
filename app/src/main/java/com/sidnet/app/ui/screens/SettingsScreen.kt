package com.sidnet.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sidnet.app.BuildConfig
import com.sidnet.app.R
import com.sidnet.app.data.settings.LocaleHelper
import com.sidnet.app.data.settings.ThemeMode
import com.sidnet.app.ui.components.ChipRow
import com.sidnet.app.ui.components.GlassCard
import com.sidnet.app.ui.components.Hint
import com.sidnet.app.ui.components.InfoRow
import com.sidnet.app.ui.components.NeonButton
import com.sidnet.app.ui.components.ScreenScaffold
import com.sidnet.app.ui.components.SectionTitle
import com.sidnet.app.ui.components.SettingToggleRow
import com.sidnet.app.ui.components.entrance
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.ui.util.findActivity
import com.sidnet.app.ui.viewmodel.SettingsViewModel
import com.sidnet.app.ui.viewmodel.appActivityViewModel

private val LANGS = listOf("system" to "System", "en" to "English", "bn" to "বাংলা")

@Composable
fun SettingsScreen() {
    val p = MaterialTheme.sid
    val context = LocalContext.current
    val vm: SettingsViewModel = appActivityViewModel()
    val s by vm.settings.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }

    ScreenScaffold(title = stringResource(R.string.title_settings)) {
        SectionTitle(stringResource(R.string.settings_appearance))
        GlassCard(Modifier.fillMaxWidth().entrance(0)) {
            Text("Theme", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Spacer(Modifier.height(8.dp))
            val modes = listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.SYSTEM)
            ChipRow(listOf("Black + Neon", "Light", "System"), modes.indexOf(s.theme).coerceAtLeast(0), { vm.setTheme(modes[it]) })
            Spacer(Modifier.height(8.dp))
            SettingToggleRow(Icons.Rounded.Animation, "Reduce motion", "Turns off most animations to save battery", s.reducedMotion) { vm.setReducedMotion(it) }
            SettingToggleRow(Icons.Rounded.AutoAwesome, "Background particles", "Floating glow dots", s.particles, enabled = !s.reducedMotion) { vm.setParticles(it) }
        }
        Spacer(Modifier.height(14.dp))

        SectionTitle(stringResource(R.string.settings_sound))
        GlassCard(Modifier.fillMaxWidth().entrance(1)) {
            SettingToggleRow(Icons.Rounded.VolumeUp, "Sound", "Master switch for all sounds", s.soundMaster) { vm.setSoundMaster(it) }
            SettingToggleRow(Icons.Rounded.TouchApp, "Interface sounds", "Taps and navigation", s.soundUi, enabled = s.soundMaster) { vm.setSoundUi(it) }
            SettingToggleRow(Icons.Rounded.MusicNote, "Event sounds", "Test start, finish and results", s.soundEvents, enabled = s.soundMaster) { vm.setSoundEvents(it) }
            SettingToggleRow(Icons.Rounded.Vibration, "Haptics", "Gentle vibration feedback", s.haptics) { vm.setHaptics(it) }
            Spacer(Modifier.height(6.dp))
            Text("Volume ${(s.volume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Slider(
                value = s.volume, onValueChange = { vm.setVolume(it) }, enabled = s.soundMaster,
                colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.stroke),
            )
            Hint("Sounds follow your phone's silent and vibrate modes.")
        }
        Spacer(Modifier.height(14.dp))

        SectionTitle(stringResource(R.string.settings_language))
        GlassCard(Modifier.fillMaxWidth().entrance(2)) {
            val current = LocaleHelper.get(context)
            ChipRow(LANGS.map { it.second }, LANGS.indexOfFirst { it.first == current }.coerceAtLeast(0), { i ->
                val code = LANGS[i].first
                if (code != current) {
                    LocaleHelper.set(context, code)
                    context.findActivity().recreate()
                }
            })
            Spacer(Modifier.height(6.dp))
            Hint(stringResource(R.string.language_changed_hint))
        }
        Spacer(Modifier.height(14.dp))

        SectionTitle(stringResource(R.string.settings_data))
        GlassCard(Modifier.fillMaxWidth().entrance(3)) {
            Hint("Your speed test history is stored only on this phone.")
            Spacer(Modifier.height(10.dp))
            NeonButton(
                if (cleared) "HISTORY CLEARED" else "CLEAR HISTORY", { confirmClear = true }, Modifier.fillMaxWidth(),
                icon = Icons.Rounded.DeleteForever, filled = false, height = 48.dp,
            )
        }
        Spacer(Modifier.height(14.dp))

        SectionTitle(stringResource(R.string.settings_about))
        GlassCard(Modifier.fillMaxWidth().entrance(4)) {
            InfoRow("Version", BuildConfig.VERSION_NAME, copy = false)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonButton("PRIVACY", { showPrivacy = true }, Modifier.weight(1f), icon = Icons.Rounded.PrivacyTip, filled = false, height = 46.dp)
                NeonButton("ABOUT", { showAbout = true }, Modifier.weight(1f), icon = Icons.Rounded.Info, filled = false, height = 46.dp)
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = p.surfaceHigh,
            title = { Text("Clear all history?", color = p.textPrimary) },
            text = { Text("This permanently deletes every saved speed test from this phone. It cannot be undone.", color = p.textSecondary) },
            confirmButton = { TextButton(onClick = { vm.clearHistory(); cleared = true; confirmClear = false }) { Text("DELETE ALL", color = p.accent) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("CANCEL", color = p.textSecondary) } },
        )
    }
    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            containerColor = p.surfaceHigh,
            title = { Text("Privacy policy", color = p.textPrimary) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "SidNet has no accounts, no ads, no analytics and no tracking.\n\n" +
                            "Stored on your phone only: your settings and your speed test history.\n\n" +
                            "Network requests: speed tests transfer test data with Cloudflare and Hetzner public servers. " +
                            "Ping, DNS and stability tools contact the hosts you choose or well-known public hosts. " +
                            "IP Info contacts ipwho.is (or ipify) only when you tap Fetch; those services see your public IP address.\n\n" +
                            "Permissions: Location is used only because Android requires it to reveal the WiFi name and nearby networks. " +
                            "SidNet never reads or stores your location. Usage Access is optional and used only for the Data Usage screen.\n\n" +
                            "SidNet never reads, shows or stores WiFi passwords.\n\n" +
                            "Local network scan only checks your own subnet, only after you confirm you are authorized, and results are never saved or sent anywhere.",
                        color = p.textSecondary, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text("CLOSE", color = p.accent) } },
        )
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = p.surfaceHigh,
            title = { Text("SidNet ${BuildConfig.VERSION_NAME}", color = p.textPrimary) },
            text = {
                Text(
                    "WiFi Speed Test & Network Manager.\n\nEvery number is measured on your own connection. " +
                        "Free and open, with no paid services. Android limits what apps may see or change about WiFi, " +
                        "so some details can show as not available.",
                    color = p.textSecondary, style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("CLOSE", color = p.accent) } },
        )
    }
}
