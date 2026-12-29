package com.zevra.planner.ui.screens.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Accent
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.Task
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.Segments
import com.zevra.planner.ui.dialogs.TaskSheet
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.modifiers.swipeSideways
import com.zevra.planner.ui.navigation.BarSpace
import com.zevra.planner.ui.navigation.EventRoute
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.ui.widgets.DayCell
import com.zevra.planner.ui.widgets.MonthPager
import com.zevra.planner.utils.CalendarEntry
import com.zevra.planner.utils.EntryKind
import com.zevra.planner.utils.clock
import com.zevra.planner.utils.entriesOn
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class Span(val label: String) { MONTH("Month"), WEEK("Week"), DAY("Day") }

@Composable
fun CalendarScreen(vm: PlannerViewModel, data: PlannerData, go: (Any) -> Unit) {
    var span by rememberSaveable { mutableStateOf(Span.MONTH) }
    var day by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var open by remember { mutableStateOf<Task?>(null) }
    val marks = Accent.entries.associateWith { it.colors().mark }
    val dots: (LocalDate) -> List<Color> = { d -> entriesOn(data, d).map { marks.getValue(it.event.accent) } }
    val tap: (CalendarEntry) -> Unit = { e -> if (e.kind == EntryKind.TASK) open = data.tasks.firstOrNull { it.id == e.id } else go(EventRoute(e.event.id)) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = BarSpace + 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        item(key = "top") {
            Column(Modifier.page().statusBarsPadding().padding(top = 16.dp, bottom = 16.dp), Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Calendar", Modifier.weight(1f).semantics { heading() }, style = type.headlineLarge)
                    AnimatedVisibility(day != LocalDate.now()) { TextButton({ day = LocalDate.now() }) { Text("Today") } }
                }
                Segments(Span.entries, span, { it.label }) { span = it }
            }
        }
        item(key = "grid") {
            AnimatedContent(span, Modifier.page(), transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "span") { shown ->
                if (shown == Span.MONTH) MonthPager(day, dots) { day = it } else WeekStrip(day, dots) { day = it }
            }
        }
        if (span == Span.WEEK) {
            val monday = day.minusDays(day.dayOfWeek.value - 1L)
            (0L..6L).map(monday::plusDays).forEach { d ->
                item(key = "week-$d") { Column(Modifier.animateItem().page()) { DayTitle(d); Entries(entriesOn(data, d), marks, tap) } }
            }
        } else item(key = "day") {
            Column(Modifier.page(), horizontalAlignment = Alignment.Start) {
                DayTitle(day)
                val list = entriesOn(data, day)
                if (span == Span.DAY) DayHours(list, marks, tap) else Entries(list, marks, tap)
            }
        }
    }
    open?.let { TaskSheet(vm, data, listOfNotNull(data.event(it.eventId)), it) { open = null } }
}

@Composable
private fun DayTitle(day: LocalDate) {
    val today = LocalDate.now()
    val name = when (day) { today -> "Today"; today.plusDays(1) -> "Tomorrow"; else -> day.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)) }
    Text(name, Modifier.padding(top = 22.dp, bottom = 8.dp).semantics { heading() }, style = type.titleMedium)
}

