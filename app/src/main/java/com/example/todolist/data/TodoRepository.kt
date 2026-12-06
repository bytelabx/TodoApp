package com.example.todolist.data

import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface TodoRepository {
    val todos: Flow<List<TodoEntity>>

    suspend fun add(title: String, scheduledDate: LocalDate)
    suspend fun updateContent(todo: TodoEntity, title: String, scheduledDate: LocalDate)
    suspend fun reschedule(todo: TodoEntity, scheduledDate: LocalDate)
    suspend fun setCompleted(todo: TodoEntity, completed: Boolean)
    suspend fun delete(todo: TodoEntity)
    suspend fun restore(todo: TodoEntity)
    suspend fun clearCompleted()
}

class RoomTodoRepository(
    private val dao: TodoDao,
    private val clock: Clock = Clock.systemDefaultZone(),
) : TodoRepository {
    override val todos: Flow<List<TodoEntity>> = dao.observeAll()

    override suspend fun add(title: String, scheduledDate: LocalDate) {
        dao.insert(
            TodoEntity(
                title = title,
                scheduledDate = scheduledDate.toEpochDay(),
                createdAt = clock.millis(),
            ),
        )
    }

    override suspend fun updateContent(todo: TodoEntity, title: String, scheduledDate: LocalDate) {
        dao.updateContent(todo.id, title, scheduledDate.toEpochDay())
    }

    override suspend fun reschedule(todo: TodoEntity, scheduledDate: LocalDate) {
        dao.updateDate(todo.id, scheduledDate.toEpochDay())
    }

    override suspend fun setCompleted(todo: TodoEntity, completed: Boolean) {
        dao.updateCompletedAt(todo.id, if (completed) clock.millis() else null)
    }

    override suspend fun delete(todo: TodoEntity) {
        dao.delete(todo)
    }

    override suspend fun restore(todo: TodoEntity) {
        dao.insert(todo.copy(id = 0))
    }

    override suspend fun clearCompleted() {
        dao.clearCompleted()
    }
}
