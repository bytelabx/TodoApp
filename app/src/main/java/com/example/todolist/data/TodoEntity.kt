package com.example.todolist.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "todos",
    indices = [Index("scheduledDate"), Index("completedAt")],
)
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val scheduledDate: Long,
    val createdAt: Long,
    val completedAt: Long? = null,
)
