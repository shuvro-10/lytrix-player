@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.screens.listentogether.replyPreviewText

import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.data.preferences.dataStore

import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.imageLoader
import com.musicplayer.lytrix.data.SongScanner
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.service.PlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Deferred
import kotlin.random.Random

// 🔥 DataStore Imports
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import com.musicplayer.lytrix.LytrixSongItem
import com.musicplayer.lytrix.RetrofitInstance
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.ServiceList
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.MusicVideoCounterpart
import com.musicplayer.lytrix.innertube.CounterpartPositionMap
import com.musicplayer.lytrix.innertube.CounterpartSegment
import com.musicplayer.lytrix.utils.InnerTubeXPlayer
import com.musicplayer.lytrix.innertube.pages.HomePage
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.utils.completed
import org.schabi.newpipe.extractor.timeago.patterns.it
import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.musicplayer.lytrix.shazam.Shazam
import com.musicplayer.lytrix.shazam.ShazamSignatureGenerator
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.musicplayer.lytrix.model.ListenRoom
import com.musicplayer.lytrix.model.RoomMember
import com.musicplayer.lytrix.model.SyncState
import com.musicplayer.lytrix.listentogether.metro.MetroManager
import com.musicplayer.lytrix.listentogether.metro.MetroRoomRole
import com.musicplayer.lytrix.listentogether.metro.PlaybackActions
import com.musicplayer.lytrix.listentogether.metro.TrackInfo
import kotlinx.coroutines.tasks.await

internal fun isLocalDeviceAudio(song: Song): Boolean =
    song.filePath !in listOf(
        "ONLINE",
        "ONLINE_LYTRIX",
        "OFFLINE",
        "ONLINE_PODCAST",
        "OFFLINE_PODCAST",
        "ONLINE_AUDIOBOOK",
        "OFFLINE_AUDIOBOOK",
        "ONLINE_RADIO",
    ) && !song.uriString.startsWith("http", ignoreCase = true)

class PlayerViewModel : ViewModel() {

