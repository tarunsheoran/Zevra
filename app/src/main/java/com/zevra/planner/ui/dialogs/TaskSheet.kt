package com.zevra.planner.ui.dialogs

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Event
import com.zevra.planner.model.Person
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.Priority
import com.zevra.planner.model.Subtask
import com.zevra.planner.model.Task
import com.zevra.planner.model.TaskStatus
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.canEditTasks
import com.zevra.planner.ui.components.AppField
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.Choice
import com.zevra.planner.ui.components.Comments
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.components.Segments
import com.zevra.planner.ui.myRole
import com.zevra.planner.ui.screens.details.SubtaskRow
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type

/** Adds a task, or edits [task]. With several [events], the person picks which one it belongs to. */
@Composable
fun TaskSheet(vm: PlannerViewModel, data: PlannerData, events: List<Event>, task: Task?, onClosed: () -> Unit) {
    // Read the live copy so steps ticked here stay in step with the list behind.
    var event by remember { mutableStateOf(events.first()) }
    var draft by remember { mutableStateOf(task ?: Task(PlannerViewModel.newId(), events.first().id, "")) }
    var step by remember { mutableStateOf("") }
    val canEdit = event.myRole(data.me).canEditTasks
    fun addStep() { if (step.isNotBlank()) { draft = draft.copy(subtasks = draft.subtasks + Subtask(PlannerViewModel.newId(), step.trim())); step = "" } }
    AppSheet(if (task == null) "Add a task" else if (canEdit) "Edit task" else "Task", onClosed) { close ->
        if (task == null && events.size > 1) Choice(events, event, { it.name }) { event = it; draft = draft.copy(eventId = it.id, assigneeId = null) }
        if (!canEdit) {
            Text(draft.title, style = type.titleLarge)
            if (draft.notes.isNotBlank()) Text(draft.notes, style = type.bodyLarge)
        } else {
            AppField(draft.title, { draft = draft.copy(title = it.take(140)) }, "What needs doing?")
            Label("Status")
            Segments(TaskStatus.entries, draft.status, { it.label }) { draft = draft.copy(status = it) }
            Label("Priority")
            Segments(Priority.entries, draft.priority, { it.label }) { draft = draft.copy(priority = it) }
            DateButton("Add due date", draft.due, onClear = { draft = draft.copy(due = null) }) { draft = draft.copy(due = it) }
            Label("Who's on it?")
            PersonPicker(event.members.filter { !it.pending }.mapNotNull { data.person(it.personId) }, draft.assigneeId) { draft = draft.copy(assigneeId = it) }
            AppField(draft.notes, { draft = draft.copy(notes = it) }, "Notes", lines = 2)
            Label("Steps")
        }
        draft.subtasks.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SubtaskRow(s, canEdit) { on -> draft = draft.copy(subtasks = draft.subtasks.map { if (it.id == s.id) it.copy(done = on) else it }) } }
                if (canEdit) IconButton({ draft = draft.copy(subtasks = draft.subtasks.filter { it.id != s.id }) }) { Icon(Icons.Rounded.Close, "Remove step ${s.title}") }
            }
        }
        if (canEdit) {
            OutlinedTextField(
                step, { step = it }, Modifier.fillMaxWidth(), placeholder = { Text("Add a step") }, singleLine = true, shape = corners.medium,
                trailingIcon = { IconButton(::addStep, enabled = step.isNotBlank()) { Icon(Icons.Rounded.Add, "Add step") } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { addStep() }),
            )
            MainButton(if (task == null) "Add task" else "Save task", {
                addStep()
                close {
                    val done = draft.copy(title = draft.title.trim())
                    // Finishing the last open task here celebrates too, the same as ticking it.
                    if (task != null && task.status != done.status) { vm.saveTask(done.copy(status = task.status)); vm.setStatus(done.copy(status = task.status), done.status) } else vm.saveTask(done)
                }
            }, Modifier.fillMaxWidth(), enabled = draft.title.isNotBlank())
        }
        if (task != null) {
            Label("Comments")
            Comments(vm, data, event, task.id)
            if (canEdit) TextButton({ close { vm.deleteTask(task) } }, Modifier.fillMaxWidth()) { Text("Delete task", color = scheme.error) }
        }
    }
}

@Composable
fun Label(text: String) = Text(text, Modifier.padding(top = 4.dp), style = type.titleSmall)

@Composable
private fun PersonPicker(people: List<Person>, selected: String?, onPick: (String?) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
        people.forEach { p ->
            val on = p.id == selected
            val ring by animateColorAsState(if (on) scheme.onSurface else Color.Transparent, label = "ring")
            Column(Modifier.clip(corners.medium).selectable(on, role = Role.RadioButton) { onPick(if (on) null else p.id) }.padding(6.dp).widthIn(min = 56.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                Box(Modifier.border(2.dp, ring, CircleShape).padding(4.dp)) { Avatar(p.name, p.look, Modifier.clearAndSetSemantics { }, 44.dp) }
                Text(p.firstName, style = type.labelSmall, maxLines = 1)
            }
        }
    }
}
