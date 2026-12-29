/*
 * Lytrix Player (2026) — Batch 1 playback, display, and locale settings ported from Metrolist
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

package com.musicplayer.lytrix.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.models.YouTubeLocale
import com.musicplayer.lytrix.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class AndroidRefreshRateMode(val label: String) {
    SYSTEM("System default"),
    MAXIMUM("Maximum"),
    HZ_90("90 Hz"),
    HZ_120("120 Hz"),
    HZ_144("144 Hz"),
    HZ_165("165 Hz"),
    HZ_185("185 Hz");

    companion object {
        fun fromStored(raw: String?): AndroidRefreshRateMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

data class LocaleChoice(
    val code: String,
    val label: String,
)

data class BlockedArtistEntry(
    val id: String? = null,
    val name: String,
)

data class PlaybackAndLocaleConfig(
    val refreshRateMode: AndroidRefreshRateMode = AndroidRefreshRateMode.SYSTEM,
    val pauseOnMute: Boolean = false,
    val resumeOnBluetoothConnect: Boolean = false,
    val autoSkipNextOnError: Boolean = false,
    val preventDuplicateTracksInQueue: Boolean = false,
    val seekDurationSeconds: Int = 10,
    val contentLanguage: String = PlaybackAndLocalePreferences.SYSTEM,
    val contentCountry: String = PlaybackAndLocalePreferences.SYSTEM,
    // Batch 2 (Metrolist Content, Privacy & Playback)
    val hideRecentSearches: Boolean = false,
    val historyDurationSeconds: Int = PlaybackAndLocalePreferences.DEFAULT_HISTORY_DURATION_SECONDS,
    val blockedArtists: List<String> = emptyList(),
    val blockedArtistEntries: List<BlockedArtistEntry> = emptyList(),
    val hideExplicit: Boolean = false,
    val hideShortSongs: Boolean = false,
    val minSongDurationSeconds: Int = PlaybackAndLocalePreferences.DEFAULT_MIN_SONG_DURATION_SECONDS,
    val keepPausedOnSongChange: Boolean = false,
    val rememberShuffleAndRepeat: Boolean = true,
)

/**
 * Pure content filter matching Metrolist `BlockedContent` rules for explicit tracks,
 * short clips, and user-blocked artists (by exact artistId first, then normalized name).
 */
object ContentFilterHelper {
    fun normalizeArtist(name: String): String = name.trim().lowercase(Locale.ROOT)

    fun isArtistBlocked(
        artistText: String,
        blockedArtists: Collection<String>,
        artistId: String? = null,
        blockedEntries: Collection<BlockedArtistEntry> = emptyList(),
    ): Boolean {
        val cleanId = artistId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanId != null && blockedEntries.any { it.id != null && it.id.equals(cleanId, ignoreCase = false) }) {
            return true
        }
        if (artistText.isBlank()) return false
        val hay = normalizeArtist(artistText)
        if (blockedEntries.any { entry ->
                val needle = normalizeArtist(entry.name)
                needle.isNotEmpty() && hay.contains(needle)
            }
        ) {
            return true
        }
        return blockedArtists.any { blocked ->
            val needle = normalizeArtist(blocked)
            needle.isNotEmpty() && hay.contains(needle)
        }
    }

    fun shouldHideTrack(
        artist: String,
        explicit: Boolean,
        durationMs: Long = 0L,
        hideExplicit: Boolean = false,
        hideShortSongs: Boolean = false,
        minSongDurationSeconds: Int = 30,
        blockedArtists: Collection<String> = emptyList(),
        artistId: String? = null,
        blockedEntries: Collection<BlockedArtistEntry> = emptyList(),
    ): Boolean {
        if (hideExplicit && explicit) return true
        if (hideShortSongs && durationMs > 0L && durationMs < minSongDurationSeconds.coerceAtLeast(1) * 1000L) return true
        if (isArtistBlocked(artist, blockedArtists, artistId, blockedEntries)) return true
        return false
    }

    fun shouldHideTrack(
        artist: String,
        explicit: Boolean,
        durationMs: Long = 0L,
        config: PlaybackAndLocaleConfig,
        artistId: String? = null,
    ): Boolean = shouldHideTrack(
        artist = artist,
        explicit = explicit,
        durationMs = durationMs,
        hideExplicit = config.hideExplicit,
        hideShortSongs = config.hideShortSongs,
        minSongDurationSeconds = config.minSongDurationSeconds,
        blockedArtists = config.blockedArtists,
        artistId = artistId,
        blockedEntries = config.blockedArtistEntries,
    )
}

