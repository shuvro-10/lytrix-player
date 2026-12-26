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


@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun PlayerViewModel.buildVideoMediaSource(
    context: Context,
    payload: PlayerViewModel.VideoStreamPayload,
): androidx.media3.exoplayer.source.MediaSource {
    val ua = payload.headers.entries
        .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
        ?.value
        ?.takeIf { it.isNotBlank() }
        ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"
    val httpDataSourceFactory = androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(videoOkHttpClient)
        .setUserAgent(ua)
        .apply {
            if (payload.headers.isNotEmpty()) {
                setDefaultRequestProperties(payload.headers)
            }
        }
    val upstreamFactory = androidx.media3.datasource.DefaultDataSource.Factory(context.applicationContext, httpDataSourceFactory)
    val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(upstreamFactory)

    fun buildItem(url: String, mime: String?): androidx.media3.common.MediaItem {
        val builder = androidx.media3.common.MediaItem.Builder().setUri(url)
        if (url.contains(".m3u8", ignoreCase = true) || mime?.contains("mpegurl", ignoreCase = true) == true) {
            builder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8)
        }
        return builder.build()
    }

    val finalVideoUrl = payload.videoUrl
    val finalAudioUrl = payload.audioUrl?.takeIf { it.isNotBlank() && it != finalVideoUrl }
    return if (finalAudioUrl != null) {
        val videoSource = mediaSourceFactory.createMediaSource(buildItem(finalVideoUrl, payload.mimeType))
        val audioSource = mediaSourceFactory.createMediaSource(buildItem(finalAudioUrl, null))
        androidx.media3.exoplayer.source.MergingMediaSource(videoSource, audioSource)
    } else {
        mediaSourceFactory.createMediaSource(buildItem(finalVideoUrl, payload.mimeType))
    }
}

suspend fun PlayerViewModel.getYoutubeVideoStreamUrl(videoId: String, qualityPref: String): PlayerViewModel.VideoStreamPayload? {
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val youtubeUrl = "https://www.youtube.com/watch?v=$videoId"
            val streamExtractor = org.schabi.newpipe.extractor.ServiceList.YouTube.getStreamExtractor(youtubeUrl)
            streamExtractor.fetchPage()
            val bestAudio = streamExtractor.audioStreams.maxByOrNull { it.bitrate }?.content

            // Auto হলে ডিফল্ট 720p এর সাউন্ডসহ (Muxed) ফাইল আনবে (সবচেয়ে স্মুথ)
            if (qualityPref == "Auto") {
                val bestAuto = streamExtractor.videoStreams
                    .filter { (it.resolution.replace("p", "").toIntOrNull() ?: 0) <= 720 }
                    .maxByOrNull { it.resolution.replace("p", "").toIntOrNull() ?: 0 }
                if (bestAuto != null) {
                    return@withContext PlayerViewModel.VideoStreamPayload(bestAuto.content, null)
                }
                val bestVideoOnly = streamExtractor.videoOnlyStreams
                    .filter { (it.resolution.replace("p", "").toIntOrNull() ?: 0) <= 720 }
                    .maxByOrNull { it.resolution.replace("p", "").toIntOrNull() ?: 0 }
                if (bestVideoOnly != null) {
                    return@withContext PlayerViewModel.VideoStreamPayload(bestVideoOnly.content, bestAudio)
                }
                return@withContext null
            }

            // ম্যানুয়াল কোয়ালিটি (যেমন 1080p, 720p)
            val targetRes = qualityPref.replace("p", "").toIntOrNull() ?: 720
            // ১. প্রথমে সাউন্ডসহ (Muxed) ফাইলে খুঁজবে (ল্যাগ একদম জিরো হবে)
            val exactMuxed = streamExtractor.videoStreams.find { it.resolution.replace("p", "").toIntOrNull() == targetRes }
            if (exactMuxed != null) return@withContext PlayerViewModel.VideoStreamPayload(exactMuxed.content, null)
            // ২. না পেলে সাউন্ড ছাড়া (Video Only) ফাইলে খুঁজবে (1080p এর জন্য) এবং বেস্ট অডিও মার্জ করবে
            val exactVideoOnly = streamExtractor.videoOnlyStreams.find { it.resolution.replace("p", "").toIntOrNull() == targetRes }
            if (exactVideoOnly != null) return@withContext PlayerViewModel.VideoStreamPayload(exactVideoOnly.content, bestAudio)
            // ৩. কিছু না পেলে সবচেয়ে কাছের বেস্ট কোয়ালিটি
            val fallbackMuxed = streamExtractor.videoStreams.maxByOrNull { it.resolution.replace("p", "").toIntOrNull() ?: 0 }
            if (fallbackMuxed != null) return@withContext PlayerViewModel.VideoStreamPayload(fallbackMuxed.content, null)
            val fallbackVideoOnly = streamExtractor.videoOnlyStreams.maxByOrNull { it.resolution.replace("p", "").toIntOrNull() ?: 0 }
            if (fallbackVideoOnly != null) return@withContext PlayerViewModel.VideoStreamPayload(fallbackVideoOnly.content, bestAudio)
            null
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }
}

fun PlayerViewModel.setStickyVideoModePref(enabled: Boolean) {
    if (!enabled) {
        userPreferredVideoMode = false
    }
}

internal fun PlayerViewModel.isStickyVideoModeEnabled(context: Context): Boolean =
    context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
        .getBoolean("sticky_video_mode", true)

internal fun PlayerViewModel.maybeAutoContinueVideoMode(context: Context, song: Song) {
    if (!userPreferredVideoMode) return
    if (!isStickyVideoModeEnabled(context)) {
        userPreferredVideoMode = false
        return
    }
    if (song.isVideo || _isVideoModeActive.value || _isVideoHandoffPending.value) return
    if (!isYouTubeTrack(song) || isVideoKnownUnavailable(song)) return
    if (isInListenTogetherRoom() && !isSong16by9(song)) return
    switchToVideoMode(song, isAutoContinue = true)
}

internal fun PlayerViewModel.detachViewModelVideoListener() {
    boundVideoPlayerListener?.let { l ->
        runCatching { videoPlayer?.removeListener(l) }
    }
    boundVideoPlayerListener = null
}

internal fun PlayerViewModel.setVideoDecoderDisabled(player: androidx.media3.exoplayer.ExoPlayer?, disabled: Boolean) {
    if (player == null) return
    val params = player.trackSelectionParameters
    if (params.disabledTrackTypes.contains(androidx.media3.common.C.TRACK_TYPE_VIDEO) != disabled) {
        player.trackSelectionParameters = params.buildUpon()
            .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_VIDEO, disabled)
            .build()
    }
}

