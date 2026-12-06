package com.example.todolist.ui

import com.example.todolist.data.TodoEntity

sealed interface TodoEvent {
    data class Deleted(val todo: TodoEntity) : TodoEvent
}
