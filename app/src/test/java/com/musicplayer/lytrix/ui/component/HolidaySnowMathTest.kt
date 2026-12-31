package com.musicplayer.lytrix.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidaySnowMathTest {

    @Test
    fun flakeCountScalesSafelyWithFieldArea() {
        assertEquals(0, HolidaySnowMath.flakeCountForField(0f, 800f))
        val phoneCount = HolidaySnowMath.flakeCountForField(390f, 840f)
        assertTrue(phoneCount in 25..60)
        val hugeCount = HolidaySnowMath.flakeCountForField(4000f, 4000f, limit = 88)
        assertEquals(88, hugeCount)
    }

    @Test
    fun cornerFallIsZeroOnFlatTopAndIncreasesNearEdges() {
        assertEquals(0f, HolidaySnowMath.cornerFallDp(180f, 360f, 24f), 0.001f)
        val nearEdge = HolidaySnowMath.cornerFallDp(4f, 360f, 24f)
        assertTrue(nearEdge > 5f)
        assertEquals(24f, HolidaySnowMath.cornerFallDp(0f, 360f, 24f), 0.01f)
    }

    @Test
    fun snowDriftLandsAndSweepsCleanlyWithClumps() {
        val drift = SnowDriftState()
        drift.land(xDp = 160f, amountDp = 4f, widthDp = 320f, radiusDp = 24f)
        assertTrue(drift.hasSnow)

        val clumps = drift.sweep(atDp = 160f, reachDp = 34f)
        assertTrue(clumps.isNotEmpty())

        // Clearing everything empties the bank completely
        drift.sweep(atDp = null)
        assertFalse(drift.hasSnow)
    }

    @Test
    fun snowDriftMeltsToEmpty() {
        val drift = SnowDriftState()
        drift.seedPreviewSnow(widthDp = 300f, radiusDp = 20f, fillFraction = 0.5f)
        assertTrue(drift.hasSnow)

        repeat(20) { drift.melt(1f) }
        assertFalse(drift.hasSnow)
    }

    @Test
    fun sweptFieldAdvancesAndExpiresClumps() {
        val field = SweptSnowField()
        field.add(100f, 200f, 50f)
        assertFalse(field.isEmpty)

        repeat(25) { field.advance(0.05f) }
        assertTrue(field.isEmpty)
    }

    @Test
    fun narrowTabPillAllowsSnowNearRoundedCorners() {
        // On a ~105dp tab pill with 18dp corner radius, snow should reach near the corners (12dp in)
        val nearCorner = HolidaySnowMath.maxSnowRoomDp(xDp = 12f, widthDp = 105f, radiusDp = 18f)
        val center = HolidaySnowMath.maxSnowRoomDp(xDp = 52.5f, widthDp = 105f, radiusDp = 18f)
        assertTrue("Expected snow near rounded tab corner, was $nearCorner", nearCorner > 2.5f)
        assertTrue("Expected fuller snow at center, was $center", center > 4.0f)
        assertEquals(0f, HolidaySnowMath.maxSnowRoomDp(xDp = 0f, widthDp = 105f, radiusDp = 18f), 0.001f)
    }
}
