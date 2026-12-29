package com.zevra.planner.data

import com.zevra.planner.domain.Event
import com.zevra.planner.domain.EventDraft
import com.zevra.planner.domain.EventKind
import com.zevra.planner.domain.Task
import com.zevra.planner.domain.starterChecklist
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class HomeData(val events: List<Event>, val due: List<Task>)

class EventRepository(
    private val client: SupabaseClient,
    private val cache: LocalCache,
    private val userId: () -> String?,
) {
    /** Lets an event page draw its cover on the first frame, before anything loads. */
    private val seen = ConcurrentHashMap<String, Event>()
    fun peek(id: String): Event? = seen[id]
    fun forgetAll() = seen.clear()

    private fun user() = requireNotNull(userId()) { "Not signed in" }
    private fun remember(events: List<Event>) = events.onEach { seen[it.id] = it }

    private fun HomeCache.toDomain() =
        HomeData(remember(events.map { it.toDomain() }), due.map { it.toDomain() })

    suspend fun cachedHome(): HomeData? = cache.read(user(), "home", HomeCache.serializer())?.toDomain()

    suspend fun home(today: LocalDate): Outcome<HomeData> = attempt {
        val events = client.from("event_overview").select { order("starts_at", Order.ASCENDING) }.decodeList<EventDto>()
        val due = client.from("tasks").select {
            filter {
                eq("is_done", false)
                lte("due_on", today.plusDays(7).toString())
            }
            order("due_on", Order.ASCENDING)
            limit(30)
        }.decodeList<TaskDto>()
        HomeCache(events, due).also { cache.write(user(), "home", HomeCache.serializer(), it) }.toDomain()
    }

    suspend fun event(id: String): Outcome<Event> = attempt { fetch(id) ?: throw NothingChanged() }

    private suspend fun fetch(id: String): Event? =
        client.from("event_overview").select { filter { eq("id", id) } }
            .decodeSingleOrNull<EventDto>()?.toDomain()?.also { seen[id] = it }

    suspend fun cachedTasks(eventId: String): List<Task>? =
        cache.read(user(), "tasks_$eventId", ListSerializer(TaskDto.serializer()))?.map { it.toDomain() }

    suspend fun tasks(eventId: String): Outcome<List<Task>> = attempt {
        val rows = client.from("tasks").select { filter { eq("event_id", eventId) } }.decodeList<TaskDto>()
        cache.write(user(), "tasks_$eventId", ListSerializer(TaskDto.serializer()), rows)
        rows.map { it.toDomain() }
    }

    /** The id is made once per form, so pressing "Create" twice can't make two events. */
    suspend fun create(id: String, draft: EventDraft, today: LocalDate): Outcome<Unit> = attempt {
        val event = buildJsonObject {
            put("id", id)
            draft.toJson().forEach { (key, value) -> put(key, value) }
        }
        val tasks = buildJsonArray {
            starterChecklist(draft.kind ?: EventKind.OTHER, requireNotNull(draft.startDate), today).forEach { task ->
                add(buildJsonObject { put("title", task.title); put("due_on", task.dueOn.toString()) })
            }
        }
        client.postgrest.rpc("create_event", buildJsonObject { put("p_event", event); put("p_tasks", tasks) })
        // The event is saved. If this read fails, the event page loads it again.
        attempt { fetch(id) }
        Unit
    }

    suspend fun update(id: String, version: Int, draft: EventDraft): Outcome<Unit> = attempt {
        val changed = client.from("events").update(draft.toJson()) {
            filter { eq("id", id); eq("version", version) }
            select()
        }.decodeList<EventDto>()
        if (changed.isEmpty()) {
            fetch(id)
            throw EditConflict()
        }
        attempt { fetch(id) }
        Unit
    }

    suspend fun delete(id: String): Outcome<Unit> = attempt {
        val gone = client.from("events").delete { filter { eq("id", id) }; select() }.decodeList<EventDto>()
        if (gone.isEmpty()) throw NothingChanged()
        seen.remove(id)
        cache.remove(user(), "tasks_$id")
    }

    suspend fun addTask(task: Task): Outcome<Unit> = attempt {
        client.from("tasks").insert(buildJsonArray { add(task.toJson()) })
        Unit
    }

    suspend fun saveTask(task: Task): Outcome<Unit> = attempt {
        val body = buildJsonObject {
            put("title", task.title)
            put("due_on", task.dueOn?.toString())
        }
        requireChange(client.from("tasks").update(body) { filter { eq("id", task.id) }; select() }.decodeList())
    }

    suspend fun setDone(taskId: String, done: Boolean): Outcome<Unit> = attempt {
        val body = buildJsonObject { put("is_done", done) }
        requireChange(client.from("tasks").update(body) { filter { eq("id", taskId) }; select() }.decodeList())
    }

    suspend fun deleteTask(taskId: String): Outcome<Unit> = attempt {
        requireChange(client.from("tasks").delete { filter { eq("id", taskId) }; select() }.decodeList())
    }

    private fun requireChange(rows: List<TaskDto>) {
        if (rows.isEmpty()) throw NothingChanged()
    }
}
