package com.example.todolist

import android.app.Application
import com.example.todolist.data.DataStoreSettingsRepository
import com.example.todolist.data.RoomTodoRepository
import com.example.todolist.data.SettingsRepository
import com.example.todolist.data.TodoDatabase
import com.example.todolist.data.TodoRepository
import com.example.todolist.data.settingsDataStore

class TodoApplication : Application() {
    private val database by lazy { TodoDatabase.get(this) }

    val todoRepository: TodoRepository by lazy {
        RoomTodoRepository(database.todoDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(settingsDataStore)
    }
}
