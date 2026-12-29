package com.zevra.planner.ui.screens.details

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Event
import com.zevra.planner.model.Task
import com.zevra.planner.model.TaskStatus
import com.zevra.planner.ui.animations.BloomProgress
import com.zevra.planner.ui.animations.countTo
import com.zevra.planner.ui.canEditTasks
import com.zevra.planner.ui.canManagePeople
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.AvatarRow
import com.zevra.planner.ui.components.Comments
import com.zevra.planner.ui.components.Hairline
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SectionTitle
import com.zevra.planner.ui.components.TaskCheck
import com.zevra.planner.ui.dialogs.PeopleSheet
import com.zevra.planner.ui.dialogs.TaskSheet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.ui.widgets.CountMoney
import com.zevra.planner.ui.widgets.FillBar
import com.zevra.planner.utils.Money
import com.zevra.planner.utils.budgetOf
import com.zevra.planner.utils.dueLabel
import com.zevra.planner.utils.eventWhen
import com.zevra.planner.utils.guestsOf
import com.zevra.planner.utils.progress
import com.zevra.planner.utils.progressOf
import com.zevra.planner.utils.timeLeft
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.delay

@Composable
fun OverviewTab(here: EventScope, onTab: (EventTab) -> Unit) {
    val event = here.event
    var people by remember { mutableStateOf(false) }
    Column(Modifier.page(), Arrangement.spacedBy(28.dp)) {
        if (Instant.now() < event.start) Countdown(event)
        Column(Modifier.group().padding(18.dp), Arrangement.spacedBy(16.dp)) {
            Fact(Icons.Rounded.Schedule, eventWhen(event.start, event.end, event.zone))
            if (event.venue.isNotBlank()) Fact(Icons.Rounded.Place, event.venue)
            if (event.description.isNotBlank()) Fact(Icons.AutoMirrored.Rounded.Notes, event.description)
        }
        ProgressCard(here) { onTab(EventTab.TASKS) }
        NextTasks(here) { onTab(EventTab.TASKS) }
        MoneyAndGuests(here, onTab)
        if (here.schedule.isNotEmpty()) Column {
            SectionTitle("Schedule", action = "See all", onAction = { onTab(EventTab.SCHEDULE) })
            val next = here.schedule.filter { s -> s.end >= LocalDateTime.now() }.ifEmpty { here.schedule }.take(3)
            Column(Modifier.group()) { next.forEachIndexed { i, s -> if (i > 0) Hairline(Modifier.padding(start = 100.dp)); ScheduleLine(s) } }
        }
        Column {
            SectionTitle("Team", action = if (here.role.canManagePeople) "Manage" else "See all", onAction = { people = true })
            Row(Modifier.group().clickable(onClickLabel = "Open team") { people = true }.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                AvatarRow(here.team.map { p -> p.first }, size = 40.dp)
                Quiet(if (here.team.size == 1) "Just you so far" else "${here.team.size} people")
            }
        }
        Column { SectionTitle("Comments"); Comments(here.vm, here.data, event, null) }
    }
    if (people) PeopleSheet(here.vm, here.data, event) { people = false }
}

/** Ticks once a second, and only while this part is on screen. */
@Composable
private fun Countdown(event: Event) {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(event.id) { while (true) { delay(1000 - System.currentTimeMillis() % 1000); now = Instant.now() } }
    val left = timeLeft(event.start, now)
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "${left.days} days, ${left.hours} hours to go" }, Arrangement.spacedBy(10.dp)) {
        listOf(left.days to "days", left.hours.toLong() to "hours", left.minutes.toLong() to "min", left.seconds.toLong() to "sec").forEach { (n, unit) ->
            Column(Modifier.weight(1f).clip(corners.medium).background(event.accent.colors().tint).padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(n, transitionSpec = { (slideInVertically { h -> -h / 2 } + fadeIn()) togetherWith (slideOutVertically { h -> h / 2 } + fadeOut()) }, label = unit) { Text("$it", style = type.headlineSmall) }
                Text(unit, style = type.labelSmall, color = scheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, text: String) = Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Icon(icon, null, Modifier.size(22.dp)); Text(text, style = type.bodyLarge) }

@Composable
private fun ProgressCard(here: EventScope, onOpen: () -> Unit) {
    val done = here.tasks.count { t -> t.isDone }
    val late = here.tasks.count { t -> !t.isDone && t.due != null && t.due < LocalDate.now() }
    Row(Modifier.group().clickable(onClick = onOpen).fillMaxWidth().padding(18.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) {
        BloomProgress(here.tasks.progress(), here.event.accent, size = 88.dp, center = scheme.surfaceContainer)
        Column {
            Text(if (here.tasks.isEmpty()) "No tasks yet" else if (done == here.tasks.size) "Everything's done" else "$done of ${here.tasks.size} done", style = type.headlineSmall)
            Text(if (late > 0) "$late overdue" else "Nothing overdue", style = type.bodyLarge, color = if (late > 0) scheme.error else scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NextTasks(here: EventScope, onAll: () -> Unit) {
    var open by remember { mutableStateOf<Task?>(null) }
    val next = here.tasks.filter { t -> !t.isDone }.sortedWith(compareBy(nullsLast()) { t -> t.due }).take(3)
    if (next.isEmpty()) return
    Column {
        SectionTitle("Up next", action = "See all", onAction = onAll)
        Column(Modifier.group().animateContentSize()) {
            next.forEach { task ->
                key(task.id) {
                    Row(Modifier.fillMaxWidth().clickable { open = task }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        TaskCheck(false, "Mark ${task.title} as done", here.event.accent.colors().mark, here.role.canEditTasks) { _ -> here.vm.setStatus(task, TaskStatus.DONE) }
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(task.title, style = type.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            task.due?.let { d -> Quiet(dueLabel(d, LocalDate.now()), color = if (d < LocalDate.now()) scheme.error else scheme.onSurfaceVariant) }
                        }
                        here.data.person(task.assigneeId)?.let { p -> Avatar(p.name, p.look, Modifier.padding(end = 12.dp), 32.dp) }
                    }
                }
            }
        }
    }
    open?.let { t -> TaskSheet(here.vm, here.data, listOf(here.event), t) { open = null } }
}

@Composable
private fun MoneyAndGuests(here: EventScope, onTab: (EventTab) -> Unit) {
    val money = budgetOf(here.event.budgetMinor, here.expenses)
    val guests = guestsOf(here.guests)
    Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight().group().clickable { onTab(EventTab.BUDGET) }.padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Quiet("Paid so far")
            CountMoney(money.spent, here.event.currency, type.titleLarge)
            FillBar(money.used, scheme.tertiary)
            Quiet("of ${Money.format(money.total, here.event.currency)}")
        }
        Column(Modifier.weight(1f).fillMaxHeight().group().clickable { onTab(EventTab.GUESTS) }.padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Quiet("Coming")
            Text("${countTo(guests.coming.toLong())}", style = type.titleLarge)
            FillBar(progressOf(guests.coming, here.event.expectedGuests), scheme.tertiary)
            Quiet(if (guests.waiting == 0) "Everyone has replied" else "${guests.waiting} yet to reply", lines = 2)
        }
    }
}
