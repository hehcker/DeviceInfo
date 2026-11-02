package com.hehcker.deviceinfo.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.hehcker.deviceinfo.R
import com.hehcker.deviceinfo.ui.component.icon.AppIcon
import com.hehcker.deviceinfo.ui.navigation.EmphasizedEasing
import kotlinx.coroutines.delay

private val SPLASH_ICON_SIZE = 160.dp
private const val HOLD_MS = 120L
private const val FLIGHT_MS = 650
private const val BACKGROUND_FADE_END = 0.6f

class SplashHandoff(playing: Boolean) {
    var playing by mutableStateOf(playing)
        internal set
    internal var target by mutableStateOf<Rect?>(null)
}

val LocalSplashHandoff = staticCompositionLocalOf { SplashHandoff(playing = false) }

@Composable
fun Modifier.splashIconTarget(): Modifier {
    val handoff = LocalSplashHandoff.current
    return this
        .onGloballyPositioned { handoff.target = it.boundsInRoot() }
        .graphicsLayer { alpha = if (handoff.playing) 0f else 1f }
}

@Composable
fun SplashOverlay(handoff: SplashHandoff) {
    if (!handoff.playing) return

    val progress = remember { Animatable(0f) }
    val target = handoff.target
    LaunchedEffect(target != null) {
        if (target == null) return@LaunchedEffect
        delay(HOLD_MS)
        progress.animateTo(1f, tween(FLIGHT_MS, easing = EmphasizedEasing))
        handoff.playing = false
    }

    val background = colorResource(R.color.splash_background)
    val startSizePx = with(LocalDensity.current) { SPLASH_ICON_SIZE.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - (progress.value / BACKGROUND_FADE_END).coerceAtMost(1f) }
            .background(background)
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val t = progress.value
                val goal = target ?: return@graphicsLayer
                scaleX = lerp(1f, goal.width / startSizePx, t)
                scaleY = scaleX
                translationX = lerp(0f, goal.center.x - size.width / 2f, t)
                translationY = lerp(0f, goal.center.y - size.height / 2f, t)
            },
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        AppIcon(SPLASH_ICON_SIZE)
    }
}