@Composable
private fun WeekStrip(day: LocalDate, dots: (LocalDate) -> List<Color>, onPick: (LocalDate) -> Unit) {
    val now by rememberUpdatedState(day)
    val pick by rememberUpdatedState(onPick)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(day.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)), Modifier.weight(1f).semantics { heading() }, style = type.titleLarge)
            IconButton({ onPick(day.minusWeeks(1)) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous week") }
            IconButton({ onPick(day.plusWeeks(1)) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next week") }
        }
        AnimatedContent(
            day.minusDays(day.dayOfWeek.value - 1L), Modifier.swipeSideways({ pick(now.minusWeeks(1)) }, { pick(now.plusWeeks(1)) }), label = "week",
            transitionSpec = { val way = if (targetState > initialState) 1 else -1; (slideInHorizontally(tween(260)) { it * way } + fadeIn()) togetherWith (slideOutHorizontally(tween(260)) { -it * way } + fadeOut()) },
        ) { monday ->
            Row {
                (0L..6L).map(monday::plusDays).forEach { d ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(d.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)), Modifier.clearAndSetSemantics { }, style = type.labelSmall, color = scheme.onSurfaceVariant)
                        DayCell(d, d == day, d == LocalDate.now(), true, dots(d), Modifier.fillMaxWidth()) { onPick(d) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Entries(list: List<CalendarEntry>, marks: Map<Accent, Color>, onTap: (CalendarEntry) -> Unit) {
    if (list.isEmpty()) Quiet("Nothing planned", Modifier.padding(vertical = 4.dp))
    Column(Modifier.animateContentSize(Motion.gentle()), Arrangement.spacedBy(8.dp)) { list.forEach { e -> key(e.kind, e.id) { EntryCard(e, marks.getValue(e.event.accent), Modifier.fillMaxWidth()) { onTap(e) } } } }
}

@Composable
private fun EntryCard(e: CalendarEntry, mark: Color, modifier: Modifier, onClick: () -> Unit) {
    val time = when {
        e.kind == EntryKind.TASK -> "Due"
        e.start != null && e.end != null -> "${clock(e.start)} to ${clock(e.end)}"
        e.start != null -> "From ${clock(e.start)}"
        e.end != null -> "Until ${clock(e.end)}"
        else -> "All day"
    }
    Row(modifier.clip(corners.medium).background(e.event.accent.colors().tint).clickable(onClick = onClick).height(IntrinsicSize.Min)) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(mark))
        Icon(
            when (e.kind) { EntryKind.EVENT -> Icons.Rounded.Celebration; EntryKind.TASK -> Icons.Rounded.TaskAlt; EntryKind.MILESTONE -> Icons.Rounded.Star; EntryKind.SCHEDULE -> Icons.Rounded.Schedule },
            when (e.kind) { EntryKind.EVENT -> "Event"; EntryKind.TASK -> "Task"; EntryKind.MILESTONE -> "Big moment"; EntryKind.SCHEDULE -> "Schedule" }, Modifier.padding(start = 12.dp, top = 14.dp).size(20.dp), tint = mark,
        )
        Column(Modifier.weight(1f).padding(12.dp)) {
            Text(e.title, style = type.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Quiet(if (e.kind == EntryKind.EVENT) time else "$time, ${e.event.name}")
        }
    }
}

/** The day laid out by hour. Things at the same time sit side by side. */
@Composable
private fun DayHours(list: List<CalendarEntry>, marks: Map<Accent, Color>, onTap: (CalendarEntry) -> Unit) {
    val timed = list.filter { it.start != null }
    Column(Modifier.padding(bottom = 12.dp)) { if (list.size > timed.size || list.isEmpty()) Entries(list - timed.toSet(), marks, onTap) }
    val first = timed.minOfOrNull { it.start!!.hour }?.coerceAtMost(8) ?: 8
    val line = scheme.outlineVariant
    (first..23).forEach { hour ->
        val here = timed.filter { it.start!!.hour == hour }
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).drawBehind { drawLine(line, Offset(62.dp.toPx(), 0f), Offset(size.width, 0f), 1.dp.toPx()) }) {
            Text(LocalTime.of(hour, 0).format(DateTimeFormatter.ofPattern("h a", Locale.ENGLISH)).lowercase(), Modifier.width(62.dp), style = type.labelSmall, color = scheme.onSurfaceVariant)
            Row(Modifier.weight(1f).padding(vertical = 6.dp), Arrangement.spacedBy(8.dp)) { here.forEach { e -> EntryCard(e, marks.getValue(e.event.accent), Modifier.weight(1f)) { onTap(e) } } }
        }
    }
}
