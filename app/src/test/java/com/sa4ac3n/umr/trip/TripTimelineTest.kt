package com.sa4ac3n.umr.trip

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TripTimelineTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun buildsChronologicalTimelineWithUndatedEventsLast() {
        val trip = TripEntity(
            id = "t1",
            title = "Umrah",
            tripType = TripType.UMRAH,
            arrivalOrder = ArrivalOrder.MAKKAH_FIRST,
            createdAtMillis = 1L,
            updatedAtMillis = 1L
        )
        val tFlight = parseDateTimeInput("2026-03-10", "08:00", utc)!!
        val tCheckIn = parseDateTimeInput("2026-03-10", "15:00", utc)!!
        val tTransfer = parseDateTimeInput("2026-03-14", "10:00", utc)!!
        val tCheckOut = parseDateTimeInput("2026-03-14", "12:00", utc)!!

        val details = TripWithDetails(
            trip = trip,
            flights = listOf(
                FlightSegmentEntity("f1", "t1", "Saudia", "SV380", "CAI", "JED", tFlight, tFlight + 7_200_000),
                FlightSegmentEntity("f2", "t1", null, null, "MED", "CAI", null, null)
            ),
            stays = listOf(
                StayEntity("s1", "t1", TripCity.MAKKAH, "Hotel A", null, tCheckIn, tCheckOut)
            ),
            transfers = listOf(
                TransferEntity("tr1", "t1", TransportMode.HARAMAIN_TRAIN, "Makkah", "Madinah", tTransfer, null)
            )
        )

        val timeline = buildTripTimeline(details)
        assertEquals(5, timeline.size)
        assertEquals(TimelineEventKind.FLIGHT, timeline[0].kind)
        assertEquals(TimelineEventKind.STAY_CHECK_IN, timeline[1].kind)
        assertEquals(TimelineEventKind.TRANSFER, timeline[2].kind)
        assertEquals(TimelineEventKind.STAY_CHECK_OUT, timeline[3].kind)
        assertEquals("ev_flt_f2", timeline[4].id)
        assertNull(timeline[4].timestampMillis)
    }

    @Test
    fun findsNextUpcomingEvent() {
        val t1 = 1_000_000L
        val t2 = 2_000_000L
        val events = listOf(
            TimelineEvent("1", TimelineEventKind.FLIGHT, "CAI -> JED", null, t1, t1 + 100),
            TimelineEvent("2", TimelineEventKind.STAY_CHECK_IN, "Hotel", null, t2)
        )
        assertEquals("2", findNextTimelineEvent(events, t1 + 500)?.id)
        assertEquals("1", findNextTimelineEvent(events, t1 + 50)?.id)
        assertNull(findNextTimelineEvent(events, t2 + 500))
    }

    @Test
    fun parsesValidAndRejectsInvalidDates() {
        assertNotNull(parseDateTimeInput("2026-12-31", "23:59", utc))
        assertNotNull(parseDateTimeInput("2026-12-31", null, utc))
        assertNull(parseDateTimeInput("", "12:00", utc))
        assertNull(parseDateTimeInput("2026-02-30", "12:00", utc))
        assertNull(parseDateTimeInput("2026-12-31", "25:00", utc))
        assertNull(parseDateTimeInput("not-a-date", null, utc))
    }
}
