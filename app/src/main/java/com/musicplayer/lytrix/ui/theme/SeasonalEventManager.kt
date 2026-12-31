package com.musicplayer.lytrix.ui.theme

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * Pure domain rules for the Seasonal Event (unit-tested).
 */
object WinterFrostEventRules {
    const val EVENT_ID = "winter_frost_2026"
    const val EVENT_TITLE = "Winter Frost Event"
    const val EVENT_DURATION_DAYS = 30
    const val MILLIS_PER_HOUR = 3_600_000L
    const val MILLIS_PER_DAY = 86_400_000L
    const val RENTAL_DURATION_MS = 24L * MILLIS_PER_HOUR
    const val DEFAULT_POPUP_MAX_SHOWS = 2

    const val ITEM_FROSTED_ICE_PILL = "frosted_ice_pill"
    const val ITEM_INTERACTIVE_SNOWFALL = "interactive_snowfall"
    const val ITEM_SNOW_EXPRESS_SEEKBAR = "snow_express_seekbar"
    const val ITEM_METRO_TRAIN_SEEKBAR = "metro_train_seekbar"

    const val MISSION_CHECKIN = "checkIn"
    const val MISSION_WATCH_AD = "watchAd"
    const val MISSION_LUCKY_SPIN = "luckySpin"
    const val MISSION_LISTEN_5M = "listen5m"
    const val MISSION_LISTEN_20M = "listen20m"

    val allMissionIds: List<String> = listOf(
        MISSION_CHECKIN,
        MISSION_WATCH_AD,
        MISSION_LUCKY_SPIN,
        MISSION_LISTEN_5M,
        MISSION_LISTEN_20M,
    )

    const val STREAK_CYCLE_DAYS = 7
    const val MAX_EFFECTIVE_MULTIPLIER = 4

    const val DAILY_AD_MAX = 2
    const val DAILY_AD_REWARD = 15
    const val DAILY_SPIN_MAX = 1
    const val DAILY_CHECKIN_REWARD = 10
    const val DAILY_LISTEN_3M_REWARD = 15
    const val DAILY_LISTEN_15M_REWARD = 25

    data class CatalogItem(
        val id: String,
        val title: String,
        val subtitle: String,
        val tokenCost: Int,
        val isAdUnlockOnly: Boolean = false,
    )

    val catalog: List<CatalogItem> = listOf(
        CatalogItem(
            id = ITEM_METRO_TRAIN_SEEKBAR,
            title = "Metro Train Seekbar",
            subtitle = "Special Event Gift • Watch 1 Ad to keep forever across all events",
            tokenCost = 0,
            isAdUnlockOnly = true,
        ),
        CatalogItem(
            id = ITEM_FROSTED_ICE_PILL,
            title = "Winter Frost Bundle",
            subtitle = "Includes Search Bar, MiniPlayer & Tabs + Nav Bar frost",
            tokenCost = 800,
        ),
        CatalogItem(
            id = ITEM_INTERACTIVE_SNOWFALL,
            title = "Interactive Snowfall",
            subtitle = "Falling snow + touch-clearable snowbanks on Bars, Tab & Search",
            tokenCost = 750,
        ),
        CatalogItem(
            id = ITEM_SNOW_EXPRESS_SEEKBAR,
            title = "Snow Express Train Seekbar",
            subtitle = "Cozy glowing locomotive with drifting snow particles on seekbar",
            tokenCost = 950,
        ),
    )

    sealed class ItemAccess {
        data object Owned : ItemAccess()
        data class Rented(val remainingMs: Long) : ItemAccess()
        data object Locked : ItemAccess()
    }

    fun evaluateItemAccess(
        isOwned: Boolean,
        rentalExpiryMs: Long,
        isEventEnded: Boolean,
        nowMs: Long,
    ): ItemAccess {
        if (isOwned) return ItemAccess.Owned
        if (rentalExpiryMs > nowMs) return ItemAccess.Rented(rentalExpiryMs - nowMs)
        return ItemAccess.Locked
    }

    fun isItemUsable(access: ItemAccess): Boolean = access !is ItemAccess.Locked

    fun spinRewardForRoll(
        roll0To99: Int,
        prizes: List<Int> = listOf(10, 15, 20, 25, 35),
    ): Int {
        val safePrizes = if (prizes.size >= 5) prizes else listOf(10, 15, 20, 25, 35)
        val normalized = roll0To99.coerceIn(0, 99)
        return when {
            normalized < 30 -> safePrizes[0]
            normalized < 62 -> safePrizes[1]
            normalized < 84 -> safePrizes[2]
            normalized < 95 -> safePrizes[3]
            else -> safePrizes[4]
        }
    }

    fun canExchange(balance: Int, cost: Int, alreadyOwned: Boolean): Boolean {
        if (alreadyOwned || cost <= 0) return false
        return balance >= cost
    }

    /**
     * Advances a repeating 1..7 daily check-in streak.
     */
    fun computeNextStreak(
        currentStreak: Int,
        lastCheckInDate: String,
        todayDate: String,
        yesterdayDate: String,
    ): Int = when {
        lastCheckInDate == todayDate -> currentStreak.coerceIn(1, STREAK_CYCLE_DAYS)
        lastCheckInDate == yesterdayDate && currentStreak >= STREAK_CYCLE_DAYS -> 1
        lastCheckInDate == yesterdayDate -> (currentStreak + 1).coerceIn(1, STREAK_CYCLE_DAYS)
        else -> 1
    }

    /**
     * Allows saving an active Day 1..6 streak via 1 Ad when exactly 1 day (yesterday) was missed.
     */
    fun canRecoverMissedStreak(
        currentStreak: Int,
        lastCheckInDate: String,
        yesterdayDate: String,
        dayBeforeYesterdayDate: String,
        checkedInToday: Boolean,
    ): Boolean = !checkedInToday &&
        lastCheckInDate.isNotBlank() &&
        lastCheckInDate != yesterdayDate &&
        lastCheckInDate == dayBeforeYesterdayDate &&
        currentStreak in 1 until STREAK_CYCLE_DAYS

