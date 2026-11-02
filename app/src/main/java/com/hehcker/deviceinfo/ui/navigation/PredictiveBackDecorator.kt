package com.hehcker.deviceinfo.ui.navigation

import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.sign

// ref: AOSP wm/shell/back/CrossActivityBackAnimation

private val DecelerateEasing = Easing { 1f - (1f - it) * (1f - it) }
private val FALLBACK_CORNER_RADIUS = 28.dp

private class PredictiveBackState {
    private var dragging = false
    private var startY = 0f
    private var progress by mutableFloatStateOf(0f)
    private var deltaY by mutableFloatStateOf(0f)

    // 1 while dragging, eases to 0 with the animation after the gesture
    private var follow by mutableFloatStateOf(0f)
    private var active by mutableStateOf(false)

    suspend fun update(state: NavigationEventTransitionState) {
        if (state is NavigationEventTransitionState.InProgress) {
            val event = state.latestEvent
            if (!dragging) {
                dragging = true
                startY = event.touchY
                active = true
            }
            follow = 1f
            progress = event.progress
            deltaY = event.touchY - startY
        } else if (dragging) {
            dragging = false
            animate(follow, 0f, animationSpec = tween(MOVE_MS, easing = EmphasizedEasing)) { value, _ ->
                follow = value
            }
            // the screen is full size again
            active = false
        }
    }

    fun GraphicsLayerScope.apply(view: View) {
        if (!active) return
        clip = true
        shape = RoundedCornerShape(view.windowCornerRadiusPx() ?: FALLBACK_CORNER_RADIUS.toPx())

        // same scale NavDisplay applies to both screens while dragging
        val scale = lerp(1f, PREDICTIVE_BACK_SCALE, BackGestureEasing.transform(progress))
        // never closer than the margin to the screen edge
        val maxShift = (size.height * (1f - scale) / 2f - PREDICTIVE_BACK_MARGIN.toPx()).coerceAtLeast(0f)
        val ratio = (abs(deltaY) / (size.height / 2f)).coerceAtMost(1f)
        // this layer is inside the scaled one
        translationY = maxShift * DecelerateEasing.transform(ratio) * sign(deltaY) * follow / scale
    }
}

@Composable
fun <T : Any> rememberPredictiveBackDecorator(): NavEntryDecorator<T> {
    val view = LocalView.current
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val state = remember { PredictiveBackState() }
    LaunchedEffect(dispatcher) {
        dispatcher?.transitionState?.collectLatest(state::update)
    }
    return remember(view, state) {
        NavEntryDecorator { entry ->
            Box(Modifier.graphicsLayer { with(state) { apply(view) } }) {
                entry.Content()
            }
        }
    }
}

// display corner radius
private fun View.windowCornerRadiusPx(): Float? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius
            ?.takeIf { it > 0 }?.toFloat()
    } else {
        null
    }
