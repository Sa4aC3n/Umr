package com.sa4ac3n.umr.counter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LapCounterTest {
    @Test
    fun recordingStopsAtSeven() {
        var counter = LapCounter()
        repeat(10) { counter = counter.record() }
        assertEquals(7, counter.completed)
        assertTrue(counter.isComplete)
    }

    @Test
    fun undoStopsAtZero() {
        assertEquals(0, LapCounter().undo().completed)
        assertEquals(2, LapCounter(3).undo().completed)
    }

    @Test
    fun storedValuesStayInRange() {
        assertEquals(0, LapCounter.restore(null).completed)
        assertEquals(0, LapCounter.restore(-3).completed)
        assertEquals(7, LapCounter.restore(99).completed)
    }

    @Test
    fun saiAlternatesAndSeventhLapEndsAtMarwa() {
        assertEquals(SaiDirection.SAFA_TO_MARWA, LapCounter(0).saiDirection())
        assertEquals(SaiDirection.MARWA_TO_SAFA, LapCounter(1).saiDirection())
        assertEquals(SaiDirection.SAFA_TO_MARWA, LapCounter(6).saiDirection())
        assertNull(LapCounter(7).saiDirection())
    }
}
