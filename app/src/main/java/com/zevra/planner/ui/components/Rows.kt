package com.zevra.planner.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Accent
import com.zevra.planner.ui.animations.BloomProgress
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { heading() }, style = type.titleLarge)
        if (action != null) TextButton(onAction) { Text(action) }
    }
}

@Composable
fun Quiet(text: String, modifier: Modifier = Modifier, lines: Int = 1, color: Color = scheme.onSurfaceVariant) =
    Text(text, modifier, style = type.bodyMedium, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis)

/** Small coloured word with a dot. The word carries the meaning, the colour helps you scan. */
@Composable
fun StatusTag(text: String, color: Color, modifier: Modifier = Modifier) {
    val shown by animateColorAsState(color, label = "status")
    Row(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(shown, CircleShape))
        AnimatedContent(text, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "word") { Text(it, style = type.labelMedium, color = shown) }
    }
}

@Composable
fun LinkRow(icon: ImageVector, title: String, detail: String? = null, danger: Boolean = false, onClick: () -> Unit) {
    val ink = if (danger) scheme.error else scheme.onSurface
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(22.dp), tint = ink)
        Column(Modifier.weight(1f)) {
            Text(title, style = type.bodyLarge, color = ink)
            if (detail != null) Text(detail, style = type.bodySmall, color = scheme.onSurfaceVariant)
        }
        if (!danger) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = scheme.onSurfaceVariant)
    }
}

/** Friendly empty space: a picture, one line on what goes here and a way to start. */
@Composable
fun EmptyNote(title: String, body: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    MessagePage(title, body, action, onAction, modifier) { BloomProgress(0.35f, Accent.MARIGOLD, size = 84.dp, showText = false) }
}

@Composable
fun Stars(rating: Int, modifier: Modifier = Modifier, onRate: ((Int) -> Unit)? = null) {
    Row(modifier.semantics { if (onRate == null) contentDescription = "$rating out of 5 stars" }) {
        repeat(5) { i ->
            val star = if (i < rating) Icons.Rounded.Star else Icons.Rounded.StarBorder
            if (onRate == null) Icon(star, null, Modifier.size(16.dp), tint = status.warning)
            else IconButton({ onRate(i + 1) }) { Icon(star, "${i + 1} stars", tint = status.warning) }
        }
    }
}
