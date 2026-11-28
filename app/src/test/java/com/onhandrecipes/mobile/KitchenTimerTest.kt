package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.ui.detail.KitchenTimer
import com.onhandrecipes.mobile.ui.detail.KitchenTimerEngine
import com.onhandrecipes.mobile.ui.detail.RecipeCookingUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenTimerTest {

    @Test
    fun `extractStepTimers handles compound and multiple durations in one step`() {
        val compound = RecipeCookingUtils.extractStepTimers("Slow roast for 1 hour 30 minutes until tender.")
        assertEquals(listOf(5400), compound.map { it.durationSeconds })
        assertEquals(listOf("1h 30m"), compound.map { it.displayLabel })

        val multi = RecipeCookingUtils.extractStepTimers(
            "Simmer the sauce for 10 mins, then bake for 25-30 minutes until golden.",
        )
        assertEquals(listOf(600, 1500), multi.map { it.durationSeconds })
        assertEquals(listOf("10m", "25m"), multi.map { it.displayLabel })
    }

    @Test
    fun `KitchenTimerEngine supports concurrent step timers and completion detection`() {
        var timers = emptyList<KitchenTimer>()

        val (afterFirst, id1) = KitchenTimerEngine.startOrRestart(
            timers = timers,
            label = "Step 01",
            stepNumber = "01",
            durationSeconds = 2,
            id = KitchenTimerEngine.stepTimerId("01", 2),
        )
        timers = afterFirst

        val (afterSecond, id2) = KitchenTimerEngine.startOrRestart(
            timers = timers,
            label = "Step 02",
            stepNumber = "02",
            durationSeconds = 120,
            id = KitchenTimerEngine.stepTimerId("02", 120),
        )
        timers = afterSecond

        assertEquals(2, timers.size)

        // Tick 1: both decrement, neither finished
        val (tick1, finished1) = KitchenTimerEngine.tick(timers)
        timers = tick1
        assertTrue(finished1.isEmpty())
        assertEquals(1, timers.first { it.id == id1 }.remainingSeconds)
        assertEquals(119, timers.first { it.id == id2 }.remainingSeconds)

        // Tick 2: Step 01 hits 0 and stops running; Step 02 keeps running
        val (tick2, finished2) = KitchenTimerEngine.tick(timers)
        timers = tick2
        assertEquals(listOf(id1), finished2.map { it.id })
        val step1 = timers.first { it.id == id1 }
        assertTrue(step1.isFinished)
        assertFalse(step1.isRunning)
        assertTrue(timers.first { it.id == id2 }.isRunning)

        // Adjust +60s and toggle play/pause on Step 02
        timers = KitchenTimerEngine.adjustSeconds(timers, id2, 60)
        assertEquals(178, timers.first { it.id == id2 }.remainingSeconds)

        timers = KitchenTimerEngine.togglePlayPause(timers, id2)
        assertFalse(timers.first { it.id == id2 }.isRunning)

        // Reset restores totalSeconds and pauses
        timers = KitchenTimerEngine.reset(timers, id2)
        assertEquals(178, timers.first { it.id == id2 }.totalSeconds)
        assertEquals(178, timers.first { it.id == id2 }.remainingSeconds)

        // Dismiss removes timer
        timers = KitchenTimerEngine.dismiss(timers, id1)
        assertEquals(listOf(id2), timers.map { it.id })
    }
}
