package com.musicplayer.lytrix.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiscoverSectionPreferencesTest {
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        DiscoverSectionPreferences.resetAll(context)
    }

    @Test
    fun defaultsAllSectionsVisibleAndPersistsChanges() {
        val initial = DiscoverSectionPreferences.observe(context).value
        assertEquals(0, initial.hiddenCount())
        assertTrue(initial.showExploreSpeedDial)
        assertTrue(initial.showHomeAtmosphereCard)

        DiscoverSectionPreferences.setFlag(context, DiscoverSectionPreferences.KEY_EXPLORE_SPEED_DIAL, false)
        DiscoverSectionPreferences.setFlag(context, DiscoverSectionPreferences.KEY_HOME_JIOSAAVN, false)

        val updated = DiscoverSectionPreferences.read(context)
        assertFalse(updated.showExploreSpeedDial)
        assertFalse(updated.showHomeJioSaavn)
        assertEquals(2, updated.hiddenCount())

        DiscoverSectionPreferences.resetAll(context)
        assertEquals(0, DiscoverSectionPreferences.read(context).hiddenCount())
    }

    @Test
    fun reordersSpeedDialItemsSafelyWithinBounds() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "a", "c", "d"), SpeedDialReorderMath.moveItem(list, 1, -1))
        assertEquals(listOf("a", "c", "b", "d"), SpeedDialReorderMath.moveItem(list, 1, +1))
        assertEquals(list, SpeedDialReorderMath.moveItem(list, 0, -1))
        assertEquals(list, SpeedDialReorderMath.moveItem(list, 3, +1))
        assertEquals(list, SpeedDialReorderMath.moveItem(list, 99, +1))
    }
}
