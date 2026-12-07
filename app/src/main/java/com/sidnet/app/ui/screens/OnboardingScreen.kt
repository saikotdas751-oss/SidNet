package com.sidnet.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sidnet.app.data.feedback.Sfx
import com.sidnet.app.ui.components.AmbientBackground
import com.sidnet.app.ui.components.NeonButton
import com.sidnet.app.ui.components.SpeedGauge
import com.sidnet.app.ui.components.WifiWaves
import com.sidnet.app.ui.components.pressable
import com.sidnet.app.ui.components.neonGlow
import com.sidnet.app.ui.theme.sid
import androidx.compose.material3.Icon
import kotlinx.coroutines.launch

private data class OnbPage(val icon: ImageVector, val title: String, val body: String)

private val pages = listOf(
    OnbPage(
        Icons.Rounded.Speed, "Real speed tests",
        "SidNet downloads and uploads real data to a test server and measures it. Every number you see was actually measured on your connection - nothing is made up.",
    ),
    OnbPage(
        Icons.Rounded.Wifi, "Know your WiFi",
        "See signal strength, band, channel, link speed, IP address, gateway and DNS. Internet speed and WiFi link speed are shown separately because they are different things.",
    ),
    OnbPage(
        Icons.Rounded.Build, "Professional tools",
        "Ping, DNS, stability test, diagnostics, signal analyzer, real-time monitor, data usage and more. Everything runs on your phone.",
    ),
    OnbPage(
        Icons.Rounded.Lock, "Private by design",
        "No accounts, no ads, no tracking. History stays on your phone. Android needs Location permission only to reveal the WiFi name; SidNet never reads your location.",
    ),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val p = MaterialTheme.sid
    val state = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val last = state.currentPage == pages.size - 1

    Box(Modifier.fillMaxSize()) {
        AmbientBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (!last) {
                    Text(
                        "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = p.textSecondary,
                        modifier = Modifier.pressable(sfx = Sfx.NAV, onClick = onDone).padding(8.dp),
                    )
                } else {
                    Spacer(Modifier.height(36.dp))
                }
            }
            HorizontalPager(state, Modifier.weight(1f).fillMaxWidth()) { index ->
                val page = pages[index]
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .neonGlow(p.accent, 26.dp, 80.dp, 0.5f)
                            .size(150.dp)
                            .clip(CircleShape)
                            .background(p.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (index) {
                            0 -> SpeedGauge(mbps = 120.0, active = true, modifier = Modifier.padding(10.dp)) {}
                            1 -> WifiWaves(Modifier.size(80.dp))
                            else -> Icon(page.icon, null, tint = p.accent, modifier = Modifier.size(64.dp))
                        }
                    }
                    Spacer(Modifier.height(34.dp))
                    Text(page.title, style = MaterialTheme.typography.headlineMedium, color = p.textPrimary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Text(page.body, style = MaterialTheme.typography.bodyLarge, color = p.textSecondary, textAlign = TextAlign.Center)
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center) {
                repeat(pages.size) { i ->
                    val selected = state.currentPage == i
                    val w by animateDpAsState(if (selected) 26.dp else 8.dp, tween(300), label = "dotW")
                    val c by animateColorAsState(if (selected) p.accent else p.stroke, tween(300), label = "dotC")
                    Box(Modifier.padding(horizontal = 4.dp).size(width = w, height = 8.dp).clip(CircleShape).background(c))
                }
            }
            NeonButton(
                text = if (last) "GET STARTED" else "NEXT",
                onClick = {
                    if (last) onDone() else scope.launch { state.animateScrollToPage(state.currentPage + 1) }
                },
                modifier = Modifier.fillMaxWidth(),
                pulse = last,
                sfx = Sfx.NAV,
            )
        }
    }
}
