package com.sidnet.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sidnet.app.data.feedback.FeedbackManager
import com.sidnet.app.data.settings.ThemeMode

@Immutable
data class SidPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val accent: Color,
    val accent2: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val stroke: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val ok: Color,
    val warn: Color,
    val bad: Color,
)

val DarkPalette = SidPalette(
    isDark = true,
    background = Color(0xFF050505),
    surface = Color(0xFF111111),
    surfaceHigh = Color(0xFF1B1B1B),
    accent = Color(0xFFFF1744),
    accent2 = Color(0xFFFF4545),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA8A8B0),
    stroke = Color(0xFF2A2A2E),
    glassTop = Color(0xCC1C1C1F),
    glassBottom = Color(0xCC0D0D0E),
    ok = Color(0xFF2BD67B),
    warn = Color(0xFFFFB020),
    bad = Color(0xFFFF3B3B),
)

val LightPalette = SidPalette(
    isDark = false,
    background = Color(0xFFF8F4F4),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF0E8E8),
    accent = Color(0xFFD50032),
    accent2 = Color(0xFFE8344A),
    textPrimary = Color(0xFF161011),
    textSecondary = Color(0xFF6B6264),
    stroke = Color(0xFFE2D6D8),
    glassTop = Color(0xF2FFFFFF),
    glassBottom = Color(0xE6FBF5F5),
    ok = Color(0xFF0F9A52),
    warn = Color(0xFFB86E00),
    bad = Color(0xFFC62828),
)

@Immutable
data class MotionPrefs(val reduced: Boolean = false, val particles: Boolean = true)

val LocalPalette = staticCompositionLocalOf { DarkPalette }
val LocalMotion = staticCompositionLocalOf { MotionPrefs() }
val LocalFeedback = staticCompositionLocalOf<FeedbackManager?> { null }

/** Access the SidNet palette: `MaterialTheme.sid.accent`. */
val MaterialTheme.sid: SidPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalPalette.current

@Composable
fun SidTheme(
    mode: ThemeMode,
    reducedMotion: Boolean,
    particles: Boolean,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.accent, onPrimary = Color.White,
            secondary = p.accent2, onSecondary = Color.White,
            background = p.background, onBackground = p.textPrimary,
            surface = p.surface, onSurface = p.textPrimary,
            surfaceVariant = p.surfaceHigh, onSurfaceVariant = p.textSecondary,
            outline = p.stroke, error = p.bad,
        )
    } else {
        lightColorScheme(
            primary = p.accent, onPrimary = Color.White,
            secondary = p.accent2, onSecondary = Color.White,
            background = p.background, onBackground = p.textPrimary,
            surface = p.surface, onSurface = p.textPrimary,
            surfaceVariant = p.surfaceHigh, onSurfaceVariant = p.textSecondary,
            outline = p.stroke, error = p.bad,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(
        LocalPalette provides p,
        LocalMotion provides MotionPrefs(reducedMotion, particles),
    ) {
        MaterialTheme(colorScheme = scheme, typography = SidTypography, content = content)
    }
}
