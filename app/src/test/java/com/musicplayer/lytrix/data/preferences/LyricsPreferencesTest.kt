package com.musicplayer.lytrix.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsPreferencesTest {

    @Test
    fun normalizeOrderKeepsValidOrderAndAppendsNewDefaults() {
        val defaults = listOf("YouLyPlus", "BetterLyrics", "LrcLib", "Unison")
        val saved = listOf("LrcLib", "RemovedOld", "BetterLyrics")

        val result = LyricsProviderOrderMath.normalizeOrder(saved, defaults)
        assertEquals(listOf("LrcLib", "BetterLyrics", "YouLyPlus", "Unison"), result)
    }

    @Test
    fun moveSwapsAdjacentProvidersSafely() {
        val list = listOf("A", "B", "C")
        assertEquals(listOf("B", "A", "C"), LyricsProviderOrderMath.move(list, "B", -1))
        assertEquals(listOf("A", "C", "B"), LyricsProviderOrderMath.move(list, "B", +1))
        assertEquals(list, LyricsProviderOrderMath.move(list, "A", -1))
        assertEquals(list, LyricsProviderOrderMath.move(list, "C", +1))
    }

    @Test
    fun activeProvidersFallsBackToOrderIfAllDisabled() {
        val order = listOf("A", "B", "C")
        assertEquals(listOf("A", "C"), LyricsProviderOrderMath.activeProviders(order, setOf("B")))
        assertEquals(order, LyricsProviderOrderMath.activeProviders(order, setOf("A", "B", "C")))
    }
}
