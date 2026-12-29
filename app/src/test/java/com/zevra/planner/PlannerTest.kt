package com.zevra.planner

import com.zevra.planner.data.mock.MockPlannerRepository
import com.zevra.planner.data.mock.sampleData
import com.zevra.planner.model.*
import com.zevra.planner.utils.*
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class PlannerTest {
    private val today = LocalDate.of(2026, 12, 23)
    private val data = sampleData(today)
    private fun repo() = MockPlannerRepository(data) { today.atTime(12, 0) }
    private fun cost(amount: Long, paid: Boolean, c: ExpenseCategory = ExpenseCategory.FOOD, day: Int = 0) =
        Expense("$amount$paid$day", "e", "x", c, amount, paid, today.plusDays(day.toLong()))

    // Sample data
    @Test fun sampleIdsAreUnique() {
        listOf(data.events.map { it.id }, data.tasks.map { it.id }, data.expenses.map { it.id }, data.guests.map { it.id }, data.schedule.map { it.id }, data.vendors.map { it.id }, data.notices.map { it.id })
            .forEach { assertEquals(it.size, it.toSet().size) }
    }
    @Test fun sampleLinksAllResolve() {
        val events = data.events.map { it.id }.toSet()
        val used = data.tasks.map { it.eventId } + data.expenses.map { it.eventId } + data.guests.map { it.eventId } + data.schedule.map { it.eventId } + data.vendors.map { it.eventId } + data.files.map { it.eventId } + data.comments.map { it.eventId } + data.activity.map { it.eventId } + data.notices.mapNotNull { it.eventId }
        assertTrue(events.containsAll(used))
        assertTrue((data.tasks.mapNotNull { it.assigneeId } + data.events.flatMap { e -> e.members.map { it.personId } }).all { data.person(it) != null })
        data.events.forEach { e -> assertEquals(1, e.members.count { it.role == MemberRole.OWNER }, e.name) }
    }

    // Budget
    @Test fun budgetAddsUp() {
        val b = budgetOf(1000, listOf(cost(300, true), cost(200, false), cost(100, true, ExpenseCategory.VENUE)))
        assertEquals(listOf(400L, 200L, 600L, 400L), listOf(b.spent, b.pending, b.remaining, b.afterPending))
        assertEquals(listOf(ExpenseCategory.VENUE to 100L, ExpenseCategory.FOOD to 500L), b.byCategory)
    }
    @Test fun overspendingShowsAsNegative() {
        val b = budgetOf(100, listOf(cost(90, true), cost(50, false)))
        assertEquals(10, b.remaining); assertEquals(-40, b.afterPending)
    }
    @Test fun zeroBudgetDoesNotDivideByZero() = assertEquals(0f, budgetOf(0, listOf(cost(5, true))).used)
    @Test fun spendingLineRunsUpAndSkipsUnpaid() =
        assertEquals(listOf(today to 30L, today.plusDays(2) to 80L), spendingLine(listOf(cost(50, true, day = 2), cost(10, true), cost(20, true), cost(99, false, day = 1))))

    // Guests
    @Test fun plusOnesNeedSeats() {
        val g = listOf(Guest("1", "e", "A", "", Rsvp.COMING, true, plusOnes = 2), Guest("2", "e", "B", ""), Guest("3", "e", "C", "", Rsvp.DECLINED, plusOnes = 4))
        assertEquals(GuestSummary(1, 3, 1, 1, 0), guestsOf(g))
    }

    // Calendar
    @Test fun monthGridStartsOnMonday() {
        val g = monthGrid(YearMonth.of(2027, 2))
        assertEquals(42, g.size); assertEquals(LocalDate.of(2027, 2, 1), g.first()); assertEquals(LocalDate.of(2026, 12, 28), monthGrid(YearMonth.of(2027, 1)).first())
    }
    @Test fun multiDayEventsShowOnEveryDay() {
        (31L..33L).forEach { n -> assertTrue(entriesOn(data, today.plusDays(n)).any { it.id == "trip" }) }
        val middle = entriesOn(data, today.plusDays(32)).first { it.id == "trip" }
        assertNull(middle.start); assertNull(middle.end)
        assertFalse(entriesOn(data, today.plusDays(34)).any { it.id == "trip" })
    }
    @Test fun finishedTasksLeaveTheCalendar() {
        val day = today.plusDays(2)
        assertTrue(entriesOn(data, day).any { it.id == "t2" })
        val done = data.copy(tasks = data.tasks.map { if (it.id == "t2") it.copy(status = TaskStatus.DONE) else it })
        assertFalse(entriesOn(done, day).any { it.id == "t2" })
    }
    @Test fun clashesNeedRealOverlap() {
        fun item(id: String, from: Int, to: Int) = ScheduleItem(id, "e", id, today.atTime(from, 0), today.atTime(to, 0))
        assertEquals(emptySet(), clashes(listOf(item("a", 9, 10), item("b", 10, 11))))
        assertEquals(setOf("a", "b"), clashes(listOf(item("a", 9, 11), item("b", 10, 12), item("c", 12, 13))))
    }

    // Text and time
    @Test fun mentionsMatchWholeNamesOnly() {
        assertEquals(listOf(0..4, 10..13), mentions("@Asha and @dev", listOf("Asha", "Dev")))
        assertEquals(emptyList(), mentions("@Ashaline mail me", listOf("Asha")))
    }
    @Test fun agoReadsNaturally() {
        val now = today.atTime(12, 0)
        assertEquals(listOf("Just now", "5 min ago", "3 hr ago", "Yesterday", "19 Dec"), listOf(now, now.minusMinutes(5), now.minusHours(3), now.minusDays(1), now.minusDays(4)).map { ago(it, now) })
    }
    @Test fun timeLeftSplitsAndStopsAtZero() {
        val t = Instant.parse("2027-01-01T00:00:00Z")
        assertEquals(TimeLeft(1, 2, 3, 4), timeLeft(t.plusSeconds(93_784), t)); assertEquals(TimeLeft(0, 0, 0, 0), timeLeft(t, t.plusSeconds(5)))
    }

    // Sample repository: the behaviour a real backend has to match
    @Test fun savingTwiceReplacesInsteadOfDuplicating() = runBlocking {
        val r = repo(); val t = Task("new", "wedding", "Hire a car")
        r.saveTask(t); r.saveTask(t.copy(title = "Hire two cars"))
        assertEquals(listOf("Hire two cars"), r.data.value.tasks.filter { it.id == "new" }.map { it.title })
    }
    @Test fun movingATaskIsLogged() = runBlocking {
        val r = repo(); r.saveTask(data.tasks.first { it.id == "t2" }.copy(status = TaskStatus.DOING))
        assertEquals("moved “Taste the menu” to in progress", r.data.value.activity.first().text)
    }
    @Test fun deletingAnEventLeavesNothingBehind() = runBlocking {
        val r = repo(); r.deleteEvent("wedding"); val d = r.data.value
        assertNull(d.event("wedding"))
        assertEquals(0, listOf(d.tasks.map { it.eventId }, d.expenses.map { it.eventId }, d.guests.map { it.eventId }, d.schedule.map { it.eventId }, d.vendors.map { it.eventId }, d.files.map { it.eventId }, d.comments.map { it.eventId }, d.activity.map { it.eventId }, d.notices.map { it.eventId }).flatten().count { it == "wedding" })
        assertEquals(data.events.size - 1, d.events.size)
    }
    @Test fun ownersKeepTheirRole() = runBlocking {
        val r = repo(); r.setRole("wedding", "asha", MemberRole.VIEWER); r.removeMember("wedding", "asha")
        assertEquals(MemberRole.OWNER, r.data.value.event("wedding")!!.members.first { it.personId == "asha" }.role)
    }
    @Test fun removingSomeoneFreesTheirTasksOnThatEventOnly() = runBlocking {
        val r = repo(); r.removeMember("wedding", "ravi"); val d = r.data.value
        assertTrue(d.tasks.none { it.eventId == "wedding" && it.assigneeId == "ravi" }); assertTrue(d.tasks.any { it.eventId == "trip" && it.assigneeId == "ravi" })
    }
    @Test fun invitingTwiceAddsOnePerson() = runBlocking {
        val r = repo(); r.invite("trip", "new@example.com", MemberRole.EDITOR); r.invite("trip", "NEW@example.com", MemberRole.VIEWER)
        val added = r.data.value.event("trip")!!.members.filter { m -> data.event("trip")!!.members.none { it.personId == m.personId } }
        assertEquals(1, added.size); assertTrue(added.single().pending); assertNotNull(r.data.value.person(added.single().personId))
    }
    @Test fun undoingAClearedNoticeKeepsTheOrder() = runBlocking {
        val r = repo(); val n = data.notices[2]
        r.deleteNotice(n.id); r.restoreNotice(n)
        assertEquals(data.notices.map { it.id }, r.data.value.notices.map { it.id })
    }
    @Test fun editingAnEventKeepsEverythingElse() {
        val e = data.event("wedding")!!
        assertEquals(e, e.toDraft().toEvent(e.id, e.members))
    }
}
