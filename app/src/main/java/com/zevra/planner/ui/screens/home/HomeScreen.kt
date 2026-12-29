package com.zevra.planner.ui.screens.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Event
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.Task
import com.zevra.planner.model.TaskStatus
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.animations.BloomProgress
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.canEditTasks
import com.zevra.planner.ui.components.ActivityList
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.AvatarRow
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.EventCover
import com.zevra.planner.ui.components.Pill
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SectionTitle
import com.zevra.planner.ui.components.SwipeAction
import com.zevra.planner.ui.components.SwipeRow
import com.zevra.planner.ui.components.TaskCheck
import com.zevra.planner.ui.components.sharedCover
import com.zevra.planner.ui.dialogs.ExpenseSheet
import com.zevra.planner.ui.dialogs.GuestSheet
import com.zevra.planner.ui.dialogs.TaskSheet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.modifiers.tap
import com.zevra.planner.ui.myRole
import com.zevra.planner.ui.navigation.BarSpace
import com.zevra.planner.ui.navigation.EditorRoute
import com.zevra.planner.ui.navigation.EventRoute
import com.zevra.planner.ui.navigation.NoticesRoute
import com.zevra.planner.ui.navigation.Tab
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.ui.widgets.CountMoney
import com.zevra.planner.ui.widgets.FillBar
import com.zevra.planner.utils.Money
import com.zevra.planner.utils.budgetOf
import com.zevra.planner.utils.countdown
import com.zevra.planner.utils.dueLabel
import com.zevra.planner.utils.isPast
import com.zevra.planner.utils.progress
import com.zevra.planner.utils.shortDate
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

private enum class Quick(val label: String, val icon: ImageVector) {
    EVENT("Event", Icons.Rounded.Celebration), TASK("Task", Icons.Rounded.TaskAlt), GUEST("Guest", Icons.Rounded.PersonAdd), EXPENSE("Expense", Icons.Rounded.Payments)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: PlannerViewModel, data: PlannerData, go: (Any) -> Unit, onTab: (Tab) -> Unit) {
    val now = LocalDateTime.now()
    val coming = data.events.filter { !isPast(it, now) }.sortedBy { it.startsAt }
    val due = data.tasks.filter { t -> !t.isDone && t.due != null && t.due <= now.toLocalDate().plusDays(7) && coming.any { it.id == t.eventId } }.sortedBy { it.due }.take(4)
    var quick by remember { mutableStateOf<Quick?>(null) }
    var openTask by remember { mutableStateOf<Task?>(null) }

    PullToRefreshBox(vm.refreshing, vm::refresh, Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = BarSpace + 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            item(key = "top") { Header(data, onProfile = { onTab(Tab.PROFILE) }, onBell = { go(NoticesRoute) }) }
            if (coming.isEmpty()) {
                item(key = "empty") { EmptyNote("What are you planning?", "Create an event and you'll get a checklist to start from.", action = "Create event", onAction = { go(EditorRoute()) }) }
            } else {
                item(key = "events") { EventPager(coming, data, go) }
            }
            item(key = "quick") { QuickActions { if (it == Quick.EVENT) go(EditorRoute()) else if (coming.isEmpty()) vm.say("Create an event first") else quick = it } }
            if (due.isNotEmpty()) {
                item(key = "due-title") { SectionTitle("Needs attention", Modifier.page().padding(top = 20.dp)) }
                items(due, key = { it.id }) { task ->
                    val event = data.event(task.eventId) ?: return@items
                    DueRow(task, event, event.myRole(data.me).canEditTasks, Modifier.animateItem().page().padding(vertical = 4.dp), { vm.setStatus(task, TaskStatus.DONE) }) { openTask = task }
                }
            }
            if (coming.isNotEmpty()) item(key = "budget") { BudgetCard(coming, data, go) }
            if (data.activity.isNotEmpty()) {
                item(key = "activity-title") { SectionTitle("Latest from your team", Modifier.page().padding(top = 20.dp), "See all") { onTab(Tab.TEAM) } }
                item(key = "activity") { ActivityList(data, data.activity.take(4), Modifier.page()) }
            }
        }
    }
    when (quick) {
        Quick.TASK -> TaskSheet(vm, data, coming, null) { quick = null }
        Quick.GUEST -> GuestSheet(vm, coming, null) { quick = null }
        Quick.EXPENSE -> ExpenseSheet(vm, coming, null) { quick = null }
        else -> Unit
    }
    openTask?.let { TaskSheet(vm, data, listOfNotNull(data.event(it.eventId)), it) { openTask = null } }
}

