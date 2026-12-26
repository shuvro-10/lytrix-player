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


fun PlayerViewModel.playMusicAlarm(
    context: Context,
    alarm: com.musicplayer.lytrix.alarm.MusicAlarmEntry
): Boolean {
    viewModelScope.launch {
        var controllerWaited = 0
        while (mediaController == null && controllerWaited < 4000) {
            delay(150)
            controllerWaited += 150
        }

        if (alarm.sourceType == com.musicplayer.lytrix.alarm.AlarmSourceType.SPECIFIC_SONG &&
            (alarm.songId.isNotBlank() || alarm.songUri.isNotBlank())
        ) {
            if (alarm.songIsOnline) {
                val ytId = extractYouTubeVideoId(alarm.songUri) ?: alarm.songId
                val downloadedFile = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveAudioFile(
                    context,
                    ytId,
                    alarm.songTitle
                )
                if (downloadedFile != null && downloadedFile.exists()) {
                    val localAlarmSong = Song(
                        id = ytId.hashCode().toLong(),
                        title = alarm.songTitle.ifBlank { "Alarm Song" },
                        artist = alarm.songArtist.ifBlank { "Unknown Artist" },
                        album = "Offline Downloaded",
                        duration = 0L,
                        uriString = "file://" + downloadedFile.absolutePath,
                        filePath = "OFFLINE",
                        albumArtUriString = alarm.songArtUrl.ifBlank { null },
                        originalId = ytId,
                    )
                    playSong(localAlarmSong, listOf(localAlarmSong))
                    startAlarmFadeIn(alarm.fadeInSeconds)
                    return@launch
                }
                if (isDeviceOnline(context)) {
                    val isDirectHttpAudio = alarm.songUri.startsWith("http") &&
                        !alarm.songUri.contains("youtube.com", ignoreCase = true) &&
                        !alarm.songUri.contains("youtu.be", ignoreCase = true)
                    if (isDirectHttpAudio) {
                        val onlineSong = Song(
                            id = alarm.songId.hashCode().toLong(),
                            title = alarm.songTitle.ifBlank { "Alarm Song" },
                            artist = alarm.songArtist.ifBlank { "Unknown Artist" },
                            album = "Music Alarm",
                            duration = 0L,
                            uriString = alarm.songUri,
                            filePath = "ONLINE",
                            albumArtUriString = alarm.songArtUrl.ifBlank { null },
                            originalId = alarm.songId
                        )
                        playSong(onlineSong, listOf(onlineSong))
                    } else {
                        playLytrixPlaylist(
                            listOf(
                                PlayerViewModel.YtMusicTrack(
                                    id = ytId,
                                    title = alarm.songTitle.ifBlank { "Alarm Song" },
                                    artist = alarm.songArtist.ifBlank { "" },
                                    thumbnailUrl = alarm.songArtUrl
                                )
                            ),
                            0,
                            context
                        )
                    }
                    startAlarmFadeIn(alarm.fadeInSeconds)
                    return@launch
                }
                // Offline & not downloaded -> fall through to local / ringtone fallback below
            } else {
                var waitedLocal = 0
                while (_songsList.value.isEmpty() && waitedLocal < 3000) {
                    delay(150)
                    waitedLocal += 150
                }
                val allLocal = _songsList.value
                val matched = allLocal.firstOrNull {
                    it.id.toString() == alarm.songId || (alarm.songUri.isNotBlank() && it.uriString == alarm.songUri)
                } ?: alarm.songUri.takeIf { it.isNotBlank() }?.let { uri ->
                    Song(
                        id = alarm.songId.toLongOrNull() ?: uri.hashCode().toLong(),
                        title = alarm.songTitle.ifBlank { "Alarm Song" },
                        artist = alarm.songArtist.ifBlank { "Unknown Artist" },
                        album = "Music Alarm",
                        duration = 0L,
                        uriString = uri,
                        albumArtUriString = alarm.songArtUrl.ifBlank { null }
                    )
                }
                if (matched != null) {
                    val tail = allLocal.filter { it.id != matched.id }.take(15)
                    playSong(matched, listOf(matched) + tail)
                    startAlarmFadeIn(alarm.fadeInSeconds)
                    return@launch
                }
            }
        }

        if (alarm.sourceType == com.musicplayer.lytrix.alarm.AlarmSourceType.ONLINE_PLAYLIST && alarm.playlistId.isNotBlank()) {
            val onlineTracks = withContext(Dispatchers.IO) {
                val sp = context.getSharedPreferences("online_pl_${alarm.playlistId}", Context.MODE_PRIVATE)
                sp.all.values.mapNotNull { raw ->
                    runCatching {
                        val o = org.json.JSONObject(raw.toString())
                        PlayerViewModel.YtMusicTrack(
                            id = o.optString("id"),
                            title = o.optString("name", o.optString("title", "Alarm Track")),
                            artist = o.optString("artist", ""),
                            thumbnailUrl = o.optString("imageUrl", "")
                        )
                    }.getOrNull()
                }
            }
            val offlineSavedTracks = onlineTracks.filter {
                com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, it.id, it.title)
            }
            val playableTracks = if (isDeviceOnline(context)) onlineTracks else offlineSavedTracks
            if (playableTracks.isNotEmpty()) {
                val ordered = if (alarm.randomTrack) playableTracks.shuffled() else playableTracks
                playLytrixPlaylist(ordered, 0, context)
                startAlarmFadeIn(alarm.fadeInSeconds)
                return@launch
            }
        }

        var waitedSongs = 0
        while (_songsList.value.isEmpty() && waitedSongs < 3000) {
            delay(150)
            waitedSongs += 150
        }

        val allLocal = _songsList.value
        val chosenList: List<Song> = when (alarm.sourceType) {
            com.musicplayer.lytrix.alarm.AlarmSourceType.LIKED -> {
                val favSet = favoriteSongIds.value.toSet()
                allLocal.filter { it.id in favSet }.ifEmpty { allLocal }
            }
            com.musicplayer.lytrix.alarm.AlarmSourceType.RECENT -> {
                val recentSet = recentSongIds.value
                recentSet.mapNotNull { rid -> allLocal.find { it.id == rid } }.ifEmpty { allLocal }
            }
            com.musicplayer.lytrix.alarm.AlarmSourceType.LOCAL_PLAYLIST -> {
                val plId = alarm.playlistId.toLongOrNull()
                if (plId != null) {
                    val ids = withContext(Dispatchers.IO) {
                        com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
                            .playlistDao().getPlaylistCrossRefs(plId).first().map { it.songId }
                    }
                    ids.mapNotNull { id -> allLocal.find { it.id == id } }.ifEmpty { allLocal }
                } else allLocal
            }
            else -> allLocal
        }

        if (chosenList.isEmpty()) {
            com.musicplayer.lytrix.alarm.MusicAlarmReceiver.playFallbackRingtone(context)
            return@launch
        }

        val finalQueue = if (alarm.randomTrack) chosenList.shuffled() else chosenList
        playSong(finalQueue.first(), finalQueue)
        startAlarmFadeIn(alarm.fadeInSeconds)
    }
    return true
}

internal fun PlayerViewModel.isDeviceOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return false
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

internal fun PlayerViewModel.startAlarmFadeIn(fadeInSeconds: Int) {
    alarmFadeJob?.cancel()
    if (fadeInSeconds <= 0) {
        PlaybackService.setPlaybackVolume(1.0f)
        mediaController?.volume = 1.0f
        return
    }
    alarmFadeJob = viewModelScope.launch {
        val steps = 20
        val stepDelay = (fadeInSeconds * 1000L / steps).coerceAtLeast(150L)
        for (i in 1..steps) {
            val vol = 0.08f + (0.92f * (i.toFloat() / steps))
            PlaybackService.setPlaybackVolume(vol)
            mediaController?.volume = vol
            delay(stepDelay)
        }
    }
}
