package com.zevra.planner.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DomainTest {
    private val ist = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 23)
    private fun at(s: String) = Instant.parse(s)

    @Test fun moneyParsesIndianGrouping() = assertEquals(15_000_050L, Money.parse("1,50,000.50", "INR"))
    @Test fun moneyEmptyIsZero() = assertEquals(0L, Money.parse("  ", "INR"))
    @Test fun moneyRejectsBadInput() {
        listOf("abc", "-5", "1.234", "1.2.3", "1e5", ".", "9999999999999999").forEach { assertNull(Money.parse(it, "INR"), it) }
    }
    @Test fun moneyAllowsHalfTypedDecimal() = assertEquals(1200L, Money.parse("12.", "INR"))
    @Test fun moneyHandlesCurrencyWithoutDecimals() {
        assertEquals(500L, Money.parse("500", "JPY")); assertNull(Money.parse("500.5", "JPY"))
    }
    @Test fun moneyRejectsOverLimit() {
        assertEquals(Money.MAX_MINOR, Money.parse("1000000000000", "INR")); assertNull(Money.parse("1000000000001", "INR"))
    }
    @Test fun moneyFormats() {
        assertEquals("₹1,50,000", Money.format(15_000_000, "INR"))
        assertEquals("₹99.50", Money.format(9_950, "INR"))
        assertEquals("₹12,34,56,789", Money.format(12_345_678_900, "INR"))
        assertEquals("₹999", Money.format(99_900, "INR"))
        assertEquals("\$1,234,567", Money.format(123_456_700, "USD"))
        assertEquals("¥5,000", Money.format(5_000, "JPY"))
        assertEquals("AED 20", Money.format(2_000, "AED"))
        assertEquals("-₹1,500", Money.format(-150_000, "INR"))
    }
    @Test fun moneyRoundTripsThroughInput() {
        listOf(1L, 50L, 100L, 15_000_050L, Money.MAX_MINOR).forEach { assertEquals(it, Money.parse(Money.toInput(it, "INR"), "INR")) }
        assertEquals("1000", Money.toInput(100_000, "INR"))
    }

    @Test fun countdownStates() {
        val s = at("2027-01-10T12:00:00Z"); val e = at("2027-01-10T16:00:00Z")
        assertEquals("In 18 days", countdown(s, e, at("2026-12-23T10:00:00Z"), ist))
        assertEquals("Tomorrow", countdown(s, e, at("2027-01-09T04:00:00Z"), ist))
        assertEquals("Today", countdown(s, e, at("2027-01-10T04:00:00Z"), ist))
        assertEquals("Happening now", countdown(s, e, s, ist))
        assertEquals("Ended today", countdown(s, e, e, ist))
        assertEquals("Ended 1 day ago", countdown(s, e, at("2027-01-11T10:00:00Z"), ist))
    }
    @Test fun countdownUsesTheEventsOwnCalendar() {
        // 20:00 UTC on the 9th is already the 10th in India.
        assertEquals("Today", countdown(at("2027-01-10T12:00:00Z"), at("2027-01-10T16:00:00Z"), at("2027-01-09T20:00:00Z"), ist))
    }
    @Test fun dueLabels() {
        assertEquals("Overdue by 1 day", dueLabel(today.minusDays(1), today))
        assertEquals("Due today", dueLabel(today, today))
        assertEquals("Due tomorrow", dueLabel(today.plusDays(1), today))
        assertEquals("Due Sunday", dueLabel(LocalDate.of(2026, 12, 27), today))
        assertEquals("Due 5 Jan 2027", dueLabel(LocalDate.of(2027, 1, 5), today))
    }
    @Test fun eventWhenShowsBothDatesPastMidnight() {
        assertEquals("Sun 14 Feb 2027, 3:30 pm to 11:00 pm", eventWhen(at("2027-02-14T10:00:00Z"), at("2027-02-14T17:30:00Z"), ist))
        assertEquals("Sun 14 Feb 2027, 3:30 pm to Mon 15 Feb 2027, 1:00 am", eventWhen(at("2027-02-14T10:00:00Z"), at("2027-02-14T19:30:00Z"), ist))
    }

    private fun task(title: String, due: LocalDate?, done: Boolean = false) = Task(title, "e", title, due, done)
    @Test fun tasksGroupAndSort() {
        val groups = groupTasks(listOf(
            task("later", today.plusDays(8)), task("done", today.minusDays(3), true), task("none", null),
            task("week", today.plusDays(7)), task("late", today.minusDays(1)), task("today", today),
        ), today)
        assertEquals(listOf(TaskGroup.OVERDUE, TaskGroup.THIS_WEEK, TaskGroup.LATER, TaskGroup.NO_DATE, TaskGroup.DONE), groups.map { it.first })
        assertEquals(listOf("today", "week"), groups[1].second.map { it.title })
    }
    @Test fun progressIsSafe() {
        assertEquals(0f, progressOf(0, 0)); assertEquals(0.5f, progressOf(2, 4)); assertEquals(1f, progressOf(5, 4))
    }

    @Test fun starterDatesNeverFallInThePast() {
        val list = starterChecklist(EventKind.WEDDING, today.plusDays(30), today)
        assertTrue(list.all { it.dueOn >= today && it.dueOn <= today.plusDays(30) })
        assertEquals(today.plusDays(16), list.first { it.title.startsWith("Share the day") }.dueOn)
    }
    @Test fun starterDatesForAnEventAlreadyOver() {
        assertTrue(starterChecklist(EventKind.TRIP, today.minusDays(5), today).all { it.dueOn == today.minusDays(5) })
    }
    @Test fun everyKindFitsTheDatabaseLimits() = EventKind.entries.forEach { k ->
        assertTrue(k.label.length <= 40 && k.tasks.size in 1..100 && k.tasks.all { it.title.length in 1..140 })
    }

    private val good = EventDraft(kind = EventKind.BIRTHDAY, name = "Aarav turns 5", zone = ist).withStartDate(LocalDate.of(2027, 1, 10))
    @Test fun validDraftHasNoErrors() = assertEquals(emptyMap(), good.errors())
    @Test fun emptyDraftExplainsItself() = assertEquals(setOf(Field.KIND, Field.NAME, Field.START), EventDraft().errors().keys)
    @Test fun customKindNeedsAName() {
        assertTrue(Field.KIND in good.copy(kind = EventKind.OTHER).errors())
        assertEquals("Book club", good.copy(kind = EventKind.OTHER, customKind = " Book club ").category)
    }
    @Test fun endMustFollowStart() {
        val late = good.copy(endTime = LocalTime.of(1, 0))
        assertTrue(Field.END in late.errors())
        assertFalse(Field.END in late.copy(endDate = LocalDate.of(2027, 1, 11)).errors())
    }
    @Test fun movingTheStartKeepsTheLength() {
        val trip = good.copy(endDate = LocalDate.of(2027, 1, 13)).withStartDate(LocalDate.of(2027, 2, 1))
        assertEquals(LocalDate.of(2027, 2, 4), trip.endDate)
    }
    @Test fun startUsesTheChosenZone() = assertEquals(at("2027-01-10T12:30:00Z"), good.start)
    @Test fun badNumbersAreCaught() {
        assertEquals(setOf(Field.GUESTS, Field.BUDGET), good.copy(guests = "many", budget = "lots").errors().keys)
        assertEquals(1200, good.copy(guests = "1,200").guestCount)
    }
    @Test fun everyFieldBelongsToOneStep() = assertEquals(Field.entries.toList().sorted(), EventDraft.steps.flatten().sorted())
}
