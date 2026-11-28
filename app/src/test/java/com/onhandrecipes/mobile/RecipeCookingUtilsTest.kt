package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.ui.detail.RecipeCookingUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeCookingUtilsTest {

    @Test
    fun `scales whole, decimal, fraction, and range measures cleanly`() {
        assertEquals("500 g", RecipeCookingUtils.scaleMeasure("250 g", 2.0))
        assertEquals("1 cup", RecipeCookingUtils.scaleMeasure("1/2 cup", 2.0))
        assertEquals("3 tsp", RecipeCookingUtils.scaleMeasure("1 1/2 tsp", 2.0))
        assertEquals("1/4 cup", RecipeCookingUtils.scaleMeasure("1/2 cup", 0.5))
        assertEquals("4–6 cloves", RecipeCookingUtils.scaleMeasure("2-3 cloves", 2.0))
        assertEquals("to taste", RecipeCookingUtils.scaleMeasure("to taste", 3.0))
    }

    @Test
    fun `extracts cooking timer durations from step instructions`() {
        assertEquals(900, RecipeCookingUtils.extractDurationSeconds("Simmer gently for 15 minutes."))
        assertEquals(1500, RecipeCookingUtils.extractDurationSeconds("Bake for 25-30 mins until golden."))
        assertEquals(3600, RecipeCookingUtils.extractDurationSeconds("Roast for 1 hour."))
        assertEquals(45, RecipeCookingUtils.extractDurationSeconds("Sear for 45 seconds per side."))
        assertNull(RecipeCookingUtils.extractDurationSeconds("Plate and serve immediately."))
    }

    @Test
    fun `formats countdowns cleanly`() {
        assertEquals("15:00", RecipeCookingUtils.formatCountdown(900))
        assertEquals("1:05:09", RecipeCookingUtils.formatCountdown(3909))
        assertEquals("00:00", RecipeCookingUtils.formatCountdown(-5))
    }
}
