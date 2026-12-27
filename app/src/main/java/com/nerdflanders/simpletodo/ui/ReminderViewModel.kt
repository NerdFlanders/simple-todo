package com.nerdflanders.simpletodo.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nerdflanders.simpletodo.TodoApplication
import com.nerdflanders.simpletodo.data.Reminder
import com.nerdflanders.simpletodo.data.initialSchedule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class ReminderListState(val items: List<Reminder>? = null, val error: String? = null)

class ReminderViewModel(application: Application, private val savedState: SavedStateHandle) :
    AndroidViewModel(application) {
    private val app = application as TodoApplication
    private val initial = initialSchedule(LocalDateTime.now())
    val text = savedState.getStateFlow("text", "")
    val date = savedState.getStateFlow("date", initial.toLocalDate().toEpochDay())
    val minute = savedState.getStateFlow("minute", initial.hour * 60 + initial.minute)
    val showingList = savedState.getStateFlow("list", false)
    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()
    private val _busyIds = MutableStateFlow<Set<Long>>(emptySet())
    val busyIds = _busyIds.asStateFlow()
    private val _listState = MutableStateFlow(ReminderListState())
    val listState = _listState.asStateFlow()
    private val _capability = MutableStateFlow(app.delivery.capability())
    val capability = _capability.asStateFlow()
    private val _focusRequest = MutableStateFlow(0)
    val focusRequest = _focusRequest.asStateFlow()
    private val _permissionPrompt = MutableStateFlow(false)
    val permissionPrompt = _permissionPrompt.asStateFlow()
    private val messages = Channel<String>(Channel.UNLIMITED)
    val events = messages.receiveAsFlow()
    private var listJob: Job? = null
    private var refreshJob: Job? = null

    init { loadList() }

    fun setText(value: String) { savedState["text"] = value }
    fun setDate(value: LocalDate) { savedState["date"] = value.toEpochDay() }
    fun setTime(value: LocalTime) { savedState["minute"] = value.hour * 60 + value.minute }
    fun showList(value: Boolean) { savedState["list"] = value }
    fun dismissPermissionPrompt() {
        _permissionPrompt.value = false
        _focusRequest.value++
    }

    fun loadList() {
        listJob?.cancel()
        listJob = viewModelScope.launch {
            try {
                app.database.reminders().observeAll().collect {
                    _listState.value = ReminderListState(items = it)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("ReminderViewModel", "Unable to load reminders", error)
                _listState.value = _listState.value.copy(error = "Could not load reminders. Please retry.")
            }
        }
    }

    fun refresh() {
        _capability.value = app.delivery.capability()
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            try {
                app.coordinator.reconcile()?.let { messages.send(it) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("ReminderViewModel", "Unable to restore alarms", error)
                messages.send("Could not restore reminder alerts. Reopen the app to retry.")
            } finally {
                _capability.value = app.delivery.capability()
            }
        }
    }

    fun add() {
        if (_saving.value) return
        if (text.value.isBlank()) {
            viewModelScope.launch { messages.send("Write a reminder first.") }
            return
        }
        val enteredText = text.value
        val local = LocalDateTime.of(
            LocalDate.ofEpochDay(date.value),
            LocalTime.of(minute.value / 60, minute.value % 60),
        )
        val zoned = local.atZone(ZoneId.systemDefault())
        if (zoned.toLocalDateTime() != local) {
            viewModelScope.launch { messages.send("This time does not exist due to daylight saving. Choose another time.") }
            return
        }
        _saving.value = true
        viewModelScope.launch {
            try {
                val result = app.coordinator.add(enteredText, zoned.toInstant().toEpochMilli())
                setText("")
                _focusRequest.value++
                _capability.value = app.delivery.capability()
                if (result.reminder.dueAt > System.currentTimeMillis() &&
                    _capability.value.warning != null &&
                    savedState.get<Boolean>("permissionPromptShown") != true
                ) {
                    savedState["permissionPromptShown"] = true
                    _permissionPrompt.value = true
                }
                messages.send(result.warning?.let { "Reminder added. $it" } ?: "Reminder added.")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("ReminderViewModel", "Unable to save reminder", error)
                messages.send("Could not save reminder. Your text has been kept; please retry.")
            } finally {
                _saving.value = false
            }
        }
    }

    fun complete(id: Long) = mutate(id, delete = false)
    fun delete(id: Long) = mutate(id, delete = true)

    private fun mutate(id: Long, delete: Boolean) {
        if (id in _busyIds.value) return
        _busyIds.value = _busyIds.value + id
        viewModelScope.launch {
            try {
                val warning = if (delete) app.coordinator.delete(id) else app.coordinator.complete(id)
                warning?.let { messages.send(it) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("ReminderViewModel", "Unable to update reminder $id", error)
                messages.send("Could not update reminder. Please retry.")
            } finally {
                _busyIds.value = _busyIds.value - id
            }
        }
    }
}
