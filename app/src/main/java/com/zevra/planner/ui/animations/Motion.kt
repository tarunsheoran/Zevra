package com.zevra.planner.ui.animations

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** One set of timings for the whole app. Compose speeds these up or skips them to match the phone's animation setting. */
object Motion {
    fun <T> gentle() = spring<T>(dampingRatio = 0.9f, stiffness = 380f)
    fun <T> lively() = spring<T>(dampingRatio = 0.7f, stiffness = 500f)
    const val CHART = 900
}

/** Counts up from zero the first time it shows, then moves between values. */
@Composable
fun countTo(target: Long): Long {
    var goal by remember { mutableStateOf(0f) }
    LaunchedEffect(target) { goal = target.toFloat() }
    val shown by animateFloatAsState(goal, tween(Motion.CHART, easing = FastOutSlowInEasing), label = "count")
    // Floats lose digits on large amounts, so the resting value is always the exact one.
    return if (shown == target.toFloat()) target else shown.toLong()
}

/** Grows from 0 to [target] when it first appears. */
@Composable
fun growTo(target: Float): Float {
    var goal by remember { mutableStateOf(0f) }
    LaunchedEffect(target) { goal = target }
    val shown by animateFloatAsState(goal, tween(Motion.CHART, easing = FastOutSlowInEasing), label = "grow")
    return shown
}
