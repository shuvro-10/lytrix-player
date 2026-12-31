package com.musicplayer.lytrix.ui.component

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewYear2027PopupPolicyTest {

    @Test
    fun windowIsActiveFromDec31_2026ThroughJan15_2027() {
        assertFalse(NewYear2027PopupPolicy.isWithinWindow(2026, 12, 30))
        assertTrue(NewYear2027PopupPolicy.isWithinWindow(2026, 12, 31))
        assertTrue(NewYear2027PopupPolicy.isWithinWindow(2027, 1, 1))
        assertTrue(NewYear2027PopupPolicy.isWithinWindow(2027, 1, 15))
        assertFalse(NewYear2027PopupPolicy.isWithinWindow(2027, 1, 16))
        assertFalse(NewYear2027PopupPolicy.isWithinWindow(2027, 6, 1))
        assertFalse(NewYear2027PopupPolicy.isWithinWindow(2028, 1, 1))
    }
}
