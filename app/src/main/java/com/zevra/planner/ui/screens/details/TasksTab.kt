package com.zevra.planner.ui.screens.details

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Priority
import com.zevra.planner.model.Subtask
import com.zevra.planner.model.Task
import com.zevra.planner.model.TaskStatus
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.canEditTasks
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.Segments
import com.zevra.planner.ui.components.StatusTag
import com.zevra.planner.ui.components.SwipeAction
import com.zevra.planner.ui.components.SwipeRow
import com.zevra.planner.ui.components.TaskCheck
import com.zevra.planner.ui.dialogs.TaskSheet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.ui.widgets.MonthPager
import com.zevra.planner.utils.dueLabel
import com.zevra.planner.utils.shortDate
import java.time.LocalDate

private enum class TaskView(val label: String) { LIST("List"), BOARD("Board"), CALENDAR("Calendar") }
private const val STEP = 30

@Composable
fun TasksTab(here: EventScope) {
    var view by rememberSaveable { mutableStateOf(TaskView.LIST) }
    var sheet by remember { mutableStateOf<Task?>(null) }
    var adding by remember { mutableStateOf(false) }
    val canEdit = here.role.canEditTasks
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.page(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Segments(TaskView.entries, view, { v -> v.label }, Modifier.weight(1f)) { v -> view = v }
            if (canEdit) FilledIconButton({ adding = true }, Modifier.size(48.dp)) { Icon(Icons.Rounded.Add, "Add task") }
        }
        if (here.tasks.isEmpty()) EmptyNote("Nothing to do yet", "Add the first thing that needs doing.", action = if (canEdit) "Add task" else null, onAction = { adding = true })
        else AnimatedContent(view, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "view") { shown ->
            when (shown) {
                TaskView.LIST -> TaskList(here, canEdit) { t -> sheet = t }
                TaskView.BOARD -> TaskBoard(here.tasks, here.event, here.data, canEdit, { t, s -> here.vm.setStatus(t, s) }) { t -> sheet = t }
                TaskView.CALENDAR -> TaskCalendar(here) { t -> sheet = t }
            }
        }
    }
    if (adding) TaskSheet(here.vm, here.data, listOf(here.event), null) { adding = false }
    sheet?.let { t -> TaskSheet(here.vm, here.data, listOf(here.event), t) { sheet = null } }
}

@Composable
private fun TaskList(here: EventScope, canEdit: Boolean, onOpen: (Task) -> Unit) {
    val today = LocalDate.now()
    var limit by rememberSaveable { mutableIntStateOf(STEP) }
    val sorted = here.tasks.sortedWith(compareBy<Task> { t -> t.isDone }.thenBy(nullsLast()) { t -> t.due })
    val groups = sorted.take(limit).groupBy { t ->
        if (t.isDone) "Done" else if (t.due == null) "No date" else if (t.due < today) "Overdue" else if (t.due <= today.plusDays(7)) "Next 7 days" else "Later"
    }
    Column(Modifier.page().padding(top = 8.dp).animateContentSize(Motion.gentle())) {
        groups.forEach { (title, tasks) ->
            Text(title, Modifier.padding(top = 18.dp, bottom = 6.dp).semantics { heading() }, style = type.titleSmall, color = if (title == "Overdue") scheme.error else scheme.onSurfaceVariant)
            tasks.forEach { task ->
                key(task.id) {
                    SwipeRow(
                        Modifier.padding(vertical = 4.dp), returns = true,
                        right = if (canEdit) SwipeAction(if (task.isDone) "Reopen" else "Mark as done", if (task.isDone) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.Check, status.success) { here.vm.setStatus(task, if (task.isDone) TaskStatus.TODO else TaskStatus.DONE) } else null,
                        left = if (canEdit) SwipeAction("Delete", Icons.Rounded.Delete, status.error) { here.vm.deleteTask(task) } else null,
                    ) { actions -> TaskCard(task, here, canEdit, today, actions) { onOpen(task) } }
                }
            }
        }
        if (here.tasks.size > limit) TextButton({ limit += STEP }, Modifier.fillMaxWidth()) { Text("Show more") }
    }
}

