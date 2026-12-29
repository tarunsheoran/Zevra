package com.zevra.planner.domain

import java.time.LocalDate

data class StarterTask(val title: String, val daysBefore: Int)

/** Event kinds offered when creating an event. Only a starting point: any custom kind works too. */
enum class EventKind(val label: String, val accent: Accent, val tasks: List<StarterTask>) {
    WEDDING("Wedding", Accent.ROSE, listOf(
        StarterTask("Agree the budget with both families", 240), StarterTask("Book the venue", 210),
        StarterTask("Book photographer and videographer", 180), StarterTask("Choose the caterer and taste the menu", 120),
        StarterTask("Finalise the guest list", 90), StarterTask("Send invitations", 60),
        StarterTask("Confirm outfits and fittings", 45), StarterTask("Share the day's schedule with vendors", 14),
        StarterTask("Confirm the final headcount", 7), StarterTask("Pack an emergency kit", 1),
    )),
    BIRTHDAY("Birthday", Accent.MARIGOLD, listOf(
        StarterTask("Pick a theme", 30), StarterTask("Book the place", 28), StarterTask("Send invitations", 21),
        StarterTask("Order the cake", 10), StarterTask("Plan games and music", 7),
        StarterTask("Buy decorations and return gifts", 5), StarterTask("Confirm who is coming", 3),
        StarterTask("Set up and charge the speaker", 0),
    )),
    CONFERENCE("Conference", Accent.INDIGO, listOf(
        StarterTask("Define the audience and goals", 180), StarterTask("Book the venue", 150),
        StarterTask("Invite speakers", 120), StarterTask("Open registration", 90), StarterTask("Confirm sponsors", 75),
        StarterTask("Publish the agenda", 45), StarterTask("Order badges and signage", 21),
        StarterTask("Brief staff and volunteers", 5), StarterTask("Run the AV and Wi-Fi check", 1),
    )),
    CORPORATE("Work event", Accent.PEACOCK, listOf(
        StarterTask("Get budget approval", 60), StarterTask("Book the venue", 45), StarterTask("Send calendar invites", 30),
        StarterTask("Arrange catering", 21), StarterTask("Prepare the presentation", 7),
        StarterTask("Test the AV setup", 1),
    )),
    CONCERT("Concert or show", Accent.PLUM, listOf(
        StarterTask("Confirm the artists", 120), StarterTask("Book the venue", 110),
        StarterTask("Apply for permits and licences", 90), StarterTask("Hire sound and lighting", 60),
        StarterTask("Start promotion", 45), StarterTask("Plan security and first aid", 30),
        StarterTask("Run the sound check", 0),
    )),
    TRIP("Group trip", Accent.LEAF, listOf(
        StarterTask("Agree dates with everyone", 60), StarterTask("Book travel", 45), StarterTask("Book the stay", 45),
        StarterTask("Plan the daily itinerary", 21), StarterTask("Check IDs and documents", 14),
        StarterTask("Share the packing list", 7),
    )),
    OTHER("Something else", Accent.MARIGOLD, listOf(
        StarterTask("Set the budget", 45), StarterTask("Book the place", 30), StarterTask("Invite people", 21),
        StarterTask("Confirm the final plan", 3),
    ));

    companion object {
        fun from(category: String) = entries.firstOrNull { it.label.equals(category, ignoreCase = true) } ?: OTHER
    }
}

enum class Accent(val key: String, val label: String) {
    MARIGOLD("marigold", "Honey"), ROSE("rose", "Blush"), PEACOCK("peacock", "Mist"),
    LEAF("leaf", "Sage"), INDIGO("indigo", "Sky"), PLUM("plum", "Lilac");

    companion object { fun from(key: String) = entries.firstOrNull { it.key == key } ?: MARIGOLD }
}

data class PlannedTask(val title: String, val dueOn: LocalDate)

/** Turns "days before" into real dates. Short-notice events pull missed dates up to today, never into the past. */
fun starterChecklist(kind: EventKind, eventDate: LocalDate, today: LocalDate): List<PlannedTask> {
    val earliest = minOf(today, eventDate)
    return kind.tasks.map { PlannedTask(it.title, maxOf(eventDate.minusDays(it.daysBefore.toLong()), earliest)) }
}
