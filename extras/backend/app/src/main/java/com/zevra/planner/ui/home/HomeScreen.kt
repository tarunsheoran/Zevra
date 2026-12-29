package com.zevra.planner.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import com.zevra.planner.data.AuthRepository
import com.zevra.planner.data.EventRepository
import com.zevra.planner.data.HomeData
import com.zevra.planner.data.Outcome
import com.zevra.planner.domain.Accent
import com.zevra.planner.domain.Event
import com.zevra.planner.domain.Task
import com.zevra.planner.domain.countdown
import com.zevra.planner.domain.dueLabel
import com.zevra.planner.domain.progressOf
import com.zevra.planner.domain.shortDate
import com.zevra.planner.ui.components.BloomProgress
import com.zevra.planner.ui.components.Hairline
import com.zevra.planner.ui.components.MessagePage
import com.zevra.planner.ui.components.OfflineBar
import com.zevra.planner.ui.components.Pill
import com.zevra.planner.ui.components.Skeleton
import com.zevra.planner.ui.components.TaskCheck
import com.zevra.planner.ui.components.petalCover
import com.zevra.planner.ui.components.pressScale
import com.zevra.planner.ui.components.sharedCover
import com.zevra.planner.ui.theme.colors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class HomeViewModel(private val repo: EventRepository, private val auth: AuthRepository, savedName: String) : ViewModel() {
    var data by mutableStateOf<HomeData?>(null); private set
    var error by mutableStateOf<String?>(null); private set
    var offline by mutableStateOf(false); private set
    var refreshing by mutableStateOf(false); private set
    var name by mutableStateOf(savedName); private set
    val snackbar = SnackbarHostState()
    private var loading: Job? = null
    private val saving = mutableSetOf<String>()

    fun refresh(byHand: Boolean = false) {
        if (loading?.isActive == true) return
        loading = viewModelScope.launch {
            refreshing = byHand
            if (data == null) data = repo.cachedHome()
            when (val result = repo.home(LocalDate.now())) {
                is Outcome.Ok -> { data = result.value; error = null; offline = false }
                is Outcome.Failed -> {
                    offline = result.offline
                    error = result.message
                    if (data != null && !result.offline) launch { snackbar.showSnackbar(result.message) }
                }
            }
            refreshing = false
            (auth.name() as? Outcome.Ok)?.let { name = it.value }
        }
    }

    fun complete(task: Task) {
        if (!saving.add(task.id)) return
        val before = data ?: return
        data = before.copy(due = before.due.filter { it.id != task.id })
        viewModelScope.launch {
            val result = repo.setDone(task.id, true)
            saving.remove(task.id)
            if (result is Outcome.Failed) {
                data = data?.let { d -> d.copy(due = (d.due + task).distinctBy { it.id }.sortedBy { it.dueOn }) }
                snackbar.showSnackbar(result.message)
            } else {
                refresh()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel, onOpen: (String) -> Unit, onCreate: () -> Unit, onSettings: () -> Unit) {
    var now by remember { mutableStateOf(Instant.now()) }
    LifecycleResumeEffect(vm) {
        now = Instant.now()
        vm.refresh()
        onPauseOrDispose { }
    }
    val data = vm.data
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(vm.snackbar) },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            if (!data?.events.isNullOrEmpty()) {
                ExtendedFloatingActionButton(
                    text = { Text("New event") }, icon = { Icon(Icons.Rounded.Add, null) }, onClick = onCreate, shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        PullToRefreshBox(vm.refreshing, { vm.refresh(byHand = true) }, Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 96.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "offline") { OfflineBar(vm.offline && data != null) }
                item(key = "header") { Header(vm.name, onSettings) }
                when {
                    data == null && vm.error != null -> item(key = "error") {
                        MessagePage("Your events couldn't load", vm.error.orEmpty(), "Try again", { vm.refresh() })
                    }
                    data == null -> item(key = "loading") {
                        Column(Modifier.page(), Arrangement.spacedBy(16.dp)) { Skeleton(248.dp); Skeleton(84.dp); Skeleton(84.dp) }
                    }
                    data.events.isEmpty() -> item(key = "empty") {
                        MessagePage(
                            "What are you planning?",
                            "Pick a wedding, a work event or anything else. You'll get a starter checklist with dates to change as you like.",
                            "Create your first event", onCreate, art = { BloomProgress(1f, Accent.MARIGOLD, size = 120.dp, showText = false) },
                        )
                    }
                    else -> homeContent(this, data, now, vm::complete, onOpen)
                }
            }
        }
    }
}

private fun homeContent(list: androidx.compose.foundation.lazy.LazyListScope, data: HomeData, now: Instant, onDone: (Task) -> Unit, onOpen: (String) -> Unit) = with(list) {
    val (past, coming) = data.events.partition { it.end <= now }
    val byId = data.events.associateBy { it.id }
    val today = LocalDate.now()
    coming.firstOrNull()?.let { next ->
        item(key = next.id) { NextEvent(next, now, Modifier.animateItem()) { onOpen(next.id) } }
    }
    val due = data.due.filter { task -> byId[task.eventId]?.let { it.end > now } == true }.take(5)
    if (due.isNotEmpty()) {
        item(key = "due") {
            SectionTitle("Needs attention")
            Column(Modifier.page().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainer).animateContentSize()) {
                due.forEachIndexed { i, task ->
                    val event = byId.getValue(task.eventId)
                    if (i > 0) Hairline(Modifier.padding(start = 56.dp))
                    key(task.id) { DueRow(task, event, today, { onDone(task) }, { onOpen(event.id) }) }
                }
            }
        }
    }
    if (coming.size > 1) {
        item(key = "coming") {
            SectionTitle("Coming up")
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(coming.drop(1), key = { it.id }) { EventCard(it, now) { onOpen(it.id) } }
            }
        }
    }
    if (past.isNotEmpty()) {
        item(key = "past") {
            SectionTitle("Past events")
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(past.asReversed(), key = { it.id }) { EventCard(it, now) { onOpen(it.id) } }
            }
        }
    }
}

