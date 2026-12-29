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


fun PlayerViewModel.searchLytrixSongs(query: String, context: android.content.Context) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            android.widget.Toast.makeText(context, "Searching YouTube...", android.widget.Toast.LENGTH_SHORT).show()
        }

        try {
            // NewPipe-কে ডাইরেক্ট ইউটিউব সার্চ করতে বলা হলো
            val searchExtractor = ServiceList.YouTube.getSearchExtractor(query)
            searchExtractor.fetchPage()
            val songs = mutableListOf<com.musicplayer.lytrix.LytrixSongItem>()
            // সার্চ রেজাল্ট থেকে একটা একটা করে গান নেওয়া হচ্ছে
            for (item in searchExtractor.initialPage.items) {
                // আমরা শুধু ভিডিও/গান নেব, কোনো চ্যানেল বা প্লেলিস্ট নেববিধা
                if (item is StreamInfoItem) {
                    // 🔥 বেস্ট কোয়ালিটি থাম্বনেইল বের করার লজিক
                    val highResThumb = item.thumbnails.maxByOrNull { it.width }?.url ?: ""
                    // 🔥 সেকেন্ডকে মিনিট:সেকেন্ড ফরম্যাটে (যেমন 3:45) কনভার্ট করা
                    val durationInSeconds = item.duration
                    val min = durationInSeconds / 60
                    val sec = durationInSeconds % 60
                    val durationStr = String.format("%02d:%02d", min, sec)
                    // ভিডিওর লিংক থেকে শুধু ID টা বের করা
                    val videoId = item.url.replace("https://www.youtube.com/watch?v=", "")
                    songs.add(
                        com.musicplayer.lytrix.LytrixSongItem(
                            videoId = videoId,
                            title = item.name,
                            artist = item.uploaderName, // ইউটিউব চ্যানেলের নামটা আর্টিস্ট হিসেবে যাবে
                            thumbnailUrl = highResThumb,
                            duration = durationStr
                        )
                    )
                }
            }

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                _lytrixSearchResults.value = songs
            }

        } catch (e: Exception) {
            e.printStackTrace()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                android.widget.Toast.makeText(context, "Search Error: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun PlayerViewModel.loadSearchHistory(context: Context) {
    val prefs = context.getSharedPreferences("yt_search_history", Context.MODE_PRIVATE)
    val history = prefs.getString("history", "")?.split("||")?.filter { it.isNotBlank() } ?: emptyList()
    _searchHistory.value = history
    _searchHistoryClearedAt.value = prefs.getLong("recent_search_songs_cleared_at", 0L)
}

fun PlayerViewModel.saveSearchQuery(context: Context, query: String) {
    if (query.isBlank()) return
    if (com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager.isPauseSearchHistory(context)) return
    val prefs = context.getSharedPreferences("yt_search_history", Context.MODE_PRIVATE)
    val history = prefs.getString("history", "")?.split("||")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
    history.remove(query)
    history.add(0, query) // নতুন সার্চ সবসময় ওপরে থাকবে
    val newList = history.take(10) // সর্বোচ্চ ১০টা হিস্ট্রি সেভ রাখবে
    prefs.edit().putString("history", newList.joinToString("||")).apply()
    _searchHistory.value = newList
}

fun PlayerViewModel.removeSearchQuery(context: Context, query: String) {
    val prefs = context.getSharedPreferences("yt_search_history", Context.MODE_PRIVATE)
    val history = prefs.getString("history", "")?.split("||")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
    history.remove(query)
    prefs.edit().putString("history", history.joinToString("||")).apply()
    _searchHistory.value = history
}

fun PlayerViewModel.clearSearchHistory(context: Context) {
    val clearedAt = System.currentTimeMillis()
    val prefs = context.getSharedPreferences("yt_search_history", Context.MODE_PRIVATE)
    prefs.edit()
        .remove("history")
        .putLong("recent_search_songs_cleared_at", clearedAt)
        .apply()
    _searchHistory.value = emptyList()
    _searchHistoryClearedAt.value = clearedAt
}

fun PlayerViewModel.clearOnlineListenHistory(context: Context) {
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
            db.onlineHistoryDao().clearOnlineHistory()
            val prefs = context.getSharedPreferences("yt_history_db", Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        clearAllNotInterested()
        loadSpeedDial()
    }
}

fun PlayerViewModel.trackOnlineHistory(
    songId: String,
    title: String,
    artist: String,
    imageUrl: String,
    source: String,
    duration: Long = 0L,
    uriString: String = ""
) {
    val context = appContext ?: return
    if (com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager.isPauseListenHistory(context)) return
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
            val dao = db.onlineHistoryDao()
            // Preserve every play session row so play counts & Wrapped stats count repeated plays accurately.
            // History UI deduplicates by songId via distinctBy { it.songId }.
            val rowId = dao.insertOnlineHistory(
                com.musicplayer.lytrix.db.OnlineHistoryEntity(
                    songId = songId,
                    title = title,
                    artist = artist,
                    imageUrl = imageUrl,
                    source = source,
                    timestamp = System.currentTimeMillis(),
                    duration = duration,
                    uriString = uriString
                )
            )
            lastOnlineHistoryRowId = rowId
            lastOnlineHistorySongId = songId
            if (duration > 0L) {
                dao.backfillMissingDuration(songId, duration)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

fun PlayerViewModel.deleteOnlineHistoryItem(id: Long) {
    val context = appContext ?: return
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
            db.onlineHistoryDao().deleteHistoryItem(id)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

fun PlayerViewModel.deleteOnlineHistoryBySongId(songId: String) {
    val context = appContext ?: return
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
            db.onlineHistoryDao().deleteHistoryBySongId(songId)
            val prefs = context.getSharedPreferences("yt_history_db", Context.MODE_PRIVATE)
            val historyJson = prefs.getString("history_list", "[]") ?: "[]"
            val jsonArray = org.json.JSONArray(historyJson)
            val filtered = org.json.JSONArray()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                if (obj.optString("id") != songId) {
                    filtered.put(obj)
                }
            }
            prefs.edit().putString("history_list", filtered.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

fun PlayerViewModel.fetchRemoteHistory() {
    viewModelScope.launch(Dispatchers.IO) {
        if (_remoteHistoryPage.value == null) {
            _isRemoteHistoryLoading.value = true
        }
        try {
            val result = com.musicplayer.lytrix.innertube.YouTube.musicHistory().getOrNull()
            if (result != null) {
                _remoteHistoryPage.value = result
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            _isRemoteHistoryLoading.value = false
        }
    }
}

fun PlayerViewModel.removeRemoteHistoryItem(
    context: Context,
    song: com.musicplayer.lytrix.innertube.models.SongItem,
) {
    val token = song.historyFeedbackToken?.takeIf { it.isNotBlank() }
    if (token == null) {
        android.widget.Toast.makeText(context, "Unavailable for this item", android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    viewModelScope.launch(Dispatchers.IO) {
        val result = com.musicplayer.lytrix.innertube.YouTube.feedback(listOf(token))
        kotlinx.coroutines.withContext(Dispatchers.Main) {
            if (result.isSuccess) {
                val current = _remoteHistoryPage.value
                if (current != null) {
                    val updatedSections = current.sections.orEmpty().mapNotNull { sec ->
                        val filtered = sec.songs.filterNot {
                            it.historyFeedbackToken == token || (it.id == song.id && it.title == song.title)
                        }
                        if (filtered.isEmpty()) null else sec.copy(songs = filtered)
                    }
                    _remoteHistoryPage.value = current.copy(sections = updatedSections)
                }
                android.widget.Toast.makeText(context, "Removed from YouTube history", android.widget.Toast.LENGTH_SHORT).show()
            } else {
                android.widget.Toast.makeText(context, "Could not remove from YouTube history", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun PlayerViewModel.clearAllListenHistory(context: Context) {
    clearOnlineListenHistory(context)
}

fun PlayerViewModel.clearLocalListenHistory(context: Context) {
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
            db.songMetadataDao().clearListenHistory()
            db.playtimeDao().clearPlaytimeStats()
            db.audioHistoryDao().clearAudioHistory()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        kotlinx.coroutines.withContext(Dispatchers.Main) {
            _recentSongIds.value = emptyList()
            _mostPlayedSongIds.value = emptyList()
            _mostPlayedSongIdsForSort.value = emptyList()
            _playCounts.value = emptyMap()
        }
    }
}

fun PlayerViewModel.prepareInnerTubeSearch() {
    innerTubeSearchJob?.cancel()
    _isSearchingInnerTube.value = true
    _innerTubeSearchResults.value = emptyList()
}

fun PlayerViewModel.fetchSearchSuggestions(query: String) {
    if (query.isBlank()) {
        _searchSuggestions.value = emptyList()
        return
    }

    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val result = com.musicplayer.lytrix.innertube.YouTube.searchSuggestions(query).getOrNull()
            _searchSuggestions.value = result?.queries ?: emptyList()
        } catch (e: Exception) {
            _searchSuggestions.value = emptyList()
        }
    }
}

private fun PlayerViewModel.mapYtSearchItemToTrack(
    item: com.musicplayer.lytrix.innertube.models.YTItem,
    isEpisodeContext: Boolean = false,
    isProfileContext: Boolean = false,
    isVideoContext: Boolean = false,
): PlayerViewModel.YtMusicTrack? = when (item) {
    is com.musicplayer.lytrix.innertube.models.SongItem -> {
        val dur = item.duration?.takeIf { it > 0 }?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) }
        if (isEpisodeContext) {
            PlayerViewModel.YtMusicTrack(
                id = item.id,
                title = item.title,
                artist = item.artists.joinToString(", ") { it.name }.ifBlank { "Episode" },
                thumbnailUrl = item.thumbnail,
                playCount = dur.orEmpty(),
                itemType = "Episode",
                explicit = item.explicit,
            )
        } else {
            val mvType =
                item.endpoint
                    ?.watchEndpointMusicSupportedConfigs
                    ?.watchEndpointMusicConfig
                    ?.musicVideoType
            val isVideo = isVideoContext ||
                mvType == com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.MUSIC_VIDEO_TYPE_OMV ||
                mvType == com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.MUSIC_VIDEO_TYPE_UGC
            val meta = listOfNotNull(
                dur?.takeIf { it.isNotBlank() && !isVideo },
                item.viewCountText?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            PlayerViewModel.YtMusicTrack(
                id = item.id,
                title = item.title,
                artist = item.artists.joinToString(", ") { it.name }.ifBlank { "Unknown" },
                thumbnailUrl = item.thumbnail,
                playCount = meta,
                itemType = if (isVideo) "Video" else "Song",
                explicit = item.explicit,
                primaryArtistId = item.artists.firstOrNull { !it.id.isNullOrBlank() }?.id,
            )
        }
    }

    is com.musicplayer.lytrix.innertube.models.AlbumItem -> {
        val releaseLabel = when (item.releaseType) {
            com.musicplayer.lytrix.innertube.models.AlbumReleaseType.SINGLE -> "Single"
            com.musicplayer.lytrix.innertube.models.AlbumReleaseType.EP -> "EP"
            else -> "Album"
        }
        val author = item.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() }
        val yearStr = item.year?.takeIf { it > 0 }?.toString()
        val subtitle = listOfNotNull(releaseLabel, author, yearStr).joinToString(" · ")
        PlayerViewModel.YtMusicTrack(
            id = item.browseId,
            title = item.title,
            artist = subtitle,
            thumbnailUrl = item.thumbnail,
            playCount = "",
            itemType = "Album",
            explicit = item.explicit,
        )
    }

    is com.musicplayer.lytrix.innertube.models.ArtistItem -> {
        val isProfile = item.isProfile || isProfileContext
        val subtitle = if (isProfile) "Profile" else "Artist"
        val count = item.monthlyListenerCountText?.takeIf { it.isNotBlank() }
            ?: item.subscriberCountText?.takeIf { it.isNotBlank() }
            ?: ""
        PlayerViewModel.YtMusicTrack(
            id = item.id,
            title = item.title,
            artist = subtitle,
            thumbnailUrl = item.thumbnail.orEmpty(),
            playCount = count,
            itemType = if (isProfile) "Profile" else "Artist",
        )
    }

    is com.musicplayer.lytrix.innertube.models.PlaylistItem -> {
        val authorName = item.author?.name?.takeIf { it.isNotBlank() } ?: "YouTube Music"
        val count = item.songCountText?.takeIf { it.isNotBlank() } ?: item.viewCountText?.takeIf { it.isNotBlank() } ?: ""
        PlayerViewModel.YtMusicTrack(
            id = item.id,
            title = item.title,
            artist = authorName,
            thumbnailUrl = item.thumbnail.orEmpty(),
            playCount = count,
            itemType = "Playlist",
        )
    }

    is com.musicplayer.lytrix.innertube.models.VideoItem -> {
        val dur = item.duration?.takeIf { it > 0 }?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) }
        val meta = listOfNotNull(
            dur?.takeIf { it.isNotBlank() },
            item.viewCountText?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        PlayerViewModel.YtMusicTrack(
            id = item.id,
            title = item.title,
            artist = cleanArtistDisplayName(item.authors?.joinToString(", ") { it.name }.orEmpty().ifBlank { "Unknown" }),
            thumbnailUrl = item.thumbnail,
            playCount = meta,
            itemType = "Video",
            explicit = item.explicit,
        )
    }

    is com.musicplayer.lytrix.innertube.models.PodcastItem -> {
        val authorName = item.author?.name?.takeIf { it.isNotBlank() }
        val podcastText = listOfNotNull("Podcast", authorName).joinToString(" · ")
        PlayerViewModel.YtMusicTrack(
            id = item.id,
            title = item.title,
            artist = podcastText,
            thumbnailUrl = item.thumbnail.orEmpty(),
            playCount = item.episodeCountText.orEmpty(),
            itemType = "Podcast",
        )
    }

    is com.musicplayer.lytrix.innertube.models.EpisodeItem -> {
        val rawAuthor = item.podcast?.name ?: item.author?.name ?: "Episode"
        val authorName = cleanArtistDisplayName(rawAuthor)
        val durationStr = item.duration?.takeIf { it > 0 }?.let { android.text.format.DateUtils.formatElapsedTime(it.toLong()) }
        val meta = listOfNotNull(item.publishDateText?.takeIf { it.isNotBlank() }, durationStr?.takeIf { it.isNotBlank() }).joinToString(" · ")
        PlayerViewModel.YtMusicTrack(
            id = item.id,
            title = item.title,
            artist = authorName,
            thumbnailUrl = item.thumbnail.orEmpty(),
            playCount = meta,
            itemType = "Episode",
        )
    }

    else -> null
}

fun PlayerViewModel.searchInnerTube(query: String, filterContext: String, debounceMs: Long = 0L) {
    innerTubeSearchJob?.cancel()
    innerTubeLoadMoreJob?.cancel()
    innerTubeSearchContinuation = null
    innerTubeSearchActiveFilter = filterContext
    _isLoadingMoreInnerTubeSearch.value = false
    _isSearchingInnerTube.value = true
    _innerTubeSearchResults.value = emptyList()
    var launchedJob: kotlinx.coroutines.Job? = null
    launchedJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            if (debounceMs > 0L) {
                kotlinx.coroutines.delay(debounceMs)
            }
            if (filterContext == "All") {
                val filterCfg = appContext?.let {
                    com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(it)
                }
                val result = com.musicplayer.lytrix.innertube.YouTube.searchSummary(query, useAccountContext = false).getOrNull()
                val sections = result?.summaries?.mapNotNull { summary ->
                    val isEpisodeSummary = summary.title.equals("Episodes", ignoreCase = true)
                    val isProfileSummary = summary.title.equals("Profiles", ignoreCase = true)
                    val isVideoSummary = summary.title.equals("Videos", ignoreCase = true)
                    val tracks = summary.items
                        .filterNot { item ->
                            filterCfg != null && shouldFilterSearchItem(item, filterCfg)
                        }
                        .mapNotNull { item ->
                            mapYtSearchItemToTrack(
                                item,
                                isEpisodeContext = isEpisodeSummary,
                                isProfileContext = isProfileSummary,
                                isVideoContext = isVideoSummary,
                            )
                        }
                    if (tracks.isEmpty()) null else PlayerViewModel.YtMusicSection(summary.title, tracks)
                } ?: emptyList()
                _innerTubeSearchResults.value = sections
                _lastCompletedInnerTubeSearchKey.value = "$query|$filterContext"
            } else {
                val ytFilter = when (filterContext) {
                    "Songs", "Tracks" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_SONG
                    "Videos" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_VIDEO
                    "Albums" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_ALBUM
                    "Artists" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_ARTIST
                    "Featured Playlists", "Playlists" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST
                    "Community playlists" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST
                    "Podcasts" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_PODCAST
                    "Episodes" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_EPISODE
                    "Profiles" -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_PROFILE
                    else -> com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_SONG
                }

                val isEp = filterContext.equals("Episodes", ignoreCase = true)
                val isProf = filterContext.equals("Profiles", ignoreCase = true)
                val filterCfg = appContext?.let {
                    com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(it)
                }
                val result = com.musicplayer.lytrix.innertube.YouTube.search(query, ytFilter, useAccountContext = false).getOrNull()
                innerTubeSearchContinuation = result?.continuation
                val tracks = result?.items
                    ?.filterNot { item ->
                        filterCfg != null && shouldFilterSearchItem(item, filterCfg)
                    }
                    ?.mapNotNull { item ->
                        mapYtSearchItemToTrack(item, isEpisodeContext = isEp, isProfileContext = isProf)
                    } ?: emptyList()
                _innerTubeSearchResults.value = if (tracks.isEmpty()) emptyList() else listOf(PlayerViewModel.YtMusicSection(filterContext, tracks))
                _lastCompletedInnerTubeSearchKey.value = "$query|$filterContext"
            }

        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            if (launchedJob === innerTubeSearchJob) {
                _innerTubeSearchResults.value = emptyList()
                _lastCompletedInnerTubeSearchKey.value = "$query|$filterContext"
            }
        } finally {
            if (launchedJob === innerTubeSearchJob && kotlinx.coroutines.currentCoroutineContext().isActive) {
                _isSearchingInnerTube.value = false
            }
        }
    }
    innerTubeSearchJob = launchedJob
}

private fun shouldFilterSearchItem(
    item: com.musicplayer.lytrix.innertube.models.YTItem,
    cfg: com.musicplayer.lytrix.data.preferences.PlaybackAndLocaleConfig,
): Boolean {
    val artistText = when (item) {
        is com.musicplayer.lytrix.innertube.models.SongItem -> item.artists.joinToString(", ") { it.name }
        is com.musicplayer.lytrix.innertube.models.AlbumItem -> item.artists?.joinToString(", ") { it.name }.orEmpty()
        is com.musicplayer.lytrix.innertube.models.ArtistItem -> item.title
        else -> ""
    }
    val durationMs = (item as? com.musicplayer.lytrix.innertube.models.SongItem)?.duration?.let { it * 1000L } ?: 0L
    return com.musicplayer.lytrix.data.preferences.ContentFilterHelper.shouldHideTrack(
        artist = artistText,
        explicit = item.explicit,
        durationMs = durationMs,
        config = cfg,
    )
}

fun PlayerViewModel.loadMoreInnerTubeSearch() {
    val cont = innerTubeSearchContinuation?.takeIf { it.isNotBlank() } ?: return
    val filterContext = innerTubeSearchActiveFilter
    if (filterContext == "All" || _isSearchingInnerTube.value || _isLoadingMoreInnerTubeSearch.value) return
    _isLoadingMoreInnerTubeSearch.value = true
    innerTubeLoadMoreJob?.cancel()
    innerTubeLoadMoreJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val isEp = filterContext.equals("Episodes", ignoreCase = true)
            val isProf = filterContext.equals("Profiles", ignoreCase = true)
            val filterCfg = appContext?.let {
                com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(it)
            }
            val page = com.musicplayer.lytrix.innertube.YouTube.searchContinuation(cont, useAccountContext = false).getOrNull()
            innerTubeSearchContinuation = page?.continuation
            val more = page?.items
                ?.filterNot { item ->
                    filterCfg != null && shouldFilterSearchItem(item, filterCfg)
                }
                ?.mapNotNull { item ->
                    mapYtSearchItemToTrack(item, isEpisodeContext = isEp, isProfileContext = isProf)
                }.orEmpty()
            if (more.isNotEmpty()) {
                val current = _innerTubeSearchResults.value.firstOrNull()?.tracks.orEmpty()
                val merged = (current + more).distinctBy { "${it.itemType}:${it.id}" }
                _innerTubeSearchResults.value = listOf(PlayerViewModel.YtMusicSection(filterContext, merged))
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            innerTubeSearchContinuation = null
        } finally {
            _isLoadingMoreInnerTubeSearch.value = false
        }
    }
}

fun PlayerViewModel.startShazamRecognition(context: Context) {
    if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
        android.widget.Toast.makeText(context, "Microphone permission required!", android.widget.Toast.LENGTH_SHORT).show()
        return
    }

    shazamJob?.cancel() // আগের কোনো প্রসেস চললে ক্যানসেল করবে
    shazamJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        _shazamState.value = com.musicplayer.lytrix.shazam.RecognitionStatus.Listening
        val sampleRate = 16000
        val channelConfig = android.media.AudioFormat.CHANNEL_IN_MONO
        val audioFormat = android.media.AudioFormat.ENCODING_PCM_16BIT
        val bufferSize = android.media.AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat) * 2
        // 🔥 ম্যাজিক ফিক্স ১: UNPROCESSED বা VOICE_RECOGNITION ইউজ করা, যাতে নয়েজ ক্যান্সেলেশন মিউজিক নষ্ট না করে
        var audioSource = android.media.MediaRecorder.AudioSource.UNPROCESSED
        var audioRecord = android.media.AudioRecord(audioSource, sampleRate, channelConfig, audioFormat, bufferSize)
        if (audioRecord.state != android.media.AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            audioSource = android.media.MediaRecorder.AudioSource.VOICE_RECOGNITION
            audioRecord = android.media.AudioRecord(audioSource, sampleRate, channelConfig, audioFormat, bufferSize)
        }

        val generator = com.musicplayer.lytrix.shazam.ShazamSignatureGenerator()
        val audioBuffer = ShortArray(bufferSize)
        try {
            audioRecord.startRecording()
            val startTime = System.currentTimeMillis()
            var signature: com.musicplayer.lytrix.shazam.ShazamSignature? = null
            // 🔥 ম্যাজিক ফিক্স: ম্যাক্স ১৫ সেকেন্ড শুনবে, কিন্তু ৭ সেকেন্ডের আগে সিগনেচার চেক করবে না
            while (isActive && System.currentTimeMillis() - startTime < 15000) {
                val read = audioRecord.read(audioBuffer, 0, audioBuffer.size)
                if (read > 0) {
                    generator.feedPcm16Mono(audioBuffer.copyOfRange(0, read))
                    // ৭ সেকেন্ড পার হওয়ার পর সিগনেচার চেক করবে, যাতে স্ট্রং ডেটা যায়
                    if (System.currentTimeMillis() - startTime > 7000) {
                        signature = generator.nextSignatureOrNull()
                        if (signature != null) break
                    }
                }
            }

            // লুপ শেষ হওয়ার পর যদি সিগনেচার না নিয়ে থাকে
            if (signature == null) {
                signature = generator.nextSignatureOrNull()
            }

            audioRecord.stop()
            audioRecord.release()
            if (!isActive) return@launch // যদি ইউজার Cancel বাটনে ক্লিক করে
            _shazamState.value = com.musicplayer.lytrix.shazam.RecognitionStatus.Processing
            if (signature == null) {
                _shazamState.value = com.musicplayer.lytrix.shazam.RecognitionStatus.NoMatch("Could not catch the audio clearly.")
                return@launch
            }

            val result = com.musicplayer.lytrix.shazam.Shazam.recognize(signature.uri, signature.sampleDurationMs)
            if (!isActive) return@launch // আবার চেক, যদি ইউজার কেটে দেয়
            result.fold(
                onSuccess = { recognized ->
                    _shazamState.value = com.musicplayer.lytrix.shazam.RecognitionStatus.Success(recognized)
                },
                onFailure = { error ->
                    _shazamState.value = com.musicplayer.lytrix.shazam.RecognitionStatus.NoMatch("No match found")
                }

            )
        } catch (e: Exception) {
            e.printStackTrace()
            audioRecord.release()
            if (isActive) {
                _shazamState.value = com.musicplayer.lytrix.shazam.RecognitionStatus.Error("Microphone Error!")
            }
        }
    }
}

fun PlayerViewModel.cancelShazamRecognition() {
    shazamJob?.cancel()
    _shazamState.value = com.musicplayer.lytrix.shazam.RecognitionStatus.Ready
}
