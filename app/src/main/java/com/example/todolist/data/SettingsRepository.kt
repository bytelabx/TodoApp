package com.example.todolist.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.todolist.domain.CompletedMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

interface SettingsRepository {
    val completedMode: Flow<CompletedMode>
    suspend fun setCompletedMode(mode: CompletedMode)
}

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    override val completedMode: Flow<CompletedMode> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            when (preferences[KEY_COMPLETED_MODE]) {
                "inline" -> CompletedMode.KEEP_INLINE
                else -> CompletedMode.MOVE_TO_LIST
            }
        }

    override suspend fun setCompletedMode(mode: CompletedMode) {
        dataStore.edit { preferences ->
            preferences[KEY_COMPLETED_MODE] = when (mode) {
                CompletedMode.KEEP_INLINE -> "inline"
                CompletedMode.MOVE_TO_LIST -> "move"
            }
        }
    }

    private companion object {
        val KEY_COMPLETED_MODE = stringPreferencesKey("completed_mode")
    }
}
