package com.sa4ac3n.umr.trip

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class TimelineEventKind {
    FLIGHT,
    STAY_CHECK_IN,
    TRANSFER,
    STAY_CHECK_OUT
}

data class TimelineEvent(
    val id: String,
    val kind: TimelineEventKind,
    val title: String,
    val subtitle: String?,
    val timestampMillis: Long?,
    val endTimestampMillis: Long? = null,
    val city: TripCity? = null,
    val transportMode: TransportMode? = null
)

/**
 * Pure chronological builder for a trip itinerary.
 * Dated events are sorted ascending by timestamp; undated items appear last in deterministic order.
 */
fun buildTripTimeline(details: TripWithDetails): List<TimelineEvent> {
    val events = mutableListOf<TimelineEvent>()

    details.flights.forEach { flight ->
        val flightTag = listOfNotNull(flight.airline, flight.flightNumber)
            .joinToString(" ")
            .takeIf { it.isNotBlank() }
        events += TimelineEvent(
            id = "ev_flt_${flight.id}",
            kind = TimelineEventKind.FLIGHT,
            title = "${flight.departureAirport} → ${flight.arrivalAirport}",
            subtitle = flightTag,
            timestampMillis = flight.departureAtMillis,
            endTimestampMillis = flight.arrivalAtMillis
        )
    }

    details.stays.forEach { stay ->
        events += TimelineEvent(
            id = "ev_in_${stay.id}",
            kind = TimelineEventKind.STAY_CHECK_IN,
            title = stay.propertyName,
            subtitle = stay.address,
            timestampMillis = stay.checkInMillis,
            city = stay.city
        )
        if (stay.checkOutMillis != null) {
            events += TimelineEvent(
                id = "ev_out_${stay.id}",
                kind = TimelineEventKind.STAY_CHECK_OUT,
                title = stay.propertyName,
                subtitle = stay.address,
                timestampMillis = stay.checkOutMillis,
                city = stay.city
            )
        }
    }

    details.transfers.forEach { transfer ->
        events += TimelineEvent(
            id = "ev_trf_${transfer.id}",
            kind = TimelineEventKind.TRANSFER,
            title = "${transfer.fromLocation} → ${transfer.toLocation}",
            subtitle = null,
            timestampMillis = transfer.departureAtMillis,
            endTimestampMillis = transfer.arrivalAtMillis,
            transportMode = transfer.mode
        )
    }

    return events.sortedWith(
        compareBy<TimelineEvent>(
            { it.timestampMillis == null },
            { it.timestampMillis ?: Long.MAX_VALUE },
            { it.kind.ordinal },
            { it.id }
        )
    )
}

/** Returns the next upcoming (or ongoing) dated event, falling back to the first undated item. */
fun findNextTimelineEvent(events: List<TimelineEvent>, nowMillis: Long): TimelineEvent? {
    val upcoming = events.firstOrNull { event ->
        val end = event.endTimestampMillis ?: event.timestampMillis
        end != null && end >= nowMillis
    }
    return upcoming ?: events.firstOrNull { it.timestampMillis == null }
}

/**
 * Parses a simple YYYY-MM-DD date and optional HH:MM (24h) time into epoch millis in the given
 * timezone. Returns null if the input is blank or malformed.
 */
fun parseDateTimeInput(
    dateText: String?,
    timeText: String? = null,
    timeZone: TimeZone = TimeZone.getDefault()
): Long? {
    val trimmedDate = dateText?.trim().orEmpty()
    if (trimmedDate.isEmpty()) return null
    val dateParts = trimmedDate.split("-")
    if (dateParts.size != 3) return null
    val year = dateParts[0].toIntOrNull() ?: return null
    val month = dateParts[1].toIntOrNull() ?: return null
    val day = dateParts[2].toIntOrNull() ?: return null
    if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return null

    var hour = 0
    var minute = 0
    val trimmedTime = timeText?.trim().orEmpty()
    if (trimmedTime.isNotEmpty()) {
        val timeParts = trimmedTime.split(":")
        if (timeParts.size != 2) return null
        hour = timeParts[0].toIntOrNull() ?: return null
        minute = timeParts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
    }

    val cal = Calendar.getInstance(timeZone).apply {
        isLenient = false
        clear()
        set(year, month - 1, day, hour, minute, 0)
    }
    return try {
        cal.timeInMillis
    } catch (_: IllegalArgumentException) {
        null
    }
}

fun formatTimestamp(
    millis: Long,
    locale: Locale = Locale.getDefault(),
    timeZone: TimeZone = TimeZone.getDefault()
): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd  HH:mm", locale).apply {
        this.timeZone = timeZone
    }
    return fmt.format(Date(millis))
}
