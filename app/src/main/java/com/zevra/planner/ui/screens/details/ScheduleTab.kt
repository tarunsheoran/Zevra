package com.zevra.planner.ui.screens.details

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.ScheduleItem
import com.zevra.planner.ui.animations.growTo
import com.zevra.planner.ui.canEditTasks
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SectionTitle
import com.zevra.planner.ui.components.StatusTag
import com.zevra.planner.ui.dialogs.ScheduleSheet
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.clashes
import com.zevra.planner.utils.clock
import com.zevra.planner.utils.shortDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ScheduleTab(here: EventScope) {
    var editing by remember { mutableStateOf<ScheduleItem?>(null) }
    var adding by remember { mutableStateOf(false) }
    val canEdit = here.role.canEditTasks
    val clash = clashes(here.schedule)
    Column(Modifier.page(), Arrangement.spacedBy(8.dp)) {
        SectionTitle("Schedule", action = if (canEdit && here.schedule.isNotEmpty()) "Add" else null, onAction = { adding = true })
        if (here.schedule.isEmpty()) EmptyNote("No plan for the day yet", "Add what happens and when, from setup to goodbye.", action = if (canEdit) "Add to schedule" else null, onAction = { adding = true })
        here.schedule.groupBy { s -> s.start.toLocalDate() }.forEach { (day, items) ->
            Text(day.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)), Modifier.padding(top = 14.dp).semantics { heading() }, style = type.titleSmall, color = scheme.onSurfaceVariant)
            Timeline(items, here.event.accent.colors().mark, clash) { s -> if (canEdit) editing = s }
        }
    }
    if (adding) ScheduleSheet(here.vm, here.event, null) { adding = false }
    editing?.let { s -> ScheduleSheet(here.vm, here.event, s) { editing = null } }
}

/** Moments joined by a line. Big moments get a filled flower-coloured dot. */
@Composable
fun Timeline(items: List<ScheduleItem>, color: Color, clash: Set<String>, onOpen: (ScheduleItem) -> Unit) {
    val line = scheme.outlineVariant
    val open = growTo(1f)
    Column {
        items.forEachIndexed { i, s ->
            key(s.id) {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min).graphicsLayer { alpha = (open * items.size - i).coerceIn(0f, 1f) },
                    Arrangement.spacedBy(12.dp),
                ) {
                    Text(clock(s.start.toLocalTime()), Modifier.width(68.dp).padding(top = 18.dp), style = type.labelMedium, color = scheme.onSurfaceVariant)
                    Canvas(Modifier.width(14.dp).fillMaxHeight()) {
                        val x = size.width / 2
                        val y = 27.dp.toPx()
                        if (i > 0) drawLine(line, Offset(x, 0f), Offset(x, y), 2.dp.toPx())
                        if (i < items.lastIndex) drawLine(line, Offset(x, y), Offset(x, size.height), 2.dp.toPx())
                        if (s.milestone) drawCircle(color, 7.dp.toPx(), Offset(x, y)) else drawCircle(color, 5.dp.toPx(), Offset(x, y), style = Stroke(2.dp.toPx()))
                    }
                    Column(Modifier.weight(1f).padding(vertical = 5.dp).clip(corners.medium).background(scheme.surfaceContainer).clickable { onOpen(s) }.padding(14.dp), Arrangement.spacedBy(3.dp)) {
                        Text(s.title, style = type.titleMedium)
                        Quiet(listOf("until ${clock(s.end.toLocalTime())}", s.place).filter { it.isNotBlank() }.joinToString(", "), lines = 2)
                        if (s.id in clash) StatusTag("Overlaps another item", status.warning)
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduleLine(s: ScheduleItem) {
    Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(16.dp)) {
        Text(clock(s.start.toLocalTime()), Modifier.width(68.dp), style = type.labelMedium, color = scheme.onSurfaceVariant)
        Column { Text(s.title, style = type.titleMedium); Quiet(listOf(shortDate(s.start.toLocalDate(), LocalDate.now()), s.place).filter { it.isNotBlank() }.joinToString(", ")) }
    }
}
