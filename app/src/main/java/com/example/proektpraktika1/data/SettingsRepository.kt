package com.example.proektpraktika1.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "journal_settings")

class SettingsRepository(private val context: Context) {
    private val hideCompletedKey = booleanPreferencesKey("hide_completed")

    val hideCompleted: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[hideCompletedKey] ?: false
    }

    suspend fun setHideCompleted(value: Boolean) {
        context.settingsDataStore.edit { it[hideCompletedKey] = value }
    }
}
