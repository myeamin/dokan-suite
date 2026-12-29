package com.dokansuite.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class AppSettingsData(
    val storeName: String,
    val darkMode: Boolean,
    val customUnits: List<String>
)

class SettingsRepository(private val context: Context) {
    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val STORE_NAME_KEY = stringPreferencesKey("store_name")
        private val CUSTOM_UNITS_KEY = stringSetPreferencesKey("custom_units")
        private val LAST_BACKUP_TIME_KEY = stringPreferencesKey("last_backup_time")
        private val TOTALS_CORRECTED_KEY = booleanPreferencesKey("totals_corrected_v1")

        val DEFAULT_UNITS = listOf("কেজি", "গ্রাম", "লিটার", "মিলি", "পিস", "প্যাকেট", "বক্স", "ব্যাগ", "বস্তা", "ডজন")
    }

    val totalsCorrectedFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[TOTALS_CORRECTED_KEY] ?: false
        }

    suspend fun setTotalsCorrected(corrected: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[TOTALS_CORRECTED_KEY] = corrected
        }
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[DARK_MODE_KEY] ?: false
        }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DARK_MODE_KEY] = enabled
        }
    }

    val storeNameFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[STORE_NAME_KEY] ?: "বিসমিল্লাহ স্টোর"
        }

    suspend fun setStoreName(name: String) {
        context.dataStore.edit { preferences ->
            preferences[STORE_NAME_KEY] = name
        }
    }

    val customUnitsFlow: Flow<List<String>> = context.dataStore.data
        .map { preferences ->
            preferences[CUSTOM_UNITS_KEY]?.toList() ?: emptyList()
        }

    val allUnitsFlow: Flow<List<String>> = context.dataStore.data
        .map { preferences ->
            val custom = preferences[CUSTOM_UNITS_KEY]?.toList() ?: emptyList()
            (DEFAULT_UNITS + custom).distinct()
        }

    suspend fun addCustomUnit(unit: String) {
        val trimmed = unit.trim()
        if (trimmed.isBlank() || DEFAULT_UNITS.contains(trimmed)) return
        context.dataStore.edit { preferences ->
            val current = preferences[CUSTOM_UNITS_KEY] ?: emptySet()
            preferences[CUSTOM_UNITS_KEY] = current + trimmed
        }
    }

    suspend fun removeCustomUnit(unit: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[CUSTOM_UNITS_KEY] ?: emptySet()
            preferences[CUSTOM_UNITS_KEY] = current - unit
        }
    }

    suspend fun renameCustomUnit(oldName: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank() || DEFAULT_UNITS.contains(trimmed)) return
        context.dataStore.edit { preferences ->
            val current = preferences[CUSTOM_UNITS_KEY] ?: emptySet()
            val updated = (current - oldName) + trimmed
            preferences[CUSTOM_UNITS_KEY] = updated
        }
    }

    val lastBackupTimeFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[LAST_BACKUP_TIME_KEY] ?: ""
        }

    suspend fun setLastBackupTime(time: String) {
        context.dataStore.edit { preferences ->
            preferences[LAST_BACKUP_TIME_KEY] = time
        }
    }

    suspend fun getAppSettings(): AppSettingsData {
        val store = storeNameFlow.first()
        val dark = darkModeFlow.first()
        val units = customUnitsFlow.first()
        return AppSettingsData(store, dark, units)
    }

    suspend fun restoreAppSettings(settings: AppSettingsData) {
        context.dataStore.edit { preferences ->
            preferences[STORE_NAME_KEY] = settings.storeName
            preferences[DARK_MODE_KEY] = settings.darkMode
            preferences[CUSTOM_UNITS_KEY] = settings.customUnits.toSet()
        }
    }
}
