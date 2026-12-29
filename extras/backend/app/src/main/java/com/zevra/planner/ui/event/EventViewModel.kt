package com.zevra.planner.ui.event

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zevra.planner.data.EventRepository
import com.zevra.planner.data.Outcome
import com.zevra.planner.domain.Task
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class EventViewModel(private val repo: EventRepository, val eventId: String) : ViewModel() {
    var event by mutableStateOf(repo.peek(eventId)); private set
    var tasks by mutableStateOf<List<Task>?>(null); private set
    var error by mutableStateOf<String?>(null); private set
    var offline by mutableStateOf(false); private set
    var refreshing by mutableStateOf(false); private set
    var deleting by mutableStateOf(false); private set
    var gone by mutableStateOf(false); private set
    /** Goes up each time the last open task is ticked. */
    var celebrate by mutableIntStateOf(0); private set
    val snackbar = SnackbarHostState()

    private var loading: Job? = null
    private var pending = 0
    private val saves = Mutex()

    fun refresh(byHand: Boolean = false) {
        if (loading?.isActive == true || pending > 0) return
        loading = viewModelScope.launch {
            refreshing = byHand
            repo.peek(eventId)?.let { event = it }
            if (event == null) {
                repo.cachedHome()
                event = repo.peek(eventId)
            }
            if (tasks == null) tasks = repo.cachedTasks(eventId)
            val newEvent = repo.event(eventId)
            val newTasks = repo.tasks(eventId)
            val failed = listOf(newEvent, newTasks).filterIsInstance<Outcome.Failed>().firstOrNull()
            // A change made while this was loading is newer than what came back.
            if (pending == 0) {
                if (newEvent is Outcome.Ok) event = newEvent.value
                if (newTasks is Outcome.Ok) tasks = newTasks.value
            }
            offline = failed?.offline == true
            error = failed?.message
            refreshing = false
            if (failed != null && !failed.offline && event != null) launch { snackbar.showSnackbar(failed.message) }
        }
    }

    fun toggle(task: Task, done: Boolean) {
        val wasOpen = tasks.orEmpty().count { !it.isDone }
        change({ list -> list.map { if (it.id == task.id) it.copy(isDone = done) else it } }, { list -> list.map { if (it.id == task.id) it.copy(isDone = !done) else it } }) {
            repo.setDone(task.id, done)
        }
        if (done && wasOpen == 1) celebrate++
    }

    fun add(title: String, due: LocalDate?) {
        val task = Task(UUID.randomUUID().toString(), eventId, title.trim(), due, false)
        change({ it + task }, { list -> list.filter { it.id != task.id } }) { repo.addTask(task) }
    }

    fun edit(task: Task, title: String, due: LocalDate?) {
        val new = task.copy(title = title.trim(), dueOn = due)
        if (new == task) return
        change({ list -> list.map { if (it.id == task.id) it.copy(title = new.title, dueOn = new.dueOn) else it } },
            { list -> list.map { if (it.id == task.id) it.copy(title = task.title, dueOn = task.dueOn) else it } }) { repo.saveTask(new) }
    }

    fun remove(task: Task) {
        change({ list -> list.filter { it.id != task.id } }, { it + task }, onSaved = {
            val answer = snackbar.showSnackbar("Task deleted", "Undo", duration = SnackbarDuration.Short)
            if (answer == SnackbarResult.ActionPerformed) {
                change({ it + task }, { list -> list.filter { it.id != task.id } }) { repo.addTask(task) }
            }
        }) { repo.deleteTask(task.id) }
    }

    /** Shows a change at once, then puts it back and says why if it couldn't be saved. */
    private fun change(
        apply: (List<Task>) -> List<Task>, undo: (List<Task>) -> List<Task>,
        onSaved: suspend () -> Unit = {}, save: suspend () -> Outcome<Unit>,
    ) {
        tasks = apply(tasks.orEmpty())
        pending++
        viewModelScope.launch {
            // One at a time and in order, so quick taps on the same task end up as tapped.
            val result = saves.withLock { save() }
            pending--
            when (result) {
                is Outcome.Ok -> onSaved()
                is Outcome.Failed -> {
                    tasks = undo(tasks.orEmpty())
                    snackbar.showSnackbar(result.message)
                }
            }
        }
    }

    fun delete() {
        if (deleting) return
        deleting = true
        viewModelScope.launch {
            val result = repo.delete(eventId)
            deleting = false
            when (result) {
                is Outcome.Ok -> gone = true
                is Outcome.Failed -> snackbar.showSnackbar(result.message)
            }
        }
    }
}
