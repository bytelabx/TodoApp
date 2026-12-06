package com.example.todolist.data

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RoomTodoRepositoryTest {
    private val today = LocalDate.of(2026, 11, 29)
    private val clock = Clock.fixed(Instant.parse("2026-11-29T08:00:00Z"), ZoneOffset.UTC)
    private lateinit var dao: FakeTodoDao
    private lateinit var repository: RoomTodoRepository

    @Before
    fun setUp() {
        dao = FakeTodoDao()
        repository = RoomTodoRepository(dao, clock)
    }

    @Test
    fun addInsertsUncompletedTodo() = runTest {
        repository.add("buy milk", today)

        val item = repository.todos.first().single()
        assertEquals("buy milk", item.title)
        assertEquals(today.toEpochDay(), item.scheduledDate)
        assertNull(item.completedAt)
    }

    @Test
    fun rescheduleOnlyChangesDate() = runTest {
        repository.add("task", today)
        val item = repository.todos.first().single()

        repository.reschedule(item, today.plusDays(2))

        val updated = repository.todos.first().single()
        assertEquals(today.plusDays(2).toEpochDay(), updated.scheduledDate)
        assertEquals(item.createdAt, updated.createdAt)
        assertEquals(item.title, updated.title)
    }

    @Test
    fun setCompletedAndBack() = runTest {
        repository.add("task", today)
        val item = repository.todos.first().single()

        repository.setCompleted(item, true)
        val completed = repository.todos.first().single()
        assertNotNull(completed.completedAt)

        repository.setCompleted(completed, false)
        assertNull(repository.todos.first().single().completedAt)
    }

    @Test
    fun restoreCreatesNewId() = runTest {
        repository.add("task", today)
        val item = repository.todos.first().single()
        repository.delete(item)
        assertTrue(repository.todos.first().isEmpty())

        repository.restore(item)

        val restored = repository.todos.first().single()
        assertNotEquals(item.id, restored.id)
        assertEquals(item.title, restored.title)
    }

    @Test
    fun clearCompletedRemovesOnlyCompleted() = runTest {
        repository.add("a", today)
        repository.add("b", today)
        val items = repository.todos.first()

        repository.setCompleted(items[0], true)
        repository.clearCompleted()

        val remaining = repository.todos.first().single()
        assertEquals("b", remaining.title)
    }
}

private class FakeTodoDao : TodoDao {
    private val items = MutableStateFlow<List<TodoEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<TodoEntity>> = items.map { list ->
        list.sortedWith(
            compareBy<TodoEntity> { it.scheduledDate }
                .thenBy { it.createdAt }
                .thenBy { it.id },
        )
    }

    override suspend fun insert(todo: TodoEntity): Long {
        val id = if (todo.id == 0L) nextId++ else todo.id
        items.value = items.value + todo.copy(id = id)
        return id
    }

    override suspend fun update(todo: TodoEntity) {
        items.value = items.value.map { if (it.id == todo.id) todo else it }
    }

    override suspend fun delete(todo: TodoEntity) {
        items.value = items.value.filterNot { it.id == todo.id }
    }

    override suspend fun updateCompletedAt(id: Long, completedAt: Long?) {
        items.value = items.value.map {
            if (it.id == id) it.copy(completedAt = completedAt) else it
        }
    }

    override suspend fun updateDate(id: Long, scheduledDate: Long) {
        items.value = items.value.map {
            if (it.id == id) it.copy(scheduledDate = scheduledDate) else it
        }
    }

    override suspend fun updateContent(id: Long, title: String, scheduledDate: Long) {
        items.value = items.value.map {
            if (it.id == id) it.copy(title = title, scheduledDate = scheduledDate) else it
        }
    }

    override suspend fun clearCompleted() {
        items.value = items.value.filter { it.completedAt == null }
    }
}
