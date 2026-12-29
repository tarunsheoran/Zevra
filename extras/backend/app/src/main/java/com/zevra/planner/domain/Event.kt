package com.zevra.planner.domain

import java.time.Instant
import java.time.ZoneId

enum class Role { VIEWER, EDITOR, MANAGER, ADMIN, OWNER }

data class Event(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val start: Instant,
    val end: Instant,
    val zone: ZoneId,
    val venue: String,
    val guests: Int,
    val budgetMinor: Long,
    val currency: String,
    val accent: Accent,
    val version: Int,
    val role: Role,
    val tasksTotal: Int,
    val tasksDone: Int,
) {
    // These only decide which buttons to show. The database enforces the same rules.
    val canEdit get() = role >= Role.MANAGER
    val canEditTasks get() = role >= Role.EDITOR
    val canDelete get() = role == Role.OWNER

    fun toDraft(): EventDraft {
        val s = start.atZone(zone)
        val e = end.atZone(zone)
        val kind = EventKind.from(category)
        return EventDraft(
            kind = kind, customKind = if (kind == EventKind.OTHER) category else "", name = name,
            startDate = s.toLocalDate(), startTime = s.toLocalTime(), endDate = e.toLocalDate(), endTime = e.toLocalTime(),
            zone = zone, venue = venue, description = description, guests = if (guests == 0) "" else guests.toString(),
            budget = Money.toInput(budgetMinor, currency), currency = currency, accent = accent,
        )
    }
}