fun PlayerViewModel.toggleVideoResizeMode() {
    videoResizeMode.value = if (videoResizeMode.value == androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT) {
        androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    } else {
        androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
}

internal fun PlayerViewModel.songKeys(song: Song, rawId: String? = null): List<String> = listOfNotNull(
    song.id.toString(),
    song.originalId?.takeIf { it.isNotBlank() },
    rawId?.takeIf { it.isNotBlank() }
).distinct()

internal fun PlayerViewModel.findCounterpart(song: Song): MusicVideoCounterpart? =
    songKeys(song).firstNotNullOfOrNull { counterpartMap[it] }

internal fun PlayerViewModel.storeCounterpart(song: Song, rawId: String, cp: MusicVideoCounterpart) {
    songKeys(song, rawId).forEach { counterpartMap[it] = cp }
}

internal fun PlayerViewModel.markVideoUnavailable(song: Song, rawId: String) {
    songKeys(song, rawId).forEach { videoUnavailableKeys.add(it) }
}

fun PlayerViewModel.isVideoKnownUnavailable(song: Song): Boolean =
    songKeys(song).any { it in videoUnavailableKeys }

fun PlayerViewModel.notifyIfVideoUnavailable(song: Song): Boolean {
    if (!isVideoKnownUnavailable(song)) return false
    appContext?.let {
        Toast.makeText(it, "No music video found for this song", Toast.LENGTH_SHORT).show()
    }
    return true
}

fun PlayerViewModel.getCounterpart(songId: String): MusicVideoCounterpart? = counterpartMap[songId]

internal fun PlayerViewModel.counterpartForSongId(songId: String): MusicVideoCounterpart? {
    counterpartMap[songId]?.let { return it }
    val cur = _currentSong.value ?: return null
    return if (songId == cur.id.toString() || songId == cur.originalId) findCounterpart(cur) else null
}

internal fun PlayerViewModel.has16by9Thumbnail(song: Song): Boolean {
    val art = song.albumArtUriString ?: return false
    if (art.contains("saavn", ignoreCase = true)) return false
    if (art.contains("ytimg.com/vi/", ignoreCase = true) ||
        art.contains("img.youtube.com/vi/", ignoreCase = true)
    ) {
        return true
    }
    if (art.contains("googleusercontent.com", ignoreCase = true) ||
        art.contains("ggpht.com", ignoreCase = true)
    ) {
        val match = googleThumbWhRegex.find(art)
        if (match != null) {
            val w = match.groupValues[1].toIntOrNull() ?: 0
            val h = match.groupValues[2].toIntOrNull() ?: 0
            if (w > 0 && h > 0 && w.toFloat() / h.toFloat() >= 1.25f) return true
        }
    }
    return false
}

fun PlayerViewModel.isYouTubePodcastTrack(song: Song): Boolean {
    if (song.filePath != "ONLINE_PODCAST") return false
    val uri = song.uriString
    if (uri.contains("youtube.com", ignoreCase = true) || uri.contains("youtu.be", ignoreCase = true)) return true
    val orig = song.originalId
    return !orig.isNullOrBlank() && !orig.startsWith("http", ignoreCase = true) && !orig.startsWith("saavn", ignoreCase = true) && !orig.all(Char::isDigit)
}

fun PlayerViewModel.isYouTubeTrack(song: Song): Boolean {
    val isSaavn = (song.albumArtUriString?.contains("saavn", ignoreCase = true) == true) ||
            song.uriString.contains("saavncdn.com", ignoreCase = true)
    if (isSaavn) return false
    if (song.filePath in listOf("ONLINE_LYTRIX", "ONLINE")) return true
    return isYouTubePodcastTrack(song)
}

fun PlayerViewModel.isSong16by9(song: Song): Boolean {
    if (song.isVideo && song.filePath != "ONLINE" && song.filePath != "ONLINE_LYTRIX") return true
    if (isYouTubePodcastTrack(song)) return true
    val isYtSong = isYouTubeTrack(song)
    if (!isYtSong) return false
    val rawId = song.originalId ?: song.id.toString()
    val counterpart = findCounterpart(song)
    if (counterpart != null) {
        return counterpart.targetVideoId == rawId
    }
    return has16by9Thumbnail(song)
}

fun PlayerViewModel.onAppMinimized() {
    val current = _currentSong.value ?: return
    if (_isVideoModeActive.value) {
        isVideoTrackDisabledInBackground = true
        com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground = true
        setVideoDecoderDisabled(videoPlayer, true)
    } else if (_isVideoHandoffPending.value) {
        cancelVideoHandoff()
    }
}

fun PlayerViewModel.onAppForegrounded() {
    if (!isVideoTrackDisabledInBackground) return
    isVideoTrackDisabledInBackground = false
    com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground = false
    val vp = videoPlayer ?: return
    setVideoDecoderDisabled(vp, false)
    val current = _currentSong.value
    if (_isVideoModeActive.value && current != null && isSong16by9(current)) {
        mediaController?.let { controller ->
            val targetPos = mapAudioToVideoPosition(current.id.toString(), controller.currentPosition)
            if (kotlin.math.abs(vp.currentPosition - targetPos) > 400L) {
                vp.seekTo(targetPos)
            }
            vp.playWhenReady = controller.playWhenReady
        }
    }
}

fun PlayerViewModel.mapAudioToVideoPosition(songId: String, audioPositionMs: Long, videoDurationMs: Long? = null): Long {
    val cp = counterpartForSongId(songId)
    if (cp?.positionMap != null) {
        return cp.positionMap.mapPosition(audioPositionMs).coerceAtLeast(0L)
    }
    val videoDur = videoDurationMs ?: videoPlayer?.duration?.takeIf { it > 0L }
    val audioDur = lastAudioDurationBeforeVideoMs.takeIf { it > 0L }
        ?: _currentSong.value?.duration?.takeIf { it > 0L }
        ?: _duration.value.takeIf { it > 0L }
    if (videoDur != null && audioDur != null) {
        val delta = kotlin.math.abs(audioDur - videoDur)
        if (delta > 40_000L || audioPositionMs >= (videoDur - 5_000L)) {
            timber.log.Timber.tag("VIDEO_LOAD").d("🎬 [DURATION_MISMATCH] Audio: ${audioDur}ms vs Video: ${videoDur}ms (Delta: ${delta}ms) -> Starting video from 0:00")
            return 0L
        }
        return audioPositionMs.coerceIn(0L, videoDur - 1L)
    }
    return audioPositionMs.coerceAtLeast(0L)
}

fun PlayerViewModel.mapVideoToAudioPosition(songId: String, videoPositionMs: Long, videoDurationMs: Long? = null): Long {
    val cp = counterpartForSongId(songId)
    if (cp?.positionMap != null) {
        return cp.positionMap.reversed().mapPosition(videoPositionMs).coerceAtLeast(0L)
    }
    val audioDur = lastAudioDurationBeforeVideoMs.takeIf { it > 0L }
        ?: _currentSong.value?.duration?.takeIf { it > 0L }
        ?: mediaController?.duration?.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0L }
    val videoDur = videoDurationMs
        ?: videoPlayer?.duration?.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0L }
        ?: _duration.value.takeIf { it > 0L }
    if (audioDur != null && videoDur != null) {
        val delta = kotlin.math.abs(audioDur - videoDur)
        if (delta > 40_000L) {
            timber.log.Timber.tag("VIDEO_LOAD").d("🎬 [DURATION_MISMATCH] Video: ${videoDur}ms vs Audio: ${audioDur}ms (Delta: ${delta}ms) -> Starting audio from 0:00")
            return 0L
        }
        return videoPositionMs.coerceIn(0L, (audioDur - 1L).coerceAtLeast(0L))
    }
    return if (audioDur != null) videoPositionMs.coerceIn(0L, (audioDur - 1L).coerceAtLeast(0L)) else videoPositionMs.coerceAtLeast(0L)
}

fun PlayerViewModel.getEffectiveLyricsPosition(song: Song?, currentPositionMs: Long): Long {
    if (song == null) return currentPositionMs
    return if (_isVideoModeActive.value && !isSong16by9(song)) {
        val cp = counterpartForSongId(song.id.toString())
        if (cp?.positionMap != null) {
            mapVideoToAudioPosition(song.id.toString(), currentPositionMs)
        } else {
            currentPositionMs
        }
    } else {
        currentPositionMs
    }
}

