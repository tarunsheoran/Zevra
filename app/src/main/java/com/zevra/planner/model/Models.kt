package com.zevra.planner.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** [look] picks one of the drawn portraits. */
data class Person(val id: String, val name: String, val email: String, val phone: String = "", val look: Int = 0) {
    val firstName get() = name.substringBefore(' ')
}

enum class MemberRole(val label: String, val can: String) {
    OWNER("Owner", "Full control, including deleting the event"),
    ADMIN("Admin", "Edit everything and manage people"),
    MANAGER("Manager", "Edit everything, but not people"),
    EDITOR("Editor", "Edit tasks, guests, schedule and files"),
    VIEWER("Viewer", "See everything and comment"),
}

data class Member(val personId: String, val role: MemberRole, val pending: Boolean = false)

data class Event(
    val id: String, val name: String, val kind: EventKind, val category: String,
    val startsAt: LocalDateTime, val endsAt: LocalDateTime, val venue: String,
    val expectedGuests: Int, val budgetMinor: Long, val description: String,
    val accent: Accent, val photo: String? = null, val currency: String = "INR", val members: List<Member> = emptyList(),
) {
    val zone: ZoneId get() = ZoneId.systemDefault()
    val start get() = startsAt.atZone(zone).toInstant()
    val end get() = endsAt.atZone(zone).toInstant()
}

enum class TaskStatus(val label: String) { TODO("To do"), DOING("In progress"), DONE("Done") }
enum class Priority(val label: String) { LOW("Low"), MEDIUM("Medium"), HIGH("High") }

data class Subtask(val id: String, val title: String, val done: Boolean = false)

data class Task(
    val id: String, val eventId: String, val title: String, val status: TaskStatus = TaskStatus.TODO,
    val priority: Priority = Priority.MEDIUM, val due: LocalDate? = null, val assigneeId: String? = null,
    val notes: String = "", val subtasks: List<Subtask> = emptyList(),
) {
    val isDone get() = status == TaskStatus.DONE
}

/** Fixed order, so each category always keeps the same chart colour. */
enum class ExpenseCategory(val label: String) {
    VENUE("Venue"), FOOD("Food"), DECOR("Decor"), MEDIA("Photo and video"), MUSIC("Music"), OTHER("Other")
}

data class Expense(
    val id: String, val eventId: String, val title: String, val category: ExpenseCategory,
    val amountMinor: Long, val paid: Boolean, val date: LocalDate,
)

enum class Rsvp(val label: String) { COMING("Coming"), WAITING("No reply"), DECLINED("Not coming") }

data class Guest(
    val id: String, val eventId: String, val name: String, val group: String, val rsvp: Rsvp = Rsvp.WAITING,
    val invited: Boolean = false, val arrived: Boolean = false, val plusOnes: Int = 0,
    val phone: String = "", val email: String = "", val diet: String = "", val look: Int = 0,
)

data class ScheduleItem(
    val id: String, val eventId: String, val title: String, val start: LocalDateTime, val end: LocalDateTime,
    val place: String = "", val milestone: Boolean = false,
)

enum class BookingStatus(val label: String) { SHORTLISTED("Shortlisted"), QUOTED("Quote received"), BOOKED("Booked") }

data class Vendor(
    val id: String, val eventId: String, val name: String, val service: String, val priceMinor: Long,
    val status: BookingStatus, val rating: Int, val phone: String = "", val email: String = "", val notes: String = "", val look: Int = 0,
)

enum class FileKind(val label: String) { PDF("PDF"), IMAGE("Image"), SHEET("Spreadsheet"), DOC("Document") }

data class EventFile(val id: String, val eventId: String, val name: String, val kind: FileKind, val bytes: Long, val addedOn: LocalDate, val uri: String? = null)

data class Comment(val id: String, val eventId: String, val authorId: String, val text: String, val at: LocalDateTime, val taskId: String? = null)
data class Activity(val id: String, val eventId: String, val personId: String, val text: String, val at: LocalDateTime)

enum class NoticeKind(val label: String) { TASK("Tasks"), EVENT("Events"), TEAM("Team"), BUDGET("Budget"), PAYMENT("Payments"), RSVP("Guest replies") }

data class Notice(val id: String, val kind: NoticeKind, val title: String, val body: String, val at: LocalDateTime, val read: Boolean, val eventId: String?)

/** Everything the screens draw. A real backend fills the same shape. */
data class PlannerData(
    val me: Person, val people: List<Person> = emptyList(), val events: List<Event> = emptyList(), val tasks: List<Task> = emptyList(),
    val expenses: List<Expense> = emptyList(), val guests: List<Guest> = emptyList(), val schedule: List<ScheduleItem> = emptyList(),
    val vendors: List<Vendor> = emptyList(), val files: List<EventFile> = emptyList(), val comments: List<Comment> = emptyList(),
    val activity: List<Activity> = emptyList(), val notices: List<Notice> = emptyList(),
) {
    fun event(id: String?) = events.firstOrNull { it.id == id }
    fun person(id: String?) = if (id == me.id) me else people.firstOrNull { it.id == id }
}
