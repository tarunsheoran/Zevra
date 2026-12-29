package com.zevra.planner.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

class SwipeAction(val label: String, val icon: ImageVector, val color: Color, val run: () -> Unit)

/**
 * Swipe right for [right], left for [left]. The row leaves the screen, then the action runs.
 * Put the given `actions` modifier on the row itself: it offers the same choices to screen readers.
 */
@Composable
fun SwipeRow(modifier: Modifier = Modifier, right: SwipeAction? = null, left: SwipeAction? = null, returns: Boolean = false, content: @Composable (actions: Modifier) -> Unit) {
    val x = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var width by remember { mutableIntStateOf(1) }
    val ready by rememberUpdatedState(right to left)
    val actions = listOfNotNull(right, left).distinctBy { it.label }.map { a -> CustomAccessibilityAction(a.label) { a.run(); true } }
    Box(modifier.onSizeChanged { width = it.width }) {
        val shown = if (x.value > 0) right else left
        if (shown != null && x.value != 0f) {
            Row(
                Modifier.matchParentSize().clip(corners.medium).background(shown.color).padding(horizontal = 22.dp),
                if (x.value > 0) Arrangement.Start else Arrangement.End, Alignment.CenterVertically,
            ) {
                val pop by animateFloatAsState(if (abs(x.value) > width * 0.32f) 1.15f else 0.85f, Motion.lively(), label = "pop")
                Icon(shown.icon, null, Modifier.graphicsLayer { scaleX = pop; scaleY = pop }, tint = scheme.surface)
                Text(shown.label, Modifier.padding(start = 10.dp), style = type.labelLarge, color = scheme.surface)
            }
        }
        Box(
            Modifier.offset { IntOffset(x.value.roundToInt(), 0) }.pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val action = if (x.value > 0) ready.first else ready.second
                        scope.launch {
                            if (action != null && abs(x.value) > width * 0.32f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (!returns) x.animateTo(if (x.value > 0) width.toFloat() else -width.toFloat(), tween(180))
                                action.run()
                            }
                            x.animateTo(0f, Motion.gentle())
                        }
                    },
                    onDragCancel = { scope.launch { x.animateTo(0f, Motion.gentle()) } },
                ) { change, amount ->
                    val next = x.value + amount
                    if ((next > 0 && ready.first != null) || (next < 0 && ready.second != null)) {
                        change.consume()
                        scope.launch { x.snapTo(next) }
                    }
                }
            },
        ) { content(Modifier.semantics { customActions = actions }) }
    }
}
