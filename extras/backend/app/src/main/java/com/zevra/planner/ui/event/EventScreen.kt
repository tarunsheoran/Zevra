package com.zevra.planner.ui.event

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.zevra.planner.domain.Event
import com.zevra.planner.domain.Money
import com.zevra.planner.domain.Task
import com.zevra.planner.domain.TaskGroup
import com.zevra.planner.domain.countdown
import com.zevra.planner.domain.dueLabel
import com.zevra.planner.domain.eventWhen
import com.zevra.planner.domain.groupTasks
import com.zevra.planner.domain.progressOf
import com.zevra.planner.domain.shortDate
import com.zevra.planner.ui.components.BloomProgress
import com.zevra.planner.ui.components.DateDialog
import com.zevra.planner.ui.components.Hairline
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.components.MessagePage
import com.zevra.planner.ui.components.OfflineBar
import com.zevra.planner.ui.components.PetalShower
import com.zevra.planner.ui.components.RoundButton
import com.zevra.planner.ui.components.Skeleton
import com.zevra.planner.ui.components.TaskCheck
import com.zevra.planner.ui.components.petalCover
import com.zevra.planner.ui.components.sharedCover
import com.zevra.planner.ui.theme.colors
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.launch

/** What the task sheet is doing: adding a new task, or changing [task]. */
private data class SheetTarget(val task: Task?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventScreen(vm: EventViewModel, onBack: () -> Unit, onEdit: () -> Unit) {
    var now by remember { mutableStateOf(Instant.now()) }
    var sheet by remember { mutableStateOf<SheetTarget?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    LifecycleResumeEffect(vm) {
        now = Instant.now()
        vm.refresh()
        onPauseOrDispose { }
    }
    LaunchedEffect(vm.gone) { if (vm.gone) onBack() }

    val event = vm.event
    if (event == null) {
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
            Column(Modifier.padding(padding).padding(20.dp), Arrangement.spacedBy(16.dp)) {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                if (vm.error != null) MessagePage("This event couldn't load", vm.error.orEmpty(), "Try again", { vm.refresh() })
                else { Skeleton(240.dp); Skeleton(96.dp); Skeleton(56.dp); Skeleton(56.dp) }
            }
        }
        return
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(containerColor = MaterialTheme.colorScheme.background, snackbarHost = { SnackbarHost(vm.snackbar) }) { padding ->
            PullToRefreshBox(vm.refreshing, { vm.refresh(byHand = true) }, Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item(key = "cover") { Column(horizontalAlignment = Alignment.CenterHorizontally) { Cover(event, now, onBack, onEdit) { confirmDelete = true } } }
                    item(key = "offline") { OfflineBar(vm.offline) }
                    item(key = "facts") { Facts(event) }
                    item(key = "progress") { Progress(event, vm.tasks) }
                    checklist(event, vm.tasks, vm.error, vm::toggle, { sheet = SheetTarget(it) }, { vm.refresh() })
                }
            }
        }
        PetalShower(vm.celebrate, event.accent, Modifier.fillMaxSize())
    }

    sheet?.let { target ->
        TaskSheet(
            target.task, { sheet = null },
            { title, due -> if (target.task == null) vm.add(title, due) else vm.edit(target.task, title, due) },
            target.task?.let { task -> { vm.remove(task) } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${event.name}?") },
            text = { Text("This removes the event and its checklist for everyone. It can't be undone.") },
            confirmButton = { TextButton({ confirmDelete = false; vm.delete() }) { Text("Delete event", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Keep it") } },
        )
    }
}

private fun Modifier.page() = widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp)

@Composable
private fun Cover(event: Event, now: Instant, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(320.dp).sharedCover(event.id).petalCover(event.accent.colors(), event.id))
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.SpaceBetween) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (event.canEdit) RoundButton(Icons.Rounded.Edit, "Edit event", onEdit)
                if (event.canDelete) RoundButton(Icons.Rounded.Delete, "Delete event", onDelete)
            }
        }
        // The page curves up over the cover.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp)
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
        )
    }
    Column(Modifier.page(), Arrangement.spacedBy(6.dp)) {
        Text(event.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        Text(
            "${event.category}, ${countdown(event.start, event.end, now, event.zone).replaceFirstChar { it.lowercase() }}",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Facts(event: Event) {
    Column(Modifier.page().padding(top = 24.dp)) {
        Hairline()
        Column(Modifier.padding(vertical = 20.dp), Arrangement.spacedBy(18.dp)) {
            Fact(Icons.Rounded.Schedule, eventWhen(event.start, event.end, event.zone))
            if (event.venue.isNotBlank()) Fact(Icons.Rounded.Place, event.venue)
            if (event.guests > 0) Fact(Icons.Rounded.Groups, "${NumberFormat.getIntegerInstance().format(event.guests)} guests expected")
            if (event.budgetMinor > 0) Fact(Icons.Rounded.AccountBalanceWallet, "${Money.format(event.budgetMinor, event.currency)} budget")
        }
        if (event.description.isNotBlank()) {
            Hairline()
            Text(event.description, Modifier.padding(vertical = 20.dp), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null, Modifier.size(24.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Progress(event: Event, tasks: List<Task>?) {
    val total = tasks?.size ?: event.tasksTotal
    val done = tasks?.count { it.isDone } ?: event.tasksDone
    if (total == 0) return
    Row(
        Modifier.page().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainer).padding(18.dp),
        Arrangement.spacedBy(18.dp), Alignment.CenterVertically,
    ) {
        BloomProgress(progressOf(done, total), event.accent, size = 88.dp, center = MaterialTheme.colorScheme.surfaceContainer)
        Column {
            Text(if (done == total) "Everything's done" else "$done of $total done", style = MaterialTheme.typography.headlineSmall)
            val late = tasks.orEmpty().count { !it.isDone && it.dueOn != null && it.dueOn < LocalDate.now() }
            Text(
                when {
                    done == total -> "Enjoy the event."
                    late > 0 -> "$late overdue"
                    else -> "Nothing overdue"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = if (late > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun LazyListScope.checklist(
    event: Event, tasks: List<Task>?, error: String?, onToggle: (Task, Boolean) -> Unit, onSheet: (Task?) -> Unit, onRetry: () -> Unit,
) {
    item(key = "checklist-title") {
        Row(Modifier.page().padding(top = 28.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Checklist", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            if (event.canEditTasks && tasks != null) {
                TextButton({ onSheet(null) }) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(20.dp))
                    Text("Add task", Modifier.padding(start = 6.dp))
                }
            }
        }
    }
    if (tasks == null) {
        item(key = "tasks-wait") {
            if (error != null) MessagePage("The checklist couldn't load", error, "Try again", onRetry)
            else Column(Modifier.page().padding(top = 12.dp), Arrangement.spacedBy(10.dp)) { Skeleton(52.dp); Skeleton(52.dp); Skeleton(52.dp) }
        }
        return
    }
    if (tasks.isEmpty()) {
        item(key = "tasks-empty") {
            Text(
                if (event.canEditTasks) "Nothing here yet. Add the first thing that needs doing." else "Nothing here yet.",
                Modifier.page().padding(vertical = 12.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val today = LocalDate.now()
    groupTasks(tasks, today).forEach { (group, list) ->
        item(key = "group-$group") {
            Text(
                group.title, Modifier.page().padding(top = 16.dp, bottom = 4.dp).animateItem().semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                color = if (group == TaskGroup.OVERDUE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(list, key = { it.id }) { task ->
            TaskRow(task, event, today, { onToggle(task, it) }, { onSheet(task) }, Modifier.animateItem())
        }
    }
}

@Composable
private fun TaskRow(task: Task, event: Event, today: LocalDate, onToggle: (Boolean) -> Unit, onOpen: () -> Unit, modifier: Modifier) {
    Row(modifier.widthIn(max = 640.dp).fillMaxWidth().padding(start = 8.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        TaskCheck(task.isDone, "Mark ${task.title} as ${if (task.isDone) "not done" else "done"}", event.accent.colors().mark, event.canEditTasks, onToggle)
        Column(
            Modifier.weight(1f).heightIn(min = 52.dp).clickable(event.canEditTasks, onClickLabel = "Edit task", onClick = onOpen).padding(vertical = 8.dp),
            Arrangement.Center,
        ) {
            Text(
                task.title, style = MaterialTheme.typography.bodyLarge,
                color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
            )
            if (task.dueOn != null && !task.isDone) {
                Text(
                    dueLabel(task.dueOn, today), style = MaterialTheme.typography.bodySmall,
                    color = if (task.dueOn < today) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskSheet(task: Task?, onClose: () -> Unit, onSave: (String, LocalDate?) -> Unit, onDelete: (() -> Unit)?) {
    val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(task?.title.orEmpty()) }
    var due by remember { mutableStateOf(task?.dueOn) }
    var pickDate by remember { mutableStateOf(false) }
    fun close(then: () -> Unit) {
        then()
        scope.launch { state.hide() }.invokeOnCompletion { onClose() }
    }
    ModalBottomSheet(onClose, sheetState = state, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding().imePadding().animateContentSize(),
            Arrangement.spacedBy(14.dp),
        ) {
            Text(if (task == null) "Add a task" else "Edit task", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                title, { title = it.take(140) }, Modifier.fillMaxWidth(), label = { Text("What needs doing?") }, shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), maxLines = 4,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton({ pickDate = true }, Modifier.heightIn(min = 48.dp), shape = MaterialTheme.shapes.medium) {
                    Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(20.dp))
                    Text(due?.let { "Due ${shortDate(it, LocalDate.now())}" } ?: "Add due date", Modifier.padding(start = 8.dp))
                }
                if (due != null) IconButton({ due = null }) { Icon(Icons.Rounded.Close, "Remove due date") }
            }
            MainButton(if (task == null) "Add task" else "Save task", { close { onSave(title, due) } }, Modifier.fillMaxWidth(), enabled = title.isNotBlank() && state.isVisible)
            if (onDelete != null) {
                TextButton({ close(onDelete) }, Modifier.fillMaxWidth()) { Text("Delete task", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    if (pickDate) DateDialog(due ?: LocalDate.now(), { pickDate = false }) { due = it }
}