fun PlayerViewModel.seekFromLyrics(song: Song?, audioPosMs: Long) {
    if (song != null && _isVideoModeActive.value && !isSong16by9(song)) {
        val targetVideoPos = mapAudioToVideoPosition(song.id.toString(), audioPosMs)
        seekTo(targetVideoPos)
    } else {
        seekTo(audioPosMs)
    }
}

fun PlayerViewModel.setVideoPreloadEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("video_background_preload", enabled)
        .apply()
    val inVideo = _isVideoModeActive.value || _isVideoHandoffPending.value
    if (!enabled && !inVideo) {
        releaseVideoPlayer()
    } else if (enabled && !inVideo) {
        _currentSong.value?.let { preWarmVideoIfEligible(context, it) }
    }
}

fun PlayerViewModel.getVideoPlayer(): androidx.media3.exoplayer.ExoPlayer? = videoPlayer

internal fun PlayerViewModel.isWifiConnected(context: android.content.Context): Boolean {
    val connectivityManager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
}

internal fun PlayerViewModel.audioDurationNowMs(song: Song): Long {
    if (song.duration > 0L) return song.duration
    val d = _duration.value
    return if (d > 0L && !_isVideoModeActive.value && _currentSong.value?.id == song.id) d else 0L
}

internal suspend fun PlayerViewModel.awaitAudioDurationMs(song: Song): Long {
    audioDurationNowMs(song).takeIf { it > 0L }?.let { return it }
    return kotlinx.coroutines.withTimeoutOrNull(600L) {
        _duration.first { it > 0L && !_isVideoModeActive.value && _currentSong.value?.id == song.id }
    } ?: 0L
}

