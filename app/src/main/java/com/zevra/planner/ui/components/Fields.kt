package com.zevra.planner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type

@Composable
fun AppField(
    value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, error: String? = null, hint: String? = null,
    lines: Int = 1, keyboard: KeyboardType = KeyboardType.Text, capital: KeyboardCapitalization = KeyboardCapitalization.Sentences,
) {
    val note = error ?: hint
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth(), label = { Text(label) }, isError = error != null,
        supportingText = if (note != null) { { Text(note) } } else null, singleLine = lines == 1, minLines = lines, maxLines = if (lines == 1) 1 else 8,
        shape = corners.medium, keyboardOptions = KeyboardOptions(capitalization = capital, keyboardType = keyboard),
    )
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth(), placeholder = { Text(hint) }, singleLine = true, shape = CircleShape,
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = { if (value.isNotEmpty()) IconButton({ onChange("") }) { Icon(Icons.Rounded.Close, "Clear search") } },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
}

/** Pick one from a short list. Scrolls sideways when it doesn't fit. */
@Composable
fun <T> Choice(options: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, inset: Dp = 0.dp, onPick: (T) -> Unit) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = inset), Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val on = option == selected
            val fill by animateColorAsState(if (on) scheme.primary else scheme.surfaceContainer, label = "fill")
            val ink by animateColorAsState(if (on) scheme.onPrimary else scheme.onSurface, label = "ink")
            Box(
                Modifier.heightIn(min = 40.dp).clip(CircleShape).background(fill).selectable(on, role = Role.RadioButton) { onPick(option) }.padding(horizontal = 16.dp),
                Alignment.Center,
            ) { Text(label(option), style = type.labelMedium, color = ink) }
        }
    }
}

/** Equal parts with a thumb that slides to the chosen one. For two to four short options. */
@Composable
fun <T> Segments(options: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, onPick: (T) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth().height(44.dp).clip(corners.medium).background(scheme.surfaceContainerHigh).padding(3.dp)) {
        val part = maxWidth / options.size
        val x by animateDpAsState(part * options.indexOf(selected).coerceAtLeast(0), Motion.gentle(), label = "thumb")
        Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(part).fillMaxHeight().shadow(1.dp, corners.small).background(scheme.surfaceContainerLowest, corners.small))
        Row(Modifier.fillMaxSize()) {
            options.forEach { option ->
                Box(Modifier.weight(1f).fillMaxHeight().clip(corners.small).selectable(option == selected, role = Role.Tab) { onPick(option) }, Alignment.Center) {
                    Text(label(option), style = type.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun SwitchRow(title: String, on: Boolean, modifier: Modifier = Modifier, detail: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).padding(horizontal = 16.dp, vertical = 10.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = type.bodyLarge)
            if (detail != null) Text(detail, style = type.bodySmall, color = scheme.onSurfaceVariant)
        }
        Switch(on, null)
    }
}
