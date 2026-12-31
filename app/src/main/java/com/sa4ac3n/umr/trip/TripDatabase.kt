package com.sa4ac3n.umr.trip

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import kotlinx.coroutines.flow.Flow

class TripTypeConverters {
    @TypeConverter fun fromTripType(value: TripType): String = value.name
    @TypeConverter fun toTripType(value: String): TripType =
        TripType.entries.find { it.name == value } ?: TripType.UMRAH

    @TypeConverter fun fromArrivalOrder(value: ArrivalOrder): String = value.name
    @TypeConverter fun toArrivalOrder(value: String): ArrivalOrder =
        ArrivalOrder.entries.find { it.name == value } ?: ArrivalOrder.MAKKAH_FIRST

    @TypeConverter fun fromTripCity(value: TripCity): String = value.name
    @TypeConverter fun toTripCity(value: String): TripCity =
        TripCity.entries.find { it.name == value } ?: TripCity.MAKKAH

    @TypeConverter fun fromTransportMode(value: TransportMode): String = value.name
    @TypeConverter fun toTransportMode(value: String): TransportMode =
        TransportMode.entries.find { it.name == value } ?: TransportMode.HARAMAIN_TRAIN
}

@Dao
interface TripDao {
    @Transaction
    @Query("SELECT * FROM trips ORDER BY isArchived ASC, isActive DESC, updatedAtMillis DESC")
    fun observeTripsWithDetails(): Flow<List<TripWithDetails>>

    @Transaction
    @Query("SELECT * FROM trips WHERE isActive = 1 AND isArchived = 0 LIMIT 1")
    fun observeActiveTrip(): Flow<TripWithDetails?>

    @Query("SELECT COUNT(*) FROM trips WHERE isArchived = 0")
    suspend fun countNonArchivedTrips(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrip(trip: TripEntity)

    @Query("UPDATE trips SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE trips SET isActive = 1, isArchived = 0, updatedAtMillis = :updatedAt WHERE id = :tripId")
    suspend fun markTripActive(tripId: String, updatedAt: Long)

    @Transaction
    suspend fun setActiveTrip(tripId: String, updatedAt: Long) {
        clearActiveFlags()
        markTripActive(tripId, updatedAt)
    }

    @Query(
        "UPDATE trips SET isArchived = :archived, isActive = CASE WHEN :archived = 1 THEN 0 ELSE isActive END, updatedAtMillis = :updatedAt WHERE id = :tripId"
    )
    suspend fun setTripArchived(tripId: String, archived: Boolean, updatedAt: Long)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTripById(tripId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlight(flight: FlightSegmentEntity)

    @Query("DELETE FROM flight_segments WHERE id = :flightId")
    suspend fun deleteFlightById(flightId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStay(stay: StayEntity)

    @Query("DELETE FROM stays WHERE id = :stayId")
    suspend fun deleteStayById(stayId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransfer(transfer: TransferEntity)

    @Query("DELETE FROM transfers WHERE id = :transferId")
    suspend fun deleteTransferById(transferId: String)
}

/**
 * Local Room database for structured offline trip data.
 *
 * Schema rule: [exportSchema] must remain `true`, exported JSON snapshots under `app/schemas/`
 * must be committed, and any future version bump must register an explicit [Migration] in
 * [ALL_MIGRATIONS] instead of using destructive fallback so saved trips are never lost.
 */
@Database(
    entities = [
        TripEntity::class,
        FlightSegmentEntity::class,
        StayEntity::class,
        TransferEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(TripTypeConverters::class)
abstract class ManasekDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    companion object {
        const val SCHEMA_VERSION = 1

        /** Register every forward schema migration here when bumping [SCHEMA_VERSION]. */
        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var instance: ManasekDatabase? = null

        fun getInstance(context: Context): ManasekDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ManasekDatabase::class.java,
                    "manasek_local.db"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
