package com.example.todolist.domain

import com.example.todolist.data.TodoEntity
import java.time.LocalDate

data class TodoGroup(
    val date: LocalDate,
    val isOverdue: Boolean,
    val showOverdueBadge: Boolean,
    val items: List<TodoEntity>,
)

fun buildGroups(
    todos: List<TodoEntity>,
    today: LocalDate,
    mode: CompletedMode,
): List<TodoGroup> {
    val visible = when (mode) {
        CompletedMode.MOVE_TO_LIST -> todos.filter { it.completedAt == null }
        CompletedMode.KEEP_INLINE -> todos
    }

    return visible
        .groupBy { LocalDate.ofEpochDay(it.scheduledDate) }
        .toSortedMap()
        .map { (date, items) ->
            val sorted = items.sortedWith(compareBy<TodoEntity> { it.createdAt }.thenBy { it.id })
            val isOverdue = date.isBefore(today)
            TodoGroup(
                date = date,
                isOverdue = isOverdue,
                showOverdueBadge = isOverdue && sorted.any { it.completedAt == null },
                items = sorted,
            )
        }
}
