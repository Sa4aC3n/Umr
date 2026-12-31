package com.sa4ac3n.umr.trip

import android.content.Context
import java.util.UUID
import kotlinx.coroutines.flow.Flow

/** Local, offline-first repository for structured trip plans stored in Room. */
class TripRepository(private val dao: TripDao) {
    constructor(context: Context) : this(ManasekDatabase.getInstance(context).tripDao())

    val trips: Flow<List<TripWithDetails>> = dao.observeTripsWithDetails()
    val activeTrip: Flow<TripWithDetails?> = dao.observeActiveTrip()

    suspend fun createTrip(
        title: String,
        tripType: TripType,
        arrivalOrder: ArrivalOrder,
        startDate: String?,
        endDate: String?
    ): String {
        val now = System.currentTimeMillis()
        val id = "trip_" + UUID.randomUUID()
        val hasActive = dao.countNonArchivedTrips() > 0
        val trip = TripEntity(
            id = id,
            title = title.trim(),
            tripType = tripType,
            arrivalOrder = arrivalOrder,
            startDate = startDate?.trim()?.takeIf { it.isNotEmpty() },
            endDate = endDate?.trim()?.takeIf { it.isNotEmpty() },
            isActive = !hasActive,
            isArchived = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        dao.upsertTrip(trip)
        if (!hasActive) {
            dao.setActiveTrip(id, now)
        }
        return id
    }

    suspend fun setActiveTrip(tripId: String) {
        dao.setActiveTrip(tripId, System.currentTimeMillis())
    }

    suspend fun setArchived(tripId: String, archived: Boolean) {
        dao.setTripArchived(tripId, archived, System.currentTimeMillis())
    }

    suspend fun deleteTrip(tripId: String) {
        dao.deleteTripById(tripId)
    }

    suspend fun addFlight(
        tripId: String,
        airline: String?,
        flightNumber: String?,
        departureAirport: String,
        arrivalAirport: String,
        departureAtMillis: Long?,
        arrivalAtMillis: Long?,
        notes: String? = null
    ) {
        dao.upsertFlight(
            FlightSegmentEntity(
                id = "flt_" + UUID.randomUUID(),
                tripId = tripId,
                airline = airline?.trim()?.takeIf { it.isNotEmpty() },
                flightNumber = flightNumber?.trim()?.takeIf { it.isNotEmpty() },
                departureAirport = departureAirport.trim(),
                arrivalAirport = arrivalAirport.trim(),
                departureAtMillis = departureAtMillis,
                arrivalAtMillis = arrivalAtMillis,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun deleteFlight(flightId: String) = dao.deleteFlightById(flightId)

    suspend fun addStay(
        tripId: String,
        city: TripCity,
        propertyName: String,
        address: String?,
        checkInMillis: Long?,
        checkOutMillis: Long?
    ) {
        dao.upsertStay(
            StayEntity(
                id = "stay_" + UUID.randomUUID(),
                tripId = tripId,
                city = city,
                propertyName = propertyName.trim(),
                address = address?.trim()?.takeIf { it.isNotEmpty() },
                checkInMillis = checkInMillis,
                checkOutMillis = checkOutMillis
            )
        )
    }

    suspend fun deleteStay(stayId: String) = dao.deleteStayById(stayId)

    suspend fun addTransfer(
        tripId: String,
        mode: TransportMode,
        fromLocation: String,
        toLocation: String,
        departureAtMillis: Long?,
        arrivalAtMillis: Long?
    ) {
        dao.upsertTransfer(
            TransferEntity(
                id = "trf_" + UUID.randomUUID(),
                tripId = tripId,
                mode = mode,
                fromLocation = fromLocation.trim(),
                toLocation = toLocation.trim(),
                departureAtMillis = departureAtMillis,
                arrivalAtMillis = arrivalAtMillis
            )
        )
    }

    suspend fun deleteTransfer(transferId: String) = dao.deleteTransferById(transferId)
}
