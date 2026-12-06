package com.example.todolist.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY scheduledDate ASC, createdAt ASC, id ASC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Insert
    suspend fun insert(todo: TodoEntity): Long

    @Update
    suspend fun update(todo: TodoEntity)

    @Delete
    suspend fun delete(todo: TodoEntity)

    @Query("UPDATE todos SET completedAt = :completedAt WHERE id = :id")
    suspend fun updateCompletedAt(id: Long, completedAt: Long?)

    @Query("UPDATE todos SET scheduledDate = :scheduledDate WHERE id = :id")
    suspend fun updateDate(id: Long, scheduledDate: Long)

    @Query("UPDATE todos SET title = :title, scheduledDate = :scheduledDate WHERE id = :id")
    suspend fun updateContent(id: Long, title: String, scheduledDate: Long)

    @Query("DELETE FROM todos WHERE completedAt IS NOT NULL")
    suspend fun clearCompleted()
}
