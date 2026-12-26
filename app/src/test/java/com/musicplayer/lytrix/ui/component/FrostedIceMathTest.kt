package com.musicplayer.lytrix.ui.component

import com.musicplayer.lytrix.data.preferences.DataStoreManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class FrostedIceMathTest {

    @Test
    fun `evaluatePosition stays within normalized safe rink bounds for all skaters`() {
        for (region in FrostedIceMath.SkaterRegion.entries) {
            for (skaterIdx in 0..2) {
                for (step in 0..100) {
                    val p = step / 100f
                    val pos = FrostedIceMath.evaluatePosition(skaterIdx, p, region)
                    assertTrue("x finite", pos.x.isFinite())
                    assertTrue("y finite", pos.y.isFinite())
                    assertTrue("x in [0,1]", pos.x in 0f..1f)
                    assertTrue("y in [0,1]", pos.y in 0f..1f)
                    if (region == FrostedIceMath.SkaterRegion.BORDER_BANDS) {
                        assertTrue(
                            "Border band skater y=${pos.y} must avoid center [0.14..0.86]",
                            pos.y <= 0.12f || pos.y >= 0.89f,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `periodic path is continuous across wrap boundary 0 and 1`() {
        for (skaterIdx in 0..2) {
            val startPos = FrostedIceMath.evaluatePosition(skaterIdx, 0f, FrostedIceMath.SkaterRegion.FULL_SURFACE)
            val endPos = FrostedIceMath.evaluatePosition(skaterIdx, 1f, FrostedIceMath.SkaterRegion.FULL_SURFACE)
            assertEquals(startPos.x, endPos.x, 1e-4f)
            assertEquals(startPos.y, endPos.y, 1e-4f)

            val startPose = FrostedIceMath.evaluateSkaterPose(skaterIdx, 0f)
            val endPose = FrostedIceMath.evaluateSkaterPose(skaterIdx, 1f)
            assertEquals(startPose.facingSign, endPose.facingSign, 0.01f)
            assertEquals(startPose.tiltDeg, endPose.tiltDeg, 0.5f)
            assertTrue("facingSign is +1 or -1", abs(startPose.facingSign) == 1f)
        }
    }

    @Test
    fun `sampleTrail increases alpha monotonically toward the skater blades`() {
        val trail = FrostedIceMath.sampleTrail(
            skaterIndex = 0,
            progress = 0.35f,
            region = FrostedIceMath.SkaterRegion.FULL_SURFACE,
            steps = 20,
        )
        assertEquals(20, trail.size)
        for (i in 1 until trail.size) {
            assertTrue("Trail alpha increases toward head", trail[i].alpha >= trail[i - 1].alpha)
            val jump = hypot(trail[i].x - trail[i - 1].x, trail[i].y - trail[i - 1].y)
            assertTrue("No teleport jump in trail segment ($jump)", jump < 0.12f)
        }
    }

    @Test
    fun `capsuleCracks remain normalized and hairline-thin`() {
        assertFalse(FrostedIceMath.capsuleCracks.isEmpty())
        FrostedIceMath.capsuleCracks.forEach { seg ->
            assertTrue(seg.x1 in 0f..1f && seg.y1 in 0f..1f)
            assertTrue(seg.x2 in 0f..1f && seg.y2 in 0f..1f)
            assertTrue(seg.alpha in 0f..1f)
            assertTrue("Cracks stay thin (<1dp)", seg.strokeWeight in 0.1f..1.0f)
        }
    }

    @Test
    fun `seasonal theme datastore keys are distinct`() {
        assertFalse(DataStoreManager.SEASONAL_THEME_NONE == DataStoreManager.SEASONAL_THEME_WINTER_FROST)
    }
}
