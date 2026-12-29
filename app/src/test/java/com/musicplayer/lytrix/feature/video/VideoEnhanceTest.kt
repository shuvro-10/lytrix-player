package com.musicplayer.lytrix.feature.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoEnhanceTest {

    @Test
    fun neutralConfig_producesIdentityColorMatrix() {
        val m = VideoEnhanceConfig.buildColorMatrixValues(VideoEnhanceConfig())
        assertEquals(20, m.size)
        assertEquals(1f, m[0], 0.001f)
        assertEquals(1f, m[6], 0.001f)
        assertEquals(1f, m[12], 0.001f)
        assertEquals(1f, m[18], 0.001f)
        assertEquals(0f, m[4], 0.01f)
        assertEquals(0f, m[9], 0.01f)
        assertEquals(0f, m[14], 0.01f)
        assertTrue(VideoEnhanceConfig().isNeutral)
    }

    @Test
    fun defaultPreset_matchesNosvedExactValues() {
        val def = VideoEnhanceConfig.forPreset(VideoEnhancePreset.DEFAULT)
        assertFalse(def.isNeutral)
        assertEquals(25, def.effectiveSaturation)
        assertEquals(8, def.effectiveContrast)
        assertEquals(0, def.effectiveBrightness)
        assertEquals(3, def.effectiveGamma)
        assertEquals(0, def.effectiveHue)
        assertFalse(VideoEnhanceConfig.forPreset(VideoEnhancePreset.WARM).isNeutral)
        assertFalse(VideoEnhanceConfig.forPreset(VideoEnhancePreset.COOL).isNeutral)
        assertFalse(VideoEnhanceConfig.forPreset(VideoEnhancePreset.CRISP).isNeutral)
    }

    @Test
    fun boostPercentToMillibels_clampsSafely() {
        assertEquals(0, VideoEnhanceConfig.boostPercentToMillibels(50))
        assertEquals(0, VideoEnhanceConfig.boostPercentToMillibels(100))
        assertEquals(600, VideoEnhanceConfig.boostPercentToMillibels(150))
        assertEquals(1200, VideoEnhanceConfig.boostPercentToMillibels(200))
        assertEquals(1200, VideoEnhanceConfig.boostPercentToMillibels(250))
    }
}
