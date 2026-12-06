package com.example.todolist.domain

import com.example.todolist.data.TodoEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoGroupingTest {
    private val today = LocalDate.of(2026, 11, 29)

    private fun todo(
        id: Long,
        date: LocalDate,
        createdAt: Long = id,
        completedAt: Long? = null,
    ) = TodoEntity(
        id = id,
        title = "t$id",
        scheduledDate = date.toEpochDay(),
        createdAt = createdAt,
        completedAt = completedAt,
    )

    @Test
    fun groupsAreSortedByDateAndItemsByCreation() {
        val groups = buildGroups(
            listOf(
                todo(1, today.plusDays(2), createdAt = 20),
                todo(2, today, createdAt = 30),
                todo(3, today, createdAt = 10),
                todo(4, today.minusDays(1), createdAt = 5),
            ),
            today,
            CompletedMode.MOVE_TO_LIST,
        )

        assertEquals(
            listOf(today.minusDays(1), today, today.plusDays(2)),
            groups.map { it.date },
        )
        assertEquals(listOf(3L, 2L), groups[1].items.map { it.id })
    }

    @Test
    fun moveModeHidesCompletedItems() {
        val groups = buildGroups(
            listOf(todo(1, today, completedAt = 100), todo(2, today)),
            today,
            CompletedMode.MOVE_TO_LIST,
        )

        assertEquals(listOf(2L), groups.single().items.map { it.id })
    }

    @Test
    fun inlineModeKeepsCompletedItems() {
        val groups = buildGroups(
            listOf(todo(1, today, completedAt = 100), todo(2, today)),
            today,
            CompletedMode.KEEP_INLINE,
        )

        assertEquals(listOf(1L, 2L), groups.single().items.map { it.id })
    }

    @Test
    fun pastGroupWithUnfinishedTaskShowsOverdueBadge() {
        val group = buildGroups(
            listOf(
                todo(1, today.minusDays(1)),
                todo(2, today.minusDays(1), completedAt = 100),
            ),
            today,
            CompletedMode.KEEP_INLINE,
        ).single()

        assertTrue(group.isOverdue)
        assertTrue(group.showOverdueBadge)
    }

    @Test
    fun pastGroupWithOnlyCompletedTasksHasNoBadge() {
        val group = buildGroups(
            listOf(todo(1, today.minusDays(1), completedAt = 100)),
            today,
            CompletedMode.KEEP_INLINE,
        ).single()

        assertTrue(group.isOverdue)
        assertFalse(group.showOverdueBadge)
    }

    @Test
    fun todayGroupIsNotOverdue() {
        val group = buildGroups(
            listOf(todo(1, today)),
            today,
            CompletedMode.MOVE_TO_LIST,
        ).single()

        assertFalse(group.isOverdue)
        assertFalse(group.showOverdueBadge)
    }
}
