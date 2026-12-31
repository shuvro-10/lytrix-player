package com.musicplayer.lytrix.ui.theme

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WinterFrostEventRulesTest {

    @Test
    fun `unowned unrented items are locked during active event and after event ends`() {
        val activeAccess = WinterFrostEventRules.evaluateItemAccess(
            isOwned = false,
            rentalExpiryMs = 0L,
            isEventEnded = false,
            nowMs = 1_000L,
        )
        assertEquals(WinterFrostEventRules.ItemAccess.Locked, activeAccess)
        assertFalse(WinterFrostEventRules.isItemUsable(activeAccess))

        val endedAccess = WinterFrostEventRules.evaluateItemAccess(
            isOwned = false,
            rentalExpiryMs = 0L,
            isEventEnded = true,
            nowMs = 10_000L,
        )
        assertEquals(WinterFrostEventRules.ItemAccess.Locked, endedAccess)
        assertFalse(WinterFrostEventRules.isItemUsable(endedAccess))
    }

    @Test
    fun `owned items remain unlocked even after event ends`() {
        val access = WinterFrostEventRules.evaluateItemAccess(
            isOwned = true,
            rentalExpiryMs = 0L,
            isEventEnded = true,
            nowMs = 10_000L,
        )
        assertEquals(WinterFrostEventRules.ItemAccess.Owned, access)
        assertTrue(WinterFrostEventRules.isItemUsable(access))
    }

    @Test
    fun `24h rental pass unlocks locked item until expiry both during and after event`() {
        val now = 100_000L
        val activeEventRent = WinterFrostEventRules.evaluateItemAccess(
            isOwned = false,
            rentalExpiryMs = now + 5_000_000L,
            isEventEnded = false,
            nowMs = now,
        )
        assertTrue(activeEventRent is WinterFrostEventRules.ItemAccess.Rented)
        assertTrue(WinterFrostEventRules.isItemUsable(activeEventRent))

        val endedEventRent = WinterFrostEventRules.evaluateItemAccess(
            isOwned = false,
            rentalExpiryMs = now + 5_000_000L,
            isEventEnded = true,
            nowMs = now,
        )
        assertTrue(endedEventRent is WinterFrostEventRules.ItemAccess.Rented)
        assertTrue(WinterFrostEventRules.isItemUsable(endedEventRent))

        val expiredAccess = WinterFrostEventRules.evaluateItemAccess(
            isOwned = false,
            rentalExpiryMs = now - 1L,
            isEventEnded = true,
            nowMs = now,
        )
        assertEquals(WinterFrostEventRules.ItemAccess.Locked, expiredAccess)
        assertFalse(WinterFrostEventRules.isItemUsable(expiredAccess))
    }

    @Test
    fun `event spans 30 days with metro train 1-ad unlock and 800 and 950 token items`() {
        assertEquals(30, WinterFrostEventRules.EVENT_DURATION_DAYS)
        val byId = WinterFrostEventRules.catalog.associateBy { it.id }
        assertTrue(byId[WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR]?.isAdUnlockOnly == true)
        assertEquals(0, byId[WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR]?.tokenCost)
        assertEquals(800, byId[WinterFrostEventRules.ITEM_FROSTED_ICE_PILL]?.tokenCost)
        assertEquals(750, byId[WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL]?.tokenCost)
        assertEquals(950, byId[WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR]?.tokenCost)
    }

    @Test
    fun `spin rewards stay within configured bounds 10 to 35`() {
        for (roll in 0..99) {
            val prize = WinterFrostEventRules.spinRewardForRoll(roll)
            assertTrue("Prize $prize within [10,35]", prize in setOf(10, 15, 20, 25, 35))
        }
    }

    @Test
    fun `exchange requires sufficient balance and unowned item`() {
        assertFalse(WinterFrostEventRules.canExchange(balance = 799, cost = 800, alreadyOwned = false))
        assertTrue(WinterFrostEventRules.canExchange(balance = 800, cost = 800, alreadyOwned = false))
        assertFalse(WinterFrostEventRules.canExchange(balance = 1200, cost = 800, alreadyOwned = true))
    }

    @Test
    fun `mergeJson preserves union of permanently owned cosmetics across events`() {
        val local = JSONObject().apply {
            put("event_id", "spring_event_2026")
            put("tokens", 40)
            put("owned_items", JSONArray(listOf(WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR)))
        }
        val cloud = JSONObject().apply {
            put("event_id", "winter_frost_2026")
            put("tokens", 900)
            put("owned_items", JSONArray(listOf(WinterFrostEventRules.ITEM_FROSTED_ICE_PILL)))
        }
        val merged = SeasonalEventManager.mergeJson(local, cloud)
        val mergedOwnedArr = merged.getJSONArray("owned_items")
        val ownedSet = (0 until mergedOwnedArr.length()).map { mergedOwnedArr.getString(it) }.toSet()
        assertTrue(WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR in ownedSet)
        assertTrue(WinterFrostEventRules.ITEM_FROSTED_ICE_PILL in ownedSet)
        assertEquals(40, merged.getInt("tokens"))
    }

    @Test
    fun `streak advances across 7-day cycle and wraps after day 7`() {
        val consecutive = WinterFrostEventRules.computeNextStreak(
            currentStreak = 3,
            lastCheckInDate = "2026-12-20",
            todayDate = "2026-12-21",
            yesterdayDate = "2026-12-20",
        )
        assertEquals(4, consecutive)

        val wrap = WinterFrostEventRules.computeNextStreak(
            currentStreak = 7,
            lastCheckInDate = "2026-12-20",
            todayDate = "2026-12-21",
            yesterdayDate = "2026-12-20",
        )
        assertEquals(1, wrap)

        val reset = WinterFrostEventRules.computeNextStreak(
            currentStreak = 5,
            lastCheckInDate = "2026-12-18",
            todayDate = "2026-12-21",
            yesterdayDate = "2026-12-20",
        )
        assertEquals(1, reset)
    }

    @Test
    fun `streak recovery allowed only for 1-day miss while streak is 1 to 6`() {
        assertTrue(
            WinterFrostEventRules.canRecoverMissedStreak(
                currentStreak = 4,
                lastCheckInDate = "2026-12-19",
                yesterdayDate = "2026-12-20",
                dayBeforeYesterdayDate = "2026-12-19",
                checkedInToday = false,
            ),
        )
        assertFalse(
            WinterFrostEventRules.canRecoverMissedStreak(
                currentStreak = 4,
                lastCheckInDate = "2026-12-18",
                yesterdayDate = "2026-12-20",
                dayBeforeYesterdayDate = "2026-12-19",
                checkedInToday = false,
            ),
        )
        assertFalse(
            WinterFrostEventRules.canRecoverMissedStreak(
                currentStreak = 7,
                lastCheckInDate = "2026-12-19",
                yesterdayDate = "2026-12-20",
                dayBeforeYesterdayDate = "2026-12-19",
                checkedInToday = false,
            ),
        )
    }

    @Test
    fun `mystery box rewards trigger on days 3, 5, and 7 within expected bounds`() {
        assertEquals(0, WinterFrostEventRules.streakMysteryBonusForDay(2, 50))
        for (roll in 0..99) {
            assertTrue(WinterFrostEventRules.streakMysteryBonusForDay(3, roll) in setOf(20, 25, 35))
            assertTrue(WinterFrostEventRules.streakMysteryBonusForDay(5, roll) in setOf(35, 45, 55))
            assertTrue(WinterFrostEventRules.streakMysteryBonusForDay(7, roll) in setOf(80, 100, 120, 150))
        }
    }

    @Test
    fun `random 2x booster skips claimed missions and caps combined multiplier at 4`() {
        val claimed = setOf(
            WinterFrostEventRules.MISSION_CHECKIN,
            WinterFrostEventRules.MISSION_WATCH_AD,
            WinterFrostEventRules.MISSION_LUCKY_SPIN,
            WinterFrostEventRules.MISSION_LISTEN_5M,
        )
        assertEquals(
            WinterFrostEventRules.MISSION_LISTEN_20M,
            WinterFrostEventRules.pickRandomUnclaimedMission(claimed) { 0 },
        )
        assertNull(WinterFrostEventRules.pickRandomUnclaimedMission(WinterFrostEventRules.allMissionIds.toSet()))

        assertEquals(2, WinterFrostEventRules.effectiveMultiplier(globalMult = 1, remoteMissionMult = 1, isAdBoosted = true))
        assertEquals(4, WinterFrostEventRules.effectiveMultiplier(globalMult = 2, remoteMissionMult = 1, isAdBoosted = true))
        assertEquals(4, WinterFrostEventRules.effectiveMultiplier(globalMult = 3, remoteMissionMult = 2, isAdBoosted = true))
    }

    @Test
    fun `mergeJson keeps newer streak and boost state for matching event`() {
        val local = JSONObject().apply {
            put("event_id", "winter_frost_2026")
            put("tokens", 120)
            put("streak_days", 2)
            put("last_checkin_date", "2026-12-20")
            put("boost_date", "2026-12-21")
            put("boosted_mission_id", WinterFrostEventRules.MISSION_WATCH_AD)
        }
        val cloud = JSONObject().apply {
            put("event_id", "winter_frost_2026")
            put("tokens", 90)
            put("streak_days", 5)
            put("last_checkin_date", "2026-12-21")
            put("boost_date", "2026-12-20")
            put("boosted_mission_id", WinterFrostEventRules.MISSION_CHECKIN)
        }
        val merged = SeasonalEventManager.mergeJson(local, cloud)
        assertEquals(5, merged.getInt("streak_days"))
        assertEquals("2026-12-21", merged.getString("last_checkin_date"))
        assertEquals("2026-12-21", merged.getString("boost_date"))
        assertEquals(WinterFrostEventRules.MISSION_WATCH_AD, merged.getString("boosted_mission_id"))
    }

    @Test
    fun `mergeJson does not leak old event streak into a brand new event`() {
        val localNewEvent = JSONObject().apply {
            put("event_id", "spring_event_2027")
            put("tokens", 0)
            put("streak_days", 0)
            put("last_checkin_date", "")
        }
        val cloudOldEvent = JSONObject().apply {
            put("event_id", "winter_frost_2026")
            put("tokens", 500)
            put("streak_days", 6)
            put("last_checkin_date", "2026-12-21")
        }
        val merged = SeasonalEventManager.mergeJson(localNewEvent, cloudOldEvent)
        assertEquals(0, merged.getInt("streak_days"))
        assertEquals("", merged.getString("last_checkin_date"))
        assertEquals(0, merged.getInt("tokens"))
    }
}
