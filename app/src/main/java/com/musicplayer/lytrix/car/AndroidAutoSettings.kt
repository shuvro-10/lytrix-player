package com.musicplayer.lytrix.car

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

const val MAX_AUTOMOTIVE_PINNED_PLAYLISTS = 10

enum class AutomotivePlaylistSource(val wireName: String) {
    AUTO("auto"),
    LOCAL("local"),
    ONLINE_SAVED("online");

    companion object {
        fun fromWireName(value: String?): AutomotivePlaylistSource? = when (value?.trim()?.lowercase()) {
            AUTO.wireName -> AUTO
            LOCAL.wireName -> LOCAL
            ONLINE_SAVED.wireName, "remote" -> ONLINE_SAVED
            else -> null
        }
    }
}

enum class AutomotiveAutoPlaylist(
    val id: String,
    val displayTitle: String,
    val subtitle: String,
) {
    LIKED("liked", "Liked local songs", "Offline favorites on this device"),
    ONLINE_LIKED("online_liked", "Liked online songs", "YouTube & JioSaavn favorites"),
    DOWNLOADED("downloaded", "Downloaded", "Offline cached downloads"),
    RECENT_HISTORY("recent_history", "Recently played", "Recent local & online tracks"),
    LOCAL_SONGS("local_songs", "Local songs", "All device audio tracks"),
    LIVE_RADIO("live_radio", "Live radio", "Favorite, recent & custom stations");

    companion object {
        fun fromId(id: String?): AutomotiveAutoPlaylist? = entries.firstOrNull { it.id == id }
    }
}

data class AutomotivePinnedPlaylist(
    val source: AutomotivePlaylistSource,
    val id: String,
) {
    val storageKey: String
        get() = "${source.wireName}:$id"

    companion object {
        fun parse(encoded: String?): AutomotivePinnedPlaylist? {
            val raw = encoded?.trim().orEmpty()
            val sep = raw.indexOf(':')
            if (sep <= 0 || sep >= raw.lastIndex) return null
            val source = AutomotivePlaylistSource.fromWireName(raw.substring(0, sep)) ?: return null
            val id = raw.substring(sep + 1).trim().takeIf { it.isNotEmpty() } ?: return null
            if (source == AutomotivePlaylistSource.AUTO && AutomotiveAutoPlaylist.fromId(id) == null) {
                return null
            }
            return AutomotivePinnedPlaylist(source = source, id = id)
        }
    }
}

sealed interface AutomotiveQuickAddTarget {
    val storageKey: String

    data class Local(val playlistId: Long) : AutomotiveQuickAddTarget {
        override val storageKey: String get() = "local:$playlistId"
    }

    data class Online(val playlistName: String) : AutomotiveQuickAddTarget {
        override val storageKey: String get() = "online:$playlistName"
    }

    companion object {
        fun parse(encoded: String?): AutomotiveQuickAddTarget? {
            val raw = encoded?.trim().orEmpty()
            if (raw.isEmpty()) return null
            val sep = raw.indexOf(':')
            if (sep <= 0 || sep >= raw.lastIndex) return null
            val kind = raw.substring(0, sep).lowercase()
            val value = raw.substring(sep + 1).trim()
            return when (kind) {
                "local" -> value.toLongOrNull()?.takeIf { it > 0L }?.let(::Local)
                "online" -> value.takeIf { it.isNotEmpty() }?.let(::Online)
                else -> null
            }
        }
    }
}

enum class AutomotivePinnedPlaylistPlaybackMode(
    val wireName: String,
    val title: String,
    val description: String,
) {
    IN_ORDER(
        wireName = "in_order",
        title = "Play in order",
        description = "Start playing pinned playlist tracks in saved order immediately",
    ),
    SHUFFLE(
        wireName = "shuffle",
        title = "Shuffle",
        description = "Shuffle and play pinned playlist immediately when tapped",
    ),
    SHOW_TRACKS(
        wireName = "show_tracks",
        title = "Show songs",
        description = "Browse inside a pinned playlist before picking a track",
    );

    companion object {
        fun fromWireName(value: String?): AutomotivePinnedPlaylistPlaybackMode =
            entries.firstOrNull { it.wireName.equals(value?.trim(), ignoreCase = true) } ?: IN_ORDER
    }
}