private fun Modifier.page() = widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp)

@Composable
private fun Header(name: String, onSettings: () -> Unit) {
    val hour = remember { LocalTime.now().hour }
    val greeting = if (hour < 12) "Good morning" else if (hour < 17) "Good afternoon" else "Good evening"
    val first = name.trim().substringBefore(' ')
    Row(Modifier.page().padding(top = 16.dp, bottom = 20.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(
            if (first.isEmpty()) greeting else "$greeting, $first",
            Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineMedium,
        )
        IconButton(onSettings) { Icon(Icons.Rounded.Settings, "Settings") }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.page().padding(top = 32.dp, bottom = 12.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun NextEvent(event: Event, now: Instant, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Column(modifier.page().pressScale(source).clickable(source, null, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(248.dp).sharedCover(event.id).clip(MaterialTheme.shapes.extraLarge).petalCover(event.accent.colors(), event.id)) {
            Pill(countdown(event.start, event.end, now, event.zone), Modifier.padding(16.dp))
        }
        Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(event.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Quiet(eventDate(event))
                if (event.venue.isNotBlank()) Quiet(event.venue)
            }
            if (event.tasksTotal > 0) BloomProgress(progressOf(event.tasksDone, event.tasksTotal), event.accent, size = 64.dp)
        }
    }
}

@Composable
private fun EventCard(event: Event, now: Instant, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Column(Modifier.width(196.dp).pressScale(source).clickable(source, null, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(172.dp).sharedCover(event.id).clip(MaterialTheme.shapes.large).petalCover(event.accent.colors(), event.id)) {
            Pill(countdown(event.start, event.end, now, event.zone), Modifier.padding(10.dp))
        }
        Text(event.name, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Quiet(eventDate(event))
        if (event.tasksTotal > 0) Quiet("${event.tasksDone} of ${event.tasksTotal} tasks done")
    }
}

private fun eventDate(event: Event) = shortDate(event.start.atZone(event.zone).toLocalDate(), LocalDate.now())

@Composable
private fun Quiet(text: String) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
private fun DueRow(task: Task, event: Event, today: LocalDate, onDone: () -> Unit, onOpen: () -> Unit) {
    val late = task.dueOn != null && task.dueOn < today
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Open ${event.name}", onClick = onOpen).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        TaskCheck(false, "Mark ${task.title} as done", event.accent.colors().mark, event.canEditTasks) { onDone() }
        Column(Modifier.weight(1f).padding(start = 4.dp, end = 14.dp, top = 8.dp, bottom = 8.dp)) {
            Text(task.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                task.dueOn?.let { dueLabel(it, today) }.orEmpty(), style = MaterialTheme.typography.bodySmall,
                color = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(event.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
