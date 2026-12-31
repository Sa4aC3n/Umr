package com.sa4ac3n.umr.trip

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class TripType { UMRAH, HAJJ, ZIYARAH, COMBINED }

enum class ArrivalOrder { MAKKAH_FIRST, MADINAH_FIRST }

enum class TripCity { MAKKAH, MADINAH, OTHER }

enum class TransportMode { HARAMAIN_TRAIN, BUS, CAR, OTHER }

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey val id: String,
    val title: String,
    val tripType: TripType,
    val arrivalOrder: ArrivalOrder,
    val startDate: String? = null, // ISO YYYY-MM-DD
    val endDate: String? = null,   // ISO YYYY-MM-DD
    val isActive: Boolean = false,
    val isArchived: Boolean = false,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "flight_segments",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"])]
)
data class FlightSegmentEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val airline: String? = null,
    val flightNumber: String? = null,
    val departureAirport: String,
    val arrivalAirport: String,
    val departureAtMillis: Long? = null,
    val arrivalAtMillis: Long? = null,
    val notes: String? = null
)

@Entity(
    tableName = "stays",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"])]
)
data class StayEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val city: TripCity,
    val propertyName: String,
    val address: String? = null,
    val checkInMillis: Long? = null,
    val checkOutMillis: Long? = null
)

@Entity(
    tableName = "transfers",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"])]
)
data class TransferEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val mode: TransportMode,
    val fromLocation: String,
    val toLocation: String,
    val departureAtMillis: Long? = null,
    val arrivalAtMillis: Long? = null
)

data class TripWithDetails(
    @Embedded val trip: TripEntity,
    @Relation(parentColumn = "id", entityColumn = "tripId")
    val flights: List<FlightSegmentEntity> = emptyList(),
    @Relation(parentColumn = "id", entityColumn = "tripId")
    val stays: List<StayEntity> = emptyList(),
    @Relation(parentColumn = "id", entityColumn = "tripId")
    val transfers: List<TransferEntity> = emptyList()
)