    companion object {
        var activeInstance: PlayerViewModel? = null

        internal fun nextRepeatMode(currentMode: Int): Int = when (currentMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    private fun loadOnlineQueue(context: Context) {
        try {
            val jsonString = context.getSharedPreferences("playback_prefs", Context.MODE_PRIVATE)
                .getString("saved_queue", "[]") ?: "[]"
            if (jsonString.length <= 2) return
            val arr = org.json.JSONArray(jsonString)
            val list = mutableListOf<Song>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(Song(
                    id = obj.getLong("id"),
                    title = obj.getString("title"),
                    artist = obj.getString("artist"),
                    album = obj.getString("album"),
                    duration = obj.getLong("duration"),
                    uriString = obj.getString("uriString"),
                    albumArtUriString = if (obj.has("albumArtUriString")) obj.getString("albumArtUriString") else null,
                    filePath = if (obj.has("filePath")) obj.getString("filePath") else null,
                    hasLyrics = obj.optBoolean("hasLyrics", false),
                    isVideo = obj.optBoolean("isVideo", false),
                    originalId = if (obj.has("originalId")) obj.getString("originalId") else null
                ))
            }

            if (list.isNotEmpty()) {
                _currentQueueList.value = list
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveOnlineQueue(context: Context, list: List<Song>) {
        try {
            val arr = org.json.JSONArray()
            list.take(500).forEach { song ->
                val obj = org.json.JSONObject()
                obj.put("id", song.id)
                obj.put("title", song.title)
                obj.put("artist", song.artist)
                obj.put("album", song.album)
                obj.put("duration", song.duration)
                obj.put("uriString", song.uriString)
                song.albumArtUriString?.let { obj.put("albumArtUriString", it) }
                song.filePath?.let { obj.put("filePath", it) }
                obj.put("hasLyrics", song.hasLyrics)
                obj.put("isVideo", song.isVideo)
                song.originalId?.let { obj.put("originalId", it) }
                arr.put(obj)
            }

            context.getSharedPreferences("playback_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("saved_queue", arr.toString())
                .apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    internal val _songsList = MutableStateFlow<List<Song>>(emptyList())
    val songsList: StateFlow<List<Song>> = _songsList.asStateFlow()
    private val _accountPlaylists = MutableStateFlow<List<YtMusicTrack>?>(null)
    val accountPlaylists = _accountPlaylists.asStateFlow()
    private val _speedDialItems = MutableStateFlow<List<YtMusicTrack>>(emptyList())
    val speedDialItems = _speedDialItems.asStateFlow()
    private val _pinnedIds = MutableStateFlow<Set<String>>(emptySet())
    val pinnedIds = _pinnedIds.asStateFlow()
    // 🔥 হোমের মুড চিপসের জন্য আলাদা লিস্ট
    internal val _homeYtMusicSections = MutableStateFlow<List<YtMusicSection>>(emptyList())
    val homeYtMusicSections: StateFlow<List<YtMusicSection>> = _homeYtMusicSections
    // 🔥 এক্সপ্লোর ট্যাবের জন্য আলাদা লিস্ট
    internal val _exploreYtMusicSections = MutableStateFlow<List<YtMusicSection>>(emptyList())
    val exploreYtMusicSections: StateFlow<List<YtMusicSection>> = _exploreYtMusicSections
    internal val playlistLoadGeneration = java.util.concurrent.atomic.AtomicLong(0L)
    internal val _isPlaylistQueueLoading = MutableStateFlow(false)
    val isPlaylistQueueLoading: StateFlow<Boolean> = _isPlaylistQueueLoading.asStateFlow()
    private val speedDialPrefs: android.content.SharedPreferences?
        get() = (appContext ?: runCatching { com.musicplayer.lytrix.LytrixApplication.instance }.getOrNull())
            ?.getSharedPreferences("speed_dial_db", android.content.Context.MODE_PRIVATE)

    fun loadAccountPlaylists() {
        if (com.musicplayer.lytrix.innertube.YouTube.cookie == null) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val response = com.musicplayer.lytrix.innertube.YouTube.library("FEmusic_liked_playlists").getOrNull()
            if (response != null) {
                val list = mutableListOf<YtMusicTrack>()
                list.addAll(response.items.mapNotNull { it.toYtMusicTrack() })
                _accountPlaylists.value = list
            }
        }
    }

    fun loadSpeedDial() {
        // Meld-style: pinned + keepListening (history) + quickPicks + home sections combined
        val pinnedJson = speedDialPrefs?.getString("speed_dial_list", "[]") ?: "[]"
        try {
            // 1. Load pinned (user explicitly pinned items)
            val pinnedJsonArray = org.json.JSONArray(pinnedJson)
            val pinned = mutableListOf<YtMusicTrack>()
            for (i in 0 until pinnedJsonArray.length()) {
                val obj = pinnedJsonArray.getJSONObject(i)
                pinned.add(YtMusicTrack(
                    id = obj.optString("id", ""),
                    title = obj.optString("title", ""),
                    artist = obj.optString("artist", ""),
                    thumbnailUrl = obj.optString("thumbnailUrl", ""),
                    playCount = obj.optString("playCount", "")
                ))
            }

            _pinnedIds.value = pinned.map { it.id }.toSet()
            // 2. Load keepListening (recent history) from yt_history_db (filter out Shows/Audiobooks/Podcasts)
            val resolvedCtx = appContext ?: runCatching { com.musicplayer.lytrix.LytrixApplication.instance }.getOrNull()
            val historyPrefs = resolvedCtx?.getSharedPreferences("yt_history_db", android.content.Context.MODE_PRIVATE)
            val historyJson = historyPrefs?.getString("history_list", "[]") ?: "[]"
            val historyArray = org.json.JSONArray(historyJson)
            val keepListening = mutableListOf<YtMusicTrack>()
            var historyChanged = false
            for (i in 0 until historyArray.length()) {
                val obj = historyArray.getJSONObject(i)
                val id = obj.optString("id", "")
                val title = obj.optString("title", "")
                val artist = obj.optString("artist", "")
                val isShow = id.startsWith("pod_") || id.startsWith("ab_") ||
                    id.startsWith("spotify_") ||
                    title.contains("audiobook", ignoreCase = true) ||
                    title.contains("podcast", ignoreCase = true) ||
                    artist.contains("audiobook", ignoreCase = true) ||
                    artist.contains("podcast", ignoreCase = true) ||
                    artist.contains("Peaks Audiobooks", ignoreCase = true)
                if (isShow) {
                    historyChanged = true
                    continue
                }
                keepListening.add(YtMusicTrack(
                    id = id,
                    title = title,
                    artist = artist,
                    thumbnailUrl = obj.optString("thumbnailUrl", "")
                ))
            }
            if (historyChanged && historyPrefs != null) {
                val newArr = org.json.JSONArray()
                keepListening.forEach { t ->
                    newArr.put(org.json.JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("artist", t.artist)
                        put("thumbnailUrl", t.thumbnailUrl)
                    })
                }
                historyPrefs.edit().putString("history_list", newArr.toString()).apply()
            }

            // 3. Quick picks = shuffled history
            val quickPicks = keepListening.shuffled().take(10)
            // 4. Home sections (from both explore and home) - Filter out Shows/Audiobooks/Podcasts
            val homeSections = (_exploreYtMusicSections.value + _homeYtMusicSections.value).flatMap { it.tracks }
                .filterNot {
                    it.id.startsWith("pod_") || it.id.startsWith("ab_") ||
                    it.title.contains("audiobook", ignoreCase = true) ||
                    it.title.contains("podcast", ignoreCase = true) ||
                    it.artist.contains("audiobook", ignoreCase = true) ||
                    it.artist.contains("podcast", ignoreCase = true) ||
                    it.artist.contains("Peaks Audiobooks", ignoreCase = true)
                }
                .take(60)
            val cleanPinned = pinned.filterNot {
                it.id.startsWith("pod_") || it.id.startsWith("ab_") ||
                it.title.contains("audiobook", ignoreCase = true) ||
                it.title.contains("podcast", ignoreCase = true) ||
                it.artist.contains("audiobook", ignoreCase = true) ||
                it.artist.contains("podcast", ignoreCase = true) ||
                it.artist.contains("Peaks Audiobooks", ignoreCase = true)
            }
            // Combine exactly like Meld's buildSpeedDialItems
            val combined = (cleanPinned + keepListening + quickPicks + homeSections)
                .distinctBy { it.id }
                .filter { it.id.isNotBlank() && it.thumbnailUrl.isNotBlank() && !_notInterestedSongIds.value.contains(it.id) }
                .take(27)
            _speedDialItems.value = combined
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Pin/unpin a track permanently to speed dial (saved to SharedPreferences)

    fun toggleSpeedDial(track: YtMusicTrack) {
        val pinnedJson = speedDialPrefs?.getString("speed_dial_list", "[]") ?: "[]"
        try {
            val pinnedArray = org.json.JSONArray(pinnedJson)
            val pinned = mutableListOf<YtMusicTrack>()
            for (i in 0 until pinnedArray.length()) {
                val obj = pinnedArray.getJSONObject(i)
                pinned.add(YtMusicTrack(
                    id = obj.optString("id", ""),
                    title = obj.optString("title", ""),
                    artist = obj.optString("artist", ""),
                    thumbnailUrl = obj.optString("thumbnailUrl", ""),
                    playCount = obj.optString("playCount", "")
                ))
            }

            val idx = pinned.indexOfFirst { it.id == track.id }
            if (idx >= 0) pinned.removeAt(idx) else pinned.add(0, track)
            saveSpeedDial(pinned)
            _pinnedIds.value = pinned.map { it.id }.toSet()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        loadSpeedDial()
    }

    fun getPinnedSpeedDialTracks(): List<YtMusicTrack> {
        val pinnedJson = speedDialPrefs?.getString("speed_dial_list", "[]") ?: "[]"
        return runCatching {
            val arr = org.json.JSONArray(pinnedJson)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                YtMusicTrack(
                    id = obj.optString("id", ""),
                    title = obj.optString("title", ""),
                    artist = obj.optString("artist", ""),
                    thumbnailUrl = obj.optString("thumbnailUrl", ""),
                    playCount = obj.optString("playCount", ""),
                )
            }.filter { it.id.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun movePinnedSpeedDialTrack(trackId: String, direction: Int) {
        val current = getPinnedSpeedDialTracks()
        val idx = current.indexOfFirst { it.id == trackId }
        if (idx < 0) return
        val reordered = com.musicplayer.lytrix.data.preferences.SpeedDialReorderMath.moveItem(current, idx, direction)
        if (reordered == current) return
        saveSpeedDial(reordered)
        _pinnedIds.value = reordered.map { it.id }.toSet()
        loadSpeedDial()
    }

    private fun saveSpeedDial(list: List<YtMusicTrack>) {
        val jsonArray = org.json.JSONArray()
        list.forEach { track ->
            val obj = org.json.JSONObject()
            obj.put("id", track.id)
            obj.put("title", track.title)
            obj.put("artist", track.artist)
            obj.put("thumbnailUrl", track.thumbnailUrl)
            obj.put("playCount", track.playCount)
            jsonArray.put(obj)
        }

        speedDialPrefs?.edit()?.putString("speed_dial_list", jsonArray.toString())?.apply()
    }

    data class NotInterestedSong(
        val id: String,
        val title: String,
        val artist: String,
        val thumbnailUrl: String,
        val timestamp: Long = System.currentTimeMillis()
    )

    data class UndoSnackbarEvent(
        val message: String = "Song removed from recommendations",
        val songId: String
    )
    private val _snackbarEvent = kotlinx.coroutines.flow.MutableSharedFlow<UndoSnackbarEvent>(extraBufferCapacity = 1)
    val snackbarEvent: SharedFlow<UndoSnackbarEvent> = _snackbarEvent.asSharedFlow()

    fun triggerUndoSnackbar(songId: String, message: String = "Song removed from recommendations") {
        _snackbarEvent.tryEmit(UndoSnackbarEvent(message, songId))
    }

    private val notInterestedPrefs: android.content.SharedPreferences?
        get() = (appContext ?: runCatching { com.musicplayer.lytrix.LytrixApplication.instance }.getOrNull())
            ?.getSharedPreferences("not_interested_prefs", android.content.Context.MODE_PRIVATE)
    internal val _notInterestedSongIds = kotlinx.coroutines.flow.MutableStateFlow<Set<String>>(emptySet())
    val notInterestedSongIds: kotlinx.coroutines.flow.StateFlow<Set<String>> = _notInterestedSongIds.asStateFlow()
    private val _notInterestedSongs = kotlinx.coroutines.flow.MutableStateFlow<List<NotInterestedSong>>(emptyList())
    val notInterestedSongs: kotlinx.coroutines.flow.StateFlow<List<NotInterestedSong>> = _notInterestedSongs.asStateFlow()

    data class RemovedSectionPosition(
        val sectionTitle: String,
        val sectionIndex: Int,
        val trackIndex: Int,
        val isHome: Boolean
    )

    data class RemovedFeaturedCardPosition(
        val cardId: String,
        val trackIndex: Int
    )
    internal data class RemovedTrackHistory(
        val track: YtMusicTrack,
        val positions: List<RemovedSectionPosition>,
        val featuredCardPositions: List<RemovedFeaturedCardPosition> = emptyList(),
        val speedDialIndex: Int,
        val playlistTrackIndex: Int
    )
    private var lastRemovedHistory: RemovedTrackHistory? = null

    fun loadNotInterestedSongs() {
        val prefs = notInterestedPrefs ?: return
        try {
            val ids = prefs.getStringSet("not_interested_ids", emptySet()) ?: emptySet()
            _notInterestedSongIds.value = ids
            val list = ids.mapNotNull { id ->
                val json = prefs.getString("song_meta_$id", null) ?: return@mapNotNull null
                try {
                    val obj = org.json.JSONObject(json)
                    NotInterestedSong(
                        id = obj.optString("id", id),
                        title = obj.optString("title", ""),
                        artist = obj.optString("artist", ""),
                        thumbnailUrl = obj.optString("thumbnailUrl", ""),
                        timestamp = obj.optLong("timestamp", 0L)
                    )
                } catch (e: Exception) {
                    null
                }

            }.sortedByDescending { it.timestamp }
            _notInterestedSongs.value = list
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun markSongNotInterested(id: String, title: String, artist: String, thumbnailUrl: String, itemType: String = "") {
        val prefs = notInterestedPrefs ?: return
        try {
            val currentIds = prefs.getStringSet("not_interested_ids", emptySet()) ?: emptySet()
            val newIds = HashSet(currentIds).apply { add(id) }
            val obj = org.json.JSONObject().apply {
                put("id", id)
                put("title", title)
                put("artist", artist)
                put("thumbnailUrl", thumbnailUrl)
                put("timestamp", System.currentTimeMillis())
            }

            prefs.edit()
                .putStringSet("not_interested_ids", newIds)
                .putString("song_meta_$id", obj.toString())
                .apply()
            _notInterestedSongIds.value = newIds
            val currentList = _notInterestedSongs.value.toMutableList()
            currentList.removeAll { it.id == id }
            currentList.add(0, NotInterestedSong(id, title, artist, thumbnailUrl, System.currentTimeMillis()))
            _notInterestedSongs.value = currentList
            // Capture removal position in ALL matching sections so Undo restores everywhere
            val removedTrack = YtMusicTrack(id = id, title = title, artist = artist, thumbnailUrl = thumbnailUrl, itemType = itemType)
            val positions = mutableListOf<RemovedSectionPosition>()
            // 1. Check in Explore feed (all sections that contain this track)
            val currentExplore = _exploreYtMusicSections.value
            for (sIdx in currentExplore.indices) {
                val sec = currentExplore[sIdx]
                val tIdx = sec.tracks.indexOfFirst { it.id == id }
                if (tIdx != -1) {
                    positions.add(RemovedSectionPosition(sec.title, sIdx, tIdx, isHome = false))
                }
            }

            // 2. Check in Home feed (all sections that contain this track)
            val currentHome = _homeYtMusicSections.value
            for (sIdx in currentHome.indices) {
                val sec = currentHome[sIdx]
                val tIdx = sec.tracks.indexOfFirst { it.id == id }
                if (tIdx != -1) {
                    positions.add(RemovedSectionPosition(sec.title, sIdx, tIdx, isHome = true))
                }
            }

            // 3. Check in Community Featured Cards (previewSongs of each playlist card)
            val featuredPositions = mutableListOf<RemovedFeaturedCardPosition>()
            for (card in _featuredCards.value) {
                val tIdx = card.previewSongs.indexOfFirst { it.id == id }
                if (tIdx != -1) {
                    featuredPositions.add(RemovedFeaturedCardPosition(card.id, tIdx))
                }
            }

            val speedDialIdx = _speedDialItems.value.indexOfFirst { it.id == id }
            val playlistIdx = _ytPlaylistDetails.value?.indexOfFirst { it.id == id } ?: -1
            lastRemovedHistory = RemovedTrackHistory(
                track = removedTrack,
                positions = positions,
                featuredCardPositions = featuredPositions,
                speedDialIndex = speedDialIdx,
                playlistTrackIndex = playlistIdx
            )
            // Instant UI removal from active feeds, community cards, and playlist view
            _exploreYtMusicSections.value = _exploreYtMusicSections.value.map { section ->
                section.copy(tracks = section.tracks.filterNot { it.id == id })
            }.filter { it.tracks.isNotEmpty() }
            _homeYtMusicSections.value = _homeYtMusicSections.value.map { section ->
                section.copy(tracks = section.tracks.filterNot { it.id == id })
            }.filter { it.tracks.isNotEmpty() }
            _speedDialItems.value = _speedDialItems.value.filterNot { it.id == id }
            _featuredCards.value = _featuredCards.value.map { card ->
                card.copy(previewSongs = card.previewSongs.filterNot { it.id == id })
            }

            _ytPlaylistDetails.value = _ytPlaylistDetails.value?.filterNot { it.id == id }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun markSongNotInterested(track: YtMusicTrack) {
        markSongNotInterested(track.id, track.title, track.artist, track.thumbnailUrl ?: "", track.itemType)
    }

    fun undoNotInterested(songId: String) {
        val prefs = notInterestedPrefs ?: return
        try {
            val currentIds = prefs.getStringSet("not_interested_ids", emptySet()) ?: emptySet()
            val newIds = HashSet(currentIds).apply { remove(songId) }
            prefs.edit()
                .putStringSet("not_interested_ids", newIds)
                .remove("song_meta_$songId")
                .apply()
            _notInterestedSongIds.value = newIds
            _notInterestedSongs.value = _notInterestedSongs.value.filterNot { it.id == songId }
            // Restore back into active feeds at previous position
            val history = lastRemovedHistory
            if (history != null && history.track.id == songId) {
                val restoreTrack = history.track
                // Restore back into ALL sections where it was removed from
                for (pos in history.positions) {
                    if (!pos.isHome) {
                        val currentExplore = _exploreYtMusicSections.value.toMutableList()
                        var targetIdx = -1
                        if (pos.sectionIndex in currentExplore.indices &&
                            currentExplore[pos.sectionIndex].title.equals(pos.sectionTitle, ignoreCase = true)) {
                            targetIdx = pos.sectionIndex
                        } else {
                            targetIdx = currentExplore.indexOfFirst { it.title.equals(pos.sectionTitle, ignoreCase = true) }
                        }

                        if (targetIdx != -1) {
                            val targetSec = currentExplore[targetIdx]
                            val updatedTracks = targetSec.tracks.toMutableList()
                            val insertIdx = pos.trackIndex.coerceIn(0, updatedTracks.size)
                            updatedTracks.add(insertIdx, restoreTrack)
                            currentExplore[targetIdx] = targetSec.copy(tracks = updatedTracks)
                            _exploreYtMusicSections.value = currentExplore
                        }

                    } else {
                        val currentHome = _homeYtMusicSections.value.toMutableList()
                        var targetIdx = -1
                        if (pos.sectionIndex in currentHome.indices &&
                            currentHome[pos.sectionIndex].title.equals(pos.sectionTitle, ignoreCase = true)) {
                            targetIdx = pos.sectionIndex
                        } else {
                            targetIdx = currentHome.indexOfFirst { it.title.equals(pos.sectionTitle, ignoreCase = true) }
                        }

                        if (targetIdx != -1) {
                            val targetSec = currentHome[targetIdx]
                            val updatedTracks = targetSec.tracks.toMutableList()
                            val insertIdx = pos.trackIndex.coerceIn(0, updatedTracks.size)
                            updatedTracks.add(insertIdx, restoreTrack)
                            currentHome[targetIdx] = targetSec.copy(tracks = updatedTracks)
                            _homeYtMusicSections.value = currentHome
                        }
                    }
                }

                // Restore into Community Featured Playlist Cards
                for (fPos in history.featuredCardPositions) {
                    val currentCards = _featuredCards.value.toMutableList()
                    val cardIdx = currentCards.indexOfFirst { it.id == fPos.cardId }
                    if (cardIdx != -1) {
                        val targetCard = currentCards[cardIdx]
                        val updatedSongs = targetCard.previewSongs.toMutableList()
                        val insertIdx = fPos.trackIndex.coerceIn(0, updatedSongs.size)
                        updatedSongs.add(insertIdx, restoreTrack)
                        currentCards[cardIdx] = targetCard.copy(previewSongs = updatedSongs)
                        _featuredCards.value = currentCards
                    }
                }

                // Restore into Speed Dial
                if (history.speedDialIndex >= 0) {
                    val currentSd = _speedDialItems.value.toMutableList()
                    val insertIdx = history.speedDialIndex.coerceIn(0, currentSd.size)
                    currentSd.add(insertIdx, restoreTrack)
                    _speedDialItems.value = currentSd
                }

                // Restore into Playlist Details view
                if (history.playlistTrackIndex >= 0 && _ytPlaylistDetails.value != null) {
                    val currentPl = _ytPlaylistDetails.value!!.toMutableList()
                    val insertIdx = history.playlistTrackIndex.coerceIn(0, currentPl.size)
                    currentPl.add(insertIdx, restoreTrack)
                    _ytPlaylistDetails.value = currentPl
                }

                lastRemovedHistory = null
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun clearAllNotInterested() {
        try {
            notInterestedPrefs?.edit()?.clear()?.apply()
            _notInterestedSongIds.value = emptySet()
            _notInterestedSongs.value = emptyList()
            lastRemovedHistory = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun refreshExploreYtMusic(onComplete: () -> Unit = {}) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                loadArchiveToonData(chip = null)
                kotlinx.coroutines.delay(800)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onComplete()
                }
            }
        }
    }

    @Volatile private var isLocalRefreshing = false

    fun refreshLocalSongs(context: Context, onComplete: () -> Unit = {}) {
        if (isLocalRefreshing) {
            onComplete()
            return
        }
        isLocalRefreshing = true
        val targetContext = context.applicationContext
        appContext = targetContext
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // মিডিয়াস্টোরের ইনডেক্সিং নিশ্চিত করতে ছোট বিলম্ব
                kotlinx.coroutines.delay(350)
                val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(targetContext)
                val whitelistEntities = db.whitelistSongDao().getAllWhitelistSongs()
                val whitelistIds = whitelistEntities.map { it.songId }
                val scanner = SongScanner(targetContext)
                val scanned = scanner.scanSongs(whitelistIds)
                val prefs = targetContext.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
                val updatedSongs = scanned.map { song ->
                    val customArt = try {
                        prefs.getString(song.id.toString(), null)
                    } catch (e: Exception) {
                        null
                    }

                    if (customArt != null) {
                        song.copy(albumArtUriString = customArt)
                    } else {
                        song
                    }
                }

                _songsList.value = updatedSongs
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    initMediaController(targetContext)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLocalRefreshing = false
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    onComplete()
                }
            }
        }
    }

    init {
        activeInstance = this
        loadSpeedDial()
        loadAccountPlaylists()
        loadNotInterestedSongs()
    }

    // 🔥 visitorData ইনিশিয়ালাইজ করার ফাংশন।
    // লগিন থাকলে (cookie সেট আছে) authState-কে ছোঁয়া হয় না।
    // লগিন না থাকলে anonymous visitorData ফেচ করে সেট করা হয়।
    private var visitorDataReady = false

    suspend fun initVisitorData(context: Context) {
        if (visitorDataReady) return
        // যদি ইউজার আগে থেকেই লগিন করা থাকে তাহলে authState-এ cookie আছে।
        // সেক্ষেত্রে নতুন anonymous visitorData আনলে লগিন সেশন নষ্ট হয়ে যাবে।
        // তাই লগিন থাকলে এই ফাংশন কিছুই করবে না।
        val existingCookie = com.musicplayer.lytrix.innertube.YouTube.authState.cookie
        if (!existingCookie.isNullOrBlank() && existingCookie.contains("SAPISID")) {
            visitorDataReady = true
            return
        }

        val prefs = context.getSharedPreferences("innertube_session", Context.MODE_PRIVATE)
        var cached = prefs.getString("visitor_data", null)?.takeIf { it.isNotBlank() && it != "null" }
        if (cached == null) {
            cached = withContext(Dispatchers.IO) {
                com.musicplayer.lytrix.innertube.YouTube.visitorData().getOrNull()
            }

            if (cached != null) {
                prefs.edit().putString("visitor_data", cached).apply()
            }
        }

        // শুধু visitorData আপডেট করা হচ্ছে, বাকি authState অপরিবর্তিত থাকছে
        if (!cached.isNullOrBlank()) {
            com.musicplayer.lytrix.innertube.YouTube.authState =
                com.musicplayer.lytrix.innertube.YouTube.authState.copy(visitorData = cached)
        }

        visitorDataReady = true
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _hiddenSongIds = MutableStateFlow<List<Long>>(emptyList())
    val hiddenSongIds: StateFlow<List<Long>> = _hiddenSongIds.asStateFlow()
    private var lastCountedSongId: Long? = null
    internal var lastOnlineHistoryRowId: Long? = null
    internal var lastOnlineHistorySongId: String? = null

    enum class SortOption { NEWEST, MOST_PLAYED, A_TO_Z, ARTIST, LONGEST_DURATION }
    private val _sortOption = MutableStateFlow(SortOption.NEWEST)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
        viewModelScope.launch {
            delay(100)
            val currentList = filteredSongs.value
            val controller = mediaController ?: return@launch
            val currentMediaId = controller.currentMediaItem?.mediaId ?: return@launch
            val isPlaying = controller.isPlaying
            val pos = controller.currentPosition
            val mediaItems = currentList.map { s -> buildSongMediaItem(s) }

            val newIndex = currentList.indexOfFirst { it.id.toString() == currentMediaId }
            if (newIndex >= 0) {
                controller.setMediaItems(mediaItems, newIndex, pos)
                controller.prepare()
                if (isPlaying) controller.play() else controller.pause()
            } else {
                controller.setMediaItems(mediaItems)
                controller.prepare()
            }
        }
    }

    internal val _mostPlayedSongIdsForSort = MutableStateFlow<List<Long>>(emptyList())
    val filteredSongs: StateFlow<List<Song>> = combine(
        _songsList,
        _searchQuery,
        _sortOption,
        _mostPlayedSongIdsForSort,
        _hiddenSongIds
    ) { songs, query, sortOpt, mostPlayed, hiddenIds ->
        val visibleSongs = songs.filter { !hiddenIds.contains(it.id) }
        val filtered = if (query.isBlank()) {
            visibleSongs
        } else {
            visibleSongs.filter { song ->
                song.title.contains(query, ignoreCase = true) ||
                        song.artist.contains(query, ignoreCase = true) ||
                        song.album.contains(query, ignoreCase = true)
            }
        }

        when (sortOpt) {
            SortOption.NEWEST -> filtered.sortedByDescending { it.id }
            SortOption.MOST_PLAYED -> filtered.sortedByDescending {
                if (mostPlayed.contains(it.id)) (mostPlayed.size - mostPlayed.indexOf(
                    it.id
                )) else -1
            }

            SortOption.A_TO_Z -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.trim() })
            SortOption.ARTIST -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
            SortOption.LONGEST_DURATION -> filtered.sortedByDescending { it.duration }
        }

    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val groupedAlbums: StateFlow<List<Pair<String, List<Song>>>> =
        combine(_songsList, _hiddenSongIds, _searchQuery) { songs, hiddenIds, query ->
            val hiddenSet = hiddenIds.toHashSet()
            songs.filter { !hiddenSet.contains(it.id) }
                .groupBy { com.musicplayer.lytrix.utils.MediaFileOps.normalizeAlbumName(it.album) }
                .entries.filter {
                    query.isBlank() ||
                        it.key.contains(query, ignoreCase = true) ||
                        it.value.any { s ->
                            s.title.contains(query, ignoreCase = true) ||
                                s.artist.contains(query, ignoreCase = true)
                        }
                }
                .map { it.key to it.value }
                .sortedWith(
                    compareBy<Pair<String, List<Song>>> { it.first == "Unknown Album" }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.first }
                )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val groupedArtists: StateFlow<List<Pair<String, List<Song>>>> =
        combine(_songsList, _hiddenSongIds, _searchQuery) { songs, hiddenIds, query ->
            val hiddenSet = hiddenIds.toHashSet()
            songs.filter { !hiddenSet.contains(it.id) }
                .groupBy { com.musicplayer.lytrix.utils.MediaFileOps.normalizeArtistName(it.artist) }
                .entries.filter {
                    query.isBlank() ||
                        it.key.contains(query, ignoreCase = true) ||
                        it.value.any { s ->
                            s.title.contains(query, ignoreCase = true) ||
                                s.album.contains(query, ignoreCase = true)
                        }
                }
                .map { it.key to it.value }
                .sortedWith(
                    compareBy<Pair<String, List<Song>>> { it.first == "Unknown Artist" }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.first }
                )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val groupedFolders: StateFlow<List<Pair<String, List<Song>>>> =
        combine(_songsList, _hiddenSongIds, _searchQuery) { songs, hiddenIds, query ->
            val hiddenSet = hiddenIds.toHashSet()
            songs.filter { !hiddenSet.contains(it.id) }
                .groupBy { song ->
                    com.musicplayer.lytrix.utils.MediaFileOps.normalizeFolderName(song.filePath)
                }
                .entries.filter {
                    query.isBlank() ||
                        it.key.contains(query, ignoreCase = true) ||
                        it.value.any { s -> s.title.contains(query, ignoreCase = true) }
                }
                .map { it.key to it.value }
                .sortedWith(
                    compareBy<Pair<String, List<Song>>> { it.first == "Unknown Folder" }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.first }
                )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    internal val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    internal val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    internal val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()
    internal val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()
    internal val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()
    internal val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()
    internal val _shuffleModeEnabled = MutableStateFlow(false)
    val shuffleModeEnabled: StateFlow<Boolean> = _shuffleModeEnabled.asStateFlow()
    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()
    private val _audioQualityLabel = MutableStateFlow<String?>(null)
    val audioQualityLabel: StateFlow<String?> = _audioQualityLabel.asStateFlow()
    private val _currentLyrics = MutableStateFlow<String?>(null)
    val currentLyrics: StateFlow<String?> = _currentLyrics.asStateFlow()
    // লিরিক্স প্রোভাইডারের ইনডেক্স ধরে রাখার জন্য
    private val _currentLyricsProviderIndex = MutableStateFlow(-1)
    val currentLyricsProviderIndex: StateFlow<Int> = _currentLyricsProviderIndex.asStateFlow()
    private val _currentLyricsProviderName = MutableStateFlow<String?>(null)
    val currentLyricsProviderName: StateFlow<String?> = _currentLyricsProviderName.asStateFlow()
    private val _favoriteSongIds = MutableStateFlow<List<Long>>(emptyList())
    val favoriteSongIds: StateFlow<List<Long>> = _favoriteSongIds.asStateFlow()
    private val _onlineLikedIds = MutableStateFlow<Set<String>>(emptySet())
    val onlineLikedIds: StateFlow<Set<String>> = _onlineLikedIds.asStateFlow()
    private var onlineLikedPrefsListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null
    private val _paletteAccentColor = MutableStateFlow(Color(0xFF80DEEA))
    val paletteAccentColor: StateFlow<Color> = _paletteAccentColor.asStateFlow()
    private val _playerTheme = MutableStateFlow("Solid Default")
    val playerTheme: StateFlow<String> = _playerTheme.asStateFlow()
    internal var mediaController: MediaController? = null
    private var controllerFuture: com.google.common.util.concurrent.ListenableFuture<MediaController>? =
        null
    private var progressJob: Job? = null
    private var isScanning = false
    private var isDbInitialized = false
    internal var appContext: Context? = null
    // 🔥 মিউজিক ভিডিও (VidMate / SnapTube) নোটিফিকেশন আর্ট নিশ্চিত করার ফাংশন

    private fun ensureVideoArtwork(song: Song): android.net.Uri? {
        if (!song.isVideo) return null
        val context = appContext ?: return null
        val safeName = song.title.replace(Regex("[^a-zA-Z0-9 ]"), "_").take(50).trim()
        val thumbFile = java.io.File(context.cacheDir, "vthumb_${song.id}_$safeName.jpg")
        if (thumbFile.exists() && thumbFile.length() > 0) {
            return toShareableFileUri(context, thumbFile)
        }

        val libCache = java.io.File(context.cacheDir, "lytrix_lib_${song.uriString.hashCode()}.jpg")
        if (libCache.exists() && libCache.length() > 0) {
            return toShareableFileUri(context, libCache)
        }

        val vidCache = java.io.File(context.cacheDir, "lytrix_vid_${song.uriString.hashCode()}.jpg")
        if (vidCache.exists() && vidCache.length() > 0) {
            return toShareableFileUri(context, vidCache)
        }

        val retriever = android.media.MediaMetadataRetriever()
        try {
            if (song.filePath != null && java.io.File(song.filePath).exists()) {
                retriever.setDataSource(song.filePath)
            } else {
                retriever.setDataSource(context, android.net.Uri.parse(song.uriString))
            }

            // VidMate/SnapTube আসল ইউটিউব কভার ছবি
            val pic = retriever.embeddedPicture
            val bmp = if (pic != null) {
                android.graphics.BitmapFactory.decodeByteArray(pic, 0, pic.size)
            } else {
                retriever.getFrameAtTime(1000000)
            }

            if (bmp != null) {
                val maxDim = maxOf(bmp.width, bmp.height)
                val scaledBmp = if (maxDim > 512) {
                    val ratio = 512f / maxDim.toFloat()
                    android.graphics.Bitmap.createScaledBitmap(
                        bmp,
                        (bmp.width * ratio).toInt().coerceAtLeast(1),
                        (bmp.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    bmp
                }
                java.io.FileOutputStream(thumbFile).use { out ->
                    scaledBmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
                }
                if (scaledBmp !== bmp) {
                    scaledBmp.recycle()
                }
                bmp.recycle()

                return toShareableFileUri(context, thumbFile)
            }

        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            runCatching { retriever.release() }
        }

        return null
    }

    // 🔥 অফলাইন গান, কাস্টম কভার আর্ট এবং VidMate/SnapTube গানের নোটিফিকেশন আর্ট

    private fun resolveExistingLocalArtworkFile(context: Context, song: Song): java.io.File? {
        val customArt = song.albumArtUriString
        if (customArt?.startsWith("file://") == true) {
            val f = com.musicplayer.lytrix.playback.DownloadFileHelper.localFileFromUriString(customArt)
            if (f != null && f.exists() && f.length() > 0L) return f
        }
        val siblingCover = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveSiblingCoverFile(song.uriString)
        if (siblingCover != null) return siblingCover
        if (song.filePath == "OFFLINE" || !song.originalId.isNullOrBlank()) {
            val coverFile = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveCoverFile(
                context,
                song.originalId ?: song.id.toString(),
                song.title
            )
            if (coverFile != null && coverFile.exists() && coverFile.length() > 0L) return coverFile
        }
        val hash = song.uriString.hashCode()
        if (song.isVideo) {
            val safeName = song.title.replace(Regex("[^a-zA-Z0-9 ]"), "_").take(50).trim()
            val vthumb = java.io.File(context.cacheDir, "vthumb_${song.id}_$safeName.jpg")
            if (vthumb.exists() && vthumb.length() > 0L) return vthumb
            val libCache = java.io.File(context.cacheDir, "lytrix_lib_$hash.jpg")
            if (libCache.exists() && libCache.length() > 0L) return libCache
            val vidCache = java.io.File(context.cacheDir, "lytrix_vid_$hash.jpg")
            if (vidCache.exists() && vidCache.length() > 0L) return vidCache
            return null
        }
        val libCache = java.io.File(context.cacheDir, "lytrix_lib_$hash.jpg")
        if (libCache.exists() && libCache.length() > 0L) return libCache
        return null
    }

    private fun toShareableFileUri(context: Context, file: java.io.File): android.net.Uri? {
        if (!file.exists() || file.length() <= 0L) return null
        val contentUri = runCatching {
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.FileProvider",
                file
            )
        }.getOrNull()
        if (contentUri != null) {
            runCatching {
                context.grantUriPermission(
                    "com.android.systemui",
                    contentUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            return contentUri
        }
        return null
    }

    private fun readBoundedArtworkBytes(file: java.io.File): ByteArray? = runCatching {
        if (!file.exists() || file.length() <= 0L) return@runCatching null
        if (file.length() <= 64 * 1024L) {
            file.readBytes()
        } else {
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > 320 || opts.outHeight / sample > 320) {
                sample *= 2
            }
            val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = android.graphics.BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return@runCatching null
            val out = java.io.ByteArrayOutputStream()
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, out)
            bmp.recycle()
            out.toByteArray()
        }
    }.getOrNull()

    private fun getSafeArtworkUri(song: Song): android.net.Uri? {
        val context = appContext ?: return song.albumArtUriString?.takeUnless { it.startsWith("file://") }?.let { android.net.Uri.parse(it) }
        val localFile = resolveExistingLocalArtworkFile(context, song)
        if (localFile != null) {
            toShareableFileUri(context, localFile)?.let { return it }
        }
        val raw = song.albumArtUriString ?: return null
        if (raw.startsWith("file://")) {
            return null
        }
        return android.net.Uri.parse(raw)
    }

    /** Lightweight metadata for queue lists so large playlists do not decode or retain artwork bytes in MediaItem timelines. */
    private fun buildQueueMediaMetadata(song: Song): androidx.media3.common.MediaMetadata {
        val builder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setExtras(com.musicplayer.lytrix.service.NotificationLikeHelper.buildMetadataExtras(song))
        val raw = song.albumArtUriString
        if (!raw.isNullOrBlank() && !raw.startsWith("file://")) {
            builder.setArtworkUri(android.net.Uri.parse(raw))
        }
        return builder.build()
    }

    internal fun buildSongMediaItem(
        song: Song,
        overrideUri: String = song.uriString,
        metadata: androidx.media3.common.MediaMetadata = buildQueueMediaMetadata(song),
    ): androidx.media3.common.MediaItem {
        val builder = androidx.media3.common.MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(overrideUri)
            .setMediaMetadata(metadata)
        val cacheKey = com.musicplayer.lytrix.storage.SongAudioCacheManager.customCacheKeyForSong(
            uriString = overrideUri,
            filePath = song.filePath,
            mediaType = song.mediaType,
            songId = song.id,
            originalId = song.originalId,
        )
        if (!cacheKey.isNullOrBlank()) {
            builder.setCustomCacheKey(cacheKey)
        }
        return builder.build()
    }

    private fun buildSafeMediaMetadata(
        song: Song,
        includeArtworkData: Boolean = false
    ): androidx.media3.common.MediaMetadata {
        val context = appContext
        val builder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setExtras(com.musicplayer.lytrix.service.NotificationLikeHelper.buildMetadataExtras(song))
        val safeUri = getSafeArtworkUri(song)
        if (safeUri != null) {
            builder.setArtworkUri(safeUri)
        }
        if (includeArtworkData && context != null) {
            val localFile = resolveExistingLocalArtworkFile(context, song)
            val artBytes = localFile?.let { readBoundedArtworkBytes(it) }
            if (artBytes != null && artBytes.isNotEmpty()) {
                builder.setArtworkData(artBytes, androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            }
        }
        return builder.build()
    }

    private val _pointA = MutableStateFlow<Long?>(null)
    val pointA: StateFlow<Long?> = _pointA.asStateFlow()
    private val _pointB = MutableStateFlow<Long?>(null)
    val pointB: StateFlow<Long?> = _pointB.asStateFlow()
    private var abLoopJob: Job? = null

    internal fun is1to1VideoActiveNow(): Boolean {
        val current = _currentSong.value ?: return false
        return _isVideoModeActive.value && !isSong16by9(current)
    }

    private fun livePosition(): Long =
        if (is1to1VideoActiveNow()) {
            videoPlayer?.currentPosition ?: _currentPosition.value
        } else {
            mediaController?.currentPosition ?: _currentPosition.value
        }

    fun setPointA() {
        abLoopJob?.cancel()
        abLoopJob = null
        _pointB.value = null
        _pointA.value = livePosition().coerceAtLeast(0L)
    }

    fun setPointB() {
        val a = _pointA.value ?: return
        val current = livePosition().coerceAtLeast(0L)
        if (current > a + 500) {
            _pointB.value = current
            startABLoop()
        }
    }

    fun clearAB() {
        abLoopJob?.cancel()
        abLoopJob = null
        _pointA.value = null
        _pointB.value = null
    }

    internal fun remapABForModeSwitch(
        song: Song,
        toVideo: Boolean,
        audioDurationMs: Long?,
        videoDurationMs: Long?,
    ) {
        val a = _pointA.value
        val b = _pointB.value
        if (a == null && b == null) return
        if (isSong16by9(song)) return // Same timeline

        val key = song.id.toString()
        val cp = counterpartForSongId(key)
        val hasPositionMap = cp?.positionMap != null
        val largeMismatch = !hasPositionMap &&
            audioDurationMs != null && videoDurationMs != null &&
            audioDurationMs > 0L && videoDurationMs > 0L &&
            kotlin.math.abs(audioDurationMs - videoDurationMs) > 40_000L

        if (largeMismatch) {
            clearAB()
            appContext?.let {
                Toast.makeText(it, "A-B Repeat cleared (different video length)", Toast.LENGTH_SHORT).show()
            }
            return
        }

        val targetDur = if (toVideo) videoDurationMs else audioDurationMs
        val newA = a?.let { pos ->
            if (toVideo) mapAudioToVideoPosition(key, pos, videoDurationMs)
            else mapVideoToAudioPosition(key, pos, videoDurationMs)
        }?.let { mapped ->
            if (targetDur != null && targetDur > 0L) mapped.coerceIn(0L, (targetDur - 1L).coerceAtLeast(0L)) else mapped
        }
        val newB = b?.let { pos ->
            if (toVideo) mapAudioToVideoPosition(key, pos, videoDurationMs)
            else mapVideoToAudioPosition(key, pos, videoDurationMs)
        }?.let { mapped ->
            if (targetDur != null && targetDur > 0L) mapped.coerceIn(0L, (targetDur - 1L).coerceAtLeast(0L)) else mapped
        }

        if (newA != null && newB != null && newB <= newA + 500L) {
            clearAB()
            return
        }
        _pointA.value = newA
        _pointB.value = newB
        if (newA != null && newB != null) {
            startABLoop()
        }
    }

    private fun startABLoop() {
        abLoopJob?.cancel()
        abLoopJob = viewModelScope.launch {
            while (isActive) {
                val a = _pointA.value
                val b = _pointB.value
                if (a == null || b == null) break
                if (is1to1VideoActiveNow()) {
                    val vp = videoPlayer
                    if (vp != null && vp.currentPosition >= b) {
                        vp.seekTo(a)
                    }
                } else {
                    val controller = mediaController
                    if (controller != null && controller.currentPosition >= b) {
                        controller.seekTo(a)
                        val cur = _currentSong.value
                        if (_isVideoModeActive.value && cur != null && isSong16by9(cur)) {
                            videoPlayer?.seekTo(a)
                        }
                    }
                }

                delay(150)
            }
        }
    }

    // 🔥 ডেটা ডিলিট না করে ভেতর থেকে রিপেয়ার করবে এবং ফায়ারবেস সিঙ্ক করবে

    fun repairAndSyncData(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            var isModified = false
            // ১. Liked Songs রিপেয়ার
            val likedPrefs = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
            val likedIds = likedPrefs.getStringSet("liked_ids", emptySet())?.toSet() ?: emptySet()
            val likedEditor = likedPrefs.edit()
            for (key in likedIds) {
                val json = likedPrefs.getString("song_data_$key", null)
                if (json != null) {
                    try {
                        val obj = org.json.JSONObject(json)
                        val internalId = obj.optString("id", "")
                        // 🔥 যদি ভেতরের আইডি আর বাইরের আসল আইডি না মেলে, তবেই ফিক্স করবে
                        if (internalId != key || !obj.has("originalId")) {
                            obj.put("id", key)
                            obj.put("originalId", key)
                            likedEditor.putString("song_data_$key", obj.toString())
                            isModified = true
                        }

                    } catch (e: Exception) {}
                }
            }

            if (isModified) likedEditor.apply()
            // ২. Downloaded Songs রিপেয়ার
            val downloadPrefs = context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE)
            val allDownloads = downloadPrefs.all
            var isDownloadModified = false
            val downloadEditor = downloadPrefs.edit()
            for ((mapKey, value) in allDownloads) {
                if (value is String && mapKey.startsWith("song_")) {
                    val realKey = mapKey.removePrefix("song_")
                    try {
                        val obj = org.json.JSONObject(value)
                        val internalId = obj.optString("id", "")
                        if (internalId != realKey || !obj.has("originalId")) {
                            obj.put("id", realKey)
                            obj.put("originalId", realKey)
                            downloadEditor.putString(mapKey, obj.toString())
                            isDownloadModified = true
                        }

                    } catch (e: Exception) {}
                }
            }

            if (isDownloadModified) downloadEditor.apply()
            // 🔥 ৩. ফায়ারবেস অটো-আপডেট: রিপেয়ার হলে সাথে সাথে ক্লাউডে আসল ডেটা পাঠিয়ে দেবে
            if (isModified || isDownloadModified) {
                try {
                    performSilentSync(context)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    fun loadAndScanSongs(context: Context) {
        if (isScanning) return
        isScanning = true
        _isLoading.value = true
        appContext = context.applicationContext
        initOnlineLikedObserver(context)
        repairAndSyncData(context)
        loadVideoQualityPref(context)
        loadSpeedDial()
        loadOnlineQueue(context)
        // শুধুমাত্র ১ম বার ডাটাবেস লিসেনারগুলো চালু করবে, বারবার ডুপ্লিকেট করবে না
        if (!isDbInitialized) {
            isDbInitialized = true
            viewModelScope.launch(Dispatchers.IO) {
                _currentQueueList.collect { list ->
                    if (list.isNotEmpty()) {
                        saveOnlineQueue(context, list)
                    }
                }
            }

            viewModelScope.launch(Dispatchers.IO) {
                val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
                launch {
                    db.songMetadataDao().getAllFavoriteSongIds().collect { _favoriteSongIds.value = it }
                }

                launch {
                    db.songMetadataDao().getRecentlyPlayedSongIds()
                        .collect { _recentSongIds.value = it }
                }

                launch {
                    db.songMetadataDao().getMostPlayedSongIds()
                        .collect { _mostPlayedSongIds.value = it; _mostPlayedSongIdsForSort.value = it }
                }

                launch {
                    db.songMetadataDao().getAllPlayCounts().collect { entities ->
                        _playCounts.value = entities.associate { it.songId to it.playCount }
                    }
                }

                launch { db.playlistDao().getAllPlaylists().collect { _playlists.value = it } }
                launch {
                    db.playlistDao().getAllPlaylistCrossRefs().collect { refs ->
                        _playlistSongIdsMap.value = refs.groupBy({ it.playlistId }, { it.songId })
                    }
                }
                launch {
                    db.hiddenSongDao().getAllHiddenSongs()
                        .collect { list -> _hiddenSongIds.value = list.map { it.songId } }
                }

                launch {
                    com.musicplayer.lytrix.db.ThemePreferencesManager(context).playerTheme.collect {
                        _playerTheme.value = it
                    }
                }

                launch {
                    db.onlineHistoryDao().getAllOnlineHistory().collect { list ->
                        _onlineHistory.value = list
                    }
                }
            }
        }

        // পুরো স্ক্যানিং এবং প্রসেসিং ব্যাকগ্রাউন্ড Dispatchers.IO-তে চলবে
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
                val whitelistEntities = db.whitelistSongDao().getAllWhitelistSongs()
                val whitelistIds = whitelistEntities.map { it.songId }
                val scanner = SongScanner(context)
                val scanned = scanner.scanSongs(whitelistIds)
                val prefs = context.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
                val updatedSongs = scanned.map { song ->
                    val customArt = try {
                        prefs.getString(song.id.toString(), null)
                    } catch (e: Exception) {
                        null
                    }

                    if (customArt != null) {
                        song.copy(albumArtUriString = customArt)
                    } else {
                        song
                    }
                }

                _songsList.value = updatedSongs
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    initMediaController(context)
                }

            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isScanning = false
                _isLoading.value = false
            }
        }
    }

    private fun checkAndIncrementPlayCount(controller: MediaController) {
        val song = _currentSong.value ?: return
        if (song.filePath == "ONLINE_PODCAST") return

        val isOnlineTrack = song.filePath == "ONLINE" ||
            song.filePath == "ONLINE_LYTRIX" ||
            !song.originalId.isNullOrBlank() ||
            song.uriString.startsWith("http")

        val resolvedDurationMs = when {
            song.duration > 0L -> song.duration
            controller.duration > 0L && controller.duration != androidx.media3.common.C.TIME_UNSET -> controller.duration
            else -> 0L
        }

        if (isOnlineTrack) {
            val context = appContext ?: return
            if (com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager.isPauseListenHistory(context)) return
            if (song.mediaType in listOf("PODCAST", "AUDIOBOOK") ||
                song.filePath in listOf("ONLINE_PODCAST", "OFFLINE_PODCAST", "ONLINE_AUDIOBOOK", "OFFLINE_AUDIOBOOK") ||
                currentMediaCategory.value in listOf("PODCAST", "AUDIOBOOK")) {
                return // Shows must NEVER pollute YouTube Music history or online history!
            }
            if (controller.isPlaying && lastCountedSongId != song.id) {
                lastCountedSongId = song.id
                val isYt = song.filePath == "ONLINE_LYTRIX" ||
                    song.uriString.contains("youtube.com", ignoreCase = true) ||
                    song.uriString.contains("youtu.be", ignoreCase = true) ||
                    !song.albumArtUriString.orEmpty().contains("saavn", ignoreCase = true)
                trackOnlineHistory(
                    songId = song.originalId?.takeIf { it.isNotBlank() } ?: song.id.toString(),
                    title = song.title,
                    artist = song.artist,
                    imageUrl = song.albumArtUriString.orEmpty(),
                    source = if (isYt) "YOUTUBE" else "JIOSAAVN",
                    duration = resolvedDurationMs,
                    uriString = song.uriString
                )
            }
            return
        }

        val context = appContext ?: return
        if (com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager.isPauseLocalListenHistory(context)) return
        if (controller.isPlaying && lastCountedSongId != song.id) {
            lastCountedSongId = song.id
            viewModelScope.launch(Dispatchers.IO) {
                val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
                val metadataDao = db.songMetadataDao()
                val existing = metadataDao.getMetadata(song.id)
                if (existing != null) {
                    metadataDao.incrementPlayCount(song.id, System.currentTimeMillis())
                } else {
                    metadataDao.insertOrUpdate(
                        com.musicplayer.lytrix.db.SongMetadataEntity(
                            songId = song.id,
                            playCount = 1,
                            lastPlayedTimestamp = System.currentTimeMillis()
                        )
                    )
                }

                db.audioHistoryDao().insertAudioHistory(
                    com.musicplayer.lytrix.db.AudioHistoryEntity(
                        songId = song.id,
                        title = song.title,
                        artist = song.artist,
                        timestamp = System.currentTimeMillis(),
                        durationMs = resolvedDurationMs
                    )
                )
            }
        }
    }

    private fun backfillCurrentOnlineDuration(durationMs: Long) {
        if (durationMs <= 0L) return
        val context = appContext ?: return
        val song = _currentSong.value ?: return
        val isOnlineTrack = song.filePath == "ONLINE" ||
            song.filePath == "ONLINE_LYTRIX" ||
            !song.originalId.isNullOrBlank() ||
            song.uriString.startsWith("http")
        if (!isOnlineTrack) return
        val resolvedId = song.originalId?.takeIf { it.isNotBlank() } ?: song.id.toString()
        val rowId = lastOnlineHistoryRowId
        val rowSongId = lastOnlineHistorySongId
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).onlineHistoryDao()
                if (rowId != null && rowSongId == resolvedId) {
                    dao.updateDurationById(rowId, durationMs)
                }
                dao.backfillMissingDuration(resolvedId, durationMs)
            } catch (_: Exception) {}
        }
    }

    private fun initMediaController(context: Context) {
        val applicationContext = context.applicationContext
        initOnlineLikedObserver(applicationContext)
        if (mediaController != null || controllerFuture != null) return
        val sessionToken = SessionToken(
            applicationContext,
            ComponentName(applicationContext, PlaybackService::class.java)
        )
        controllerFuture = MediaController.Builder(applicationContext, sessionToken).buildAsync()
        val future = controllerFuture ?: return
        com.musicplayer.lytrix.service.PlaybackService.onExternalVideoPlayPause = { play ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                if (_isVideoModeActive.value) {
                    setVideoPlayIntent(play)
                }
            }
        }
        com.musicplayer.lytrix.service.PlaybackService.onExternalVideoSeek = { posMs ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                if (_isVideoModeActive.value) {
                    _currentPosition.value = posMs.coerceAtLeast(0L)
                }
            }
        }
        com.musicplayer.lytrix.service.PlaybackService.onExternalVideoSkip = { forward ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                skipInQueue(forward = forward)
            }
        }
        com.musicplayer.lytrix.service.PlaybackService.onExternalVideoExitToAudio = { index, posMs ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
                com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(false, null)
                com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground = false
                isVideoTrackDisabledInBackground = false
                releaseVideoPlayer()
                _currentPosition.value = posMs.coerceAtLeast(0L)
                mediaController?.let { c ->
                    c.seekTo(index, posMs.coerceAtLeast(0L))
                    c.play()
                    _isPlaying.value = true
                }
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(_myRoomStatus, metroManager.roomRole) { status, role ->
                status == "approved" || status == "pending" || role == MetroRoomRole.GUEST
            }.collect { locked ->
                com.musicplayer.lytrix.service.PlaybackService.isListenTogetherGuestLocked = locked
            }
        }
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                _isServiceConnected.value = true
                _isPlaying.value = controller.isPlaying
                _repeatMode.value = controller.repeatMode
                _shuffleModeEnabled.value = controller.shuffleModeEnabled
                _duration.value = controller.duration.coerceAtLeast(0)
                val activeParams = controller.playbackParameters
                currentPlaybackSpeed.value = kotlin.math.round(activeParams.speed.coerceIn(0.25f, 2.0f) * 100f) / 100f
                currentPlaybackPitchSemitones.value = kotlin.math.round(12.0 * kotlin.math.log2(activeParams.pitch.toDouble())).toInt().coerceIn(-12, 12)
                if (controller.isPlaying) {
                    startProgressPoll()
                }

                controller.addListener(object : Player.Listener {

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (_isVideoModeActive.value) {
                            val current = _currentSong.value
                            val is16x9 = current != null && isSong16by9(current)
                            if (!is16x9) {
                                // 1:1 video mode: PlaybackService handles mainPlayer pause & MediaSession bridge directly
                                return
                            }
                        }
                        _isPlaying.value = isPlaying
                        if (isPlaying) {
                            startProgressPoll()
                            checkAndIncrementPlayCount(controller)
                        } else {
                            stopProgressPoll()
                        }
                        if (!isRemoteApplyActive() && metroManager.roomRole.value == MetroRoomRole.HOST) {
                            forceSyncToMetro(if (isPlaying) PlaybackActions.PLAY else PlaybackActions.PAUSE)
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && metroSleepTimer.isStopAfterCurrentSong) {
                            metroSleepTimer.onEndOfMediaItem()
                        }
                        lastCountedSongId = null
                        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                            _currentPosition.value = controller.currentPosition.coerceAtLeast(0L)
                            _duration.value = controller.duration.takeIf {
                                it != androidx.media3.common.C.TIME_UNSET && it > 0L
                            } ?: _duration.value
                            if (_isVideoModeActive.value) {
                                videoPlayer?.let { vp ->
                                    vp.seekTo(0L)
                                    vp.playWhenReady = controller.playWhenReady
                                }
                            }
                            return
                        }
                        val was1to1VideoPlaying = _isVideoModeActive.value &&
                            (_isPlaying.value || videoPlayer?.playWhenReady == true) &&
                            (_currentSong.value?.let { !isSong16by9(it) } == true)
                        com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
                        com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(false, null)
                        com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground = false
                        isVideoTrackDisabledInBackground = false
                        _isVideoModeActive.value = false
                        _isVideoHandoffPending.value = false
                        cancelVideoHandoff()
                        releaseVideoPlayer()
                        _currentPosition.value = controller.currentPosition.coerceAtLeast(0L)
                        _duration.value = controller.duration.takeIf {
                            it != androidx.media3.common.C.TIME_UNSET && it > 0L
                        } ?: 0L
                        if (was1to1VideoPlaying && !controller.playWhenReady) {
                            controller.play()
                            _isPlaying.value = true
                        }
                        syncCurrentMediaItem(controller)
                        if (!isRemoteApplyActive()) {
                            forceSyncToMetro(PlaybackActions.CHANGE_TRACK)
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED && metroSleepTimer.isStopAfterCurrentSong) {
                            metroSleepTimer.onEndOfMediaItem()
                        }
                        val current = _currentSong.value
                        val is16x9 = current != null && isSong16by9(current)
                        if (_isVideoModeActive.value && !is16x9) return
                        _isBuffering.value = playbackState == Player.STATE_BUFFERING
                        val realDur = controller.duration.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0L } ?: 0L
                        _duration.value = realDur

                        if (playbackState == Player.STATE_READY) {
                            updateAudioQualityFromController(controller)
                            if (realDur > 0L) {
                                backfillCurrentOnlineDuration(realDur)
                            }
                            if (metroManager.roomRole.value == MetroRoomRole.GUEST) {
                                val roomState = metroManager.roomState.value
                                val livePos = if (roomState != null && roomState.position > 0) {
                                    metroManager.client.metroClock.positionAt(roomState.position, roomState.lastUpdate, roomState.isPlaying)
                                } else {
                                    pendingMetroSeekPosition ?: 0L
                                }
                                pendingMetroSeekPosition = null

                                if (livePos > 0 && Math.abs(controller.currentPosition - livePos) > 300L) {
                                    markRemoteApply(2500L)
                                    controller.seekTo(livePos)
                                }

                                if (metroManager.bufferingTrackId != null) {
                                    val currentTrackId = (_currentSong.value?.originalId ?: _currentSong.value?.id.toString())
                                    val rev = roomState?.revision ?: 0L
                                    metroManager.reportBufferReady(currentTrackId, rev)
                                }
                            } else {
                                pendingMetroSeekPosition?.let { seekPos ->
                                    pendingMetroSeekPosition = null
                                    if (Math.abs(controller.currentPosition - seekPos) > 300L) {
                                        markRemoteApply(2500L)
                                        controller.seekTo(seekPos)
                                    }
                                }
                            }
                        }

                        if (!isRemoteApplyActive()) {
                            if (metroManager.roomRole.value == MetroRoomRole.HOST) {
                                if (playbackState == Player.STATE_READY && controller.playWhenReady) {
                                    forceSyncToMetro(PlaybackActions.PLAY)
                                }
                            }
                        }
                    }

                    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                        val cur = _currentSong.value
                        if (_isVideoModeActive.value && cur != null && !isSong16by9(cur)) return
                        if (!isRemoteApplyActive() && reason == Player.DISCONTINUITY_REASON_SEEK) {
                            forceSyncToMetro(PlaybackActions.SEEK)
                        }
                    }

                    override fun onRepeatModeChanged(repeatMode: Int) {
                        _repeatMode.value = repeatMode
                    }

                    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                        _shuffleModeEnabled.value = shuffleModeEnabled
                    }

                    override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                        updateAudioQualityFromController(controller)
                    }

                    override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
                        currentPlaybackSpeed.value = kotlin.math.round(playbackParameters.speed.coerceIn(0.25f, 2.0f) * 100f) / 100f
                        currentPlaybackPitchSemitones.value = kotlin.math.round(
                            12.0 * kotlin.math.log2(playbackParameters.pitch.toDouble())
                        ).toInt().coerceIn(-12, 12)
                    }

                    override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                        if (reason != Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) return
                        val count = controller.mediaItemCount
                        if (count <= 0) return
                        val currentQueue = _currentQueueList.value
                        var needsRebuild = currentQueue.size != count
                        if (!needsRebuild) {
                            for (i in 0 until count) {
                                if (currentQueue[i].id.toString() != controller.getMediaItemAt(i).mediaId) {
                                    needsRebuild = true
                                    break
                                }
                            }
                        }
                        if (needsRebuild) {
                            val songsById = _songsList.value.associateBy { it.id.toString() }
                            val rebuilt = (0 until count).mapNotNull { i ->
                                val item = controller.getMediaItemAt(i)
                                songsById[item.mediaId]
                                    ?: com.musicplayer.lytrix.service.NotificationLikeHelper.songFromMediaItem(item)
                            }
                            if (rebuilt.isNotEmpty()) {
                                _currentQueueList.value = rebuilt
                            }
                        }
                        syncCurrentMediaItem(controller)
                    }

                })
                if (controller.mediaItemCount == 0) {
                    if (_currentQueueList.value.isNotEmpty()) {
                        setPlaylist(_currentQueueList.value)
                    } else if (_songsList.value.isNotEmpty()) {
                        setPlaylist(_songsList.value)
                    }

                } else {
                    syncCurrentMediaItem(controller)
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }

        }, androidx.core.content.ContextCompat.getMainExecutor(applicationContext))
    }

    private fun setPlaylist(songs: List<Song>) {
        _currentQueueList.value = songs
        val controller = mediaController ?: return
        val mediaItems = songs.map { song -> buildSongMediaItem(song) }

        val context = appContext
        var startIndex = 0
        var startPositionMs = 0L
        if (context != null) {
            val prefs = context.getSharedPreferences("playback_prefs", Context.MODE_PRIVATE)
            // 🔥 CRASH FIX: Safe Try-Catch
            val lastId = try {
                prefs.getString("last_song_id", null)
            } catch (e: Exception) {
                null
            }

            val lastPosition = try {
                prefs.getLong("last_song_position", 0L)
            } catch (e: Exception) {
                0L
            }

            if (lastId != null) {
                val index = mediaItems.indexOfFirst { it.mediaId == lastId }
                if (index != -1) {
                    startIndex = index
                    startPositionMs = 0L
                }
            }
        }

        controller.setMediaItems(mediaItems, startIndex, startPositionMs)
        controller.prepare()
        syncCurrentMediaItem(controller)
    }

    fun updateAudioQualityFromController(controller: MediaController? = mediaController) {
        val ctrl = controller ?: return
        try {
            val tracks = ctrl.currentTracks
            var detectedSampleRate: String? = null
            var detectedBitrateKbps: Int? = null

            for (group in tracks.groups) {
                if (group.type == androidx.media3.common.C.TRACK_TYPE_AUDIO && group.isSelected) {
                    for (i in 0 until group.length) {
                        if (group.isTrackSelected(i)) {
                            val format = group.getTrackFormat(i)
                            val bitrateVal = if (format.bitrate > 0) format.bitrate else format.averageBitrate
                            if (bitrateVal > 0) {
                                detectedBitrateKbps = Math.round(bitrateVal / 1000.0).toInt()
                            }
                            if (format.sampleRate > 0) {
                                val tenths = (format.sampleRate + 50) / 100
                                detectedSampleRate = if (tenths % 10 == 0) "${tenths / 10} kHz" else "${tenths / 10}.${tenths % 10} kHz"
                            }
                            break
                        }
                    }
                    if (detectedSampleRate != null || detectedBitrateKbps != null) break
                }
            }

            val current = _currentSong.value
            val isJioSaavn = current != null && (
                current.albumArtUriString?.contains("saavn", ignoreCase = true) == true ||
                    current.uriString.contains("saavn", ignoreCase = true) ||
                    current.album.startsWith("saavn", ignoreCase = true) ||
                    current.originalId?.startsWith("saavn:", ignoreCase = true) == true
                )
            val isOnline = current != null && (current.filePath in listOf("ONLINE", "ONLINE_LYTRIX", "ONLINE_PODCAST") || current.uriString.startsWith("http"))
            val videoId = current?.originalId?.ifBlank { current.id.toString() } ?: current?.id?.toString() ?: ""

            val cachedQuality = if (isOnline && !isJioSaavn && videoId.isNotBlank()) {
                com.musicplayer.lytrix.service.PlaybackService.streamQualityMap[videoId]
            } else null

            val saavnUrlKbps = if (isJioSaavn && current != null) {
                Regex("""_(\d{2,3})\.mp4""", RegexOption.IGNORE_CASE)
                    .find(current.uriString)
                    ?.groupValues?.getOrNull(1)?.toIntOrNull()
            } else null

            val defaultRate = if (isJioSaavn) "44.1 kHz" else "48 kHz"

            val label: String? = when {
                !cachedQuality.isNullOrBlank() -> cachedQuality
                isJioSaavn -> {
                    val kbps = detectedBitrateKbps ?: saavnUrlKbps ?: 320
                    val rate = detectedSampleRate ?: "44.1 kHz"
                    "$kbps kbps · $rate"
                }
                detectedBitrateKbps != null && detectedSampleRate != null -> "$detectedBitrateKbps kbps · $detectedSampleRate"
                detectedBitrateKbps != null -> "$detectedBitrateKbps kbps · $defaultRate"
                isOnline && detectedSampleRate != null -> "128 kbps · $detectedSampleRate"
                isOnline -> "128 kbps · $defaultRate"
                else -> null
            }

            if (label == null && current != null && !isOnline) {
                val context = appContext
                if (context != null) {
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            val retriever = android.media.MediaMetadataRetriever()
                            val path = current.filePath
                            if (!path.isNullOrBlank() && java.io.File(path).exists()) {
                                retriever.setDataSource(path)
                            } else {
                                retriever.setDataSource(context, android.net.Uri.parse(current.uriString))
                            }
                            val bStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITRATE)
                            val bInt = bStr?.toIntOrNull() ?: 0
                            val kbps = if (bInt > 0) Math.round(bInt / 1000.0).toInt() else null
                            val mime = current.filePath?.lowercase(java.util.Locale.ROOT) ?: ""
                            val isLossless = mime.endsWith(".flac") || mime.endsWith(".wav") || (kbps != null && kbps >= 900)

                            val offLabel = when {
                                isLossless -> "Lossless · ${detectedSampleRate ?: "48 kHz"}"
                                kbps != null -> "$kbps kbps · ${detectedSampleRate ?: "44.1 kHz"}"
                                else -> "HD Audio · ${detectedSampleRate ?: "44.1 kHz"}"
                            }
                            _audioQualityLabel.value = offLabel
                            retriever.release()
                        } catch (_: Exception) {
                            val mime = current.filePath?.lowercase(java.util.Locale.ROOT) ?: ""
                            val fallback = when {
                                mime.endsWith(".flac") || mime.endsWith(".wav") -> "Lossless · 48 kHz"
                                mime.endsWith(".mp3") -> "320 kbps · 44.1 kHz"
                                mime.endsWith(".m4a") || mime.endsWith(".aac") -> "256 kbps · 44.1 kHz"
                                else -> "HD Audio · 44.1 kHz"
                            }
                            _audioQualityLabel.value = fallback
                        }
                    }
                }
            } else {
                _audioQualityLabel.value = label
            }
        } catch (_: Exception) {}
    }

    private fun syncCurrentMediaItem(controller: MediaController) {
        if (_currentQueueList.value.isEmpty() && controller.mediaItemCount > 0) {
            val q = mutableListOf<Song>()
            for (i in 0 until controller.mediaItemCount) {
                val item = controller.getMediaItemAt(i)
                val matched = _songsList.value.find { it.id.toString() == item.mediaId }
                    ?: com.musicplayer.lytrix.service.NotificationLikeHelper.songFromMediaItem(item)
                if (matched != null) q.add(matched)
            }

            if (q.isNotEmpty()) _currentQueueList.value = q
        }

        val currentMediaId = controller.currentMediaItem?.mediaId
        val previousSongId = _currentSong.value?.id
        val currentMediaItem = controller.currentMediaItem
        val currentExtras = currentMediaItem?.mediaMetadata?.extras
        val isActiveMediaRadio = currentExtras?.getString(com.musicplayer.lytrix.service.NotificationLikeHelper.EXTRA_MEDIA_TYPE) ==
            com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE ||
            currentExtras?.getString(com.musicplayer.lytrix.service.NotificationLikeHelper.EXTRA_FILE_PATH) ==
            com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH
        val song = _currentQueueList.value.find { it.id.toString() == currentMediaId }
            ?: if (isActiveMediaRadio && currentMediaItem != null) {
                buildSongFromRadioMediaItem(currentMediaItem)
            } else if (isActiveMediaRadio) {
                null
            } else {
                _songsList.value.find { it.id.toString() == currentMediaId }
                    ?: com.musicplayer.lytrix.service.NotificationLikeHelper.songFromMediaItem(currentMediaItem)
            }
        val isColdReattachToServiceVideo = previousSongId == null &&
            song != null &&
            com.musicplayer.lytrix.service.PlaybackService.canReattachActiveVideoForSong(song.id)

        if (song?.id != previousSongId) {
            clearAB()
            lastAudioDurationBeforeVideoMs = 0L
            clearNowPlayingRecommendations()
            if (isColdReattachToServiceVideo && song != null) {
                val ctx = appContext
                val vp = ctx?.let { getOrCreateVideoPlayer(it) }
                    ?: com.musicplayer.lytrix.service.PlaybackService.activeVideoPlayerRef
                videoPlayer = vp
                preWarmedSongId = song.id
                preWarmedQuality = _videoQualityPref.value
                isVideoTrackDisabledInBackground =
                    com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground
                _isVideoModeActive.value = true
                userPreferredVideoMode = true
                _isVideoPlayerReady.value = vp?.playbackState == androidx.media3.common.Player.STATE_READY
                if (vp != null && !isSong16by9(song)) {
                    pendingVideoPlayWhenReady = vp.playWhenReady
                    _isPlaying.value = vp.playWhenReady &&
                        vp.playbackState != androidx.media3.common.Player.STATE_ENDED
                    _currentPosition.value = vp.currentPosition.coerceAtLeast(0L)
                    if (vp.duration > 0L) _duration.value = vp.duration
                } else {
                    _currentPosition.value = controller.currentPosition.coerceAtLeast(0L)
                    _isPlaying.value = controller.isPlaying || controller.playWhenReady
                }
                updateCurrentSongAlbumState(song)
            } else {
                isVideoTrackDisabledInBackground = false
                com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground = false
                com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(false, null)
                if (_isVideoModeActive.value) {
                    _isVideoModeActive.value = false
                }
                _isVideoPlayerReady.value = false
                preWarmedSongId = null
                preWarmedQuality = null
                pendingVideoSeekMs = null
                pendingVideoPlayWhenReady = null
                preWarmJob?.cancel()
                videoPlayer?.stop()
                videoPlayer?.clearMediaItems()
                _currentPosition.value = controller.currentPosition.coerceAtLeast(0L)
                _isPlaying.value = controller.isPlaying || controller.playWhenReady
                updateCurrentSongAlbumState(song)
            }
        }
        if (song != null && (song.filePath == com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH ||
                song.mediaType.equals(com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE, ignoreCase = true))
        ) {
            ensureLiveRadioObserversStarted()
            val uuid = song.originalId?.takeIf { it.isNotBlank() }
            if (song.id != previousSongId || _currentLiveRadioStation.value?.uuid != uuid) {
                onLiveRadioQueueItemActivated(song)
            }
        }
        _currentSong.value = song
        updateAudioQualityFromController(controller)
        if (!isColdReattachToServiceVideo || (song != null && isSong16by9(song))) {
            _duration.value = controller.duration.coerceAtLeast(0)
        }
        val context = appContext ?: return
        currentMediaId?.let { mediaId ->
            val prefs = context.getSharedPreferences("playback_prefs", Context.MODE_PRIVATE)
            // 🔥 CRASH FIX: Safe Try-Catch
            try {
                prefs.edit().putString("last_song_id", mediaId).apply()
            } catch (e: Exception) {
            }
        }

        song?.let { songItem ->
            extractColorsAndAccent(context, songItem)
            checkAndIncrementPlayCount(controller)
            if (!isColdReattachToServiceVideo) {
                preWarmVideoIfEligible(context, songItem) // 🔥 নতুন লাইন
                maybeAutoContinueVideoMode(context, songItem)
            }
            if (songItem.isVideo || songItem.filePath == "OFFLINE" || songItem.albumArtUriString?.startsWith("file://") == true) {
                viewModelScope.launch(Dispatchers.IO) {
                    if (songItem.isVideo) {
                        ensureVideoArtwork(songItem)
                    }
                    val richMetadata = buildSafeMediaMetadata(songItem, includeArtworkData = true)
                    if (richMetadata.artworkUri != null || richMetadata.artworkData != null) {
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            val currentIdx = controller.currentMediaItemIndex
                            if (currentIdx >= 0 && currentIdx < controller.mediaItemCount) {
                                val currentItem = controller.getMediaItemAt(currentIdx)
                                val currentMeta = currentItem.mediaMetadata
                                val uriChanged = richMetadata.artworkUri != null && currentMeta.artworkUri != richMetadata.artworkUri
                                val bytesMissing = currentMeta.artworkData == null && richMetadata.artworkData != null
                                if (currentItem.mediaId == songItem.id.toString() && (uriChanged || bytesMissing)) {
                                    val updatedItem = currentItem.buildUpon()
                                        .setMediaMetadata(richMetadata)
                                        .build()
                                    controller.replaceMediaItem(currentIdx, updatedItem)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (song != null && context != null) {
            viewModelScope.launch {
                _currentLyricsProviderIndex.value = -1
                _currentLyrics.value = "LOADING_LYRICS_STATE"
                val path = song.filePath
                val isLocalFile = path != null && !path.startsWith("ONLINE") && !path.startsWith("OFFLINE") && !path.startsWith("http")
                if (isLocalFile) {
                    val localLyrics = com.musicplayer.lytrix.utils.LyricsFetcher.readLocalLrcFile(song)
                    _currentLyrics.value = localLyrics
                    if (!localLyrics.isNullOrBlank()) {
                        _currentLyricsProviderName.value = "Local File"
                    }

                } else {
                    try {
                        val result = com.musicplayer.lytrix.utils.LyricsFetcher.fetchLyricsWithResult(context, song, -1)
                        if (result != null) {
                            val prefs = context.getSharedPreferences("lyrics_prefs", android.content.Context.MODE_PRIVATE)
                            val lyricsKey = "${song.title}_${song.artist}_lyrics"
                            val providerKey = "${song.title}_${song.artist}_provider"
                            prefs.edit()
                                .putString(lyricsKey, result.lyrics)
                                .putString(providerKey, result.providerName)
                                .apply()
                            _currentLyrics.value = result.lyrics
                            _currentLyricsProviderName.value = result.providerName
                            _currentLyricsProviderIndex.value = result.providerIndex
                        } else {
                            _currentLyrics.value = null
                            _currentLyricsProviderName.value = null
                        }

                    } catch (e: Exception) {
                        _currentLyrics.value = null
                        _currentLyricsProviderName.value = null
                    }
                }
            }

        } else {
            _currentLyrics.value = null
        }
    }

    internal fun startProgressPoll() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                if (_isVideoModeActive.value) {
                    val current = _currentSong.value
                    val is16x9 = current != null && isSong16by9(current)
                    if (!is16x9) {
                        val vp = videoPlayer
                        if (vp != null && _isVideoPlayerReady.value &&
                            vp.playbackState != androidx.media3.common.Player.STATE_IDLE
                        ) {
                            val pos = vp.currentPosition
                            // বাফারিংয়ের সময় ExoPlayer ক্ষণিকের জন্য 0 দেয় — সেটা যেন আসল পজিশন মুছে না ফেলে
                            if (pos > 0L ||
                                vp.playbackState == androidx.media3.common.Player.STATE_READY ||
                                _currentPosition.value <= 1000L
                            ) {
                                _currentPosition.value = pos
                            }
                            val d = vp.duration
                            if (d > 0) _duration.value = d
                            _isPlaying.value = vp.playWhenReady &&
                                vp.playbackState != androidx.media3.common.Player.STATE_ENDED
                            _isBuffering.value = vp.playbackState == androidx.media3.common.Player.STATE_BUFFERING
                        } else {
                            // ভিডিও এখনো লোড হচ্ছে: পজিশন/প্লে-ইনটেন্ট ছুঁবে না
                            _isBuffering.value = true
                        }
                        kotlinx.coroutines.delay(250)
                        continue
                    }
                }
                mediaController?.let { controller ->
                    if (controller.isPlaying) {
                        _currentPosition.value = controller.currentPosition
                        val context = appContext
                        if (context != null) {
                            val mediaId = controller.currentMediaItem?.mediaId
                            if (mediaId != null) {
                                val prefs = context.getSharedPreferences(
                                    "playback_prefs",
                                    Context.MODE_PRIVATE
                                )
                                // 🔥 CRASH FIX: Safe Try-Catch
                                try {
                                    prefs.edit()
                                        .putLong("last_song_position", controller.currentPosition)
                                        .apply()
                                } catch (e: Exception) {
                                }
                            }

                            val currentSongPlaying = _currentSong.value
                            if (currentSongPlaying != null) {
                                val playtimePrefs = context.getSharedPreferences(
                                    "detailed_playtime",
                                    Context.MODE_PRIVATE
                                )
                                val appPrefs = context.getSharedPreferences(
                                    "app_preferences",
                                    Context.MODE_PRIVATE
                                )
                                // 🔥 CRASH FIX: Safe Try-Catch
                                val currentAudioMs = try {
                                    playtimePrefs.getLong("audio_ms", 0L)
                                } catch (e: Exception) {
                                    0L
                                }

                                val currentVideoMs = try {
                                    playtimePrefs.getLong("video_ms", 0L)
                                } catch (e: Exception) {
                                    0L
                                }

                                val currentWeeklyMs = try {
                                    playtimePrefs.getLong("weekly_ms", 0L)
                                } catch (e: Exception) {
                                    0L
                                }

                                val todayDate = java.text.SimpleDateFormat(
                                    "yyyyMMdd",
                                    java.util.Locale.getDefault()
                                ).format(java.util.Date())
                                val prefsData = try {
                                    context.dataStore.data.first()
                                } catch (e: Exception) {
                                    androidx.datastore.preferences.core.emptyPreferences()
                                }

                                val lastTrackedDate =
                                    prefsData[DataStoreManager.TASK_TRACKED_DATE] ?: ""
                                if (lastTrackedDate != todayDate) {
                                    context.dataStore.edit { p ->
                                        p[DataStoreManager.TASK_TRACKED_DATE] = todayDate
                                        p[DataStoreManager.DAILY_TASK_AUDIO_MS] = 0L
                                        p[DataStoreManager.DAILY_TASK_VIDEO_MS] = 0L
                                    }
                                }

                                val isVideoPlayingFlag = try {
                                    appPrefs.getBoolean("is_video_playing", false)
                                } catch (e: Exception) {
                                    false
                                }

                                if (isVideoPlayingFlag) {
                                    try {
                                        playtimePrefs.edit()
                                            .remove("video_ms")
                                            .putLong("video_ms", currentVideoMs + 400L)
                                            .remove("weekly_ms")
                                            .putLong("weekly_ms", currentWeeklyMs + 400L)
                                            .apply()
                                    } catch (e: Exception) {
                                    }

                                    val currentDailyVideoMs =
                                        prefsData[DataStoreManager.DAILY_TASK_VIDEO_MS] ?: 0L
                                    context.dataStore.edit { p ->
                                        p[DataStoreManager.DAILY_TASK_VIDEO_MS] =
                                            currentDailyVideoMs + 400L
                                    }

                                } else {
                                    try {
                                        playtimePrefs.edit()
                                            .remove("audio_ms")
                                            .putLong("audio_ms", currentAudioMs + 400L)
                                            .remove("weekly_ms")
                                            .putLong("weekly_ms", currentWeeklyMs + 400L)
                                            .apply()
                                    } catch (e: Exception) {
                                    }

                                    val currentDailyAudioMs =
                                        prefsData[DataStoreManager.DAILY_TASK_AUDIO_MS] ?: 0L
                                    context.dataStore.edit { p ->
                                        p[DataStoreManager.DAILY_TASK_AUDIO_MS] =
                                            currentDailyAudioMs + 400L
                                    }
                                }
                            }
                        }
                    }

                    kotlinx.coroutines.delay(400)
                }
            }
        }
    }

    private fun stopProgressPoll() {
        progressJob?.cancel()
        progressJob = null
    }

    internal val _currentQueueList = MutableStateFlow<List<Song>>(emptyList())
    val currentQueueList: StateFlow<List<Song>> = _currentQueueList.asStateFlow()

    fun moveQueueItem(from: Int, to: Int) {
        val controller = mediaController ?: return
        val items = _currentQueueList.value.toMutableList()
        if (from in items.indices && to in items.indices) {
            val item = items.removeAt(from)
            items.add(to, item)
            _currentQueueList.value = items
            controller.moveMediaItem(from, to)
        }
    }

    fun removeQueueItem(songId: Long): Boolean {
        if (shouldBlockGuestPlayback()) return false
        val controller = mediaController ?: return false
        if (songId == _currentSong.value?.id) return false
        val items = _currentQueueList.value.toMutableList()
        if (items.size <= 1) return false
        val idx = items.indexOfFirst { it.id == songId }
        if (idx !in items.indices) return false
        items.removeAt(idx)
        _currentQueueList.value = items
        if (idx in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(idx)
        }
        return true
    }

    internal var lastSentQueueList: List<Song> = emptyList()

    fun playQueueItem(index: Int, song: Song) {
        if (shouldBlockGuestPlayback()) {
            Toast.makeText(appContext ?: com.musicplayer.lytrix.LytrixApplication.instance, "Only the host can control playback in Listen Together", Toast.LENGTH_SHORT).show()
            return
        }
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (count <= 0) {
            playSongInternal(song, _currentQueueList.value.ifEmpty { listOf(song) }, null, cancelLoaderOnNewQueue = false)
            return
        }
        val targetIndex = when {
            index in 0 until count && controller.getMediaItemAt(index).mediaId == song.id.toString() -> index
            else -> (0 until count).firstOrNull { controller.getMediaItemAt(it).mediaId == song.id.toString() }
                ?: index.coerceIn(0, count - 1)
        }
        com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
        isVideoTrackDisabledInBackground = false
        _isVideoModeActive.value = false
        _isVideoHandoffPending.value = false
        cancelVideoHandoff()
        releaseVideoPlayer()
        _currentPosition.value = 0L
        lastCountedSongId = null
        controller.seekTo(targetIndex, 0L)
        controller.play()
    }

    fun playSong(song: Song, contextList: List<Song>? = null, initialPositionMs: Long? = null) {
        playSongInternal(song, contextList, initialPositionMs, cancelLoaderOnNewQueue = true)
    }

    internal fun playSongInternal(
        song: Song,
        contextList: List<Song>? = null,
        initialPositionMs: Long? = null,
        cancelLoaderOnNewQueue: Boolean = false,
    ) {
        if (shouldBlockGuestPlayback()) {
            Toast.makeText(appContext ?: com.musicplayer.lytrix.LytrixApplication.instance, "Only the host can control playback in Listen Together", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            appContext?.getSharedPreferences(
                "app_preferences",
                android.content.Context.MODE_PRIVATE
            )
                ?.edit()?.putBoolean("is_video_playing", false)?.apply()
        } catch (e: Exception) {
        }

        // 🔥 Reset video states completely on any song change!
        if (song.filePath != com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH) {
            liveRadioRecoveryJob?.cancel()
            _currentLiveRadioStation.value = null
            _liveRadioNowPlaying.value = ""
        }
        com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
        isVideoTrackDisabledInBackground = false
        _isVideoModeActive.value = false
        _isVideoHandoffPending.value = false
        cancelVideoHandoff()
        releaseVideoPlayer()
        _currentPosition.value = initialPositionMs ?: 0L

        val controller = mediaController ?: return
        val overrideCtx = appContext ?: com.musicplayer.lytrix.LytrixApplication.instance
        val listToPlay = (contextList ?: filteredSongs.value).map { applySongOverrides(overrideCtx, it) }
        val effectiveSong = applySongOverrides(overrideCtx, song)
        _currentQueueList.value = listToPlay
        var queueMatches = false
        if (controller.mediaItemCount == listToPlay.size) {
            val sz = listToPlay.size
            if (sz > 0) {
                if (lastSentQueueList == listToPlay) {
                    queueMatches = true
                } else if (controller.getMediaItemAt(0).mediaId == listToPlay[0].id.toString() &&
                    controller.getMediaItemAt(sz - 1).mediaId == listToPlay[sz - 1].id.toString() &&
                    controller.getMediaItemAt(sz / 2).mediaId == listToPlay[sz / 2].id.toString() && lastSentQueueList.isEmpty()
                ) {
                    queueMatches = true
                }

            } else {
                queueMatches = true
            }
        }

        val index = listToPlay.indexOfFirst { it.id == effectiveSong.id }.coerceAtLeast(0)
        val startPos = if (initialPositionMs != null && initialPositionMs > 0L) initialPositionMs else androidx.media3.common.C.TIME_UNSET
        if (initialPositionMs == null || initialPositionMs == 0L) {
            lastCountedSongId = null
        }

        if (!queueMatches) {
            if (cancelLoaderOnNewQueue) {
                playlistLoadGeneration.incrementAndGet()
                _isPlaylistQueueLoading.value = false
            }
            val mediaItems = listToPlay.map { s -> buildSongMediaItem(s) }

            controller.setMediaItems(mediaItems, index, startPos)
            lastSentQueueList = listToPlay
            controller.prepare()
        } else {
            if (index >= 0) {
                controller.seekTo(index, startPos)
            }
        }

        if (index >= 0) {
            controller.play()
        }
    }

    fun dismissPlayer() {
        userPreferredVideoMode = false
        val controller = mediaController
        try {
            controller?.pause()
            controller?.stop()
            controller?.clearMediaItems()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        releaseVideoPlayer()
        _currentSong.value = null
        _isPlaying.value = false
        _currentPosition.value = 0L
        forceSyncToFirebase(isAutoPeriodic = false)
    }

    fun playPause() {
        if (shouldBlockGuestPlayback()) {
            Toast.makeText(appContext ?: com.musicplayer.lytrix.LytrixApplication.instance, "Only the host can control playback in Listen Together", Toast.LENGTH_SHORT).show()
            return
        }
        val current = _currentSong.value
        val is16x9 = current != null && isSong16by9(current)
        if (_isVideoModeActive.value && !is16x9) {
            setVideoPlayIntent(!_isPlaying.value)
            return
        }
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
            if (_isVideoModeActive.value && is16x9) {
                videoPlayer?.playWhenReady = false
            }
        } else {
            controller.play()
            if (_isVideoModeActive.value && is16x9) {
                videoPlayer?.playWhenReady = true
            }
        }

        forceSyncToFirebase(isAutoPeriodic = false)
    }

    /** Tears down any active video session and skips forward or backward cleanly on audio. */
    private fun skipInQueue(forward: Boolean) {
        if (shouldBlockGuestPlayback()) {
            Toast.makeText(appContext ?: com.musicplayer.lytrix.LytrixApplication.instance, "Only the host can control playback in Listen Together", Toast.LENGTH_SHORT).show()
            return
        }
        val shouldKeepPlaying = (_isVideoModeActive.value || _isVideoHandoffPending.value) &&
            (_isPlaying.value || videoPlayer?.playWhenReady == true || mediaController?.playWhenReady == true)
        com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
        isVideoTrackDisabledInBackground = false
        _isVideoModeActive.value = false
        _isVideoHandoffPending.value = false
        cancelVideoHandoff()
        releaseVideoPlayer()
        _currentPosition.value = 0L
        _duration.value = 0L
        clearNowPlayingRecommendations()
        val controller = mediaController ?: return
        if (forward) {
            if (controller.hasNextMediaItem()) {
                controller.seekToNext()
            } else {
                controller.seekTo(0, 0)
            }
        } else {
            if (controller.hasPreviousMediaItem()) {
                controller.seekToPrevious()
            } else if (controller.mediaItemCount > 0) {
                controller.seekTo(controller.mediaItemCount - 1, 0)
            }
        }
        if (shouldKeepPlaying) {
            // In 1:1 video mode the audio controller was paused while videoPlayer played sound;
            // explicitly resume audio playback so the next/previous track never stalls paused.
            if (controller.volume <= 0.01f && com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain > 0.05f) {
                controller.volume = com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain
            }
            controller.play()
            _isPlaying.value = true
        } else {
            val ctx = appContext
            val keepPaused = ctx != null && com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences
                .read(ctx).keepPausedOnSongChange
            if (keepPaused && !_isPlaying.value && !controller.playWhenReady) {
                controller.pause()
            }
        }
    }

    fun skipNext() = skipInQueue(forward = true)

    fun skipPrevious() = skipInQueue(forward = false)

    fun seekTo(positionMs: Long) {
        if (shouldBlockGuestPlayback()) {
            Toast.makeText(appContext ?: com.musicplayer.lytrix.LytrixApplication.instance, "Only the host can control playback in Listen Together", Toast.LENGTH_SHORT).show()
            return
        }
        val current = _currentSong.value
        val is16x9 = current != null && isSong16by9(current)
        if (_isVideoModeActive.value && !is16x9) {
            videoPlayer?.seekTo(positionMs)
            _currentPosition.value = positionMs
            forceSyncToFirebase(isAutoPeriodic = false)
            return
        }
        _currentPosition.value = positionMs
        mediaController?.seekTo(positionMs)
        if (_isVideoModeActive.value && is16x9) {
            videoPlayer?.seekTo(positionMs)
        }
        forceSyncToFirebase(isAutoPeriodic = false)
        forceSyncToMetro(PlaybackActions.SEEK)
    }

    fun toggleShuffle() {
        if (shouldBlockGuestPlayback()) return
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun playSongsInOrder(songs: List<Song>) {
        if (songs.isEmpty()) return
        if (shouldBlockGuestPlayback()) return
        mediaController?.shuffleModeEnabled = false
        playSong(songs.first(), contextList = songs)
    }

    fun shuffleAndPlaySongs(songs: List<Song>) {
        if (songs.isEmpty()) return
        if (shouldBlockGuestPlayback()) return
        val startSong = songs.random()
        mediaController?.shuffleModeEnabled = true
        playSong(startSong, contextList = songs)
    }

    override fun onCleared() {
        try {
            syncJob?.cancel()
            detachRoomListeners()
            networkListener?.let {
                com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
                    .getReference(".info/connected").removeEventListener(it)
            }
            networkListener = null
            playerListener?.let { mediaController?.removeListener(it) }
            playerListener = null
        } catch (e: Throwable) { e.printStackTrace() }

        stopProgressPoll()
        onlineLikedPrefsListener?.let { listener ->
            appContext?.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
                ?.unregisterOnSharedPreferenceChangeListener(listener)
        }
        onlineLikedPrefsListener = null
        com.musicplayer.lytrix.service.PlaybackService.clearExternalVideoCallbacks()
        if (com.musicplayer.lytrix.service.PlaybackService.isServiceKeepingVideoAlive()) {
            // Preserve background video playback across Activity reclamation (e.g. heavy gaming)
            detachViewModelVideoListener()
        } else {
            releaseVideoPlayer()
        }
        try {
            metroManager.shutdown()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        runCatching { metroSleepTimer.onDestroy() }
        try {
            controllerFuture?.let { MediaController.releaseFuture(it) }
        } catch (e: IllegalArgumentException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        controllerFuture = null
        mediaController = null
        if (activeInstance == this) {
            activeInstance = null
        }
        super.onCleared()
    }

    fun toggleRepeat() {
        if (shouldBlockGuestPlayback()) return
        val controller = mediaController ?: return
        controller.repeatMode = nextRepeatMode(controller.repeatMode)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    internal val _recentSongIds = MutableStateFlow<List<Long>>(emptyList())
    val recentSongIds: StateFlow<List<Long>> = _recentSongIds.asStateFlow()
    private val _onlineHistory = MutableStateFlow<List<com.musicplayer.lytrix.db.OnlineHistoryEntity>>(emptyList())
    val onlineHistory: StateFlow<List<com.musicplayer.lytrix.db.OnlineHistoryEntity>> = _onlineHistory.asStateFlow()
    internal val _mostPlayedSongIds = MutableStateFlow<List<Long>>(emptyList())
    val mostPlayedSongIds: StateFlow<List<Long>> = _mostPlayedSongIds.asStateFlow()
    internal val _playCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val playCounts: StateFlow<Map<Long, Int>> = _playCounts.asStateFlow()
    private val _playlists =
        MutableStateFlow<List<com.musicplayer.lytrix.db.PlaylistEntity>>(emptyList())
    val playlists: StateFlow<List<com.musicplayer.lytrix.db.PlaylistEntity>> =
        combine(_playlists, _searchQuery, _songsList) { lists, query, allSongs ->
            if (query.isBlank()) {
                lists
            } else {
                lists.filter { playlist ->
                    playlist.name.contains(query, ignoreCase = true) ||
                            playlist.songIds.any { id ->
                                allSongs.find { it.id == id }?.title?.contains(
                                    query,
                                    ignoreCase = true
                                ) == true
                            }
                }
            }

        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val likedPlaylistVisible: StateFlow<Boolean> =
        combine(_searchQuery, _favoriteSongIds, _songsList) { query, ids, songs ->
            query.isBlank() || "liked songs".contains(
                query,
                true
            ) || ids.any { id -> songs.find { it.id == id }?.title?.contains(query, true) == true }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val recentPlaylistVisible: StateFlow<Boolean> =
        combine(_searchQuery, _recentSongIds, _songsList) { query, ids, songs ->
            query.isBlank() || "recently played".contains(
                query,
                true
            ) || ids.any { id -> songs.find { it.id == id }?.title?.contains(query, true) == true }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val mostPlayedPlaylistVisible: StateFlow<Boolean> =
        combine(_searchQuery, _mostPlayedSongIds, _songsList) { query, ids, songs ->
            query.isBlank() || "most played".contains(
                query,
                true
            ) || ids.any { id -> songs.find { it.id == id }?.title?.contains(query, true) == true }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _playlistSongIdsMap = MutableStateFlow<Map<Long, List<Long>>>(emptyMap())
    val playlistSongIdsMap: StateFlow<Map<Long, List<Long>>> = _playlistSongIdsMap.asStateFlow()

    fun createPlaylist(name: String) {
        val context = appContext ?: return
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
            dao.insertPlaylist(com.musicplayer.lytrix.db.PlaylistEntity(name = clean))
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        val context = appContext ?: return
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
            dao.renamePlaylist(playlistId, clean)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        val context = appContext ?: return
        com.musicplayer.lytrix.utils.LocalPlaylistCoverStore.removeCover(context, playlistId)
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
            dao.deletePlaylistCrossRefs(playlistId)
            val playlist = dao.getPlaylistById(playlistId)
            if (playlist != null) {
                dao.deletePlaylist(playlist)
            }
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val context = appContext ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
            dao.insertPlaylistSongCrossRef(
                com.musicplayer.lytrix.db.PlaylistSongCrossRef(
                    playlistId = playlistId,
                    songId = songId
                )
            )
            val cur = dao.getPlaylistById(playlistId)
            cur?.let { dao.updatePlaylist(it.copy(songCount = it.songCount + 1)) }
        }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        val context = appContext ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
            songIds.forEach { id ->
                dao.insertPlaylistSongCrossRef(
                    com.musicplayer.lytrix.db.PlaylistSongCrossRef(
                        playlistId = playlistId,
                        songId = id
                    )
                )
            }

            val cur = dao.getPlaylistById(playlistId)
            cur?.let { dao.updatePlaylist(it.copy(songCount = it.songCount + songIds.size)) }
        }
    }

    fun reorderPlaylist(playlistId: Long, songIds: List<Long>) {
        val context = appContext ?: return
        viewModelScope.launch(Dispatchers.IO) {
            com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
                .reorderPlaylistSongs(playlistId, songIds)
        }
    }

    fun reorderFavorites(songIds: List<Long>) {
        val context = appContext ?: return
        viewModelScope.launch(Dispatchers.IO) {
            com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).songMetadataDao()
                .reorderFavoriteSongs(songIds)
        }
    }

    fun removeSongsFromPlaylist(playlistId: Long, songIds: List<Long>) {
        val context = appContext ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
            dao.removeSongsFromPlaylist(playlistId, songIds)
            val cur = dao.getPlaylistById(playlistId)
            cur?.let {
                dao.updatePlaylist(
                    it.copy(
                        songCount = maxOf(
                            0,
                            it.songCount - songIds.size
                        )
                    )
                )
            }
        }
    }

    fun getPlaylistSongsFlow(playlistId: Long): kotlinx.coroutines.flow.Flow<List<Long>> {
        val context = appContext ?: return kotlinx.coroutines.flow.emptyFlow()
        val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
        return dao.getPlaylistCrossRefs(playlistId).map { crossRefs -> crossRefs.map { it.songId } }
    }

    // Lytrix Tempo & Pitch + Sleep Timer state/controller
    var currentPlaybackSpeed = kotlinx.coroutines.flow.MutableStateFlow(1.0f)
    var currentPlaybackPitch = kotlinx.coroutines.flow.MutableStateFlow(1.0f)
    var currentPlaybackPitchSemitones = kotlinx.coroutines.flow.MutableStateFlow(0)
    var currentSleepTimerMinutes = kotlinx.coroutines.flow.MutableStateFlow(0)
    var playLastSongToEnd = kotlinx.coroutines.flow.MutableStateFlow(false)

    private val metroSleepTimerPlayer = object : com.musicplayer.lytrix.playback.SleepTimerPlayer {
        override val isAvailable: Boolean
            get() = mediaController != null || videoPlayer != null
        override val currentPositionMs: Long
            get() = livePosition()
        override val durationMs: Long
            get() = _duration.value
        override val playbackProgress: kotlinx.coroutines.flow.Flow<Pair<Long, Long>> =
            kotlinx.coroutines.flow.combine(_currentPosition, _duration) { pos, dur -> pos to dur }
        override var pauseAtEndOfMediaItems: Boolean = false
            set(value) {
                field = value
                com.musicplayer.lytrix.service.PlaybackService.setPauseAtEndOfMediaItems(value)
            }

        override fun pause() {
            viewModelScope.launch(Dispatchers.Main) {
                if (_isVideoModeActive.value && is1to1VideoActiveNow()) {
                    videoPlayer?.playWhenReady = false
                    videoPlayer?.pause()
                }
                mediaController?.pause()
                com.musicplayer.lytrix.service.PlaybackService.pauseIfPlaying()
                _isPlaying.value = false
                currentSleepTimerMinutes.value = 0
                playLastSongToEnd.value = false
            }
        }

        override fun cancelCrossfadeTransition() {}

        override fun setSleepTimerGain(gain: Float) {
            com.musicplayer.lytrix.service.PlaybackService.setSleepTimerGain(gain)
        }
    }

    internal val metroSleepTimer = com.musicplayer.lytrix.playback.MetroSleepTimerController(
        scope = viewModelScope,
        player = metroSleepTimerPlayer,
    )

    val sleepTimerState: StateFlow<com.musicplayer.lytrix.playback.SleepTimerState> = metroSleepTimer.state

    fun startSleepTimer(durationMs: Long, fadeOut: Boolean, finishCurrentSong: Boolean) {
        currentSleepTimerMinutes.value = ((durationMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
        playLastSongToEnd.value = finishCurrentSong
        metroSleepTimer.start(durationMs, fadeOut, finishCurrentSong)
    }

    fun stopSleepTimerAfterCurrentSong(fadeOut: Boolean) {
        currentSleepTimerMinutes.value = 1
        playLastSongToEnd.value = true
        metroSleepTimer.stopAfterCurrentSong(fadeOut)
    }

    fun cancelSleepTimer() {
        currentSleepTimerMinutes.value = 0
        playLastSongToEnd.value = false
        metroSleepTimer.cancel()
    }

    fun setSleepTimer(minutes: Int, playLastOneToEnd: Boolean) {
        if (minutes <= 0) {
            cancelSleepTimer()
        } else {
            startSleepTimer(minutes * 60_000L, fadeOut = false, finishCurrentSong = playLastOneToEnd)
        }
    }

    fun setPlaybackSpeed(speed: Float, immediate: Boolean = false) {
        if (!speed.isFinite()) return
        val clampedSpeed = kotlin.math.round(speed.coerceIn(0.5f, 2.0f) * 100f) / 100f
        currentPlaybackSpeed.value = clampedSpeed
        if (immediate) {
            commitPlaybackParametersNow()
        }
    }

    fun setPlaybackPitch(pitch: Float, immediate: Boolean = false) {
        if (!pitch.isFinite()) return
        val clampedPitch = pitch.coerceIn(0.5f, 2.0f)
        currentPlaybackPitch.value = clampedPitch
        currentPlaybackPitchSemitones.value = kotlin.math.round(
            com.musicplayer.lytrix.ui.component.lytrixPlaybackPitchToSemitones(clampedPitch)
        ).toInt().coerceIn(-12, 12)
        if (immediate) {
            commitPlaybackParametersNow()
        }
    }

    fun commitPlaybackParametersNow() {
        applyPlaybackParametersNow()
    }

    fun setPlaybackPitchSemitones(semitones: Int) {
        val clamped = semitones.coerceIn(-12, 12)
        currentPlaybackPitchSemitones.value = clamped
        currentPlaybackPitch.value = com.musicplayer.lytrix.ui.component.lytrixSemitonesToPlaybackPitch(clamped.toFloat())
        commitPlaybackParametersNow()
    }

    fun setTempoAndPitch(speed: Float, semitones: Int) {
        val clampedSpeed = kotlin.math.round(speed.coerceIn(0.5f, 2.0f) * 100f) / 100f
        val clampedSemitones = semitones.coerceIn(-12, 12)
        currentPlaybackSpeed.value = clampedSpeed
        currentPlaybackPitchSemitones.value = clampedSemitones
        currentPlaybackPitch.value = com.musicplayer.lytrix.ui.component.lytrixSemitonesToPlaybackPitch(clampedSemitones.toFloat())
        commitPlaybackParametersNow()
    }

    private fun applyPlaybackParametersNow() {
        val speed = currentPlaybackSpeed.value.coerceIn(0.5f, 2.0f)
        val pitch = currentPlaybackPitch.value.coerceIn(0.5f, 2.0f)
        val params = androidx.media3.common.PlaybackParameters(speed, pitch)
        com.musicplayer.lytrix.service.PlaybackService.setTempoAndPitch(speed, pitch)
        if (com.musicplayer.lytrix.service.PlaybackService.activeInstance == null) {
            mediaController?.let { controller ->
                val prev = controller.playbackParameters
                val pitchChanged = kotlin.math.abs(prev.pitch - params.pitch) > 0.0001f
                val speedChanged = kotlin.math.abs(prev.speed - params.speed) > 0.0001f
                if (pitchChanged || speedChanged) {
                    controller.playbackParameters = params
                    if (pitchChanged && controller.mediaItemCount > 0) {
                        controller.seekTo(controller.currentPosition.coerceAtLeast(0L))
                    }
                }
            }
        }
        videoPlayer?.let { vp ->
            try {
                val prev = vp.playbackParameters
                val pitchChanged = kotlin.math.abs(prev.pitch - params.pitch) > 0.0001f
                val speedChanged = kotlin.math.abs(prev.speed - params.speed) > 0.0001f
                if (pitchChanged || speedChanged) {
                    vp.playbackParameters = params
                    if (pitchChanged &&
                        vp.mediaItemCount > 0 &&
                        (vp.playbackState == Player.STATE_READY || vp.playbackState == Player.STATE_BUFFERING)
                    ) {
                        vp.seekTo(vp.currentPosition.coerceAtLeast(0L))
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun extractColorsAndAccent(context: Context, song: Song) {
        val artModel: Any? = resolveExistingLocalArtworkFile(context, song)
            ?: song.albumArtUriString?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        if (artModel == null) {
            _paletteAccentColor.value = generateFallbackColor(song.title)
            return
        }

        viewModelScope.launch {
            try {
                val loader = context.imageLoader
                val request = coil.request.ImageRequest.Builder(context)
                    .data(artModel)
                    .size(200)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                if (result is coil.request.SuccessResult) {
                    val drawable = result.drawable
                    if (drawable is android.graphics.drawable.BitmapDrawable) {
                        val bitmap = drawable.bitmap
                        androidx.palette.graphics.Palette.from(bitmap).generate { palette ->
                            val vibrant = palette?.vibrantSwatch?.rgb
                            val dominant = palette?.dominantSwatch?.rgb
                            val lightVibrant = palette?.lightVibrantSwatch?.rgb
                            val darkVibrant = palette?.darkVibrantSwatch?.rgb
                            val muted = palette?.mutedSwatch?.rgb
                            val colorInt = vibrant ?: dominant ?: lightVibrant ?: darkVibrant ?: muted
                            _paletteAccentColor.value = if (colorInt != null) {
                                Color(colorInt)
                            } else {
                                generateFallbackColor(song.title)
                            }
                        }

                    } else {
                        _paletteAccentColor.value = generateFallbackColor(song.title)
                    }

                } else {
                    _paletteAccentColor.value = generateFallbackColor(song.title)
                }

            } catch (e: Exception) {
                _paletteAccentColor.value = generateFallbackColor(song.title)
            }
        }
    }

    private fun generateFallbackColor(text: String): Color {
        val hash = text.hashCode()
        val hue = (((hash and 0xFF) / 255f) * 360f)
        val h = hue / 60f
        val c = 0.85f * 0.75f
        val x = c * (1 - kotlin.math.abs((h % 2) - 1))
        val m = 0.85f - c
        val (r, g, b) = when (h.toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(r + m, g + m, b + m, 1f)
    }

    // 🔥 লাইক বাগ ফিক্স (Double Like Solution + Thumbnail Fix)

    fun isSongOnline(song: Song): Boolean {
        return song.filePath in listOf("ONLINE", "ONLINE_LYTRIX", "OFFLINE", "ONLINE_PODCAST", "OFFLINE_PODCAST", "ONLINE_RADIO") ||
                song.uriString.startsWith("http", ignoreCase = true) ||
                song.filePath?.startsWith("http", ignoreCase = true) == true
    }

    fun onlineLikeKey(song: Song): String {
        return song.originalId?.ifBlank { null } ?: song.id.toString()
    }

    internal val _currentMediaCategory = MutableStateFlow("MUSIC")
    val currentMediaCategory: StateFlow<String> = _currentMediaCategory.asStateFlow()

    fun setMediaCategory(category: String) {
        _currentMediaCategory.value = category
        appContext?.let { syncOnlineLikedState(it) }
    }

    fun getLikedPrefsNameForSong(song: Song?): String {
        if (song == null) return "online_liked_songs"
        val isAb = song.mediaType.equals("AUDIOBOOK", ignoreCase = true) ||
                song.filePath == "ONLINE_AUDIOBOOK" ||
                song.filePath == "OFFLINE_AUDIOBOOK" ||
                _currentMediaCategory.value.equals("AUDIOBOOK", ignoreCase = true) ||
                (song.album.contains("Audiobook", ignoreCase = true) && !song.album.equals("Podcast/Audiobook", ignoreCase = true))
        if (isAb) return "online_liked_audiobooks"

        val isPod = song.mediaType.equals("PODCAST", ignoreCase = true) ||
                song.filePath == "ONLINE_PODCAST" ||
                song.filePath == "OFFLINE_PODCAST" ||
                _currentMediaCategory.value.equals("PODCAST", ignoreCase = true) ||
                (song.album.contains("Podcast", ignoreCase = true) && !song.album.equals("Podcast/Audiobook", ignoreCase = true))
        if (isPod) return "online_liked_podcasts"

        return "online_liked_songs"
    }

    fun syncOnlineLikedState(context: Context) {
        val current = _currentSong.value
        val isRadio = current?.filePath == com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH ||
            _currentMediaCategory.value.equals("RADIO", ignoreCase = true)
        if (isRadio) {
            viewModelScope.launch(Dispatchers.IO) {
                val favIds = runCatching {
                    liveRadioRepository.favorites().mapTo(hashSetOf()) { it.uuid }
                }.getOrDefault(emptySet())
                withContext(Dispatchers.Main) {
                    _onlineLikedIds.value = favIds
                }
            }
            return
        }
        val prefName = getLikedPrefsNameForSong(current)
        val prefs = context.applicationContext.getSharedPreferences(prefName, Context.MODE_PRIVATE)
        _onlineLikedIds.value = prefs.getStringSet("liked_ids", emptySet())?.toSet() ?: emptySet()
    }

    private var radioFavoritesObserverStarted = false

    private fun initOnlineLikedObserver(context: Context) {
        syncOnlineLikedState(context)
        if (!radioFavoritesObserverStarted) {
            radioFavoritesObserverStarted = true
            viewModelScope.launch {
                liveRadioRepository.observeFavorites().collect { favorites ->
                    val current = _currentSong.value
                    val isRadio = current?.filePath == com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH ||
                        current?.mediaType.equals(com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE, ignoreCase = true) ||
                        _currentMediaCategory.value.equals("RADIO", ignoreCase = true)
                    if (isRadio) {
                        _onlineLikedIds.value = favorites.mapTo(hashSetOf()) { it.uuid }
                        com.musicplayer.lytrix.service.PlaybackService.notifyFavoriteStateChanged()
                        appContext?.let { ctx ->
                            com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(ctx, immediate = true)
                        }
                    }
                }
            }
        }
        if (onlineLikedPrefsListener == null) {
            val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
                if (key == "liked_ids") {
                    _onlineLikedIds.value = p.getStringSet("liked_ids", emptySet())?.toSet() ?: emptySet()
                }
            }
            onlineLikedPrefsListener = listener
            val pMusic = context.applicationContext.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
            val pPod = context.applicationContext.getSharedPreferences("online_liked_podcasts", Context.MODE_PRIVATE)
            val pAb = context.applicationContext.getSharedPreferences("online_liked_audiobooks", Context.MODE_PRIVATE)
            pMusic.registerOnSharedPreferenceChangeListener(listener)
            pPod.registerOnSharedPreferenceChangeListener(listener)
            pAb.registerOnSharedPreferenceChangeListener(listener)
        }
    }

    fun toggleFavorite(songId: Long) {
        val context = appContext ?: return
        val currentSongPlay = _currentSong.value?.takeIf { it.id == songId } ?: _songsList.value.find { it.id == songId } ?: _currentSong.value ?: return
        val isCloudSong = isSongOnline(currentSongPlay)
        if (isCloudSong) {
            val isRadio = currentSongPlay.filePath == com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH ||
                currentSongPlay.mediaType.equals(com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE, ignoreCase = true)
            if (isRadio) {
                val uuid = currentSongPlay.originalId?.ifBlank { null } ?: onlineLikeKey(currentSongPlay)
                val safeRemoteArt = currentSongPlay.albumArtUriString
                    ?.takeUnless { it.startsWith("file://", ignoreCase = true) || it.startsWith("content://", ignoreCase = true) }
                    ?.takeIf(com.musicplayer.lytrix.feature.radio.RadioUrlPolicy::isAllowed)
                    .orEmpty()
                val cachedStation = _currentLiveRadioStation.value?.takeIf { it.uuid.equals(uuid, ignoreCase = true) }
                    ?: liveRadioQueueStations[uuid]
                viewModelScope.launch {
                    val existingSaved = withContext(Dispatchers.IO) {
                        liveRadioRepository.favorites().firstOrNull { it.uuid.equals(uuid, ignoreCase = true) }
                            ?: liveRadioRepository.recent().firstOrNull { it.uuid.equals(uuid, ignoreCase = true) }
                    }
                    val station = cachedStation ?: existingSaved ?: com.musicplayer.lytrix.feature.radio.RadioStation(
                        uuid = uuid,
                        name = currentSongPlay.title,
                        streamUrl = currentSongPlay.uriString,
                        resolvedStreamUrl = currentSongPlay.uriString,
                        faviconUrl = safeRemoteArt,
                        homepageUrl = "",
                        country = currentSongPlay.artist,
                        countryCode = currentSongPlay.channelId.orEmpty(),
                        language = "",
                        tags = emptyList(),
                        codec = "",
                        bitrateKbps = 0,
                        votes = 0,
                        clickCount = 0,
                        lastCheckOk = true,
                    )
                    val isCurrentlyFav = _onlineLikedIds.value.any { it.equals(uuid, ignoreCase = true) }
                    val updated = liveRadioRepository.setFavorite(station, !isCurrentlyFav)
                    _onlineLikedIds.value = updated.mapTo(hashSetOf()) { it.uuid }
                    com.musicplayer.lytrix.service.PlaybackService.notifyFavoriteStateChanged()
                    com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(context, immediate = true)
                    Toast.makeText(
                        context,
                        if (!isCurrentlyFav) "Saved to Favorite Stations" else "Removed from Favorite Stations",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                return
            }
            val targetPref = getLikedPrefsNameForSong(currentSongPlay)
            val prefs = context.getSharedPreferences(targetPref, Context.MODE_PRIVATE)
            val oldSet = prefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
            val newSet = java.util.HashSet<String>(oldSet)
            val songIdStr = onlineLikeKey(currentSongPlay)
            val isLikedNow: Boolean
            if (newSet.contains(songIdStr)) {
                newSet.remove(songIdStr)
                isLikedNow = false
                _onlineLikedIds.value = newSet.toSet()
                prefs.edit()
                    .remove("song_data_$songIdStr")
                    .remove("podcast_data_$songIdStr")
                    .remove("audiobook_data_$songIdStr")
                    .putStringSet("liked_ids", newSet)
                    .apply()
            } else {
                newSet.add(songIdStr)
                isLikedNow = true
                _onlineLikedIds.value = newSet.toSet()
                val jsonObj = org.json.JSONObject()
                jsonObj.put("id", songIdStr)
                jsonObj.put("title", currentSongPlay.title)
                jsonObj.put("title_original", currentSongPlay.title)
                jsonObj.put("name", currentSongPlay.title)
                jsonObj.put("subtitle", currentSongPlay.artist)
                jsonObj.put("artist", currentSongPlay.artist)
                jsonObj.put("publisher", currentSongPlay.artist)
                jsonObj.put("image", currentSongPlay.albumArtUriString ?: "")
                jsonObj.put("imageUrl", currentSongPlay.albumArtUriString ?: "")
                jsonObj.put("image_url", currentSongPlay.albumArtUriString ?: "")
                jsonObj.put("url", currentSongPlay.uriString)
                jsonObj.put("downloadUrl", currentSongPlay.uriString)
                jsonObj.put("stream_url", currentSongPlay.uriString)
                jsonObj.put("audio", currentSongPlay.uriString)
                currentSongPlay.channelId?.let { jsonObj.put("channelId", it) }
                prefs.edit()
                    .putString("song_data_$songIdStr", jsonObj.toString())
                    .putString("podcast_data_$songIdStr", jsonObj.toString())
                    .putString("audiobook_data_$songIdStr", jsonObj.toString())
                    .putStringSet("liked_ids", newSet)
                    .commit()
            }
            val toastMsg = when (targetPref) {
                "online_liked_podcasts" -> if (isLikedNow) "Saved to Liked Podcasts" else "Removed from Liked Podcasts"
                "online_liked_audiobooks" -> if (isLikedNow) "Saved to Liked Audiobooks" else "Removed from Liked Audiobooks"
                else -> if (isLikedNow) "Saved to Cloud Likes" else "Removed from Cloud Likes"
            }
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
            if (targetPref == "online_liked_songs" && songIdStr.startsWith("spotify_")) {
                com.musicplayer.lytrix.spotify.likes.SpotifyLikeOutbox.enqueue(context, songIdStr, isLikedNow)
                viewModelScope.launch(Dispatchers.IO) {
                    com.musicplayer.lytrix.spotify.SpotifyRepository.syncSingleLikeToYouTube(
                        context = context,
                        spotifyTrackId = songIdStr,
                        title = currentSongPlay.title,
                        artist = currentSongPlay.artist,
                        liked = isLikedNow,
                    )
                }
            } else if (targetPref == "online_liked_songs") {
                viewModelScope.launch(Dispatchers.IO) {
                    com.musicplayer.lytrix.sync.YtmSyncMutations.syncSongLike(
                        context = context,
                        songId = songIdStr,
                        liked = isLikedNow,
                        imageUrl = currentSongPlay.albumArtUriString.orEmpty(),
                        mediaUrl = currentSongPlay.uriString,
                    )
                }
            }
            performSilentSync(context)
            com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(context, immediate = true)
            com.musicplayer.lytrix.service.PlaybackService.notifyFavoriteStateChanged()
        } else {
            // যদি লোকাল গান হয়, তবে আগের মতোই লোকাল ডাটাবেসে সেভ হবে
            viewModelScope.launch(Dispatchers.IO) {
                val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).songMetadataDao()
                val existing = dao.getMetadata(songId)
                if (existing != null) {
                    dao.updateFavorite(songId, !existing.isFavorite)
                } else {
                    dao.insertOrUpdate(
                        com.musicplayer.lytrix.db.SongMetadataEntity(
                            songId = songId,
                            isFavorite = true
                        )
                    )
                }
                com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(context, immediate = true)
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    com.musicplayer.lytrix.service.PlaybackService.notifyFavoriteStateChanged()
                }
            }
        }
    }

    fun setPlayerTheme(theme: String) {
        val context = appContext ?: return
        viewModelScope.launch(Dispatchers.IO) {
            com.musicplayer.lytrix.db.ThemePreferencesManager(context).savePlayerTheme(theme)
        }
    }

    private fun queryDisplayNameAndData(context: Context, uri: android.net.Uri): Pair<String?, String?> {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, android.provider.MediaStore.MediaColumns.DATA),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val dn = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.DISPLAY_NAME).let { if (it >= 0) cursor.getString(it) else null }
                    val data = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.DATA).let { if (it >= 0) cursor.getString(it) else null }
                    dn to data
                } else null
            }
        }.getOrNull() ?: (null to null)
    }

    private fun applyRenamedSongInMemory(songId: Long, newTitle: String, newFilePath: String?, newUriString: String? = null) {
        val updateSong: (Song) -> Song = { s ->
            if (s.id == songId) {
                s.copy(
                    title = newTitle,
                    filePath = newFilePath ?: s.filePath,
                    uriString = newUriString ?: s.uriString
                )
            } else s
        }
        _songsList.value = _songsList.value.map(updateSong)
        _currentQueueList.value = _currentQueueList.value.map(updateSong)
        _currentSong.value?.let { cur ->
            if (cur.id == songId) {
                _currentSong.value = updateSong(cur)
            }
        }
    }

    fun onExternalMediaRenamed(mediaId: Long, newTitle: String, newFilePath: String?) {
        applyRenamedSongInMemory(mediaId, newTitle, newFilePath)
    }

    suspend fun renameSongDetailed(
        songId: Long,
        newName: String
    ): com.musicplayer.lytrix.utils.MediaFileOps.RenameResult {
        val context = appContext ?: return com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed("App context unavailable")
        val sanitized = com.musicplayer.lytrix.utils.MediaFileOps.sanitizeMediaFileName(newName)
        if (sanitized.isEmpty()) {
            return com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed("Please enter a valid name")
        }

        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val song = _songsList.value.find { it.id == songId }
                ?: return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed("Song not found")

            val contentUri = when {
                song.uriString.startsWith("content://", ignoreCase = true) -> android.net.Uri.parse(song.uriString)
                else -> android.content.ContentUris.withAppendedId(
                    if (song.isVideo) android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    else android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    kotlin.math.abs(songId)
                )
            }

            val (queriedDisplayName, queriedData) = if (contentUri.scheme.equals("content", ignoreCase = true)) {
                queryDisplayNameAndData(context, contentUri)
            } else {
                null to null
            }
            val currentPath = song.filePath?.takeIf { it.isNotBlank() } ?: queriedData
            val extensionSource = queriedDisplayName?.takeIf { it.isNotBlank() } ?: currentPath
            val cleanTitle = com.musicplayer.lytrix.utils.MediaFileOps.stripExtensionIfMatching(sanitized, extensionSource)
            val newDisplayName = com.musicplayer.lytrix.utils.MediaFileOps.buildRenamedFileName(cleanTitle, extensionSource)

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
                contentUri.scheme.equals("content", ignoreCase = true)
            ) {
                try {
                    val values = android.content.ContentValues().apply {
                        put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, newDisplayName)
                        put(android.provider.MediaStore.MediaColumns.TITLE, cleanTitle)
                    }
                    val rowsUpdated = context.contentResolver.update(contentUri, values, null, null)
                    val (afterDisplayName, afterData) = queryDisplayNameAndData(context, contentUri)
                    val verifiedOnDisk = rowsUpdated > 0 ||
                        afterDisplayName.equals(newDisplayName, ignoreCase = true)
                    if (!verifiedOnDisk) {
                        return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed(
                            "Could not rename file (name may already exist)"
                        )
                    }
                    val resolvedDisplayName = afterDisplayName?.takeIf { it.isNotBlank() } ?: newDisplayName
                    val newFilePath = afterData?.takeIf { it.isNotBlank() }
                        ?: com.musicplayer.lytrix.utils.MediaFileOps.replaceFileNameInPath(currentPath, resolvedDisplayName)

                    com.musicplayer.lytrix.utils.CustomMediaTitleStore.save(
                        context = context,
                        mediaId = songId,
                        title = cleanTitle,
                        expectedDisplayName = resolvedDisplayName
                    )
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        applyRenamedSongInMemory(songId, cleanTitle, newFilePath)
                    }
                    return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Success(cleanTitle, newFilePath)
                } catch (e: SecurityException) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                        val pendingIntent = android.provider.MediaStore.createWriteRequest(
                            context.contentResolver,
                            listOf(contentUri)
                        )
                        return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.NeedsWritePermission(pendingIntent.intentSender)
                    }
                    if (e is android.app.RecoverableSecurityException) {
                        return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.NeedsWritePermission(
                            e.userAction.actionIntent.intentSender
                        )
                    }
                    return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed("Permission required to rename this file")
                } catch (e: Exception) {
                    e.printStackTrace()
                    return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed(
                        e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Rename failed"
                    )
                }
            }

            // Legacy Android 9 (P) & direct file:// fallback
            try {
                val rawPath = currentPath ?: song.uriString.removePrefix("file://")
                val oldFile = java.io.File(rawPath)
                if (!oldFile.exists()) {
                    return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed("Audio file not found on storage")
                }
                val newFile = java.io.File(oldFile.parentFile, newDisplayName)
                if (newFile.exists() && newFile.canonicalPath != oldFile.canonicalPath) {
                    return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed("A file with this name already exists")
                }
                if (oldFile.renameTo(newFile)) {
                    android.media.MediaScannerConnection.scanFile(
                        context,
                        arrayOf(oldFile.absolutePath, newFile.absolutePath),
                        null,
                        null
                    )
                    com.musicplayer.lytrix.utils.CustomMediaTitleStore.save(
                        context = context,
                        mediaId = songId,
                        title = cleanTitle,
                        expectedDisplayName = newFile.name
                    )
                    val updatedUri = if (song.uriString.startsWith("file://")) "file://${newFile.absolutePath}" else song.uriString
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        applyRenamedSongInMemory(songId, cleanTitle, newFile.absolutePath, updatedUri)
                    }
                    return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Success(cleanTitle, newFile.absolutePath)
                }
                return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed("Storage did not allow renaming this file")
            } catch (e: Exception) {
                e.printStackTrace()
                return@withContext com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed(
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Rename failed"
                )
            }
        }
    }

    suspend fun renameSong(songId: Long, newName: String): android.content.IntentSender? {
        return when (val result = renameSongDetailed(songId, newName)) {
            is com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.NeedsWritePermission -> result.intentSender
            else -> null
        }
    }

    private fun removeSongsFromLocalStateAndQueue(songIds: Set<Long>) {
        if (songIds.isEmpty()) return
        _songsList.value = _songsList.value.filterNot { songIds.contains(it.id) }
        val wasCurrentRemoved = _currentSong.value?.id?.let { songIds.contains(it) } == true
        val remainingQueue = _currentQueueList.value.filterNot { songIds.contains(it.id) }
        _currentQueueList.value = remainingQueue
        if (wasCurrentRemoved) {
            val controller = mediaController
            if (controller != null) {
                if (remainingQueue.isNotEmpty() && controller.hasNextMediaItem()) {
                    controller.seekToNextMediaItem()
                } else {
                    controller.pause()
                    controller.clearMediaItems()
                    _currentSong.value = null
                    _isPlaying.value = false
                }
            } else {
                _currentSong.value = null
                _isPlaying.value = false
            }
        }
    }

    fun hideSongs(songIds: Set<Long>, showToast: Boolean = true) {
        val context = appContext ?: return
        if (songIds.isEmpty()) return
        val existingHidden = _hiddenSongIds.value.toHashSet()
        existingHidden.addAll(songIds)
        _hiddenSongIds.value = existingHidden.toList()
        removeSongsFromLocalStateAndQueue(songIds)

        viewModelScope.launch(Dispatchers.IO) {
            val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
            val hiddenDao = db.hiddenSongDao()
            val whitelistDao = db.whitelistSongDao()
            songIds.forEach { id ->
                hiddenDao.insertHiddenSong(com.musicplayer.lytrix.db.HiddenSongEntity(id))
                whitelistDao.removeWhitelistSong(id)
            }
            loadHiddenSongsDetailed()
            if (showToast) {
                withContext(Dispatchers.Main) {
                    val msg = if (songIds.size == 1) "Hidden 1 item" else "Hidden ${songIds.size} items"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Called on Android 10/11+ after the system MediaStore trash request (`createTrashRequest` / `IS_TRASHED=1`)
     * has ALREADY moved the selected files to Trash. Avoids double-trash failures and updates UI immediately.
     */
    fun onSongsTrashedBySystem(songIds: Set<Long>, showToast: Boolean = true) {
        val context = appContext ?: return
        if (songIds.isEmpty()) return
        // Keep CustomMediaTitleStore entries while in Trash so restoring keeps renamed titles!
        removeSongsFromLocalStateAndQueue(songIds)
        if (showToast) {
            val msg = if (songIds.size == 1) "Moved to Trash" else "Moved ${songIds.size} songs to Trash"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun deleteSongs(songIds: Set<Long>) {
        val context = appContext ?: return
        if (songIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val songsToDelete = _songsList.value.filter { songIds.contains(it.id) }
            val deletedIds = HashSet<Long>()
            songsToDelete.forEach { song ->
                try {
                    val uri = android.net.Uri.parse(song.uriString)
                    val path = song.filePath ?: ""
                    if (com.musicplayer.lytrix.utils.TrashManager.moveToTrash(
                            context,
                            uri,
                            path,
                            song.isVideo
                        )
                    ) {
                        deletedIds.add(song.id)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            withContext(Dispatchers.Main) {
                if (deletedIds.isNotEmpty()) {
                    removeSongsFromLocalStateAndQueue(deletedIds)
                    val msg = if (deletedIds.size == 1) "Moved to Trash" else "Moved ${deletedIds.size} songs to Trash"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not delete selected file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun addMultipleToPlaylist(playlistId: Long, songIds: Set<Long>) {
        val context = appContext ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).playlistDao()
            songIds.forEach { id ->
                dao.insertPlaylistSongCrossRef(
                    com.musicplayer.lytrix.db.PlaylistSongCrossRef(
                        playlistId = playlistId,
                        songId = id
                    )
                )
            }
        }
    }

    private fun extractYouTubeIdFromUri(uri: String?): String? {
        if (uri.isNullOrBlank()) return null
        if (!uri.contains("youtube.com") && !uri.contains("youtu.be")) return null
        val parsed = runCatching { android.net.Uri.parse(uri) }.getOrNull() ?: return null
        return (parsed.getQueryParameter("v") ?: parsed.lastPathSegment)?.takeIf { it.isNotBlank() }
    }

    private fun songCustomArtKey(song: Song): String =
        song.originalId?.takeIf { it.isNotBlank() } ?: song.id.toString()

    fun hasCustomAlbumArt(context: Context, song: Song): Boolean {
        val prefs = context.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
        return prefs.contains(songCustomArtKey(song)) || prefs.contains(song.id.toString())
    }

    fun getEffectiveYouTubeVideoId(context: Context, song: Song): String? {
        val rawOriginal = song.originalId?.takeIf { it.isNotBlank() }
        if (rawOriginal != null && rawOriginal.startsWith("spotify_")) {
            val matchPrefs = context.getSharedPreferences("youtube_match_overrides", Context.MODE_PRIVATE)
            return matchPrefs.getString("override_$rawOriginal", null)?.takeIf { !it.startsWith("spotify_") }
                ?: com.musicplayer.lytrix.spotify.SpotifyTrackResolver.getCurrentMatchId(context, rawOriginal)
                ?: extractYouTubeIdFromUri(song.uriString)?.takeIf { !it.startsWith("spotify_") }
        }
        val baseId = rawOriginal ?: extractYouTubeIdFromUri(song.uriString) ?: return null
        val prefs = context.getSharedPreferences("youtube_match_overrides", Context.MODE_PRIVATE)
        return (prefs.getString("override_$baseId", null) ?: baseId).takeIf { !it.startsWith("spotify_") }
    }

    fun hasYouTubeMatchOverride(context: Context, song: Song): Boolean {
        val baseId = song.originalId?.takeIf { it.isNotBlank() } ?: extractYouTubeIdFromUri(song.uriString) ?: return false
        return context.getSharedPreferences("youtube_match_overrides", Context.MODE_PRIVATE).contains("override_$baseId")
    }

    private fun applySongOverrides(context: Context, song: Song): Song {
        var updated = song
        val baseYtId = song.originalId?.takeIf { it.isNotBlank() } ?: extractYouTubeIdFromUri(song.uriString)
        if (baseYtId != null && (song.uriString.contains("youtube.com") || song.uriString.contains("youtu.be") || song.filePath in listOf("ONLINE", "ONLINE_LYTRIX"))) {
            val matchPrefs = context.getSharedPreferences("youtube_match_overrides", Context.MODE_PRIVATE)
            val overrideId = matchPrefs.getString("override_$baseYtId", null)
            if (!overrideId.isNullOrBlank()) {
                val newTitle = matchPrefs.getString("title_$baseYtId", null) ?: updated.title
                val newArtist = matchPrefs.getString("artist_$baseYtId", null) ?: updated.artist
                val newThumb = matchPrefs.getString("thumb_$baseYtId", null) ?: updated.albumArtUriString
                updated = updated.copy(
                    uriString = "https://www.youtube.com/watch?v=$overrideId",
                    title = newTitle,
                    artist = newArtist,
                    albumArtUriString = newThumb
                )
            }
        }
        val artPrefs = context.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
        val customArt = artPrefs.getString(songCustomArtKey(updated), null)
            ?: artPrefs.getString(updated.id.toString(), null)
        if (!customArt.isNullOrBlank()) {
            updated = updated.copy(albumArtUriString = customArt)
        }
        return updated
    }

    private fun applyUpdatedSongState(context: Context, targetSong: Song, updatedSong: Song, replaceMediaUri: Boolean = false) {
        val currentSongs = _songsList.value.toMutableList()
        val libIdx = currentSongs.indexOfFirst { it.id == targetSong.id }
        if (libIdx != -1) {
            currentSongs[libIdx] = updatedSong
            _songsList.value = currentSongs
        }
        if (_currentSong.value?.id == targetSong.id) {
            _currentSong.value = updatedSong
            extractColorsAndAccent(context, updatedSong)
        }
        _currentQueueList.value = _currentQueueList.value.map {
            if (it.id == targetSong.id) updatedSong else it
        }
        val controller = mediaController ?: return
        for (i in 0 until controller.mediaItemCount) {
            if (controller.getMediaItemAt(i).mediaId == targetSong.id.toString()) {
                val existingItem = controller.getMediaItemAt(i)
                val isCurrent = controller.currentMediaItemIndex == i
                val targetUri = if (replaceMediaUri) updatedSong.uriString else (existingItem.localConfiguration?.uri?.toString() ?: updatedSong.uriString)
                val rebuilt = buildSongMediaItem(
                    song = updatedSong,
                    overrideUri = targetUri,
                    metadata = buildSafeMediaMetadata(updatedSong, includeArtworkData = isCurrent),
                )
                val wasPlaying = controller.isPlaying
                controller.replaceMediaItem(i, rebuilt)
                if (replaceMediaUri && isCurrent) {
                    controller.seekTo(i, 0L)
                    controller.prepare()
                    if (wasPlaying) controller.play()
                }
                break
            }
        }
    }

    fun saveCustomAlbumArt(context: Context, songId: Long, uri: android.net.Uri) {
        val target = _songsList.value.find { it.id == songId }
            ?: _currentQueueList.value.find { it.id == songId }
            ?: _currentSong.value?.takeIf { it.id == songId }
            ?: Song(songId, "", "", "", 0L, "")
        saveCustomAlbumArt(context, target, uri)
    }

    fun saveCustomAlbumArt(context: Context, song: Song, uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val artKey = songCustomArtKey(song)
                val safePrefix = "custom_album_art_${artKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
                val fileName = "${safePrefix}_${System.currentTimeMillis()}.jpg"
                context.filesDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith(safePrefix) || f.name.startsWith("custom_album_art_${song.id}")) {
                        f.delete()
                    }
                }

                val file = java.io.File(context.filesDir, fileName)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    java.io.FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }

                val newArtUriString = "file://" + file.absolutePath
                val prefs = context.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
                prefs.edit().apply {
                    if (!prefs.contains("orig_$artKey") && !song.albumArtUriString.isNullOrBlank() && !song.albumArtUriString.startsWith("file://")) {
                        putString("orig_$artKey", song.albumArtUriString)
                    }
                    putString(artKey, newArtUriString)
                    putString(song.id.toString(), newArtUriString)
                }.apply()
                withContext(Dispatchers.Main) {
                    applyUpdatedSongState(context, song, song.copy(albumArtUriString = newArtUriString))
                    Toast.makeText(context, "Cover art updated", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveCustomAlbumArtUrl(context: Context, song: Song, imageUrl: String) {
        val cleanUrl = imageUrl.trim()
        if (cleanUrl.isBlank()) return
        val artKey = songCustomArtKey(song)
        val prefs = context.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (!prefs.contains("orig_$artKey") && !song.albumArtUriString.isNullOrBlank() && !song.albumArtUriString.startsWith("file://")) {
                putString("orig_$artKey", song.albumArtUriString)
            }
            putString(artKey, cleanUrl)
            putString(song.id.toString(), cleanUrl)
        }.apply()
        applyUpdatedSongState(context, song, song.copy(albumArtUriString = cleanUrl))
        Toast.makeText(context, "Cover URL applied", Toast.LENGTH_SHORT).show()
    }

    fun overrideYouTubeMatch(
        context: Context,
        song: Song,
        selection: com.musicplayer.lytrix.ui.component.YouTubeMatchSelection
    ) {
        if (isInListenTogetherRoom()) {
            Toast.makeText(context, "Changing YouTube match is disabled in Listen Together", Toast.LENGTH_SHORT).show()
            return
        }
        val baseId = song.originalId?.takeIf { it.isNotBlank() } ?: extractYouTubeIdFromUri(song.uriString) ?: return
        val prefs = context.getSharedPreferences("youtube_match_overrides", Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (!prefs.contains("orig_title_$baseId")) putString("orig_title_$baseId", song.title)
            if (!prefs.contains("orig_artist_$baseId")) putString("orig_artist_$baseId", song.artist)
            if (!prefs.contains("orig_thumb_$baseId") && !song.albumArtUriString.isNullOrBlank()) {
                putString("orig_thumb_$baseId", song.albumArtUriString)
            }
            if (!prefs.contains("orig_is_video_$baseId")) {
                putBoolean("orig_is_video_$baseId", song.isVideo)
            }
            putString("override_$baseId", selection.videoId)
            if (selection.keepOriginalMetadata) {
                remove("title_$baseId")
                remove("artist_$baseId")
                remove("thumb_$baseId")
            } else {
                putString("title_$baseId", selection.title.ifBlank { song.title })
                putString("artist_$baseId", selection.artist.ifBlank { song.artist })
                if (!selection.thumbnailUrl.isNullOrBlank()) putString("thumb_$baseId", selection.thumbnailUrl)
            }
        }.apply()

        if (baseId.startsWith("spotify_")) {
            com.musicplayer.lytrix.spotify.SpotifyTrackResolver.saveManualOverride(context, baseId, selection.videoId)
        }

        // 🧹 Clear in-memory counterpart and video unavailable cache for this song & video
        songKeys(song, selection.videoId).forEach { key ->
            counterpartMap.remove(key)
            videoUnavailableKeys.remove(key)
        }
        videoStreamCache.clear()
        preWarmedSongId = null
        preWarmJob?.cancel()
        releaseVideoPlayer()

        val customArt = context.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
            .getString(songCustomArtKey(song), null)
        val updated = if (selection.keepOriginalMetadata) {
            song.copy(
                uriString = "https://www.youtube.com/watch?v=${selection.videoId}",
                duration = selection.durationSec?.let { it * 1000L } ?: song.duration,
                albumArtUriString = customArt ?: song.albumArtUriString,
                isVideo = selection.isVideo
            )
        } else {
            song.copy(
                title = selection.title.ifBlank { song.title },
                artist = selection.artist.ifBlank { song.artist },
                uriString = "https://www.youtube.com/watch?v=${selection.videoId}",
                duration = selection.durationSec?.let { it * 1000L } ?: song.duration,
                albumArtUriString = customArt ?: selection.thumbnailUrl ?: song.albumArtUriString,
                isVideo = selection.isVideo
            )
        }

        if (selection.isVideo) {
            val self = MusicVideoCounterpart(selection.videoId, selection.videoId, "MUSIC_VIDEO_TYPE_OMV", null)
            storeCounterpart(updated, selection.videoId, self)
        }

        applyUpdatedSongState(context, song, updated, replaceMediaUri = true)
        preWarmVideoIfEligible(context, updated)

        val toastMsg = if (selection.keepOriginalMetadata) {
            "Switched YouTube stream to ${selection.videoId}"
        } else {
            "Matched to ${selection.title}"
        }
        Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
    }

    fun resetYouTubeMatchOverride(context: Context, song: Song) {
        if (isInListenTogetherRoom()) {
            Toast.makeText(context, "Changing YouTube match is disabled in Listen Together", Toast.LENGTH_SHORT).show()
            return
        }
        val baseId = song.originalId?.takeIf { it.isNotBlank() } ?: extractYouTubeIdFromUri(song.uriString) ?: return
        val prefs = context.getSharedPreferences("youtube_match_overrides", Context.MODE_PRIVATE)
        val origTitle = prefs.getString("orig_title_$baseId", null) ?: song.title
        val origArtist = prefs.getString("orig_artist_$baseId", null) ?: song.artist
        val origThumb = prefs.getString("orig_thumb_$baseId", null) ?: song.albumArtUriString
        val origIsVideo = prefs.getBoolean("orig_is_video_$baseId", false)

        prefs.edit()
            .remove("override_$baseId")
            .remove("title_$baseId")
            .remove("artist_$baseId")
            .remove("thumb_$baseId")
            .remove("orig_title_$baseId")
            .remove("orig_artist_$baseId")
            .remove("orig_thumb_$baseId")
            .remove("orig_is_video_$baseId")
            .apply()

        // 🧹 Clear in-memory caches so original song gets a fresh lookup
        songKeys(song, baseId).forEach { key ->
            counterpartMap.remove(key)
            videoUnavailableKeys.remove(key)
        }
        videoStreamCache.clear()
        preWarmedSongId = null
        preWarmJob?.cancel()
        releaseVideoPlayer()

        if (baseId.startsWith("spotify_")) {
            viewModelScope.launch(Dispatchers.IO) {
                val resolvedAutoYtId = com.musicplayer.lytrix.spotify.SpotifyTrackResolver.resetToAutomatic(
                    context = context,
                    title = origTitle,
                    artist = origArtist,
                    spotifyTrackId = baseId,
                )
                withContext(Dispatchers.Main) {
                    if (resolvedAutoYtId.isBlank() || resolvedAutoYtId.startsWith("spotify_")) {
                        Toast.makeText(context, "Could not find an automatic YouTube match", Toast.LENGTH_SHORT).show()
                        return@withContext
                    }
                    val updated = song.copy(
                        title = origTitle,
                        artist = origArtist,
                        uriString = "https://www.youtube.com/watch?v=$resolvedAutoYtId",
                        albumArtUriString = origThumb,
                        isVideo = origIsVideo,
                    )
                    applyUpdatedSongState(context, song, updated, replaceMediaUri = true)
                    preWarmVideoIfEligible(context, updated)
                    Toast.makeText(context, "Restored automatic YouTube match", Toast.LENGTH_SHORT).show()
                }
            }
            return
        }

        val updated = song.copy(
            title = origTitle,
            artist = origArtist,
            uriString = "https://www.youtube.com/watch?v=$baseId",
            albumArtUriString = origThumb,
            isVideo = origIsVideo
        )
        applyUpdatedSongState(context, song, updated, replaceMediaUri = true)
        preWarmVideoIfEligible(context, updated)
        Toast.makeText(context, "Restored original YouTube match", Toast.LENGTH_SHORT).show()
    }

    private val eqRepository by lazy {
        com.musicplayer.lytrix.eq.data.EQProfileRepository.getInstance(com.musicplayer.lytrix.LytrixApplication.instance)
    }

    val isEqEnabled: StateFlow<Boolean>
        get() = eqRepository.isEqEnabled
    val eqMode: StateFlow<com.musicplayer.lytrix.eq.data.EqMode>
        get() = eqRepository.eqMode
    val eqBandValues: StateFlow<List<Float>>
        get() = eqRepository.graphicBandValues
    val selectedPreset: StateFlow<String>
        get() = eqRepository.selectedPreset
    val eqProfiles: StateFlow<List<com.musicplayer.lytrix.eq.data.SavedEQProfile>>
        get() = eqRepository.profiles
    val activeEqProfile: StateFlow<com.musicplayer.lytrix.eq.data.SavedEQProfile?>
        get() = eqRepository.activeProfile

    fun toggleEqualizer(enabled: Boolean) {
        eqRepository.setEqEnabled(enabled)
        com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
    }

    fun setEqMode(mode: com.musicplayer.lytrix.eq.data.EqMode) {
        eqRepository.setEqMode(mode)
        com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
    }

    fun updateEqBand(index: Int, value: Float) {
        val currentValues = eqRepository.graphicBandValues.value.toMutableList()
        if (index in currentValues.indices) {
            currentValues[index] = value.coerceIn(-15f, 15f)
            eqRepository.saveGraphicBands(currentValues, "Custom")
            com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
        }
    }

    fun applyPreset(presetName: String, levels: List<Float>) {
        eqRepository.saveGraphicBands(levels, presetName)
        com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
    }

    fun selectEqProfile(profileId: String?) {
        if (profileId == null) {
            eqRepository.setActiveProfileSync(null)
        } else {
            eqRepository.setEqEnabled(true)
            eqRepository.setActiveProfileSync(profileId)
        }
        com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
    }

    fun updateProfileBand(bandIndex: Int, value: Float) {
        eqRepository.updateActiveProfileBand(bandIndex, value.toDouble())
        com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
    }

    fun updateProfilePreamp(value: Float) {
        eqRepository.updateActiveProfilePreamp(value.toDouble())
        com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
    }

    fun deleteEqProfile(profileId: String) {
        viewModelScope.launch {
            eqRepository.deleteProfile(profileId)
            com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
        }
    }

    fun saveAutoEqProfiles(profiles: List<com.musicplayer.lytrix.eq.data.SavedEQProfile>, activateFirst: Boolean = true) {
        viewModelScope.launch {
            eqRepository.saveProfiles(profiles)
            if (activateFirst && profiles.isNotEmpty()) {
                eqRepository.setEqEnabled(true)
                eqRepository.setActiveProfileSync(profiles.first().id)
            }
            com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
        }
    }

    fun importCustomEqProfile(
        fileName: String,
        inputStream: java.io.InputStream,
        onSuccess: (com.musicplayer.lytrix.eq.data.SavedEQProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    inputStream.bufferedReader().use { it.readText() }
                }
                val parsed = com.musicplayer.lytrix.eq.data.ParametricEQParser.parseText(content)
                val errors = com.musicplayer.lytrix.eq.data.ParametricEQParser.validate(parsed)
                if (errors.isNotEmpty()) {
                    onError(errors.first())
                    return@launch
                }
                val cleanName = fileName.removeSuffix(".txt").removeSuffix(" ParametricEQ").trim().ifBlank { "Custom EQ" }
                val saved = eqRepository.importCustomProfile(cleanName, parsed)
                eqRepository.setEqEnabled(true)
                eqRepository.setActiveProfileSync(saved.id)
                com.musicplayer.lytrix.eq.LytrixEqualizerService.syncFromRepository(eqRepository)
                onSuccess(saved)
            } catch (e: Exception) {
                onError(e.message ?: "Failed to parse EQ profile")
            }
        }
    }

    // --- ONLINE MUSIC INTEGRATION ---

    internal fun com.musicplayer.lytrix.model.JioSaavnSong.toAppSong(context: android.content.Context?): Song {
        val uniqueId = this.id.hashCode().toLong()
        var finalUri = this.downloadUrl
        var isOffline = false
        if (context != null) {
            val localFile = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveAudioFile(
                context,
                this.id,
                this.name
            )
            if (localFile != null && localFile.exists()) {
                finalUri = "file://" + localFile.absolutePath
                isOffline = true
            }
        }

        val isYtSong = !this.imageUrl.contains("saavn", ignoreCase = true)
        if (!isOffline && finalUri.isBlank() && isYtSong && this.id.isNotBlank()) {
            val resolvedId = if (this.id.startsWith("spotify_") && context != null) {
                com.musicplayer.lytrix.spotify.SpotifyTrackResolver.getCurrentMatchId(context, this.id)
                    ?.takeIf { it.isNotBlank() } ?: this.id
            } else {
                this.id
            }
            finalUri = "https://www.youtube.com/watch?v=" + resolvedId
        }

        return Song(
            id = uniqueId,
            title = this.name,
            artist = this.artist,
            album = if (isOffline) "Offline Downloaded" else "Online Stream",
            duration = 0L,
            uriString = finalUri,
            filePath = if (isOffline) "OFFLINE" else if (isYtSong) "ONLINE_LYTRIX" else "ONLINE",
            albumArtUriString = this.imageUrl,
            isVideo = false,
            hasLyrics = false,
            originalId = this.id // 🔥 আসল আইডি সেভ
        )
    }

    fun playOnlineSong(
        selectedSong: com.musicplayer.lytrix.model.JioSaavnSong,
        currentOnlineList: List<com.musicplayer.lytrix.model.JioSaavnSong>,
        isShuffle: Boolean = false,
    ) {
        if (shouldBlockGuestPlayback()) {
            Toast.makeText(appContext ?: com.musicplayer.lytrix.LytrixApplication.instance, "Only the host can control playback in Listen Together", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            appContext?.getSharedPreferences("app_preferences", android.content.Context.MODE_PRIVATE)
                ?.edit()?.putBoolean("is_video_playing", false)?.apply()
        } catch (e: Exception) {}
        val context = appContext ?: return
        val appSongs = currentOnlineList.map { it.toAppSong(context) }
        val songToPlay = selectedSong.toAppSong(context)
        currentOnlineList.forEach { item ->
            if (item.id.startsWith("spotify_") && !item.albumId.isNullOrBlank() && !item.albumName.isNullOrBlank()) {
                com.musicplayer.lytrix.spotify.SpotifyRepository.cacheTrackAlbum(
                    context = context,
                    spotifyTrackId = item.id,
                    albumId = item.albumId,
                    albumName = item.albumName,
                )
            }
        }
        // 🔥 ম্যাজিক লজিক: চেক করছে গানটা ইউটিউবের কি না এবং লোকাল মেমোরিতে আছে কি না
        val isYtSong = !selectedSong.imageUrl.contains("saavn", ignoreCase = true)
        val isOffline = songToPlay.filePath == "OFFLINE"
        if (isYtSong && (!isOffline || currentOnlineList.any { it.id.startsWith("spotify_") })) {
            // গানটি ইউটিউব/স্পটিফাই প্লেলিস্টের -> প্লে-লিস্ট লোডার অফলাইন ও অনলাইন প্রোগ্রেসিভ কিউ হ্যান্ডেল করবে
            val ytList = currentOnlineList.map { PlayerViewModel.YtMusicTrack(it.id, it.name, it.artist, it.imageUrl) }
            val index = ytList.indexOfFirst { it.id == selectedSong.id }
            playLytrixPlaylist(ytList, if (index != -1) index else 0, context, isShuffle = isShuffle)
        } else {
            // গানটি ডাউনলোড করা আছে অথবা জিওসাভনের -> সরাসরি প্লে হবে (ইন্টারনেট ছাড়া)
            playSong(songToPlay, appSongs)
        }
    }

    fun toggleOnlineFavorite(
        context: android.content.Context,
        song: com.musicplayer.lytrix.model.JioSaavnSong
    ) {
        val prefs =
            context.getSharedPreferences("online_liked_songs", android.content.Context.MODE_PRIVATE)
        val oldSet = prefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
        val newSet = java.util.HashSet<String>(oldSet)
        val songIdStr = song.id
        if (newSet.contains(songIdStr)) {
            newSet.remove(songIdStr)
            _onlineLikedIds.value = newSet.toSet()
            prefs.edit()
                .remove("song_data_$songIdStr")
                .putStringSet("liked_ids", newSet)
                .apply()
            android.widget.Toast.makeText(
                context,
                "Removed from Cloud Likes",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            performSilentSync(context)
            if (songIdStr.startsWith("spotify_")) {
                com.musicplayer.lytrix.spotify.likes.SpotifyLikeOutbox.enqueue(context, songIdStr, false)
                viewModelScope.launch(Dispatchers.IO) {
                    com.musicplayer.lytrix.spotify.SpotifyRepository.syncSingleLikeToYouTube(
                        context = context,
                        spotifyTrackId = songIdStr,
                        title = song.name,
                        artist = song.artist,
                        liked = false,
                    )
                }
            } else {
                viewModelScope.launch(Dispatchers.IO) {
                    com.musicplayer.lytrix.sync.YtmSyncMutations.syncSongLike(
                        context = context,
                        songId = songIdStr,
                        liked = false,
                        imageUrl = song.imageUrl,
                        mediaUrl = song.downloadUrl,
                    )
                }
            }
        } else {
            newSet.add(songIdStr)
            _onlineLikedIds.value = newSet.toSet()
            val jsonObj = org.json.JSONObject()
            jsonObj.put("id", songIdStr)
            jsonObj.put("title", song.name)
            jsonObj.put("name", song.name)
            jsonObj.put("subtitle", song.artist)
            jsonObj.put("artist", song.artist)
            jsonObj.put("image", song.imageUrl)
            jsonObj.put("imageUrl", song.imageUrl)
            jsonObj.put("image_url", song.imageUrl)
            // 🔥 ম্যাজিক ফিক্স: YT গান হলে লিংক ফাঁকা সেভ হবে!
            val isYtSong = !song.imageUrl.contains("saavn", ignoreCase = true)
            val finalUrlToSave = if (isYtSong) "" else song.downloadUrl
            jsonObj.put("url", finalUrlToSave)
            jsonObj.put("downloadUrl", finalUrlToSave)
            jsonObj.put("stream_url", finalUrlToSave)
            prefs.edit()
                .putString("song_data_$songIdStr", jsonObj.toString())
                .putStringSet("liked_ids", newSet)
                .commit()
            android.widget.Toast.makeText(
                context,
                "Saved to Cloud Likes",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            performSilentSync(context)
            if (songIdStr.startsWith("spotify_")) {
                com.musicplayer.lytrix.spotify.likes.SpotifyLikeOutbox.enqueue(context, songIdStr, true)
                viewModelScope.launch(Dispatchers.IO) {
                    com.musicplayer.lytrix.spotify.SpotifyRepository.syncSingleLikeToYouTube(
                        context = context,
                        spotifyTrackId = songIdStr,
                        title = song.name,
                        artist = song.artist,
                        liked = true,
                    )
                }
            } else {
                viewModelScope.launch(Dispatchers.IO) {
                    com.musicplayer.lytrix.sync.YtmSyncMutations.syncSongLike(
                        context = context,
                        songId = songIdStr,
                        liked = true,
                        imageUrl = song.imageUrl,
                        mediaUrl = song.downloadUrl,
                    )
                }
            }
        }
    }

    // --- PODCAST INTEGRATION ---
    private val _isPodcastLoading = MutableStateFlow(false)
    val isPodcastLoading: StateFlow<Boolean> = _isPodcastLoading.asStateFlow()
    private val _podcastSearchResults =
        MutableStateFlow<List<com.musicplayer.lytrix.PodcastEpisode>>(emptyList())
    val podcastSearchResults: StateFlow<List<com.musicplayer.lytrix.PodcastEpisode>> =
        _podcastSearchResults.asStateFlow()

    fun searchPodcasts(query: String) {
        if (query.isBlank()) {
            _podcastSearchResults.value = emptyList()
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _isPodcastLoading.value = true
            try {
                val response =
                    com.musicplayer.lytrix.RetrofitInstance.podcastApi.searchPodcastsRaw(query)
                val parsedEpisodes = mutableListOf<com.musicplayer.lytrix.PodcastEpisode>()
                if (response.has("results") && response.get("results").isJsonArray) {
                    val resultsArray = response.getAsJsonArray("results")
                    for (i in 0 until resultsArray.size()) {
                        try {
                            val epObj = resultsArray.get(i).asJsonObject
                            val id =
                                if (epObj.has("id") && !epObj.get("id").isJsonNull) epObj.get("id").asString else ""
                            val title =
                                if (epObj.has("title_original") && !epObj.get("title_original").isJsonNull) epObj.get(
                                    "title_original"
                                ).asString else "Unknown"
                            val audio =
                                if (epObj.has("audio") && !epObj.get("audio").isJsonNull) epObj.get(
                                    "audio"
                                ).asString else ""
                            val image =
                                if (epObj.has("image") && !epObj.get("image").isJsonNull) epObj.get(
                                    "image"
                                ).asString else ""
                            val duration =
                                if (epObj.has("audio_length_sec") && !epObj.get("audio_length_sec").isJsonNull) epObj.get(
                                    "audio_length_sec"
                                ).asInt else 0
                            var publisher = "Unknown"
                            if (epObj.has("podcast") && epObj.get("podcast").isJsonObject) {
                                val podObj = epObj.getAsJsonObject("podcast")
                                if (podObj.has("publisher_original") && !podObj.get("publisher_original").isJsonNull) {
                                    publisher = podObj.get("publisher_original").asString
                                }
                            }

                            if (audio.isNotBlank()) {
                                parsedEpisodes.add(
                                    com.musicplayer.lytrix.PodcastEpisode(
                                        id = id,
                                        title_original = title,
                                        audio = audio,
                                        image = image,
                                        audio_length_sec = duration,
                                        podcast = com.musicplayer.lytrix.PodcastInfo(publisher)
                                    )
                                )
                            }

                        } catch (e: Exception) {
                            continue
                        }
                    }
                }

                _podcastSearchResults.value = parsedEpisodes
            } catch (e: Exception) {
                e.printStackTrace()
                _podcastSearchResults.value = emptyList()
            } finally {
                _isPodcastLoading.value = false
            }
        }
    }

    internal fun com.musicplayer.lytrix.PodcastEpisode.toAppSong(
        context: android.content.Context?,
        isRadio: Boolean = false,
        isAudiobook: Boolean = false
    ): Song {
        val uniqueId = this.id?.hashCode()?.toLong() ?: 0L
        var finalUri = this.audio ?: ""
        var isOffline = false
        // রেডিও হলে ফাইল স্ক্যান করে সময় নষ্ট করবে না
        if (context != null && !isRadio) {
            var downloadId = ""
            try {
                val dlPrefsName = if (isAudiobook) "downloaded_audiobooks_meta" else "downloaded_meta"
                val prefs = context.getSharedPreferences(dlPrefsName, android.content.Context.MODE_PRIVATE)
                val allMap = prefs.all
                downloadId = allMap[this.id]?.toString() ?: allMap[uniqueId.toString()]?.toString() ?: ""
            } catch (e: Exception) {}
            val dirs = listOfNotNull(
                context.getExternalFilesDir(android.os.Environment.DIRECTORY_PODCASTS),
                context.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC)
            )
            for (dir in dirs) {
                if (!dir.exists()) continue
                val files = dir.listFiles() ?: continue
                for (file in files) {
                    val name = file.name
                    if (!name.endsWith(".mp3", ignoreCase = true)) continue
                    if (name.contains(this.id ?: "", ignoreCase = true) ||
                        name.contains(uniqueId.toString()) ||
                        (downloadId.isNotEmpty() && name.contains(downloadId)) ||
                        (this.title_original != null && this.title_original.length > 3 && name.contains(this.title_original, ignoreCase = true))
                    ) {
                        finalUri = "file://" + file.absolutePath
                        isOffline = true
                        break
                    }
                }

                if (isOffline) break
            }
        }

        val finalAlbum = when {
            isRadio -> "Live Radio"
            isAudiobook -> if (isOffline) "Offline Audiobook" else (this.podcast?.publisher_original ?: "Audiobook")
            isOffline -> "Offline Podcast"
            else -> (this.podcast?.publisher_original ?: "Podcast")
        }
        val finalFilePath = when {
            isRadio -> "ONLINE_RADIO"
            isAudiobook -> if (isOffline) "OFFLINE_AUDIOBOOK" else "ONLINE_AUDIOBOOK"
            isOffline -> "OFFLINE_PODCAST"
            else -> "ONLINE_PODCAST"
        }
        val finalMediaType = when {
            isRadio -> "RADIO"
            isAudiobook -> "AUDIOBOOK"
            else -> "PODCAST"
        }

        return Song(
            id = uniqueId,
            title = this.title_original ?: "Unknown",
            artist = this.podcast?.publisher_original ?: "Unknown",
            album = finalAlbum,
            duration = (this.audio_length_sec ?: 0) * 1000L,
            uriString = finalUri,
            filePath = finalFilePath,
            albumArtUriString = this.image,
            isVideo = false,
            hasLyrics = false,
            originalId = this.id,
            channelId = this.channelId ?: this.podcast?.channelId,
            mediaType = finalMediaType
        )
    }

    fun saveToContinueListening(ep: com.musicplayer.lytrix.PodcastEpisode, isAudiobook: Boolean) {
        val ctx = appContext ?: return
        try {
            val prefName = if (isAudiobook) "online_ab_Continue Listening" else "online_podcast_Continue Listening"
            val prefs = ctx.getSharedPreferences(prefName, Context.MODE_PRIVATE)
            val json = org.json.JSONObject().apply {
                put("id", ep.id)
                put("name", ep.title_original)
                put("title", ep.title_original)
                put("artist", ep.podcast?.publisher_original ?: "")
                put("publisher", ep.podcast?.publisher_original ?: "")
                put("imageUrl", ep.image ?: "")
                put("downloadUrl", ep.audio ?: "")
                put("album", "Continue Listening")
                ep.channelId?.let { put("channelId", it) }
                put("timestamp", System.currentTimeMillis())
            }
            prefs.edit().putString(ep.id, json.toString()).apply()
        } catch (_: Exception) {}
    }

    private val liveRadioRepository by lazy {
        com.musicplayer.lytrix.feature.radio.RadioRepository(
            appContext ?: com.musicplayer.lytrix.LytrixApplication.instance
        )
    }
    private val _currentLiveRadioStation = MutableStateFlow<com.musicplayer.lytrix.feature.radio.RadioStation?>(null)
    val currentLiveRadioStation: StateFlow<com.musicplayer.lytrix.feature.radio.RadioStation?> = _currentLiveRadioStation.asStateFlow()
    private val _liveRadioNowPlaying = MutableStateFlow("")
    val liveRadioNowPlaying: StateFlow<String> = _liveRadioNowPlaying.asStateFlow()

    private var liveRadioRecoveryJob: Job? = null
    private var liveRadioArtworkJob: Job? = null
    private var liveRadioStationLookupJob: Job? = null
    private var liveRadioMetadataCollectorStarted = false
    private var liveRadioRecoveryAttempt = 0
    private var liveRadioSessionRecoveries = 0
    private var liveRadioUsingSiblings = false
    private var liveRadioTriedStreams: Set<String> = emptySet()
    private var liveRadioSiblingStreams: List<String>? = null
    private val liveRadioQueueStations = mutableMapOf<String, com.musicplayer.lytrix.feature.radio.RadioStation>()

    private fun ensureLiveRadioObserversStarted() {
        if (liveRadioMetadataCollectorStarted) return
        liveRadioMetadataCollectorStarted = true
        viewModelScope.launch {
            com.musicplayer.lytrix.service.PlaybackService.liveRadioMetadataFlow.collect { metadata ->
                val station = _currentLiveRadioStation.value
                val text = if (station == null) {
                    ""
                } else {
                    com.musicplayer.lytrix.feature.radio.liveRadioNowPlaying(
                        metadata = metadata,
                        stationName = station.name
                    )
                }
                _liveRadioNowPlaying.value = text
                if (station != null && text.isNotBlank() && _currentSong.value?.originalId == station.uuid) {
                    _currentSong.value = _currentSong.value?.copy(artist = text)
                }
            }
        }
        com.musicplayer.lytrix.service.PlaybackService.onRadioPlaybackError = { mediaId, failedUrl, errMsg ->
            handleLiveRadioPlaybackError(mediaId, failedUrl, errMsg)
        }
    }

    fun playLiveRadioStation(
        station: com.musicplayer.lytrix.feature.radio.RadioStation,
        queueStations: List<com.musicplayer.lytrix.feature.radio.RadioStation> = emptyList()
    ) {
        ensureLiveRadioObserversStarted()
        val stream = station.preferredStreamUrl
        if (stream.isBlank()) {
            appContext?.let { Toast.makeText(it, "No valid stream URL for ${station.name}", Toast.LENGTH_SHORT).show() }
            return
        }
        liveRadioRecoveryJob?.cancel()
        liveRadioArtworkJob?.cancel()
        liveRadioStationLookupJob?.cancel()
        liveRadioRecoveryAttempt = 0
        liveRadioSessionRecoveries = 0
        liveRadioUsingSiblings = false
        liveRadioTriedStreams = setOfNotNull(
            station.preferredStreamUrl.takeIf { it.isNotBlank() },
            station.alternateStreamUrl.takeIf { it.isNotBlank() }
        )
        liveRadioSiblingStreams = null
        _currentLiveRadioStation.value = station
        _liveRadioNowPlaying.value = ""
        setMediaCategory("RADIO")

        val orderedStations = (listOf(station) + queueStations.filter { it.uuid != station.uuid && it.preferredStreamUrl.isNotBlank() })
            .distinctBy { it.uuid }
            .take(30)
        liveRadioQueueStations.clear()
        orderedStations.forEach { st -> liveRadioQueueStations[st.uuid] = st }
        val appSongs = orderedStations.map { st ->
            val cachedArt = com.musicplayer.lytrix.feature.radio.LiveRadioArtworkResolver.cachedArtworkFor(st).orEmpty()
            st.toLytrixSong(artwork = cachedArt)
        }
        val songToPlay = appSongs.first()
        // Force fresh queue so stale queues can never match hash/count
        lastSentQueueList = emptyList()
        playSong(songToPlay, appSongs)

        viewModelScope.launch(Dispatchers.IO) {
            runCatching { liveRadioRepository.recordRecent(station) }
            if (!station.isCustom) {
                runCatching { liveRadioRepository.recordClick(station.uuid) }
            }
        }
        resolveAndApplyRadioArtwork(station, songToPlay.id)
    }

    private fun buildSongFromRadioMediaItem(item: androidx.media3.common.MediaItem): Song {
        val extras = item.mediaMetadata.extras
        val id = extras?.getLong(com.musicplayer.lytrix.service.NotificationLikeHelper.EXTRA_SONG_ID, 0L)
            ?.takeIf { it != 0L }
            ?: item.mediaId.toLongOrNull()
            ?: com.musicplayer.lytrix.feature.radio.radioStationSongId(item.mediaId)
        val uri = extras?.getString(com.musicplayer.lytrix.service.NotificationLikeHelper.EXTRA_URI)
            ?: item.localConfiguration?.uri?.toString().orEmpty()
        val art = extras?.getString(com.musicplayer.lytrix.service.NotificationLikeHelper.EXTRA_ARTWORK)
            ?: item.mediaMetadata.artworkUri?.toString()
        val originalId = extras?.getString(com.musicplayer.lytrix.service.NotificationLikeHelper.EXTRA_ORIGINAL_ID)
            ?.takeIf { it.isNotBlank() }
        val channelId = extras?.getString(com.musicplayer.lytrix.service.NotificationLikeHelper.EXTRA_CHANNEL_ID)
            ?.takeIf { it.isNotBlank() }
        return Song(
            id = id,
            title = item.mediaMetadata.title?.toString()?.ifBlank { "Live Radio" } ?: "Live Radio",
            artist = item.mediaMetadata.artist?.toString().orEmpty().ifBlank { com.musicplayer.lytrix.feature.radio.LIVE_RADIO_SOURCE },
            album = extras?.getString(com.musicplayer.lytrix.service.NotificationLikeHelper.EXTRA_ALBUM)
                ?: item.mediaMetadata.albumTitle?.toString()
                ?: com.musicplayer.lytrix.feature.radio.LIVE_RADIO_SOURCE,
            duration = 0L,
            uriString = uri,
            filePath = com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH,
            albumArtUriString = art,
            isVideo = false,
            hasLyrics = false,
            originalId = originalId,
            channelId = channelId,
            mediaType = com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE
        )
    }

    private fun synthesizeRadioStationFromSong(song: Song): com.musicplayer.lytrix.feature.radio.RadioStation {
        val safeRemoteArt = song.albumArtUriString
            ?.takeUnless { it.startsWith("file://", ignoreCase = true) || it.startsWith("content://", ignoreCase = true) }
            ?.takeIf(com.musicplayer.lytrix.feature.radio.RadioUrlPolicy::isAllowed)
            .orEmpty()
        return com.musicplayer.lytrix.feature.radio.RadioStation(
            uuid = song.originalId?.ifBlank { null } ?: song.id.toString(),
            name = song.title.ifBlank { "Live Radio" },
            streamUrl = song.uriString,
            resolvedStreamUrl = song.uriString,
            faviconUrl = safeRemoteArt,
            homepageUrl = "",
            country = song.artist,
            countryCode = song.channelId.orEmpty(),
            language = "",
            tags = emptyList(),
            codec = "",
            bitrateKbps = 0,
            votes = 0,
            clickCount = 0,
            lastCheckOk = true
        )
    }

    private fun onLiveRadioQueueItemActivated(song: Song) {
        val uuid = song.originalId?.takeIf { it.isNotBlank() } ?: song.id.toString()
        val cached = liveRadioQueueStations[uuid]
        val station = cached ?: synthesizeRadioStationFromSong(song)
        val sameStation = _currentLiveRadioStation.value?.uuid == station.uuid
        if (sameStation) return

        liveRadioRecoveryJob?.cancel()
        liveRadioArtworkJob?.cancel()
        liveRadioStationLookupJob?.cancel()
        liveRadioRecoveryAttempt = 0
        liveRadioSessionRecoveries = 0
        liveRadioUsingSiblings = false
        liveRadioSiblingStreams = null
        liveRadioTriedStreams = setOfNotNull(
            station.preferredStreamUrl.takeIf { it.isNotBlank() },
            station.alternateStreamUrl.takeIf { it.isNotBlank() },
            song.uriString.takeIf { it.isNotBlank() }
        )
        _currentLiveRadioStation.value = station
        _liveRadioNowPlaying.value = ""
        setMediaCategory("RADIO")

        if (cached == null) {
            liveRadioStationLookupJob = viewModelScope.launch(Dispatchers.IO) {
                val persisted = liveRadioRepository.favorites().firstOrNull { it.uuid.equals(uuid, ignoreCase = true) }
                    ?: liveRadioRepository.recent().firstOrNull { it.uuid.equals(uuid, ignoreCase = true) }
                if (persisted != null && isActive) {
                    withContext(Dispatchers.Main) {
                        if (_currentLiveRadioStation.value?.uuid == uuid) {
                            liveRadioQueueStations[uuid] = persisted
                            _currentLiveRadioStation.value = persisted
                            resolveAndApplyRadioArtwork(persisted, song.id)
                        }
                    }
                }
            }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { liveRadioRepository.recordRecent(cached) }
            }
        }

        if (song.albumArtUriString.isNullOrBlank() || !song.albumArtUriString.startsWith("file://", ignoreCase = true)) {
            resolveAndApplyRadioArtwork(station, song.id)
        }
    }

    private fun resolveAndApplyRadioArtwork(
        station: com.musicplayer.lytrix.feature.radio.RadioStation,
        expectedSongId: Long
    ) {
        val ctx = appContext ?: return
        liveRadioArtworkJob?.cancel()
        liveRadioArtworkJob = viewModelScope.launch(Dispatchers.IO) {
            val localArt = com.musicplayer.lytrix.feature.radio.LiveRadioArtworkResolver.playerArtwork(ctx, station)
                ?: return@launch
            val artBytes = runCatching {
                android.net.Uri.parse(localArt).path?.let { java.io.File(it) }
                    ?.takeIf { it.exists() && it.length() in 1L..1_048_576L }
                    ?.readBytes()
            }.getOrNull()
            withContext(Dispatchers.Main) {
                if (_currentLiveRadioStation.value?.uuid == station.uuid && _currentSong.value?.id == expectedSongId) {
                    _currentSong.value = _currentSong.value?.copy(albumArtUriString = localArt)
                    _currentQueueList.value = _currentQueueList.value.map { item ->
                        if (item.id == expectedSongId) item.copy(albumArtUriString = localArt) else item
                    }
                    mediaController?.let { controller ->
                        val idx = controller.currentMediaItemIndex
                        if (idx >= 0 && idx < controller.mediaItemCount) {
                            val cur = controller.getMediaItemAt(idx)
                            if (cur.mediaId == expectedSongId.toString()) {
                                val metaBuilder = cur.mediaMetadata.buildUpon()
                                    .setArtworkUri(android.net.Uri.parse(localArt))
                                if (artBytes != null && artBytes.isNotEmpty()) {
                                    metaBuilder.setArtworkData(
                                        artBytes,
                                        androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER
                                    )
                                }
                                controller.replaceMediaItem(
                                    idx,
                                    cur.buildUpon().setMediaMetadata(metaBuilder.build()).build()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun handleLiveRadioPlaybackError(mediaId: String, failedUrl: String, errMsg: String): Boolean {
        val station = _currentLiveRadioStation.value ?: return false
        val expectedId = com.musicplayer.lytrix.feature.radio.radioStationSongId(station.uuid).toString()
        if (mediaId != expectedId) return false
        liveRadioSessionRecoveries++
        val attempt = liveRadioRecoveryAttempt + 1
        val plan = if (!liveRadioUsingSiblings && liveRadioSessionRecoveries <= 8) {
            com.musicplayer.lytrix.feature.radio.liveRadioRetryPlan(station, failedUrl, attempt)
        } else {
            null
        }

        liveRadioRecoveryJob?.cancel()
        liveRadioRecoveryJob = viewModelScope.launch {
            if (plan != null) {
                liveRadioRecoveryAttempt = attempt
                liveRadioTriedStreams = liveRadioTriedStreams + plan.streamUrl
                delay(plan.delayMs)
                if (!isActive || _currentLiveRadioStation.value?.uuid != station.uuid) return@launch
                swapActiveRadioStream(station, plan.streamUrl)
                return@launch
            }
            liveRadioUsingSiblings = true
            val siblings = liveRadioSiblingStreams ?: kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                runCatching { liveRadioRepository.siblingStreams(station) }.getOrDefault(emptyList())
            }.orEmpty().also { liveRadioSiblingStreams = it }
            if (!isActive || _currentLiveRadioStation.value?.uuid != station.uuid) return@launch
            val nextStream = if (liveRadioSessionRecoveries <= 8) {
                siblings.firstOrNull { it !in liveRadioTriedStreams }
            } else {
                null
            }
            if (nextStream != null) {
                liveRadioTriedStreams = liveRadioTriedStreams + nextStream
                swapActiveRadioStream(station, nextStream)
            } else {
                com.musicplayer.lytrix.service.PlaybackService.reportExternalRadioError(
                    title = station.name,
                    artist = station.country.ifBlank { "Live Radio" },
                    source = "RADIO",
                    message = errMsg
                )
            }
        }
        return true
    }

    private fun swapActiveRadioStream(
        station: com.musicplayer.lytrix.feature.radio.RadioStation,
        nextStreamUrl: String
    ) {
        val controller = mediaController ?: return
        val idx = controller.currentMediaItemIndex
        if (idx < 0 || idx >= controller.mediaItemCount) return
        val existingArt = _currentSong.value
            ?.takeIf { it.id == com.musicplayer.lytrix.feature.radio.radioStationSongId(station.uuid) }
            ?.albumArtUriString
            ?.takeIf { it.isNotBlank() }
            ?: com.musicplayer.lytrix.feature.radio.LiveRadioArtworkResolver.cachedArtworkFor(station).orEmpty()
        val updatedSong = station.toLytrixSong(stream = nextStreamUrl, artwork = existingArt)
        val item = buildSongMediaItem(updatedSong)
        _currentQueueList.value = _currentQueueList.value.map { if (it.id == updatedSong.id) updatedSong else it }
        if (_currentSong.value?.id == updatedSong.id) {
            _currentSong.value = updatedSong
        }
        controller.replaceMediaItem(idx, item)
        controller.prepare()
        controller.play()
    }

    fun playPodcast(
        selectedEpisode: com.musicplayer.lytrix.PodcastEpisode,
        currentPodcastList: List<com.musicplayer.lytrix.PodcastEpisode>,
        isRadio: Boolean = false
    ) {
        if (!isRadio) {
            setMediaCategory("PODCAST")
            saveToContinueListening(selectedEpisode, isAudiobook = false)
        }
        try {
            appContext?.getSharedPreferences(
                "app_preferences",
                android.content.Context.MODE_PRIVATE
            )
                ?.edit()?.putBoolean("is_video_playing", false)?.apply()
        } catch (e: Exception) {
        }

        val context = appContext
        val appSongs = currentPodcastList.filter { !it.audio.isNullOrBlank() }.map { it.toAppSong(context, isRadio = isRadio, isAudiobook = false) }
        val songToPlay = selectedEpisode.toAppSong(context, isRadio = isRadio, isAudiobook = false)
        playSong(songToPlay, appSongs)
    }

    fun playAudiobook(
        selectedChapter: com.musicplayer.lytrix.PodcastEpisode,
        currentChapterList: List<com.musicplayer.lytrix.PodcastEpisode>
    ) {
        setMediaCategory("AUDIOBOOK")
        saveToContinueListening(selectedChapter, isAudiobook = true)
        try {
            appContext?.getSharedPreferences(
                "app_preferences",
                android.content.Context.MODE_PRIVATE
            )
                ?.edit()?.putBoolean("is_video_playing", false)?.apply()
        } catch (e: Exception) {
        }

        val context = appContext
        val appSongs = currentChapterList.filter { !it.audio.isNullOrBlank() }.map { it.toAppSong(context, isRadio = false, isAudiobook = true) }
        val songToPlay = selectedChapter.toAppSong(context, isRadio = false, isAudiobook = true)
        playSong(songToPlay, appSongs)
    }

    fun removeCustomAlbumArt(context: Context, songId: Long) {
        val target = _songsList.value.find { it.id == songId }
            ?: _currentQueueList.value.find { it.id == songId }
            ?: _currentSong.value?.takeIf { it.id == songId }
            ?: Song(songId, "", "", "", 0L, "")
        removeCustomAlbumArt(context, target)
    }

    fun removeCustomAlbumArt(context: Context, song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val artKey = songCustomArtKey(song)
                val safePrefix = "custom_album_art_${artKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
                context.filesDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith(safePrefix) || f.name.startsWith("custom_album_art_${song.id}")) {
                        f.delete()
                    }
                }

                val prefs = context.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
                val restoredOrig = prefs.getString("orig_$artKey", null)
                prefs.edit()
                    .remove(artKey)
                    .remove(song.id.toString())
                    .remove("orig_$artKey")
                    .apply()
                withContext(Dispatchers.Main) {
                    applyUpdatedSongState(context, song, song.copy(albumArtUriString = restoredOrig))
                    Toast.makeText(context, "Cover restored to original", Toast.LENGTH_SHORT).show()
                }

                val isOnline = song.filePath in listOf("ONLINE", "ONLINE_LYTRIX", "ONLINE_PODCAST", "OFFLINE_PODCAST")
                if (!isOnline) {
                    loadAndScanSongs(context)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ==========================================
    // 🔥 Hidden Files Logic

    // ==========================================
    private val _hiddenSongsDetailed = MutableStateFlow<List<Song>>(emptyList())
    val hiddenSongsDetailed: StateFlow<List<Song>> = _hiddenSongsDetailed.asStateFlow()

    fun loadHiddenSongsDetailed() {
        val context = appContext ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
                val whitelistIds = db.whitelistSongDao().getAllWhitelistSongs().map { it.songId }
                val hiddenIds = _hiddenSongIds.value
                val scanner = SongScanner(context)
                val detailedList = scanner.scanHiddenSongs(
                    hiddenIds = hiddenIds,
                    whitelistIds = whitelistIds
                )

                withContext(Dispatchers.Main) {
                    _hiddenSongsDetailed.value = detailedList
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun hideSong(songId: Long) {
        hideSongs(setOf(songId))
    }

    fun unhideSong(songId: Long) {
        val context = appContext ?: return
        _hiddenSongIds.value = _hiddenSongIds.value.filter { it != songId }
        _hiddenSongsDetailed.value = _hiddenSongsDetailed.value.filter { it.id != songId }
        viewModelScope.launch(Dispatchers.IO) {
            val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
            db.hiddenSongDao().removeHiddenSong(songId)
            if (songId >= 0) {
                db.whitelistSongDao()
                    .insertWhitelistSong(com.musicplayer.lytrix.db.WhitelistSongEntity(songId))
            }
            val whitelistIds = db.whitelistSongDao().getAllWhitelistSongs().map { it.songId }
            val updatedHidden = SongScanner(context).scanHiddenSongs(
                hiddenIds = _hiddenSongIds.value,
                whitelistIds = whitelistIds
            )
            withContext(Dispatchers.Main) {
                _hiddenSongsDetailed.value = updatedHidden
                loadAndScanSongs(context)
                Toast.makeText(context, "Restored to library", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun playExternalFile(context: Context, uri: android.net.Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            var title = "Unknown Media"
            var isVideoFile = false
            var albumArtPath: String? = null
            val mimeType = context.contentResolver.getType(uri)
            if (mimeType?.startsWith("video/") == true) {
                isVideoFile = true
            } else if (uri.scheme == "file") {
                val extension = java.io.File(uri.path ?: "").extension.lowercase()
                if (listOf("mp4", "mkv", "webm", "avi", "3gp").contains(extension)) {
                    isVideoFile = true
                }
            }

            if (uri.scheme == "content") {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex =
                        cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIndex != -1) {
                        title = cursor.getString(nameIndex).substringBeforeLast(".")
                    }
                }

            } else if (uri.scheme == "file") {
                title = java.io.File(uri.path ?: "").nameWithoutExtension
            }

            if (!isVideoFile) {
                try {
                    val retriever = android.media.MediaMetadataRetriever()
                    retriever.setDataSource(context, uri)
                    val artBytes = retriever.embeddedPicture
                    if (artBytes != null) {
                        val tempFile = java.io.File(
                            context.cacheDir,
                            "ext_thumb_${System.currentTimeMillis()}.jpg"
                        )
                        java.io.FileOutputStream(tempFile).use { it.write(artBytes) }
                        albumArtPath = "file://" + tempFile.absolutePath
                    }

                    retriever.release()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            val externalSong = com.musicplayer.lytrix.model.Song(
                id = System.currentTimeMillis(),
                title = title,
                artist = "External File",
                album = "Local Media",
                duration = 0L,
                uriString = uri.toString(),
                filePath = uri.toString(),
                albumArtUriString = albumArtPath,
                isVideo = isVideoFile,
                hasLyrics = false
            )
            while (mediaController == null) {
                kotlinx.coroutines.delay(100)
            }

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                playSong(externalSong, listOf(externalSong))
            }
        }
    }

    // ==========================================
    // 🔥 Online Music UI States & Network Check (For Lottie Errors)

    // ==========================================

    sealed class OnlineUiState {
        object Loading : OnlineUiState()
        object Success : OnlineUiState()

        data class Error(val message: String, val isNetworkError: Boolean) : OnlineUiState()
    }

    private val _exploreState = MutableStateFlow<OnlineUiState>(OnlineUiState.Loading)
    val exploreState: StateFlow<OnlineUiState> = _exploreState.asStateFlow()
    private val _podcastState = MutableStateFlow<OnlineUiState>(OnlineUiState.Loading)
    val podcastState: StateFlow<OnlineUiState> = _podcastState.asStateFlow()
    private val _audiobookState = MutableStateFlow<OnlineUiState>(OnlineUiState.Loading)
    val audiobookState: StateFlow<OnlineUiState> = _audiobookState.asStateFlow()
    private val _radioState = MutableStateFlow<OnlineUiState>(OnlineUiState.Loading)
    val radioState: StateFlow<OnlineUiState> = _radioState.asStateFlow()

    fun setExploreState(state: OnlineUiState) {
        _exploreState.value = state
    }

    fun setPodcastState(state: OnlineUiState) {
        _podcastState.value = state
    }

    fun setAudiobookState(state: OnlineUiState) {
        _audiobookState.value = state
    }

    fun setRadioState(state: OnlineUiState) {
        _radioState.value = state
    }

    fun checkNetworkStatus(context: Context): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return activeNetwork.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                activeNetwork.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    // 🔥 ১. সার্চ ফাংশন
    internal val _lytrixSearchResults = kotlinx.coroutines.flow.MutableStateFlow<List<com.musicplayer.lytrix.LytrixSongItem>>(emptyList())
    val lytrixSearchResults = _lytrixSearchResults.asStateFlow()


    // ==========================================
    // 🔥 Search History & Suggestions Logic

    // ==========================================
    internal val _searchHistory = kotlinx.coroutines.flow.MutableStateFlow<List<String>>(emptyList())
    val searchHistory = _searchHistory.asStateFlow()
    internal val _searchHistoryClearedAt = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val searchHistoryClearedAt = _searchHistoryClearedAt.asStateFlow()









    internal val _remoteHistoryPage = kotlinx.coroutines.flow.MutableStateFlow<com.musicplayer.lytrix.innertube.pages.HistoryPage?>(null)
    val remoteHistoryPage = _remoteHistoryPage.asStateFlow()
    internal val _isRemoteHistoryLoading = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isRemoteHistoryLoading = _isRemoteHistoryLoading.asStateFlow()





    // ==========================================
    // 🔥 InnerTube Search Suggestions & Filtered Results

    // ==========================================
    internal val _searchSuggestions = kotlinx.coroutines.flow.MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions = _searchSuggestions.asStateFlow()
    internal val _innerTubeSearchResults = kotlinx.coroutines.flow.MutableStateFlow<List<YtMusicSection>>(emptyList())
    val innerTubeSearchResults = _innerTubeSearchResults.asStateFlow()
    internal val _isSearchingInnerTube = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isSearchingInnerTube = _isSearchingInnerTube.asStateFlow()
    internal val _lastCompletedInnerTubeSearchKey = kotlinx.coroutines.flow.MutableStateFlow("")
    val lastCompletedInnerTubeSearchKey = _lastCompletedInnerTubeSearchKey.asStateFlow()
    internal var innerTubeSearchJob: Job? = null
    internal var innerTubeSearchContinuation: String? = null
    internal var innerTubeSearchActiveFilter: String = "All"
    internal val _isLoadingMoreInnerTubeSearch = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isLoadingMoreInnerTubeSearch = _isLoadingMoreInnerTubeSearch.asStateFlow()
    internal var innerTubeLoadMoreJob: Job? = null




    fun cleanArtistDisplayName(raw: String): String = com.musicplayer.lytrix.ui.cleanArtistDisplayName(raw)

    fun playFromYouTubeVideoId(videoId: String, context: android.content.Context, onMusicFound: (() -> Unit)? = null) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val playerResult = com.musicplayer.lytrix.innertube.YouTube.player(
                    videoId = videoId,
                    client = com.musicplayer.lytrix.innertube.models.YouTubeClient.WEB_REMIX
                ).getOrNull()

                val videoDetails = playerResult?.videoDetails
                val musicType = videoDetails?.musicVideoType

                // যদি গান না হয় (যেমন সাধারণ ভ্লগ/টিউটোরিয়াল/খবর), মেল্ডের মতো প্লে করা হবে না
                if (musicType.isNullOrBlank()) {
                    android.util.Log.d("PlayerViewModel", "Shared YouTube video ($videoId) is not a music track (musicVideoType=$musicType). Skipping.")
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        android.widget.Toast.makeText(context, "This YouTube link is not a music track", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                val title = videoDetails.title?.ifBlank { "Unknown Title" } ?: "Unknown Title"
                val rawAuthor = videoDetails.author?.ifBlank { "YouTube Music" } ?: "YouTube Music"
                val cleanArtist = cleanArtistDisplayName(rawAuthor)
                val rawThumb = videoDetails.thumbnail?.thumbnails?.lastOrNull()?.url
                val thumbUrl = when {
                    rawThumb.isNullOrBlank() -> "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg"
                    rawThumb.contains("ytimg.com") && rawThumb.contains("/vi/") -> {
                        // YouTube-এর সার্ভার-সাইড ?sqp= জুম/ক্রপ প্যারামিটার বাদ দিয়ে আনক্রপড ১৬:৯ কভার লোড করা
                        rawThumb.substringBefore("?")
                            .replace("sddefault.jpg", "maxresdefault.jpg")
                            .replace("hqdefault.jpg", "maxresdefault.jpg")
                    }
                    rawThumb.contains("googleusercontent.com") || rawThumb.contains("ggpht.com") -> {
                        rawThumb.replace(Regex("=w\\d+-h\\d+"), "=w1080-h1080")
                            .replace(Regex("=s\\d+"), "=s1080")
                    }
                    else -> rawThumb.substringBefore("?")
                }
                val durationStr = videoDetails.lengthSeconds?.toLongOrNull()?.let {
                    android.text.format.DateUtils.formatElapsedTime(it)
                } ?: ""

                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onMusicFound?.invoke()
                }

                val item = com.musicplayer.lytrix.LytrixSongItem(
                    videoId = videoId,
                    title = title,
                    artist = cleanArtist,
                    thumbnailUrl = thumbUrl,
                    duration = durationStr
                )
                playLytrixSong(item, context)
            } catch (e: Exception) {
                android.util.Log.e("PlayerViewModel", "Failed to play shared YouTube video $videoId", e)
            }
        }
    }

    fun playLytrixSong(
        songItem: com.musicplayer.lytrix.LytrixSongItem,
        context: android.content.Context,
        channelId: String? = null,
        mediaType: String? = null,
    ) {
        val cleanArtist = cleanArtistDisplayName(songItem.artist ?: "Unknown Artist")
        val isShowMedia = mediaType in listOf("PODCAST", "AUDIOBOOK") || currentMediaCategory.value in listOf("PODCAST", "AUDIOBOOK")
        if (!isShowMedia) {
            saveToYtHistory(YtMusicTrack(songItem.videoId ?: "", songItem.title ?: "Unknown", cleanArtist, songItem.thumbnailUrl ?: ""))
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            // কোল্ড স্টার্টে মিডিয়া কন্ট্রোলার কানেক্ট হওয়া পর্যন্ত নিরাপদ অপেক্ষা (সর্বোচ্চ ৬ সেকেন্ড)
            if (mediaController == null) {
                kotlinx.coroutines.withTimeoutOrNull(6000L) {
                    isServiceConnected.first { it }
                }
            }

            // 🔥 Offline Playback Check
            val localFile = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveAudioFile(
                context,
                songItem.videoId,
                songItem.title ?: ""
            )
            if (localFile != null && localFile.exists()) {
                val appSong = Song(
                    id = songItem.videoId?.hashCode()?.toLong() ?: 0L, title = songItem.title ?: "Unknown Title", artist = cleanArtist,
                    album = if (mediaType == "PODCAST") "Offline Podcast" else if (mediaType == "AUDIOBOOK") "Offline Audiobook" else "Offline Downloaded",
                    duration = 0L, uriString = "file://" + localFile.absolutePath,
                    filePath = if (mediaType == "PODCAST") "OFFLINE_PODCAST" else if (mediaType == "AUDIOBOOK") "OFFLINE_AUDIOBOOK" else "OFFLINE",
                    albumArtUriString = songItem.thumbnailUrl ?: "", isVideo = false, hasLyrics = false,
                    originalId = songItem.videoId,
                    channelId = channelId,
                    mediaType = mediaType
                )
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { playSong(appSong, listOf(appSong)) }
                return@launch
            }

            val thumbUrl = songItem.thumbnailUrl ?: ""
            val rawId = songItem.videoId ?: ""
            val realId = if (thumbUrl.contains("ytimg.com/vi/")) {
                thumbUrl.substringAfter("vi/").substringBefore("/")
            } else {
                rawId
            }

            if (realId.isBlank()) return@launch
            // 🔥 JIT Magic: অরিজিনাল ইউটিউব লিংক (যাতে লিরিক্স কাজ করে)
            val fakeUri = "https://www.youtube.com/watch?v=$realId"
            val appSong = Song(
                id = realId.hashCode().toLong(), title = songItem.title ?: "Unknown Title", artist = cleanArtist,
                album = if (mediaType == "PODCAST") "Podcast" else if (mediaType == "AUDIOBOOK") "Audiobook" else "Lytrix Original",
                duration = 0L, uriString = fakeUri,
                filePath = if (mediaType == "PODCAST") "ONLINE_PODCAST" else if (mediaType == "AUDIOBOOK") "ONLINE_AUDIOBOOK" else "ONLINE_LYTRIX",
                albumArtUriString = songItem.thumbnailUrl ?: "",
                isVideo = false, hasLyrics = false, originalId = realId,
                channelId = channelId,
                mediaType = mediaType
            )
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                playSong(appSong, listOf(appSong))
            }
        }
    }

// ==========================================
    // 🔥 PURE YOUTUBE MUSIC MODELS & STATES (No JioSaavn)

    // ==========================================
    // ইউটিউবের জন্য সম্পূর্ণ আলাদা ডেটা ক্লাস

    data class YtMusicTrack(
        val id: String,
        val title: String,
        val artist: String,
        val thumbnailUrl: String,
        val playCount: String = "",
        val itemType: String = "",
        val explicit: Boolean = false,
        val setVideoId: String? = null,
        val primaryArtistId: String? = null,
    )

    data class YtMusicSection(
        val title: String,
        val tracks: List<YtMusicTrack>, // এখানে আর JioSaavnSong নেই!
        val subtitle: String? = null,
        val iconUrl: String? = null,
        val artistId: String? = null,
        val browseId: String? = null,
        val params: String? = null,
    )

    data class YtChipFeedGroup(
        val chipTitle: String,
        val chipParams: String?,
        val sections: List<YtMusicSection>,
    )

    internal val _exploreChipFeeds = MutableStateFlow<List<YtChipFeedGroup>>(emptyList())
    val exploreChipFeeds: StateFlow<List<YtChipFeedGroup>> = _exploreChipFeeds.asStateFlow()
    internal val _isLoadingExploreChipFeed = MutableStateFlow(false)
    val isLoadingExploreChipFeed: StateFlow<Boolean> = _isLoadingExploreChipFeed.asStateFlow()
    internal val _hasMoreExploreChipFeeds = MutableStateFlow(false)
    val hasMoreExploreChipFeeds: StateFlow<Boolean> = _hasMoreExploreChipFeeds.asStateFlow()
    internal val usedExploreChipKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    internal var exploreChipFeedJob: kotlinx.coroutines.Job? = null




    data class FeaturedPlaylistCard(
        val id: String,
        val title: String,
        val subtitle: String,
        val thumbnailUrl: String,
        val previewSongs: List<YtMusicTrack> = emptyList()
    )
    internal val _communityPlaylistSections = MutableStateFlow<List<YtMusicSection>>(emptyList())
    val communityPlaylistSections = _communityPlaylistSections.asStateFlow()
    internal val _featuredCards = MutableStateFlow<List<FeaturedPlaylistCard>>(emptyList())
    val featuredCards = _featuredCards.asStateFlow()
    internal val _archiveToonMoods = MutableStateFlow<List<com.musicplayer.lytrix.innertube.pages.HomePage.Chip>>(emptyList())
    val archiveToonMoods: StateFlow<List<com.musicplayer.lytrix.innertube.pages.HomePage.Chip>> = _archiveToonMoods


    // ==========================================
// 🔥 Explore ট্যাবের জন্য আরও সেকশন (লগইন ছাড়াই) — চার্টস, নতুন রিলিজ, Related

// ==========================================

    internal fun com.musicplayer.lytrix.innertube.models.YTItem.toYtMusicTrack(): YtMusicTrack? = when (this) {
        is com.musicplayer.lytrix.innertube.models.SongItem -> {
            val validArtists = artists?.filterNot {
                val n = it.name.lowercase()
                n.contains("view") || n.contains("play") || n.contains("sub") || it.name.matches(Regex("""\d+[\d.,]*\s*[kmbKMB]?"""))
            }

            val artistName = validArtists?.joinToString(", ") { it.name }?.ifBlank { null }
                ?: artists?.firstOrNull()?.name
                ?: "Unknown"
            val dur = duration?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) }
            val subtitle = if (dur != null && !viewCountText.isNullOrBlank()) "$viewCountText \u2022 $dur" else viewCountText ?: dur ?: ""
            YtMusicTrack(id, title, artistName, thumbnail ?: "", subtitle, itemType = "Song", explicit = explicit)
        }

        is com.musicplayer.lytrix.innertube.models.AlbumItem -> {
            val author = artists?.joinToString(", ") { it.name }
            val albumText = if (!author.isNullOrBlank()) "Album \u2022 $author" else "Album"
            YtMusicTrack(browseId, title, albumText, thumbnail ?: "", itemType = "Album", explicit = explicit)
        }

        is com.musicplayer.lytrix.innertube.models.ArtistItem -> {
            val subtitle = if (isProfile) "Profile" else "Artist"
            val count = subscriberCountText ?: monthlyListenerCountText ?: ""
            YtMusicTrack(id, title, subtitle, thumbnail ?: "", count, itemType = if (isProfile) "Profile" else "Artist")
        }

        is com.musicplayer.lytrix.innertube.models.PlaylistItem -> {
            val authorName = author?.name
            val playlistText = if (!authorName.isNullOrBlank()) "Playlist \u2022 $authorName" else "Playlist"
            YtMusicTrack(id, title, playlistText, thumbnail ?: "", songCountText ?: "", itemType = "Playlist")
        }

        is com.musicplayer.lytrix.innertube.models.PodcastItem -> {
            val authorName = author?.name?.let { cleanArtistDisplayName(it) }
            val podcastText = if (!authorName.isNullOrBlank()) "Podcast \u2022 $authorName" else "Podcast"
            YtMusicTrack(id, title, podcastText, thumbnail ?: "", episodeCountText ?: "", itemType = "Podcast")
        }

        is com.musicplayer.lytrix.innertube.models.VideoItem -> {
            val authorName = cleanArtistDisplayName(
                authors?.joinToString(", ") { it.name }?.ifBlank { null } ?: "Unknown"
            )
            val dur = duration?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) }
            val subtitle = if (dur != null && !viewCountText.isNullOrBlank()) "$viewCountText \u2022 $dur" else viewCountText ?: dur ?: ""
            YtMusicTrack(id, title, authorName, thumbnail ?: "", subtitle, itemType = "Video")
        }

        is com.musicplayer.lytrix.innertube.models.EpisodeItem -> {
            val rawAuthor = author?.name ?: podcast?.name ?: "Unknown"
            val authorName = cleanArtistDisplayName(rawAuthor)
            val durationStr = duration?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) } ?: ""
            val episodeMeta = listOfNotNull(publishDateText, durationStr.takeIf { it.isNotBlank() }).joinToString(" • ")
            YtMusicTrack(id, title, authorName, thumbnail ?: "", episodeMeta, itemType = "Episode")
        }
        else -> null
    }

    data class NowPlayingRelatedData(
        val artistName: String,
        val artistThumbnail: String?,
        val artistSubscribers: String?,
        val artistBrowseId: String?,
        val moreFromArtist: List<YtMusicTrack>,
        val similarTracks: List<YtMusicTrack>,
        val timestamp: Long = System.currentTimeMillis(),
        val songKey: String = ""
    )
    internal val nowPlayingRelatedCache = java.util.concurrent.ConcurrentHashMap<String, NowPlayingRelatedData>()
    internal val artistInfoCache = java.util.concurrent.ConcurrentHashMap<String, com.musicplayer.lytrix.innertube.models.ArtistItem>()
    internal val CACHE_EXPIRATION_MS = 40 * 60 * 1000L // 40 minutes TTL
    internal val _nowPlayingRelatedData = kotlinx.coroutines.flow.MutableStateFlow<NowPlayingRelatedData?>(null)
    val nowPlayingRelatedData: kotlinx.coroutines.flow.StateFlow<NowPlayingRelatedData?> = _nowPlayingRelatedData.asStateFlow()
    internal val _isNowPlayingRelatedLoading = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isNowPlayingRelatedLoading: kotlinx.coroutines.flow.StateFlow<Boolean> = _isNowPlayingRelatedLoading.asStateFlow()
    internal var nowPlayingRelatedJob: kotlinx.coroutines.Job? = null

    @Volatile
    internal var pendingRelatedRetrySong: Song? = null
    @Volatile
    internal var lastRelatedAttemptAtMs: Long = 0L
    @Volatile
    internal var relatedNetworkCallbackRegistered: Boolean = false



    fun extractYouTubeVideoId(song: Song): String? {
        val orig = song.originalId?.trim()
        if (!orig.isNullOrBlank() && orig.length == 11 && !orig.contains(" ")) return orig
        if (song.uriString.contains("watch?v=")) {
            val id = song.uriString.substringAfter("watch?v=").substringBefore("&").substringBefore("?").trim()
            if (id.length == 11) return id
        }

        if (song.uriString.contains("youtu.be/")) {
            val id = song.uriString.substringAfter("youtu.be/").substringBefore("?").substringBefore("&").trim()
            if (id.length == 11) return id
        }

        val art = song.albumArtUriString
        if (art != null && art.contains("vi/")) {
            val id = art.substringAfter("vi/").substringBefore("/").trim()
            if (id.length == 11) return id
        }

        if (!orig.isNullOrBlank() && !orig.contains(" ") && orig.length in 10..15) return orig
        return null
    }



    internal var similarSectionsJob: kotlinx.coroutines.Job? = null


    internal var expandedExploreJob: kotlinx.coroutines.Job? = null


    // 🔥 Search (Explore) সেকশনের জন্য ArchiveToon এর Moods & Genres ডেটা
    internal val _explorePageMoods = kotlinx.coroutines.flow.MutableStateFlow<List<com.musicplayer.lytrix.innertube.pages.MoodAndGenres.Item>>(emptyList())
    val explorePageMoods: kotlinx.coroutines.flow.StateFlow<List<com.musicplayer.lytrix.innertube.pages.MoodAndGenres.Item>> = _explorePageMoods

    internal val _exploreMoodSections = kotlinx.coroutines.flow.MutableStateFlow<List<com.musicplayer.lytrix.innertube.pages.MoodAndGenres>>(emptyList())
    val exploreMoodSections: kotlinx.coroutines.flow.StateFlow<List<com.musicplayer.lytrix.innertube.pages.MoodAndGenres>> = _exploreMoodSections

    internal val _moodArtworks = kotlinx.coroutines.flow.MutableStateFlow<Map<String, String>>(emptyMap())
    val moodArtworks: kotlinx.coroutines.flow.StateFlow<Map<String, String>> = _moodArtworks

    internal val requestedMoodParams = java.util.Collections.synchronizedSet(mutableSetOf<String>())



    // এক্সপ্লোর আইটেমে ক্লিক করলে যে প্লেলিস্টগুলো আসবে তার জন্য
    internal val _exploreCategoryPlaylists = kotlinx.coroutines.flow.MutableStateFlow<List<YtMusicSection>>(emptyList())
    val exploreCategoryPlaylists: kotlinx.coroutines.flow.StateFlow<List<YtMusicSection>> = _exploreCategoryPlaylists
    // 🔥 ফিক্স ১: NavigationEndpoint এর জায়গায় BrowseEndpoint দেওয়া হলো


    // 🔥 Suggestions ট্যাবের অরিজিনাল লজিক (Top Albums + History থেকে Unique Songs/Artists)
    internal val _exploreSuggestions = kotlinx.coroutines.flow.MutableStateFlow<List<YtMusicSection>>(emptyList())
    val exploreSuggestions: kotlinx.coroutines.flow.StateFlow<List<YtMusicSection>> = _exploreSuggestions


    // 🔥 প্লেলিস্ট ওপেন করার জন্য নতুন স্টেট
    val isYtPlaylistLoading = MutableStateFlow(false)
    internal val _ytPlaylistDetails = MutableStateFlow<List<YtMusicTrack>?>(null)
    val ytPlaylistDetails: StateFlow<List<YtMusicTrack>?> = _ytPlaylistDetails
    // 🔥 প্লেলিস্টের নাম দেখানোর জন্য
    internal val _ytPlaylistName = MutableStateFlow<String>("")
    val ytPlaylistName: StateFlow<String> = _ytPlaylistName
    data class ResolvedSongAlbum(
        val songKey: String,
        val albumId: String?,
        val albumName: String?,
    )

    internal val _currentSongAlbumInfo = MutableStateFlow<ResolvedSongAlbum?>(null)
    val currentSongAlbumInfo: StateFlow<ResolvedSongAlbum?> = _currentSongAlbumInfo.asStateFlow()
    internal val resolvedSongAlbumCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String?, String?>>()
    internal val albumPageCache = java.util.concurrent.ConcurrentHashMap<String, com.musicplayer.lytrix.innertube.pages.AlbumPage>()
    internal var resolveSongAlbumJob: Job? = null



    val ytPlaylistType = kotlinx.coroutines.flow.MutableStateFlow("Playlist")
    val ytPlaylistId = kotlinx.coroutines.flow.MutableStateFlow("")
    val ytAlbumPageDetails = kotlinx.coroutines.flow.MutableStateFlow<com.musicplayer.lytrix.innertube.pages.AlbumPage?>(null)
    val ytPlaylistPageDetails = kotlinx.coroutines.flow.MutableStateFlow<com.musicplayer.lytrix.innertube.pages.PlaylistPage?>(null)
    private val _pendingSpotifyCollectionCard =
        kotlinx.coroutines.flow.MutableStateFlow<com.musicplayer.lytrix.spotify.SpotifyCatalogCard?>(null)
    val pendingSpotifyCollectionCard: kotlinx.coroutines.flow.StateFlow<com.musicplayer.lytrix.spotify.SpotifyCatalogCard?> =
        _pendingSpotifyCollectionCard

    fun consumePendingSpotifyCollectionCard() {
        _pendingSpotifyCollectionCard.value = null
    }

    fun requestOpenSpotifyCollection(card: com.musicplayer.lytrix.spotify.SpotifyCatalogCard) {
        _pendingSpotifyCollectionCard.value = card
    }



    // 🔥 প্লেলিস্ট বা অ্যালবামের ভেতরের গান বের করার ফাংশন


    // 🔥 ম্যাজিক ফাংশন: ArchiveToon এর মতো সাইলেন্টলি ইনারটিউব দিয়ে ১০০+ গান একসাথে সেভ করবে


    // 🔥 ব্যাকগ্রাউন্ডে প্লেলিস্ট/এলবাম/পডকাস্টের সব গান ফেচ করে ডাউনলোড করার ফাংশন


    // প্লেলিস্ট ক্লোজ করার ফাংশন









    // ==========================================
    // 🔥 EXACT QUALITY FETCH LOGIC & AUDIO-VIDEO MERGING
    // ==========================================

    data class VideoStreamPayload(
        val videoUrl: String,
        val audioUrl: String? = null,
        val headers: Map<String, String> = emptyMap(),
        val mimeType: String? = null,
        val sourceEngine: String = "NEWPIPE",
        val clientName: String? = null,
    )

    internal val videoOkHttpClient by lazy {
        YouTube.applyNetworkConfig(
            okhttp3.OkHttpClient.Builder()
                .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true),
            respectStreamBypass = true,
        ).build()
    }



    // ==========================================
// ==========================================================================================
    // 🔥 VIDEO PRE-WARMING & SMART HANDOFF (Background Preload)
    // REPLACE everything in PlayerViewModel.kt from  `private var videoPlayer: ...`  down to the END of
    // `fun releaseVideoPlayer() { ... }`  with this whole block.
    // Do NOT touch `VideoStreamPayload` / `getYoutubeVideoStreamUrl` (they stay above).
    //
    // What changed vs the previous block
    //  1. resolveCounterpart(): a candidate / counterpart whose id == the song's own id is the song's OWN video
    //     (self counterpart) instead of being rejected  -> fixes "Alone, Pt. II : No music video found".
    //  2. resolveCounterpart(): only OMV videos are accepted (UGC / lyric / dance / cover are never used).
    //  3. isSong16by9(): better detection (googleusercontent w-h ratio, ytimg /vi/, stricter title test).
    //  4. switchToVideoMode(): GAPLESS HAND-OFF. The audio is NOT paused any more. It keeps playing while the
    //     video loads and seeks (video muted + paused = "cued"). When the video is ready and cued exactly where
    //     the audio will be, the sound is switched in one step. No 5-10 s silence.
    // ==========================================================================================
    internal var videoPlayer: androidx.media3.exoplayer.ExoPlayer? = null
    internal var preWarmJob: Job? = null
    internal var preWarmedSongId: Long? = null
    internal var preWarmedQuality: String? = null
    @Volatile
    internal var activeVideoTargetId: String? = null
    @Volatile
    internal var activeVideoSourceEngine: String? = null
    @Volatile
    internal var activeVideoClientName: String? = null
    @Volatile
    internal var videoFallbackAttempted: Boolean = false
    @Volatile
    internal var videoRecoveryInFlight: Boolean = false

    /**
     * AUDIO-timeline position (ms) the video has to start from.
     * It is mapped to the VIDEO timeline only at the moment the video is applied, when the counterpart
     * (and its intro offset) is guaranteed to be known.
     */
    internal var pendingVideoSeekMs: Long? = null

    /** Latest wanted play/pause state for the video side. Always equals the user's latest intent. */
    internal var pendingVideoPlayWhenReady: Boolean? = null

    internal val _isVideoPlayerReady = MutableStateFlow(false)
    val isVideoPlayerReady: StateFlow<Boolean> = _isVideoPlayerReady.asStateFlow()

    internal val _isVideoModeActive = MutableStateFlow(false)
    val isVideoModeActive: StateFlow<Boolean> = _isVideoModeActive.asStateFlow()

    // True when video decoding (TRACK_TYPE_VIDEO) was temporarily disabled while minimized/screen-off
    // so the same audio stream continues uninterrupted with zero 0:00 position jumps on minimize/return.
    internal var isVideoTrackDisabledInBackground: Boolean = false
    internal var boundVideoPlayerListener: androidx.media3.common.Player.Listener? = null
    internal var userPreferredVideoMode: Boolean = false
    internal var suppressUnavailableVideoToast: Boolean = false





    internal val videoAudioAttributes by lazy {
        androidx.media3.common.AudioAttributes.Builder()
            .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(androidx.media3.common.C.USAGE_MEDIA)
            .build()
    }


    val videoResizeMode = MutableStateFlow(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT)
    val isLandscapeVideoFullscreen = MutableStateFlow(false)

    /**
     * TRUE while the user has asked for video but the audio is still the sound source
     * (video is loading / being cued). During this time `isVideoModeActive` is still FALSE, so every other part of
     * the view-model (progress poll, play/pause, seek, audio listeners) keeps behaving as in normal audio mode.
     * The UI should show the video stage + spinner while this is true.
     */
    internal val _isVideoHandoffPending = MutableStateFlow(false)
    val isVideoHandoffPending: StateFlow<Boolean> = _isVideoHandoffPending.asStateFlow()

    internal var handoffJob: Job? = null
    internal var handoffSongId: Long? = null
    internal val HANDOFF_TIMEOUT_MS = 30_000L
    private val HANDOFF_FIRST_LEAD_MS = 2_500L
    private val HANDOFF_TOLERANCE_MS = 150L

    // 🎵 In-memory stream URL cache (key = "videoId|quality")
    internal val videoStreamCache = java.util.concurrent.ConcurrentHashMap<String, Pair<VideoStreamPayload, Long>>()
    internal val VIDEO_CACHE_TTL_MS = 2 * 60 * 60 * 1000L // 2 hours

    // 🎵 Counterpart cache. Stored under EVERY key a song can be known by (db id, youtube id, raw id)
    internal val counterpartMap = java.util.concurrent.ConcurrentHashMap<String, MusicVideoCounterpart>()

    // Songs for which we KNOW (search finished successfully) that no official video exists
    internal val videoUnavailableKeys: MutableSet<String> =
        java.util.concurrent.ConcurrentHashMap.newKeySet<String>()






    /** For the UI: call before showing an ad / switching. Returns true (and shows a toast) if there is no video. */



    internal val googleThumbWhRegex = Regex("=w(\\d+)-h(\\d+)")





    fun isInListenTogetherRoom(): Boolean {
        val isFirebase = _myRoomStatus.value in listOf("host", "co_host", "approved", "pending") || _currentListenRoom.value != null
        val isMetro = metroManager.roomRole.value != com.musicplayer.lytrix.listentogether.metro.MetroRoomRole.NONE
        return isFirebase || isMetro
    }



    internal var lastAudioDurationBeforeVideoMs: Long = 0L







    // 🔥 ওয়াইফাই নাকি মোবাইল ডেটা, সেটা চেক করার স্মার্ট ফাংশন

    // ------------------------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------------------------

    /**
     * NEVER read `mediaController.duration` from a background thread: Media3 throws
     * IllegalStateException("wrong thread"). `_duration` is a StateFlow -> thread-safe.
     */


    /** Intro offset between audio and video (SponsorBlock first, duration difference as fallback). */

    /**
     * Finds the video that belongs to this song. ONLY official music videos (OMV) are ever used.
     *  - 16:9 songs / songs that turn out to be their own video: the song itself is the video.
     *  - otherwise: YouTube's own counterpart (/next) first (if it is an OMV), then the OMV-only search.
     * Returns null when there is NO official video. If we are sure there is none, the song is remembered as
     * "unavailable" and the UI stays on the album cover with the "No music video found" toast.
     */

    /**
     * Stream resolution.
     *  - "Auto"/"360p": NewPipe PROGRESSIVE MUXED stream first (ONE http connection, starts in ~300 ms).
     *  - higher qualities: InnerTubeX (video-only + audio, merged) first, NewPipe as fallback.
     *  InnerTubeX silently falls back to an AUDIO-ONLY url when the id has no video; that is rejected here.
     */

    /**
     * Leaves video mode (or cancels a pending hand-off) and hands playback back to the audio player.
     * In the pending case the audio never stopped, so nothing has to be restarted.
     */

    /** ONE place that changes the video play/pause state, so UI + player + pending flag never disagree. */

    // ------------------------------------------------------------------------------------------
    // Player creation
    // ------------------------------------------------------------------------------------------


    // ------------------------------------------------------------------------------------------
    // Pre-warm
    // ------------------------------------------------------------------------------------------

    // 🔥 গান পাল্টালে বা কোয়ালিটি পাল্টালে কল হবে — eligible হলে ব্যাকগ্রাউন্ডে বাফার শুরু করবে

    // ------------------------------------------------------------------------------------------
    // Audio <-> Video switching  (GAPLESS)
    // ------------------------------------------------------------------------------------------

    /**
     * Audio -> Video.
     * The audio keeps playing the whole time. The video is loaded, seeked and cued (muted + paused) a little AHEAD of
     * the audio; the moment the audio reaches that point the sound is switched to the video in one step.
     * If anything fails or takes > 30 s, we simply stay on the audio (toast) - the music never stops.
     */



    /** Stops a running / pending audio->video hand-off. The audio is untouched, so nothing else is needed. */




    // ==========================================

    // 🔥 LOCAL YOUTUBE DATABASE (History & Quick Picks)

    // ==========================================


    // 🔥 ২. আরচিভটুনের মতো লোকাল হিস্ট্রি জেনারেটর (Quick Picks না আসলে এটা ব্যাকআপ দেবে)

    internal val playlistPreviewCacheLock = Any()
    internal val playlistPreviewCache = LinkedHashMap<String, Pair<Long, List<YtMusicTrack>>>()
    internal val playlistPreviewTtlMs = 20L * 60L * 1000L







    // 🔥 1. Queue Reset: শুধুমাত্র Play Next দিয়ে অ্যাড করা এক্সট্রা গানগুলো রিমুভ করবে


    // 🔥 2. Queue Delete: বাজতে থাকা গান বাদে পুরো কিউ ডিলিট করে দেবে


    // ==========================================
    // 🔥 ARTIST PAGE & SUBSCRIBE LOGIC

    // ==========================================
    internal val _artistPage = kotlinx.coroutines.flow.MutableStateFlow<com.musicplayer.lytrix.innertube.pages.ArtistPage?>(null)
    val artistPage: kotlinx.coroutines.flow.StateFlow<com.musicplayer.lytrix.innertube.pages.ArtistPage?> = _artistPage.asStateFlow()
    internal val _isArtistLoading = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isArtistLoading: kotlinx.coroutines.flow.StateFlow<Boolean> = _isArtistLoading.asStateFlow()


    internal val _artistItemsPage = kotlinx.coroutines.flow.MutableStateFlow<com.musicplayer.lytrix.innertube.pages.ArtistItemsPage?>(null)
    val artistItemsPage: kotlinx.coroutines.flow.StateFlow<com.musicplayer.lytrix.innertube.pages.ArtistItemsPage?> = _artistItemsPage.asStateFlow()

    // 🔥 ভিডিও কোয়ালিটি স্টেট
    internal val _videoQualityPref = kotlinx.coroutines.flow.MutableStateFlow("Auto")
    val videoQualityPref: kotlinx.coroutines.flow.StateFlow<String> = _videoQualityPref.asStateFlow()



    // ==========================================
    // 🔥 MUSIC RECOGNITION (MELD STYLE SHAZAM ENGINE)

    // ==========================================
    internal var shazamJob: kotlinx.coroutines.Job? = null
    internal val _shazamState = kotlinx.coroutines.flow.MutableStateFlow<com.musicplayer.lytrix.shazam.RecognitionStatus>(com.musicplayer.lytrix.shazam.RecognitionStatus.Ready)
    val shazamState: kotlinx.coroutines.flow.StateFlow<com.musicplayer.lytrix.shazam.RecognitionStatus> = _shazamState.asStateFlow()
    private val _pendingRecognitionLaunch = kotlinx.coroutines.flow.MutableStateFlow(false)
    val pendingRecognitionLaunch: kotlinx.coroutines.flow.StateFlow<Boolean> = _pendingRecognitionLaunch.asStateFlow()

    fun requestRecognitionFromTile() {
        _pendingRecognitionLaunch.value = true
    }

    fun consumeRecognitionFromTile() {
        _pendingRecognitionLaunch.value = false
    }

    private val _pendingShortcutDestination = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val pendingShortcutDestination: kotlinx.coroutines.flow.StateFlow<String?> = _pendingShortcutDestination.asStateFlow()

    fun requestShortcutDestination(destination: String) {
        _pendingShortcutDestination.value = destination
    }

    fun consumeShortcutDestination() {
        _pendingShortcutDestination.value = null
    }

    val playbackErrorEvent: kotlinx.coroutines.flow.StateFlow<com.musicplayer.lytrix.ui.player.PlaybackErrorEvent?> =
        com.musicplayer.lytrix.service.PlaybackService.playbackErrorFlow

    fun dismissPlaybackError() {
        com.musicplayer.lytrix.service.PlaybackService.clearPlaybackError()
    }

    fun retryCurrentTrack() {
        com.musicplayer.lytrix.service.PlaybackService.clearPlaybackError()
        val controller = mediaController ?: return
        if (controller.mediaItemCount > 0) {
            controller.prepare()
            controller.play()
        } else {
            _currentSong.value?.let { song -> playSong(song) }
        }
    }


    // 🔥 Meld এর মতো প্রসেস ক্যানসেল/ক্লোজ করার ফাংশন


// ==========================================
    // 🚀 LISTEN TOGETHER (METRO / RENDER SYNC ENGINE)
    // ==========================================
    val metroManager: MetroManager by lazy {
        val ctx = appContext ?: com.musicplayer.lytrix.LytrixApplication.instance
        MetroManager(ctx).also { setupMetroCallbacks(it) }
    }





// ==========================================
    // 🔥 LISTEN TOGETHER (FIREBASE SYNC ENGINE)

    // ==========================================
    internal val _currentListenRoom = MutableStateFlow<com.musicplayer.lytrix.model.ListenRoom?>(null)
    val currentListenRoom: StateFlow<com.musicplayer.lytrix.model.ListenRoom?> = _currentListenRoom.asStateFlow()
    internal val _myRoomStatus = MutableStateFlow<String>("disconnected")
    val myRoomStatus: StateFlow<String> = _myRoomStatus.asStateFlow()
    internal val _isRoomLoading = MutableStateFlow(false)
    val isRoomLoading: StateFlow<Boolean> = _isRoomLoading.asStateFlow()
    internal val _isNetworkConnected = MutableStateFlow(true)
    val isNetworkConnected: StateFlow<Boolean> = _isNetworkConnected.asStateFlow()
    private val _pendingRoomCode = MutableStateFlow("")
    val pendingRoomCode: StateFlow<String> = _pendingRoomCode.asStateFlow()
    internal var myDeviceId = ""
    internal var myUserName = ""
    internal var roomDbRef: com.google.firebase.database.DatabaseReference? = null
    internal var syncJob: Job? = null
    internal var roomMetaListener: com.google.firebase.database.ValueEventListener? = null
    internal var membersListener: com.google.firebase.database.ValueEventListener? = null
    internal var presenceListener: com.google.firebase.database.ValueEventListener? = null
    internal var playbackListener: com.google.firebase.database.ValueEventListener? = null
    internal var messagesListener: com.google.firebase.database.ChildEventListener? = null
    internal var messagesQuery: com.google.firebase.database.Query? = null
    internal var firebaseSyncDebounceJob: Job? = null
    internal var networkListener: com.google.firebase.database.ValueEventListener? = null
    internal var suggestionsListener: com.google.firebase.database.ValueEventListener? = null
    internal val _fbSuggestions = MutableStateFlow<List<com.musicplayer.lytrix.model.FirebaseSongSuggestion>>(emptyList())
    val fbSuggestions: StateFlow<List<com.musicplayer.lytrix.model.FirebaseSongSuggestion>> = _fbSuggestions.asStateFlow()
    internal val _fbAutoApproveJoins = MutableStateFlow(false)
    val fbAutoApproveJoins: StateFlow<Boolean> = _fbAutoApproveJoins.asStateFlow()
    internal val _fbAutoApproveSuggestions = MutableStateFlow(false)
    val fbAutoApproveSuggestions: StateFlow<Boolean> = _fbAutoApproveSuggestions.asStateFlow()



    internal var titleListener: com.google.firebase.database.ValueEventListener? = null
    internal var vibeListener: com.google.firebase.database.ValueEventListener? = null
    internal var pinnedNoticeListener: com.google.firebase.database.ValueEventListener? = null
    internal var lockListener: com.google.firebase.database.ValueEventListener? = null
    internal var pollListener: com.google.firebase.database.ValueEventListener? = null
    internal var ratingsListener: com.google.firebase.database.ValueEventListener? = null

    internal val _roomTitle = MutableStateFlow("")
    val roomTitle: StateFlow<String> = _roomTitle.asStateFlow()

    internal val _roomVibe = MutableStateFlow("Chill 🎧")
    val roomVibe: StateFlow<String> = _roomVibe.asStateFlow()

    internal val _pinnedNotice = MutableStateFlow("")
    val pinnedNotice: StateFlow<String> = _pinnedNotice.asStateFlow()

    internal val _isRoomLocked = MutableStateFlow(false)
    val isRoomLocked: StateFlow<Boolean> = _isRoomLocked.asStateFlow()

    internal val _activePoll = MutableStateFlow<com.musicplayer.lytrix.model.RoomPoll?>(null)
    val activePoll: StateFlow<com.musicplayer.lytrix.model.RoomPoll?> = _activePoll.asStateFlow()

    internal val _currentRatings = MutableStateFlow<Map<String, Int>>(emptyMap())
    val currentRatings: StateFlow<Map<String, Int>> = _currentRatings.asStateFlow()

    fun setRoomTitle(title: String) {
        if (_myRoomStatus.value != "host" && _myRoomStatus.value != "co_host") return
        val clean = title.trim().take(25)
        _roomTitle.value = clean
        roomDbRef?.child("roomTitle")?.setValue(clean)
    }

    fun setRoomVibe(vibe: String) {
        if (_myRoomStatus.value != "host" && _myRoomStatus.value != "co_host") return
        _roomVibe.value = vibe
        roomDbRef?.child("roomVibe")?.setValue(vibe)
    }

    fun setPinnedNotice(notice: String) {
        if (_myRoomStatus.value != "host" && _myRoomStatus.value != "co_host") return
        val clean = notice.trim().take(120)
        _pinnedNotice.value = clean
        roomDbRef?.child("pinnedNotice")?.setValue(clean)
    }

    fun clearPinnedNotice() {
        if (_myRoomStatus.value != "host" && _myRoomStatus.value != "co_host") return
        _pinnedNotice.value = ""
        roomDbRef?.child("pinnedNotice")?.setValue("")
    }

    fun setRoomLocked(locked: Boolean) {
        if (_myRoomStatus.value != "host") return
        _isRoomLocked.value = locked
        roomDbRef?.child("isLocked")?.setValue(locked)
    }

    fun createPoll(question: String, options: List<String>) {
        val ref = roomDbRef ?: return
        val cleanQ = question.trim().take(60)
        val cleanOpts = options.map { it.trim().take(30) }.filter { it.isNotBlank() }
        if (cleanQ.isBlank() || cleanOpts.size < 2) return
        val pollId = ref.child("activePoll").push().key ?: System.currentTimeMillis().toString()
        val poll = com.musicplayer.lytrix.model.RoomPoll(
            pollId = pollId,
            creatorName = myUserName.ifEmpty { "Host" },
            question = cleanQ,
            options = cleanOpts,
            votes = hashMapOf(),
            active = true,
            createdAt = System.currentTimeMillis()
        )
        ref.child("activePoll").setValue(poll)
    }

    private var lastVotedPollId: String? = null

    fun votePoll(optionIndex: Int) {
        val ref = roomDbRef ?: return
        val status = _myRoomStatus.value
        if (status != "approved" && status != "host" && status != "co_host") return
        val devId = myDeviceId.ifEmpty { appContext?.let { getDeviceId(it) } ?: "" }
        if (devId.isEmpty()) return
        val poll = _activePoll.value ?: return
        if (!poll.active) return
        if (optionIndex !in poll.options.indices) return
        if (poll.votes.containsKey(devId)) return          // আগেই ভোট দিয়েছে
        if (lastVotedPollId == poll.pollId) return         // দ্রুত ডাবল-ট্যাপ আটকাতে
        lastVotedPollId = poll.pollId
        ref.child("activePoll").child("votes").child(devId).setValue(optionIndex)
    }

    fun endPoll() {
        if (_myRoomStatus.value != "host" && _myRoomStatus.value != "co_host") return
        roomDbRef?.child("activePoll")?.removeValue()
        _activePoll.value = null
    }


    internal val dbUrl = "https://lytrix-player-default-rtdb.asia-southeast1.firebasedatabase.app"
    internal var lastSyncedUpdatedAt = 0L
    internal var lastBroadcastedSongId = ""
    // 🔥 নতুন: অন্যের কমান্ড বসানোর প্রতিধ্বনি (echo) আটকানোর জন্য
    internal var ignoreLocalSyncUntil = 0L



    // 🔥 নতুন: ইনফিনিট লোডিং ফিক্সের জন্য
    internal var roomAttemptId = 0
    internal var roomTimeoutJob: Job? = null
    // 🔥 নতুন: অ্যাপ জোর করে বন্ধ হলে Firebase সার্ভার নিজেই "left the room" মেসেজ লিখবে
    private var leaveMsgRef: com.google.firebase.database.DatabaseReference? = null

    fun setPendingRoomCode(code: String) { _pendingRoomCode.value = code }

    fun clearPendingRoomCode() { _pendingRoomCode.value = "" }


    fun getSavedUserName(context: Context): String {
        return context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getString("lt_username", "") ?: ""
    }

    internal fun saveUserName(context: Context, name: String) {
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().putString("lt_username", name.trim()).apply()
    }

    internal fun sendSystemMessage(text: String) {
        if (_myRoomStatus.value == "disconnected") return
        val pushId = roomDbRef?.child("messages")?.push()?.key ?: return
        val chatMessage = com.musicplayer.lytrix.model.ChatMessage(
            senderId = "system", senderName = "System", message = text,
            timestamp = System.currentTimeMillis(), role = "system"
        )
        roomDbRef?.child("messages")?.child(pushId)?.setValue(chatMessage)
    }

    // 🔥 নতুন: Firebase সার্ভারকে আগে থেকেই বলে রাখা — "আমার কানেকশন কেটে গেলে তুমি এই মেসেজটা লিখে দিও"

    private fun registerLeaveMessage() {
        val ref = roomDbRef ?: return
        leaveMsgRef?.onDisconnect()?.cancel()
        val msgRef = ref.child("messages").push()
        leaveMsgRef = msgRef
        msgRef.onDisconnect().setValue(
            mapOf(
                "senderId" to "system",
                "senderName" to "System",
                "message" to "🚶‍♂️ $myUserName left the room",
                "timestamp" to com.google.firebase.database.ServerValue.TIMESTAMP,
                "role" to "system"
            )
        )
    }

    // 🔥 নতুন: ওপরের নির্দেশ বাতিল করা (লিভ বাটন চাপলে, কিক হলে, বা হোস্ট হলে)

    internal fun cancelLeaveMessage() {
        leaveMsgRef?.onDisconnect()?.cancel()
        leaveMsgRef = null
    }

    // ==========================================
    // 💓 PRESENCE HEARTBEAT (অ্যাপ জোর করে কেটে গেলে রুম/মেম্বার পরিষ্কার)
    // ==========================================
    private var heartbeatJob: Job? = null
    private var hostBeatListener: com.google.firebase.database.ValueEventListener? = null
    private var memberBeatsListener: com.google.firebase.database.ValueEventListener? = null
    private var lastHostBeatValue = 0L
    internal var lastHostBeatSeenAt = 0L
    private var offlineMarkAt = 0L
    private val memberBeatValues = HashMap<String, Long>()
    private val memberBeatSeenAt = HashMap<String, Long>()
    private val memberFirstSeenAt = HashMap<String, Long>()
    private val heartbeatIntervalMs = 15_000L     // কত সেকেন্ড পর পর হার্টবিট
    internal val hostDeadTimeoutMs = 5 * 60 * 1000L        // হোস্টের হার্টবিট ৫ মিনিট না বদলালে অটো-মাইগ্রেশন বা রুম ক্লোজ
    private val memberDeadTimeoutMs = 5 * 60 * 1000L      // মেম্বারের হার্টবিট ৫ মিনিট না বদলালে হোস্ট সরাবে
    private val reconnectGraceMs = 40_000L        // নেট ফিরলে এত সময় কাউকে বাদ দেওয়া হবে না

    // ফায়ারবেস সার্ভার টাইম অফসেট হেল্পার
    internal fun withServerOffset(action: (Long) -> Unit) {
        com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
            .getReference(".info/serverTimeOffset")
            .addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                    action(snapshot.getValue(Long::class.java) ?: 0L)
                }
                override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                    action(0L)
                }
            })
    }

    internal fun startPresence(context: Context, ref: com.google.firebase.database.DatabaseReference, deviceId: String) {
        stopPresence()
        val appCtx = context.applicationContext
        val startAt = android.os.SystemClock.elapsedRealtime()
        lastHostBeatValue = 0L
        lastHostBeatSeenAt = startAt
        offlineMarkAt = startAt

        // সবাই হোস্টের হার্টবিট দেখে
        hostBeatListener = object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                val value = snapshot.getValue(Long::class.java) ?: return
                if (value != lastHostBeatValue) {
                    lastHostBeatValue = value
                    lastHostBeatSeenAt = android.os.SystemClock.elapsedRealtime()
                }
            }

            override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
        }
        ref.child("hostHeartbeat").addValueEventListener(hostBeatListener!!)

        heartbeatJob = viewModelScope.launch {
            var lastLoopAt = android.os.SystemClock.elapsedRealtime()
            while (isActive) {
                val now = android.os.SystemClock.elapsedRealtime()
                val status = _myRoomStatus.value
                if (status == "disconnected") break

                // ফোন ঘুমিয়ে ছিল বা অ্যাপ ফ্রিজ ছিল: ভুল করে কাউকে বাদ না দিয়ে একটু সময় দেওয়া
                if (now - lastLoopAt > heartbeatIntervalMs * 3) offlineMarkAt = now
                lastLoopAt = now

                if (!_isNetworkConnected.value) {
                    offlineMarkAt = now
                } else {
                    val graceOver = now - offlineMarkAt > reconnectGraceMs
                    when (status) {
                        "host" -> {
                            ref.child("hostHeartbeat").setValue(com.google.firebase.database.ServerValue.TIMESTAMP)
                            attachMemberBeatsListener(ref)
                            if (graceOver) removeDeadMembers(ref, deviceId, now)
                        }
                        "approved", "co_host" -> {
                            detachMemberBeatsListener(ref)
                            if (_currentListenRoom.value?.members?.containsKey(deviceId) == true) {
                                ref.child("heartbeats").child(deviceId)
                                    .setValue(com.google.firebase.database.ServerValue.TIMESTAMP)
                            }
                        }
                        else -> detachMemberBeatsListener(ref)
                    }

                    // হোস্ট ছাড়া বাকিরা: হোস্টের হার্টবিট থেমে গেলে রুম ছেড়ে দাও
                    if (status != "host" && graceOver && lastHostBeatValue != 0L &&
                        now - lastHostBeatSeenAt > hostDeadTimeoutMs
                    ) {
                        handleHostPresenceLost(appCtx)
                        break
                    }
                }
                delay(heartbeatIntervalMs)
            }
        }
    }

    internal fun stopPresence() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        hostBeatListener?.let { roomDbRef?.child("hostHeartbeat")?.removeEventListener(it) }
        hostBeatListener = null
        detachMemberBeatsListener(roomDbRef)
        memberBeatValues.clear()
        memberBeatSeenAt.clear()
        memberFirstSeenAt.clear()
    }

    // শুধু হোস্ট মেম্বারদের হার্টবিট দেখে
    private fun attachMemberBeatsListener(ref: com.google.firebase.database.DatabaseReference) {
        if (memberBeatsListener != null) return
        val listener = object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                val now = android.os.SystemClock.elapsedRealtime()
                val present = HashSet<String>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val value = child.getValue(Long::class.java) ?: continue
                    present.add(id)
                    if (memberBeatValues[id] != value) {
                        memberBeatValues[id] = value
                        memberBeatSeenAt[id] = now
                    }
                }
                memberBeatValues.keys.retainAll(present)
                memberBeatSeenAt.keys.retainAll(present)
            }

            override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
        }
        memberBeatsListener = listener
        ref.child("heartbeats").addValueEventListener(listener)
    }

    private fun detachMemberBeatsListener(ref: com.google.firebase.database.DatabaseReference?) {
        memberBeatsListener?.let { ref?.child("heartbeats")?.removeEventListener(it) }
        memberBeatsListener = null
    }

    private fun removeDeadMembers(ref: com.google.firebase.database.DatabaseReference, deviceId: String, now: Long) {
        val members = _currentListenRoom.value?.members ?: return
        val activeIds = HashSet<String>()
        for ((id, member) in members) {
            if (id == deviceId || member.status == "pending") continue
            activeIds.add(id)
            val first = memberFirstSeenAt.getOrPut(id) { now }
            val seen = memberBeatSeenAt[id] ?: continue      // হার্টবিট কখনো আসেনি (পুরনো অ্যাপ ভার্সন) → বাদ দেওয়া হবে না
            val last = if (seen > first) seen else first
            if (now - last > memberDeadTimeoutMs) {
                memberBeatSeenAt.remove(id)
                memberBeatValues.remove(id)
                memberFirstSeenAt.remove(id)
                ref.child("members").child(id).removeValue()
                ref.child("coHosts").child(id).removeValue()
                ref.child("heartbeats").child(id).removeValue()
            }
        }
        memberFirstSeenAt.keys.retainAll(activeIds)
    }



    // 🔥 নতুন: ১২ সেকেন্ডে কিছু না হলে লোডিং বন্ধ করবে এবং ঝুলে থাকা লেখা বাতিল করবে





    // 📱 লাইফসাইকেল ভিত্তিক প্রেজেন্স মেথড (অন-স্ক্রিনে থাকলে Online 🟢, ব্যাকগ্রাউন্ডে গেলে Away 💤)

    // 🔄 VIP Lounge (Firebase) ১০ মিনিটের সেশন অটো-রিস্টোর

    // 🔥 মেনশন চেক: "@নাম" এর পরে নামের অংশ থাকলে সেটা অন্য নাম।
    // একাধিক নাম মিলে গেলে (Rafi / Rafi Ahmed) সবচেয়ে লম্বা নামটাকেই মেনশন ধরা হবে।




    internal var pendingMetroSeekPosition: Long? = null
    internal var playerListener: androidx.media3.common.Player.Listener? = null










    // 🔥 নতুন kickMember: যে কিক করছে তার ফোনই সাথে সাথে "X kicked Y" মেসেজ দেবে






    // ==========================================
    // 🎤 VOICE MESSAGE (Listen Together)

    // ==========================================
    internal val _voiceState = MutableStateFlow("idle")   // idle / recording / ready / sending
    val voiceState: StateFlow<String> = _voiceState.asStateFlow()
    internal val _voiceSeconds = MutableStateFlow(0)
    val voiceSeconds: StateFlow<Int> = _voiceSeconds.asStateFlow()
    internal val _playingVoiceId = MutableStateFlow<String?>(null)
    val playingVoiceId: StateFlow<String?> = _playingVoiceId.asStateFlow()
    internal val _loadingVoiceId = MutableStateFlow<String?>(null)
    val loadingVoiceId: StateFlow<String?> = _loadingVoiceId.asStateFlow()
    internal var maxVoiceSeconds = 15                // 💎 ফ্রি ১৫ সেকেন্ড, প্রিমিয়াম ৩০ (রেকর্ডিং শুরুতে ঠিক হয়)
    internal var voiceIsPremium = false
    internal val recordingMusicVolume = 0.1f         // 🎵 রেকর্ডিংয়ের সময় গানের ভলিউম (১০%)
    internal val _voiceMaxSeconds = MutableStateFlow(15)
    val voiceMaxSeconds: StateFlow<Int> = _voiceMaxSeconds.asStateFlow()
    internal var voiceRecorder: android.media.MediaRecorder? = null
    internal var voiceFile: java.io.File? = null
    internal var voiceStartTime = 0L
    internal var voiceFinalSeconds = 0
    internal var voiceTimerJob: Job? = null
    internal var voicePlayer: android.media.MediaPlayer? = null
    internal var voiceLoadJob: Job? = null
    internal var duckedPrevVolume: Float? = null
    internal var voiceEnhancer: android.media.audiofx.LoudnessEnhancer? = null
    internal val voiceBoostMb = 800   // 🔊 ভয়েস প্লে করার সময় +৮ ডেসিবেল (600–1200 এর মধ্যে বদলানো যায়)
    // ভয়েস ডেটা রাখার পাথ: ListenTogetherVoices/{রুমকোড}



    // ---------- রেকর্ডিং ----------


    // রেকর্ডিং থামিয়ে ফাইল রেডি করে। সফল হলে true


    // 🗑️ রেকর্ডিং বাতিল: কিছুই আপলোড হবে না


    // ---------- সেন্ড ----------


    // চ্যাটে ৫০টার বেশি মেসেজ হলে সবচেয়ে পুরনোটা (ভয়েস হলে তার ডেটাসহ) মুছে দেয়


    // ---------- প্লেব্যাক ----------




    // ---------- Audio Ducking ----------




    fun getLyricsProviderNames(context: Context) = com.musicplayer.lytrix.utils.LyricsFetcher.getProviderNames(context)
    val lyricsProviderNames = listOf("YouLyPlus", "BetterLyrics", "SimpMusic", "YouTube Music", "KuGou", "LrcLib")

    fun changeLyricsSource(context: Context) {
        val song = _currentSong.value ?: return
        if (_currentLyrics.value == "LOADING_LYRICS_STATE") {
            Toast.makeText(context, "Already fetching, please wait...", Toast.LENGTH_SHORT).show()
            return
        }

        val activeProviders = getLyricsProviderNames(context)
        val nextIndex = if (_currentLyricsProviderIndex.value == -1) 0 else (_currentLyricsProviderIndex.value + 1) % activeProviders.size
        _currentLyricsProviderIndex.value = nextIndex
        _currentLyrics.value = "LOADING_LYRICS_STATE"
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = com.musicplayer.lytrix.utils.LyricsFetcher.fetchLyricsWithResult(context, song, nextIndex)
                val providerName = activeProviders.getOrElse(nextIndex) { "Unknown" }
                withContext(Dispatchers.Main) {
                    if (result != null && result.lyrics.isNotBlank()) {
                        Toast.makeText(context, "Loaded from $providerName", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "$providerName has no lyrics for this song", Toast.LENGTH_SHORT).show()
                    }
                }

                if (result != null && result.lyrics.isNotBlank() && result.lyrics != "LOADING_LYRICS_STATE") {
                    val prefs = context.getSharedPreferences("lyrics_prefs", Context.MODE_PRIVATE)
                    val lyricsKey = "${song.title}_${song.artist}_lyrics"
                    val providerKey = "${song.title}_${song.artist}_provider"
                    prefs.edit()
                        .putString(lyricsKey, result.lyrics)
                        .putString(providerKey, providerName)
                        .apply()
                    _currentLyrics.value = result.lyrics
                    _currentLyricsProviderName.value = providerName
                } else {
                    _currentLyrics.value = null
                    _currentLyricsProviderName.value = null
                }

            } catch (e: Exception) {
                _currentLyrics.value = null
                _currentLyricsProviderName.value = null
            }
        }
    }

    internal var alarmFadeJob: Job? = null

    /**
     * Triggers wake-up playback for a scheduled [com.musicplayer.lytrix.alarm.MusicAlarmEntry]
     * with optional gentle fade-in volume ramp.
     */


}

