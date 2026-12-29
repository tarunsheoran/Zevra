package com.zevra.planner.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalPageScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Links an event's cover on two pages, so the card grows into the event page. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(eventId: String): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val page = LocalPageScope.current ?: return this
    return with(shared) {
        this@sharedCover.sharedBounds(rememberSharedContentState("cover-$eventId"), page)
    }
}

/** Shrinks a card slightly while it is held down. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, spring(stiffness = 700f), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, busy: Boolean = false, enabled: Boolean = true) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = 52.dp), enabled = enabled && !busy, shape = MaterialTheme.shapes.medium) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(18.dp), color = LocalContentColor.current, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(text)
    }
}

/** A round tick that draws itself. The whole 48dp area is tappable. */
@Composable
fun TaskCheck(done: Boolean, title: String, color: Color, enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val amount by animateFloatAsState(if (done) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "tick")
    val outline = MaterialTheme.colorScheme.outline
    val tick = MaterialTheme.colorScheme.surfaceContainerLowest
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .toggleable(value = done, enabled = enabled, role = Role.Checkbox) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle(it)
            }
            .semantics { contentDescription = title },
        Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) {
            drawCircle(outline, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            val a = amount.coerceIn(0f, 1.1f)
            if (a > 0f) drawCircle(color, size.minDimension / 2 * a)
            if (a > 0.4f) {
                val p = ((a - 0.4f) / 0.6f).coerceIn(0f, 1f)
                val start = Offset(size.width * 0.28f, size.height * 0.52f)
                val mid = Offset(size.width * 0.44f, size.height * 0.67f)
                val end = Offset(size.width * 0.73f, size.height * 0.36f)
                val first = (p * 2.5f).coerceAtMost(1f)
                drawLine(tick, start, start + (mid - start) * first, 2.4.dp.toPx(), StrokeCap.Round)
                if (p > 0.4f) drawLine(tick, mid, mid + (end - mid) * ((p - 0.4f) / 0.6f), 2.4.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Composable
fun OfflineBar(visible: Boolean) {
    AnimatedVisibility(visible) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 20.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.CloudOff, null, Modifier.size(18.dp))
            Text("Offline. You're seeing the last saved version.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Used for empty and error pages: says what happened and gives one thing to do. */
@Composable
fun MessagePage(title: String, body: String, action: String?, onAction: () -> Unit, modifier: Modifier = Modifier, art: @Composable () -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(32.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        art()
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onAction, Modifier.heightIn(min = 48.dp), shape = MaterialTheme.shapes.medium) { Text(action) }
        }
    }
}

@Composable
fun Skeleton(height: Dp, modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "skeleton")
    val alpha by pulse.animateFloat(0.45f, 1f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "alpha")
    val color = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(modifier.fillMaxWidth().height(height).graphicsLayer { this.alpha = alpha }.background(color, MaterialTheme.shapes.large))
}

/** A white round button that floats over a cover. */
@Composable
fun RoundButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(onClick, Modifier.size(48.dp).padding(3.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 2.dp) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(20.dp)) }
    }
}

/** Small label that sits on a cover, such as "In 12 days". */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) = HorizontalDivider(modifier, 1.dp, MaterialTheme.colorScheme.outlineVariant)