/**
 * Verbatim port of Metrolist `PauseOnMuteController`.
 * Tracks mute transitions and only auto-resumes if playback was paused by muting.
 */
class PauseOnMuteController {
    private var wasMuted: Boolean? = null
    private val _isPausedByMute = MutableStateFlow(false)
    val isPausedByMute: StateFlow<Boolean> = _isPausedByMute.asStateFlow()

    fun reset(muted: Boolean? = null) {
        wasMuted = muted
        cancelResume()
    }

    fun cancelResume() {
        _isPausedByMute.value = false
    }

    fun onVolumeChanged(
        muted: Boolean,
        enabled: Boolean,
        playing: Boolean,
        pause: () -> Unit,
        resume: () -> Unit,
    ) {
        val previouslyMuted = wasMuted
        wasMuted = muted
        if (!enabled || playing) cancelResume()
        if (!enabled || previouslyMuted == null || previouslyMuted == muted) return

        if (muted && playing) {
            pause()
            _isPausedByMute.value = true
        } else if (!muted && _isPausedByMute.value) {
            cancelResume()
            resume()
        }
    }
}

/**
 * Pure queue deduplication helper matching Metrolist `MusicQueue` behavior:
 * keeps the currently playing item untouched and removes any duplicate copies
 * of incoming tracks before inserting the distinct new tracks.
 */
object QueueDeduplicationHelper {
    fun songKey(song: Song): String =
        song.originalId?.takeIf { it.isNotBlank() }
            ?: song.uriString.takeIf { it.isNotBlank() }
            ?: song.id.toString()

    data class DeduplicationPlan(
        val indicesToRemove: List<Int>,
        val filteredAdditions: List<Song>,
        val adjustedCurrentIndex: Int,
    )

    fun plan(
        existing: List<Song>,
        currentIndex: Int,
        incoming: List<Song>,
    ): DeduplicationPlan {
        val distinctIncoming = incoming.distinctBy(::songKey)
        val currentKey = existing.getOrNull(currentIndex)?.let(::songKey)
        val additions = distinctIncoming.filterNot { songKey(it) == currentKey }
        val incomingKeys = additions.mapTo(mutableSetOf(), ::songKey)
        val indicesToRemove = existing.indices.filter { idx ->
            idx != currentIndex && songKey(existing[idx]) in incomingKeys
        }
        val removedBeforeCurrent = indicesToRemove.count { it < currentIndex }
        return DeduplicationPlan(
            indicesToRemove = indicesToRemove,
            filteredAdditions = additions,
            adjustedCurrentIndex = (currentIndex - removedBeforeCurrent).coerceAtLeast(-1),
        )
    }
}

object PlaybackAndLocalePreferences {
    private const val PREFS_NAME = "app_preferences"
    const val SYSTEM = "SYSTEM"

    const val KEY_REFRESH_RATE_MODE = "android_refresh_rate_mode"
    const val KEY_PAUSE_ON_MUTE = "pause_on_mute"
    const val KEY_RESUME_ON_BT_CONNECT = "resume_on_bluetooth_connect"
    const val KEY_AUTO_SKIP_ON_ERROR = "auto_skip_next_on_error"
    const val KEY_PREVENT_DUPLICATES = "prevent_duplicate_tracks_in_queue"
    const val KEY_SEEK_DURATION_SECONDS = "seek_duration_seconds"
    const val KEY_CONTENT_LANGUAGE = "content_language"
    const val KEY_CONTENT_COUNTRY = "content_country"

    // Batch 2 keys
    const val KEY_HIDE_RECENT_SEARCHES = "hide_recent_searches"
    const val KEY_HISTORY_DURATION_SECONDS = "history_duration_seconds"
    const val KEY_BLOCKED_ARTISTS_JSON = "blocked_artists_json"
    const val KEY_HIDE_EXPLICIT = "hide_explicit"
    const val KEY_HIDE_SHORT_SONGS = "hide_short_songs"
    const val KEY_MIN_SONG_DURATION_SECONDS = "min_song_duration_seconds"
    const val KEY_KEEP_PAUSED_ON_SONG_CHANGE = "keep_paused_on_song_change"
    const val KEY_REMEMBER_SHUFFLE_REPEAT = "remember_shuffle_and_repeat"
    const val KEY_SAVED_SHUFFLE_MODE = "saved_shuffle_mode_enabled"
    const val KEY_SAVED_REPEAT_MODE = "saved_repeat_mode"

