package com.zevra.planner.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import com.zevra.planner.utils.Money

enum class Field { KIND, NAME, START, END, VENUE, DESCRIPTION, GUESTS, BUDGET }

/** What the create and edit forms hold while someone types. Text stays text until it is saved. */
data class EventDraft(
    val kind: EventKind? = null,
    val customKind: String = "",
    val name: String = "",
    val startDate: LocalDate? = null,
    val startTime: LocalTime = LocalTime.of(18, 0),
    val endDate: LocalDate? = null,
    val endTime: LocalTime = LocalTime.of(22, 0),
    val zone: ZoneId = ZoneId.systemDefault(),
    val venue: String = "",
    val description: String = "",
    val guests: String = "",
    val budget: String = "",
    val currency: String = "INR",
    val accent: Accent = Accent.MARIGOLD,
    val photo: String? = null,
) {
    val category: String
        get() = if (kind == EventKind.OTHER || kind == null) customKind.trim() else kind.label

    val start: Instant? get() = startDate?.atTime(startTime)?.atZone(zone)?.toInstant()
    val end: Instant? get() = (endDate ?: startDate)?.atTime(endTime)?.atZone(zone)?.toInstant()

    /** Moving the start keeps the event the same number of days long. */
    fun withStartDate(date: LocalDate): EventDraft {
        val length = if (startDate != null && endDate != null) endDate.toEpochDay() - startDate.toEpochDay() else 0
        return copy(startDate = date, endDate = date.plusDays(length.coerceAtLeast(0)))
    }

    fun errors(): Map<Field, String> = buildMap {
        when {
            kind == null -> put(Field.KIND, "Choose what you're planning")
            category.isEmpty() -> put(Field.KIND, "Name the kind of event")
            category.length > 40 -> put(Field.KIND, "Use 40 characters or fewer")
        }
        if (name.isBlank()) put(Field.NAME, "Give your event a name")
        else if (name.trim().length > 80) put(Field.NAME, "Use 80 characters or fewer")
        val s = start
        val e = end
        if (s == null) put(Field.START, "Choose a date")
        else if (e != null && e <= s) put(Field.END, "The end must be after the start. For a late finish, choose the next day.")
        if (venue.length > 200) put(Field.VENUE, "Use 200 characters or fewer")
        if (description.length > 2000) put(Field.DESCRIPTION, "Use 2,000 characters or fewer")
        if (guestCount == null) put(Field.GUESTS, "Enter a whole number up to 10,00,000")
        if (budgetMinor == null) put(Field.BUDGET, "Enter an amount, like 50000")
    }

    val guestCount: Int?
        get() = guests.trim().replace(",", "").let { if (it.isEmpty()) 0 else it.toIntOrNull()?.takeIf { n -> n in 0..1_000_000 } }
    val budgetMinor: Long? get() = Money.parse(budget, currency)

    companion object {
        /** Which form step shows each problem, so "Continue" only checks what is on screen. */
        val steps: List<Set<Field>> = listOf(
            setOf(Field.KIND),
            setOf(Field.NAME, Field.START, Field.END, Field.VENUE),
            setOf(Field.GUESTS, Field.BUDGET, Field.DESCRIPTION),
        )
    }
}

fun Event.toDraft() = EventDraft(
    kind = kind, customKind = if (kind == EventKind.OTHER) category else "", name = name,
    startDate = startsAt.toLocalDate(), startTime = startsAt.toLocalTime(), endDate = endsAt.toLocalDate(), endTime = endsAt.toLocalTime(),
    venue = venue, description = description, guests = if (expectedGuests == 0) "" else expectedGuests.toString(),
    budget = Money.toInput(budgetMinor, currency), currency = currency, accent = accent, photo = photo,
)

/** Only call once the draft has no errors. */
fun EventDraft.toEvent(id: String, members: List<Member>): Event {
    val day = requireNotNull(startDate)
    return Event(
        id = id, name = name.trim(), kind = kind ?: EventKind.OTHER, category = category,
        startsAt = day.atTime(startTime), endsAt = (endDate ?: day).atTime(endTime), venue = venue.trim(),
        expectedGuests = guestCount ?: 0, budgetMinor = budgetMinor ?: 0, description = description.trim(),
        accent = accent, photo = photo, currency = currency, members = members,
    )
}
