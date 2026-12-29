package com.zevra.planner.ui.widgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.animations.countTo
import com.zevra.planner.ui.animations.growTo
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.Money
import com.zevra.planner.utils.shortDate
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

data class Slice(val label: String, val value: Long, val color: Color)

/** Tap a part, or its row in the list beside it, to see its share in the middle. */
@Composable
fun Donut(slices: List<Slice>, selected: Int?, onSelect: (Int?) -> Unit, format: (Long) -> String, modifier: Modifier = Modifier) {
    val total = slices.sumOf { it.value }
    val open = growTo(1f)
    val summary = slices.joinToString { "${it.label} ${format(it.value)}" }
    val current = selected?.let(slices::getOrNull)
    Box(modifier.aspectRatio(1f).semantics { contentDescription = "Spending by category: $summary" }, Alignment.Center) {
        val widths = slices.indices.map { animateFloatAsState(if (selected == it) 1.25f else 1f, Motion.gentle(), label = "slice").value }
        Canvas(
            Modifier.fillMaxSize().pointerInput(slices) {
                detectTapGestures { at ->
                    val dx = at.x - size.width / 2f
                    val dy = at.y - size.height / 2f
                    val r = hypot(dx, dy) / (minOf(size.width, size.height) / 2f)
                    val angle = (Math.toDegrees(atan2(dy, dx).toDouble()) + 450) % 360
                    var end = 0.0
                    val hit = slices.indexOfFirst { end += 360.0 * it.value / total; angle < end }
                    onSelect(if (r < 0.5f || r > 1.05f || hit < 0) null else hit)
                }
            },
        ) {
            val band = size.minDimension * 0.12f
            val inset = band * 0.8f
            var from = -90f
            slices.forEachIndexed { i, s ->
                val sweep = 360f * s.value / total * open
                val gap = if (slices.size > 1) 2.4f else 0f
                drawArc(
                    s.color, from + gap / 2, (sweep - gap).coerceAtLeast(0.6f), false, Offset(inset, inset),
                    Size(size.width - inset * 2, size.height - inset * 2), style = Stroke(band * widths[i]),
                )
                from += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (current == null) format(total) else format(current.value), style = type.titleLarge)
            Quiet(if (current == null) "planned" else "${(current.value * 100f / total).roundToInt()}%")
        }
    }
}

/** A thin bar that fills from the left. */
@Composable
fun FillBar(part: Float, color: Color, modifier: Modifier = Modifier, label: String = "") {
    val shown = growTo(part.coerceIn(0f, 1f))
    val track = scheme.surfaceContainerHighest
    Canvas(modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics { if (label.isNotEmpty()) contentDescription = label }) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        if (shown > 0f) drawRoundRect(color, size = Size(maxOf(size.height, size.width * shown), size.height), cornerRadius = r)
    }
}

/** Total paid over time. Drag along it to read any day. */
@Composable
fun SpendLine(points: List<Pair<LocalDate, Long>>, color: Color, format: (Long) -> String, modifier: Modifier = Modifier) {
    var picked by remember(points) { mutableIntStateOf(points.lastIndex) }
    val open = growTo(1f)
    val grid = scheme.outlineVariant
    val dot = scheme.surfaceContainer
    val at = points[picked.coerceIn(points.indices)]
    val first = points.first().first.toEpochDay()
    val span = (points.last().first.toEpochDay() - first).coerceAtLeast(1)
    val top = points.maxOf { it.second }.coerceAtLeast(1)
    Column(modifier, Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(format(at.second), style = type.titleLarge)
            Quiet("paid by ${shortDate(at.first, LocalDate.now())}")
        }
        Canvas(
            Modifier.fillMaxWidth().height(120.dp).semantics { contentDescription = "Paid so far: " + points.joinToString { "${it.first}, ${format(it.second)}" } }
                .pointerInput(points) {
                    fun pick(x: Float) { picked = points.indices.minBy { abs((points[it].first.toEpochDay() - first).toFloat() / span * size.width - x) } }
                    // Sideways only, so the page still scrolls when a finger lands on the chart.
                    detectHorizontalDragGestures(onDragStart = { pick(it.x) }) { change, _ -> change.consume(); pick(change.position.x) }
                }.pointerInput(points) {
                    detectTapGestures { at -> picked = points.indices.minBy { abs((points[it].first.toEpochDay() - first).toFloat() / span * size.width - at.x) } }
                },
        ) {
            val pad = 8.dp.toPx()
            fun place(p: Pair<LocalDate, Long>) = Offset(pad + (size.width - 2 * pad) * (p.first.toEpochDay() - first) / span, size.height - pad - (size.height - 2 * pad) * p.second / top * open)
            listOf(0f, 0.5f, 1f).forEach { val y = pad + (size.height - 2 * pad) * it; drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx()) }
            val line = Path().apply { points.forEachIndexed { i, p -> val o = place(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
            drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            val o = place(at)
            drawLine(color, Offset(o.x, pad), Offset(o.x, size.height - pad), 1.dp.toPx(), alpha = 0.4f)
            points.forEach { drawCircle(color, 3.5.dp.toPx(), place(it)) }
            drawCircle(dot, 8.dp.toPx(), o)
            drawCircle(color, 6.dp.toPx(), o)
        }
    }
}

/** An amount that counts up. Small change is hidden while it moves, then the exact amount shows. */
@Composable
fun CountMoney(minor: Long, currency: String, style: TextStyle, modifier: Modifier = Modifier) {
    val now = countTo(minor)
    Text(Money.format(if (now == minor) now else now / 100 * 100, currency), modifier, style = style)
}