@Composable
private fun Header(data: PlannerData, onProfile: () -> Unit, onBell: () -> Unit) {
    val hour = LocalTime.now().hour
    val hello = if (hour < 12) "Good morning" else if (hour < 17) "Good afternoon" else "Good evening"
    val unread = data.notices.count { !it.read }
    Row(Modifier.page().statusBarsPadding().padding(top = 12.dp, bottom = 18.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.clip(CircleShape).clickable(onClickLabel = "Open profile", onClick = onProfile)) { Avatar(data.me.name, data.me.look, size = 48.dp) }
        Column(Modifier.weight(1f)) {
            Quiet(hello)
            Text(data.me.firstName, Modifier.semantics { heading() }, style = type.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onBell) {
            BadgedBox({ if (unread > 0) Badge(containerColor = scheme.error, contentColor = scheme.onError) { Text("$unread") } }) {
                Icon(Icons.Outlined.Notifications, if (unread == 0) "Notifications" else "Notifications, $unread unread")
            }
        }
    }
}

@Composable
private fun EventPager(events: List<Event>, data: PlannerData, go: (Any) -> Unit) {
    val pager = rememberPagerState { events.size }
    HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 20.dp), pageSpacing = 14.dp, pageSize = Cards, key = { events[it].id }) { i ->
        EventCard(events[i], data, Modifier.graphicsLayer {
            // Cards waiting at the side sit slightly back, then step forward.
            val away = abs(pager.currentPage - i + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
            scaleY = 1f - away * 0.04f
        }) { go(EventRoute(events[i].id)) }
    }
}

/** One card on a phone; as many 360dp cards as fit on a tablet. */
private object Cards : PageSize {
    override fun Density.calculateMainAxisPageSize(availableSpace: Int, pageSpacing: Int) = minOf(availableSpace, 360.dp.roundToPx())
}

@Composable
private fun EventCard(event: Event, data: PlannerData, modifier: Modifier, onClick: () -> Unit) {
    val tasks = data.tasks.filter { it.eventId == event.id }
    Column(modifier.tap("Open ${event.name}", onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.32f).sharedCover(event.id).clip(corners.extraLarge)) {
            EventCover(event, Modifier.fillMaxSize())
            Pill(countdown(event.start, event.end, Instant.now(), event.zone), Modifier.padding(16.dp))
            AvatarRow(event.members.mapNotNull { data.person(it.personId) }, Modifier.align(Alignment.BottomEnd).padding(14.dp))
        }
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(event.name, style = type.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Quiet(listOf(shortDate(event.startsAt.toLocalDate(), LocalDate.now()), event.venue).filter { it.isNotBlank() }.joinToString(", "))
            }
            BloomProgress(tasks.progress(), event.accent, size = 58.dp)
        }
    }
}

@Composable
private fun QuickActions(onPick: (Quick) -> Unit) {
    Row(Modifier.page().padding(top = 24.dp), Arrangement.spacedBy(8.dp)) {
        Quick.entries.forEach { q ->
            Column(Modifier.weight(1f).tap("Add ${q.label.lowercase()}") { onPick(q) }, Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(60.dp).background(scheme.primaryContainer, corners.large), Alignment.Center) { Icon(q.icon, null, tint = scheme.onPrimaryContainer) }
                Text(q.label, style = type.labelMedium)
            }
        }
    }
}

@Composable
private fun DueRow(task: Task, event: Event, canEdit: Boolean, modifier: Modifier, onDone: () -> Unit, onOpen: () -> Unit) {
    val today = LocalDate.now()
    val late = task.due != null && task.due < today
    SwipeRow(modifier, right = if (canEdit) SwipeAction("Mark as done", Icons.Rounded.Check, status.success, onDone) else null) { actions ->
        Row(actions.fillMaxWidth().clip(corners.medium).background(scheme.surfaceContainer).clickable(onClick = onOpen).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            TaskCheck(false, "Mark ${task.title} as done", event.accent.colors().mark, canEdit) { onDone() }
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(task.title, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Quiet(event.name)
            }
            Text(task.due?.let { dueLabel(it, today) }.orEmpty(), Modifier.padding(horizontal = 12.dp), style = type.labelSmall, color = if (late) scheme.error else scheme.onSurfaceVariant)
        }
    }
}

/** Tap to open the split by event. */
@Composable
private fun BudgetCard(events: List<Event>, data: PlannerData, go: (Any) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, Motion.gentle(), label = "arrow")
    // Totals only make sense in one currency, so other currencies are left to their own event pages.
    val same = events.filter { it.currency == events.first().currency }
    val currency = events.first().currency
    val sums = same.map { e -> e to budgetOf(e.budgetMinor, data.expenses.filter { it.eventId == e.id }) }
    val total = sums.sumOf { it.second.total }
    val spent = sums.sumOf { it.second.spent }
    Column(Modifier.page().padding(top = 28.dp)) {
        Column(Modifier.group().clickable(onClickLabel = if (open) "Hide the split by event" else "Show the split by event") { open = !open }.animateContentSize(Motion.gentle()).padding(18.dp), Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Budget", Modifier.weight(1f).semantics { heading() }, style = type.titleLarge)
                Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.graphicsLayer { rotationZ = turn })
            }
            CountMoney(spent, currency, type.headlineLarge)
            Quiet("paid of ${Money.format(total, currency)} across ${same.size} ${if (same.size == 1) "event" else "events"}")
            FillBar(if (total > 0) (spent.toDouble() / total).toFloat() else 0f, scheme.tertiary)
            if (open) sums.forEach { (event, sum) ->
                Column(Modifier.fillMaxWidth().clip(corners.small).clickable { go(EventRoute(event.id)) }.padding(vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(event.name, Modifier.weight(1f), style = type.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Quiet("${Money.format(sum.spent, currency)} of ${Money.format(sum.total, currency)}")
                    }
                    FillBar(sum.used, event.accent.colors().mark)
                }
            }
        }
    }
}