    const val DEFAULT_SEEK_DURATION_SECONDS = 10
    const val DEFAULT_HISTORY_DURATION_SECONDS = 10
    const val DEFAULT_MIN_SONG_DURATION_SECONDS = 30

    private val COUNTRY_CODES = listOf(
        "DZ", "AR", "AU", "AT", "AZ", "BH", "BD", "BY", "BE", "BO", "BA", "BR", "BG",
        "KH", "CA", "CL", "CO", "CR", "HR", "CY", "CZ", "DK", "DO", "EC", "EG", "SV",
        "EE", "FI", "FR", "GE", "DE", "GH", "GR", "GT", "HN", "HK", "HU", "IS", "IN",
        "ID", "IQ", "IE", "IL", "IT", "JM", "JP", "JO", "KZ", "KE", "KR", "KW", "LA",
        "LV", "LB", "LY", "LI", "LT", "LU", "MY", "MT", "MX", "ME", "MA", "NP", "NL",
        "NZ", "NI", "NG", "MK", "NO", "OM", "PK", "PA", "PG", "PY", "PE", "PH", "PL",
        "PT", "PR", "QA", "RO", "RU", "SA", "SN", "RS", "SG", "SK", "SI", "ZA", "ES",
        "LK", "SE", "CH", "TW", "TZ", "TH", "TN", "TR", "UG", "UA", "AE", "GB", "US",
        "UY", "VE", "VN", "YE", "ZW",
    )

    private val LANGUAGE_CODES = listOf(
        "en", "bn", "hi", "ur", "ar", "es", "fr", "de", "pt", "pt-BR", "ru", "ja",
        "ko", "zh-CN", "zh-TW", "id", "ms", "th", "vi", "tr", "it", "nl", "pl", "sv",
        "no", "da", "fi", "el", "he", "fa", "pa", "ta", "te", "mr", "gu", "kn", "ml",
        "ne", "si", "uk", "cs", "ro", "hu", "sk", "hr", "sr", "bg", "ca", "fil",
    )

