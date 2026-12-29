package com.zevra.planner.ui.screens.details

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.zevra.planner.model.Event
import com.zevra.planner.model.MemberRole
import com.zevra.planner.model.PlannerData
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.animations.PetalShower
import com.zevra.planner.ui.canEditEvent
import com.zevra.planner.ui.components.EventCover
import com.zevra.planner.ui.components.Hairline
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.RoundButton
import com.zevra.planner.ui.components.sharedCover
import com.zevra.planner.ui.dialogs.ConfirmDialog
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.myRole
import com.zevra.planner.ui.navigation.EditorRoute
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

enum class EventTab(val label: String) {
    OVERVIEW("Overview"), TASKS("Tasks"), BUDGET("Budget"), GUESTS("Guests"), SCHEDULE("Schedule"), VENDORS("Vendors"), FILES("Files")
}

/** What each tab needs. Passing one object keeps their signatures short. */
class EventScope(val vm: PlannerViewModel, val data: PlannerData, val event: Event, val go: (Any) -> Unit) {
    val role = event.myRole(data.me)
    val tasks = data.tasks.filter { it.eventId == event.id }
    val expenses = data.expenses.filter { it.eventId == event.id }
    val guests = data.guests.filter { it.eventId == event.id }
    val schedule = data.schedule.filter { it.eventId == event.id }.sortedBy { it.start }
    val vendors = data.vendors.filter { it.eventId == event.id }
    val files = data.files.filter { it.eventId == event.id }.sortedByDescending { it.addedOn }
    val team = event.members.mapNotNull { m -> data.person(m.personId)?.let { it to m } }
}

@Composable
fun EventScreen(vm: PlannerViewModel, data: PlannerData, event: Event, go: (Any) -> Unit, back: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(EventTab.OVERVIEW) }
    var confirm by remember { mutableStateOf(false) }
    // Only checklists finished while this page is open should shower petals.
    val seen = remember { vm.celebrate }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val stuck by remember { derivedStateOf { list.firstVisibleItemIndex >= 1 } }
    val here = EventScope(vm, data, event, go)
    BackHandler(tab != EventTab.OVERVIEW) { tab = EventTab.OVERVIEW }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().imePadding(), list, PaddingValues(bottom = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            item(key = "cover") { Cover(event, back) }
            stickyHeader(key = "tabs") {
                Column(Modifier.fillMaxWidth().background(scheme.background).then(if (stuck) Modifier.statusBarsPadding() else Modifier), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (stuck) Row(Modifier.fillMaxWidth().padding(end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                        Text(event.name, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TabRow(tab) { next -> tab = next; if (stuck) scope.launch { list.scrollToItem(1) } }
                    Hairline()
                }
            }
            item(key = "content") {
                AnimatedContent(
                    tab, Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter, label = "tab",
                    transitionSpec = {
                        val way = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(260)) { w -> w / 6 * way } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(220)) { w -> -w / 6 * way } + fadeOut(tween(120))) using SizeTransform(clip = false)
                    },
                ) { shown ->
                    Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        when (shown) {
                            EventTab.OVERVIEW -> OverviewTab(here) { next -> tab = next }
                            EventTab.TASKS -> TasksTab(here)
                            EventTab.BUDGET -> BudgetTab(here)
                            EventTab.GUESTS -> GuestsTab(here)
                            EventTab.SCHEDULE -> ScheduleTab(here)
                            EventTab.VENDORS -> VendorsTab(here)
                            EventTab.FILES -> FilesTab(here)
                        }
                    }
                }
            }
        }
        // The buttons float over the cover and step aside once it has scrolled away.
        AnimatedVisibility(!stuck, enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.SpaceBetween) {
                RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", back)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (here.role.canEditEvent) RoundButton(Icons.Rounded.Edit, "Edit event") { go(EditorRoute(event.id)) }
                    if (here.role == MemberRole.OWNER) RoundButton(Icons.Rounded.Delete, "Delete event") { confirm = true }
                }
            }
        }
        key(event.id) { PetalShower(vm.celebrate - seen, event.accent, Modifier.fillMaxSize()) }
    }
    if (confirm) ConfirmDialog("Delete ${event.name}?", "Its tasks, guests, budget and files go too. This can't be undone.", "Delete event", { confirm = false }) { back(); vm.deleteEvent(event.id) }
}

@Composable
private fun Cover(event: Event, back: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            val tall = LocalConfiguration.current.screenHeightDp
            EventCover(event, Modifier.fillMaxWidth().height((tall * 0.4f).dp.coerceIn(200.dp, 380.dp)).sharedCover(event.id))
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp).background(scheme.background, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)))
        }
        Column(Modifier.page().padding(bottom = 14.dp), Arrangement.spacedBy(6.dp)) {
            Text(event.name, Modifier.semantics { heading() }, style = type.headlineLarge)
            Quiet(listOf(event.category, event.venue).filter { it.isNotBlank() }.joinToString(", "), lines = 2)
        }
    }
}

/** Scrolls sideways, with a line that slides and stretches to the chosen tab. */
@Composable
private fun TabRow(current: EventTab, onPick: (EventTab) -> Unit) {
    val spots = remember { mutableStateMapOf<EventTab, Rect>() }
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val spot = spots[current] ?: Rect.Zero
    val x by animateFloatAsState(spot.left, Motion.gentle(), label = "x")
    val w by animateFloatAsState(spot.width, Motion.gentle(), label = "w")
    LaunchedEffect(current, spot) { scroll.animateScrollTo((spot.left - 80f).toInt().coerceAtLeast(0)) }
    Box(Modifier.horizontalScroll(scroll).padding(horizontal = 8.dp)) {
        Row(Modifier.selectableGroup()) {
            EventTab.entries.forEach { tab ->
                val ink by animateColorAsState(if (tab == current) scheme.onSurface else scheme.onSurfaceVariant, label = "ink")
                Box(
                    Modifier.onGloballyPositioned { spots[tab] = Rect(it.positionInParent(), it.size.toSize()) }.selectable(tab == current, role = Role.Tab) { onPick(tab) }.heightIn(min = 48.dp).padding(horizontal = 12.dp),
                    Alignment.Center,
                ) { Text(tab.label, style = type.titleSmall, color = ink) }
            }
        }
        with(density) { Box(Modifier.align(Alignment.BottomStart).offset { IntOffset(x.roundToInt() + 12.dp.roundToPx(), 0) }.width((w.toDp() - 24.dp).coerceAtLeast(0.dp)).height(3.dp).background(scheme.primary, CircleShape)) }
    }
}
