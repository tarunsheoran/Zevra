package com.zevra.planner.ui.animations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Accent
import com.zevra.planner.ui.theme.AccentColors
import com.zevra.planner.ui.theme.colors
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** A petal pointing up from [center], [length] long and [width] at its widest. */
private fun petal(center: Offset, length: Float, width: Float) = Path().apply {
    moveTo(center.x, center.y)
    cubicTo(center.x - width * 0.75f, center.y - length * 0.45f, center.x - width * 0.45f, center.y - length * 0.95f, center.x, center.y - length)
    cubicTo(center.x + width * 0.45f, center.y - length * 0.95f, center.x + width * 0.75f, center.y - length * 0.45f, center.x, center.y)
    close()
}

/**
 * The cover every event gets: a flower whose petal count and angle come from the event's own id,
 * so events look different from each other. [bloom] opens it from 0 to 1. Move [focus] right when text sits on the left.
 */
fun Modifier.petalCover(colors: AccentColors, seed: String, focus: Float = 0.5f, bloom: () -> Float = { 1f }): Modifier = drawWithCache {
    val hash = seed.hashCode()
    val petals = 9 + Math.floorMod(hash, 5)
    val turn = Math.floorMod(hash / 7, 40).toFloat()
    val center = Offset(size.width * focus, size.height * 0.5f)
    val reach = minOf(size.width * 0.62f, size.height * 1.05f)
    val rings = listOf(1f, 0.72f, 0.46f).mapIndexed { i, part ->
        val length = reach * part
        Triple(petal(center, length, length * 3.1f / petals), if (i % 2 == 0) colors.petalLight else colors.petalDark, i * 180f / petals)
    }
    onDrawBehind {
        drawRect(colors.cover)
        val open = bloom()
        rings.forEachIndexed { i, (path, color, offset) ->
            scale(0.35f + 0.65f * open, center) {
                repeat(petals) { n ->
                    rotate(turn + offset + n * 360f / petals - (1f - open) * (24f + i * 14f), center) { drawPath(path, color) }
                }
            }
        }
        drawCircle(colors.cover, reach * 0.13f * open, center)
    }
}

/** Opens the flower once when a page appears. Follows the phone's "remove animations" setting. */
@Composable
fun rememberBloom(): () -> Float {
    val bloom = remember { Animatable(0f) }
    LaunchedEffect(Unit) { bloom.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    return { bloom.value }
}

private const val PROGRESS_PETALS = 12

/** Progress as a flower: petals colour in as the checklist gets done. */
@Composable
fun BloomProgress(progress: Float, accent: Accent, modifier: Modifier = Modifier, size: Dp = 88.dp, showText: Boolean = true, center: Color = MaterialTheme.colorScheme.surface) {
    val colors = accent.colors()
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val shown by animateFloatAsState(progress, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow), label = "progress")
    val percent = (progress * 100).roundToInt()
    Box(modifier.size(size).clearAndSetSemantics { contentDescription = "$percent percent done" }, Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val c = this.center
            val length = this.size.minDimension / 2
            val path = petal(c, length, length * 0.42f)
            repeat(PROGRESS_PETALS) { i ->
                rotate(i * 360f / PROGRESS_PETALS, c) {
                    drawPath(path, track)
                    val fill = (shown * PROGRESS_PETALS - i).coerceIn(0f, 1f)
                    if (fill > 0f) scale(fill, c) { drawPath(path, colors.mark) }
                }
            }
        }
        if (showText) {
            Canvas(Modifier.size(size * 0.5f)) { drawCircle(center) }
            Text("$percent%", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Petals drift down once when the last task is ticked. Never blocks touches. */
@Composable
fun PetalShower(trigger: Int, accent: Accent, modifier: Modifier = Modifier) {
    if (trigger == 0) return
    val colors = accent.colors()
    val time = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        time.snapTo(0f)
        time.animateTo(1f, tween(2200, easing = FastOutSlowInEasing))
    }
    val pieces = remember(trigger) {
        val random = kotlin.random.Random(trigger)
        List(36) { floatArrayOf(random.nextFloat(), random.nextFloat() * 0.35f, random.nextFloat() * 360f, 0.6f + random.nextFloat() * 0.8f) }
    }
    Canvas(modifier.clearAndSetSemantics { }) {
        val t = time.value
        if (t >= 1f) return@Canvas
        pieces.forEachIndexed { i, (x, delay, angle, scaleBy) ->
            val local = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
            if (local > 0f) {
                val at = Offset(size.width * x + 40f * kotlin.math.sin(local * 6f + i), -40f + (size.height * 0.8f) * local)
                val length = 18.dp.toPx() * scaleBy
                rotate(angle + local * 220f, at) {
                    drawPath(petal(at, length, length * 0.6f), if (i % 2 == 0) colors.mark else colors.petalLight, alpha = 1f - local * local)
                }
            }
        }
    }
}