enum class AutomotiveSongPlaybackMode(
    val wireName: String,
    val title: String,
    val description: String,
) {
    QUEUE(
        wireName = "queue",
        title = "Play list / queue",
        description = "Queue the selected track with the other tracks in that section",
    ),
    SINGLE_SONG(
        wireName = "single_song",
        title = "Single song",
        description = "Play only the selected song without adding surrounding tracks",
    ),
    RADIO(
        wireName = "radio",
        title = "Start radio mix",
        description = "Play the selected song and generate a YouTube Music automix queue",
    );

    companion object {
        fun fromWireName(value: String?): AutomotiveSongPlaybackMode =
            entries.firstOrNull { it.wireName.equals(value?.trim(), ignoreCase = true) } ?: QUEUE
    }
}

enum class AutomotiveVoiceSearchNameConflict(
    val wireName: String,
    val title: String,
    val description: String,
) {
    PREFER_SONG(
        wireName = "prefer_song",
        title = "Prefer song match",
        description = "When song and artist names match a voice query, prefer the song",
    ),
    PREFER_ARTIST(
        wireName = "prefer_artist",
        title = "Prefer artist match",
        description = "When song and artist names match a voice query, prefer the artist",
    );

    companion object {
        fun fromWireName(value: String?): AutomotiveVoiceSearchNameConflict =
            entries.firstOrNull { it.wireName.equals(value?.trim(), ignoreCase = true) } ?: PREFER_SONG
    }
}

data class AndroidAutoConfig(
    val quickAddLocalTarget: AutomotiveQuickAddTarget.Local? = null,
    val quickAddOnlineTarget: AutomotiveQuickAddTarget.Online? = null,
    val pinnedPlaylists: List<AutomotivePinnedPlaylist> = emptyList(),
    val pinnedPlaylistPlaybackMode: AutomotivePinnedPlaylistPlaybackMode = AutomotivePinnedPlaylistPlaybackMode.IN_ORDER,
    val songPlaybackMode: AutomotiveSongPlaybackMode = AutomotiveSongPlaybackMode.QUEUE,
    val voiceSearchNameConflict: AutomotiveVoiceSearchNameConflict = AutomotiveVoiceSearchNameConflict.PREFER_SONG,
) {
    val hasAnyQuickAddTarget: Boolean
        get() = quickAddLocalTarget != null || quickAddOnlineTarget != null

    fun quickAddTargetForTrack(
        isOnlineTrack: Boolean,
        isLiveRadio: Boolean,
    ): AutomotiveQuickAddTarget? = when {
        isLiveRadio -> null
        isOnlineTrack -> quickAddOnlineTarget
        else -> quickAddLocalTarget
    }
}

object AndroidAutoSettings {
    private const val PREFS_NAME = "lytrix_android_auto_prefs"
    private const val KEY_QUICK_ADD_TARGET = "quick_add_playlist_target"
    private const val KEY_QUICK_ADD_LOCAL_TARGET = "quick_add_local_playlist_target"
    private const val KEY_QUICK_ADD_ONLINE_TARGET = "quick_add_online_playlist_target"
    private const val KEY_PINNED_PLAYLISTS = "pinned_playlists_json"
    private const val KEY_PINNED_MODE = "pinned_playlist_playback_mode"
    private const val KEY_SONG_MODE = "song_playback_mode"
    private const val KEY_VOICE_CONFLICT = "voice_search_name_conflict"

