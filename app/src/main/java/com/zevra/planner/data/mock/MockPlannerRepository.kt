package com.zevra.planner.data.mock

import com.zevra.planner.data.PlannerRepository
import com.zevra.planner.model.Activity
import com.zevra.planner.model.Comment
import com.zevra.planner.model.Event
import com.zevra.planner.model.EventFile
import com.zevra.planner.model.Expense
import com.zevra.planner.model.Guest
import com.zevra.planner.model.Member
import com.zevra.planner.model.MemberRole
import com.zevra.planner.model.Notice
import com.zevra.planner.model.Person
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.ScheduleItem
import com.zevra.planner.model.Task
import com.zevra.planner.model.Vendor
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Sample data held in memory. Closing the app resets it. */
class MockPlannerRepository(start: PlannerData, private val now: () -> LocalDateTime = LocalDateTime::now) : PlannerRepository {
    private val state = MutableStateFlow(start)
    override val data: StateFlow<PlannerData> = state

    /** Stands in for a network call, so loading states can be seen. */
    override suspend fun refresh() = delay(700)

    private fun <T> List<T>.put(item: T, id: (T) -> String): List<T> =
        if (any { id(it) == id(item) }) map { if (id(it) == id(item)) item else it } else this + item

    private fun PlannerData.log(eventId: String, text: String) =
        copy(activity = listOf(Activity(UUID.randomUUID().toString(), eventId, me.id, text, now())) + activity)

    override suspend fun saveEvent(event: Event, starterTasks: List<Task>) = state.update {
        val isNew = it.event(event.id) == null
        it.copy(events = it.events.put(event, Event::id), tasks = it.tasks + starterTasks)
            .log(event.id, if (isNew) "created this event" else "updated the event details")
    }

    override suspend fun deleteEvent(id: String) = state.update { d ->
        d.copy(
            events = d.events.filter { it.id != id }, tasks = d.tasks.filter { it.eventId != id }, expenses = d.expenses.filter { it.eventId != id },
            guests = d.guests.filter { it.eventId != id }, schedule = d.schedule.filter { it.eventId != id }, vendors = d.vendors.filter { it.eventId != id },
            files = d.files.filter { it.eventId != id }, comments = d.comments.filter { it.eventId != id },
            activity = d.activity.filter { it.eventId != id }, notices = d.notices.filter { it.eventId != id },
        )
    }

    override suspend fun saveTask(task: Task) = state.update { d ->
        val old = d.tasks.firstOrNull { it.id == task.id }
        val next = d.copy(tasks = d.tasks.put(task, Task::id))
        when {
            old == null -> next.log(task.eventId, "added “${task.title}”")
            old.status != task.status -> next.log(task.eventId, "moved “${task.title}” to ${task.status.label.lowercase()}")
            else -> next
        }
    }
    override suspend fun deleteTask(id: String) = state.update { d -> d.copy(tasks = d.tasks.filter { it.id != id }, comments = d.comments.filter { it.taskId != id }) }

    override suspend fun saveExpense(expense: Expense) = state.update {
        val isNew = it.expenses.none { e -> e.id == expense.id }
        it.copy(expenses = it.expenses.put(expense, Expense::id)).let { d -> if (isNew) d.log(expense.eventId, "added the expense “${expense.title}”") else d }
    }
    override suspend fun deleteExpense(id: String) = state.update { d -> d.copy(expenses = d.expenses.filter { it.id != id }) }

    override suspend fun saveGuest(guest: Guest) = state.update { it.copy(guests = it.guests.put(guest, Guest::id)) }
    override suspend fun deleteGuest(id: String) = state.update { d -> d.copy(guests = d.guests.filter { it.id != id }) }

    override suspend fun saveVendor(vendor: Vendor) = state.update { d ->
        val old = d.vendors.firstOrNull { it.id == vendor.id }
        val next = d.copy(vendors = d.vendors.put(vendor, Vendor::id))
        if (old != null && old.status != vendor.status) next.log(vendor.eventId, "marked ${vendor.name} as ${vendor.status.label.lowercase()}") else next
    }
    override suspend fun deleteVendor(id: String) = state.update { d -> d.copy(vendors = d.vendors.filter { it.id != id }) }

    override suspend fun saveScheduleItem(item: ScheduleItem) = state.update { it.copy(schedule = it.schedule.put(item, ScheduleItem::id)) }
    override suspend fun deleteScheduleItem(id: String) = state.update { d -> d.copy(schedule = d.schedule.filter { it.id != id }) }

    override suspend fun saveFile(file: EventFile) = state.update { it.copy(files = it.files.put(file, EventFile::id)).log(file.eventId, "added the file ${file.name}") }
    override suspend fun deleteFile(id: String) = state.update { d -> d.copy(files = d.files.filter { it.id != id }) }

    override suspend fun addComment(comment: Comment) = state.update { it.copy(comments = it.comments + comment) }

    private fun members(eventId: String, change: (List<Member>) -> List<Member>) = state.update { d ->
        d.copy(events = d.events.map { if (it.id == eventId) it.copy(members = change(it.members)) else it })
    }

    override suspend fun invite(eventId: String, email: String, role: MemberRole) {
        val known = data.value.people.firstOrNull { it.email.equals(email, ignoreCase = true) }
        val person = known ?: Person(UUID.randomUUID().toString(), email.substringBefore('@').replaceFirstChar { it.uppercase() }, email, look = email.length % 6)
        if (known == null) state.update { it.copy(people = it.people + person) }
        members(eventId) { list -> if (list.any { it.personId == person.id }) list else list + Member(person.id, role, pending = true) }
        state.update { it.log(eventId, "invited $email") }
    }

    override suspend fun setRole(eventId: String, personId: String, role: MemberRole) =
        members(eventId) { list -> list.map { if (it.personId == personId && it.role != MemberRole.OWNER) it.copy(role = role) else it } }

    override suspend fun removeMember(eventId: String, personId: String) {
        members(eventId) { list -> list.filter { it.personId != personId || it.role == MemberRole.OWNER } }
        state.update { d -> d.copy(tasks = d.tasks.map { if (it.eventId == eventId && it.assigneeId == personId) it.copy(assigneeId = null) else it }) }
    }

    override suspend fun setNoticesRead(ids: Set<String>, read: Boolean) = state.update { d -> d.copy(notices = d.notices.map { if (it.id in ids) it.copy(read = read) else it }) }
    override suspend fun deleteNotice(id: String) = state.update { d -> d.copy(notices = d.notices.filter { it.id != id }) }
    override suspend fun restoreNotice(notice: Notice) = state.update { d -> d.copy(notices = (d.notices.filter { it.id != notice.id } + notice).sortedByDescending { it.at }) }
    override suspend fun saveProfile(me: Person) = state.update { it.copy(me = me) }
}
