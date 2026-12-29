package com.zevra.planner.data

import com.zevra.planner.model.Comment
import com.zevra.planner.model.Event
import com.zevra.planner.model.EventFile
import com.zevra.planner.model.Expense
import com.zevra.planner.model.Guest
import com.zevra.planner.model.MemberRole
import com.zevra.planner.model.Person
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.ScheduleItem
import com.zevra.planner.model.Task
import com.zevra.planner.model.Vendor
import kotlinx.coroutines.flow.StateFlow

/**
 * The only door between the screens and their data. Today a sample version sits behind it.
 * To connect a real backend, write another class with these functions; no screen has to change.
 * Every save adds the item, or replaces the one with the same id.
 */
interface PlannerRepository {
    val data: StateFlow<PlannerData>
    suspend fun refresh()

    suspend fun saveEvent(event: Event, starterTasks: List<Task> = emptyList())
    suspend fun deleteEvent(id: String)
    suspend fun saveTask(task: Task)
    suspend fun deleteTask(id: String)
    suspend fun saveExpense(expense: Expense)
    suspend fun deleteExpense(id: String)
    suspend fun saveGuest(guest: Guest)
    suspend fun deleteGuest(id: String)
    suspend fun saveVendor(vendor: Vendor)
    suspend fun deleteVendor(id: String)
    suspend fun saveScheduleItem(item: ScheduleItem)
    suspend fun deleteScheduleItem(id: String)
    suspend fun saveFile(file: EventFile)
    suspend fun deleteFile(id: String)
    suspend fun addComment(comment: Comment)

    suspend fun invite(eventId: String, email: String, role: MemberRole)
    suspend fun setRole(eventId: String, personId: String, role: MemberRole)
    suspend fun removeMember(eventId: String, personId: String)

    suspend fun setNoticesRead(ids: Set<String>, read: Boolean)
    suspend fun deleteNotice(id: String)
    suspend fun restoreNotice(notice: com.zevra.planner.model.Notice)
    suspend fun saveProfile(me: Person)
}
