package com.zevra.planner.ui.screens.team

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Event
import com.zevra.planner.model.MemberRole
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.Task
import com.zevra.planner.model.TaskStatus
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.canManagePeople
import com.zevra.planner.ui.components.ActivityList
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.AvatarRow
import com.zevra.planner.ui.components.Choice
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SectionTitle
import com.zevra.planner.ui.components.StatusTag
import com.zevra.planner.ui.dialogs.PeopleSheet
import com.zevra.planner.ui.dialogs.TaskSheet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.modifiers.tap
import com.zevra.planner.ui.myRole
import com.zevra.planner.ui.navigation.BarSpace
import com.zevra.planner.ui.navigation.EditorRoute
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type

@Composable
fun TeamScreen(vm: PlannerViewModel, data: PlannerData, go: (Any) -> Unit) {
    val events = data.events.sortedBy { it.startsAt }
    var pick by rememberSaveable { mutableStateOf<String?>(null) }
    var manage by remember { mutableStateOf<Event?>(null) }
    var open by remember { mutableStateOf<Task?>(null) }
    val shown = if (pick == null) events else events.filter { it.id == pick }
    val ids = shown.map { it.id }.toSet()
    val shared = data.tasks.filter { it.eventId in ids && !it.isDone && it.assigneeId != null }.sortedBy { it.due }
    var limit by rememberSaveable { mutableIntStateOf(10) }
    val activity = data.activity.filter { it.eventId in ids }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = BarSpace + 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        item(key = "top") {
            Column(Modifier.statusBarsPadding().padding(top = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
                Text("Team", Modifier.page().semantics { heading() }, style = type.headlineLarge)
                Choice(listOf<Event?>(null) + events, events.firstOrNull { it.id == pick }, { it?.name ?: "All events" }, inset = 20.dp) { pick = it?.id }
            }
        }
        if (events.isEmpty()) item(key = "none") { EmptyNote("No events, so no team yet", "Create an event, then invite people to help.", action = "Create event", onAction = { go(EditorRoute()) }) }
        items(shown, key = { "team-${it.id}" }) { event ->
            Column(Modifier.animateItem().page().padding(top = 12.dp)) {
                Column(Modifier.tap("Open people on ${event.name}") { manage = event }.group().padding(16.dp), Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(event.name, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); Quiet("You're ${article(event.myRole(data.me))}") }
                        AvatarRow(event.members.mapNotNull { data.person(it.personId) }, size = 38.dp)
                    }
                    val waiting = event.members.count { it.pending }
                    if (waiting > 0) StatusTag(if (waiting == 1) "1 invitation waiting" else "$waiting invitations waiting", status.warning)
                    Text(if (event.myRole(data.me).canManagePeople) "Manage people" else "See people", style = type.labelLarge)
                }
            }
        }
        if (shared.isNotEmpty()) {
            item(key = "shared-title") { SectionTitle("Who's doing what", Modifier.page().padding(top = 20.dp)) }
            items(shared.take(8), key = { "task-${it.id}" }) { task ->
                val person = data.person(task.assigneeId) ?: return@items
                Row(Modifier.animateItem().page().clip(corners.small).clickable { open = task }.padding(vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    Avatar(person.name, person.look, size = 40.dp)
                    Column(Modifier.weight(1f)) { Text(task.title, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); Quiet("${if (person.id == data.me.id) "You" else person.firstName}, ${data.event(task.eventId)?.name}") }
                    StatusTag(task.status.label, if (task.status == TaskStatus.DOING) status.info else status.warning)
                }
            }
        }
        if (activity.isNotEmpty()) {
            item(key = "activity-title") { SectionTitle("Activity", Modifier.page().padding(top = 20.dp)) }
            item(key = "activity") { ActivityList(data, activity.take(limit), Modifier.page().animateContentSize()) }
            if (activity.size > limit) item(key = "more") { TextButton({ limit += 10 }) { Text("Show more") } }
        }
    }
    // Look the event up again so role changes show while the sheet is open.
    manage?.let { e -> data.event(e.id)?.let { PeopleSheet(vm, data, it) { manage = null } } }
    open?.let { TaskSheet(vm, data, listOfNotNull(data.event(it.eventId)), it) { open = null } }
}

private fun article(role: MemberRole) = when (role) { MemberRole.OWNER -> "the owner"; MemberRole.ADMIN -> "an admin"; MemberRole.EDITOR -> "an editor"; else -> "a ${role.label.lowercase()}" }
