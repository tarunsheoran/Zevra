package com.zevra.planner.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Event
import com.zevra.planner.model.PlannerData
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.ago
import com.zevra.planner.utils.mentions
import java.time.LocalDateTime

/** Comments on a whole event, or on one task. Typing @ offers the people on the team. */
@Composable
fun Comments(vm: PlannerViewModel, data: PlannerData, event: Event, taskId: String?) {
    val list = data.comments.filter { it.eventId == event.id && (taskId == null || it.taskId == taskId) }.sortedBy { it.at }
    val team = event.members.mapNotNull { data.person(it.personId) }
    val now = LocalDateTime.now()
    var text by rememberSaveable { mutableStateOf("") }
    val typed = Regex("""@(\w*)$""").find(text)?.groupValues?.get(1)
    val offers = if (typed == null) emptyList() else team.filter { it.id != data.me.id && it.firstName.startsWith(typed, ignoreCase = true) }
    fun send() { if (text.isNotBlank()) { vm.comment(event.id, text, taskId); text = "" } }
    Column(Modifier.animateContentSize(), Arrangement.spacedBy(12.dp)) {
        if (list.isEmpty()) Quiet("No comments yet. Say hello, or type @ to mention someone.", lines = 2)
        list.forEach { c ->
            val person = data.person(c.authorId) ?: return@forEach
            key(c.id) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(person.name, person.look, size = 36.dp)
                    Column(Modifier.weight(1f).clip(corners.medium).background(scheme.surfaceContainer).padding(12.dp), Arrangement.spacedBy(4.dp)) {
                        Text("${if (person.id == data.me.id) "You" else person.firstName}, ${ago(c.at, now).replaceFirstChar { it.lowercase() }}", style = type.labelMedium, color = scheme.onSurfaceVariant)
                        Text(withMentions(c.text, team.map { it.firstName }, event.accent.colors().mark), style = type.bodyLarge)
                    }
                }
            }
        }
        if (offers.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            offers.forEach { p -> SuggestionChip({ text = text.dropLast(typed.orEmpty().length) + p.firstName + " " }, { Text(p.name) }) }
        }
        OutlinedTextField(
            text, { text = it }, Modifier.fillMaxWidth(), placeholder = { Text("Add a comment") }, shape = corners.large, maxLines = 4,
            trailingIcon = { IconButton(::send, enabled = text.isNotBlank()) { Icon(Icons.AutoMirrored.Rounded.Send, "Send comment") } },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }
}

private fun withMentions(text: String, names: List<String>, color: Color) = buildAnnotatedString {
    append(text)
    mentions(text, names).forEach { addStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold), it.first, it.last + 1) }
}
