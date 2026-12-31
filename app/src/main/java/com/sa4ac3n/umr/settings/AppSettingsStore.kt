package com.sa4ac3n.umr.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

data class AppSettings(
    val fontScale: Float = 1.0f,
    val highContrast: Boolean = false
)

/** Local offline accessibility and display preferences. */
class AppSettingsStore(context: Context) {
    private val store = context.applicationContext.appSettingsDataStore

    val settings: Flow<AppSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            AppSettings(
                fontScale = (prefs[FONT_SCALE] ?: 1.0f).coerceIn(1.0f, 1.35f),
                highContrast = prefs[HIGH_CONTRAST] ?: false
            )
        }

    suspend fun setFontScale(scale: Float) {
        store.edit { it[FONT_SCALE] = scale.coerceIn(1.0f, 1.35f) }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        store.edit { it[HIGH_CONTRAST] = enabled }
    }

    private companion object {
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
    }
}
