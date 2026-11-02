package com.hehcker.deviceinfo.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.PathEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.unveilIn
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEvent

// ref: frameworks/base/core/res/res/anim/activity_{open,close}_{enter,exit}.xml

// fast_out_extra_slow_in
internal val EmphasizedEasing = PathEasing(
    Path().apply {
        moveTo(0f, 0f)
        cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
        cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
    }
)

internal val ACTIVITY_TRANSITION_OFFSET = 96.dp
internal const val MOVE_MS = 450
private const val FADE_MS = 83
private const val OPEN_FADE_DELAY_MS = 50
private const val CLOSE_FADE_DELAY_MS = 35

private fun <T> move() = tween<T>(MOVE_MS, easing = EmphasizedEasing)

fun activityOpenTransition(offsetPx: Int) = ContentTransform(
    targetContentEnter = slideInHorizontally(move()) { offsetPx } +
        fadeIn(tween(FADE_MS, OPEN_FADE_DELAY_MS, LinearEasing)),
    initialContentExit = slideOutHorizontally(move()) { -offsetPx } +
        fadeOut(tween(MOVE_MS), targetAlpha = 1f),
)

fun activityCloseTransition(offsetPx: Int) = ContentTransform(
    targetContentEnter = slideInHorizontally(move()) { -offsetPx } +
        scaleIn(move(), initialScale = 1f) +
        unveilIn(tween(MOVE_MS, easing = LinearEasing), Color.Transparent, matchParentSize = true),
    initialContentExit = slideOutHorizontally(move()) { offsetPx } +
        fadeOut(tween(FADE_MS, CLOSE_FADE_DELAY_MS, LinearEasing)),
    targetContentZIndex = -1f,
)

// ref: AOSP wm/shell/back/CrossActivityBackAnimation

internal val PREDICTIVE_BACK_MARGIN = 8.dp
internal const val PREDICTIVE_BACK_SCALE = 0.9f
internal const val PREDICTIVE_BACK_SCRIM_LIGHT = 0.2f
internal const val PREDICTIVE_BACK_SCRIM_DARK = 0.8f

internal val BackGestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

private val Hold = Easing { 0f }
private val ShrinkWithGesture = Easing { 1f - BackGestureEasing.transform(it) }

fun activityPredictiveBack(swipeEdge: Int, offsetPx: Int, marginPx: Int, scrim: Color) = ContentTransform(
    targetContentEnter = scaleIn(tween(easing = ShrinkWithGesture), PREDICTIVE_BACK_SCALE) +
        slideInHorizontally(tween(easing = Hold)) { -offsetPx } +
        unveilIn(tween(easing = Hold), scrim, matchParentSize = true),
    initialContentExit = scaleOut(tween(easing = BackGestureEasing), PREDICTIVE_BACK_SCALE) +
        slideOutHorizontally(tween(easing = BackGestureEasing)) { width ->
            if (swipeEdge == NavigationEvent.EDGE_RIGHT) 0
            else (width * (1f - PREDICTIVE_BACK_SCALE) / 2f).toInt() - marginPx
        },
)
