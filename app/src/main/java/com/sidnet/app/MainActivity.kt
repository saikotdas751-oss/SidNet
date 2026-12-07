package com.sidnet.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sidnet.app.data.settings.LocaleHelper
import com.sidnet.app.ui.MainApp
import com.sidnet.app.ui.screens.OnboardingScreen
import com.sidnet.app.ui.screens.SplashScreen
import com.sidnet.app.ui.theme.LocalFeedback
import com.sidnet.app.ui.theme.SidTheme
import com.sidnet.app.ui.theme.sid
import com.sidnet.app.ui.viewmodel.SettingsViewModel
import com.sidnet.app.ui.viewmodel.appActivityViewModel
import com.sidnet.app.ui.viewmodel.rememberContainer

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SidNetRoot() }
    }
}

@androidx.compose.runtime.Composable
private fun SidNetRoot() {
    val container = rememberContainer()
    val settings by container.settingsState.collectAsStateWithLifecycle()
    val settingsVm: SettingsViewModel = appActivityViewModel()

    SidTheme(mode = settings.theme, reducedMotion = settings.reducedMotion, particles = settings.particles) {
        CompositionLocalProvider(LocalFeedback provides container.feedback) {
            // 0 = splash, 1 = onboarding (first launch only), 2 = app
            var stage by rememberSaveable { mutableIntStateOf(0) }
            Box(Modifier.fillMaxSize().background(MaterialTheme.sid.background)) {
                AnimatedContent(
                    targetState = stage,
                    transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) },
                    label = "stage",
                ) { s ->
                    when (s) {
                        0 -> SplashScreen(
                            ready = settings.loaded,
                            onFinished = { stage = if (settings.onboardingDone) 2 else 1 },
                        )
                        1 -> OnboardingScreen(onDone = {
                            settingsVm.setOnboardingDone()
                            stage = 2
                        })
                        else -> MainApp()
                    }
                }
            }
        }
    }
}