    const val ACTION_REFRESH_AUTOMOTIVE_LIBRARY =
        "com.musicplayer.lytrix.action.REFRESH_AUTOMOTIVE_LIBRARY"
    const val ACTION_QUICK_ADD_TO_PLAYLIST =
        "com.musicplayer.lytrix.action.AUTOMOTIVE_QUICK_ADD"

    private val _configFlow = MutableStateFlow(AndroidAutoConfig())
    val configFlow: StateFlow<AndroidAutoConfig> = _configFlow.asStateFlow()

    @Volatile
    private var initialized = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun normalizePinnedPlaylists(
        items: List<AutomotivePinnedPlaylist>,
    ): List<AutomotivePinnedPlaylist> =
        items
            .asSequence()
            .filter { it.id.isNotBlank() }
            .distinctBy { it.storageKey }
            .take(MAX_AUTOMOTIVE_PINNED_PLAYLISTS)
            .toList()

    fun encodePinnedPlaylists(items: List<AutomotivePinnedPlaylist>): String {
        val array = JSONArray()
        normalizePinnedPlaylists(items).forEach { entry ->
            array.put(
                JSONObject()
                    .put("source", entry.source.wireName)
                    .put("id", entry.id)
            )
        }
        return array.toString()
    }

    fun decodePinnedPlaylists(raw: String?): List<AutomotivePinnedPlaylist> {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return emptyList()
        return runCatching {
            val array = JSONArray(text)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val source = AutomotivePlaylistSource.fromWireName(obj.optString("source")) ?: continue
                    val id = obj.optString("id").trim().takeIf { it.isNotEmpty() } ?: continue
                    if (source == AutomotivePlaylistSource.AUTO && AutomotiveAutoPlaylist.fromId(id) == null) {
                        continue
                    }
                    add(AutomotivePinnedPlaylist(source, id))
                }
            }.let(::normalizePinnedPlaylists)
        }.getOrDefault(emptyList())
    }

    fun isEditableOnlinePlaylist(context: Context, playlistName: String): Boolean {
        val cleanName = playlistName.trim()
        if (cleanName.isEmpty()) return false
        val source = context.applicationContext
            .getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
            .getString(cleanName, null)
            ?.trim()
            .orEmpty()
        if (source.isEmpty()) return true
        return source.equals("Playlist", ignoreCase = true) ||
            source.equals("Custom", ignoreCase = true) ||
            source.equals("Imported", ignoreCase = true)
    }

    fun getConfig(context: Context): AndroidAutoConfig {
        val sp = prefs(context)
        val legacyQuickAdd = AutomotiveQuickAddTarget.parse(sp.getString(KEY_QUICK_ADD_TARGET, null))

        val storedLocalRaw = sp.getString(KEY_QUICK_ADD_LOCAL_TARGET, null)
        val quickAddLocal = if (storedLocalRaw != null) {
            AutomotiveQuickAddTarget.parse(storedLocalRaw) as? AutomotiveQuickAddTarget.Local
        } else {
            legacyQuickAdd as? AutomotiveQuickAddTarget.Local
        }

        val storedOnlineRaw = sp.getString(KEY_QUICK_ADD_ONLINE_TARGET, null)
        val rawOnline = if (storedOnlineRaw != null) {
            AutomotiveQuickAddTarget.parse(storedOnlineRaw) as? AutomotiveQuickAddTarget.Online
        } else {
            legacyQuickAdd as? AutomotiveQuickAddTarget.Online
        }
        val quickAddOnline = rawOnline?.takeIf { isEditableOnlinePlaylist(context, it.playlistName) }

        val cfg = AndroidAutoConfig(
            quickAddLocalTarget = quickAddLocal,
            quickAddOnlineTarget = quickAddOnline,
            pinnedPlaylists = decodePinnedPlaylists(sp.getString(KEY_PINNED_PLAYLISTS, null)),
            pinnedPlaylistPlaybackMode = AutomotivePinnedPlaylistPlaybackMode.fromWireName(
                sp.getString(KEY_PINNED_MODE, null)
            ),
            songPlaybackMode = AutomotiveSongPlaybackMode.fromWireName(
                sp.getString(KEY_SONG_MODE, null)
            ),
            voiceSearchNameConflict = AutomotiveVoiceSearchNameConflict.fromWireName(
                sp.getString(KEY_VOICE_CONFLICT, null)
            ),
        )
        initialized = true
        _configFlow.value = cfg
        return cfg
    }

    fun ensureLoaded(context: Context): AndroidAutoConfig =
        if (initialized) _configFlow.value else getConfig(context)

    fun setQuickAddLocalTarget(context: Context, target: AutomotiveQuickAddTarget.Local?) {
        prefs(context).edit()
            .putString(KEY_QUICK_ADD_LOCAL_TARGET, target?.storageKey ?: "")
            .apply()
        getConfig(context)
        notifyServiceLibraryRefresh(context)
    }

    fun setQuickAddOnlineTarget(context: Context, target: AutomotiveQuickAddTarget.Online?) {
        prefs(context).edit()
            .putString(KEY_QUICK_ADD_ONLINE_TARGET, target?.storageKey ?: "")
            .apply()
        getConfig(context)
        notifyServiceLibraryRefresh(context)
    }

    fun setQuickAddTarget(context: Context, target: AutomotiveQuickAddTarget?) {
        when (target) {
            null -> {
                prefs(context).edit()
                    .remove(KEY_QUICK_ADD_TARGET)
                    .putString(KEY_QUICK_ADD_LOCAL_TARGET, "")
                    .putString(KEY_QUICK_ADD_ONLINE_TARGET, "")
                    .apply()
                getConfig(context)
                notifyServiceLibraryRefresh(context)
            }
            is AutomotiveQuickAddTarget.Local -> setQuickAddLocalTarget(context, target)
            is AutomotiveQuickAddTarget.Online -> setQuickAddOnlineTarget(context, target)
        }
    }

    fun setPinnedPlaylists(context: Context, playlists: List<AutomotivePinnedPlaylist>) {
        val normalized = normalizePinnedPlaylists(playlists)
        prefs(context).edit()
            .putString(KEY_PINNED_PLAYLISTS, encodePinnedPlaylists(normalized))
            .apply()
        getConfig(context)
        notifyServiceLibraryRefresh(context)
    }

    fun togglePinnedPlaylist(context: Context, playlist: AutomotivePinnedPlaylist): List<AutomotivePinnedPlaylist> {
        val current = getConfig(context).pinnedPlaylists.toMutableList()
        val idx = current.indexOfFirst { it.storageKey == playlist.storageKey }
        if (idx >= 0) {
            current.removeAt(idx)
        } else if (current.size < MAX_AUTOMOTIVE_PINNED_PLAYLISTS) {
            current.add(playlist)
        }
        setPinnedPlaylists(context, current)
        return getConfig(context).pinnedPlaylists
    }

    fun setPinnedPlaylistPlaybackMode(context: Context, mode: AutomotivePinnedPlaylistPlaybackMode) {
        prefs(context).edit()
            .putString(KEY_PINNED_MODE, mode.wireName)
            .apply()
        getConfig(context)
        notifyServiceLibraryRefresh(context)
    }

    fun setSongPlaybackMode(context: Context, mode: AutomotiveSongPlaybackMode) {
        prefs(context).edit()
            .putString(KEY_SONG_MODE, mode.wireName)
            .apply()
        getConfig(context)
    }

    fun setVoiceSearchNameConflict(context: Context, mode: AutomotiveVoiceSearchNameConflict) {
        prefs(context).edit()
            .putString(KEY_VOICE_CONFLICT, mode.wireName)
            .apply()
        getConfig(context)
    }

    fun notifyServiceLibraryRefresh(context: Context) {
        runCatching {
            com.musicplayer.lytrix.service.PlaybackService.notifyAutomotiveLibraryChanged()
        }
    }
}
