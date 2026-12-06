package com.example.todolist.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.todolist.TodoApplication
import com.example.todolist.data.SettingsRepository
import com.example.todolist.data.TodoEntity
import com.example.todolist.data.TodoRepository
import com.example.todolist.domain.CompletedMode
import com.example.todolist.domain.buildGroups
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodoViewModel(
    private val repository: TodoRepository,
    private val settings: SettingsRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val initialToday = LocalDate.now(clock)
    private val inputText = MutableStateFlow("")
    private val inputDate = MutableStateFlow(initialToday)
    private val today = MutableStateFlow(initialToday)

    private val _events = MutableSharedFlow<TodoEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<TodoEvent> = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repository.todos,
        settings.completedMode,
        inputText,
        inputDate,
        today,
    ) { todos, mode, text, date, currentToday ->
        MainUiState(
            today = currentToday,
            groups = buildGroups(todos, currentToday, mode),
            hasAnyTodos = todos.isNotEmpty(),
            completedMode = mode,
            inputText = text,
            inputDate = date,
            loading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            today = initialToday,
            inputDate = initialToday,
        ),
    )

    val completedItems: StateFlow<List<TodoEntity>> = repository.todos
        .map { todos ->
            todos
                .filter { it.completedAt != null }
                .sortedWith(
                    compareByDescending<TodoEntity> { it.completedAt }
                        .thenByDescending { it.id },
                )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun onInputChange(text: String) {
        inputText.value = text
    }

    fun onInputDateChange(date: LocalDate) {
        inputDate.value = date
    }

    fun addTodo() {
        val title = inputText.value.trim()
        if (title.isEmpty()) return
        val date = inputDate.value
        viewModelScope.launch {
            repository.add(title, date)
            inputText.value = ""
            inputDate.value = today.value
        }
    }

    fun toggleCompleted(todo: TodoEntity) {
        viewModelScope.launch {
            repository.setCompleted(todo, todo.completedAt == null)
        }
    }

    fun reschedule(todo: TodoEntity, date: LocalDate) {
        viewModelScope.launch {
            repository.reschedule(todo, date)
        }
    }

    fun updateTodo(todo: TodoEntity, title: String, date: LocalDate) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateContent(todo, trimmed, date)
        }
    }

    fun delete(todo: TodoEntity) {
        viewModelScope.launch {
            repository.delete(todo)
            _events.emit(TodoEvent.Deleted(todo))
        }
    }

    fun restore(todo: TodoEntity) {
        viewModelScope.launch {
            repository.restore(todo)
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            repository.clearCompleted()
        }
    }

    fun setCompletedMode(mode: CompletedMode) {
        viewModelScope.launch {
            settings.setCompletedMode(mode)
        }
    }

    fun refreshToday() {
        val previousToday = today.value
        val newToday = LocalDate.now(clock)
        if (newToday != previousToday) {
            today.value = newToday
            if (inputDate.value == previousToday) {
                inputDate.value = newToday
            }
        }
    }

    companion object {
        fun factory(app: TodoApplication): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TodoViewModel(
                    repository = app.todoRepository,
                    settings = app.settingsRepository,
                )
            }
        }
    }
}
