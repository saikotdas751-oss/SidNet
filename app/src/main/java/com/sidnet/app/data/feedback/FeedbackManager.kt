package com.sidnet.app.data.feedback

import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.sidnet.app.R
import com.sidnet.app.data.settings.AppSettings
import kotlinx.coroutines.flow.StateFlow

enum class Sfx(val isUi: Boolean) {
    OPEN(false), CLICK(true), NAV(true), WIFI(false), START(false),
    COMPLETE(false), SUCCESS(false), ERROR(false), TOGGLE(true), ACHIEVEMENT(false)
}

enum class Haptic { TICK, CLICK, HEAVY }

/**
 * Plays the short, original UI sounds (res/raw/snd_*.wav, synthesized for SidNet) and haptics.
 * Everything respects the user's Settings and the phone's silent / vibrate mode.
 */
class FeedbackManager(
    private val app: Application,
    private val settings: StateFlow<AppSettings>,
) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val soundIds = HashMap<Sfx, Int>()
    private val ready = HashSet<Int>()
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) synchronized(ready) { ready.add(id) } }
        soundIds[Sfx.OPEN] = pool.load(app, R.raw.snd_open, 1)
        soundIds[Sfx.CLICK] = pool.load(app, R.raw.snd_click, 1)
        soundIds[Sfx.NAV] = pool.load(app, R.raw.snd_nav, 1)
        soundIds[Sfx.WIFI] = pool.load(app, R.raw.snd_wifi, 1)
        soundIds[Sfx.START] = pool.load(app, R.raw.snd_start, 1)
        soundIds[Sfx.COMPLETE] = pool.load(app, R.raw.snd_complete, 1)
        soundIds[Sfx.SUCCESS] = pool.load(app, R.raw.snd_success, 1)
        soundIds[Sfx.ERROR] = pool.load(app, R.raw.snd_error, 1)
        soundIds[Sfx.TOGGLE] = pool.load(app, R.raw.snd_toggle, 1)
        soundIds[Sfx.ACHIEVEMENT] = pool.load(app, R.raw.snd_achievement, 1)
    }

    /** Sound only. */
    fun play(sfx: Sfx) {
        val s = settings.value
        if (!s.soundMaster || s.volume <= 0.01f) return
        if (sfx.isUi && !s.soundUi) return
        if (!sfx.isUi && !s.soundEvents) return
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return // never disturb silent / vibrate mode
        val id = soundIds[sfx] ?: return
        if (synchronized(ready) { id !in ready }) return
        val v = s.volume * s.volume // perceptual curve
        pool.play(id, v, v, 1, 0, 1f)
    }

    /** Haptic only. */
    fun haptic(kind: Haptic) {
        if (!settings.value.haptics) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            val effect = if (Build.VERSION.SDK_INT >= 29) {
                VibrationEffect.createPredefined(
                    when (kind) {
                        Haptic.TICK -> VibrationEffect.EFFECT_TICK
                        Haptic.CLICK -> VibrationEffect.EFFECT_CLICK
                        Haptic.HEAVY -> VibrationEffect.EFFECT_HEAVY_CLICK
                    }
                )
            } else {
                VibrationEffect.createOneShot(
                    when (kind) { Haptic.TICK -> 8L; Haptic.CLICK -> 14L; Haptic.HEAVY -> 28L },
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            }
            vib.vibrate(effect)
        } catch (_: Exception) {
            // Vibration is a nicety; never crash because of it.
        }
    }

    /** Sound + haptic together (button taps, toggles, navigation). */
    fun tap(sfx: Sfx, haptic: Haptic = Haptic.TICK) {
        play(sfx)
        haptic(haptic)
    }
}
