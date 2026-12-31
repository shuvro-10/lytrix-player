package com.musicplayer.lytrix.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceConfigTest {

    @Test
    fun miniPlayerButtonParse_defaultsWhenBlankOrNull() {
        assertEquals(MiniPlayerButton.DEFAULT_BUTTONS, MiniPlayerButton.parse(null))
        assertEquals(MiniPlayerButton.DEFAULT_BUTTONS, MiniPlayerButton.parse(""))
        assertEquals(MiniPlayerButton.DEFAULT_BUTTONS, MiniPlayerButton.parse("   "))
    }

    @Test
    fun miniPlayerButtonParse_emptyTokenReturnsEmptyList() {
        assertEquals(emptyList<MiniPlayerButton>(), MiniPlayerButton.parse(MiniPlayerButton.EMPTY_TOKEN))
        assertEquals(MiniPlayerButton.EMPTY_TOKEN, MiniPlayerButton.serialize(emptyList()))
    }

    @Test
    fun miniPlayerButtonParse_deduplicatesAndCapsAtMax() {
        val parsed = MiniPlayerButton.parse("LIKE,PLAY_PAUSE,LIKE,NEXT,PREVIOUS,PLAYLIST")
        assertEquals(
            listOf(
                MiniPlayerButton.LIKE,
                MiniPlayerButton.PLAY_PAUSE,
                MiniPlayerButton.NEXT,
                MiniPlayerButton.PREVIOUS,
            ),
            parsed,
        )
        assertEquals(MiniPlayerButton.MAX_BUTTONS, parsed.size)
    }

    @Test
    fun miniPlayerButtonSerializeRoundTrip() {
        val custom = listOf(MiniPlayerButton.PLAYLIST, MiniPlayerButton.PLAY_PAUSE, MiniPlayerButton.LIKE)
        val encoded = MiniPlayerButton.serialize(custom)
        assertEquals(custom, MiniPlayerButton.parse(encoded))
    }

    @Test
    fun swipeThresholdScalesInverselyWithSensitivity() {
        val lowSens = AppearanceMath.computeSwipeThresholdPx(100f, 0)
        val midSens = AppearanceMath.computeSwipeThresholdPx(100f, 50)
        val highSens = AppearanceMath.computeSwipeThresholdPx(100f, 100)

        assertEquals(150f, lowSens, 0.01f)
        assertEquals(100f, midSens, 0.01f)
        assertEquals(50f, highSens, 0.01f)
        assertTrue(lowSens > midSens && midSens > highSens)
    }

    @Test
    fun swipeThresholdClampsOutOfRangeAndEnforcesMinimum() {
        assertEquals(32f, AppearanceMath.computeSwipeThresholdPx(20f, 100), 0.01f)
        assertEquals(
            AppearanceMath.computeSwipeThresholdPx(100f, 100),
            AppearanceMath.computeSwipeThresholdPx(100f, 250),
            0.01f,
        )
        assertEquals(
            AppearanceMath.computeSwipeThresholdPx(100f, 0),
            AppearanceMath.computeSwipeThresholdPx(100f, -40),
            0.01f,
        )
    }

    @Test
    fun enumFallbacksAreSafe() {
        assertEquals(ThemePaletteStyle.TONAL_SPOT, ThemePaletteStyle.fromKey("UNKNOWN"))
        assertEquals(MiniPlayerStyle.MODERN, MiniPlayerStyle.fromKey(null))
        assertEquals(MiniPlayerBackground.GRADIENT, MiniPlayerBackground.fromKey("nope"))
        assertFalse(MiniPlayerBackground.THEMED.usesDarkSurface)
        assertTrue(MiniPlayerBackground.GRADIENT.usesDarkSurface)
        assertTrue(MiniPlayerBackground.BLURRED_ARTWORK.usesDarkSurface)
        assertTrue(MiniPlayerBackground.SOLID_BLACK.usesDarkSurface)
        assertEquals(DefaultStartTab.OFFLINE, DefaultStartTab.fromKey(null))
        assertEquals(DefaultStartTab.OFFLINE, DefaultStartTab.fromKey("UNKNOWN"))
        assertEquals(DefaultStartTab.ONLINE, DefaultStartTab.fromKey("ONLINE"))
        assertEquals(DefaultStartTab.OFFLINE, DefaultStartTab.fromKey("OFFLINE"))
    }

    @Test
    fun sliderThicknessClampsToSafeRange() {
        assertEquals(2, AppearanceMath.clampSliderThicknessDp(0))
        assertEquals(6, AppearanceMath.clampSliderThicknessDp(6))
        assertEquals(10, AppearanceMath.clampSliderThicknessDp(25))
    }
}