internal suspend fun PlayerViewModel.buildIntroPositionMap(song: Song, videoId: String, videoDurationMs: Long?): CounterpartPositionMap? {
    val audioDurMs = audioDurationNowMs(song)
    val mapDurMs = if (audioDurMs > 0L) audioDurMs else 3_600_000L
    try {
        val segments = com.musicplayer.lytrix.service.SponsorBlockManager.fetchSegments(videoId, listOf("music_offtopic", "intro"))
        val intro = segments.firstOrNull { it.startMs <= 3500L }
        if (intro != null && intro.endMs > 1000L) {
            timber.log.Timber.d("Intro offset for ${song.title} via SponsorBlock: ${intro.endMs} ms")
            return CounterpartPositionMap(listOf(CounterpartSegment(0L, intro.endMs, mapDurMs)))
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        timber.log.Timber.w(e, "SponsorBlock intro query failed for $videoId")
    }
    if (videoDurationMs != null && audioDurMs > 0L && videoDurationMs > audioDurMs + 2500L) {
        val delta = (videoDurationMs - audioDurMs).coerceIn(0L, 90_000L)
        timber.log.Timber.d("Estimated intro offset for ${song.title}: $delta ms")
        return CounterpartPositionMap(listOf(CounterpartSegment(0L, delta, audioDurMs)))
    }
    return null
}

internal suspend fun PlayerViewModel.resolveCounterpart(song: Song, rawId: String, is16x9: Boolean): MusicVideoCounterpart? {
    findCounterpart(song)?.let { return it }

    fun selfCounterpart(reason: String): MusicVideoCounterpart {
        val self = MusicVideoCounterpart(rawId, rawId, "MUSIC_VIDEO_TYPE_OMV", null)
        storeCounterpart(song, rawId, self)
        timber.log.Timber.d("Song is its own music video ($reason): $rawId")
        return self
    }

    if (song.isVideo && song.filePath != "ONLINE" && song.filePath != "ONLINE_LYTRIX") {
        return selfCounterpart("local")
    }

    // 16:9 YouTube video track: the song's own videoId IS its video — return immediately
    // with 0 network lookups so it never goes through 1:1 counterpart / album / search fallback!
    if (is16x9 || has16by9Thumbnail(song)) {
        return selfCounterpart("16x9")
    }

    val isNonOfficialVariant = com.musicplayer.lytrix.innertube.MusicVideoMatcher
        .isNonOfficialTrack(song.title, song.artist)

    // A. YouTube's authoritative counterpart (/next) + Album ID + source video type discovery
    var discoveredAlbumId: String? = null
    try {
        val (official, albumId, sourceMvType) = YouTube.getCounterpartAndAlbum(rawId)
        discoveredAlbumId = albumId
        // If YouTube Music's own /next says this track IS already a video (OMV/UGC/VIDEO/LIVE),
        // play its own videoId directly as a 16:9 self-counterpart!
        if (com.musicplayer.lytrix.innertube.MusicVideoMatcher.isSourceVideoType(sourceMvType)) {
            return selfCounterpart("/next-source-$sourceMvType")
        }
        if (official != null && official.targetVideoId.isNotBlank()) {
            if (official.targetVideoId == rawId) {
                if (!isNonOfficialVariant) return selfCounterpart("/next")
            } else if (com.musicplayer.lytrix.innertube.MusicVideoMatcher.isAcceptableVideoType(
                    official.targetMusicVideoType, unknownIsOk = false)
            ) {
                val withMap = if (official.positionMap != null) official
                else official.copy(positionMap = buildIntroPositionMap(song, official.targetVideoId, null))
                storeCounterpart(song, rawId, withMap)
                timber.log.Timber.d("Counterpart (/next) for ${song.title}: ${withMap.targetVideoId} map=${withMap.positionMap != null}")
                return withMap
            } else {
                timber.log.Timber.d("Counterpart (/next) for ${song.title} ignored, not an OMV: ${official.targetMusicVideoType}")
            }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        timber.log.Timber.w(e, "Counterpart resolution failed for $rawId")
    }

    // B. Official Album Release Lookup (ALBUM_RELEASE) - ONLY using the song's OWN albumId from /next!
    // Never blindly search FILTER_ALBUM (which can return a different single by the same artist).
    val albumIdToLookup = discoveredAlbumId
    if (!albumIdToLookup.isNullOrBlank()) {
        try {
            val albumVideo = YouTube.lookupAlbumVideo(song.title, albumIdToLookup, rawId)
            if (albumVideo != null && albumVideo.targetVideoId.isNotBlank()) {
                val withMap = if (albumVideo.positionMap != null) albumVideo
                else albumVideo.copy(positionMap = buildIntroPositionMap(song, albumVideo.targetVideoId, null))
                storeCounterpart(song, rawId, withMap)
                timber.log.Timber.tag("VIDEO_LOAD").d("💿 [ALBUM_RELEASE_MATCH] Found official album video for '${song.title}': ${withMap.targetVideoId} map=${withMap.positionMap != null}")
                return withMap
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            timber.log.Timber.w(e, "Album video lookup failed for $albumIdToLookup")
        }
    }

    // C. OMV-only search fallback (artists are split, "feat." is stripped, duration check is loose)
    var searchCompleted = false
    try {
        val artists = com.musicplayer.lytrix.innertube.MusicVideoMatcher.splitArtistNames(listOf(song.artist))
        val audioDurSec = awaitAudioDurationMs(song).takeIf { it > 0L }?.div(1000L)
        val queries = com.musicplayer.lytrix.innertube.MusicVideoMatcher
            .buildVideoSearchQueries(song.title, artists)
        val excludeId = if (isNonOfficialVariant) rawId else null
        for (query in queries) {
            val result = YouTube.search(query, YouTube.SearchFilter.FILTER_VIDEO).getOrNull() ?: continue
            searchCompleted = true
            val items = result.items.filterIsInstance<SongItem>()
            // Debug: shows exactly which musicVideoType YouTube sent for every result (OMV / UGC / ATV)
            timber.log.Timber.d("Video search '$query' -> " + items.take(8).joinToString { s ->
                val t = s.endpoint?.watchEndpointMusicSupportedConfigs?.watchEndpointMusicConfig?.musicVideoType
                "${s.id}[${t?.removePrefix("MUSIC_VIDEO_TYPE_")}] ${s.title}"
            })
            val candidate = com.musicplayer.lytrix.innertube.MusicVideoMatcher.findBestMatch(
                trackTitle = song.title,
                trackArtistNames = artists,
                trackDurationSec = audioDurSec,
                candidates = items,
                excludeVideoId = excludeId
            )
            if (candidate != null && candidate.id.isNotBlank()) {
                // The song's own id IS the official video (e.g. Alone, Pt. II): use it, do NOT reject it.
                if (candidate.id == rawId) {
                    if (!isNonOfficialVariant) return selfCounterpart("search")
                } else {
                    val mvType = candidate.endpoint?.watchEndpointMusicSupportedConfigs
                        ?.watchEndpointMusicConfig?.musicVideoType ?: "MUSIC_VIDEO_TYPE_OMV"
                    val candDurMs = (candidate.duration ?: 0) * 1000L
                    val cp = MusicVideoCounterpart(
                        sourceVideoId = rawId,
                        targetVideoId = candidate.id,
                        targetMusicVideoType = mvType,
                        positionMap = buildIntroPositionMap(song, candidate.id, candDurMs.takeIf { it > 0L })
                    )
                    storeCounterpart(song, rawId, cp)
                    timber.log.Timber.d("Matcher counterpart for ${song.title}: ${cp.targetVideoId} map=${cp.positionMap != null}")
                    return cp
                }
            }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        timber.log.Timber.w(e, "Search fallback failed for ${song.title}")
    }

    if (searchCompleted) markVideoUnavailable(song, rawId)
    return null
}

internal suspend fun PlayerViewModel.resolveVideoStreamPayload(videoId: String, quality: String): PlayerViewModel.VideoStreamPayload? {
    val cacheKey = "$videoId|$quality"
    val nowMs = System.currentTimeMillis()
    videoStreamCache[cacheKey]
        ?.takeIf { nowMs - it.second < VIDEO_CACHE_TTL_MS }
        ?.let {
            timber.log.Timber.tag("VIDEO_LOAD").d("⚡ [EXTRACT_CACHE_HIT] videoId: $videoId (Cached ${it.first.videoUrl.take(60)}...)")
            return it.first
        }

    val maxHeight = when (quality) {
        "1080p" -> 1080
        "720p" -> 720
        "480p" -> 480
        "360p" -> 360
        else -> 720
    }

    timber.log.Timber.tag("VIDEO_LOAD").d("🎬 [EXTRACT_START] videoId: $videoId, quality: $quality, maxHeight: ${maxHeight}p")

    suspend fun viaNewPipe(): PlayerViewModel.VideoStreamPayload? = try {
        getYoutubeVideoStreamUrl(videoId, quality)?.takeIf { it.videoUrl.isNotBlank() }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        timber.log.Timber.w(e, "NewPipe video extraction failed for $videoId")
        null
    }

    suspend fun viaInnerTube(): PlayerViewModel.VideoStreamPayload? = try {
        val r = InnerTubeXPlayer.extractVideoStream(videoId, maxHeight).getOrNull()
        val isHls = r?.mimeType?.contains("mpegurl", ignoreCase = true) == true ||
            r?.url?.contains(".m3u8", ignoreCase = true) == true
        val isVideo = r != null && r.url.isNotBlank() && (
            r.audioUrl != null ||
                (r.height ?: 0) > 0 ||
                r.videoMimeType?.startsWith("video/", ignoreCase = true) == true ||
                isHls
            )
        if (isVideo && r != null) {
            PlayerViewModel.VideoStreamPayload(
                videoUrl = r.url,
                audioUrl = r.audioUrl,
                headers = r.headers,
                mimeType = r.videoMimeType ?: r.mimeType,
                sourceEngine = "INNERTUBEX",
                clientName = r.clientName,
            )
        } else null
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        timber.log.Timber.w(e, "InnerTubeX video extraction failed for $videoId")
        null
    }

    // 🚀 FAST HYBRID STREAM RESOLUTION:
    // InnerTubeX responds in ~350ms (direct JSON API); NewPipe scrapes full HTML in 2-3s.
    // We run both concurrently: if InnerTubeX yields a valid stream, use it immediately and cancel NewPipe;
    // if InnerTubeX fails, NewPipe acts as seamless safety fallback.
    val extractStartTime = android.os.SystemClock.elapsedRealtime()
    val payload = kotlinx.coroutines.coroutineScope {
        val itDeferred = async { viaInnerTube() }
        val npDeferred = async { viaNewPipe() }
        val itResult = itDeferred.await()
        val itTimeMs = android.os.SystemClock.elapsedRealtime() - extractStartTime
        if (itResult != null) {
            npDeferred.cancel()
            timber.log.Timber.tag("VIDEO_LOAD").d("⚡ [ENGINE: INNER_TUBE_X] Success in ${itTimeMs}ms! Video: ${itResult.videoUrl.take(80)}... | Audio: ${itResult.audioUrl?.take(40) ?: "Muxed"}")
            itResult
        } else {
            timber.log.Timber.tag("VIDEO_LOAD").w("⚠️ [ENGINE: INNER_TUBE_X] Failed in ${itTimeMs}ms. Waiting for NewPipe fallback...")
            val npResult = npDeferred.await()
            val npTimeMs = android.os.SystemClock.elapsedRealtime() - extractStartTime
            if (npResult != null) {
                timber.log.Timber.tag("VIDEO_LOAD").d("🐢 [ENGINE: NEW_PIPE] Success in ${npTimeMs}ms! Video: ${npResult.videoUrl.take(80)}...")
            } else {
                timber.log.Timber.tag("VIDEO_LOAD").e("❌ [ENGINE: BOTH_FAILED] Failed to extract stream via InnerTubeX and NewPipe (${npTimeMs}ms)")
            }
            npResult
        }
    }
    if (payload != null) videoStreamCache[cacheKey] = Pair(payload, nowMs)
    return payload
}

internal fun PlayerViewModel.abortVideoMode(message: String) {
    val handoffWasPending = _isVideoHandoffPending.value
    if (!_isVideoModeActive.value && !handoffWasPending) return

    val wantPlay = _isPlaying.value
    val suppressToast = suppressUnavailableVideoToast && message.contains("No music video found", ignoreCase = true)
    suppressUnavailableVideoToast = false
    com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
    com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(false, null)
    com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground = false
    isVideoTrackDisabledInBackground = false
    cancelVideoHandoff()
    pendingVideoSeekMs = null
    pendingVideoPlayWhenReady = null
    videoPlayer?.let { vp ->
        vp.playWhenReady = false
        vp.volume = 0f
        vp.setAudioAttributes(videoAudioAttributes, false)
        setVideoDecoderDisabled(vp, false)
    }

    if (_isVideoModeActive.value) {
        _isVideoModeActive.value = false
        val controller = mediaController
        if (controller != null) {
            if (wantPlay) controller.play() else controller.pause()
            _currentPosition.value = controller.currentPosition
            controller.duration.takeIf { it > 0L }?.let { _duration.value = it }
            _isBuffering.value = controller.playbackState == androidx.media3.common.Player.STATE_BUFFERING
        }
        _isPlaying.value = wantPlay
    }
    if (!suppressToast) {
        appContext?.let { Toast.makeText(it, message, Toast.LENGTH_SHORT).show() }
    }
}

internal fun PlayerViewModel.setVideoPlayIntent(play: Boolean) {
    pendingVideoPlayWhenReady = play
    val vp = videoPlayer
    if (vp != null) {
        if (play && vp.playbackState == androidx.media3.common.Player.STATE_ENDED) vp.seekTo(0L)
        vp.playWhenReady = play
    }
    _isPlaying.value = play
    if (play) startProgressPoll()
}

internal fun PlayerViewModel.getOrCreateVideoPlayer(context: android.content.Context): androidx.media3.exoplayer.ExoPlayer {
    val servicePlayer = com.musicplayer.lytrix.service.PlaybackService.obtainOrCreateServiceVideoPlayer(context)
    if (videoPlayer === servicePlayer && boundVideoPlayerListener != null) {
        return servicePlayer
    }
    detachViewModelVideoListener()
    videoPlayer = servicePlayer.apply {
        playbackParameters = com.musicplayer.lytrix.service.PlaybackService.currentPlaybackParameters
        val is16x9 = _currentSong.value?.let { isSong16by9(it) } ?: false
        volume = if (_isVideoModeActive.value && !is16x9) {
            com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain
        } else {
            0f
        }
        setSeekParameters(androidx.media3.exoplayer.SeekParameters.CLOSEST_SYNC)
        val listener = object : androidx.media3.common.Player.Listener {
                    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                        if (is1to1VideoActiveNow() && (
                                reason == androidx.media3.common.Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS ||
                                    reason == androidx.media3.common.Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY ||
                                    reason == androidx.media3.common.Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE
                                )
                        ) {
                            pendingVideoPlayWhenReady = playWhenReady
                            _isPlaying.value = playWhenReady
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == androidx.media3.common.Player.STATE_READY) {
                            _isVideoPlayerReady.value = true
                            val current = _currentSong.value
                            val isCurrent16x9 = current != null && isSong16by9(current)
                            // While the hand-off coroutine is cueing the video it alone decides play / pause
                            if (!_isVideoHandoffPending.value) {
                                // Idempotent: pendingVideoPlayWhenReady always equals the user's latest intent
                                pendingVideoPlayWhenReady?.let { play -> playWhenReady = play }
                                if (_isVideoModeActive.value) {
                                    volume = if (isCurrent16x9) {
                                        0f
                                    } else {
                                        com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain
                                    }
                                    val controller = mediaController
                                    if (!isCurrent16x9) {
                                        setAudioAttributes(videoAudioAttributes, true)
                                        com.musicplayer.lytrix.service.PlaybackService.enter1to1VideoAudioMode(this@apply)
                                        if (duration > 0) _duration.value = duration
                                    } else {
                                        setAudioAttributes(videoAudioAttributes, false)
                                        com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
                                        if (_isPlaying.value && controller != null && !controller.playWhenReady) {
                                            controller.play()
                                        }
                                    }
                                }
                            }
                        } else if (playbackState == androidx.media3.common.Player.STATE_ENDED) {
                            val current = _currentSong.value
                            if (_isVideoModeActive.value && current != null && !isSong16by9(current)) {
                                if (metroSleepTimer.isStopAfterCurrentSong) {
                                    pendingVideoPlayWhenReady = false
                                    playWhenReady = false
                                    _isPlaying.value = false
                                    metroSleepTimer.onEndOfMediaItem()
                                } else if (_repeatMode.value == androidx.media3.common.Player.REPEAT_MODE_ONE) {
                                    seekTo(0L)
                                    pendingVideoPlayWhenReady = true
                                    playWhenReady = true
                                    _isPlaying.value = true
                                } else {
                                    val controller = mediaController
                                    val canAdvance = controller != null && (
                                        controller.hasNextMediaItem() ||
                                            (_repeatMode.value == androidx.media3.common.Player.REPEAT_MODE_ALL && controller.mediaItemCount > 0)
                                        )
                                    if (canAdvance) {
                                        skipNext()
                                    } else {
                                        pendingVideoPlayWhenReady = false
                                        playWhenReady = false
                                        _isPlaying.value = false
                                    }
                                }
                            }
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        // _isPlaying is mirrored from the INTENT by the progress poll, not from isPlaying
                        // (isPlaying flickers to false while buffering and made the UI jump).
                        if (_isVideoModeActive.value && isPlaying) {
                            startProgressPoll()
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        timber.log.Timber.w(error, "ExoPlayer video error: ${error.message}")
                        com.musicplayer.lytrix.crash.CrashHandler.recordPlaybackError(
                            context = context.applicationContext,
                            stage = "exo_video_error",
                            title = _currentSong.value?.title,
                            trackId = _currentSong.value?.id?.toString(),
                            source = activeVideoSourceEngine ?: "VIDEO_PLAYER",
                            detail = "${error.errorCodeName}: ${error.message.orEmpty()}",
                            error = error,
                        )
                        _isVideoPlayerReady.value = false
                        videoStreamCache.clear() // expired / rejected url -> re-extract next time

                        val targetVideoId = activeVideoTargetId
                        val failedEngine = activeVideoSourceEngine
                        val failedClient = activeVideoClientName
                        val currentSongSnap = _currentSong.value
                        if (!videoFallbackAttempted &&
                            failedEngine == "INNERTUBEX" &&
                            !targetVideoId.isNullOrBlank() &&
                            currentSongSnap != null &&
                            preWarmedSongId == currentSongSnap.id
                        ) {
                            videoFallbackAttempted = true
                            videoRecoveryInFlight = true
                            if (!failedClient.isNullOrBlank()) {
                                InnerTubeXPlayer.markStreamClientFailed(targetVideoId, failedClient)
                            }
                            val qualitySnap = preWarmedQuality ?: _videoQualityPref.value
                            val resumePos = currentPosition.coerceAtLeast(0L)
                            val wantPlaySnap = _isVideoModeActive.value && (pendingVideoPlayWhenReady ?: _isPlaying.value)
                            timber.log.Timber.tag("VIDEO_LOAD").w("🔄 Recovering from InnerTubeX video error ($failedClient) via NewPipe for $targetVideoId")
                            viewModelScope.launch(Dispatchers.IO) {
                                val fallback = try {
                                    getYoutubeVideoStreamUrl(targetVideoId, qualitySnap)?.takeIf { it.videoUrl.isNotBlank() }
                                } catch (_: Exception) {
                                    null
                                }
                                withContext(Dispatchers.Main) {
                                    if (preWarmedSongId != currentSongSnap.id) {
                                        videoRecoveryInFlight = false
                                        return@withContext
                                    }
                                    if (fallback != null) {
                                        activeVideoSourceEngine = fallback.sourceEngine
                                        activeVideoClientName = fallback.clientName
                                        val p = videoPlayer ?: run {
                                            videoRecoveryInFlight = false
                                            return@withContext
                                        }
                                        p.setMediaSource(buildVideoMediaSource(context, fallback))
                                        p.prepare()
                                        if (resumePos > 0L) p.seekTo(resumePos)
                                        if (_isVideoModeActive.value) {
                                            p.volume = if (isSong16by9(currentSongSnap)) 0f else 1f
                                            p.playWhenReady = wantPlaySnap
                                        } else {
                                            p.volume = 0f
                                            p.playWhenReady = false
                                        }
                                        videoRecoveryInFlight = false
                                    } else {
                                        videoRecoveryInFlight = false
                                        abortVideoMode("Video playback failed")
                                        stop()
                                        clearMediaItems()
                                    }
                                }
                            }
                            return
                        }

                        videoRecoveryInFlight = false
                        // never leave the user on a black screen / endless spinner
                        abortVideoMode("Video playback failed")
                        // drop the broken source so the next preload starts clean
                        stop()
                        clearMediaItems()
                    }
                }
        boundVideoPlayerListener = listener
        addListener(listener)
    }

    com.musicplayer.lytrix.service.PlaybackService.activeVideoPlayerRef = videoPlayer
    return videoPlayer!!
}

fun PlayerViewModel.preWarmVideoIfEligible(context: Context, song: Song) {
    val isYtSong = isYouTubeTrack(song)
    if (!isYtSong) {
        releaseVideoPlayer() // লোকাল/জিওসাভন গানে ভিডিও নেই
        return
    }

    val isPreloadEnabled = context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
        .getBoolean("video_background_preload", true)
    val userWantsVideoNow = _isVideoModeActive.value || _isVideoHandoffPending.value
    if (!isPreloadEnabled && !userWantsVideoNow) {
        return
    }
    if (isInListenTogetherRoom() && !isSong16by9(song)) {
        return
    }

    val quality = _videoQualityPref.value
    val sameSong = preWarmedSongId == song.id
    val sameQuality = preWarmedQuality == quality

    // Same song + same quality: NEVER cancel / restart anything that is running or already loaded
    if (sameSong && sameQuality) {
        if (preWarmJob?.isActive == true) return                 // still resolving -> let it finish
        if ((videoPlayer?.mediaItemCount ?: 0) > 0) return       // source already set (ready or buffering)
        if (isVideoKnownUnavailable(song)) return                // nothing to load
    }

    // A hand-off that belongs to ANOTHER song is obsolete now
    if (_isVideoHandoffPending.value && handoffSongId != song.id) cancelVideoHandoff()

    // Quality changed while watching: remember where the video is so we can resume exactly there
    var resumeVideoPositionMs: Long? = null
    val currentVp = videoPlayer
    if (sameSong && !sameQuality && _isVideoModeActive.value && currentVp != null && _isVideoPlayerReady.value) {
        resumeVideoPositionMs = currentVp.currentPosition
        pendingVideoPlayWhenReady = _isPlaying.value
        currentVp.playWhenReady = false
    }
    if (!sameSong) {
        currentVp?.stop()
        currentVp?.clearMediaItems()
    }
    preWarmJob?.cancel()

    _isVideoPlayerReady.value = false
    preWarmedSongId = song.id
    preWarmedQuality = quality
    val resumeAtVideoMs = resumeVideoPositionMs

    preWarmJob = viewModelScope.launch(Dispatchers.IO) {
        val rawId = getEffectiveYouTubeVideoId(context, song)
            ?: song.originalId?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
            ?: runCatching { android.net.Uri.parse(song.uriString).getQueryParameter("v") }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: song.originalId
            ?: song.id.toString()

        // 1. Which video belongs to this song?
        val counterpart = resolveCounterpart(song, rawId, isSong16by9(song))
        if (counterpart == null) {
            withContext(Dispatchers.Main) {
                if (preWarmedSongId != song.id) return@withContext
                // abortVideoMode() does nothing unless the user is in (or waiting for) video mode
                if (isVideoKnownUnavailable(song)) abortVideoMode("No music video found for this song")
                else abortVideoMode("Couldn't look up the video. Check your connection.")
            }
            return@launch
        }

        // 2. Stream url (fast muxed first for Auto)
        val payload = resolveVideoStreamPayload(counterpart.targetVideoId, quality)
        if (payload == null) {
            timber.log.Timber.e("Could not extract any video stream for ${song.title}")
            withContext(Dispatchers.Main) {
                if (preWarmedSongId == song.id) abortVideoMode("Couldn't load the video stream")
            }
            return@launch
        }

        withContext(Dispatchers.Main) {
            // ইতিমধ্যে অন্য গানে চলে গেলে পুরনো রেজাল্ট প্রয়োগ করো না
            if (preWarmedSongId != song.id) return@withContext
            val player = getOrCreateVideoPlayer(context)

            activeVideoTargetId = counterpart.targetVideoId
            activeVideoSourceEngine = payload.sourceEngine
            activeVideoClientName = payload.clientName
            videoFallbackAttempted = false
            videoRecoveryInFlight = false

            val mediaSource = buildVideoMediaSource(context, payload)

            player.setMediaSource(mediaSource)
            player.prepare()

            // The audio is still the sound source and the hand-off coroutine will cue + start the video itself.
            if (_isVideoHandoffPending.value) {
                player.volume = 0f
                player.playWhenReady = false
                return@withContext
            }

            val videoModeNow = _isVideoModeActive.value
            val is16x9 = isSong16by9(song)
            // AUDIO timeline position -> mapped NOW, counterpart is guaranteed to be stored by resolveCounterpart()
            val audioPosMs = pendingVideoSeekMs ?: mediaController?.currentPosition ?: _currentPosition.value
            val targetPos = if (is16x9) {
                mediaController?.currentPosition ?: audioPosMs
            } else {
                resumeAtVideoMs ?: mapAudioToVideoPosition(song.id.toString(), audioPosMs)
            }
            val wantPlay = videoModeNow && if (is16x9) {
                mediaController?.playWhenReady ?: _isPlaying.value
            } else {
                pendingVideoPlayWhenReady ?: _isPlaying.value
            }

            player.seekTo(targetPos)
            player.volume = if (videoModeNow && !is16x9) {
                com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain
            } else {
                0f
            }
            player.playWhenReady = wantPlay

            if (videoModeNow) {
                com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(true, song.id)
                pendingVideoPlayWhenReady = wantPlay   // kept: STATE_READY listener re-applies the latest intent
                setVideoDecoderDisabled(player, isVideoTrackDisabledInBackground)
                if (!is16x9) {
                    player.setAudioAttributes(videoAudioAttributes, true)
                    com.musicplayer.lytrix.service.PlaybackService.enter1to1VideoAudioMode(player)
                    _currentPosition.value = targetPos
                    _isPlaying.value = wantPlay
                } else {
                    player.setAudioAttributes(videoAudioAttributes, false)
                    com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
                    if (wantPlay && mediaController?.playWhenReady == false) {
                        mediaController?.play()
                    }
                }
                startProgressPoll()
            } else {
                setVideoDecoderDisabled(player, false)
            }
            pendingVideoSeekMs = null
            // _isVideoPlayerReady becomes true in the listener, at the real STATE_READY
        }
    }
}

fun PlayerViewModel.switchToVideoMode(song: Song, isAutoContinue: Boolean = false) {
    if (song.isVideo || _isVideoModeActive.value || _isVideoHandoffPending.value) return
    if (!isAutoContinue) {
        userPreferredVideoMode = true
        suppressUnavailableVideoToast = false
    } else {
        suppressUnavailableVideoToast = true
    }
    if (isVideoKnownUnavailable(song)) {
        if (!isAutoContinue) {
            appContext?.let { Toast.makeText(it, "No music video found for this song", Toast.LENGTH_SHORT).show() }
        }
        suppressUnavailableVideoToast = false
        return
    }

    val is16x9 = isSong16by9(song)
    if (isInListenTogetherRoom() && !is16x9) {
        if (!isAutoContinue) {
            appContext?.let { ctx ->
                Toast.makeText(ctx, "Video mode for album tracks is disabled in Listen Together", Toast.LENGTH_SHORT).show()
            }
        }
        suppressUnavailableVideoToast = false
        return
    }

    val vp = videoPlayer
    val fastPathReady = is16x9 &&
        vp != null &&
        preWarmedSongId == song.id &&
        vp.mediaItemCount > 0 &&
        vp.playbackState == androidx.media3.common.Player.STATE_READY

    if (fastPathReady && vp != null) {
        // Only instant-switch when videoPlayer is already warmed & STATE_READY;
        // otherwise run the handoff spinner until video loads so screen never stalls.
        timber.log.Timber.tag("VIDEO_LOAD").d("⚡ [16:9 FAST_PATH] Instant switch for ready 16:9 track: '${song.title}' (${song.id})")
        suppressUnavailableVideoToast = false
        _isVideoModeActive.value = true
        _isVideoHandoffPending.value = false
        com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(true, song.id)
        val controller = mediaController
        val currentPos = controller?.currentPosition ?: _currentPosition.value
        val wantPlay = controller?.playWhenReady ?: _isPlaying.value
        pendingVideoPlayWhenReady = wantPlay
        vp.volume = 0f
        vp.playbackParameters = com.musicplayer.lytrix.service.PlaybackService.currentPlaybackParameters
        vp.setSeekParameters(androidx.media3.exoplayer.SeekParameters.CLOSEST_SYNC)
        vp.seekTo(currentPos)
        vp.playWhenReady = wantPlay
        return
    }

    // 🔥 Run handoff spinner until videoPlayer actually reaches STATE_READY
    timber.log.Timber.tag("VIDEO_LOAD").d("🎬 [HANDOFF_START] Initiating handoff for track: '${song.title}' (${song.id})")
    handoffSongId = song.id
    _isVideoHandoffPending.value = true

    val sourceApplied = vp != null && preWarmedSongId == song.id && vp.mediaItemCount > 0
    if (!sourceApplied) {
        appContext?.let { ctx -> preWarmVideoIfEligible(ctx, song) }
    }
    startVideoHandoff(song)
}

internal suspend fun PlayerViewModel.awaitVideoReady(vp: androidx.media3.exoplayer.ExoPlayer, deadlineMs: Long): Boolean {
    while (true) {
        val state = vp.playbackState
        if (state == androidx.media3.common.Player.STATE_READY) return true
        if (state == androidx.media3.common.Player.STATE_IDLE) return false
        if (android.os.SystemClock.elapsedRealtime() > deadlineMs) return false
        kotlinx.coroutines.delay(40L)
    }
}

internal fun PlayerViewModel.startVideoHandoff(song: Song) {
    handoffJob?.cancel()
    handoffJob = viewModelScope.launch {
        val handoffStartTime = android.os.SystemClock.elapsedRealtime()
        val key = song.id.toString()
        val deadline = handoffStartTime + HANDOFF_TIMEOUT_MS

        // 1. Wait until video stream is ready in player
        while (true) {
            if (_currentSong.value?.id != song.id) { cancelVideoHandoff(); return@launch }
            if (android.os.SystemClock.elapsedRealtime() > deadline) {
                timber.log.Timber.tag("VIDEO_LOAD").e("❌ [STREAM_TIMEOUT] Stream preparation timed out after ${android.os.SystemClock.elapsedRealtime() - handoffStartTime}ms")
                abortVideoMode("Video is taking too long to load")
                return@launch
            }
            val controller = mediaController
            val vp = videoPlayer
            if (controller != null && vp != null && preWarmedSongId == song.id && vp.mediaItemCount > 0) {
                break
            }
            kotlinx.coroutines.delay(25L)
        }

        val controller = mediaController ?: run { cancelVideoHandoff(); return@launch }
        val vp = videoPlayer ?: run { cancelVideoHandoff(); return@launch }
        val streamWaitMs = android.os.SystemClock.elapsedRealtime() - handoffStartTime
        timber.log.Timber.tag("VIDEO_LOAD").d("📦 [STREAM_READY] MediaSource prepared in ${streamWaitMs}ms")

        // 2. Seek video to mapped position while muted
        val currentAudioPos = controller.currentPosition
        val targetVideoPos = mapAudioToVideoPosition(key, currentAudioPos)
        val introDelta = targetVideoPos - currentAudioPos
        timber.log.Timber.tag("VIDEO_LOAD").d("⏱️ [SEEK] Audio: ${currentAudioPos}ms -> Target Video: ${targetVideoPos}ms (Intro Offset: ${introDelta}ms)")
        vp.volume = 0f
        vp.setSeekParameters(androidx.media3.exoplayer.SeekParameters.CLOSEST_SYNC)
        vp.seekTo(targetVideoPos)

        // 3. Wait for video buffer (STATE_READY)
        val bufferStartTime = android.os.SystemClock.elapsedRealtime()
        while (vp.playbackState != androidx.media3.common.Player.STATE_READY) {
            if (_currentSong.value?.id != song.id) { cancelVideoHandoff(); return@launch }
            if (android.os.SystemClock.elapsedRealtime() > deadline) {
                val bufWaitMs = android.os.SystemClock.elapsedRealtime() - bufferStartTime
                timber.log.Timber.tag("VIDEO_LOAD").e("❌ [BUFFER_TIMEOUT] CDN buffering timed out after ${bufWaitMs}ms")
                abortVideoMode("Video is taking too long to buffer")
                return@launch
            }
            if (vp.playbackState == androidx.media3.common.Player.STATE_IDLE && !videoRecoveryInFlight) {
                timber.log.Timber.tag("VIDEO_LOAD").e("❌ [PLAYER_ERROR] Video playback failed in STATE_IDLE")
                abortVideoMode("Video playback failed")
                return@launch
            }
            kotlinx.coroutines.delay(25L)
        }
        val bufferDurationMs = android.os.SystemClock.elapsedRealtime() - bufferStartTime
        timber.log.Timber.tag("VIDEO_LOAD").d("✅ [BUFFER_READY] CDN buffer reached STATE_READY in ${bufferDurationMs}ms")

        // 4. ATOMIC SWAP:
        // Safety guard: if the track resolved as its own 16:9 video while handoff was waiting
        // (e.g. square thumbnail whose /next revealed OMV/UGC), NEVER pause mediaController!
        // Keep audio playing on mediaController and run the video silently (volume = 0f) in sync.
        if (isSong16by9(song)) {
            val wantPlay = controller.playWhenReady
            suppressUnavailableVideoToast = false
            _isVideoModeActive.value = true
            _isVideoHandoffPending.value = false
            com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(true, song.id)
            handoffJob = null
            pendingVideoPlayWhenReady = wantPlay

            vp.volume = 0f
            vp.playbackParameters = com.musicplayer.lytrix.service.PlaybackService.currentPlaybackParameters
            vp.seekTo(controller.currentPosition)
            vp.playWhenReady = wantPlay

            _isPlaying.value = wantPlay
            _currentPosition.value = controller.currentPosition
            startProgressPoll()
            val totalHandoffMs = android.os.SystemClock.elapsedRealtime() - handoffStartTime
            timber.log.Timber.tag("VIDEO_LOAD").d("⚡ [16:9 HANDOFF_SYNC] Track is 16:9; kept audio on mediaController and synced muted video in ${totalHandoffMs}ms")
            return@launch
        }

        // Save true audio duration before switching to 1:1 video so Video -> Audio can detect
        // large duration mismatches (e.g. Zaalima 2:52 video vs 4:59 audio) accurately!
        val audioDurSnapshot = controller.duration.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0L }
            ?: song.duration.takeIf { it > 0L }
            ?: _duration.value.takeIf { it > 0L }
        if (audioDurSnapshot != null) {
            lastAudioDurationBeforeVideoMs = audioDurSnapshot
        }
        val videoDurSnapshot = vp.duration.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0L }

        // Audio kept playing without interruption. Align final position if audio moved:
        val finalAudioPos = controller.currentPosition
        val exactVideoPos = mapAudioToVideoPosition(key, finalAudioPos, videoDurSnapshot)
        if (kotlin.math.abs(vp.currentPosition - exactVideoPos) > 150L) {
            vp.seekTo(exactVideoPos)
        }

        // Remap or clear A-B repeat points cleanly for the video timeline
        remapABForModeSwitch(
            song = song,
            toVideo = true,
            audioDurationMs = audioDurSnapshot,
            videoDurationMs = videoDurSnapshot,
        )

        val wantPlay = controller.playWhenReady
        suppressUnavailableVideoToast = false
        _isVideoModeActive.value = true
        _isVideoHandoffPending.value = false
        com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(true, song.id)
        handoffJob = null

        vp.volume = com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain
        vp.playbackParameters = com.musicplayer.lytrix.service.PlaybackService.currentPlaybackParameters
        vp.setAudioAttributes(videoAudioAttributes, true)
        setVideoDecoderDisabled(vp, isVideoTrackDisabledInBackground)
        com.musicplayer.lytrix.service.PlaybackService.enter1to1VideoAudioMode(vp)
        vp.playWhenReady = wantPlay

        _isPlaying.value = wantPlay
        _currentPosition.value = vp.currentPosition
        if (vp.duration > 0L) _duration.value = vp.duration
        startProgressPoll()
        val totalHandoffMs = android.os.SystemClock.elapsedRealtime() - handoffStartTime
        timber.log.Timber.tag("VIDEO_LOAD").d("🚀 [HANDOFF_COMPLETE] Video playing at ${vp.currentPosition}ms | Total handoff time: ${totalHandoffMs}ms")
    }
}

internal fun PlayerViewModel.cancelVideoHandoff() {
    handoffJob?.cancel()
    handoffJob = null
    if (_isVideoHandoffPending.value) {
        timber.log.Timber.tag("VIDEO_LOAD").w("⏹️ [HANDOFF_CANCELLED] Video handoff cancelled")
        _isVideoHandoffPending.value = false
        videoPlayer?.let {
            it.playWhenReady = false
            it.volume = 0f
            it.setSeekParameters(androidx.media3.exoplayer.SeekParameters.CLOSEST_SYNC)
        }
    }
}

fun PlayerViewModel.switchToAudioMode(song: Song) {
    userPreferredVideoMode = false
    suppressUnavailableVideoToast = false
    isVideoTrackDisabledInBackground = false
    com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground = false
    com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(false, null)
    isLandscapeVideoFullscreen.value = false
    if (song.isVideo) return

    timber.log.Timber.tag("VIDEO_LOAD").d("🔄 [SWITCH_TO_AUDIO] Returning to audio mode for '${song.title}'")

    // User tapped the audio icon while the video was still loading: the audio never stopped -> just cancel.
    if (_isVideoHandoffPending.value) {
        cancelVideoHandoff()
        return
    }

    // The audio icon in the UI calls this even when we are already in audio mode.
    if (!_isVideoModeActive.value) return

    val is16x9 = isSong16by9(song)
    if (is16x9) {
        // 16:9 track: mediaController was already playing audio (safety-resume if somehow paused)
        com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
        _isVideoModeActive.value = false
        videoPlayer?.let { vp ->
            vp.playWhenReady = false
            vp.volume = 0f
            vp.setAudioAttributes(videoAudioAttributes, false)
            setVideoDecoderDisabled(vp, false)
        }
        val controller = mediaController
        if (controller != null && controller.volume <= 0.01f && com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain > 0.05f) {
            controller.volume = com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain
        }
        if (_isPlaying.value && controller != null && !controller.playWhenReady) {
            controller.play()
        }
        return
    }

    // 1:1 track: audio was playing from videoPlayer
    val vp = videoPlayer
    val key = song.id.toString()
    val videoPos = vp?.currentPosition ?: 0L
    val videoDurSnapshot = vp?.duration?.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0L }
        ?: _duration.value.takeIf { it > 0L }
    val wasPlaying = vp?.playWhenReady ?: _isPlaying.value
    val controller = mediaController
    val audioDurSnapshot = lastAudioDurationBeforeVideoMs.takeIf { it > 0L }
        ?: song.duration.takeIf { it > 0L }
        ?: controller?.duration?.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0L }
    val targetAudioPos = mapVideoToAudioPosition(key, videoPos, videoDurSnapshot)

    // Remap or clear A-B repeat points cleanly for the audio timeline
    remapABForModeSwitch(
        song = song,
        toVideo = false,
        audioDurationMs = audioDurSnapshot,
        videoDurationMs = videoDurSnapshot,
    )

    com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode(
        resumeAudioAtMs = targetAudioPos,
        shouldPlay = wasPlaying
    )
    vp?.let { p ->
        p.playWhenReady = false
        p.volume = 0f
        p.setAudioAttributes(videoAudioAttributes, false)
        setVideoDecoderDisabled(p, false)
    }
    _isVideoModeActive.value = false
    _isVideoHandoffPending.value = false

    if (controller != null) {
        if (controller.volume <= 0.01f && com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain > 0.05f) {
            controller.volume = com.musicplayer.lytrix.service.PlaybackService.sleepTimerGain
        }
        controller.seekTo(targetAudioPos)
        controller.playWhenReady = wasPlaying
        if (wasPlaying) controller.play() else controller.pause()
    }

    _isPlaying.value = wasPlaying
    _isBuffering.value = controller?.playbackState == androidx.media3.common.Player.STATE_BUFFERING
    _currentPosition.value = targetAudioPos
    _duration.value = audioDurSnapshot ?: _duration.value
    startProgressPoll()
}

fun PlayerViewModel.toggleVideoMode(song: Song) {
    if (_isVideoModeActive.value || _isVideoHandoffPending.value) {
        switchToAudioMode(song)
    } else {
        switchToVideoMode(song)
    }
}

fun PlayerViewModel.releaseVideoPlayer() {
    com.musicplayer.lytrix.service.PlaybackService.exit1to1VideoAudioMode()
    com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(false, null)
    com.musicplayer.lytrix.service.PlaybackService.serviceVideoTrackDisabledInBackground = false
    isVideoTrackDisabledInBackground = false
    suppressUnavailableVideoToast = false
    cancelVideoHandoff()
    preWarmJob?.cancel()
    preWarmedSongId = null
    preWarmedQuality = null
    activeVideoTargetId = null
    activeVideoSourceEngine = null
    activeVideoClientName = null
    videoFallbackAttempted = false
    videoRecoveryInFlight = false
    pendingVideoSeekMs = null
    pendingVideoPlayWhenReady = null
    _isVideoPlayerReady.value = false
    _isVideoModeActive.value = false
    detachViewModelVideoListener()
    videoPlayer = null
    com.musicplayer.lytrix.service.PlaybackService.releaseServiceVideoPlayer()
}

fun PlayerViewModel.loadVideoQualityPref(context: android.content.Context) {
    val prefs = context.getSharedPreferences("app_preferences", android.content.Context.MODE_PRIVATE)
    _videoQualityPref.value = prefs.getString("video_quality", "Auto") ?: "Auto"
}

fun PlayerViewModel.setVideoQualityPref(context: android.content.Context, quality: String) {
    _videoQualityPref.value = quality
    context.getSharedPreferences("app_preferences", android.content.Context.MODE_PRIVATE)
        .edit().putString("video_quality", quality).apply()
    _currentSong.value?.let { preWarmVideoIfEligible(context, it) } // 🔥 নতুন লাইন
}
