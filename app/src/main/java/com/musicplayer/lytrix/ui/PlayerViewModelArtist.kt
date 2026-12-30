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


fun PlayerViewModel.loadArtistPage(artistQuery: String, context: Context) {
    viewModelScope.launch(Dispatchers.IO) {
        _isArtistLoading.value = true
        _artistPage.value = null
        try {
            val cleanQuery = cleanArtistDisplayName(artistQuery)
                .replace(Regex("""\d+[\d.,]*\s*[kmbKMB]?\s*(?:views?|plays?|likes?|subscribers?)""", RegexOption.IGNORE_CASE), "")
                .trim()
            var finalArtistId: String? = null

            val curSong = _currentSong.value
            val curIsPodcastOrAb = curSong?.mediaType in listOf("PODCAST", "AUDIOBOOK") ||
                curSong?.filePath in listOf("ONLINE_PODCAST", "ONLINE_AUDIOBOOK")
            val queryExplicitlyPodcastOrAb =
                cleanQuery.startsWith("PODCAST_") || cleanQuery.startsWith("AUDIOBOOK_")
            val matchesCurrentPodcastOrAb = curIsPodcastOrAb && curSong != null && (
                curSong.artist.equals(cleanQuery, ignoreCase = true) ||
                    cleanQuery.equals(curSong.channelId, ignoreCase = true)
                )
            val isPodcastOrAb = queryExplicitlyPodcastOrAb || matchesCurrentPodcastOrAb

            if ((cleanQuery.startsWith("UC") || cleanQuery.startsWith("HC")) && cleanQuery.length >= 20) {
                finalArtistId = cleanQuery
            } else if (isPodcastOrAb && curSong != null && !curSong.channelId.isNullOrBlank() &&
                (curSong.artist.equals(cleanQuery, ignoreCase = true) ||
                 cleanQuery.contains(curSong.artist, ignoreCase = true) ||
                 curSong.artist.contains(cleanQuery, ignoreCase = true))) {
                finalArtistId = curSong.channelId
            } else if (isPodcastOrAb && (curSong?.channelId?.startsWith("UC") == true || cleanQuery.startsWith("UC"))) {
                // Podcast-first resolution for YouTube podcast channels only
                val profileSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                    query = cleanQuery,
                    filter = com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_PROFILE,
                    useAccountContext = false
                ).getOrNull()
                finalArtistId = profileSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.ArtistItem>()
                    ?.firstOrNull { it.title.equals(cleanQuery, ignoreCase = true) || it.title.replace(" ", "").equals(cleanQuery.replace(" ", ""), ignoreCase = true) }?.id

                if (finalArtistId == null) {
                    val podSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                        query = cleanQuery,
                        filter = com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_PODCAST,
                        useAccountContext = false
                    ).getOrNull()
                    finalArtistId = podSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.PodcastItem>()?.firstNotNullOfOrNull { it.author?.id }
                }
            }

            // 🔥 Apple Podcast & Audiobook Channel Fallback: Prevent collision with random YouTube musicians
            if (isPodcastOrAb && (finalArtistId == null || !finalArtistId.startsWith("UC"))) {
                val isAb = _currentMediaCategory.value == "AUDIOBOOK" ||
                        curSong?.mediaType == "AUDIOBOOK" ||
                        curSong?.filePath in listOf("ONLINE_AUDIOBOOK", "OFFLINE_AUDIOBOOK") ||
                        cleanQuery.startsWith("AUDIOBOOK_")
                val safeName = cleanQuery.removePrefix("AUDIOBOOK_").removePrefix("PODCAST_").trim()
                val thumb = curSong?.albumArtUriString ?: ""

                if (isAb) {
                    val searchVideos = com.musicplayer.lytrix.innertube.YouTube.search(
                        query = "$safeName audiobook",
                        filter = com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_VIDEO,
                        useAccountContext = false
                    ).getOrNull()?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.SongItem>()?.map { songItem ->
                        songItem.copy(
                            artists = listOf(com.musicplayer.lytrix.innertube.models.Artist(id = "AUDIOBOOK_$safeName", name = safeName))
                        )
                    } ?: emptyList()

                    val section = com.musicplayer.lytrix.innertube.pages.ArtistSection(
                        title = "Audiobooks by $safeName",
                        items = searchVideos,
                        moreEndpoint = null,
                        layout = com.musicplayer.lytrix.innertube.pages.ArtistSectionLayout.GRID
                    )
                    val page = com.musicplayer.lytrix.innertube.pages.ArtistPage(
                        artist = com.musicplayer.lytrix.innertube.models.ArtistItem(
                            id = "AUDIOBOOK_$safeName",
                            title = safeName,
                            thumbnail = thumb.ifBlank { searchVideos.firstOrNull()?.thumbnail },
                            shuffleEndpoint = null,
                            radioEndpoint = null
                        ),
                        sections = listOf(section),
                        description = "Audiobook Author: $safeName"
                    )
                    _artistPage.value = page
                    _isArtistLoading.value = false
                    return@launch
                } else {
                    val podEpisodes = com.musicplayer.lytrix.innertube.YouTube.search(
                        query = "$safeName podcast",
                        filter = com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_VIDEO,
                        useAccountContext = false
                    ).getOrNull()?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.SongItem>()?.map { songItem ->
                        songItem.copy(
                            artists = listOf(com.musicplayer.lytrix.innertube.models.Artist(id = "PODCAST_$safeName", name = safeName))
                        )
                    } ?: emptyList()

                    val section = com.musicplayer.lytrix.innertube.pages.ArtistSection(
                        title = "Episodes from $safeName",
                        items = podEpisodes,
                        moreEndpoint = null,
                        layout = com.musicplayer.lytrix.innertube.pages.ArtistSectionLayout.LIST
                    )
                    val page = com.musicplayer.lytrix.innertube.pages.ArtistPage(
                        artist = com.musicplayer.lytrix.innertube.models.ArtistItem(
                            id = "PODCAST_$safeName",
                            title = safeName,
                            thumbnail = thumb.ifBlank { podEpisodes.firstOrNull()?.thumbnail },
                            shuffleEndpoint = null,
                            radioEndpoint = null
                        ),
                        sections = listOf(section),
                        description = "Podcast Show: $safeName"
                    )
                    _artistPage.value = page
                    _isArtistLoading.value = false
                    return@launch
                }
            }

            if (finalArtistId == null) {
                val summaryResult = com.musicplayer.lytrix.innertube.YouTube.searchSummary(query = cleanQuery, useAccountContext = false).getOrNull()
                if (summaryResult != null) {
                    for (summary in summaryResult.summaries) {
                        for (item in summary.items) {
                            if (item is com.musicplayer.lytrix.innertube.models.ArtistItem) {
                                val titleMatches = item.title.equals(cleanQuery, ignoreCase = true) ||
                                        item.title.replace(" ", "").equals(cleanQuery.replace(" ", "").replace("·", "").replace("•", ""), ignoreCase = true)
                                if (titleMatches) {
                                    finalArtistId = item.id
                                    break
                                }
                            }
                        }
                        if (finalArtistId != null) break
                    }
                }
            }

            if (finalArtistId == null) {
                fun stripArtistNoise(s: String): String = s
                    .replace(Regex("\\s*-\\s*topic$", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("\\s*(vevo|official|music)$", RegexOption.IGNORE_CASE), "")
                    .trim()
                val strippedQuery = stripArtistNoise(cleanQuery)
                val normQuery = strippedQuery.lowercase().replace(Regex("[^a-z0-9\\u0980-\\u09FF\\u0900-\\u097F]"), "")
                val artistSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                    query = strippedQuery.ifBlank { cleanQuery },
                    filter = com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_ARTIST,
                    useAccountContext = false
                ).getOrNull()
                val artistCandidates = artistSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.ArtistItem>().orEmpty()
                finalArtistId = artistCandidates.firstOrNull {
                    stripArtistNoise(it.title).equals(strippedQuery, ignoreCase = true)
                }?.id ?: artistCandidates.firstOrNull {
                    normQuery.isNotEmpty() &&
                        stripArtistNoise(it.title).lowercase().replace(Regex("[^a-z0-9\\u0980-\\u09FF\\u0900-\\u097F]"), "") == normQuery
                }?.id ?: artistCandidates.firstOrNull {
                    strippedQuery.length >= 3 &&
                        Regex("\\b${Regex.escape(strippedQuery)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(stripArtistNoise(it.title))
                }?.id ?: artistCandidates.firstOrNull()?.id
            }

            if (finalArtistId == null) {
                val profileSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                    query = cleanQuery,
                    filter = com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_PROFILE,
                    useAccountContext = false
                ).getOrNull()
                finalArtistId = profileSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.ArtistItem>()?.firstOrNull()?.id
            }

            if (finalArtistId == null) {
                val podSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                    query = cleanQuery,
                    filter = com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_PODCAST,
                    useAccountContext = false
                ).getOrNull()
                finalArtistId = podSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.PodcastItem>()?.firstNotNullOfOrNull { it.author?.id }
            }

            if (finalArtistId == null) {
                val plSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                    query = cleanQuery,
                    filter = com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
                    useAccountContext = false
                ).getOrNull()
                finalArtistId = plSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.PlaylistItem>()?.firstNotNullOfOrNull { it.author?.id }
            }

                if (finalArtistId == null) {
                    val generalSearch = com.musicplayer.lytrix.innertube.YouTube.search(
                        query = cleanQuery,
                        filter = null,
                        useAccountContext = false
                    ).getOrNull()
                    finalArtistId = generalSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.ArtistItem>()?.firstOrNull()?.id
                        ?: generalSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.PlaylistItem>()?.firstNotNullOfOrNull { it.author?.id }
                        ?: generalSearch?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.SongItem>()?.firstNotNullOfOrNull { it.artists?.firstOrNull()?.id }
                }

            if (finalArtistId != null) {
                val page = com.musicplayer.lytrix.innertube.YouTube.artist(finalArtistId).getOrNull()
                if (page != null) _artistPage.value = page
            } else {
                withContext(Dispatchers.Main) {
                    android.widget.Toast.makeText(context, "Artist or Channel not found.", android.widget.Toast.LENGTH_SHORT).show()
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            _isArtistLoading.value = false
        }
    }
}