    val contentCountryChoices: List<LocaleChoice> by lazy {
        listOf(LocaleChoice(SYSTEM, "System default")) +
            COUNTRY_CODES
                .map { code ->
                    val name = Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code }
                    LocaleChoice(code, "$name ($code)")
                }
                .sortedBy { it.label }
    }

    val contentLanguageChoices: List<LocaleChoice> by lazy {
        listOf(LocaleChoice(SYSTEM, "System default")) +
            LANGUAGE_CODES
                .map { code ->
                    val name = Locale.forLanguageTag(code).getDisplayName(Locale.ENGLISH).ifBlank { code }
                    LocaleChoice(code, "$name ($code)")
                }
                .sortedBy { it.label }
    }

    @Volatile
    private var stateFlow: MutableStateFlow<PlaybackAndLocaleConfig>? = null
    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(context: Context): PlaybackAndLocaleConfig {
        val sp = prefs(context)
        val blockedEntries = parseBlockedArtistEntries(sp.getString(KEY_BLOCKED_ARTISTS_JSON, null))
        return PlaybackAndLocaleConfig(
            refreshRateMode = AndroidRefreshRateMode.fromStored(sp.getString(KEY_REFRESH_RATE_MODE, null)),
            pauseOnMute = sp.getBoolean(KEY_PAUSE_ON_MUTE, false),
            resumeOnBluetoothConnect = sp.getBoolean(KEY_RESUME_ON_BT_CONNECT, false),
            autoSkipNextOnError = sp.getBoolean(KEY_AUTO_SKIP_ON_ERROR, false),
            preventDuplicateTracksInQueue = sp.getBoolean(KEY_PREVENT_DUPLICATES, false),
            seekDurationSeconds = sp.getInt(KEY_SEEK_DURATION_SECONDS, DEFAULT_SEEK_DURATION_SECONDS).coerceIn(5, 30),
            contentLanguage = sp.getString(KEY_CONTENT_LANGUAGE, SYSTEM).orEmpty().ifBlank { SYSTEM },
            contentCountry = sp.getString(KEY_CONTENT_COUNTRY, SYSTEM).orEmpty().ifBlank { SYSTEM },
            hideRecentSearches = sp.getBoolean(KEY_HIDE_RECENT_SEARCHES, false),
            historyDurationSeconds = sp.getInt(KEY_HISTORY_DURATION_SECONDS, DEFAULT_HISTORY_DURATION_SECONDS).coerceIn(5, 60),
            blockedArtists = blockedEntries.map { it.name },
            blockedArtistEntries = blockedEntries,
            hideExplicit = sp.getBoolean(KEY_HIDE_EXPLICIT, false),
            hideShortSongs = sp.getBoolean(KEY_HIDE_SHORT_SONGS, false),
            minSongDurationSeconds = sp.getInt(KEY_MIN_SONG_DURATION_SECONDS, DEFAULT_MIN_SONG_DURATION_SECONDS).coerceIn(15, 180),
            keepPausedOnSongChange = sp.getBoolean(KEY_KEEP_PAUSED_ON_SONG_CHANGE, false),
            rememberShuffleAndRepeat = sp.getBoolean(KEY_REMEMBER_SHUFFLE_REPEAT, true),
        )
    }

    private fun parseBlockedArtistEntries(raw: String?): List<BlockedArtistEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i)
                    if (obj != null) {
                        val name = obj.optString("name").trim()
                        val id = obj.optString("id").trim().takeIf { it.isNotEmpty() }
                        if (name.isNotEmpty()) add(BlockedArtistEntry(id = id, name = name))
                    } else {
                        // Backwards-compatible migration from plain string entries
                        val name = arr.optString(i).trim()
                        if (name.isNotEmpty()) add(BlockedArtistEntry(id = null, name = name))
                    }
                }
            }.distinctBy { entry ->
                entry.id ?: "name:${entry.name.lowercase(Locale.ROOT)}"
            }
        }.getOrDefault(emptyList())
    }

    private fun saveBlockedArtistEntries(context: Context, entries: List<BlockedArtistEntry>) {
        val normalized = entries
            .mapNotNull { entry ->
                val cleanName = entry.name.trim()
                if (cleanName.isEmpty()) null
                else BlockedArtistEntry(id = entry.id?.trim()?.takeIf { it.isNotEmpty() }, name = cleanName)
            }
            .distinctBy { entry -> entry.id ?: "name:${entry.name.lowercase(Locale.ROOT)}" }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
        val json = JSONArray().apply {
            normalized.forEach { entry ->
                put(JSONObject().apply {
                    put("name", entry.name)
                    if (entry.id != null) put("id", entry.id)
                })
            }
        }.toString()
        prefs(context).edit().putString(KEY_BLOCKED_ARTISTS_JSON, json).apply()
        stateFlow?.value = read(context)
    }

    fun addBlockedArtist(context: Context, name: String, id: String? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val cleanId = id?.trim()?.takeIf { it.isNotEmpty() }
        val current = read(context).blockedArtistEntries.filterNot { existing ->
            (cleanId != null && existing.id == cleanId) ||
                ContentFilterHelper.normalizeArtist(existing.name) == ContentFilterHelper.normalizeArtist(clean)
        }
        saveBlockedArtistEntries(context, current + BlockedArtistEntry(id = cleanId, name = clean))
    }

    fun removeBlockedArtist(context: Context, name: String, id: String? = null) {
        val targetName = ContentFilterHelper.normalizeArtist(name)
        val cleanId = id?.trim()?.takeIf { it.isNotEmpty() }
        val current = read(context).blockedArtistEntries
        saveBlockedArtistEntries(
            context,
            current.filterNot { existing ->
                (cleanId != null && existing.id == cleanId) ||
                    ContentFilterHelper.normalizeArtist(existing.name) == targetName
            },
        )
    }

    fun clearBlockedArtists(context: Context) {
        saveBlockedArtistEntries(context, emptyList())
    }

    fun setHistoryDurationSeconds(context: Context, seconds: Int) {
        val snapped = ((seconds.coerceIn(5, 60) + 2) / 5) * 5
        prefs(context).edit().putInt(KEY_HISTORY_DURATION_SECONDS, snapped.coerceIn(5, 60)).apply()
        stateFlow?.value = read(context)
    }

    fun setMinSongDurationSeconds(context: Context, seconds: Int) {
        val snapped = ((seconds.coerceIn(15, 180) + 7) / 15) * 15
        prefs(context).edit().putInt(KEY_MIN_SONG_DURATION_SECONDS, snapped.coerceIn(15, 180)).apply()
        stateFlow?.value = read(context)
    }

    fun getSavedShuffleMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SAVED_SHUFFLE_MODE, false)

    fun setSavedShuffleMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SAVED_SHUFFLE_MODE, enabled).apply()
    }

    fun getSavedRepeatMode(context: Context): Int =
        prefs(context).getInt(KEY_SAVED_REPEAT_MODE, 0).coerceIn(0, 2)

    fun setSavedRepeatMode(context: Context, mode: Int) {
        prefs(context).edit().putInt(KEY_SAVED_REPEAT_MODE, mode.coerceIn(0, 2)).apply()
    }

    fun observe(context: Context): StateFlow<PlaybackAndLocaleConfig> {
        stateFlow?.let { return it }
        return synchronized(this) {
            stateFlow?.let { return@synchronized it }
            val appCtx = context.applicationContext
            val sp = prefs(appCtx)
            val flow = MutableStateFlow(read(appCtx))
            val l = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (
                    key == null ||
                    key == KEY_REFRESH_RATE_MODE ||
                    key == KEY_PAUSE_ON_MUTE ||
                    key == KEY_RESUME_ON_BT_CONNECT ||
                    key == KEY_AUTO_SKIP_ON_ERROR ||
                    key == KEY_PREVENT_DUPLICATES ||
                    key == KEY_SEEK_DURATION_SECONDS ||
                    key == KEY_CONTENT_LANGUAGE ||
                    key == KEY_CONTENT_COUNTRY ||
                    key == KEY_HIDE_RECENT_SEARCHES ||
                    key == KEY_HISTORY_DURATION_SECONDS ||
                    key == KEY_BLOCKED_ARTISTS_JSON ||
                    key == KEY_HIDE_EXPLICIT ||
                    key == KEY_HIDE_SHORT_SONGS ||
                    key == KEY_MIN_SONG_DURATION_SECONDS ||
                    key == KEY_KEEP_PAUSED_ON_SONG_CHANGE ||
                    key == KEY_REMEMBER_SHUFFLE_REPEAT
                ) {
                    flow.value = read(appCtx)
                }
            }
            listener = l
            sp.registerOnSharedPreferenceChangeListener(l)
            stateFlow = flow
            flow
        }.asStateFlow()
    }

    fun setRefreshRateMode(context: Context, mode: AndroidRefreshRateMode) {
        prefs(context).edit().putString(KEY_REFRESH_RATE_MODE, mode.name).apply()
        stateFlow?.value = read(context)
    }

    fun setBoolean(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
        stateFlow?.value = read(context)
    }

    fun setSeekDurationSeconds(context: Context, seconds: Int) {
        val snapped = ((seconds.coerceIn(5, 30) + 2) / 5) * 5
        prefs(context).edit().putInt(KEY_SEEK_DURATION_SECONDS, snapped.coerceIn(5, 30)).apply()
        stateFlow?.value = read(context)
    }

    fun setContentLanguage(context: Context, code: String) {
        prefs(context).edit().putString(KEY_CONTENT_LANGUAGE, code.ifBlank { SYSTEM }).apply()
        stateFlow?.value = read(context)
        applyContentLocale(context)
    }

    fun setContentCountry(context: Context, code: String) {
        prefs(context).edit().putString(KEY_CONTENT_COUNTRY, code.ifBlank { SYSTEM }).apply()
        stateFlow?.value = read(context)
        applyContentLocale(context)
    }

    fun isPreventDuplicates(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PREVENT_DUPLICATES, false)

    fun resolveContentLocale(
        contentLanguage: String,
        contentCountry: String,
        systemLocale: Locale = Locale.getDefault(),
    ): YouTubeLocale {
        val gl = contentCountry
            .takeUnless { it.isBlank() || it.equals(SYSTEM, ignoreCase = true) }
            ?: systemLocale.country.ifBlank { "US" }
        val hl = contentLanguage
            .takeUnless { it.isBlank() || it.equals(SYSTEM, ignoreCase = true) }
            ?: systemLocale.toLanguageTag().takeIf { it.isNotBlank() && it != "und" }
            ?: "en"
        return YouTubeLocale(gl = gl, hl = hl)
    }

    fun applyContentLocale(context: Context) {
        val cfg = read(context)
        YouTube.locale = resolveContentLocale(cfg.contentLanguage, cfg.contentCountry)
    }

    fun countryLabel(code: String): String =
        contentCountryChoices.firstOrNull { it.code.equals(code, ignoreCase = true) }?.label ?: code

    fun languageLabel(code: String): String =
        contentLanguageChoices.firstOrNull { it.code.equals(code, ignoreCase = true) }?.label ?: code
}
