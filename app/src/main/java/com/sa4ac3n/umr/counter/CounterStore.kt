package com.sa4ac3n.umr.counter

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.counterDataStore: DataStore<Preferences> by preferencesDataStore(name = "counters")

data class CounterSnapshot(
    val tawaf: LapCounter,
    val sai: LapCounter,
    val vibrate: Boolean
) {
    fun of(type: CounterType) = if (type == CounterType.TAWAF) tawaf else sai
}

/** Local, offline storage for both counters. Each change is saved immediately. */
class CounterStore(context: Context) {
    private val store = context.applicationContext.counterDataStore

    val snapshot: Flow<CounterSnapshot> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map {
            CounterSnapshot(
                tawaf = LapCounter.restore(it[key(CounterType.TAWAF)]),
                sai = LapCounter.restore(it[key(CounterType.SAI)]),
                vibrate = it[VIBRATE] ?: true
            )
        }

    suspend fun record(type: CounterType) = update(type) { it.record() }

    suspend fun undo(type: CounterType) = update(type) { it.undo() }

    suspend fun reset(type: CounterType) = update(type) { LapCounter() }

    suspend fun setVibrate(enabled: Boolean) {
        store.edit { it[VIBRATE] = enabled }
    }

    private suspend fun update(type: CounterType, change: (LapCounter) -> LapCounter) {
        store.edit { it[key(type)] = change(LapCounter.restore(it[key(type)])).completed }
    }

    private fun key(type: CounterType) = intPreferencesKey("laps_" + type.name.lowercase())

    private companion object {
        val VIBRATE = booleanPreferencesKey("vibrate")
    }
}
