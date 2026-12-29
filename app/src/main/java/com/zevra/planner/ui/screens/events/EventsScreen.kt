package com.zevra.planner.ui.screens.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.PlannerData
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.EventCover
import com.zevra.planner.ui.components.Pill
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SearchField
import com.zevra.planner.ui.components.Segments
import com.zevra.planner.ui.components.sharedCover
import com.zevra.planner.ui.modifiers.tap
import com.zevra.planner.ui.navigation.BarSpace
import com.zevra.planner.ui.navigation.EditorRoute
import com.zevra.planner.ui.navigation.EventRoute
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.countdown
import com.zevra.planner.utils.isPast
import com.zevra.planner.utils.shortDate
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

private enum class Show(val label: String) { COMING("Coming up"), PAST("Past"), ALL("All") }

/** Every event as a wall of pictures at different heights. */
@Composable
fun EventsScreen(data: PlannerData, go: (Any) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(Show.COMING) }
    val now = LocalDateTime.now()
    val list = data.events.filter { e ->
        val past = isPast(e, now)
        (show == Show.ALL || past == (show == Show.PAST)) && listOf(e.name, e.category, e.venue).any { it.contains(query.trim(), ignoreCase = true) }
    }.sortedBy { it.startsAt }.let { if (show == Show.PAST) it.reversed() else it }

    LazyVerticalStaggeredGrid(
        StaggeredGridCells.Adaptive(164.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = BarSpace + 24.dp),
        verticalItemSpacing = 22.dp, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "top", span = StaggeredGridItemSpan.FullLine) {
            Column(Modifier.statusBarsPadding().padding(top = 16.dp), Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Events", Modifier.weight(1f).semantics { heading() }, style = type.headlineLarge)
                    FilledIconButton({ go(EditorRoute()) }, Modifier.size(48.dp)) { Icon(Icons.Rounded.Add, "Create event") }
                }
                SearchField(query, { query = it }, "Search name, type or place")
                Segments(Show.entries, show, { it.label }) { show = it }
            }
        }
        if (list.isEmpty()) {
            item(key = "none", span = StaggeredGridItemSpan.FullLine) {
                if (query.isNotBlank()) EmptyNote("Nothing matches “${query.trim()}”", "Try a shorter word, or look under All.", action = "Clear search", onAction = { query = "" })
                else EmptyNote("Nothing here yet", "Events you create will show up here.", action = "Create event", onAction = { go(EditorRoute()) })
            }
        }
        items(list, key = { it.id }) { event ->
            Column(Modifier.animateItem().tap("Open ${event.name}") { go(EventRoute(event.id)) }) {
                // The height comes from the event itself, so cards don't jump when the list changes.
                val tall = Math.floorMod(event.id.hashCode(), 3)
                Box(Modifier.fillMaxWidth().aspectRatio(listOf(0.78f, 0.95f, 1.12f)[tall]).sharedCover(event.id).clip(corners.large)) {
                    EventCover(event, Modifier.fillMaxSize())
                    Pill(countdown(event.start, event.end, Instant.now(), event.zone), Modifier.padding(10.dp))
                }
                Text(event.name, Modifier.padding(top = 10.dp), style = type.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Quiet(shortDate(event.startsAt.toLocalDate(), LocalDate.now()))
                val tasks = data.tasks.filter { it.eventId == event.id }
                if (tasks.isNotEmpty()) Quiet("${tasks.count { it.isDone }} of ${tasks.size} tasks done")
            }
        }
    }
}
