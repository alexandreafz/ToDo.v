package com.alexandre.todov.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "todov_settings")

/** Guarda a pasta (SAF) escolhida pelo usuário e preferências simples da UI. */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val TREE_URI = stringPreferencesKey("tree_uri")
        val SHOW_COMPLETED = booleanPreferencesKey("show_completed")
        val CALENDAR_SYNC = booleanPreferencesKey("calendar_sync")
        val IMPORTED_EVENTS = stringSetPreferencesKey("imported_calendar_events")
    }

    val treeUri: Flow<String?> = context.dataStore.data.map { it[Keys.TREE_URI] }
    val showCompleted: Flow<Boolean> = context.dataStore.data.map { it[Keys.SHOW_COMPLETED] ?: false }
    val calendarSync: Flow<Boolean> = context.dataStore.data.map { it[Keys.CALENDAR_SYNC] ?: false }

    /** IDs dos eventos #todo da agenda que já viraram tarefa (para não importar de novo). */
    val importedEvents: Flow<Set<String>> = context.dataStore.data.map { it[Keys.IMPORTED_EVENTS] ?: emptySet() }

    suspend fun setTreeUri(uri: String) {
        context.dataStore.edit { it[Keys.TREE_URI] = uri }
    }

    suspend fun clearTreeUri() {
        context.dataStore.edit { it.remove(Keys.TREE_URI) }
    }

    suspend fun setShowCompleted(value: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_COMPLETED] = value }
    }

    suspend fun setCalendarSync(value: Boolean) {
        context.dataStore.edit { it[Keys.CALENDAR_SYNC] = value }
    }

    suspend fun setImportedEvents(ids: Set<String>) {
        context.dataStore.edit { it[Keys.IMPORTED_EVENTS] = ids }
    }
}
