package com.zevra.planner.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zevra.planner.data.PlannerRepository
import com.zevra.planner.data.SettingsStore
import com.zevra.planner.model.Comment
import com.zevra.planner.model.Event
import com.zevra.planner.model.EventFile
import com.zevra.planner.model.Expense
import com.zevra.planner.model.Guest
import com.zevra.planner.model.MemberRole
import com.zevra.planner.model.Notice
import com.zevra.planner.model.Person
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.ScheduleItem
import com.zevra.planner.model.Task
import com.zevra.planner.model.TaskStatus
import com.zevra.planner.model.Vendor
import com.zevra.planner.model.starterChecklist
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class UiMessage(val text: String, val undo: (() -> Unit)? = null)

/** Holds what the screens show and passes every change to the repository. */
class PlannerViewModel(private val repo: PlannerRepository, val settings: SettingsStore) : ViewModel() {
    val data: StateFlow<PlannerData> = repo.data
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    var refreshing by mutableStateOf(false); private set
    /** The event whose checklist was just finished, for the petal shower. */
    var celebrate by mutableIntStateOf(0); private set

    fun say(text: String) { _messages.trySend(UiMessage(text)) }

    /** Runs one change. A failed save says so instead of failing silently. */
    private fun save(done: String? = null, undo: (suspend () -> Unit)? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (done != null) _messages.send(UiMessage(done, undo?.let { { save { it() } } }))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(UiMessage("That couldn't be saved. Try again."))
            }
        }
    }

    fun refresh() {
        if (refreshing) return
        refreshing = true
        viewModelScope.launch { try { repo.refresh() } finally { refreshing = false } }
    }

    fun saveEvent(event: Event, isNew: Boolean) = save(if (isNew) null else "Changes saved") {
        val today = LocalDate.now()
        val starters = if (isNew) starterChecklist(event.kind, event.startsAt.toLocalDate(), today).map { Task(newId(), event.id, it.title, due = it.dueOn) } else emptyList()
        repo.saveEvent(event, starters)
    }
    fun deleteEvent(id: String) = save("Event deleted") { repo.deleteEvent(id) }

    fun saveTask(task: Task) = save { repo.saveTask(task) }
    fun setStatus(task: Task, status: TaskStatus) {
        if (task.status == status) return
        val open = data.value.tasks.count { it.eventId == task.eventId && !it.isDone }
        save { repo.saveTask(task.copy(status = status)) }
        if (status == TaskStatus.DONE && open == 1) celebrate++
    }
    fun deleteTask(task: Task) = save("Task deleted", { repo.saveTask(task) }) { repo.deleteTask(task.id) }

    fun saveExpense(expense: Expense) = save { repo.saveExpense(expense) }
    fun deleteExpense(expense: Expense) = save("Expense deleted", { repo.saveExpense(expense) }) { repo.deleteExpense(expense.id) }
    fun saveGuest(guest: Guest) = save { repo.saveGuest(guest) }
    fun deleteGuest(guest: Guest) = save("Guest removed", { repo.saveGuest(guest) }) { repo.deleteGuest(guest.id) }
    fun saveVendor(vendor: Vendor) = save { repo.saveVendor(vendor) }
    fun deleteVendor(vendor: Vendor) = save("Vendor removed", { repo.saveVendor(vendor) }) { repo.deleteVendor(vendor.id) }
    fun saveScheduleItem(item: ScheduleItem) = save { repo.saveScheduleItem(item) }
    fun deleteScheduleItem(item: ScheduleItem) = save("Removed from the schedule", { repo.saveScheduleItem(item) }) { repo.deleteScheduleItem(item.id) }
    fun saveFile(file: EventFile) = save("File added") { repo.saveFile(file) }
    fun deleteFile(file: EventFile) = save("File removed", { repo.saveFile(file) }) { repo.deleteFile(file.id) }
    fun comment(eventId: String, text: String, taskId: String? = null) =
        save { repo.addComment(Comment(newId(), eventId, data.value.me.id, text.trim(), LocalDateTime.now(), taskId)) }

    fun invite(eventId: String, email: String, role: MemberRole) = save("Invitation added for $email") { repo.invite(eventId, email.trim(), role) }
    fun setRole(eventId: String, personId: String, role: MemberRole) = save { repo.setRole(eventId, personId, role) }
    fun removeMember(eventId: String, personId: String) = save("Removed from the team") { repo.removeMember(eventId, personId) }

    fun markRead(ids: Set<String>, read: Boolean = true) = save { repo.setNoticesRead(ids, read) }
    fun deleteNotice(notice: Notice) = save("Notification cleared", { repo.restoreNotice(notice) }) { repo.deleteNotice(notice.id) }
    fun saveProfile(me: Person) = save("Profile saved") { repo.saveProfile(me) }

    companion object { fun newId() = UUID.randomUUID().toString() }
}

/** What the signed-in person may do on this event. Only decides which buttons show; a backend must check too. */
fun Event.myRole(me: Person): MemberRole = members.firstOrNull { it.personId == me.id }?.role ?: MemberRole.VIEWER
val MemberRole.canEditTasks get() = this <= MemberRole.EDITOR
val MemberRole.canEditEvent get() = this <= MemberRole.MANAGER
val MemberRole.canManagePeople get() = this <= MemberRole.ADMIN
