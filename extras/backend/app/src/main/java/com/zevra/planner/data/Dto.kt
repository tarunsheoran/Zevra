package com.zevra.planner.data

import com.zevra.planner.domain.Accent
import com.zevra.planner.domain.Event
import com.zevra.planner.domain.EventDraft
import com.zevra.planner.domain.Role
import com.zevra.planner.domain.Task
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class EventDto(
    val id: String,
    val name: String,
    val category: String,
    val description: String = "",
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("time_zone") val timeZone: String,
    val venue: String = "",
    @SerialName("expected_guests") val expectedGuests: Int = 0,
    @SerialName("budget_minor") val budgetMinor: Long = 0,
    val currency: String = "INR",
    val accent: String = "marigold",
    val version: Int = 1,
    @SerialName("my_role") val myRole: String = "viewer",
    @SerialName("task_total") val taskTotal: Int = 0,
    @SerialName("task_done") val taskDone: Int = 0,
) {
    fun toDomain() = Event(
        id = id, name = name, category = category, description = description,
        start = OffsetDateTime.parse(startsAt).toInstant(), end = OffsetDateTime.parse(endsAt).toInstant(),
        zone = runCatching { ZoneId.of(timeZone) }.getOrDefault(ZoneId.systemDefault()),
        venue = venue, guests = expectedGuests, budgetMinor = budgetMinor, currency = currency,
        accent = Accent.from(accent), version = version,
        role = Role.entries.firstOrNull { it.name.equals(myRole, ignoreCase = true) } ?: Role.VIEWER,
        tasksTotal = taskTotal, tasksDone = taskDone,
    )
}

@Serializable
data class TaskDto(
    val id: String,
    @SerialName("event_id") val eventId: String,
    val title: String,
    @SerialName("due_on") val dueOn: String? = null,
    @SerialName("is_done") val isDone: Boolean = false,
) {
    fun toDomain() = Task(id, eventId, title, dueOn?.let(LocalDate::parse), isDone)
}

@Serializable
data class ProfileDto(val id: String, @SerialName("full_name") val fullName: String = "")

@Serializable
data class HomeCache(val events: List<EventDto>, val due: List<TaskDto>)

fun Task.toJson(): JsonObject = buildJsonObject {
    put("id", id)
    put("event_id", eventId)
    put("title", title)
    put("due_on", dueOn?.toString())
    put("is_done", isDone)
}

/** Only call once the draft has no errors. */
fun EventDraft.toJson(): JsonObject = buildJsonObject {
    put("name", name.trim())
    put("category", category)
    put("description", description.trim())
    put("starts_at", requireNotNull(start).toString())
    put("ends_at", requireNotNull(end).toString())
    put("time_zone", zone.id)
    put("venue", venue.trim())
    put("expected_guests", requireNotNull(guestCount))
    put("budget_minor", requireNotNull(budgetMinor))
    put("currency", currency)
    put("accent", accent.key)
}
