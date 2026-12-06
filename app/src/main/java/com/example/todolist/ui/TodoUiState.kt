package com.example.todolist.ui

import com.example.todolist.domain.CompletedMode
import com.example.todolist.domain.TodoGroup
import java.time.LocalDate

data class MainUiState(
    val today: LocalDate = LocalDate.now(),
    val groups: List<TodoGroup> = emptyList(),
    val hasAnyTodos: Boolean = false,
    val completedMode: CompletedMode = CompletedMode.MOVE_TO_LIST,
    val inputText: String = "",
    val inputDate: LocalDate = LocalDate.now(),
    val loading: Boolean = true,
)
