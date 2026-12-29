package com.zevra.planner.ui.modifiers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zevra.planner.ui.components.pressScale
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme

/** A tap that presses in slightly. Use on cards, where a ripple would hide the picture. */
@Composable
fun Modifier.tap(label: String? = null, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return pressScale(source).clickable(source, null, onClickLabel = label, onClick = onClick)
}

/** Keeps lines short on tablets. Pair with a centred parent. */
fun Modifier.page(max: Dp = 720.dp) = widthIn(max = max).fillMaxWidth().padding(horizontal = 20.dp)

/** The soft grey rounded box used to group rows. */
@Composable
fun Modifier.group(): Modifier = clip(corners.large).background(scheme.surfaceContainer)

/** One sideways swipe calls one action, however far the finger travels. */
@Composable
fun Modifier.swipeSideways(onRight: () -> Unit, onLeft: () -> Unit): Modifier {
    val right by rememberUpdatedState(onRight)
    val left by rememberUpdatedState(onLeft)
    return pointerInput(Unit) {
        var moved = 0f
        detectHorizontalDragGestures(onDragStart = { moved = 0f }, onDragEnd = { if (moved > 48.dp.toPx()) right() else if (moved < -48.dp.toPx()) left() }) { change, by ->
            change.consume()
            moved += by
        }
    }
}
