package com.sa4ac3n.umr.guide

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.guideDataStore: DataStore<Preferences> by preferencesDataStore(name = "guide")
private val DONE = stringSetPreferencesKey("done_steps")

/** Saves which Umrah steps are done, offline. */
class GuideStore(context: Context) {
    private val store = context.applicationContext.guideDataStore

    val done: Flow<Set<String>> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[DONE].orEmpty() }

    suspend fun setDone(id: String, value: Boolean) {
        store.edit {
            val current = it[DONE].orEmpty()
            it[DONE] = if (value) current + id else current - id
        }
    }

    suspend fun clear() {
        store.edit { it.remove(DONE) }
    }
}
