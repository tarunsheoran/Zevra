package com.zevra.planner.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.zevra.planner.model.Accent
import com.zevra.planner.model.Event
import com.zevra.planner.model.EventKind
import com.zevra.planner.ui.theme.AccentColors
import com.zevra.planner.ui.theme.Ink
import com.zevra.planner.ui.theme.LocalDark
import com.zevra.planner.ui.theme.colors

private fun petalPath(x: Float, y: Float, l: Float, w: Float) = Path().apply {
    moveTo(x, y)
    cubicTo(x - w * 0.75f, y - l * 0.45f, x - w * 0.45f, y - l * 0.95f, x, y - l)
    cubicTo(x + w * 0.45f, y - l * 0.95f, x + w * 0.75f, y - l * 0.45f, x, y)
    close()
}

/** Draws an event's scene in its own colours, filling any shape without stretching. Paths are built once per size. */
@Composable
fun Modifier.scene(kind: EventKind, colors: AccentColors): Modifier {
    val dark = LocalDark.current
    return drawWithCache {
        val art = kind.art
        val zoom = maxOf(size.width / 100f, size.height / 75f)
        val left = (size.width - 100f * zoom) / 2
        val top = (size.height - 75f * zoom) / 2
        val tones = mapOf(
            Tone.LIGHT to colors.petalLight, Tone.DARK to colors.petalDark,
            Tone.MARK to lerp(colors.mark, colors.cover, if (dark) 0.35f else 0.25f),
            Tone.DEEP to lerp(colors.mark, Ink, if (dark) 0.55f else 0.45f),
            Tone.PAPER to if (dark) Color(0xFFD8D8DC) else Color.White,
        )
        val shapes = art.shapes.map { tones.getValue(it.tone) to PathParser().parsePathString(it.path).toPath() }
        val outer = petalPath(art.sunX, art.sunY, 30f, 9.3f)
        val inner = petalPath(art.sunX, art.sunY, 19.8f, 6.1f)
        val sun = Offset(art.sunX, art.sunY)
        onDrawBehind {
            drawRect(colors.cover)
            clipRect {
                translate(left, top) {
                    scale(zoom, Offset.Zero) {
                        repeat(10) { rotate(it * 36f, sun) { drawPath(outer, colors.petalLight) } }
                        repeat(10) { rotate(it * 36f + 18f, sun) { drawPath(inner, colors.petalDark) } }
                        shapes.forEach { (color, path) -> drawPath(path, color) }
                    }
                }
            }
        }
    }
}

/** An event's picture: the person's own photo if they added one, otherwise the drawn scene. */
@Composable
fun EventCover(kind: EventKind, accent: Accent, photo: String?, modifier: Modifier = Modifier) {
    Box(modifier.scene(kind, accent.colors())) {
        if (photo != null) AsyncImage(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
fun EventCover(event: Event, modifier: Modifier = Modifier) = EventCover(event.kind, event.accent, event.photo, modifier)
