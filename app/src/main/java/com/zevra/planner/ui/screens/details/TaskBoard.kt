package com.zevra.planner.ui.screens.details

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Event
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.Task
import com.zevra.planner.model.TaskStatus
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.ui.widgets.FillBar
import com.zevra.planner.utils.progressOf
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Hold a card, then drag it to another column. The board scrolls when you reach an edge.
 * Opening a card also lets you change its status, for anyone who can't drag.
 */
@Composable
fun TaskBoard(tasks: List<Task>, event: Event, data: PlannerData, canEdit: Boolean, onMove: (Task, TaskStatus) -> Unit, onOpen: (Task) -> Unit) {
    var held by remember { mutableStateOf<Task?>(null) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    var grip by remember { mutableStateOf(Offset.Zero) }
    var board by remember { mutableStateOf(Rect.Zero) }
    val columns = remember { mutableStateMapOf<TaskStatus, Rect>() }
    val scroll = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    val edge = with(LocalDensity.current) { 56.dp.toPx() }
    val over = if (held == null) null else columns.entries.firstOrNull { it.value.contains(finger) }?.key
    val move by rememberUpdatedState(onMove)

    LaunchedEffect(held != null) {
        while (held != null) {
            val x = finger.x - board.left
            if (x < edge) scroll.scrollBy(-14f) else if (x > board.width - edge) scroll.scrollBy(14f)
            delay(16)
        }
    }
    LaunchedEffect(over) { if (over != null) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    Box(Modifier.fillMaxWidth().padding(top = 16.dp).onGloballyPositioned { board = it.boundsInRoot() }) {
        Row(Modifier.horizontalScroll(scroll).padding(horizontal = 20.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
            TaskStatus.entries.forEach { state ->
                val list = tasks.filter { it.status == state }.sortedByDescending { it.priority }
                val fill by animateColorAsState(if (over == state) event.accent.colors().cover else scheme.surfaceContainer, label = "column")
                Column(
                    Modifier.width(256.dp).fillMaxHeight().heightIn(min = 280.dp).clip(corners.large).background(fill).onGloballyPositioned { columns[state] = it.boundsInRoot() }.animateContentSize(Motion.gentle()).padding(10.dp),
                    Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth().padding(6.dp), Arrangement.SpaceBetween) { Text(state.label, Modifier.semantics { heading() }, style = type.titleMedium); Quiet("${list.size}") }
                    list.forEach { task ->
                        key(task.id) {
                            var place by remember { mutableStateOf(Offset.Zero) }
                            val drag = if (!canEdit) Modifier else Modifier.pointerInput(task) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { at -> held = task; grip = at; finger = place + at; haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                                    onDragCancel = { held = null },
                                    onDragEnd = {
                                        val target = columns.entries.firstOrNull { it.value.contains(finger) }?.key
                                        if (target != null && target != task.status) move(task, target)
                                        held = null
                                    },
                                ) { change, _ -> change.consume(); finger = place + change.position }
                            }
                            BoardCard(task, data, Modifier.fillMaxWidth().onGloballyPositioned { place = it.positionInRoot() }.graphicsLayer { alpha = if (held?.id == task.id) 0.25f else 1f }.then(drag).clickable(onClickLabel = "Open task") { onOpen(task) })
                        }
                    }
                    if (list.isEmpty()) Quiet(if (canEdit) "Hold a card and drop it here" else "Nothing here", Modifier.padding(6.dp), lines = 2)
                }
            }
        }
        held?.let { task ->
            val lift by animateFloatAsState(1.04f, Motion.lively(), label = "lift")
            BoardCard(
                task, data,
                Modifier.offset { (finger - grip - board.topLeft).let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) } }.width(236.dp)
                    .graphicsLayer { scaleX = lift; scaleY = lift; rotationZ = 2.5f }.shadow(14.dp, corners.medium),
            )
        }
    }
}

@Composable
private fun BoardCard(task: Task, data: PlannerData, modifier: Modifier) {
    Column(modifier.clip(corners.medium).background(scheme.surfaceContainerLowest).padding(14.dp), Arrangement.spacedBy(10.dp)) {
        Text(task.title, style = type.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (task.subtasks.isNotEmpty()) FillBar(progressOf(task.subtasks.count { it.done }, task.subtasks.size), scheme.tertiary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { TaskFacts(task, LocalDate.now()) }
            data.person(task.assigneeId)?.let { Avatar(it.name, it.look, size = 28.dp) }
        }
    }
}
