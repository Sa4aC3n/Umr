package com.sa4ac3n.umr.packing

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.packingDataStore: DataStore<Preferences> by preferencesDataStore(name = "packing")

/** Local, offline storage for the packing list. */
class PackingStore(context: Context) {
    private val store = context.applicationContext.packingDataStore

    val items: Flow<List<PackingItem>> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            mergePackingItems(prefs.asMap().entries.associate { it.key.name to it.value.toString() })
        }

    suspend fun save(item: PackingItem) {
        store.edit { it[stringPreferencesKey(item.id)] = item.encode() }
    }

    suspend fun delete(item: PackingItem) {
        store.edit { it.remove(stringPreferencesKey(item.id)) }
    }
}
