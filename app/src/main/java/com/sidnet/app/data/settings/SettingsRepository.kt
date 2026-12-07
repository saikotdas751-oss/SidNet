package com.sidnet.app.data.settings

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sidnet.app.domain.model.TestProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.util.Locale

enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.DARK,
    val soundMaster: Boolean = true,
    val soundUi: Boolean = true,
    val soundEvents: Boolean = true,
    val volume: Float = 0.7f,
    val haptics: Boolean = true,
    val reducedMotion: Boolean = false,
    val particles: Boolean = true,
    val onboardingDone: Boolean = false,
    val serverId: String = "auto",
    val profile: TestProfile = TestProfile.STANDARD,
    /** false until the first value has been read from disk. */
    val loaded: Boolean = false,
)

private val Context.sidDataStore: DataStore<Preferences> by preferencesDataStore(name = "sidnet_settings")

class SettingsRepository(private val context: Context) {

    private object K {
        val THEME = stringPreferencesKey("theme")
        val SOUND_MASTER = booleanPreferencesKey("sound_master")
        val SOUND_UI = booleanPreferencesKey("sound_ui")
        val SOUND_EVENTS = booleanPreferencesKey("sound_events")
        val VOLUME = floatPreferencesKey("volume")
        val HAPTICS = booleanPreferencesKey("haptics")
        val REDUCED = booleanPreferencesKey("reduced_motion")
        val PARTICLES = booleanPreferencesKey("particles")
        val ONBOARDING = booleanPreferencesKey("onboarding_done")
        val SERVER = stringPreferencesKey("server_id")
        val PROFILE = stringPreferencesKey("test_profile")
    }

    val settings: Flow<AppSettings> = context.sidDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            AppSettings(
                theme = p[K.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
                soundMaster = p[K.SOUND_MASTER] ?: true,
                soundUi = p[K.SOUND_UI] ?: true,
                soundEvents = p[K.SOUND_EVENTS] ?: true,
                volume = (p[K.VOLUME] ?: 0.7f).coerceIn(0f, 1f),
                haptics = p[K.HAPTICS] ?: true,
                reducedMotion = p[K.REDUCED] ?: false,
                particles = p[K.PARTICLES] ?: true,
                onboardingDone = p[K.ONBOARDING] ?: false,
                serverId = p[K.SERVER] ?: "auto",
                profile = p[K.PROFILE]?.let { runCatching { TestProfile.valueOf(it) }.getOrNull() } ?: TestProfile.STANDARD,
                loaded = true,
            )
        }

    suspend fun setTheme(v: ThemeMode) = edit { it[K.THEME] = v.name }
    suspend fun setSoundMaster(v: Boolean) = edit { it[K.SOUND_MASTER] = v }
    suspend fun setSoundUi(v: Boolean) = edit { it[K.SOUND_UI] = v }
    suspend fun setSoundEvents(v: Boolean) = edit { it[K.SOUND_EVENTS] = v }
    suspend fun setVolume(v: Float) = edit { it[K.VOLUME] = v.coerceIn(0f, 1f) }
    suspend fun setHaptics(v: Boolean) = edit { it[K.HAPTICS] = v }
    suspend fun setReducedMotion(v: Boolean) = edit { it[K.REDUCED] = v }
    suspend fun setParticles(v: Boolean) = edit { it[K.PARTICLES] = v }
    suspend fun setOnboardingDone(v: Boolean) = edit { it[K.ONBOARDING] = v }
    suspend fun setServer(id: String) = edit { it[K.SERVER] = id }
    suspend fun setProfile(p: TestProfile) = edit { it[K.PROFILE] = p.name }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.sidDataStore.edit { block(it) }
    }
}

/** App language is kept in SharedPreferences so it can be read synchronously in attachBaseContext. */
object LocaleHelper {
    private const val PREFS = "sidnet_prefs"
    private const val KEY = "language"

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "system") ?: "system"

    fun set(context: Context, language: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language).commit()
    }

    fun wrap(base: Context): Context {
        val lang = get(base)
        if (lang == "system") return base
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
