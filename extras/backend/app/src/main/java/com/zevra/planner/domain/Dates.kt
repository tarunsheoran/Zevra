package com.zevra.planner.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private fun plural(n: Long, unit: String) = if (n == 1L) "$n $unit" else "$n ${unit}s"

/** Short text for how far away an event is, counted in calendar days where the event happens. */
fun countdown(start: Instant, end: Instant, now: Instant, zone: ZoneId): String {
    if (now >= start && now < end) return "Happening now"
    val today = now.atZone(zone).toLocalDate()
    if (now >= end) {
        val ago = ChronoUnit.DAYS.between(end.atZone(zone).toLocalDate(), today)
        return if (ago == 0L) "Ended today" else "Ended ${plural(ago, "day")} ago"
    }
    return when (val days = ChronoUnit.DAYS.between(today, start.atZone(zone).toLocalDate())) {
        0L -> "Today"
        1L -> "Tomorrow"
        else -> "In ${plural(days, "day")}"
    }
}

fun dueLabel(due: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, due)
    return when {
        days < 0 -> "Overdue by ${plural(-days, "day")}"
        days == 0L -> "Due today"
        days == 1L -> "Due tomorrow"
        days < 7 -> "Due " + due.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH))
        else -> "Due " + shortDate(due, today)
    }
}

fun shortDate(date: LocalDate, today: LocalDate): String = date.format(
    DateTimeFormatter.ofPattern(if (date.year == today.year) "d MMM" else "d MMM yyyy", Locale.ENGLISH),
)

/** "Sun 14 Feb 2027, 3:30 pm to 11:00 pm", adding the second date when the event runs past midnight. */
fun eventWhen(start: Instant, end: Instant, zone: ZoneId): String {
    val date = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)
    val time = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    val s = start.atZone(zone)
    val e = end.atZone(zone)
    fun t(z: java.time.ZonedDateTime) = z.format(time).lowercase(Locale.ENGLISH)
    val tail = if (s.toLocalDate() == e.toLocalDate()) t(e) else "${e.format(date)}, ${t(e)}"
    return "${s.format(date)}, ${t(s)} to $tail"
}
