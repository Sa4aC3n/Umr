package com.sa4ac3n.umr.counter

const val TOTAL_LAPS = 7

enum class CounterType { TAWAF, SAI }

/** Direction of a Sa'i lap: odd laps go Safa to Marwa, even laps come back. */
enum class SaiDirection { SAFA_TO_MARWA, MARWA_TO_SAFA }

data class LapCounter(val completed: Int = 0) {
    init {
        require(completed in 0..TOTAL_LAPS)
    }

    val isComplete: Boolean get() = completed == TOTAL_LAPS
    val remaining: Int get() = TOTAL_LAPS - completed

    fun record(): LapCounter = if (isComplete) this else LapCounter(completed + 1)

    fun undo(): LapCounter = if (completed == 0) this else LapCounter(completed - 1)

    /** Direction of the lap being walked now, or null once all laps are done. */
    fun saiDirection(): SaiDirection? = when {
        isComplete -> null
        completed % 2 == 0 -> SaiDirection.SAFA_TO_MARWA
        else -> SaiDirection.MARWA_TO_SAFA
    }

    companion object {
        /** Builds a counter from stored data, keeping out-of-range values in bounds. */
        fun restore(stored: Int?): LapCounter = LapCounter((stored ?: 0).coerceIn(0, TOTAL_LAPS))
    }
}
