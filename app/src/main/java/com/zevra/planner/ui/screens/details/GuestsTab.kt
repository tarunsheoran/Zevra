package com.zevra.planner.ui.screens.details

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Guest
import com.zevra.planner.model.Rsvp
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.animations.countTo
import com.zevra.planner.ui.canEditTasks
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.Choice
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SearchField
import com.zevra.planner.ui.components.StatusTag
import com.zevra.planner.ui.dialogs.GuestSheet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.guestsOf

@Composable
fun rsvpColor(rsvp: Rsvp) = when (rsvp) { Rsvp.COMING -> status.success; Rsvp.WAITING -> status.warning; Rsvp.DECLINED -> status.error }

@Composable
fun GuestsTab(here: EventScope) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Everyone") }
    var limit by rememberSaveable { mutableIntStateOf(30) }
    var editing by remember { mutableStateOf<Guest?>(null) }
    var adding by remember { mutableStateOf(false) }
    val canEdit = here.role.canEditTasks
    val sum = guestsOf(here.guests)
    val groups = here.guests.map { g -> g.group }.filter { g -> g.isNotBlank() }.distinct().sorted()
    val list = here.guests.filter { g ->
        (filter == "Everyone" || g.rsvp.label == filter || g.group == filter) && listOf(g.name, g.group, g.email, g.diet).any { t -> t.contains(query.trim(), ignoreCase = true) }
    }.sortedBy { g -> g.name }
    Column(Modifier.page(), Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            listOf(Triple("Coming", sum.coming, status.success), Triple("No reply", sum.waiting, status.warning), Triple("Not coming", sum.declined, status.error)).forEach { (label, n, color) ->
                Column(Modifier.weight(1f).group().padding(14.dp)) { Text("${countTo(n.toLong())}", style = type.headlineSmall); StatusTag(label, color) }
            }
        }
        if (here.guests.isEmpty()) EmptyNote("No guests yet", "Add people, then keep track of who's coming.", action = if (canEdit) "Add guest" else null, onAction = { adding = true })
        else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                SearchField(query, { q -> query = q }, "Search guests", Modifier.weight(1f))
                if (canEdit) FilledIconButton({ adding = true }, Modifier.size(52.dp)) { Icon(Icons.Rounded.PersonAdd, "Add guest") }
            }
            Choice(listOf("Everyone") + Rsvp.entries.map { r -> r.label } + groups, filter, { f -> f }) { f -> filter = f }
            Column(Modifier.animateContentSize(Motion.gentle()), Arrangement.spacedBy(8.dp)) {
                if (list.isEmpty()) EmptyNote("No one matches", "Try another name or filter.", action = "Clear filters", onAction = { query = ""; filter = "Everyone" })
                list.take(limit).forEach { g -> key(g.id) { GuestCard(g) { editing = g } } }
                if (list.size > limit) TextButton({ limit += 30 }, Modifier.fillMaxWidth()) { Text("Show more") }
            }
        }
    }
    if (adding) GuestSheet(here.vm, listOf(here.event), null) { adding = false }
    editing?.let { g -> GuestSheet(here.vm, listOf(here.event), g, canEdit) { editing = null } }
}

@Composable
private fun GuestCard(g: Guest, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(corners.medium).background(scheme.surfaceContainer).clickable(onClickLabel = "Open guest", onClick = onOpen).padding(12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Avatar(g.name, g.look, size = 48.dp)
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(g.name, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Quiet(listOfNotNull(g.group.ifBlank { null }, if (g.plusOnes > 0) "plus ${g.plusOnes}" else null, g.diet.ifBlank { null }).joinToString(", ").ifEmpty { "No details yet" })
        }
        Column(horizontalAlignment = Alignment.End) {
            StatusTag(if (g.arrived) "Arrived" else g.rsvp.label, if (g.arrived) status.info else rsvpColor(g.rsvp))
            if (!g.invited) Quiet("Not invited yet")
        }
    }
}
