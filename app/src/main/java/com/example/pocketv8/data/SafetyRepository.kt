package com.example.pocketv8.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** One DataStore file holding the one-time safety-notice acknowledgment. */
private val Context.safetyDataStore by preferencesDataStore(name = "safety")

class SafetyRepository(private val context: Context) {
    private val key = booleanPreferencesKey("acknowledged")

    /** Emits true once the user has accepted the safety notice. */
    val acknowledged: Flow<Boolean> = context.safetyDataStore.data.map { it[key] ?: false }

    /** Record the one-time acceptance. */
    suspend fun setAcknowledged() {
        context.safetyDataStore.edit { it[key] = true }
    }
}
