package com.zevra.planner.utils

import com.zevra.planner.model.Event
import com.zevra.planner.model.Expense
import com.zevra.planner.model.ExpenseCategory
import com.zevra.planner.model.Guest
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.Rsvp
import com.zevra.planner.model.ScheduleItem
import com.zevra.planner.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

fun progressOf(done: Int, total: Int): Float = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
fun List<Task>.progress(): Float = progressOf(count { it.isDone }, size)

data class BudgetSummary(val total: Long, val spent: Long, val pending: Long, val byCategory: List<Pair<ExpenseCategory, Long>>) {
    val remaining get() = total - spent
    /** What is left once every pending payment is made. Negative means over budget. */
    val afterPending get() = total - spent - pending
    val used get() = if (total <= 0) 0f else (spent.toDouble() / total).toFloat()
}

fun budgetOf(total: Long, expenses: List<Expense>) = BudgetSummary(
    total, expenses.filter { it.paid }.sumOf { it.amountMinor }, expenses.filter { !it.paid }.sumOf { it.amountMinor },
    ExpenseCategory.entries.map { c -> c to expenses.filter { it.category == c }.sumOf { it.amountMinor } }.filter { it.second > 0 },
)

/** Running total of paid expenses, one point per day that had a payment. */
fun spendingLine(expenses: List<Expense>): List<Pair<LocalDate, Long>> {
    var sum = 0L
    return expenses.filter { it.paid }.groupBy { it.date }.toSortedMap().map { (day, list) ->
        sum += list.sumOf { it.amountMinor }
        day to sum
    }
}

data class GuestSummary(val invited: Int, val coming: Int, val waiting: Int, val declined: Int, val arrived: Int)

/** Plus-ones count towards the number coming, because they need a seat and a meal. */
fun guestsOf(guests: List<Guest>) = GuestSummary(
    guests.count { it.invited }, guests.filter { it.rsvp == Rsvp.COMING }.sumOf { 1 + it.plusOnes },
    guests.count { it.rsvp == Rsvp.WAITING }, guests.count { it.rsvp == Rsvp.DECLINED }, guests.count { it.arrived },
)

enum class EntryKind { EVENT, TASK, SCHEDULE, MILESTONE }

/** One line in the calendar. [start] is null for things that belong to a day but not a time. */
data class CalendarEntry(val id: String, val kind: EntryKind, val title: String, val event: Event, val start: LocalTime?, val end: LocalTime?)

fun entriesOn(data: PlannerData, day: LocalDate): List<CalendarEntry> {
    val events = data.events.filter { day >= it.startsAt.toLocalDate() && day <= it.endsAt.toLocalDate() }.map {
        CalendarEntry(
            it.id, EntryKind.EVENT, it.name, it,
            it.startsAt.takeIf { s -> s.toLocalDate() == day }?.toLocalTime(), it.endsAt.takeIf { e -> e.toLocalDate() == day }?.toLocalTime(),
        )
    }
    val plans = data.schedule.filter { it.start.toLocalDate() == day }.mapNotNull { s ->
        data.event(s.eventId)?.let { CalendarEntry(s.id, if (s.milestone) EntryKind.MILESTONE else EntryKind.SCHEDULE, s.title, it, s.start.toLocalTime(), s.end.toLocalTime()) }
    }
    val tasks = data.tasks.filter { it.due == day && !it.isDone }.mapNotNull { t ->
        data.event(t.eventId)?.let { CalendarEntry(t.id, EntryKind.TASK, t.title, it, null, null) }
    }
    return (events + plans).sortedBy { it.start ?: LocalTime.MIN } + tasks
}

/** Ids of schedule items that share time with another item in the same list. Touching ends are fine. */
fun clashes(items: List<ScheduleItem>): Set<String> = buildSet {
    items.forEachIndexed { i, a -> items.drop(i + 1).forEach { b -> if (a.start < b.end && b.start < a.end) { add(a.id); add(b.id) } } }
}

/** Six weeks starting on Monday, enough to draw any month. */
fun monthGrid(month: java.time.YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val start = first.minusDays((first.dayOfWeek.value - 1).toLong())
    return List(42) { start.plusDays(it.toLong()) }
}

/** People named with @FirstName in a comment. */
fun mentions(text: String, names: List<String>): List<IntRange> = names.flatMap { name ->
    Regex("@" + Regex.escape(name) + """\b""", RegexOption.IGNORE_CASE).findAll(text).map { it.range }.toList()
}.distinct().sortedBy { it.first }

fun isPast(event: Event, now: LocalDateTime) = event.endsAt <= now