    fun streakMysteryBonusForDay(streakDay: Int, roll0To99: Int): Int {
        val roll = roll0To99.coerceIn(0, 99)
        return when (streakDay) {
            3 -> when {
                roll < 45 -> 20
                roll < 85 -> 25
                else -> 35
            }
            5 -> when {
                roll < 45 -> 35
                roll < 85 -> 45
                else -> 55
            }
            STREAK_CYCLE_DAYS -> when {
                roll < 35 -> 80
                roll < 70 -> 100
                roll < 92 -> 120
                else -> 150
            }
            else -> 0
        }
    }

    fun pickRandomUnclaimedMission(
        claimedOrMaxed: Set<String>,
        randomIndex: (Int) -> Int = { Random.nextInt(it) },
    ): String? {
        val eligible = allMissionIds.filterNot { it in claimedOrMaxed }
        if (eligible.isEmpty()) return null
        val pickedIdx = randomIndex(eligible.size).coerceIn(0, eligible.lastIndex)
        return eligible[pickedIdx]
    }

    fun effectiveMultiplier(
        globalMult: Int,
        remoteMissionMult: Int,
        isAdBoosted: Boolean,
    ): Int {
        val remoteBase = maxOf(globalMult.coerceIn(1, 3), remoteMissionMult.coerceIn(1, 3))
        val combined = if (isAdBoosted) remoteBase * 2 else remoteBase
        return combined.coerceIn(1, MAX_EFFECTIVE_MULTIPLIER)
    }

    fun missionDisplayName(missionId: String?): String = when (missionId) {
        MISSION_CHECKIN -> "Daily Check-in"
        MISSION_WATCH_AD -> "Watch Rewarded Ad"
        MISSION_LUCKY_SPIN -> "Lucky Ad Spin"
        MISSION_LISTEN_5M -> "Warm-up Listen (5m)"
        MISSION_LISTEN_20M -> "Listen 20 Minutes"
        else -> "Daily Mission"
    }

    fun formatRemainingDuration(remainingMs: Long): String {
        if (remainingMs <= 0L) return "Expired"
        val totalMinutes = remainingMs / 60_000L
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${mins}m left" else "${mins.coerceAtLeast(1L)}m left"
    }
}

