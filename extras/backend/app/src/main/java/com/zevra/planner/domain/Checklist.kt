package com.zevra.planner.domain

import java.time.LocalDate

data class Task(val id: String, val eventId: String, val title: String, val dueOn: LocalDate?, val isDone: Boolean)

enum class TaskGroup(val title: String) {
    OVERDUE("Overdue"), THIS_WEEK("Next 7 days"), LATER("Later"), NO_DATE("No date"), DONE("Done")
}

fun groupOf(task: Task, today: LocalDate): TaskGroup = when {
    task.isDone -> TaskGroup.DONE
    task.dueOn == null -> TaskGroup.NO_DATE
    task.dueOn < today -> TaskGroup.OVERDUE
    task.dueOn <= today.plusDays(7) -> TaskGroup.THIS_WEEK
    else -> TaskGroup.LATER
}

/** Groups in reading order, soonest first inside each group. Empty groups are left out. */
fun groupTasks(tasks: List<Task>, today: LocalDate): List<Pair<TaskGroup, List<Task>>> {
    val byGroup = tasks.groupBy { groupOf(it, today) }
    return TaskGroup.entries.mapNotNull { group ->
        byGroup[group]?.let { list ->
            group to list.sortedWith(compareBy<Task, LocalDate?>(nullsLast()) { it.dueOn }.thenBy { it.title })
        }
    }
}

fun progressOf(done: Int, total: Int): Float = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
