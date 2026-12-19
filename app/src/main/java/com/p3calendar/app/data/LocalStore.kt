// Creado: 2026-12-19 00:27
package com.p3calendar.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.p3DataStore by preferencesDataStore(name = "p3_calendar_prefs")

class LocalStore(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val KEY_STATE = stringPreferencesKey("state_v1")
    private val KEY_SESSION = stringPreferencesKey("session_v1")

    suspend fun loadState(): CalendarStatePayload? {
        val raw = context.p3DataStore.data.first()[KEY_STATE] ?: return null
        return runCatching { json.decodeFromString<CalendarStatePayload>(raw) }.getOrNull()
    }

    suspend fun saveState(state: CalendarStatePayload) {
        val encoded = json.encodeToString(state)
        context.p3DataStore.edit { it[KEY_STATE] = encoded }
    }

    suspend fun loadSession(): AuthSession? {
        val raw = context.p3DataStore.data.first()[KEY_SESSION] ?: return null
        return runCatching { json.decodeFromString<AuthSession>(raw) }.getOrNull()
    }

    suspend fun saveSession(session: AuthSession?) {
        context.p3DataStore.edit { prefs ->
            if (session == null) prefs.remove(KEY_SESSION)
            else prefs[KEY_SESSION] = json.encodeToString(session)
        }
    }
}
