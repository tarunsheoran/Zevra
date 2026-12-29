package com.zevra.planner.ui.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.monthGrid
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One month. Up to three dots under a day show what is on it, in each event's colour. */
@Composable
fun MonthView(month: YearMonth, selected: LocalDate, dots: (LocalDate) -> List<Color>, modifier: Modifier = Modifier, onPick: (LocalDate) -> Unit) {
    val today = LocalDate.now()
    val days = remember(month) { monthGrid(month) }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { Text(it, Modifier.weight(1f), scheme.onSurfaceVariant, textAlign = TextAlign.Center, style = type.labelSmall) }
        }
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day -> DayCell(day, day == selected, day == today, YearMonth.from(day) == month, dots(day), Modifier.weight(1f)) { onPick(day) } }
            }
        }
    }
}

@Composable
fun DayCell(day: LocalDate, selected: Boolean, today: Boolean, inMonth: Boolean, dots: List<Color>, modifier: Modifier = Modifier, onPick: () -> Unit) {
    val fill by animateColorAsState(if (selected) scheme.primary else Color.Transparent, label = "day")
    val ink = if (selected) scheme.onPrimary else if (inMonth) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.55f)
    val name = day.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)) + if (dots.isEmpty()) "" else ", ${dots.size} planned"
    Column(
        modifier.padding(vertical = 2.dp).clip(corners.medium).selectable(selected, role = Role.Button, onClick = onPick).clearAndSetSemantics { contentDescription = name; this.selected = selected }
            .padding(vertical = 3.dp),
        Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(34.dp).background(fill, CircleShape).border(1.5.dp, if (today && !selected) scheme.onSurface else Color.Transparent, CircleShape), Alignment.Center) {
            Text("${day.dayOfMonth}", style = type.bodyMedium, color = ink)
        }
        Row(Modifier.height(5.dp), Arrangement.spacedBy(3.dp)) { dots.take(3).forEach { Box(Modifier.size(5.dp).background(it, CircleShape)) } }
    }
}