/** Tap to unfold notes and steps. */
@Composable
private fun TaskCard(task: Task, here: EventScope, canEdit: Boolean, today: LocalDate, modifier: Modifier, onOpen: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().clip(corners.medium).background(scheme.surfaceContainer).clickable(onClickLabel = if (open) "Fold" else "Unfold") { open = !open }.animateContentSize(Motion.gentle()).padding(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TaskCheck(task.isDone, "Mark ${task.title} as ${if (task.isDone) "not done" else "done"}", here.event.accent.colors().mark, canEdit) { on -> here.vm.setStatus(task, if (on) TaskStatus.DONE else TaskStatus.TODO) }
            Column(Modifier.weight(1f).padding(vertical = 8.dp), Arrangement.spacedBy(3.dp)) {
                Text(task.title, style = type.titleMedium, color = if (task.isDone) scheme.onSurfaceVariant else scheme.onSurface, textDecoration = if (task.isDone) TextDecoration.LineThrough else null)
                TaskFacts(task, today)
            }
            here.data.person(task.assigneeId)?.let { p -> Avatar(p.name, p.look, Modifier.padding(horizontal = 12.dp), 32.dp) }
        }
        if (open) Column(Modifier.padding(start = 48.dp, end = 12.dp, bottom = 10.dp), Arrangement.spacedBy(6.dp)) {
            if (task.notes.isNotBlank()) Text(task.notes, style = type.bodyMedium)
            task.subtasks.forEach { s -> SubtaskRow(s, canEdit) { on -> here.vm.saveTask(task.copy(subtasks = task.subtasks.map { x -> if (x.id == s.id) x.copy(done = on) else x })) } }
            TextButton(onOpen, contentPadding = PaddingValues(horizontal = 4.dp)) { Text(if (canEdit) "Edit and comment" else "Open") }
        }
    }
}

@Composable
fun TaskFacts(task: Task, today: LocalDate) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!task.isDone) PriorityTag(task.priority)
        if (task.due != null && !task.isDone) Text(dueLabel(task.due, today), style = type.labelSmall, color = if (task.due < today) scheme.error else scheme.onSurfaceVariant, maxLines = 1)
        if (task.subtasks.isNotEmpty()) Text("${task.subtasks.count { it.done }}/${task.subtasks.size} steps", style = type.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
fun PriorityTag(priority: Priority) = StatusTag(priority.label, when (priority) { Priority.HIGH -> status.error; Priority.MEDIUM -> status.warning; Priority.LOW -> status.info })

@Composable
fun SubtaskRow(step: Subtask, canEdit: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(step.done, canEdit, Role.Checkbox, onValueChange = onToggle).heightIn(min = 44.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Crossfade(step.done, label = "step") { on -> Icon(if (on) Icons.Rounded.CheckCircle else Icons.Outlined.Circle, null, Modifier.size(20.dp), tint = if (on) status.success else scheme.outline) }
        Text(step.title, style = type.bodyMedium, textDecoration = if (step.done) TextDecoration.LineThrough else null)
    }
}

@Composable
private fun TaskCalendar(here: EventScope, onOpen: (Task) -> Unit) {
    val open = here.tasks.filter { t -> t.due != null && !t.isDone }
    var day by rememberSaveable { mutableStateOf(open.mapNotNull { t -> t.due }.filter { d -> d >= LocalDate.now() }.minOrNull() ?: LocalDate.now()) }
    val mark = here.event.accent.colors().mark
    Column(Modifier.page().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
        MonthPager(day, { d -> List(open.count { t -> t.due == d }) { mark } }) { d -> day = d }
        val list = open.filter { t -> t.due == day }
        if (list.isEmpty()) Quiet("Nothing due on ${shortDate(day, LocalDate.now())}", Modifier.padding(8.dp))
        else Column(Modifier.group()) { list.forEach { t -> Row(Modifier.fillMaxWidth().clickable { onOpen(t) }.padding(16.dp), Arrangement.SpaceBetween) { Text(t.title, Modifier.weight(1f), style = type.titleMedium); PriorityTag(t.priority) } } }
    }
}
