package com.musicplayer.lytrix.ui.player

import com.musicplayer.lytrix.data.preferences.DataStoreManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LytrixSeekBarMathTest {

    @Test
    fun clampFractionHandlesInvalidAndOutOfBoundsValues() {
        assertEquals(0f, LytrixSeekBarMath.clampFraction(Float.NaN), 0.0001f)
        assertEquals(0f, LytrixSeekBarMath.clampFraction(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0f, LytrixSeekBarMath.clampFraction(-0.5f), 0.0001f)
        assertEquals(1f, LytrixSeekBarMath.clampFraction(1.8f), 0.0001f)
        assertEquals(0.42f, LytrixSeekBarMath.clampFraction(0.42f), 0.0001f)
    }

    @Test
    fun computeFractionHandlesLiveRadioZeroDurationAndFastPlayback() {
        assertEquals(0f, LytrixSeekBarMath.computeFraction(45_000L, 0L), 0.0001f)
        assertEquals(0f, LytrixSeekBarMath.computeFraction(45_000L, 180_000L, isLiveOrDisabled = true), 0.0001f)
        assertEquals(0f, LytrixSeekBarMath.computeFraction(-100L, 180_000L), 0.0001f)
        assertEquals(0.5f, LytrixSeekBarMath.computeFraction(90_000L, 180_000L), 0.0001f)
        assertEquals(1f, LytrixSeekBarMath.computeFraction(220_000L, 180_000L), 0.0001f)
    }

    @Test
    fun computeTargetPositionMsClampsWithinSongDuration() {
        assertEquals(0L, LytrixSeekBarMath.computeTargetPositionMs(0.5f, 0L))
        assertEquals(0L, LytrixSeekBarMath.computeTargetPositionMs(-0.2f, 200_000L))
        assertEquals(100_000L, LytrixSeekBarMath.computeTargetPositionMs(0.5f, 200_000L))
        assertEquals(200_000L, LytrixSeekBarMath.computeTargetPositionMs(1.4f, 200_000L))
    }

    @Test
    fun resolveEffectiveStyleUsesNativeFallbackOnlyForDefault() {
        assertEquals(
            DataStoreManager.SEEKBAR_STYLE_WAVY,
            LytrixSeekBarMath.resolveEffectiveStyle(
                DataStoreManager.SEEKBAR_STYLE_DEFAULT,
                DataStoreManager.SEEKBAR_STYLE_WAVY,
            ),
        )
        assertEquals(
            DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN,
            LytrixSeekBarMath.resolveEffectiveStyle(
                DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN,
                DataStoreManager.SEEKBAR_STYLE_WAVY,
            ),
        )
        assertEquals(
            DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS,
            LytrixSeekBarMath.resolveEffectiveStyle(
                DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS,
                DataStoreManager.SEEKBAR_STYLE_CLASSIC,
            ),
        )
    }

    @Test
    fun trainLayoutStaysStrictlyWithinTrackBoundsFromStartToEnd() {
        val trackW = 600f
        val start = LytrixSeekBarMath.computeTrainLayout(trackW, 0f, carWidthPx = 60f, gapPx = 6f, maxCars = 6)
        assertTrue("Lead engine visible even at 0:00", start.cars.size == 1 && start.cars.first().isLeadEngine)
        assertEquals(0f, start.cars.first().leftX, 0.001f)
        assertEquals(60f, start.headX, 0.001f)

        val early = LytrixSeekBarMath.computeTrainLayout(trackW, 0.02f, carWidthPx = 60f, gapPx = 6f, maxCars = 6)
        assertTrue("Lead engine visible at 00:06 (2%)", early.cars.isNotEmpty() && early.cars.first().isLeadEngine)
        assertTrue(early.headX > start.headX)

        val mid = LytrixSeekBarMath.computeTrainLayout(trackW, 0.55f, carWidthPx = 60f, gapPx = 6f, maxCars = 6)
        assertTrue(mid.cars.isNotEmpty())
        assertTrue(mid.cars.first().isLeadEngine)
        assertTrue(mid.headX in 60f..trackW)
        mid.cars.forEach { car ->
            assertTrue(car.leftX >= 0f)
            assertTrue(car.rightX <= trackW)
            assertTrue(car.rightX > car.leftX)
        }

        val end = LytrixSeekBarMath.computeTrainLayout(trackW, 1f, carWidthPx = 60f, gapPx = 6f, maxCars = 6)
        assertEquals(6, end.cars.size)
        assertEquals(trackW, end.headX, 0.001f)
        end.cars.forEach { car ->
            assertTrue(car.leftX >= 0f)
            assertTrue(car.rightX <= trackW)
        }
    }
}