data class WinterFrostEventState(
    val eventId: String = WinterFrostEventRules.EVENT_ID,
    val eventTitle: String = WinterFrostEventRules.EVENT_TITLE,
    val isActive: Boolean = true,
    val popupMaxShows: Int = WinterFrostEventRules.DEFAULT_POPUP_MAX_SHOWS,
    val tokens: Int = 0,
    val ownedItems: Set<String> = emptySet(),
    val rentalExpiries: Map<String, Long> = emptyMap(),
    val eventStartMs: Long = 0L,
    val eventEndMs: Long = 0L,
    val simulateEventEnded: Boolean = false,
    val dailyAdsWatched: Int = 0,
    val dailySpinsUsed: Int = 0,
    val dailyCheckInClaimed: Boolean = false,
    val dailyListen3mClaimed: Boolean = false,
    val dailyListen15mClaimed: Boolean = false,
    val lastSpinPrize: Int? = null,
    val remoteCheckInReward: Int = WinterFrostEventRules.DAILY_CHECKIN_REWARD,
    val remoteAdReward: Int = WinterFrostEventRules.DAILY_AD_REWARD,
    val remoteAdMax: Int = WinterFrostEventRules.DAILY_AD_MAX,
    val remoteListen5mReward: Int = WinterFrostEventRules.DAILY_LISTEN_3M_REWARD,
    val remoteListen20mReward: Int = WinterFrostEventRules.DAILY_LISTEN_15M_REWARD,
    val remoteSpinPrizes: List<Int> = listOf(10, 15, 20, 25, 35),
    val remoteItemCosts: Map<String, Int> = emptyMap(),
    val streakDays: Int = 0,
    val lastCheckInDate: String = "",
    val canRecoverStreak: Boolean = false,
    val grandBoxClaimedToday: Boolean = false,
    val dailyAdBoostUsed: Boolean = false,
    val boostedMissionId: String? = null,
    val globalMultiplier: Int = 1,
    val missionMultipliers: Map<String, Int> = emptyMap(),
) {
    fun isEnded(nowMs: Long = System.currentTimeMillis()): Boolean =
        simulateEventEnded || !isActive || (eventEndMs > 0L && nowMs >= eventEndMs)

    fun daysLeft(nowMs: Long = System.currentTimeMillis()): Int {
        if (isEnded(nowMs)) return 0
        val rem = (eventEndMs - nowMs).coerceAtLeast(0L)
        return ((rem + WinterFrostEventRules.MILLIS_PER_DAY - 1L) / WinterFrostEventRules.MILLIS_PER_DAY).toInt()
    }

    fun costFor(item: WinterFrostEventRules.CatalogItem): Int =
        if (item.isAdUnlockOnly) 0 else (remoteItemCosts[item.id] ?: item.tokenCost)

    fun multiplierFor(missionId: String): Int = WinterFrostEventRules.effectiveMultiplier(
        globalMult = globalMultiplier,
        remoteMissionMult = missionMultipliers[missionId] ?: 1,
        isAdBoosted = boostedMissionId == missionId,
    )

    fun hasUnclaimedMissionForBoost(): Boolean =
        !dailyCheckInClaimed ||
            dailyAdsWatched < remoteAdMax ||
            dailySpinsUsed < WinterFrostEventRules.DAILY_SPIN_MAX ||
            !dailyListen3mClaimed ||
            !dailyListen15mClaimed

    fun accessFor(itemId: String, nowMs: Long = System.currentTimeMillis()): WinterFrostEventRules.ItemAccess {
        return WinterFrostEventRules.evaluateItemAccess(
            isOwned = ownedItems.contains(itemId),
            rentalExpiryMs = rentalExpiries[itemId] ?: 0L,
            isEventEnded = isEnded(nowMs),
            nowMs = nowMs,
        )
    }

    fun isItemUsable(itemId: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        WinterFrostEventRules.isItemUsable(accessFor(itemId, nowMs))
}

data class CheckInResult(
    val totalEarned: Int = 0,
    val baseEarned: Int = 0,
    val mysteryBonus: Int = 0,
    val streakDay: Int = 0,
    val multiplier: Int = 1,
)

/**
 * Local SharedPreferences + Firebase Realtime Database Remote Config & User Inventory sync.
 *
 * Firebase RTDB paths:
 * - Config (read-only by app, editable live in Firebase Console):
 *   app_config/seasonal_event
 *     - eventId: String
 *     - title: String
 *     - isActive: Boolean
 *     - endMs: Long (optional override epoch ms)
 *     - popupMaxShows: Int (default 2)
 *     - checkInReward, adReward, adMax, listen5mReward, listen20mReward: Int
 *     - spinPrizes: String (comma-separated e.g. "10,15,20,25,35")
 *     - costs/frosted_ice_pill: Int (default 800)
 *     - costs/snow_express_seekbar: Int (default 950)
 * - Ads Config (optional Start.io App ID live override):
 *   app_config/ads/startapp_app_id: String
 * - User Sync (merged with local & local JSON backups; cumulative permanent owned_items):
 *   users/{uid}/seasonal_event
 */
object SeasonalEventManager {
    private const val TAG = "SeasonalEventManager"
    private const val PREFS_NAME = "winter_frost_event_prefs"
    private const val KEY_ACTIVE_EVENT_ID = "active_event_id"
    private const val KEY_TOKENS = "tokens"
    private const val KEY_OWNED = "owned_items"
    private const val KEY_OWNED_COSMETICS = "owned_cosmetics_permanent"
    private const val KEY_EVENT_START = "event_start_ms"
    private const val KEY_EVENT_END = "event_end_ms"
    private const val KEY_SIM_ENDED = "sim_event_ended"
    private const val KEY_DAY_DATE = "mission_day"
    private const val KEY_DAILY_ADS = "daily_ads"
    private const val KEY_DAILY_SPINS = "daily_spins"
    private const val KEY_CHECKIN = "daily_checkin"
    private const val KEY_LISTEN_3M = "daily_listen_3m"
    private const val KEY_LISTEN_15M = "daily_listen_15m"
    private const val KEY_RENTAL_PREFIX = "rental_exp_"
    private const val KEY_POPUP_SHOWN_PREFIX = "popup_shown_"
    private const val KEY_STREAK_DAYS = "streak_days"
    private const val KEY_LAST_CHECKIN_DATE = "last_checkin_date"
    private const val KEY_GRAND_BOX_DATE = "grand_box_date"
    private const val KEY_BOOST_DATE = "boost_date"
    private const val KEY_BOOSTED_MISSION = "boosted_mission_id"

    // Cached remote config keys
    private const val KEY_RC_EVENT_ID = "rc_event_id"
    private const val KEY_RC_TITLE = "rc_event_title"
    private const val KEY_RC_IS_ACTIVE = "rc_is_active"
    private const val KEY_RC_END_MS = "rc_end_ms"
    private const val KEY_RC_POPUP_MAX = "rc_popup_max"
    private const val KEY_RC_CHECKIN_REWARD = "rc_checkin_reward"
    private const val KEY_RC_AD_REWARD = "rc_ad_reward"
    private const val KEY_RC_AD_MAX = "rc_ad_max"
    private const val KEY_RC_LISTEN_5M_REWARD = "rc_listen_5m_reward"
    private const val KEY_RC_LISTEN_20M_REWARD = "rc_listen_20m_reward"
    private const val KEY_RC_SPIN_PRIZES = "rc_spin_prizes"
    private const val KEY_RC_COST_PREFIX = "rc_cost_"
    private const val KEY_RC_MULT_GLOBAL = "rc_mult_global"
    private const val KEY_RC_MULT_PREFIX = "rc_mult_"

    private val _state = MutableStateFlow(WinterFrostEventState())
    val state: StateFlow<WinterFrostEventState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    @Volatile
    private var remoteConfigAttached = false

    @Volatile
    private var sessionSimulateEnded = false

    @Volatile
    private var hasCheckedAppOpenPopupThisSession = false

    fun ensureLoaded(context: Context): WinterFrostEventState {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains(KEY_SIM_ENDED)) {
            prefs.edit().remove(KEY_SIM_ENDED).apply()
        }
        val snapshot = readFromPrefs(appCtx)
        _state.value = snapshot
        initialized = true
        attachRemoteConfigListenerIfNeeded(appCtx)
        return snapshot
    }

    private fun attachRemoteConfigListenerIfNeeded(appCtx: Context) {
        if (remoteConfigAttached) return
        remoteConfigAttached = true
        runCatching {
            val db = FirebaseDatabase.getInstance().reference
            db.child("app_config").child("seasonal_event")
                .addValueEventListener(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        if (!snapshot.exists()) return
                        applyRemoteConfigSnapshot(appCtx, snapshot)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Log.w(TAG, "Remote config listener cancelled: ${error.message}")
                    }
                })
        }
    }

    @Synchronized
    private fun applyRemoteConfigSnapshot(appCtx: Context, snapshot: DataSnapshot) {
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ed = prefs.edit()
        snapshot.child("eventId").getValue(String::class.java)?.takeIf { it.isNotBlank() }?.let { newId ->
            val oldId = prefs.getString(KEY_RC_EVENT_ID, WinterFrostEventRules.EVENT_ID)
            ed.putString(KEY_RC_EVENT_ID, newId)
            if (oldId != newId) {
                // New event ID -> reset only per-event tokens, streak & daily missions, NEVER reset owned_cosmetics_permanent
                ed.putString(KEY_ACTIVE_EVENT_ID, newId)
                ed.putInt(KEY_TOKENS, 0)
                ed.putInt(KEY_DAILY_ADS, 0)
                ed.putInt(KEY_DAILY_SPINS, 0)
                ed.putBoolean(KEY_CHECKIN, false)
                ed.putBoolean(KEY_LISTEN_3M, false)
                ed.putBoolean(KEY_LISTEN_15M, false)
                ed.putInt(KEY_STREAK_DAYS, 0)
                ed.putString(KEY_LAST_CHECKIN_DATE, "")
                ed.putString(KEY_GRAND_BOX_DATE, "")
                ed.putString(KEY_BOOST_DATE, "")
                ed.putString(KEY_BOOSTED_MISSION, "")
                ed.putLong(KEY_RC_END_MS, 0L)
                ed.putLong(KEY_EVENT_START, System.currentTimeMillis())
                ed.putLong(KEY_EVENT_END, 0L)
            }
        }
        snapshot.child("title").getValue(String::class.java)?.takeIf { it.isNotBlank() }?.let {
            ed.putString(KEY_RC_TITLE, it)
        }
        snapshot.child("isActive").getValue(Boolean::class.java)?.let {
            ed.putBoolean(KEY_RC_IS_ACTIVE, it)
        }
        val parsedEndMs = parseLongSafe(snapshot.child("endMs").value)
        if (parsedEndMs != null && parsedEndMs >= 0L) {
            ed.putLong(KEY_RC_END_MS, parsedEndMs)
        } else {
            ed.putLong(KEY_RC_END_MS, 0L)
        }
        parseIntSafe(snapshot.child("popupMaxShows").value)?.let {
            ed.putInt(KEY_RC_POPUP_MAX, it.coerceIn(0, 5))
        }
        parseIntSafe(snapshot.child("checkInReward").value)?.takeIf { it > 0 }?.let {
            ed.putInt(KEY_RC_CHECKIN_REWARD, it)
        }
        parseIntSafe(snapshot.child("adReward").value)?.takeIf { it > 0 }?.let {
            ed.putInt(KEY_RC_AD_REWARD, it)
        }
        parseIntSafe(snapshot.child("adMax").value)?.takeIf { it > 0 }?.let {
            ed.putInt(KEY_RC_AD_MAX, it)
        }
        parseIntSafe(snapshot.child("listen5mReward").value)?.takeIf { it > 0 }?.let {
            ed.putInt(KEY_RC_LISTEN_5M_REWARD, it)
        }
        parseIntSafe(snapshot.child("listen20mReward").value)?.takeIf { it > 0 }?.let {
            ed.putInt(KEY_RC_LISTEN_20M_REWARD, it)
        }
        snapshot.child("spinPrizes").getValue(String::class.java)?.takeIf { it.isNotBlank() }?.let {
            ed.putString(KEY_RC_SPIN_PRIZES, it)
        }
        val costsNode = snapshot.child("costs")
        WinterFrostEventRules.catalog.forEach { item ->
            val cost = parseIntSafe(costsNode.child(item.id).value)
            if (cost != null && cost > 0) {
                ed.putInt("$KEY_RC_COST_PREFIX${item.id}", cost)
            } else {
                ed.remove("$KEY_RC_COST_PREFIX${item.id}")
            }
        }
        val multNode = snapshot.child("multipliers")
        val globalMult = parseIntSafe(multNode.child("global").value)?.coerceIn(1, 3) ?: 1
        ed.putInt(KEY_RC_MULT_GLOBAL, globalMult)
        WinterFrostEventRules.allMissionIds.forEach { missionId ->
            val mMult = parseIntSafe(multNode.child(missionId).value)?.coerceIn(1, 3) ?: 1
            ed.putInt("$KEY_RC_MULT_PREFIX$missionId", mMult)
        }
        ed.apply()
        _state.value = readFromPrefs(appCtx)
    }

    private fun parseIntSafe(v: Any?): Int? = when (v) {
        is Long -> v.toInt()
        is Int -> v
        is Double -> v.toInt()
        is String -> v.toIntOrNull()
        else -> null
    }

    private fun parseLongSafe(v: Any?): Long? = when (v) {
        is Long -> v
        is Int -> v.toLong()
        is Double -> v.toLong()
        is String -> v.toLongOrNull()
        else -> null
    }

    private fun todayKey(): String = offsetDayKey(0)

    private fun offsetDayKey(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        if (daysAgo != 0) cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    @Synchronized
    private fun readFromPrefs(appContext: Context): WinterFrostEventState {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val eventId = prefs.getString(KEY_RC_EVENT_ID, null)?.takeIf { it.isNotBlank() } ?: WinterFrostEventRules.EVENT_ID
        val eventTitle = prefs.getString(KEY_RC_TITLE, null)?.takeIf { it.isNotBlank() } ?: WinterFrostEventRules.EVENT_TITLE
        val isActive = prefs.getBoolean(KEY_RC_IS_ACTIVE, true)
        val remoteEndMs = prefs.getLong(KEY_RC_END_MS, 0L)

        var startMs = prefs.getLong(KEY_EVENT_START, 0L)
        var endMs = prefs.getLong(KEY_EVENT_END, 0L)
        if (startMs <= 0L || endMs <= startMs || (endMs - startMs) < 29L * WinterFrostEventRules.MILLIS_PER_DAY) {
            if (startMs <= 0L) startMs = now
            endMs = startMs + WinterFrostEventRules.EVENT_DURATION_DAYS * WinterFrostEventRules.MILLIS_PER_DAY
            prefs.edit().putLong(KEY_EVENT_START, startMs).putLong(KEY_EVENT_END, endMs).apply()
        }
        val effectiveEndMs = if (remoteEndMs > 0L) remoteEndMs else endMs

        val today = todayKey()
        val savedDay = prefs.getString(KEY_DAY_DATE, "") ?: ""
        if (savedDay != today) {
            prefs.edit()
                .putString(KEY_DAY_DATE, today)
                .putInt(KEY_DAILY_ADS, 0)
                .putInt(KEY_DAILY_SPINS, 0)
                .putBoolean(KEY_CHECKIN, false)
                .putBoolean(KEY_LISTEN_3M, false)
                .putBoolean(KEY_LISTEN_15M, false)
                .apply()
        }

        val legacyOwned = prefs.getStringSet(KEY_OWNED, emptySet())?.toSet() ?: emptySet()
        val permanentOwned = prefs.getStringSet(KEY_OWNED_COSMETICS, emptySet())?.toSet() ?: emptySet()
        val mergedOwned = legacyOwned + permanentOwned
        if (mergedOwned != permanentOwned) {
            prefs.edit().putStringSet(KEY_OWNED_COSMETICS, mergedOwned).apply()
        }

        val rentals = mutableMapOf<String, Long>()
        WinterFrostEventRules.catalog.forEach { item ->
            val exp = prefs.getLong("$KEY_RENTAL_PREFIX${item.id}", 0L)
            if (exp > 0L) rentals[item.id] = exp
        }

        val spinPrizes = prefs.getString(KEY_RC_SPIN_PRIZES, null)
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.size >= 5 }
            ?: listOf(10, 15, 20, 25, 35)

        val remoteCosts = mutableMapOf<String, Int>()
        WinterFrostEventRules.catalog.forEach { item ->
            val c = prefs.getInt("$KEY_RC_COST_PREFIX${item.id}", -1)
            if (c > 0) remoteCosts[item.id] = c
        }

        val remoteMults = mutableMapOf<String, Int>()
        WinterFrostEventRules.allMissionIds.forEach { missionId ->
            remoteMults[missionId] = prefs.getInt("$KEY_RC_MULT_PREFIX$missionId", 1).coerceIn(1, 3)
        }

        val yesterday = offsetDayKey(1)
        val dayBeforeYesterday = offsetDayKey(2)
        val rawStreak = prefs.getInt(KEY_STREAK_DAYS, 0).coerceIn(0, WinterFrostEventRules.STREAK_CYCLE_DAYS)
        val lastCheckInDate = prefs.getString(KEY_LAST_CHECKIN_DATE, "") ?: ""
        val checkedInToday = prefs.getBoolean(KEY_CHECKIN, false)
        val canRecoverStreak = WinterFrostEventRules.canRecoverMissedStreak(
            currentStreak = rawStreak,
            lastCheckInDate = lastCheckInDate,
            yesterdayDate = yesterday,
            dayBeforeYesterdayDate = dayBeforeYesterday,
            checkedInToday = checkedInToday,
        )
        val visibleStreak = when {
            lastCheckInDate == today || lastCheckInDate == yesterday -> rawStreak
            canRecoverStreak -> rawStreak
            else -> 0
        }
        val grandBoxClaimedToday = (prefs.getString(KEY_GRAND_BOX_DATE, "") ?: "") == today
        val boostDate = prefs.getString(KEY_BOOST_DATE, "") ?: ""
        val activeBoostMission = if (boostDate == today) {
            prefs.getString(KEY_BOOSTED_MISSION, null)?.takeIf { it.isNotBlank() }
        } else {
            null
        }

        return WinterFrostEventState(
            eventId = eventId,
            eventTitle = eventTitle,
            isActive = isActive,
            popupMaxShows = prefs.getInt(KEY_RC_POPUP_MAX, WinterFrostEventRules.DEFAULT_POPUP_MAX_SHOWS),
            tokens = prefs.getInt(KEY_TOKENS, 0).coerceAtLeast(0),
            ownedItems = mergedOwned,
            rentalExpiries = rentals,
            eventStartMs = startMs,
            eventEndMs = effectiveEndMs,
            simulateEventEnded = sessionSimulateEnded,
            dailyAdsWatched = prefs.getInt(KEY_DAILY_ADS, 0),
            dailySpinsUsed = prefs.getInt(KEY_DAILY_SPINS, 0),
            dailyCheckInClaimed = checkedInToday,
            dailyListen3mClaimed = prefs.getBoolean(KEY_LISTEN_3M, false),
            dailyListen15mClaimed = prefs.getBoolean(KEY_LISTEN_15M, false),
            lastSpinPrize = _state.value.lastSpinPrize,
            remoteCheckInReward = prefs.getInt(KEY_RC_CHECKIN_REWARD, WinterFrostEventRules.DAILY_CHECKIN_REWARD),
            remoteAdReward = prefs.getInt(KEY_RC_AD_REWARD, WinterFrostEventRules.DAILY_AD_REWARD),
            remoteAdMax = prefs.getInt(KEY_RC_AD_MAX, WinterFrostEventRules.DAILY_AD_MAX),
            remoteListen5mReward = prefs.getInt(KEY_RC_LISTEN_5M_REWARD, WinterFrostEventRules.DAILY_LISTEN_3M_REWARD),
            remoteListen20mReward = prefs.getInt(KEY_RC_LISTEN_20M_REWARD, WinterFrostEventRules.DAILY_LISTEN_15M_REWARD),
            remoteSpinPrizes = spinPrizes,
            remoteItemCosts = remoteCosts,
            streakDays = visibleStreak,
            lastCheckInDate = lastCheckInDate,
            canRecoverStreak = canRecoverStreak,
            grandBoxClaimedToday = grandBoxClaimedToday,
            dailyAdBoostUsed = boostDate == today,
            boostedMissionId = activeBoostMission,
            globalMultiplier = prefs.getInt(KEY_RC_MULT_GLOBAL, 1).coerceIn(1, 3),
            missionMultipliers = remoteMults,
        )
    }

    @Synchronized
    fun shouldShowAppOpenPopup(context: Context): Boolean {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (curr.isEnded() || curr.popupMaxShows <= 0) return false
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val count = prefs.getInt("$KEY_POPUP_SHOWN_PREFIX${curr.eventId}", 0)
        return count < curr.popupMaxShows
    }

    @Synchronized
    fun markAppOpenPopupShown(context: Context) {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_POPUP_SHOWN_PREFIX${curr.eventId}"
        val next = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, next).apply()
    }

    @Synchronized
    fun claimDailyCheckIn(context: Context): Int = claimDailyCheckInWithStreak(context).totalEarned

    @Synchronized
    fun claimDailyCheckInWithStreak(context: Context): CheckInResult {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (curr.dailyCheckInClaimed || curr.isEnded()) return CheckInResult()
        val today = todayKey()
        val yesterday = offsetDayKey(1)
        val nextStreak = WinterFrostEventRules.computeNextStreak(
            currentStreak = curr.streakDays,
            lastCheckInDate = curr.lastCheckInDate,
            todayDate = today,
            yesterdayDate = yesterday,
        )
        val mult = curr.multiplierFor(WinterFrostEventRules.MISSION_CHECKIN)
        val baseEarned = curr.remoteCheckInReward * mult
        // Day 3 & Day 5 award their Mystery Box bonus immediately; Day 7 unlocks Grand Mystery Box (1 Ad)
        val mysteryBonus = if (nextStreak == 3 || nextStreak == 5) {
            WinterFrostEventRules.streakMysteryBonusForDay(nextStreak, Random.nextInt(100))
        } else {
            0
        }
        val total = baseEarned + mysteryBonus
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_CHECKIN, true)
            .putInt(KEY_STREAK_DAYS, nextStreak)
            .putString(KEY_LAST_CHECKIN_DATE, today)
            .putInt(KEY_TOKENS, curr.tokens + total)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return CheckInResult(
            totalEarned = total,
            baseEarned = baseEarned,
            mysteryBonus = mysteryBonus,
            streakDay = nextStreak,
            multiplier = mult,
        )
    }

    @Synchronized
    fun recoverMissedStreakWithAd(context: Context): CheckInResult {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (!curr.canRecoverStreak || curr.isEnded()) return CheckInResult()
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_LAST_CHECKIN_DATE, offsetDayKey(1))
            .apply()
        return claimDailyCheckInWithStreak(appCtx)
    }

    @Synchronized
    fun claimDay7GrandMysteryBoxWithAd(context: Context): Int {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (curr.isEnded() || curr.streakDays != WinterFrostEventRules.STREAK_CYCLE_DAYS ||
            !curr.dailyCheckInClaimed || curr.grandBoxClaimedToday
        ) {
            return 0
        }
        val bonus = WinterFrostEventRules.streakMysteryBonusForDay(
            WinterFrostEventRules.STREAK_CYCLE_DAYS,
            Random.nextInt(100),
        )
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GRAND_BOX_DATE, todayKey())
            .putInt(KEY_TOKENS, curr.tokens + bonus)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return bonus
    }

    @Synchronized
    fun activateDailyRandom2xBoostWithAd(context: Context): String? {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (curr.isEnded() || curr.dailyAdBoostUsed) return null
        val claimedOrMaxed = buildSet {
            if (curr.dailyCheckInClaimed) add(WinterFrostEventRules.MISSION_CHECKIN)
            if (curr.dailyAdsWatched >= curr.remoteAdMax) add(WinterFrostEventRules.MISSION_WATCH_AD)
            if (curr.dailySpinsUsed >= WinterFrostEventRules.DAILY_SPIN_MAX) add(WinterFrostEventRules.MISSION_LUCKY_SPIN)
            if (curr.dailyListen3mClaimed) add(WinterFrostEventRules.MISSION_LISTEN_5M)
            if (curr.dailyListen15mClaimed) add(WinterFrostEventRules.MISSION_LISTEN_20M)
        }
        val picked = WinterFrostEventRules.pickRandomUnclaimedMission(claimedOrMaxed) ?: return null
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_BOOST_DATE, todayKey())
            .putString(KEY_BOOSTED_MISSION, picked)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return picked
    }

    @Synchronized
    fun recordRewardedAdWatch(context: Context): Int {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (curr.dailyAdsWatched >= curr.remoteAdMax || curr.isEnded()) return 0
        val reward = curr.remoteAdReward * curr.multiplierFor(WinterFrostEventRules.MISSION_WATCH_AD)
        val newTokens = curr.tokens + reward
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_DAILY_ADS, curr.dailyAdsWatched + 1)
            .putInt(KEY_TOKENS, newTokens)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return reward
    }

    @Synchronized
    fun recordLuckyAdSpin(context: Context): Int {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (curr.dailySpinsUsed >= WinterFrostEventRules.DAILY_SPIN_MAX || curr.isEnded()) return 0
        val basePrize = WinterFrostEventRules.spinRewardForRoll(Random.nextInt(100), curr.remoteSpinPrizes)
        val prize = basePrize * curr.multiplierFor(WinterFrostEventRules.MISSION_LUCKY_SPIN)
        val newTokens = curr.tokens + prize
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_DAILY_SPINS, curr.dailySpinsUsed + 1)
            .putInt(KEY_TOKENS, newTokens)
            .apply()
        _state.value = readFromPrefs(appCtx).copy(lastSpinPrize = prize)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return prize
    }

    @Synchronized
    fun claimListen3m(context: Context, dailyAudioMinutes: Int): Int {
        if (dailyAudioMinutes < 5) return 0
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (curr.dailyListen3mClaimed || curr.isEnded()) return 0
        val reward = curr.remoteListen5mReward * curr.multiplierFor(WinterFrostEventRules.MISSION_LISTEN_5M)
        val newTokens = curr.tokens + reward
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_LISTEN_3M, true)
            .putInt(KEY_TOKENS, newTokens)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return reward
    }

    @Synchronized
    fun claimListen15m(context: Context, dailyAudioMinutes: Int): Int {
        if (dailyAudioMinutes < 20) return 0
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        if (curr.dailyListen15mClaimed || curr.isEnded()) return 0
        val reward = curr.remoteListen20mReward * curr.multiplierFor(WinterFrostEventRules.MISSION_LISTEN_20M)
        val newTokens = curr.tokens + reward
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_LISTEN_15M, true)
            .putInt(KEY_TOKENS, newTokens)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return reward
    }

    @Synchronized
    fun shouldShowAppOpenPopupOncePerSession(context: Context): Boolean {
        if (hasCheckedAppOpenPopupThisSession) return false
        hasCheckedAppOpenPopupThisSession = true
        return shouldShowAppOpenPopup(context)
    }

    @Synchronized
    fun unlockItemPermanently(context: Context, itemId: String): Boolean {
        val appCtx = context.applicationContext
        val item = WinterFrostEventRules.catalog.firstOrNull { it.id == itemId } ?: return false
        val curr = readFromPrefs(appCtx)
        if (curr.isEnded()) return false
        val cost = curr.costFor(item)
        if (!WinterFrostEventRules.canExchange(curr.tokens, cost, curr.ownedItems.contains(itemId))) {
            return false
        }
        val nextOwned = curr.ownedItems + itemId
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_TOKENS, curr.tokens - cost)
            .putStringSet(KEY_OWNED, nextOwned)
            .putStringSet(KEY_OWNED_COSMETICS, nextOwned)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return true
    }

    /**
     * Grants permanent ownership of an ad-unlockable event item (e.g. Metro Train Seekbar).
     * Persists in permanent cosmetics inventory across future events, local backups, and Firebase.
     */
    @Synchronized
    fun unlockItemWithSingleAd(context: Context, itemId: String): Boolean {
        val appCtx = context.applicationContext
        val item = WinterFrostEventRules.catalog.firstOrNull { it.id == itemId } ?: return false
        if (!item.isAdUnlockOnly) return false
        val curr = readFromPrefs(appCtx)
        if (curr.isEnded()) return false
        if (curr.ownedItems.contains(itemId)) return true
        val nextOwned = curr.ownedItems + itemId
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_OWNED, nextOwned)
            .putStringSet(KEY_OWNED_COSMETICS, nextOwned)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return true
    }

    @Synchronized
    fun grant24hAdRental(context: Context, itemId: String): Long {
        val appCtx = context.applicationContext
        val expiry = System.currentTimeMillis() + WinterFrostEventRules.RENTAL_DURATION_MS
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong("$KEY_RENTAL_PREFIX$itemId", expiry)
            .apply()
        _state.value = readFromPrefs(appCtx)
        pushStateToFirebaseUserIfSignedIn(appCtx)
        return expiry
    }

    @Synchronized
    fun setSimulateEventEnded(context: Context, simulateEnded: Boolean) {
        val appCtx = context.applicationContext
        sessionSimulateEnded = simulateEnded
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_SIM_ENDED)
            .apply()
        _state.value = readFromPrefs(appCtx)
    }

    fun isUsable(context: Context, itemId: String): Boolean {
        val s = if (initialized) _state.value else ensureLoaded(context)
        return s.isItemUsable(itemId)
    }

    // =========================================================================
    // Backup / Merge / Firebase User Sync
    // =========================================================================

    fun exportToJson(context: Context): JSONObject {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val s = readFromPrefs(context.applicationContext)
        return JSONObject().apply {
            put("event_id", s.eventId)
            put("tokens", s.tokens)
            put("owned_items", JSONArray(s.ownedItems.toList()))
            put("event_start_ms", s.eventStartMs)
            put("event_end_ms", s.eventEndMs)
            put("streak_days", prefs.getInt(KEY_STREAK_DAYS, 0))
            put("last_checkin_date", prefs.getString(KEY_LAST_CHECKIN_DATE, "") ?: "")
            put("boost_date", prefs.getString(KEY_BOOST_DATE, "") ?: "")
            put("boosted_mission_id", prefs.getString(KEY_BOOSTED_MISSION, "") ?: "")
            put("grand_box_date", prefs.getString(KEY_GRAND_BOX_DATE, "") ?: "")
            val rentalsObj = JSONObject()
            s.rentalExpiries.forEach { (k, v) -> rentalsObj.put(k, v) }
            put("rental_expiries", rentalsObj)
        }
    }

    @Synchronized
    fun restoreFromJson(context: Context, obj: JSONObject) {
        val appCtx = context.applicationContext
        val curr = readFromPrefs(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ed = prefs.edit()

        val importedOwned = mutableSetOf<String>()
        obj.optJSONArray("owned_items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank()) importedOwned.add(id)
            }
        }
        // Always keep permanent cosmetics union so existing unlocks are never stripped
        val finalOwned = curr.ownedItems + importedOwned
        ed.putStringSet(KEY_OWNED, finalOwned)
        ed.putStringSet(KEY_OWNED_COSMETICS, finalOwned)

        val importedEventId = obj.optString("event_id", curr.eventId)
        if (importedEventId == curr.eventId) {
            val importedTokens = obj.optInt("tokens", curr.tokens).coerceAtLeast(0)
            ed.putInt(KEY_TOKENS, maxOf(curr.tokens, importedTokens))

            val localDate = prefs.getString(KEY_LAST_CHECKIN_DATE, "") ?: ""
            val impDate = obj.optString("last_checkin_date", "")
            val impStreak = obj.optInt("streak_days", 0).coerceIn(0, WinterFrostEventRules.STREAK_CYCLE_DAYS)
            if (impDate > localDate || (impDate.isNotBlank() && impDate == localDate && impStreak > prefs.getInt(KEY_STREAK_DAYS, 0))) {
                ed.putString(KEY_LAST_CHECKIN_DATE, impDate)
                ed.putInt(KEY_STREAK_DAYS, impStreak)
                if (impDate == todayKey()) {
                    ed.putBoolean(KEY_CHECKIN, true)
                }
            }
            val impBoostDate = obj.optString("boost_date", "")
            val localBoostDate = prefs.getString(KEY_BOOST_DATE, "") ?: ""
            if (impBoostDate > localBoostDate && impBoostDate.isNotBlank()) {
                ed.putString(KEY_BOOST_DATE, impBoostDate)
                ed.putString(KEY_BOOSTED_MISSION, obj.optString("boosted_mission_id", ""))
            }
            val impGrandDate = obj.optString("grand_box_date", "")
            val localGrandDate = prefs.getString(KEY_GRAND_BOX_DATE, "") ?: ""
            if (impGrandDate > localGrandDate && impGrandDate.isNotBlank()) {
                ed.putString(KEY_GRAND_BOX_DATE, impGrandDate)
            }
        }

        val rentalsObj = obj.optJSONObject("rental_expiries")
        rentalsObj?.keys()?.forEach { k ->
            val exp = rentalsObj.optLong(k, 0L)
            val currExp = prefs.getLong("$KEY_RENTAL_PREFIX$k", 0L)
            if (exp > currExp) ed.putLong("$KEY_RENTAL_PREFIX$k", exp)
        }
        ed.apply()
        _state.value = readFromPrefs(appCtx)
    }

    fun mergeJson(localObj: JSONObject?, cloudObj: JSONObject?): JSONObject {
        if (localObj == null && cloudObj == null) return JSONObject()
        if (localObj == null) return cloudObj!!
        if (cloudObj == null) return localObj

        val out = JSONObject()
        val localEventId = localObj.optString("event_id", WinterFrostEventRules.EVENT_ID)
        val cloudEventId = cloudObj.optString("event_id", WinterFrostEventRules.EVENT_ID)
        out.put("event_id", localEventId)

        val ownedUnion = mutableSetOf<String>()
        listOf(localObj, cloudObj).forEach { src ->
            src.optJSONArray("owned_items")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id.isNotBlank()) ownedUnion.add(id)
                }
            }
        }
        out.put("owned_items", JSONArray(ownedUnion.toList()))

        val tokens = if (localEventId == cloudEventId) {
            maxOf(localObj.optInt("tokens", 0), cloudObj.optInt("tokens", 0))
        } else {
            localObj.optInt("tokens", 0)
        }
        out.put("tokens", tokens)
        out.put("event_start_ms", minPositive(localObj.optLong("event_start_ms", 0L), cloudObj.optLong("event_start_ms", 0L)))
        out.put("event_end_ms", maxOf(localObj.optLong("event_end_ms", 0L), cloudObj.optLong("event_end_ms", 0L)))

        val sameEvent = localEventId == cloudEventId
        val localDate = localObj.optString("last_checkin_date", "")
        val cloudDate = if (sameEvent) cloudObj.optString("last_checkin_date", "") else ""
        val useCloudStreak = sameEvent && (
            cloudDate > localDate ||
                (cloudDate.isNotBlank() && cloudDate == localDate && cloudObj.optInt("streak_days", 0) > localObj.optInt("streak_days", 0))
            )
        out.put("last_checkin_date", if (useCloudStreak) cloudDate else localDate)
        out.put(
            "streak_days",
            if (useCloudStreak) cloudObj.optInt("streak_days", 0) else localObj.optInt("streak_days", 0),
        )

        val localBoostDate = localObj.optString("boost_date", "")
        val cloudBoostDate = if (localEventId == cloudEventId) cloudObj.optString("boost_date", "") else ""
        val useCloudBoost = cloudBoostDate > localBoostDate
        out.put("boost_date", if (useCloudBoost) cloudBoostDate else localBoostDate)
        out.put(
            "boosted_mission_id",
            if (useCloudBoost) cloudObj.optString("boosted_mission_id", "") else localObj.optString("boosted_mission_id", ""),
        )
        val localGrand = localObj.optString("grand_box_date", "")
        val cloudGrand = if (localEventId == cloudEventId) cloudObj.optString("grand_box_date", "") else ""
        out.put("grand_box_date", maxOf(localGrand, cloudGrand))

        val rentalsOut = JSONObject()
        listOf(cloudObj.optJSONObject("rental_expiries"), localObj.optJSONObject("rental_expiries")).forEach { rObj ->
            rObj?.keys()?.forEach { k ->
                val v = rObj.optLong(k, 0L)
                if (v > rentalsOut.optLong(k, 0L)) rentalsOut.put(k, v)
            }
        }
        out.put("rental_expiries", rentalsOut)
        return out
    }

    private fun minPositive(a: Long, b: Long): Long = when {
        a > 0L && b > 0L -> minOf(a, b)
        a > 0L -> a
        else -> b
    }

    fun pushStateToFirebaseUserIfSignedIn(context: Context) {
        val appCtx = context.applicationContext
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
        runCatching {
            val payload = exportToJson(appCtx).toString()
            FirebaseDatabase.getInstance().reference
                .child("users").child(uid).child("seasonal_event")
                .setValue(payload)
        }
    }

    fun syncUserInventoryFromFirebase(context: Context) {
        val appCtx = context.applicationContext
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
        runCatching {
            val ref = FirebaseDatabase.getInstance().reference
                .child("users").child(uid).child("seasonal_event")
            ref.get().addOnSuccessListener { snap ->
                val raw = snap.getValue(String::class.java)
                if (!raw.isNullOrBlank()) {
                    runCatching {
                        val cloudJson = JSONObject(raw)
                        val merged = mergeJson(exportToJson(appCtx), cloudJson)
                        restoreFromJson(appCtx, merged)
                        ref.setValue(exportToJson(appCtx).toString())
                    }
                } else {
                    val local = exportToJson(appCtx)
                    if ((local.optJSONArray("owned_items")?.length() ?: 0) > 0 || local.optInt("tokens", 0) > 0) {
                        ref.setValue(local.toString())
                    }
                }
            }
        }
    }
}
