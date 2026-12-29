package com.zevra.planner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Accent
import com.zevra.planner.model.Person
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type

private val skins = listOf(Color(0xFFE3B793), Color(0xFFC98F68), Color(0xFFF0CDB0), Color(0xFF8D5B40), Color(0xFFD9A57C), Color(0xFFB47B56))
private val hairs = listOf(Color(0xFF2F2A2A), Color(0xFF6B4A3A), Color(0xFF3A3A3E), Color(0xFF241F1F), Color(0xFF8A5A3C), Color(0xFF4A4A50))

/** A drawn portrait. [look] sets hair, skin and colour, so a person looks the same everywhere. */
@Composable
fun Avatar(name: String, look: Int, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val n = Math.floorMod(look, 6)
    val colors = Accent.entries[n].colors()
    Canvas(modifier.size(size).clip(CircleShape).background(colors.cover).semantics { contentDescription = name }) {
        val u = this.size.minDimension / 48f
        val hair = hairs[n]
        val skin = skins[n]
        fun at(x: Float, y: Float) = Offset(x * u, y * u)
        if (n % 2 == 0) drawRoundRect(hair, at(12.5f, 9f), Size(23f * u, 25f * u), CornerRadius(11f * u))
        drawRoundRect(lerp(colors.mark, colors.cover, 0.15f), at(8f, 33f), Size(32f * u, 24f * u), CornerRadius(13f * u))
        drawRoundRect(skin, at(20.5f, 26f), Size(7f * u, 11f * u), CornerRadius(3.5f * u))
        drawOval(skin, at(15.5f, 12f), Size(17f * u, 20f * u))
        val top = Path().apply {
            moveTo(14.6f * u, 21f * u)
            cubicTo(13f * u, 7f * u, 35f * u, 7f * u, 33.4f * u, 21f * u)
            if (n == 1 || n == 4) cubicTo(30f * u, 17f * u, 22f * u, 18f * u, 14.6f * u, 21f * u)
            else cubicTo(30f * u, 14f * u, 19f * u, 14f * u, 14.6f * u, 21f * u)
            close()
        }
        drawPath(top, hair)
        if (n == 5) drawCircle(hair, 5f * u, at(24f, 8f))
    }
}

/** Overlapping faces, with a count for the rest. */
@Composable
fun AvatarRow(people: List<Person>, modifier: Modifier = Modifier, size: Dp = 32.dp, max: Int = 4) {
    val names = people.joinToString { it.firstName }
    Row(modifier.clearAndSetSemantics { contentDescription = names }, Arrangement.spacedBy(-size * 0.28f)) {
        people.take(max).forEach { Avatar(it.name, it.look, Modifier.border(2.dp, scheme.background, CircleShape), size) }
        if (people.size > max) {
            Box(Modifier.size(size).clip(CircleShape).background(scheme.surfaceContainerHigh).border(2.dp, scheme.background, CircleShape), Alignment.Center) {
                Text("+${people.size - max}", style = type.labelSmall)
            }
        }
    }
}