fun PlayerViewModel.clearArtistPage() { _artistPage.value = null }

fun PlayerViewModel.resolveAndOpenArtistForVideo(
    videoId: String,
    context: Context,
    onNavigateToArtist: (String) -> Unit,
    fallbackArtistName: String? = null,
) {
    val cleanId = videoId.trim()
    if (cleanId.isBlank() || cleanId.startsWith("spotify_")) {
        if (!fallbackArtistName.isNullOrBlank()) {
            onNavigateToArtist(fallbackArtistName)
        } else {
            Toast.makeText(context, "Artist not found", Toast.LENGTH_SHORT).show()
        }
        return
    }
    viewModelScope.launch(Dispatchers.IO) {
        val player = com.musicplayer.lytrix.innertube.YouTube.player(
            videoId = cleanId,
            client = com.musicplayer.lytrix.innertube.models.YouTubeClient.WEB_REMIX,
        ).getOrNull()
        val target = player?.videoDetails?.channelId?.takeIf { it.startsWith("UC") || it.startsWith("HC") }
            ?: player?.videoDetails?.author?.takeIf { it.isNotBlank() }
            ?: fallbackArtistName?.takeIf { it.isNotBlank() }
        withContext(Dispatchers.Main) {
            if (!target.isNullOrBlank()) {
                onNavigateToArtist(target)
            } else {
                Toast.makeText(context, "Artist not found", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun PlayerViewModel.loadArtistItems(browseId: String, params: String?) {
    viewModelScope.launch(Dispatchers.IO) {
        _artistItemsPage.value = null
        try {
            val endpoint = com.musicplayer.lytrix.innertube.models.BrowseEndpoint(browseId = browseId, params = params)
            _artistItemsPage.value = com.musicplayer.lytrix.innertube.YouTube.artistItems(endpoint).getOrNull()
        } catch (e: Exception) { e.printStackTrace() }
    }
}

fun PlayerViewModel.clearArtistItems() { _artistItemsPage.value = null }

fun PlayerViewModel.toggleArtistSubscribe(
    context: Context,
    artistId: String,
    artistName: String,
    artistThumb: String?,
    channelId: String? = null,
) {
    val prefs = context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
    val oldSet = prefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()
    val newSet = java.util.HashSet<String>(oldSet)
    val willSubscribe = !newSet.contains(artistId)
    if (!willSubscribe) {
        newSet.remove(artistId)
        prefs.edit().remove("artist_data_$artistId").putStringSet("subscribed_ids", newSet).commit()
        Toast.makeText(context, "Unsubscribed from $artistName", Toast.LENGTH_SHORT).show()
    } else {
        newSet.add(artistId)
        val jsonObj = org.json.JSONObject()
        jsonObj.put("id", artistId); jsonObj.put("name", artistName); jsonObj.put("thumbnail", artistThumb ?: "")
        prefs.edit().putString("artist_data_$artistId", jsonObj.toString()).putStringSet("subscribed_ids", newSet).commit()
        Toast.makeText(context, "Subscribed to $artistName", Toast.LENGTH_SHORT).show()
    }
    viewModelScope.launch(Dispatchers.IO) {
        com.musicplayer.lytrix.sync.YtmSyncMutations.syncArtistSubscription(
            context = context,
            artistId = artistId,
            channelId = channelId,
            subscribed = willSubscribe,
        )
    }
}

fun PlayerViewModel.isArtistSubscribed(context: Context, artistId: String): Boolean {
    return context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE).getStringSet("subscribed_ids", emptySet())?.contains(artistId) == true
}

fun PlayerViewModel.togglePodcastChannelSubscribe(context: Context, channelId: String, channelName: String, channelThumb: String?) {
    val prefs = context.getSharedPreferences("subscribed_podcast_channels_prefs", Context.MODE_PRIVATE)
    val oldSet = prefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()
    val newSet = java.util.HashSet<String>(oldSet)
    val willSubscribe = !newSet.contains(channelId)
    if (!willSubscribe) {
        newSet.remove(channelId)
        prefs.edit().remove("channel_data_$channelId").putStringSet("subscribed_ids", newSet).commit()
        Toast.makeText(context, "Unsubscribed from channel $channelName", Toast.LENGTH_SHORT).show()
    } else {
        newSet.add(channelId)
        val jsonObj = org.json.JSONObject()
        jsonObj.put("id", channelId); jsonObj.put("name", channelName); jsonObj.put("thumbnail", channelThumb ?: "")
        prefs.edit().putString("channel_data_$channelId", jsonObj.toString()).putStringSet("subscribed_ids", newSet).commit()
        Toast.makeText(context, "Subscribed to channel $channelName", Toast.LENGTH_SHORT).show()
    }
    viewModelScope.launch(Dispatchers.IO) {
        com.musicplayer.lytrix.sync.YtmSyncMutations.syncPodcastChannelSubscription(
            context = context,
            channelId = channelId,
            subscribed = willSubscribe,
        )
    }
}

fun PlayerViewModel.isPodcastChannelSubscribed(context: Context, channelId: String): Boolean {
    return context.getSharedPreferences("subscribed_podcast_channels_prefs", Context.MODE_PRIVATE).getStringSet("subscribed_ids", emptySet())?.contains(channelId) == true
}

fun PlayerViewModel.toggleAudiobookAuthorSubscribe(context: Context, authorId: String, authorName: String, authorThumb: String?) {
    val prefs = context.getSharedPreferences("subscribed_audiobook_authors_prefs", Context.MODE_PRIVATE)
    val oldSet = prefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()
    val newSet = java.util.HashSet<String>(oldSet)
    if (newSet.contains(authorId)) {
        newSet.remove(authorId)
        prefs.edit().remove("author_data_$authorId").putStringSet("subscribed_ids", newSet).apply()
        Toast.makeText(context, "Unsubscribed from $authorName", Toast.LENGTH_SHORT).show()
    } else {
        newSet.add(authorId)
        val jsonObj = org.json.JSONObject()
        jsonObj.put("id", authorId); jsonObj.put("name", authorName); jsonObj.put("thumbnail", authorThumb ?: "")
        prefs.edit().putString("author_data_$authorId", jsonObj.toString()).putStringSet("subscribed_ids", newSet).apply()
        Toast.makeText(context, "Subscribed to $authorName", Toast.LENGTH_SHORT).show()
    }
}

fun PlayerViewModel.isAudiobookAuthorSubscribed(context: Context, authorId: String): Boolean {
    return context.getSharedPreferences("subscribed_audiobook_authors_prefs", Context.MODE_PRIVATE).getStringSet("subscribed_ids", emptySet())?.contains(authorId) == true
}
