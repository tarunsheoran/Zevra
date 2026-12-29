package com.zevra.planner.data.mock

import com.zevra.planner.model.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Invented people and events. Dates move with [today], so the app always looks current. */
fun sampleData(today: LocalDate = LocalDate.now()): PlannerData {
    val noon = today.atTime(12, 0)
    fun day(n: Int, h: Int = 9, m: Int = 0): LocalDateTime = today.plusDays(n.toLong()).atTime(LocalTime.of(h, m))
    fun rs(n: Long) = n * 100

    val me = Person("asha", "Asha Rao", "asha@example.com", "+91 90000 00001", 0)
    val people = listOf(
        Person("ravi", "Ravi Menon", "ravi@example.com", "+91 90000 00002", 1), Person("zoya", "Zoya Khan", "zoya@example.com", "+91 90000 00003", 2),
        Person("dev", "Dev Patel", "dev@example.com", "+91 90000 00004", 3), Person("tara", "Tara Singh", "tara@example.com", "+91 90000 00005", 4),
        Person("neil", "Neil D'Souza", "neil@example.com", "+91 90000 00006", 5),
    )
    val events = listOf(
        Event("wedding", "Meera and Arjun's wedding", EventKind.WEDDING, "Wedding", day(53, 15, 30), day(53, 23), "Rambagh Lawns, Jaipur", 250, rs(1_500_000),
            "Sunset ceremony on the lawn, then dinner and dancing under the lights.", Accent.ROSE,
            members = listOf(Member("asha", MemberRole.OWNER), Member("ravi", MemberRole.MANAGER), Member("zoya", MemberRole.EDITOR), Member("tara", MemberRole.VIEWER, pending = true))),
        Event("birthday", "Aarav turns 5", EventKind.BIRTHDAY, "Birthday", day(18, 16), day(18, 19), "The Treehouse Café, Pune", 30, rs(45_000),
            "Jungle theme. Two hours of games, then cake at 5:30.", Accent.MARIGOLD, members = listOf(Member("asha", MemberRole.OWNER), Member("dev", MemberRole.EDITOR))),
        Event("devconf", "Pune DevConf", EventKind.CONFERENCE, "Conference", day(73, 9), day(74, 18), "Riverside Convention Hall, Pune", 400, rs(2_200_000),
            "Two days, three tracks and one hallway full of good conversations.", Accent.INDIGO,
            members = listOf(Member("neil", MemberRole.OWNER), Member("asha", MemberRole.ADMIN), Member("dev", MemberRole.EDITOR), Member("tara", MemberRole.MANAGER))),
        Event("trip", "Monsoon trek to Rajmachi", EventKind.TRIP, "Group trip", day(31, 5, 30), day(33, 20), "Rajmachi Fort, Lonavala", 12, rs(60_000),
            "Easy pace. Tents and dinner are arranged at the base village.", Accent.LEAF, members = listOf(Member("asha", MemberRole.OWNER), Member("ravi", MemberRole.EDITOR), Member("zoya", MemberRole.EDITOR))),
        Event("offsite", "Design team offsite", EventKind.CORPORATE, "Work event", day(-20, 10), day(-20, 17), "Studio Nine, Mumbai", 18, rs(120_000),
            "A day to plan the year ahead.", Accent.PEACOCK, members = listOf(Member("asha", MemberRole.OWNER), Member("tara", MemberRole.EDITOR))),
    )
    fun subs(vararg s: Pair<String, Boolean>) = s.mapIndexed { i, (t, d) -> Subtask("s$i-$t", t, d) }
    val tasks = listOf(
        Task("t1", "wedding", "Send invitations", TaskStatus.DOING, Priority.HIGH, today.minusDays(1), "zoya", "Printed cards for family, messages for everyone else.",
            subs("Approve the design" to true, "Print 120 cards" to true, "Collect addresses" to false, "Post the cards" to false)),
        Task("t2", "wedding", "Taste the menu", TaskStatus.TODO, Priority.MEDIUM, today.plusDays(2), "asha", "Saffron Table, 11 am. Take notes on the desserts.", subs("Confirm the slot" to true, "List allergies" to false)),
        Task("t3", "wedding", "Book the venue", TaskStatus.DONE, Priority.HIGH, today.minusDays(30), "asha"),
        Task("t4", "wedding", "Choose the photographer", TaskStatus.DONE, Priority.HIGH, today.minusDays(12), "ravi"),
        Task("t5", "wedding", "Plan the flower arch", TaskStatus.DOING, Priority.LOW, today.plusDays(9), "zoya"),
        Task("t6", "wedding", "Share the day's schedule with vendors", TaskStatus.TODO, Priority.MEDIUM, today.plusDays(39), "ravi"),
        Task("t7", "wedding", "Agree the budget with both families", TaskStatus.DONE, Priority.HIGH, today.minusDays(40), "asha"),
        Task("t8", "birthday", "Order the cake", TaskStatus.TODO, Priority.HIGH, today.plusDays(4), "asha", "Lion on top. No nuts."),
        Task("t9", "birthday", "Send invitations", TaskStatus.DONE, Priority.MEDIUM, today.minusDays(3), "dev"),
        Task("t10", "birthday", "Buy return gifts", TaskStatus.TODO, Priority.LOW, today.plusDays(12), "dev"),
        Task("t11", "birthday", "Book the café", TaskStatus.DONE, Priority.HIGH, today.minusDays(9), "asha"),
        Task("t12", "devconf", "Confirm the keynote speaker", TaskStatus.DOING, Priority.HIGH, today, "asha"),
        Task("t13", "devconf", "Open registration", TaskStatus.TODO, Priority.HIGH, today.plusDays(6), "tara"),
        Task("t14", "devconf", "Book the convention hall", TaskStatus.DONE, Priority.HIGH, today.minusDays(25), "neil"),
        Task("t15", "devconf", "Design the badges", TaskStatus.TODO, Priority.LOW, today.plusDays(40), "dev"),
        Task("t16", "trip", "Collect ID copies", TaskStatus.TODO, Priority.MEDIUM, today.plusDays(10), "ravi"),
        Task("t17", "trip", "Hire tents", TaskStatus.DONE, Priority.HIGH, today.minusDays(2), "asha"),
        Task("t18", "offsite", "Share the notes", TaskStatus.DONE, Priority.MEDIUM, today.minusDays(18), "tara"),
    )
    val expenses = listOf(
        Expense("x1", "wedding", "Venue deposit", ExpenseCategory.VENUE, rs(300_000), true, today.minusDays(30)),
        Expense("x2", "wedding", "Photographer advance", ExpenseCategory.MEDIA, rs(60_000), true, today.minusDays(12)),
        Expense("x3", "wedding", "Invitation cards", ExpenseCategory.OTHER, rs(28_000), true, today.minusDays(6)),
        Expense("x4", "wedding", "Flower arch", ExpenseCategory.DECOR, rs(85_000), true, today.minusDays(3)),
        Expense("x5", "wedding", "Catering, first payment", ExpenseCategory.FOOD, rs(220_000), false, today.plusDays(5)),
        Expense("x6", "wedding", "Live band", ExpenseCategory.MUSIC, rs(90_000), false, today.plusDays(20)),
        Expense("x7", "birthday", "Café booking", ExpenseCategory.VENUE, rs(12_000), true, today.minusDays(9)),
        Expense("x8", "birthday", "Jungle decorations", ExpenseCategory.DECOR, rs(6_500), true, today.minusDays(4)),
        Expense("x9", "birthday", "Cake", ExpenseCategory.FOOD, rs(3_200), false, today.plusDays(4)),
        Expense("x10", "devconf", "Hall deposit", ExpenseCategory.VENUE, rs(500_000), true, today.minusDays(25)),
        Expense("x11", "devconf", "Lunch for 400", ExpenseCategory.FOOD, rs(360_000), false, today.plusDays(45)),
        Expense("x12", "trip", "Tents", ExpenseCategory.OTHER, rs(14_400), true, today.minusDays(2)),
        Expense("x13", "offsite", "Room and lunch", ExpenseCategory.VENUE, rs(98_000), true, today.minusDays(20)),
    )
    fun guest(i: Int, event: String, name: String, group: String, rsvp: Rsvp, plus: Int = 0, diet: String = "", invited: Boolean = true) =
        Guest("g$i", event, name, group, rsvp, invited, plusOnes = plus, phone = "+91 90000 %05d".format(100 + i), email = name.lowercase().substringBefore(' ') + "@example.com", diet = diet, look = i % 6)
    val guests = listOf(
        guest(1, "wedding", "Kabir Sethi", "Family", Rsvp.COMING, 2), guest(2, "wedding", "Ananya Iyer", "Friends", Rsvp.COMING, 1, "Vegetarian"),
        guest(3, "wedding", "Farhan Ali", "Friends", Rsvp.WAITING), guest(4, "wedding", "Lata Joshi", "Family", Rsvp.COMING, 0, "Jain"),
        guest(5, "wedding", "Rohan Das", "Work", Rsvp.DECLINED), guest(6, "wedding", "Priya Nair", "Friends", Rsvp.COMING, 1),
        guest(7, "wedding", "Imran Qureshi", "Work", Rsvp.WAITING), guest(8, "wedding", "Sunita Verma", "Family", Rsvp.WAITING, invited = false),
        guest(9, "birthday", "Vihaan and family", "School", Rsvp.COMING, 2), guest(10, "birthday", "Myra Shah", "School", Rsvp.COMING, 1, "No nuts"),
        guest(11, "birthday", "Grandma Leela", "Family", Rsvp.COMING), guest(12, "birthday", "Ishaan Roy", "School", Rsvp.WAITING),
        guest(13, "devconf", "Sana Kapoor", "Speakers", Rsvp.COMING), guest(14, "devconf", "Jatin Bose", "Speakers", Rsvp.WAITING), guest(15, "devconf", "Maya Pillai", "Sponsors", Rsvp.COMING),
        guest(16, "trip", "Omkar Kale", "Trekkers", Rsvp.COMING), guest(17, "trip", "Rhea Dutta", "Trekkers", Rsvp.COMING, 0, "Vegan"),
    )
    val schedule = listOf(
        ScheduleItem("p1", "wedding", "Guests arrive", day(53, 15, 30), day(53, 16, 15), "Main gate"), ScheduleItem("p2", "wedding", "Ceremony", day(53, 16, 30), day(53, 18), "Lawn", true),
        ScheduleItem("p3", "wedding", "Family photos", day(53, 18), day(53, 19), "Rose garden"), ScheduleItem("p4", "wedding", "Dinner", day(53, 19, 30), day(53, 21, 30), "Marquee"),
        ScheduleItem("p5", "wedding", "First dance and band", day(53, 21, 30), day(53, 23), "Marquee", true), ScheduleItem("p6", "wedding", "Menu tasting", day(2, 11), day(2, 12, 30), "Saffron Table"),
        ScheduleItem("p7", "birthday", "Jungle games", day(18, 16), day(18, 17, 15), "Garden"), ScheduleItem("p8", "birthday", "Cake", day(18, 17, 30), day(18, 18), "Garden", true),
        ScheduleItem("p9", "devconf", "Doors and coffee", day(73, 9), day(73, 10), "Foyer"), ScheduleItem("p10", "devconf", "Opening keynote", day(73, 10), day(73, 11), "Hall A", true),
        ScheduleItem("p11", "devconf", "Speaker call", day(0, 17), day(0, 17, 45), "Online"), ScheduleItem("p12", "trip", "Leave from Pune", day(31, 5, 30), day(31, 8), "Shivajinagar", true),
        ScheduleItem("p13", "wedding", "Florist visit", day(0, 14), day(0, 15), "Studio"), ScheduleItem("p14", "birthday", "Cake design chat", day(1, 10), day(1, 10, 30), "Phone"),
    )
    val vendors = listOf(
        Vendor("v1", "wedding", "Saffron Table", "Catering", rs(440_000), BookingStatus.QUOTED, 5, "+91 90000 00201", "hello@example.com", "Price is for 250 plates. Tasting booked.", 1),
        Vendor("v2", "wedding", "Copper Pot Kitchen", "Catering", rs(395_000), BookingStatus.QUOTED, 4, "+91 90000 00202", "team@example.com", "No Jain menu.", 3),
        Vendor("v3", "wedding", "Still Light Studio", "Photography", rs(180_000), BookingStatus.BOOKED, 5, "+91 90000 00203", "book@example.com", "Two photographers and a short film.", 5),
        Vendor("v4", "wedding", "The Evening Quartet", "Music", rs(90_000), BookingStatus.SHORTLISTED, 4, "+91 90000 00204", "music@example.com", "", 2),
        Vendor("v5", "birthday", "Little Lion Bakes", "Cake", rs(3_200), BookingStatus.QUOTED, 5, "+91 90000 00205", "cake@example.com", "Needs four days' notice.", 4),
        Vendor("v6", "devconf", "Clear Sound Co", "Sound and stage", rs(210_000), BookingStatus.SHORTLISTED, 4, "+91 90000 00206", "av@example.com", "", 0),
    )
    val files = listOf(
        EventFile("f1", "wedding", "Venue contract.pdf", FileKind.PDF, 1_240_000, today.minusDays(29)), EventFile("f2", "wedding", "Seating draft.xlsx", FileKind.SHEET, 86_000, today.minusDays(5)),
        EventFile("f3", "wedding", "Arch ideas.jpg", FileKind.IMAGE, 3_400_000, today.minusDays(2)), EventFile("f4", "devconf", "Speaker brief.docx", FileKind.DOC, 54_000, today.minusDays(8)),
    )
    val comments = listOf(
        Comment("c1", "wedding", "zoya", "The printer can deliver on Friday if we approve today. @Asha okay to go ahead?", noon.minusHours(5), "t1"),
        Comment("c2", "wedding", "asha", "Yes, looks lovely. Go ahead!", noon.minusHours(4), "t1"),
        Comment("c3", "wedding", "ravi", "Florist is free at 2 this afternoon.", noon.minusHours(3)),
        Comment("c4", "devconf", "tara", "@Asha the hall sent the final floor plan.", noon.minusDays(1)),
    )
    val activity = listOf(
        Activity("a1", "wedding", "zoya", "finished “Print 120 cards”", noon.minusHours(3)), Activity("a2", "wedding", "ravi", "paid the flower arch deposit", noon.minusDays(3)),
        Activity("a3", "birthday", "dev", "sent the invitations", noon.minusDays(3)), Activity("a4", "devconf", "neil", "added Tara as a manager", noon.minusDays(5)),
        Activity("a5", "trip", "asha", "booked the tents", noon.minusDays(2)),
    ).sortedByDescending { it.at }
    val notices = listOf(
        Notice("n1", NoticeKind.TASK, "“Send invitations” is overdue", "Zoya is working on it", noon.minusHours(3), false, "wedding"),
        Notice("n2", NoticeKind.PAYMENT, "Catering payment due soon", "₹2,20,000 is due in 5 days", noon.minusHours(4), false, "wedding"),
        Notice("n3", NoticeKind.RSVP, "Priya Nair is coming", "With one guest", noon.minusHours(8), false, "wedding"),
        Notice("n4", NoticeKind.TEAM, "Tara mentioned you", "“the hall sent the final floor plan”", noon.minusDays(1), true, "devconf"),
        Notice("n5", NoticeKind.BUDGET, "Aarav's party is on budget", "41% used so far", noon.minusDays(2), true, "birthday"),
        Notice("n6", NoticeKind.EVENT, "Trek time changed", "It now starts at 5:30 am", noon.minusDays(4), true, "trip"),
    )
    return PlannerData(me, people, events, tasks, expenses, guests, schedule, vendors, files, comments, activity, notices)
}
