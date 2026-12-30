package com.musicplayer.lytrix.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DiscoverSectionConfig(
    val showHomeMoodChips: Boolean = true,
    val showHomeAtmosphereCard: Boolean = true,
    val showHomeMoodTracks: Boolean = true,
    val showHomeMoodPlaylists: Boolean = true,
    val showHomeMoodPodcasts: Boolean = true,
    val showHomeMoodAudiobooks: Boolean = true,
    val showHomeJioSaavn: Boolean = true,
    val showExploreSpeedDial: Boolean = true,
    val showExploreCommunityPlaylists: Boolean = true,
    val showExploreMixes: Boolean = true,
    val showExploreYtSections: Boolean = true,
    val hiddenYtSectionKeys: Set<String> = emptySet(),
    val discoveredYtSections: List<String> = emptyList(),
) {
    fun isYtSectionVisible(title: String): Boolean {
        val key = DiscoverSectionPreferences.normalizeYtSectionKey(title)
        return key.isBlank() || key !in hiddenYtSectionKeys
    }

    fun hiddenCount(): Int = listOf(
        showHomeMoodChips,
        showHomeAtmosphereCard,
        showHomeMoodTracks,
        showHomeMoodPlaylists,
        showHomeMoodPodcasts,
        showHomeMoodAudiobooks,
        showHomeJioSaavn,
        showExploreSpeedDial,
        showExploreCommunityPlaylists,
        showExploreMixes,
        showExploreYtSections,
    ).count { !it } + hiddenYtSectionKeys.size
}

/**
 * Reactive SharedPreferences-backed visibility toggles for Home and Explore sections.
 * All sections default to visible so existing layouts remain unchanged until customized.
 */
object DiscoverSectionPreferences {
    private const val PREFS_NAME = "discover_section_prefs"

    const val KEY_HOME_MOOD_CHIPS = "show_home_mood_chips"
    const val KEY_HOME_ATMOSPHERE_CARD = "show_home_atmosphere_card"
    const val KEY_HOME_MOOD_TRACKS = "show_home_mood_tracks"
    const val KEY_HOME_MOOD_PLAYLISTS = "show_home_mood_playlists"
    const val KEY_HOME_MOOD_PODCASTS = "show_home_mood_podcasts"
    const val KEY_HOME_MOOD_AUDIOBOOKS = "show_home_mood_audiobooks"
    const val KEY_HOME_JIOSAAVN = "show_home_jiosaavn"
    const val KEY_EXPLORE_SPEED_DIAL = "show_explore_speed_dial"
    const val KEY_EXPLORE_COMMUNITY = "show_explore_community_playlists"
    const val KEY_EXPLORE_MIXES = "show_explore_mixes"
    const val KEY_EXPLORE_YT_SECTIONS = "show_explore_yt_sections"
    const val KEY_HIDDEN_YT_SECTIONS = "hidden_yt_section_keys"
    const val KEY_DISCOVERED_YT_SECTIONS = "discovered_yt_section_titles"

    fun normalizeYtSectionKey(title: String): String =
        title.trim().lowercase().replace(Regex("\\s+"), " ")

    private val _state = MutableStateFlow(DiscoverSectionConfig())
    @Volatile
    private var loaded = false

    fun observe(context: Context): StateFlow<DiscoverSectionConfig> {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    _state.value = read(context.applicationContext)
                    loaded = true
                }
            }
        }
        return _state.asStateFlow()
    }

    fun read(context: Context): DiscoverSectionConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DiscoverSectionConfig(
            showHomeMoodChips = prefs.getBoolean(KEY_HOME_MOOD_CHIPS, true),
            showHomeAtmosphereCard = prefs.getBoolean(KEY_HOME_ATMOSPHERE_CARD, true),
            showHomeMoodTracks = prefs.getBoolean(KEY_HOME_MOOD_TRACKS, true),
            showHomeMoodPlaylists = prefs.getBoolean(KEY_HOME_MOOD_PLAYLISTS, true),
            showHomeMoodPodcasts = prefs.getBoolean(KEY_HOME_MOOD_PODCASTS, true),
            showHomeMoodAudiobooks = prefs.getBoolean(KEY_HOME_MOOD_AUDIOBOOKS, true),
            showHomeJioSaavn = prefs.getBoolean(KEY_HOME_JIOSAAVN, true),
            showExploreSpeedDial = prefs.getBoolean(KEY_EXPLORE_SPEED_DIAL, true),
            showExploreCommunityPlaylists = prefs.getBoolean(KEY_EXPLORE_COMMUNITY, true),
            showExploreMixes = prefs.getBoolean(KEY_EXPLORE_MIXES, true),
            showExploreYtSections = prefs.getBoolean(KEY_EXPLORE_YT_SECTIONS, true),
            hiddenYtSectionKeys = prefs.getStringSet(KEY_HIDDEN_YT_SECTIONS, emptySet())
                ?.map { normalizeYtSectionKey(it) }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            discoveredYtSections = prefs.getString(KEY_DISCOVERED_YT_SECTIONS, "")
                .orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct(),
        )
    }

    fun setYtSectionVisible(context: Context, title: String, visible: Boolean) {
        val key = normalizeYtSectionKey(title)
        if (key.isBlank()) return
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(KEY_HIDDEN_YT_SECTIONS, emptySet()).orEmpty().toMutableSet()
        if (visible) updated.remove(key) else updated.add(key)
        prefs.edit().putStringSet(KEY_HIDDEN_YT_SECTIONS, updated).apply()
        _state.value = read(appCtx)
        loaded = true
    }

    fun rememberDiscoveredYtSections(context: Context, titles: List<String>) {
        val clean = titles.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return
        val appCtx = context.applicationContext
        val current = _state.value.discoveredYtSections
        val merged = (clean + current).distinctBy { normalizeYtSectionKey(it) }.take(40)
        if (merged == current) return
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISCOVERED_YT_SECTIONS, merged.joinToString("|"))
            .apply()
        _state.value = read(appCtx)
        loaded = true
    }

    fun setFlag(context: Context, key: String, visible: Boolean) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, visible)
            .apply()
        _state.value = read(appCtx)
        loaded = true
    }

    fun resetAll(context: Context) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        _state.value = DiscoverSectionConfig()
        loaded = true
    }
}

/**
 * Pure list reorder helper used by Speed Dial pinning.
 */
object SpeedDialReorderMath {
    fun <T> moveItem(items: List<T>, index: Int, direction: Int): List<T> {
        if (items.size < 2 || index !in items.indices || direction == 0) return items
        val target = index + direction
        if (target !in items.indices) return items
        val copy = items.toMutableList()
        val moved = copy.removeAt(index)
        copy.add(target, moved)
        return copy
    }
}