fun cleanArtistDisplayName(raw: String): String {
    val artistNameClean = raw.trim()
    val looksLikePlayCount = Regex("""^[\d.,\s]+(?:[kmbKMB]|কো|কোটি|লক্ষ|লাখ|হাজার)?\s*(?:বার|views?|plays?|subscribers?|subs?|likes?|চালানো|reproducciones|vues|aufrufe).*""", RegexOption.IGNORE_CASE)
        .matches(artistNameClean)
    if (looksLikePlayCount) return ""
    var cleaned = raw
        .replace(Regex("""\s*[•·∙․|\-–—]\s*\d+[\d.,]*\s*[kmbKMB]?\s*(?:views?|plays?|subscribers?|subs?|likes?)\b.*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*[•·∙․|\-–—]\s*(?:views?|plays?|subscribers?|subs?|likes?)\b.*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*\d+[\d.,]*\s*[kmbKMB]?\s*(?:views?|plays?)\b.*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*[•·∙․|\-–—,]\s*(?:streamed\s+|premiered\s+)?\d+\s*(?:days?|weeks?|months?|years?|hours?|mins?|minutes?|secs?|seconds?)\s*ago.*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*[•·∙․|\-–—,]\s*(?:\d{1,2}\s+)?(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\b[,\s\d]*.*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*[•·∙․|\-–—]\s*(?:19\d\d|20\d\d)\b.*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*[•·∙․|\-–—]\s*\d{1,4}[/-]\d{1,2}[/-]\d{2,4}.*""", RegexOption.IGNORE_CASE), "")
        .trim()
    val separators = charArrayOf('•', '·', '∙', '․', '|', '-', '–', '—', ',')
    while (cleaned.isNotEmpty() && cleaned.last() in separators) {
        cleaned = cleaned.dropLast(1).trim()
    }

    return cleaned
}

fun extractYouTubeVideoId(text: String?): String? {
    if (text.isNullOrBlank()) return null
    val patterns = listOf(
        Regex("""youtu\.be/([a-zA-Z0-9_-]{11})"""),
        Regex("""[?&]v=([a-zA-Z0-9_-]{11})"""),
        Regex("""youtube\.com/shorts/([a-zA-Z0-9_-]{11})"""),
        Regex("""youtube\.com/embed/([a-zA-Z0-9_-]{11})""")
    )
    for (pattern in patterns) {
        val match = pattern.find(text)
        if (match != null) {
            return match.groupValues[1]
        }
    }
    return null
}
