package com.musicplayer.lytrix.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.ContentObserver
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import com.musicplayer.lytrix.data.preferences.PauseOnMuteController
import com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ForwardingTimeline
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.musicplayer.lytrix.MainActivity
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.eq.LytrixEqualizerService
import com.musicplayer.lytrix.eq.audio.CustomEqualizerAudioProcessor
import com.musicplayer.lytrix.innertube.models.response.PlayerResponse
import com.musicplayer.lytrix.service.audio.LoudnessLevel
import com.musicplayer.lytrix.service.audio.SilenceDetectorAudioProcessor
import com.musicplayer.lytrix.service.audio.VolumeNormalizationAudioProcessor
import com.musicplayer.lytrix.service.audio.normalizationGainMb
import com.musicplayer.lytrix.service.audio.r128TrackGainToGainMb
import com.musicplayer.lytrix.service.audio.replayGainToGainMb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaLibraryService() {

    companion object {
        const val PLAYBACK_NOTIFICATION_CHANNEL_ID = "lytrix_playback_channel"
        const val ACTION_OPEN_NOW_PLAYING = "com.musicplayer.lytrix.action.OPEN_NOW_PLAYING"
        const val ACTION_TOGGLE_LIKE = "com.musicplayer.lytrix.action.NOTIFICATION_TOGGLE_LIKE"
        const val ACTION_TOGGLE_REPEAT = "com.musicplayer.lytrix.action.NOTIFICATION_TOGGLE_REPEAT"
        const val ACTION_TOGGLE_SHUFFLE = "com.musicplayer.lytrix.action.NOTIFICATION_TOGGLE_SHUFFLE"
        const val ACTION_QUICK_ADD = com.musicplayer.lytrix.car.AndroidAutoSettings.ACTION_QUICK_ADD_TO_PLAYLIST

        @Volatile
        var isListenTogetherGuestLocked: Boolean = false

        fun notifyAutomotiveLibraryChanged() {
            activeInstance?.let { service ->
                service.notifyAutomotiveLibraryChildrenChanged()
                service.refreshNotificationButtons()
            }
        }

        val streamQualityMap = java.util.concurrent.ConcurrentHashMap<String, String>()

        private val _playbackErrorFlow = kotlinx.coroutines.flow.MutableStateFlow<com.musicplayer.lytrix.ui.player.PlaybackErrorEvent?>(null)
        val playbackErrorFlow: kotlinx.coroutines.flow.StateFlow<com.musicplayer.lytrix.ui.player.PlaybackErrorEvent?> = _playbackErrorFlow

        fun clearPlaybackError() {
            _playbackErrorFlow.value = null
        }

        private fun emitPlaybackError(event: com.musicplayer.lytrix.ui.player.PlaybackErrorEvent) {
            _playbackErrorFlow.value = event
        }

        fun notifyFavoriteStateChanged() {
            activeInstance?.refreshNotificationButtons()
        }

        suspend fun toggleCurrentFavoriteFromWidget() {
            val service = activeInstance ?: return
            val item = kotlinx.coroutines.withContext(Dispatchers.Main) {
                service.mainPlayer?.currentMediaItem
            } ?: return
            NotificationLikeHelper.toggleMediaItemLike(service, item)
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                service.refreshNotificationButtons()
            }
        }

        @Volatile
        var liveAudioLevel: Float = 0f
            private set

        @Volatile
        var activeInstance: PlaybackService? = null
            private set

        @Volatile
        var preferredAudioDevice: android.media.AudioDeviceInfo? = null
            private set

        @Volatile
        var currentPlaybackParameters: androidx.media3.common.PlaybackParameters =
            androidx.media3.common.PlaybackParameters.DEFAULT
            private set

        @Volatile
        var activeVideoPlayerRef: androidx.media3.exoplayer.ExoPlayer? = null

        @Volatile
        var is1to1VideoAudioActive: Boolean = false
            private set

        @Volatile
        var serviceVideoModeActive: Boolean = false
            private set

        @Volatile
        var activeVideoSongId: Long? = null
            private set

        @Volatile
        var serviceVideoTrackDisabledInBackground: Boolean = false

        @Volatile
        var onExternalVideoPlayPause: ((Boolean) -> Unit)? = null

        @Volatile
        var onExternalVideoSeek: ((Long) -> Unit)? = null

        @Volatile
        var onExternalVideoSkip: ((Boolean) -> Unit)? = null

        @Volatile
        var onExternalVideoExitToAudio: ((Int, Long) -> Unit)? = null

        @Volatile
        var onRadioPlaybackError: ((String, String, String) -> Boolean)? = null

        private val _liveRadioMetadataFlow =
            kotlinx.coroutines.flow.MutableStateFlow(
                com.musicplayer.lytrix.feature.radio.LiveRadioStreamMetadata()
            )
        val liveRadioMetadataFlow: kotlinx.coroutines.flow.StateFlow<com.musicplayer.lytrix.feature.radio.LiveRadioStreamMetadata> =
            _liveRadioMetadataFlow

        fun reportExternalRadioError(title: String?, artist: String?, source: String?, message: String) {
            emitPlaybackError(
                com.musicplayer.lytrix.ui.player.PlaybackErrorEvent(
                    title = title?.takeIf { it.isNotBlank() } ?: "Live Radio",
                    artist = artist,
                    source = source ?: "RADIO",
                    errorCodeName = "RADIO_UNAVAILABLE",
                    errorCode = androidx.media3.common.PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                    httpStatusCode = null,
                    kind = com.musicplayer.lytrix.ui.player.PlaybackFailureKind.NoStream,
                    headline = "Station offline or unreachable",
                    reason = "All live radio mirrors failed to respond.",
                    technicalDetail = message,
                )
            )
        }

        fun clearExternalVideoCallbacks() {
            onExternalVideoPlayPause = null
            onExternalVideoSeek = null
            onExternalVideoSkip = null
            onExternalVideoExitToAudio = null
        }

        fun updateServiceVideoMetadata(active: Boolean, songId: Long?) {
            serviceVideoModeActive = active
            activeVideoSongId = songId
        }

        fun isServiceKeepingVideoAlive(): Boolean =
            activeInstance != null && (serviceVideoModeActive || is1to1VideoAudioActive) && activeVideoPlayerRef != null

        fun canReattachActiveVideoForSong(songId: Long): Boolean =
            activeInstance != null && serviceVideoModeActive && activeVideoSongId == songId && activeVideoPlayerRef != null

        fun obtainOrCreateServiceVideoPlayer(context: Context): androidx.media3.exoplayer.ExoPlayer {
            val svc = activeInstance
            svc?.serviceVideoPlayer?.let { existing ->
                activeVideoPlayerRef = existing
                return existing
            }
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            val isWifi = caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
            val maxBufferTime = if (isWifi) 50000 else 15000
            val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(15000, maxBufferTime, 800, 1200)
                .build()
            val audioAttrs = AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build()

            val built = if (svc != null) {
                ExoPlayer.Builder(svc)
                    .setLoadControl(loadControl)
                    .setRenderersFactory(
                        svc.createRenderersFactory(
                            svc.videoNormProcessor,
                            svc.videoEqProcessor,
                            svc.videoSilenceProcessor
                        )
                    )
                    .setAudioAttributes(audioAttrs, false)
                    .setWakeMode(C.WAKE_MODE_NETWORK)
                    .setHandleAudioBecomingNoisy(true)
                    .build()
                    .also { player ->
                        preferredAudioDevice?.let { player.setPreferredAudioDevice(it) }
                        svc.serviceVideoPlayer = player
                    }
            } else {
                ExoPlayer.Builder(context.applicationContext)
                    .setLoadControl(loadControl)
                    .setAudioAttributes(audioAttrs, false)
                    .setWakeMode(C.WAKE_MODE_NETWORK)
                    .setHandleAudioBecomingNoisy(true)
                    .build()
            }
            activeVideoPlayerRef = built
            return built
        }

        fun releaseServiceVideoPlayer() {
            val run = {
                is1to1VideoAudioActive = false
                serviceVideoModeActive = false
                serviceVideoTrackDisabledInBackground = false
                activeVideoSongId = null
                val svc = activeInstance
                svc?.detach1to1VideoListenerOnly()
                val vp = svc?.serviceVideoPlayer ?: activeVideoPlayerRef
                svc?.serviceVideoPlayer = null
                activeVideoPlayerRef = null
                runCatching { vp?.release() }
            }
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                run()
            } else {
                mainHandler.post { run() }
            }
        }

        fun enter1to1VideoAudioMode(videoPlayer: androidx.media3.exoplayer.ExoPlayer) {
            val run = {
                activeVideoPlayerRef = videoPlayer
                val svc = activeInstance
                if (svc != null) {
                    svc.mainPlayer?.pause()
                    is1to1VideoAudioActive = true
                    svc.attach1to1VideoListener(videoPlayer)
                    svc.updatePlaybackWakeLock()
                } else {
                    is1to1VideoAudioActive = true
                }
            }
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                run()
            } else {
                mainHandler.post { run() }
            }
        }

        fun exit1to1VideoAudioMode(resumeAudioAtMs: Long? = null, shouldPlay: Boolean? = null) {
            val run = {
                is1to1VideoAudioActive = false
                activeInstance?.detach1to1VideoListener(resumeAudioAtMs, shouldPlay)
            }
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                run()
            } else {
                mainHandler.post { run() }
            }
        }

        @Volatile
        var isSpeedBoostActive: Boolean = false
            private set

        @Volatile
        private var preBoostParameters: androidx.media3.common.PlaybackParameters? = null

        fun selectPreferredAudioDevice(device: android.media.AudioDeviceInfo?) {
            preferredAudioDevice = device
            activeInstance?.applyPreferredAudioDevice(device)
        }

        fun setSpeedBoost(enabled: Boolean) {
            if (enabled) {
                if (!isSpeedBoostActive) {
                    preBoostParameters = currentPlaybackParameters
                }
                isSpeedBoostActive = true
                val basePitch = preBoostParameters?.pitch ?: currentPlaybackParameters.pitch
                setTempoAndPitch(2.0f, basePitch)
            } else if (isSpeedBoostActive) {
                isSpeedBoostActive = false
                val restore = preBoostParameters ?: androidx.media3.common.PlaybackParameters.DEFAULT
                preBoostParameters = null
                setTempoAndPitch(restore.speed, restore.pitch)
            }
        }

        fun setTempoAndPitch(speed: Float, pitch: Float) {
            val safeSpeed = speed.takeIf { it.isFinite() }?.coerceIn(0.25f, 2.0f) ?: 1.0f
            val safePitch = pitch.takeIf { it.isFinite() }?.coerceIn(0.25f, 2.0f) ?: 1.0f
            val params = androidx.media3.common.PlaybackParameters(safeSpeed, safePitch)
            currentPlaybackParameters = params
            val applyAll = {
                activeInstance?.applyPlaybackParametersToPlayers(params)
                activeVideoPlayerRef?.let { vp ->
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
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                applyAll()
            } else {
                mainHandler.post { applyAll() }
            }
        }

        /**
         * Returns a concise stream/file quality label for player chrome (e.g. "256 kbps · 48 kHz" or "FLAC Lossless").
         */
        fun formatBadgeForSong(song: com.musicplayer.lytrix.model.Song): String? {
            val ytId = song.originalId?.takeIf { it.isNotBlank() }
            val isJioSaavn = song.albumArtUriString?.contains("saavn", ignoreCase = true) == true ||
                song.uriString.contains("saavn", ignoreCase = true) ||
                song.album.startsWith("saavn", ignoreCase = true) ||
                song.originalId?.startsWith("saavn:", ignoreCase = true) == true

            if (!isJioSaavn && ytId != null) {
                streamQualityMap[ytId]?.let { return it }
            }
            if (isJioSaavn) {
                val urlKbps = Regex("""_(\d{2,3})\.mp4""", RegexOption.IGNORE_CASE)
                    .find(song.uriString)
                    ?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (urlKbps != null && urlKbps > 0) {
                    return "$urlKbps kbps · 44.1 kHz"
                }
                return null
            }
            val isOnline = song.filePath in setOf("ONLINE", "ONLINE_LYTRIX", "ONLINE_PODCAST", "ONLINE_RADIO") ||
                song.uriString.startsWith("http")
            if (!isOnline) {
                val ext = (song.filePath ?: song.uriString).substringAfterLast('.', "").lowercase()
                if (ext in setOf("flac", "alac", "wav", "aiff")) {
                    return "${ext.uppercase()} · Lossless"
                }
            }
            return null
        }

        fun isCurrentlyPlaying(): Boolean = activeInstance?.mainPlayer?.isPlaying == true

        @Volatile
        private var isHostForegrounded: Boolean = false

        fun onHostForegrounded() {
            isHostForegrounded = true
            activeInstance?.retryPendingBluetoothResume()
        }

        fun onHostBackgrounded() {
            isHostForegrounded = false
        }

        @Volatile
        var sleepTimerGain: Float = 1f
            private set

        fun pauseIfPlaying() {
            val run = {
                activeInstance?.mainPlayer?.let { player ->
                    if (player.isPlaying || player.playWhenReady) player.pause()
                }
                activeVideoPlayerRef?.let { vp ->
                    try {
                        if (vp.isPlaying || vp.playWhenReady) vp.pause()
                    } catch (_: Exception) {}
                }
            }
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                run()
            } else {
                mainHandler.post { run() }
            }
        }

        fun setPlaybackVolume(volume: Float) {
            val clamped = volume.coerceIn(0f, 1f)
            val run = {
                activeInstance?.mainPlayer?.volume = clamped
            }
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                run()
            } else {
                mainHandler.post { run() }
            }
        }

        fun setSleepTimerGain(gain: Float) {
            val clamped = gain.coerceIn(0f, 1f)
            sleepTimerGain = clamped
            val run = {
                activeInstance?.mainPlayer?.volume = clamped
                activeVideoPlayerRef?.let { vp ->
                    try {
                        // Only scale video player when it is the active audio output (1:1 video mode)
                        if (vp.volume > 0f || (clamped > 0f && is1to1VideoAudioActive)) {
                            vp.volume = clamped
                        }
                    } catch (_: Exception) {}
                }
            }
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                run()
            } else {
                mainHandler.post { run() }
            }
        }

        internal fun shouldKeepPlaybackAliveOnTaskRemoved(
            stopMusicOnClear: Boolean,
            playWhenReady: Boolean,
            isPlaying: Boolean,
            isCrossfading: Boolean,
            isVideoAudioActive: Boolean,
        ): Boolean =
            !stopMusicOnClear && (playWhenReady || isPlaying || isCrossfading || isVideoAudioActive)

        internal fun shouldTriggerCrossfade(
            crossfadeEnabled: Boolean,
            isPlaying: Boolean,
            isCrossfading: Boolean,
            repeatMode: Int,
            hasNextMediaItem: Boolean,
            pauseAtEndOfMediaItems: Boolean,
        ): Boolean =
            crossfadeEnabled &&
                isPlaying &&
                !isCrossfading &&
                repeatMode != Player.REPEAT_MODE_ONE &&
                hasNextMediaItem &&
                !pauseAtEndOfMediaItems

        fun setPauseAtEndOfMediaItems(enabled: Boolean) {
            val run = {
                activeInstance?.mainPlayer?.pauseAtEndOfMediaItems = enabled
            }
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                run()
            } else {
                mainHandler.post { run() }
            }
        }

    }

    data class DreamPlaybackSnapshot(
        val title: String,
        val artist: String,
        val album: String,
        val artworkUri: String?,
        val positionMs: Long,
        val durationMs: Long,
        val isPlaying: Boolean,
        val canSkipPrev: Boolean,
        val canSkipNext: Boolean,
        val mediaId: String? = null
    )

    @Volatile
    private var lastDreamSnapshot: DreamPlaybackSnapshot? = null

    fun currentDreamSnapshot(): DreamPlaybackSnapshot? {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            return lastDreamSnapshot
        }
        val player = mainPlayer ?: return lastDreamSnapshot
        val item = player.currentMediaItem ?: return null
        val meta = item.mediaMetadata
        val vp = if (is1to1VideoAudioActive) activeVideoPlayerRef else null
        val posMs = (vp?.currentPosition ?: player.currentPosition).coerceAtLeast(0L)
        val durMs = (vp?.duration ?: player.duration).takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
        val playing = vp?.isPlaying ?: player.isPlaying
        return DreamPlaybackSnapshot(
            title = meta.title?.toString().orEmpty().ifBlank { "Not Playing" },
            artist = meta.artist?.toString().orEmpty(),
            album = meta.albumTitle?.toString().orEmpty(),
            artworkUri = meta.artworkUri?.toString(),
            positionMs = posMs,
            durationMs = durMs,
            isPlaying = playing,
            canSkipPrev = player.hasPreviousMediaItem() || posMs > 3000L,
            canSkipNext = player.hasNextMediaItem(),
            mediaId = item.mediaId.takeIf { it.isNotBlank() }
        ).also { lastDreamSnapshot = it }
    }

    /** Disables video tracks on background audio players so local MV files do not spin up HW video decoders. */
    private fun createAudioOnlyTrackSelector(): androidx.media3.exoplayer.trackselection.DefaultTrackSelector {
        return androidx.media3.exoplayer.trackselection.DefaultTrackSelector(this).apply {
            parameters = buildUponParameters()
                .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_VIDEO, true)
                .build()
        }
    }

    fun togglePlayPause() {
        val p = mediaSession?.player ?: mainPlayer ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    fun skipToNextTrack() {
        val p = mediaSession?.player ?: mainPlayer ?: return
        if (is1to1VideoAudioActive || p.hasNextMediaItem()) p.seekToNextMediaItem()
    }

    fun skipToPreviousTrack() {
        (mediaSession?.player ?: mainPlayer)?.seekToPrevious()
    }

    fun seekToPosition(positionMs: Long) {
        (mediaSession?.player ?: mainPlayer)?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun applyPreferredAudioDevice(device: android.media.AudioDeviceInfo?) {
        mainPlayer?.setPreferredAudioDevice(device)
        overlapPlayer?.setPreferredAudioDevice(device)
        serviceVideoPlayer?.setPreferredAudioDevice(device)
    }

    private data class StreamLoudness(
        val loudnessDb: Double?,
        val perceptualLoudnessDb: Double?
    )

    private data class CachedStream(
        val url: String,
        val resolvedAtMs: Long,
        val headers: Map<String, String> = emptyMap(),
    )

    private var mainPlayer: ExoPlayer? = null
    private var serviceVideoPlayer: ExoPlayer? = null
    private var sessionPlayerWrapper: SessionForwardingPlayer? = null
    private var attachedVideoPlayer: ExoPlayer? = null
    private var attachedVideoListener: Player.Listener? = null
    private var overlapPlayer: ExoPlayer? =
        null // 🔥 লার্ক প্লেয়ারের মতো ওভারল্যাপ করার অদৃশ্য প্লেয়ার
    private val streamUrlCache =
        java.util.concurrent.ConcurrentHashMap<String, CachedStream>()
    private data class ReplayGainTag(val db: Double?, val r128Raw: Int?)

    private val streamLoudnessMap =
        java.util.concurrent.ConcurrentHashMap<String, StreamLoudness>()
    private val replayGainMap =
        java.util.concurrent.ConcurrentHashMap<String, ReplayGainTag>()
    private val CACHE_EXPIRY_MS = 1000 * 60 * 60 * 2L // 2 hours

    private val innerTubeXBlacklist = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val innerTubeX403Retries = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val newPipeBlacklist = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val streamEngineMap = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val streamClientMap = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val streamPlaybackTrackingMap = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile
    private var lastReportedPlaybackMediaKey: String? = null
    private val inFlightResolutions = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.CompletableDeferred<CachedStream?>>()
    private val BLACKLIST_EXPIRY_MS = 1000 * 60 * 60 * 2L // 2 hours

    private var mediaSession: MediaLibrarySession? = null
    private val automotiveLibrary by lazy {
        com.musicplayer.lytrix.car.AutomotiveMediaLibrary(applicationContext)
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var monitorJob: Job? = null
    private var preloadJob: Job? = null
    private var silenceSkipJob: Job? = null
    private var sponsorBlockJob: Job? = null
    private lateinit var prefs: SharedPreferences
    private lateinit var audioAttributes: AudioAttributes
    private var playbackWakeLock: PowerManager.WakeLock? = null
    private var keepCpuAwake = false
    private var isCrossfading = false
    private var crossfadeTriggeringSeek = false
    private var crossfadeCleanupJob: Job? = null
    private var lastAudioRecoveryMs = 0L
    private var networkRecoveryJob: Job? = null
    private val transientRetryCounts = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private var pendingNetworkResumeMediaId: String? = null
    private var pendingNetworkResumePositionMs: Long = 0L
    private var recoveryNetworkCallback: android.net.ConnectivityManager.NetworkCallback? = null

    private fun isNetworkAvailableNow(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun clearPendingRecovery(resetRetryKey: String? = null) {
        networkRecoveryJob?.cancel()
        networkRecoveryJob = null
        pendingNetworkResumeMediaId = null
        pendingNetworkResumePositionMs = 0L
        recoveryNetworkCallback?.let { cb ->
            runCatching {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                cm?.unregisterNetworkCallback(cb)
            }
            recoveryNetworkCallback = null
        }
        if (resetRetryKey != null) {
            transientRetryCounts.remove(resetRetryKey)
        }
    }

    private fun scheduleBackoffRecovery(mediaId: String, resumePosMs: Long, delayMs: Long) {
        networkRecoveryJob?.cancel()
        networkRecoveryJob = serviceScope.launch {
            kotlinx.coroutines.delay(delayMs)
            val player = mainPlayer ?: return@launch
            if (player.currentMediaItem?.mediaId != mediaId) return@launch
            if (resumePosMs > 0L) player.seekTo(resumePosMs)
            player.prepare()
            if (player.playWhenReady) player.play()
        }
    }

    private fun registerNetworkResumeCallback(mediaId: String, resumePosMs: Long) {
        clearPendingRecovery()
        pendingNetworkResumeMediaId = mediaId
        pendingNetworkResumePositionMs = resumePosMs
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                val targetId = pendingNetworkResumeMediaId ?: return
                val targetPos = pendingNetworkResumePositionMs
                serviceScope.launch {
                    kotlinx.coroutines.delay(600L)
                    if (pendingNetworkResumeMediaId != targetId) return@launch
                    val player = mainPlayer ?: return@launch
                    if (player.currentMediaItem?.mediaId == targetId && player.playbackState == Player.STATE_IDLE && player.playWhenReady) {
                        android.util.Log.d("PlaybackService", "Network restored — auto-resuming $targetId at ${targetPos}ms")
                        clearPendingRecovery(resetRetryKey = targetId)
                        if (targetPos > 0L) player.seekTo(targetPos)
                        player.prepare()
                        player.play()
                    } else {
                        clearPendingRecovery()
                    }
                }
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(callback)
            recoveryNetworkCallback = callback
        }
    }

    @Volatile
    private var activeMainVideoId: String? = null
    @Volatile
    private var activeSponsorSegments: List<SponsorBlockManager.Segment> = emptyList()
    @Volatile
    private var sponsorSegmentsVideoId: String? = null
    private val skippedSponsorKeys = HashSet<String>()
    private val mainNormalizationProcessor = VolumeNormalizationAudioProcessor()
    private val mainEqProcessor = CustomEqualizerAudioProcessor()
    private val mainSilenceProcessor = SilenceDetectorAudioProcessor(
        onLongSilence = { handleLongSilenceDetected() },
        onAudioLevel = { liveAudioLevel = it }
    )
    private var overlapEqProcessor: CustomEqualizerAudioProcessor? = null
    private val videoNormProcessor = VolumeNormalizationAudioProcessor().apply { enabled = false }
    private val videoEqProcessor = CustomEqualizerAudioProcessor()
    private val videoSilenceProcessor = SilenceDetectorAudioProcessor(onLongSilence = {})

    private fun extractYouTubeVideoId(uri: android.net.Uri?): String? {
        if (uri == null) return null
        val isYouTube = uri.host?.contains("youtube.com") == true || uri.host?.contains("youtu.be") == true
        if (!isYouTube) return null
        return (uri.getQueryParameter("v") ?: uri.lastPathSegment)?.takeIf { it.isNotBlank() }
    }

    private fun recordFormatAndLoudnessMetadata(
        videoId: String,
        audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        fmt: PlayerResponse.StreamingData.Format
    ) {
        val rawBitrate = fmt.bitrate.takeIf { it > 0 } ?: fmt.averageBitrate ?: 0
        val kbps = if (rawBitrate > 10_000) Math.round(rawBitrate / 1000.0).toInt() else rawBitrate
        val sRate = fmt.audioSampleRate ?: 0
        val sLabel = if (sRate > 0) {
            val tenths = (sRate + 50) / 100
            if (tenths % 10 == 0) "${tenths / 10} kHz" else "${tenths / 10}.${tenths % 10} kHz"
        } else "48 kHz"
        streamQualityMap[videoId] = if (kbps > 0) "$kbps kbps · $sLabel" else "128 kbps · $sLabel"

        val loudnessDb = audioConfig?.loudnessDb ?: fmt.loudnessDb
        val perceptualDb = audioConfig?.perceptualLoudnessDb
        if (loudnessDb != null || perceptualDb != null) {
            streamLoudnessMap[videoId] = StreamLoudness(loudnessDb, perceptualDb)
        }
    }

    private fun captureReplayGainMetadata(mediaKey: String?, metadata: androidx.media3.common.Metadata?) {
        if (mediaKey.isNullOrBlank() || metadata == null) return
        val dbRegex = Regex("""([+-]?\d+(?:\.\d+)?)""")
        for (i in 0 until metadata.length()) {
            val entry = metadata[i]
            val desc: String
            val valStr: String
            when (entry) {
                is androidx.media3.extractor.metadata.id3.TextInformationFrame -> {
                    desc = entry.description.orEmpty().uppercase()
                    valStr = entry.values.firstOrNull().orEmpty()
                }
                is androidx.media3.extractor.metadata.vorbis.VorbisComment -> {
                    desc = entry.key.uppercase()
                    valStr = entry.value
                }
                else -> continue
            }
            if (desc == "REPLAYGAIN_TRACK_GAIN") {
                val parsed = dbRegex.find(valStr)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                if (parsed != null && parsed.isFinite()) {
                    replayGainMap[mediaKey] = ReplayGainTag(db = parsed, r128Raw = null)
                    return
                }
            } else if (desc == "R128_TRACK_GAIN") {
                val parsed = valStr.trim().toIntOrNull()
                if (parsed != null) {
                    replayGainMap[mediaKey] = ReplayGainTag(db = null, r128Raw = parsed)
                    return
                }
            }
        }
    }

    private fun applyNormalizationToProcessor(
        processor: VolumeNormalizationAudioProcessor,
        videoId: String?,
        mediaKey: String? = null
    ) {
        if (!::prefs.isInitialized || !prefs.getBoolean("audio_normalization", false)) {
            processor.setTargetGain(0)
            processor.enabled = false
            return
        }
        val level = LoudnessLevel.fromStored(prefs.getString("loudness_level", LoudnessLevel.BALANCED.name))

        // 1. Exact YouTube loudness metadata
        if (videoId != null) {
            val loudness = streamLoudnessMap[videoId]
            val gainMb = normalizationGainMb(loudness?.loudnessDb, loudness?.perceptualLoudnessDb, level.targetLufs)
            if (gainMb != null) {
                processor.setTargetGain(gainMb)
                processor.enabled = true
                return
            }
        }

        // 2. Exact local ReplayGain / Opus R128 tag if present
        val rg = mediaKey?.let { replayGainMap[it] }
        if (rg != null) {
            val rgGainMb = when {
                rg.r128Raw != null -> r128TrackGainToGainMb(rg.r128Raw, level.targetLufs)
                rg.db != null -> replayGainToGainMb(rg.db, level.targetLufs)
                else -> null
            }
            if (rgGainMb != null) {
                processor.setTargetGain(rgGainMb)
                processor.enabled = true
                return
            }
        }

        // 3. Untagged local files, JioSaavn streams, or YouTube without loudness metadata -> Real-time Adaptive RMS + Peak Limiter
        processor.setAdaptiveTargetLufs(level.targetLufs)
        processor.enabled = true
    }

    private fun updateMainNormalizationForCurrentItem() {
        val currentItem = mainPlayer?.currentMediaItem
        val uri = currentItem?.localConfiguration?.uri
        val videoId = uri?.let { extractYouTubeVideoId(it) }
        val mediaKey = uri?.toString() ?: currentItem?.mediaId
        activeMainVideoId = videoId
        applyNormalizationToProcessor(mainNormalizationProcessor, videoId, mediaKey)
    }

    private fun reportCurrentYouTubePlaybackIfNeeded() {
        val player = mainPlayer ?: return
        val currentItem = player.currentMediaItem ?: return
        val videoId = extractYouTubeVideoId(currentItem.localConfiguration?.uri) ?: return
        val playbackUrlHint = streamPlaybackTrackingMap[videoId]?.takeIf { it.isNotBlank() }
        val mediaKey = "${player.currentMediaItemIndex}:$videoId:${currentItem.mediaId}"
        if (lastReportedPlaybackMediaKey == mediaKey) return

        val extras = currentItem.mediaMetadata.extras
        val mediaType = extras?.getString(NotificationLikeHelper.EXTRA_MEDIA_TYPE)
        val filePath = extras?.getString(NotificationLikeHelper.EXTRA_FILE_PATH)
        val isShowOrLocal =
            mediaType in listOf("PODCAST", "AUDIOBOOK", "RADIO") ||
                filePath in listOf(
                    "ONLINE_PODCAST",
                    "OFFLINE_PODCAST",
                    "ONLINE_AUDIOBOOK",
                    "OFFLINE_AUDIOBOOK",
                    "ONLINE_RADIO",
                )
        lastReportedPlaybackMediaKey = mediaKey
        serviceScope.launch(Dispatchers.IO) {
            com.musicplayer.lytrix.sync.YtmPlaybackReportStore.recordOrEnqueuePlayback(
                context = this@PlaybackService,
                videoId = videoId,
                playlistId = null,
                playbackUrl = playbackUrlHint,
                isShowOrLocal = isShowOrLocal,
            )
        }
    }

    private fun updateSilenceSkipSettings() {
        if (!::prefs.isInitialized) return
        val skipSilence = prefs.getBoolean("skip_silence", false)
        val instantSkip = skipSilence && prefs.getBoolean("skip_silence_instant", false)
        mainPlayer?.skipSilenceEnabled = skipSilence
        overlapPlayer?.skipSilenceEnabled = skipSilence
        mainSilenceProcessor.instantModeEnabled = instantSkip
        if (!instantSkip) {
            silenceSkipJob?.cancel()
            mainSilenceProcessor.resetTracking()
        }
    }

    private fun handleLongSilenceDetected() {
        val player = mainPlayer ?: return
        if (!::prefs.isInitialized ||
            !prefs.getBoolean("skip_silence", false) ||
            !prefs.getBoolean("skip_silence_instant", false)
        ) {
            return
        }
        if (silenceSkipJob?.isActive == true) return

        silenceSkipJob = serviceScope.launch {
            delay(200L)
            val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: return@launch
            if (duration <= 15_000L) return@launch
            var hops = 0
            while (
                isActive &&
                prefs.getBoolean("skip_silence", false) &&
                prefs.getBoolean("skip_silence_instant", false) &&
                mainSilenceProcessor.isCurrentlySilent()
            ) {
                val current = player.currentPosition
                val target = (current + 15_000L).coerceAtMost(duration - 500L)
                if (target <= current) break
                mainSilenceProcessor.resetTracking()
                player.seekTo(target)
                hops++
                if (hops >= 80 || target >= duration - 500L) break
                delay(350L)
            }
        }
    }

    private fun applyPlaybackParametersToPlayers(params: androidx.media3.common.PlaybackParameters) {
        mainPlayer?.let { player ->
            runCatching {
                val previous = player.playbackParameters
                val pitchChanged = kotlin.math.abs(previous.pitch - params.pitch) > 0.0001f
                val speedChanged = kotlin.math.abs(previous.speed - params.speed) > 0.0001f
                if (pitchChanged || speedChanged) {
                    player.playbackParameters = params
                    // Bypass DefaultAudioSink's drainToEndOfStream() checkpoint-desync bug on pitch
                    // transitions by issuing an instant clean flush at the current playback position.
                    if (pitchChanged &&
                        player.mediaItemCount > 0 &&
                        (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)
                    ) {
                        val pos = player.currentPosition.coerceAtLeast(0L)
                        player.seekTo(pos)
                    }
                }
                if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                    player.prepare()
                }
            }.onFailure { err ->
                android.util.Log.e("PlaybackService", "Failed to apply playback parameters $params", err)
            }
        }
        overlapPlayer?.let { overlap ->
            runCatching {
                if (overlap.playbackParameters != params) {
                    overlap.playbackParameters = params
                }
            }
        }
    }

    private fun createRenderersFactory(
        normalizationProcessor: VolumeNormalizationAudioProcessor,
        eqProcessor: CustomEqualizerAudioProcessor,
        silenceProcessor: SilenceDetectorAudioProcessor
    ) = object : androidx.media3.exoplayer.DefaultRenderersFactory(this) {
        override fun buildAudioRenderers(
            context: Context,
            extensionRendererMode: Int,
            mediaCodecSelector: androidx.media3.exoplayer.mediacodec.MediaCodecSelector,
            enableDecoderFallback: Boolean,
            audioSink: androidx.media3.exoplayer.audio.AudioSink,
            eventHandler: android.os.Handler,
            eventListener: androidx.media3.exoplayer.audio.AudioRendererEventListener,
            out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>
        ) {
            super.buildAudioRenderers(
                context,
                extensionRendererMode,
                mediaCodecSelector,
                enableDecoderFallback,
                audioSink,
                eventHandler,
                eventListener,
                out
            )
            val coreIdx = out.indexOfFirst { it is androidx.media3.exoplayer.audio.MediaCodecAudioRenderer }
            if (coreIdx == -1) return
            out[coreIdx] = object : androidx.media3.exoplayer.audio.MediaCodecAudioRenderer(
                context,
                mediaCodecSelector,
                enableDecoderFallback,
                eventHandler,
                eventListener,
                audioSink
            ) {
                override fun getCodecOperatingRateV23(
                    targetPlaybackSpeed: Float,
                    format: androidx.media3.common.Format,
                    streamFormats: Array<androidx.media3.common.Format>
                ): Float {
                    return super.getCodecOperatingRateV23(
                        if (targetPlaybackSpeed in 0.95f..1.05f) 1f else targetPlaybackSpeed,
                        format,
                        streamFormats
                    )
                }
            }
        }

        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean
        ): androidx.media3.exoplayer.audio.AudioSink {
            // Pitch-safe software Sonic sink: disable float output & hardware AudioTrack
            // playback params, guard SonicAudioProcessor against Media3's repeated
            // queueEndOfStream() drain loop, and place always-active processors downstream.
            return androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(this@PlaybackService)
                .setEnableFloatOutput(false)
                .setEnableAudioTrackPlaybackParams(false)
                .setAudioProcessorChain(
                    com.musicplayer.lytrix.service.audio.SafeSonicAudioProcessorChain(
                        downstreamProcessors = arrayOf(
                            normalizationProcessor,
                            eqProcessor,
                            silenceProcessor
                        ),
                        silenceSkippingAudioProcessor = androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor(
                            2_000_000L,
                            20_000L,
                            256.toShort()
                        ),
                        sonicAudioProcessor = androidx.media3.common.audio.SonicAudioProcessor()
                    )
                )
                .build()
        }
    }

    private fun resolveYouTubeStreamUrl(videoId: String): CachedStream? {
        val now = System.currentTimeMillis()
        val cached = streamUrlCache[videoId]
        if (cached != null && cached.url.isNotBlank() && cached.url.startsWith("http") && (now - cached.resolvedAtMs) < CACHE_EXPIRY_MS) {
            android.util.Log.d("PlaybackService", "Using CACHED URL for $videoId (Engine: ${streamEngineMap[videoId] ?: "UNKNOWN"})")
            if (videoId == activeMainVideoId) {
                applyNormalizationToProcessor(mainNormalizationProcessor, videoId)
            }
            return cached
        }

        val deferred = kotlinx.coroutines.CompletableDeferred<CachedStream?>()
        val existing = inFlightResolutions.putIfAbsent(videoId, deferred)
        if (existing != null) {
            android.util.Log.d("PlaybackService", "Awaiting in-flight resolution for $videoId")
            return try {
                val stream = kotlinx.coroutines.runBlocking(Dispatchers.IO) { existing.await() }
                if (stream != null && videoId == activeMainVideoId) {
                    applyNormalizationToProcessor(mainNormalizationProcessor, videoId)
                }
                stream
            } catch (_: Throwable) {
                null
            }
        }

        var resolvedStream: CachedStream? = null
        try {
            resolvedStream = resolveYouTubeStreamUrlInternal(videoId, now)
            if (resolvedStream != null && videoId == activeMainVideoId) {
                applyNormalizationToProcessor(mainNormalizationProcessor, videoId)
            }
            return resolvedStream
        } finally {
            inFlightResolutions.remove(videoId, deferred)
            deferred.complete(resolvedStream)
        }
    }

    private fun resolveYouTubeStreamUrlInternal(videoId: String, now: Long): CachedStream? {
        // 1. InnerTubeX (Primary Engine)
        val isInnerTubeXBlacklisted = innerTubeXBlacklist[videoId]?.let { (now - it) < BLACKLIST_EXPIRY_MS } == true

        if (!isInnerTubeXBlacklisted) {
            android.util.Log.d(
                "PlaybackService",
                "Trying InnerTubeX logic for videoId: $videoId"
            )
            try {
                com.musicplayer.lytrix.utils.InnerTubeXPlayer.initialize(this@PlaybackService.applicationContext)
                val resolvedData =
                    kotlinx.coroutines.runBlocking(Dispatchers.IO) {
                        kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                            val connectivityManager =
                                getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                            val result =
                                com.musicplayer.lytrix.utils.InnerTubeXPlayer.playerResponseForPlayback(
                                    videoId = videoId,
                                    playlistId = null,
                                    audioQuality = com.musicplayer.lytrix.constants.AudioQuality.HIGH,
                                    connectivityManager = connectivityManager
                                )
                            val playbackData = result.getOrNull()
                            if (playbackData != null) {
                                recordFormatAndLoudnessMetadata(videoId, playbackData.audioConfig, playbackData.format)
                                playbackData.playbackTracking
                                    ?.videostatsPlaybackUrl
                                    ?.baseUrl
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let { streamPlaybackTrackingMap[videoId] = it }
                            }
                            if (result.isFailure) {
                                android.util.Log.e(
                                    "PlaybackService",
                                    "InnerTubeX Result Failure: ${result.exceptionOrNull()?.message}",
                                    result.exceptionOrNull()
                                )
                            }
                            playbackData
                        }
                    }

                val finalUrl = resolvedData?.streamUrl
                if (resolvedData != null && !finalUrl.isNullOrBlank() && finalUrl.startsWith("http")) {
                    android.util.Log.d(
                        "PlaybackService",
                        "InnerTubeX Success! client=${resolvedData.streamClient}"
                    )
                    val entry = CachedStream(finalUrl, now, resolvedData.streamHeaders)
                    streamUrlCache[videoId] = entry
                    streamEngineMap[videoId] = "INNERTUBEX"
                    if (resolvedData.streamClient.isNotBlank()) {
                        streamClientMap[videoId] = resolvedData.streamClient
                    }
                    return entry
                } else {
                    android.util.Log.e("PlaybackService", "InnerTubeX returned a null URL.")
                }
            } catch (e: Exception) {
                android.util.Log.e("PlaybackService", "InnerTubeX Failed: ${e.message}", e)
            }
        } else {
            android.util.Log.w("PlaybackService", "Skipping InnerTubeX for ytVideoId=$videoId (Blacklisted due to previous 403)")
        }

        // 2. NewPipe (Fallback Engine)
        val isNewPipeBlacklisted = newPipeBlacklist[videoId]?.let { (now - it) < BLACKLIST_EXPIRY_MS } == true

        if (!isNewPipeBlacklisted) {
            try {
                val youtubeUrl = "https://www.youtube.com/watch?v=$videoId"
                val streamExtractor =
                    org.schabi.newpipe.extractor.ServiceList.YouTube.getStreamExtractor(
                        youtubeUrl
                    )
                streamExtractor.fetchPage()

                val bestAudioStream =
                    streamExtractor.audioStreams.maxByOrNull { it.bitrate }
                val bestAudio = bestAudioStream?.content

                if (!bestAudio.isNullOrBlank() && bestAudio.startsWith("http") && !bestAudio.contains("dur=1.0")) {
                    val rawBitrate = bestAudioStream?.bitrate ?: 0
                    val kbps = if (rawBitrate > 10_000) Math.round(rawBitrate / 1000.0).toInt() else rawBitrate
                    streamQualityMap[videoId] = if (kbps > 0) "$kbps kbps · 48 kHz" else "128 kbps · 48 kHz"
                    android.util.Log.d(
                        "PlaybackService",
                        "NewPipe Success!"
                    )
                    val entry = CachedStream(bestAudio, now)
                    streamUrlCache[videoId] = entry
                    streamEngineMap[videoId] = "NEWPIPE"
                    streamClientMap.remove(videoId)
                    return entry
                }
            } catch (e: Throwable) {
                android.util.Log.e("PlaybackService", "NewPipe Failed: ${e.message}")
            }
        } else {
            android.util.Log.w("PlaybackService", "Skipping NewPipe for ytVideoId=$videoId (Blacklisted due to previous 403)")
        }

        // 3. YTPlayerUtils (Hybrid fallback)
        android.util.Log.d(
            "PlaybackService",
            "Falling back to Hybrid YTPlayerUtils logic for videoId: $videoId"
        )
        try {
            com.musicplayer.lytrix.utils.cipher.CipherDeobfuscator.initialize(this@PlaybackService.applicationContext)

            val playbackData =
                kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    val connectivityManager =
                        getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager

                    val result =
                        com.musicplayer.lytrix.utils.YTPlayerUtils.playerResponseForPlayback(
                            videoId = videoId,
                            playlistId = null,
                            audioQuality = com.musicplayer.lytrix.constants.AudioQuality.HIGH,
                            connectivityManager = connectivityManager
                        )
                    val data = result.getOrNull()
                    if (data != null) {
                        recordFormatAndLoudnessMetadata(videoId, data.audioConfig, data.format)
                        data.playbackTracking
                            ?.videostatsPlaybackUrl
                            ?.baseUrl
                            ?.takeIf { it.isNotBlank() }
                            ?.let { streamPlaybackTrackingMap[videoId] = it }
                    }
                    data
                }

            val finalUrl = playbackData?.streamUrl
            if (playbackData != null && !finalUrl.isNullOrBlank() && finalUrl.startsWith("http")) {
                android.util.Log.d(
                    "PlaybackService",
                    "YTPlayerUtils Success! client=${playbackData.streamClient}"
                )
                val entry = CachedStream(finalUrl, now, playbackData.streamHeaders)
                streamUrlCache[videoId] = entry
                streamEngineMap[videoId] = "YTPLAYERUTILS"
                if (playbackData.streamClient.isNotBlank()) {
                    streamClientMap[videoId] = playbackData.streamClient
                }
                return entry
            }
        } catch (e: Exception) {
            android.util.Log.e(
                "PlaybackService",
                "Hybrid Fallback completely failed: ${e.message}"
            )
        }
        return null
    }

    private fun scheduleNextTrackPreload() {
        val player = mainPlayer ?: return
        if (!::prefs.isInitialized || !prefs.getBoolean("preload_next_stream", true)) {
            preloadJob?.cancel()
            return
        }
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET || nextIndex < 0 || nextIndex >= player.mediaItemCount) {
            preloadJob?.cancel()
            return
        }
        val videoId = extractYouTubeVideoId(player.getMediaItemAt(nextIndex).localConfiguration?.uri) ?: return
        val now = System.currentTimeMillis()
        val cached = streamUrlCache[videoId]
        if (cached != null && cached.url.isNotBlank() && cached.url.startsWith("http") && (now - cached.resolvedAtMs) < CACHE_EXPIRY_MS) {
            return
        }

        preloadJob?.cancel()
        preloadJob = serviceScope.launch(Dispatchers.IO) {
            delay(600L)
            if (!isActive) return@launch
            val stream = resolveYouTubeStreamUrl(videoId)
            android.util.Log.d(
                "PlaybackService",
                if (stream != null) "Next stream preloaded for $videoId" else "Next stream preload returned null for $videoId"
            )
        }
    }

    private val mediaSourceFactory by lazy {
        val streamOkHttpClient = com.musicplayer.lytrix.innertube.YouTube
            .applyNetworkConfig(
                okhttp3.OkHttpClient.Builder()
                    .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true),
                respectStreamBypass = true,
            ).build()
        val httpDataSourceFactory = androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(streamOkHttpClient)
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36")

        // ২. ব্রাউজার ও লাইভ রেডিও প্লেলিস্ট (.pls / .m3u) সাপোর্টসহ upstreamFactory
        val radioPlaylistFactory = com.musicplayer.lytrix.feature.radio.LiveRadioPlaylistDataSource.Factory(httpDataSourceFactory)
        val upstreamFactory =
            androidx.media3.datasource.DefaultDataSource.Factory(this, radioPlaylistFactory)

        val resolver = object : androidx.media3.datasource.ResolvingDataSource.Resolver {
            override fun resolveDataSpec(dataSpec: androidx.media3.datasource.DataSpec): androidx.media3.datasource.DataSpec {
                val videoId = extractYouTubeVideoId(dataSpec.uri)
                if (videoId != null) {
                    val resolved = resolveYouTubeStreamUrl(videoId)
                    if (resolved != null && resolved.url.startsWith("http")) {
                        val builder = dataSpec.buildUpon().setUri(android.net.Uri.parse(resolved.url))
                        if (resolved.headers.isNotEmpty()) {
                            builder.setHttpRequestHeaders(resolved.headers)
                        }
                        return builder.build()
                    }
                }
                return dataSpec
            }
        }

        val resolvingFactory =
            androidx.media3.datasource.ResolvingDataSource.Factory(upstreamFactory, resolver)
        val conditionalCacheFactory =
            com.musicplayer.lytrix.storage.SongAudioCacheManager.wrapWithConditionalCache(
                context = this,
                upstreamFactory = resolvingFactory,
            )
        androidx.media3.exoplayer.source.DefaultMediaSourceFactory(conditionalCacheFactory)
    }
    private val pauseOnMuteController = PauseOnMuteController()
    private val connectedBtOutputIds = mutableSetOf<Int>()
    private var pendingBtResumeOutputIds: Set<Int>? = null
    private var pendingBtResumeMediaId: String? = null
    private var audioManagerRef: AudioManager? = null
    private var volumeObserver: ContentObserver? = null
    private var btAudioDeviceCallback: AudioDeviceCallback? = null
    private var consecutiveAutoSkips = 0
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    private fun clearPendingBluetoothResume() {
        pendingBtResumeOutputIds = null
        pendingBtResumeMediaId = null
    }

    private fun canResumeOnBluetoothConnect(player: Player): Boolean =
        prefs.getBoolean(PlaybackAndLocalePreferences.KEY_RESUME_ON_BT_CONNECT, false) &&
            player.playbackState == Player.STATE_READY &&
            !player.playWhenReady &&
            player.currentMediaItem != null &&
            !isCurrentlyPlaying()

    private fun attemptBluetoothResume(newOutputIds: Set<Int>) {
        val player = mainPlayer ?: return
        if (!canResumeOnBluetoothConnect(player)) return

        // Android 15+ (API 35) only grants audio focus to a foreground service or top app;
        // defer cleanly until host returns to foreground instead of failing silently.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && !isHostForegrounded && !isServiceExplicitlyStarted) {
            val merged = (pendingBtResumeOutputIds.orEmpty() + newOutputIds)
                .filterTo(mutableSetOf()) { it in connectedBtOutputIds }
            if (merged.isNotEmpty()) {
                pendingBtResumeOutputIds = merged
                pendingBtResumeMediaId = player.currentMediaItem?.mediaId
            }
            return
        }

        clearPendingBluetoothResume()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && isHostForegrounded && !isServiceExplicitlyStarted) {
                startForegroundService(Intent(this, PlaybackService::class.java))
                isServiceExplicitlyStarted = true
            } else {
                ensureExplicitlyStarted()
            }
            player.play()
        }.onFailure {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                pendingBtResumeOutputIds = newOutputIds.filterTo(mutableSetOf()) { it in connectedBtOutputIds }
                pendingBtResumeMediaId = player.currentMediaItem?.mediaId
            }
        }
    }

    private fun retryPendingBluetoothResume() {
        val pendingIds = pendingBtResumeOutputIds ?: return
        val expectedMediaId = pendingBtResumeMediaId
        mainHandler.post {
            val player = mainPlayer ?: return@post
            val stillConnected = pendingIds.any { it in connectedBtOutputIds }
            val sameMedia = expectedMediaId == null || player.currentMediaItem?.mediaId == expectedMediaId
            if (!stillConnected || !sameMedia || !canResumeOnBluetoothConnect(player)) {
                clearPendingBluetoothResume()
                return@post
            }
            attemptBluetoothResume(pendingIds)
        }
    }

    private fun isBluetoothOutputDevice(device: AudioDeviceInfo): Boolean =
        device.isSink && (
            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && device.type == AudioDeviceInfo.TYPE_HEARING_AID) ||
                (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET || device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                    ) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && device.type == AudioDeviceInfo.TYPE_BLE_BROADCAST)
            )

    private fun handleDeviceVolumeChanged() {
        val am = audioManagerRef ?: return
        val muted = am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 ||
            am.isStreamMute(AudioManager.STREAM_MUSIC)
        val player = mainPlayer
        val activeVp = if (is1to1VideoAudioActive) activeVideoPlayerRef else null
        val isLocalPlaying = (activeVp?.isPlaying == true) ||
            (player != null && (player.isPlaying || (player.playWhenReady && player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED)))
        pauseOnMuteController.onVolumeChanged(
            muted = muted,
            enabled = prefs.getBoolean(PlaybackAndLocalePreferences.KEY_PAUSE_ON_MUTE, false),
            playing = isLocalPlaying,
            pause = {
                activeVp?.pause()
                player?.pause()
            },
            resume = {
                val p = mainPlayer ?: return@onVolumeChanged
                if (activeVp != null) {
                    activeVp.play()
                } else if (p.currentMediaItem != null) {
                    p.play()
                }
            },
        )
    }

    private fun registerDeviceMonitors() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManagerRef = am
        val initiallyMuted = am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 ||
            am.isStreamMute(AudioManager.STREAM_MUSIC)
        pauseOnMuteController.reset(initiallyMuted)

        val observer = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean) {
                handleDeviceVolumeChanged()
            }
        }
        volumeObserver = observer
        runCatching {
            contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        }

        // Pre-populate currently connected outputs so already-attached headphones never auto-resume at startup
        runCatching {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter(::isBluetoothOutputDevice)
                .forEach { connectedBtOutputIds.add(it.id) }
        }
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                val addedBtIds = addedDevices
                    .filter { device -> isBluetoothOutputDevice(device) && connectedBtOutputIds.add(device.id) }
                    .mapTo(mutableSetOf()) { it.id }
                if (addedBtIds.isEmpty()) return
                attemptBluetoothResume(addedBtIds)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                removedDevices.forEach { connectedBtOutputIds.remove(it.id) }
                if (pendingBtResumeOutputIds?.none { it in connectedBtOutputIds } == true) {
                    clearPendingBluetoothResume()
                }
            }
        }
        btAudioDeviceCallback = callback
        runCatching {
            am.registerAudioDeviceCallback(callback, mainHandler)
        }
    }

    private val prefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
            if (key == PlaybackAndLocalePreferences.KEY_PAUSE_ON_MUTE) {
                val am = audioManagerRef
                val muted = am != null && (am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 || am.isStreamMute(AudioManager.STREAM_MUSIC))
                pauseOnMuteController.reset(muted)
            }
            if (key == "play_together") {
                val playTogether = sharedPreferences.getBoolean("play_together", false)
                mainPlayer?.setAudioAttributes(audioAttributes, !playTogether)
            }
            if (key == "gapless_playback") {
                val gapless = sharedPreferences.getBoolean("gapless_playback", false)
                if (gapless) {
                    mainPlayer?.setSeekParameters(androidx.media3.exoplayer.SeekParameters.EXACT)
                } else {
                    mainPlayer?.setSeekParameters(androidx.media3.exoplayer.SeekParameters.DEFAULT)
                }
            }
            if (key == "preload_next_stream") {
                if (sharedPreferences.getBoolean("preload_next_stream", true)) {
                    scheduleNextTrackPreload()
                } else {
                    preloadJob?.cancel()
                }
            }
            if (key == "audio_normalization" || key == "loudness_level") {
                updateMainNormalizationForCurrentItem()
            }
            if (key == "skip_silence" || key == "skip_silence_instant") {
                updateSilenceSkipSettings()
            }
            if (key == "sponsorblock_enabled" || key == "sponsorblock_categories") {
                loadSponsorBlockForCurrentTrack()
            }
            if (key == "keep_cpu_awake") {
                keepCpuAwake = sharedPreferences.getBoolean("keep_cpu_awake", false)
                updatePlaybackWakeLock()
            }
        }

    private fun updatePlaybackWakeLock() {
        val wl = playbackWakeLock ?: return
        val videoPlaying = is1to1VideoAudioActive && (activeVideoPlayerRef?.isPlaying == true)
        val shouldHold = keepCpuAwake && (mainPlayer?.isPlaying == true || videoPlaying)
        runCatching {
            if (shouldHold && !wl.isHeld) {
                wl.acquire()
            } else if (!shouldHold && wl.isHeld) {
                wl.release()
            }
        }
    }

    private fun attach1to1VideoListener(vp: ExoPlayer) {
        if (attachedVideoPlayer === vp && attachedVideoListener != null) {
            sessionPlayerWrapper?.notifyStateSyncFrom(vp)
            return
        }
        detach1to1VideoListenerOnly()
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (!is1to1VideoAudioActive) return
                sessionPlayerWrapper?.notifyPlaybackStateChanged(playbackState)
                if (playbackState == Player.STATE_READY) {
                    sessionPlayerWrapper?.notifyTimelineChanged()
                } else if (playbackState == Player.STATE_ENDED && onExternalVideoSkip == null) {
                    // Fallback when Activity/ViewModel was reclaimed during background gaming
                    val mp = mainPlayer
                    if (mp != null) {
                        when {
                            mp.repeatMode == Player.REPEAT_MODE_ONE -> {
                                attachedVideoPlayer?.seekTo(0L)
                                attachedVideoPlayer?.playWhenReady = true
                            }
                            mp.hasNextMediaItem() || (mp.repeatMode == Player.REPEAT_MODE_ALL && mp.mediaItemCount > 0) -> {
                                exit1to1VideoAudioMode()
                                serviceVideoModeActive = false
                                activeVideoSongId = null
                                serviceVideoTrackDisabledInBackground = false
                                if (mp.hasNextMediaItem()) mp.seekToNextMediaItem() else mp.seekTo(0, 0L)
                                mp.play()
                            }
                        }
                    }
                }
                updatePlaybackWakeLock()
                currentDreamSnapshot()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!is1to1VideoAudioActive) return
                if (isPlaying) ensureExplicitlyStarted()
                sessionPlayerWrapper?.notifyIsPlayingChanged(isPlaying)
                updatePlaybackWakeLock()
                currentDreamSnapshot()
                com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(this@PlaybackService)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!is1to1VideoAudioActive) return
                sessionPlayerWrapper?.notifyPlayWhenReadyChanged(playWhenReady, reason)
                currentDreamSnapshot()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (!is1to1VideoAudioActive) return
                sessionPlayerWrapper?.notifyPositionDiscontinuity(oldPosition, newPosition, reason)
            }

            override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
                if (!is1to1VideoAudioActive) return
                sessionPlayerWrapper?.notifyPlaybackParametersChanged(playbackParameters)
            }
        }
        attachedVideoPlayer = vp
        attachedVideoListener = listener
        vp.addListener(listener)
        sessionPlayerWrapper?.notifyStateSyncFrom(vp)
    }

    private fun detach1to1VideoListenerOnly() {
        attachedVideoListener?.let { l ->
            runCatching { attachedVideoPlayer?.removeListener(l) }
        }
        attachedVideoListener = null
        attachedVideoPlayer = null
    }

    private fun detach1to1VideoListener(resumeAudioAtMs: Long?, shouldPlay: Boolean?) {
        detach1to1VideoListenerOnly()
        val mp = mainPlayer ?: return
        if (resumeAudioAtMs != null) {
            mp.seekTo(resumeAudioAtMs.coerceAtLeast(0L))
        }
        if (shouldPlay != null) {
            mp.playWhenReady = shouldPlay
            if (shouldPlay) mp.play() else mp.pause()
        }
        updatePlaybackWakeLock()
        currentDreamSnapshot()
        sessionPlayerWrapper?.notifyStateSyncFrom(mp)
    }

    /**
     * MediaSession player wrapper that routes playback state, progress, play/pause, seek and skips
     * to activeVideoPlayerRef while 1:1 album-track video mode is playing audio, leaving mainPlayer's
     * queue and audio-only paths completely untouched.
     */
    private inner class SessionForwardingPlayer(
        private val base: ExoPlayer
    ) : ForwardingPlayer(base) {
        private val sessionListeners = java.util.concurrent.CopyOnWriteArraySet<Player.Listener>()

        private fun activeVp(): ExoPlayer? =
            if (is1to1VideoAudioActive) activeVideoPlayerRef else null

        override fun addListener(listener: Player.Listener) {
            sessionListeners.add(listener)
            super.addListener(listener)
        }

        override fun removeListener(listener: Player.Listener) {
            sessionListeners.remove(listener)
            super.removeListener(listener)
        }

        fun notifyPlaybackStateChanged(state: Int) {
            sessionListeners.forEach { it.onPlaybackStateChanged(state) }
        }

        fun notifyIsPlayingChanged(isPlaying: Boolean) {
            sessionListeners.forEach { it.onIsPlayingChanged(isPlaying) }
        }

        fun notifyPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            sessionListeners.forEach { it.onPlayWhenReadyChanged(playWhenReady, reason) }
        }

        fun notifyPositionDiscontinuity(
            oldPos: Player.PositionInfo,
            newPos: Player.PositionInfo,
            reason: Int
        ) {
            val idx = base.currentMediaItemIndex
            val item = base.currentMediaItem
            fun remap(p: Player.PositionInfo) = Player.PositionInfo(
                p.windowUid,
                idx,
                item,
                p.periodUid,
                idx,
                p.positionMs,
                p.contentPositionMs,
                p.adGroupIndex,
                p.adIndexInAdGroup
            )
            val mappedOld = remap(oldPos)
            val mappedNew = remap(newPos)
            sessionListeners.forEach { it.onPositionDiscontinuity(mappedOld, mappedNew, reason) }
        }

        fun notifyPlaybackParametersChanged(params: androidx.media3.common.PlaybackParameters) {
            sessionListeners.forEach { it.onPlaybackParametersChanged(params) }
        }

        fun notifyTimelineChanged() {
            val tl = currentTimeline
            sessionListeners.forEach {
                it.onTimelineChanged(tl, Player.TIMELINE_CHANGE_REASON_SOURCE_UPDATE)
            }
        }

        fun notifyStateSyncFrom(p: Player) {
            notifyTimelineChanged()
            notifyPlaybackStateChanged(p.playbackState)
            notifyPlayWhenReadyChanged(p.playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            notifyIsPlayingChanged(p.isPlaying)
        }

        override fun getCurrentTimeline(): Timeline {
            val baseTimeline = super.getCurrentTimeline()
            val vp = activeVp() ?: return baseTimeline
            val videoDurMs = vp.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: return baseTimeline
            val activeIdx = base.currentMediaItemIndex
            if (baseTimeline.isEmpty || activeIdx < 0 || activeIdx >= baseTimeline.windowCount) {
                return baseTimeline
            }
            val videoDurUs = Util.msToUs(videoDurMs)
            val activePeriodIdx = base.currentPeriodIndex
            return object : ForwardingTimeline(baseTimeline) {
                override fun getWindow(
                    windowIndex: Int,
                    window: Window,
                    defaultPositionProjectionUs: Long
                ): Window {
                    super.getWindow(windowIndex, window, defaultPositionProjectionUs)
                    if (windowIndex == activeIdx) {
                        window.durationUs = videoDurUs
                    }
                    return window
                }

                override fun getPeriod(
                    periodIndex: Int,
                    period: Period,
                    setIds: Boolean
                ): Period {
                    super.getPeriod(periodIndex, period, setIds)
                    if (periodIndex == activePeriodIdx) {
                        period.durationUs = videoDurUs
                    }
                    return period
                }
            }
        }

        override fun getPlaybackState(): Int = activeVp()?.playbackState ?: super.getPlaybackState()

        override fun isPlaying(): Boolean = activeVp()?.isPlaying ?: super.isPlaying()

        override fun getPlayWhenReady(): Boolean = activeVp()?.playWhenReady ?: super.getPlayWhenReady()

        override fun isLoading(): Boolean = activeVp()?.isLoading ?: super.isLoading()

        override fun getDuration(): Long =
            activeVp()?.duration?.takeIf { it != C.TIME_UNSET && it > 0L } ?: super.getDuration()

        override fun getContentDuration(): Long =
            activeVp()?.contentDuration?.takeIf { it != C.TIME_UNSET && it > 0L } ?: super.getContentDuration()

        override fun getCurrentPosition(): Long =
            activeVp()?.currentPosition?.coerceAtLeast(0L) ?: super.getCurrentPosition()

        override fun getContentPosition(): Long =
            activeVp()?.contentPosition?.coerceAtLeast(0L) ?: super.getContentPosition()

        override fun getBufferedPosition(): Long =
            activeVp()?.bufferedPosition?.coerceAtLeast(0L) ?: super.getBufferedPosition()

        override fun getContentBufferedPosition(): Long =
            activeVp()?.contentBufferedPosition?.coerceAtLeast(0L) ?: super.getContentBufferedPosition()

        override fun isCurrentMediaItemSeekable(): Boolean =
            activeVp()?.isCurrentMediaItemSeekable ?: super.isCurrentMediaItemSeekable()

        override fun getPlaybackParameters(): androidx.media3.common.PlaybackParameters =
            activeVp()?.playbackParameters ?: super.getPlaybackParameters()

        override fun setPlaybackParameters(playbackParameters: androidx.media3.common.PlaybackParameters) {
            activeVp()?.playbackParameters = playbackParameters
            super.setPlaybackParameters(playbackParameters)
        }

        override fun play() {
            val vp = activeVp()
            if (vp != null) {
                val cb = onExternalVideoPlayPause
                if (cb != null) cb.invoke(true) else vp.playWhenReady = true
            } else {
                super.play()
            }
        }

        override fun pause() {
            val vp = activeVp()
            if (vp != null) {
                val cb = onExternalVideoPlayPause
                if (cb != null) cb.invoke(false) else vp.playWhenReady = false
            } else {
                super.pause()
            }
        }

        override fun setPlayWhenReady(playWhenReady: Boolean) {
            val vp = activeVp()
            if (vp != null) {
                val cb = onExternalVideoPlayPause
                if (cb != null) cb.invoke(playWhenReady) else vp.playWhenReady = playWhenReady
            } else {
                super.setPlayWhenReady(playWhenReady)
            }
        }

        override fun seekTo(positionMs: Long) {
            val vp = activeVp()
            if (vp != null) {
                val target = positionMs.coerceAtLeast(0L)
                vp.seekTo(target)
                onExternalVideoSeek?.invoke(target)
            } else {
                super.seekTo(positionMs)
            }
        }

        override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
            val vp = activeVp()
            if (vp != null) {
                if (mediaItemIndex == base.currentMediaItemIndex) {
                    seekTo(positionMs)
                } else {
                    val cb = onExternalVideoExitToAudio
                    if (cb != null) {
                        cb.invoke(mediaItemIndex, positionMs)
                    } else {
                        exit1to1VideoAudioMode()
                        super.seekTo(mediaItemIndex, positionMs)
                        super.play()
                    }
                }
            } else {
                super.seekTo(mediaItemIndex, positionMs)
            }
        }

        override fun getSeekBackIncrement(): Long =
            prefs.getInt(
                PlaybackAndLocalePreferences.KEY_SEEK_DURATION_SECONDS,
                PlaybackAndLocalePreferences.DEFAULT_SEEK_DURATION_SECONDS,
            ).coerceIn(5, 30) * 1000L

        override fun getSeekForwardIncrement(): Long =
            prefs.getInt(
                PlaybackAndLocalePreferences.KEY_SEEK_DURATION_SECONDS,
                PlaybackAndLocalePreferences.DEFAULT_SEEK_DURATION_SECONDS,
            ).coerceIn(5, 30) * 1000L

        override fun seekBack() {
            val vp = activeVp()
            if (vp != null) {
                seekTo((vp.currentPosition - seekBackIncrement).coerceAtLeast(0L))
            } else {
                super.seekBack()
            }
        }

        override fun seekForward() {
            val vp = activeVp()
            if (vp != null) {
                val dur = vp.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: Long.MAX_VALUE
                seekTo((vp.currentPosition + seekForwardIncrement).coerceAtMost(dur))
            } else {
                super.seekForward()
            }
        }

        override fun seekToNext() {
            val vp = activeVp()
            if (vp != null) {
                val cb = onExternalVideoSkip
                if (cb != null) cb.invoke(true) else {
                    exit1to1VideoAudioMode()
                    super.seekToNext()
                    super.play()
                }
            } else {
                super.seekToNext()
            }
        }

        override fun seekToNextMediaItem() = seekToNext()

        override fun seekToPrevious() {
            val vp = activeVp()
            if (vp != null) {
                val cb = onExternalVideoSkip
                if (cb != null) cb.invoke(false) else {
                    exit1to1VideoAudioMode()
                    super.seekToPrevious()
                    super.play()
                }
            } else {
                super.seekToPrevious()
            }
        }

        override fun seekToPreviousMediaItem() = seekToPrevious()
    }

    private fun loadSponsorBlockForCurrentTrack() {
        sponsorBlockJob?.cancel()
        activeSponsorSegments = emptyList()
        skippedSponsorKeys.clear()
        if (!::prefs.isInitialized || !prefs.getBoolean("sponsorblock_enabled", false)) {
            sponsorSegmentsVideoId = null
            return
        }
        val videoId = activeMainVideoId
            ?: mainPlayer?.currentMediaItem?.localConfiguration?.uri?.let(::extractYouTubeVideoId)
            ?: return
        sponsorSegmentsVideoId = videoId
        val categories = SponsorBlockManager.parseCategories(
            prefs.getString("sponsorblock_categories", SponsorBlockManager.DEFAULT_CATEGORIES)
        )
        sponsorBlockJob = serviceScope.launch {
            val segments = SponsorBlockManager.fetchSegments(videoId, categories)
            if (isActive && sponsorSegmentsVideoId == videoId) {
                activeSponsorSegments = segments
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        setShowNotificationForIdlePlayer(SHOW_NOTIFICATION_FOR_IDLE_PLAYER_NEVER)
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(PLAYBACK_NOTIFICATION_CHANNEL_ID)
                .setChannelName(R.string.notification_channel_playback)
                .build()
                .apply {
                    setSmallIcon(R.drawable.ic_notification_lytrix)
                }
        )

        prefs = getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        keepCpuAwake = prefs.getBoolean("keep_cpu_awake", false)
        playbackWakeLock = runCatching {
            (getSystemService(Context.POWER_SERVICE) as? PowerManager)
                ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Lytrix:Playback")
                ?.apply { setReferenceCounted(false) }
        }.getOrNull()

        val playTogether = prefs.getBoolean("play_together", false)
        val gapless = prefs.getBoolean("gapless_playback", false)

        audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val database = com.musicplayer.lytrix.db.AppDatabase.getDatabase(this)
        val tracker = PlaybackTracker(database.playtimeDao(), this)

        LytrixEqualizerService.restoreSavedState(this)
        LytrixEqualizerService.addAudioProcessor(mainEqProcessor)
        LytrixEqualizerService.addAudioProcessor(videoEqProcessor)

        val initialSeekMs = prefs.getInt(
            PlaybackAndLocalePreferences.KEY_SEEK_DURATION_SECONDS,
            PlaybackAndLocalePreferences.DEFAULT_SEEK_DURATION_SECONDS,
        ).coerceIn(5, 30) * 1000L

        val exoPlayer = ExoPlayer.Builder(this)
            .setTrackSelector(createAudioOnlyTrackSelector())
            .setMediaSourceFactory(mediaSourceFactory) // 🔥 মেইন প্লেয়ারে ব্রাউজার সোর্স এড করা হলো!
            .setRenderersFactory(
                createRenderersFactory(
                    mainNormalizationProcessor,
                    mainEqProcessor,
                    mainSilenceProcessor
                )
            )
            .setAudioAttributes(audioAttributes, !playTogether)
            .setSeekBackIncrementMs(initialSeekMs)
            .setSeekForwardIncrementMs(initialSeekMs)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setHandleAudioBecomingNoisy(true)
            .build()

        registerDeviceMonitors()

        exoPlayer.skipSilenceEnabled = prefs.getBoolean("skip_silence", false)
        mainSilenceProcessor.instantModeEnabled =
            exoPlayer.skipSilenceEnabled && prefs.getBoolean("skip_silence_instant", false)

        // Restore shuffle & repeat state when Remember Shuffle & Repeat is enabled
        if (prefs.getBoolean(PlaybackAndLocalePreferences.KEY_REMEMBER_SHUFFLE_REPEAT, true)) {
            exoPlayer.shuffleModeEnabled = PlaybackAndLocalePreferences.getSavedShuffleMode(this)
            exoPlayer.repeatMode = PlaybackAndLocalePreferences.getSavedRepeatMode(this)
        }

        if (gapless) {
            exoPlayer.setSeekParameters(androidx.media3.exoplayer.SeekParameters.EXACT)
        }
        if (currentPlaybackParameters != androidx.media3.common.PlaybackParameters.DEFAULT) {
            exoPlayer.playbackParameters = currentPlaybackParameters
        }

        exoPlayer.addAnalyticsListener(tracker)
        val initialSessionId = exoPlayer.audioSessionId
        if (initialSessionId != 0 && initialSessionId != androidx.media3.common.C.AUDIO_SESSION_ID_UNSET) {
            AudioEffectManager.init(initialSessionId)
        }
        exoPlayer.addAnalyticsListener(object :
            androidx.media3.exoplayer.analytics.AnalyticsListener {
            override fun onAudioSessionIdChanged(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                audioSessionId: Int
            ) {
                AudioEffectManager.init(audioSessionId)
            }
        })

        exoPlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // Only treat YouTube/YouTube Music URIs as YouTube tracks
                val currentItem = mainPlayer?.currentMediaItem
                val uri = currentItem?.localConfiguration?.uri
                val ytVideoId = extractYouTubeVideoId(uri)
                val itemTitle = currentItem?.mediaMetadata?.title?.toString()
                val itemArtist = currentItem?.mediaMetadata?.artist?.toString()
                var willAutoRetry = false
                var errorSource = uri?.scheme
                if (ytVideoId != null) {
                    streamUrlCache.remove(ytVideoId)
                    com.musicplayer.lytrix.storage.SongAudioCacheManager.evictResourceForError(
                        context = this@PlaybackService,
                        uri = uri,
                        customKey = currentItem?.localConfiguration?.customCacheKey,
                    )
                    val failedEngine = streamEngineMap.remove(ytVideoId)
                    val failedClient = streamClientMap.remove(ytVideoId)
                    errorSource = failedEngine ?: uri?.scheme
                    android.util.Log.d(
                        "PlaybackService",
                        "Removed broken URL from cache for ytVideoId=$ytVideoId (engine: $failedEngine, client: $failedClient, error: ${error.message})"
                    )
                    com.musicplayer.lytrix.crash.CrashHandler.recordPlaybackError(
                        context = this@PlaybackService,
                        stage = "exo_audio_error",
                        title = itemTitle,
                        trackId = ytVideoId,
                        source = failedEngine ?: uri?.scheme,
                        detail = "${error.errorCodeName}: ${error.message.orEmpty()}",
                        error = error,
                    )

                    val cause = error.cause
                    if (cause is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException && cause.responseCode == 403) {
                        if (failedEngine == "INNERTUBEX") {
                            willAutoRetry = true
                            if (!failedClient.isNullOrBlank()) {
                                com.musicplayer.lytrix.utils.InnerTubeXPlayer.markStreamClientFailed(ytVideoId, failedClient)
                            }
                            val retries = (innerTubeX403Retries[ytVideoId] ?: 0) + 1
                            innerTubeX403Retries[ytVideoId] = retries
                            if (retries >= 2 || failedClient.isNullOrBlank()) {
                                innerTubeXBlacklist[ytVideoId] = System.currentTimeMillis()
                                innerTubeX403Retries.remove(ytVideoId)
                                android.util.Log.d("PlaybackService", "Blacklisted InnerTubeX for ytVideoId=$ytVideoId after $retries 403s. Auto-retrying with NewPipe...")
                            } else {
                                android.util.Log.d("PlaybackService", "Marked InnerTubeX client=$failedClient failed for $ytVideoId (retry $retries). Auto-retrying...")
                            }
                            serviceScope.launch {
                                kotlinx.coroutines.withContext(Dispatchers.IO) {
                                    kotlinx.coroutines.withTimeoutOrNull(2_500L) {
                                        runCatching { com.musicplayer.lytrix.utils.InnerTubeXPlayer.refreshAfterStreamRejection() }
                                    }
                                }
                                mainPlayer?.let { player ->
                                    player.prepare()
                                    player.play()
                                }
                            }
                        } else if (failedEngine == "NEWPIPE") {
                            willAutoRetry = true
                            newPipeBlacklist[ytVideoId] = System.currentTimeMillis()
                            android.util.Log.d("PlaybackService", "Blacklisted NewPipe for ytVideoId=$ytVideoId due to 403. Auto-retrying with YTPlayerUtils...")
                            mainPlayer?.let { player ->
                                player.prepare()
                                player.play()
                            }
                        } else {
                            if (failedEngine == "YTPLAYERUTILS") {
                                serviceScope.launch(Dispatchers.IO) {
                                    runCatching { com.musicplayer.lytrix.utils.cipher.CipherDeobfuscator.onStreamRejected() }
                                }
                            }
                            android.util.Log.e("PlaybackService", "403 occurred on engine $failedEngine. Stopping retry loop.")
                        }
                    }
                } else {
                    android.util.Log.w("PlaybackService", "onPlayerError: could not get ytVideoId from URI=$uri (${error.errorCodeName})")
                    com.musicplayer.lytrix.crash.CrashHandler.recordPlaybackError(
                        context = this@PlaybackService,
                        stage = "exo_player_error",
                        title = itemTitle,
                        source = uri?.scheme,
                        detail = "${error.errorCodeName}: ${error.message.orEmpty()}",
                        error = error,
                    )
                    com.musicplayer.lytrix.storage.SongAudioCacheManager.evictResourceForError(
                        context = this@PlaybackService,
                        uri = uri,
                        customKey = currentItem?.localConfiguration?.customCacheKey,
                    )
                    val isRadioItem = currentItem?.mediaMetadata?.extras?.getString(NotificationLikeHelper.EXTRA_MEDIA_TYPE) == "RADIO" ||
                        currentItem?.mediaMetadata?.extras?.getString(NotificationLikeHelper.EXTRA_FILE_PATH) == "ONLINE_RADIO"
                    val radioRetryHandled = isRadioItem && currentItem != null &&
                        (onRadioPlaybackError?.invoke(
                            currentItem.mediaId,
                            uri?.toString().orEmpty(),
                            "${error.errorCodeName}: ${error.message.orEmpty()}"
                        ) == true)
                    if (radioRetryHandled) {
                        willAutoRetry = true
                    }
                    val isAudioSinkError =
                        error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                            error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED
                    val now = System.currentTimeMillis()
                    if (!willAutoRetry && isAudioSinkError && now - lastAudioRecoveryMs > 2500L) {
                        willAutoRetry = true
                        lastAudioRecoveryMs = now
                        mainPlayer?.let { player ->
                            val resumePos = player.currentPosition.coerceAtLeast(0L)
                            if (currentPlaybackParameters != androidx.media3.common.PlaybackParameters.DEFAULT) {
                                currentPlaybackParameters = androidx.media3.common.PlaybackParameters.DEFAULT
                                player.playbackParameters = currentPlaybackParameters
                            }
                            if (resumePos > 0L) player.seekTo(resumePos)
                            player.prepare()
                            if (player.playWhenReady) player.play()
                        }
                    }
                }
                if (!willAutoRetry && currentItem != null) {
                    val mediaId = currentItem.mediaId
                    val uriScheme = uri?.scheme?.lowercase().orEmpty()
                    val isRemoteStream = uriScheme == "http" || uriScheme == "https" || ytVideoId != null
                    val httpCode = (error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode
                    val prevAttempts = transientRetryCounts[mediaId] ?: 0
                    val decision = PlaybackRecoveryPolicy.decide(
                        errorCode = error.errorCode,
                        httpResponseCode = httpCode,
                        isOnline = isNetworkAvailableNow(),
                        previousAttempts = prevAttempts,
                        isStreamableRemoteTrack = isRemoteStream,
                    )
                    val resumePos = (mainPlayer?.currentPosition ?: 0L).coerceAtLeast(0L)
                    when (decision.action) {
                        RecoveryAction.RETRY_WITH_BACKOFF -> {
                            willAutoRetry = true
                            transientRetryCounts[mediaId] = decision.attempt
                            android.util.Log.d(
                                "PlaybackService",
                                "Transient playback error (${error.errorCodeName}) — retry #${decision.attempt} in ${decision.delayMs}ms at ${resumePos}ms",
                            )
                            scheduleBackoffRecovery(mediaId, resumePos, decision.delayMs)
                        }
                        RecoveryAction.WAIT_FOR_NETWORK -> {
                            willAutoRetry = true
                            android.util.Log.d(
                                "PlaybackService",
                                "Offline during playback ($mediaId) — waiting for network to auto-resume at ${resumePos}ms",
                            )
                            registerNetworkResumeCallback(mediaId, resumePos)
                        }
                        RecoveryAction.GIVE_UP -> Unit
                    }
                }
                if (!willAutoRetry) {
                    val autoSkip = prefs.getBoolean(PlaybackAndLocalePreferences.KEY_AUTO_SKIP_ON_ERROR, false)
                    val player = mainPlayer
                    if (autoSkip && player != null && player.hasNextMediaItem() && consecutiveAutoSkips < 3) {
                        consecutiveAutoSkips++
                        android.util.Log.d(
                            "PlaybackService",
                            "Auto-skipping broken track (#$consecutiveAutoSkips): ${itemTitle.orEmpty()}",
                        )
                        mainHandler.post {
                            runCatching {
                                if (player.hasNextMediaItem()) {
                                    player.seekToNextMediaItem()
                                    player.prepare()
                                    player.play()
                                }
                            }
                        }
                        return
                    }
                    emitPlaybackError(
                        com.musicplayer.lytrix.ui.player.PlaybackErrorEvent.fromException(
                            title = itemTitle,
                            artist = itemArtist,
                            source = errorSource,
                            error = error,
                        )
                    )
                }
            }

            override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
                currentPlaybackParameters = playbackParameters
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    consecutiveAutoSkips = 0
                    clearPendingBluetoothResume()
                    pauseOnMuteController.cancelResume()
                    ensureExplicitlyStarted()
                    clearPlaybackError()
                    overlapPlayer?.play()
                    reportCurrentYouTubePlaybackIfNeeded()
                } else {
                    overlapPlayer?.pause()
                }
                updatePlaybackWakeLock()
                currentDreamSnapshot()
                com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(this@PlaybackService)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && mainPlayer?.playWhenReady == true) {
                    reportCurrentYouTubePlaybackIfNeeded()
                }
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                clearPendingBluetoothResume()
                pauseOnMuteController.cancelResume()
                lastReportedPlaybackMediaKey = null
                clearPendingRecovery(resetRetryKey = mediaItem?.mediaId)
                val triggeredByCrossfade = crossfadeTriggeringSeek
                crossfadeTriggeringSeek = false
                if (!triggeredByCrossfade && overlapPlayer != null) {
                    crossfadeCleanupJob?.cancel()
                    crossfadeCleanupJob = null
                    isCrossfading = false
                    overlapEqProcessor?.let {
                        LytrixEqualizerService.removeAudioProcessor(it)
                        overlapEqProcessor = null
                    }
                    overlapPlayer?.stop()
                    overlapPlayer?.release()
                    overlapPlayer = null
                }
                clearPlaybackError()
                _liveRadioMetadataFlow.value = com.musicplayer.lytrix.feature.radio.LiveRadioStreamMetadata()
                silenceSkipJob?.cancel()
                mainSilenceProcessor.resetTracking()
                mainNormalizationProcessor.resetAdaptiveState()
                updateMainNormalizationForCurrentItem()
                if (mainPlayer?.isPlaying == true) {
                    reportCurrentYouTubePlaybackIfNeeded()
                }
                loadSponsorBlockForCurrentTrack()
                scheduleNextTrackPreload()
                refreshNotificationButtons()
                currentDreamSnapshot()
                com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(this@PlaybackService)
            }

            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
                val item = mainPlayer?.currentMediaItem ?: return
                val isRadioItem = item.mediaMetadata.extras?.getString(NotificationLikeHelper.EXTRA_MEDIA_TYPE) == "RADIO" ||
                    item.mediaMetadata.extras?.getString(NotificationLikeHelper.EXTRA_FILE_PATH) == "ONLINE_RADIO"
                if (!isRadioItem) return
                val streamTitle = mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: return
                val stationTitle = item.mediaMetadata.title?.toString().orEmpty()
                if (streamTitle.equals(stationTitle, ignoreCase = true)) return
                val parsed = com.musicplayer.lytrix.feature.radio.liveRadioStreamMetadata(
                    title = streamTitle,
                    rawMetadata = streamTitle
                )
                _liveRadioMetadataFlow.value = parsed
            }

            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val item = mainPlayer?.currentMediaItem
                val mediaKey = item?.localConfiguration?.uri?.toString() ?: item?.mediaId
                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_AUDIO && group.isSelected) {
                        for (i in 0 until group.length) {
                            if (group.isTrackSelected(i)) {
                                captureReplayGainMetadata(mediaKey, group.getTrackFormat(i).metadata)
                            }
                        }
                    }
                }
                updateMainNormalizationForCurrentItem()
            }

            override fun onMetadata(metadata: androidx.media3.common.Metadata) {
                val item = mainPlayer?.currentMediaItem
                val mediaKey = item?.localConfiguration?.uri?.toString() ?: item?.mediaId
                captureReplayGainMetadata(mediaKey, metadata)
                updateMainNormalizationForCurrentItem()
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                scheduleNextTrackPreload()
                refreshNotificationButtons()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                if (prefs.getBoolean(PlaybackAndLocalePreferences.KEY_REMEMBER_SHUFFLE_REPEAT, true)) {
                    PlaybackAndLocalePreferences.setSavedShuffleMode(this@PlaybackService, shuffleModeEnabled)
                }
                scheduleNextTrackPreload()
                refreshNotificationButtons()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                if (prefs.getBoolean(PlaybackAndLocalePreferences.KEY_REMEMBER_SHUFFLE_REPEAT, true)) {
                    PlaybackAndLocalePreferences.setSavedRepeatMode(this@PlaybackService, repeatMode)
                }
                scheduleNextTrackPreload()
                refreshNotificationButtons()
            }
        })

        mainPlayer = exoPlayer
        activeInstance = this
        preferredAudioDevice?.let { exoPlayer.setPreferredAudioDevice(it) }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                action = ACTION_OPEN_NOW_PLAYING
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cmdToggleLike = SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY)
        val cmdToggleRepeat = SessionCommand(ACTION_TOGGLE_REPEAT, Bundle.EMPTY)
        val cmdToggleShuffle = SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY)
        val cmdQuickAdd = SessionCommand(ACTION_QUICK_ADD, Bundle.EMPTY)

        val wrapper = SessionForwardingPlayer(exoPlayer)
        sessionPlayerWrapper = wrapper

        mediaSession = MediaLibrarySession.Builder(this, wrapper, object : MediaLibrarySession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                    .add(cmdToggleLike)
                    .add(cmdToggleRepeat)
                    .add(cmdToggleShuffle)
                    .add(cmdQuickAdd)
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(commands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                val player = mainPlayer
                when (customCommand.customAction) {
                    ACTION_TOGGLE_LIKE -> {
                        val item = player?.currentMediaItem
                        serviceScope.launch(Dispatchers.IO) {
                            NotificationLikeHelper.toggleMediaItemLike(this@PlaybackService, item)
                            kotlinx.coroutines.withContext(Dispatchers.Main) {
                                refreshNotificationButtons()
                            }
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_TOGGLE_REPEAT -> {
                        if (player != null) {
                            player.repeatMode = when (player.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_TOGGLE_SHUFFLE -> {
                        if (player != null) {
                            player.shuffleModeEnabled = !player.shuffleModeEnabled
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_QUICK_ADD -> {
                        val item = player?.currentMediaItem
                        serviceScope.launch(Dispatchers.IO) {
                            val outcome = automotiveLibrary.quickAddMediaItemToConfiguredPlaylist(item)
                            kotlinx.coroutines.withContext(Dispatchers.Main) {
                                android.widget.Toast.makeText(
                                    this@PlaybackService,
                                    outcome.message,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                                notifyAutomotiveLibraryChildrenChanged()
                                refreshNotificationButtons()
                            }
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }

            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<androidx.media3.common.MediaItem>> = launchFuture {
                val rootItem = automotiveLibrary.item(com.musicplayer.lytrix.car.AutomotiveMediaIds.ROOT)
                if (rootItem != null) {
                    LibraryResult.ofItem(rootItem, params)
                } else {
                    LibraryResult.ofError(SessionError.ERROR_UNKNOWN)
                }
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<ImmutableList<androidx.media3.common.MediaItem>>> = launchFuture {
                val items = automotiveLibrary.children(parentId, page, pageSize)
                LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
            }

            override fun onGetItem(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                mediaId: String,
            ): ListenableFuture<LibraryResult<androidx.media3.common.MediaItem>> = launchFuture {
                val found = automotiveLibrary.item(mediaId)
                if (found != null) {
                    LibraryResult.ofItem(found, null)
                } else {
                    LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                }
            }

            override fun onSearch(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<Void>> = launchFuture {
                val songs = automotiveLibrary.searchSongs(query)
                session.notifySearchResultChanged(browser, query, songs.size, params)
                LibraryResult.ofVoid(params)
            }

            override fun onGetSearchResult(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<ImmutableList<androidx.media3.common.MediaItem>>> = launchFuture {
                val items = automotiveLibrary.getSearchResultItems(query, page, pageSize)
                LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
            }

            override fun onSetMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<androidx.media3.common.MediaItem>,
                startIndex: Int,
                startPositionMs: Long,
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                val isInternalOrPreResolved = controller.packageName == packageName ||
                    (mediaItems.isNotEmpty() && mediaItems.all {
                        it.localConfiguration?.uri != null &&
                            !it.mediaId.startsWith(com.musicplayer.lytrix.car.AutomotiveMediaIds.SONG_PREFIX)
                    })
                if (isInternalOrPreResolved) {
                    return super.onSetMediaItems(mediaSession, controller, mediaItems, startIndex, startPositionMs)
                }
                if (isListenTogetherGuestLocked) {
                    return Futures.immediateFailedFuture(
                        UnsupportedOperationException("Guest playback is locked in Listen Together")
                    )
                }
                return launchFuture {
                    val queue = automotiveLibrary.resolveSetMediaItems(mediaItems, startIndex)
                        ?: throw IllegalStateException("No playable items found")
                    val resolvedItems = queue.songs.map { automotiveLibrary.toPlayableMediaItem(it) }
                    if (resolvedItems.isEmpty()) {
                        throw IllegalStateException("Resolved queue is empty")
                    }
                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                        mainPlayer?.shuffleModeEnabled = queue.shuffle
                    }
                    val safeIndex = queue.startIndex.coerceIn(0, resolvedItems.lastIndex)
                    val safePos = if (startPositionMs != C.TIME_UNSET && startPositionMs > 0L) startPositionMs else 0L
                    MediaSession.MediaItemsWithStartPosition(resolvedItems, safeIndex, safePos)
                }
            }

            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<androidx.media3.common.MediaItem>,
            ): ListenableFuture<MutableList<androidx.media3.common.MediaItem>> {
                val isInternalOrPreResolved = controller.packageName == packageName ||
                    (mediaItems.isNotEmpty() && mediaItems.all {
                        it.localConfiguration?.uri != null &&
                            !it.mediaId.startsWith(com.musicplayer.lytrix.car.AutomotiveMediaIds.SONG_PREFIX)
                    })
                if (isInternalOrPreResolved) {
                    return super.onAddMediaItems(mediaSession, controller, mediaItems)
                }
                if (isListenTogetherGuestLocked) {
                    return Futures.immediateFuture(mutableListOf())
                }
                return launchFuture {
                    automotiveLibrary.resolveAddMediaItems(mediaItems).toMutableList()
                }
            }

            override fun onPlaybackResumption(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = launchFuture {
                val lastSongId = prefs.getString("last_song_id", null)?.takeIf { it.isNotBlank() }
                val seedId = lastSongId ?: com.musicplayer.lytrix.car.AutomotiveMediaIds.HOME
                val queue = automotiveLibrary.resolveSetMediaItems(
                    mediaItems = listOf(
                        androidx.media3.common.MediaItem.Builder().setMediaId(seedId).build()
                    ),
                    startIndex = 0,
                ) ?: automotiveLibrary.resolveSetMediaItems(
                    mediaItems = listOf(
                        androidx.media3.common.MediaItem.Builder()
                            .setMediaId(com.musicplayer.lytrix.car.AutomotiveMediaIds.HOME)
                            .build()
                    ),
                    startIndex = 0,
                ) ?: throw IllegalStateException("Nothing available to resume")
                val resolvedItems = queue.songs.map { automotiveLibrary.toPlayableMediaItem(it) }
                MediaSession.MediaItemsWithStartPosition(
                    resolvedItems,
                    queue.startIndex.coerceIn(0, resolvedItems.lastIndex),
                    0L,
                )
            }
        })
            .setBitmapLoader(CoilBitmapLoader.createSessionBitmapLoader(this, serviceScope))
            .setSessionActivity(sessionActivityIntent)
            .build()

        refreshNotificationButtons()

        startPlaybackMonitor()
        scheduleNextTrackPreload()
        com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(this, immediate = true)
    }

    private fun <T> launchFuture(block: suspend () -> T): ListenableFuture<T> {
        val future = SettableFuture.create<T>()
        serviceScope.launch(Dispatchers.IO) {
            try {
                future.set(block())
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }

    fun notifyAutomotiveLibraryChildrenChanged() {
        val session = mediaSession ?: return
        val params = LibraryParams.Builder().build()
        session.notifyChildrenChanged(com.musicplayer.lytrix.car.AutomotiveMediaIds.ROOT, Int.MAX_VALUE, params)
        session.notifyChildrenChanged(com.musicplayer.lytrix.car.AutomotiveMediaIds.COLLECTIONS, Int.MAX_VALUE, params)
        session.notifyChildrenChanged(com.musicplayer.lytrix.car.AutomotiveMediaIds.PINNED_PLAYLISTS, Int.MAX_VALUE, params)
        session.notifyChildrenChanged(com.musicplayer.lytrix.car.AutomotiveMediaIds.PLAYLISTS, Int.MAX_VALUE, params)
    }

    private var notificationButtonsJob: Job? = null

    fun refreshNotificationButtons() {
        val session = mediaSession ?: return
        val player = mainPlayer ?: return
        val item = player.currentMediaItem
        val repeatMode = player.repeatMode
        val shuffleEnabled = player.shuffleModeEnabled

        notificationButtonsJob?.cancel()
        notificationButtonsJob = serviceScope.launch {
            val isLiked = kotlinx.coroutines.withContext(Dispatchers.IO) {
                NotificationLikeHelper.isMediaItemLiked(this@PlaybackService, item)
            }
            if (!isActive) return@launch
            val likeButton = CommandButton.Builder(
                if (isLiked) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
            )
                .setCustomIconResId(
                    if (isLiked) R.drawable.ic_notification_heart else R.drawable.ic_notification_heart_outline
                )
                .setDisplayName(
                    getString(
                        if (isLiked) R.string.notification_action_unlike else R.string.notification_action_like
                    )
                )
                .setSessionCommand(SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY))
                .setSlots(CommandButton.SLOT_BACK_SECONDARY, CommandButton.SLOT_OVERFLOW)
                .setEnabled(item != null)
                .build()

            val repeatButton = CommandButton.Builder(
                when (repeatMode) {
                    Player.REPEAT_MODE_ALL -> CommandButton.ICON_REPEAT_ALL
                    Player.REPEAT_MODE_ONE -> CommandButton.ICON_REPEAT_ONE
                    else -> CommandButton.ICON_REPEAT_OFF
                }
            )
                .setCustomIconResId(
                    when (repeatMode) {
                        Player.REPEAT_MODE_ALL -> R.drawable.ic_notification_repeat_all
                        Player.REPEAT_MODE_ONE -> R.drawable.ic_notification_repeat_one
                        else -> R.drawable.ic_notification_repeat_off
                    }
                )
                .setDisplayName(
                    getString(
                        when (repeatMode) {
                            Player.REPEAT_MODE_ALL -> R.string.notification_action_repeat_all
                            Player.REPEAT_MODE_ONE -> R.string.notification_action_repeat_one
                            else -> R.string.notification_action_repeat_off
                        }
                    )
                )
                .setSessionCommand(SessionCommand(ACTION_TOGGLE_REPEAT, Bundle.EMPTY))
                .setSlots(CommandButton.SLOT_FORWARD_SECONDARY, CommandButton.SLOT_OVERFLOW)
                .setEnabled(item != null)
                .build()

            val shuffleButton = CommandButton.Builder(
                if (shuffleEnabled) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF
            )
                .setCustomIconResId(
                    if (shuffleEnabled) R.drawable.ic_notification_shuffle_on else R.drawable.ic_notification_shuffle_off
                )
                .setDisplayName(getString(R.string.notification_action_shuffle))
                .setSessionCommand(SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY))
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .setEnabled(item != null)
                .build()

            val buttons = buildList {
                add(likeButton)
                add(repeatButton)
                add(shuffleButton)
                if (item != null) {
                    val itemExtras = item.mediaMetadata.extras
                    val filePath = itemExtras?.getString(NotificationLikeHelper.EXTRA_FILE_PATH)
                    val uriString = itemExtras?.getString(NotificationLikeHelper.EXTRA_URI)
                        ?: item.localConfiguration?.uri?.toString().orEmpty()
                    val mediaType = itemExtras?.getString(NotificationLikeHelper.EXTRA_MEDIA_TYPE)
                    val isLiveRadio = filePath == com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH ||
                        mediaType.equals(com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE, ignoreCase = true)
                    val isOnlineTrack = NotificationLikeHelper.isOnlineSource(filePath, uriString)
                    val activeQuickAdd = com.musicplayer.lytrix.car.AndroidAutoSettings
                        .getConfig(this@PlaybackService)
                        .quickAddTargetForTrack(
                            isOnlineTrack = isOnlineTrack,
                            isLiveRadio = isLiveRadio,
                        )
                    if (activeQuickAdd != null) {
                        add(
                            CommandButton.Builder(CommandButton.ICON_PLAYLIST_ADD)
                                .setCustomIconResId(R.drawable.ic_notification_playlist_add)
                                .setDisplayName("Quick add")
                                .setSessionCommand(SessionCommand(ACTION_QUICK_ADD, Bundle.EMPTY))
                                .setSlots(CommandButton.SLOT_OVERFLOW)
                                .setEnabled(true)
                                .build()
                        )
                    }
                }
            }
            session.setMediaButtonPreferences(ImmutableList.copyOf(buttons))
        }
    }

    private fun startPlaybackMonitor() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            var widgetSyncElapsedMs = 0L
            while (isActive) {
                val player = mainPlayer ?: break

                if (player.isPlaying) {
                    widgetSyncElapsedMs += 200L
                    if (widgetSyncElapsedMs >= 15_000L) {
                        widgetSyncElapsedMs = 0L
                        com.musicplayer.lytrix.widget.LytrixWidgetUpdater.scheduleUpdate(this@PlaybackService)
                    }
                } else {
                    widgetSyncElapsedMs = 0L
                }

                if (prefs.getBoolean("sponsorblock_enabled", false) && player.isPlaying) {
                    val currentVid = sponsorSegmentsVideoId
                    val segments = activeSponsorSegments
                    if (currentVid != null && currentVid == activeMainVideoId && segments.isNotEmpty()) {
                        val pos = player.currentPosition
                        val dur = player.duration
                        for (seg in segments) {
                            val key = "$currentVid:${seg.category}:${seg.startMs}:${seg.endMs}"
                            if (key !in skippedSponsorKeys && pos >= seg.startMs && pos < seg.endMs - 400L) {
                                skippedSponsorKeys.add(key)
                                val targetPos = if (dur > 0L) {
                                    seg.endMs.coerceAtMost((dur - 250L).coerceAtLeast(0L))
                                } else {
                                    seg.endMs
                                }
                                player.seekTo(targetPos)
                                if (prefs.getBoolean("sponsorblock_show_toast", false)) {
                                    android.widget.Toast.makeText(
                                        this@PlaybackService,
                                        "Skipped ${SponsorBlockManager.categoryDisplayName(seg.category)}",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                                break
                            }
                        }
                    }
                }

                val crossfadeEnabled = prefs.getBoolean("crossfade", false)

                if (shouldTriggerCrossfade(
                        crossfadeEnabled = crossfadeEnabled,
                        isPlaying = player.isPlaying,
                        isCrossfading = isCrossfading,
                        repeatMode = player.repeatMode,
                        hasNextMediaItem = player.hasNextMediaItem(),
                        pauseAtEndOfMediaItems = player.pauseAtEndOfMediaItems,
                    )
                ) {
                    val durationSec = prefs.getFloat("crossfade_duration", 4f)
                    val crossfadeMs = (durationSec * 1000).toLong()
                    val remainingTime = player.duration - player.currentPosition

                    if (remainingTime > 100 && remainingTime <= crossfadeMs) {
                        triggerOverlappingCrossfade(remainingTime)
                    }
                }
                delay(200)
            }
        }
    }

    private fun triggerOverlappingCrossfade(remainingTimeMs: Long) {
        val player = mainPlayer ?: return
        isCrossfading = true

        val currentItem = player.currentMediaItem
        val currentPos = player.currentPosition

        if (currentItem != null) {
            val overlapNorm = VolumeNormalizationAudioProcessor()
            val overlapEq = CustomEqualizerAudioProcessor()
            val overlapSilence = SilenceDetectorAudioProcessor(onLongSilence = {})
            overlapEqProcessor?.let { LytrixEqualizerService.removeAudioProcessor(it) }
            overlapEqProcessor = overlapEq
            LytrixEqualizerService.addAudioProcessor(overlapEq)
            applyNormalizationToProcessor(
                overlapNorm,
                extractYouTubeVideoId(currentItem.localConfiguration?.uri),
                currentItem.localConfiguration?.uri?.toString() ?: currentItem.mediaId
            )

            overlapPlayer = ExoPlayer.Builder(this@PlaybackService)
                .setTrackSelector(createAudioOnlyTrackSelector())
                .setMediaSourceFactory(mediaSourceFactory) // 🔥 ওভারল্যাপ প্লেয়ারেও ব্রাউজার সোর্স এড করা হলো!
                .setRenderersFactory(createRenderersFactory(overlapNorm, overlapEq, overlapSilence))
                .setAudioAttributes(audioAttributes, false)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build().apply {
                    skipSilenceEnabled = prefs.getBoolean("skip_silence", false)
                    playbackParameters = currentPlaybackParameters
                    setMediaItem(currentItem)
                    seekTo(currentPos)
                    volume = 1f
                    preferredAudioDevice?.let { setPreferredAudioDevice(it) }
                    prepare()
                    playWhenReady = true
                }
        }

        player.volume = 1f
        crossfadeTriggeringSeek = true
        player.seekToNext()

        crossfadeCleanupJob?.cancel()
        crossfadeCleanupJob = serviceScope.launch {
            delay(remainingTimeMs)
            overlapEqProcessor?.let {
                LytrixEqualizerService.removeAudioProcessor(it)
                overlapEqProcessor = null
            }
            overlapPlayer?.stop()
            overlapPlayer?.release()
            overlapPlayer = null

            delay(1000)
            isCrossfading = false
        }
    }

    @Volatile
    private var isServiceExplicitlyStarted = false

    private fun ensureExplicitlyStarted() {
        if (isServiceExplicitlyStarted) return
        runCatching {
            startService(Intent(this, PlaybackService::class.java))
            isServiceExplicitlyStarted = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == com.musicplayer.lytrix.car.AndroidAutoSettings.ACTION_REFRESH_AUTOMOTIVE_LIBRARY) {
            notifyAutomotiveLibraryChildrenChanged()
            refreshNotificationButtons()
            return if (::prefs.isInitialized && prefs.getBoolean("stop_music_on_task_clear", false)) {
                START_NOT_STICKY
            } else {
                START_STICKY
            }
        }
        val stopMusicOnClear = ::prefs.isInitialized && prefs.getBoolean("stop_music_on_task_clear", false)
        if (intent == null && stopMusicOnClear) {
            stopSelf()
            return START_NOT_STICKY
        }
        isServiceExplicitlyStarted = true
        super.onStartCommand(intent, flags, startId)
        return if (stopMusicOnClear) START_NOT_STICKY else START_STICKY
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        val stopMusicOnClear = ::prefs.isInitialized && prefs.getBoolean("stop_music_on_task_clear", false)
        val keepAlive = shouldKeepPlaybackAliveOnTaskRemoved(
            stopMusicOnClear = stopMusicOnClear,
            playWhenReady = mainPlayer?.playWhenReady == true,
            isPlaying = mainPlayer?.isPlaying == true,
            isCrossfading = isCrossfading,
            isVideoAudioActive = is1to1VideoAudioActive || serviceVideoModeActive,
        )
        val shouldCleanRoom = stopMusicOnClear || !keepAlive
        if (shouldCleanRoom) {
            try {
                // 🔒 5-Minute Grace with Instant Abandonment Cleanup:
                // সোয়াইপ করলে এই মেম্বার সাথে সাথে online = false (Away 💤) হয়ে যাবে
                // যদি রুমে অন্য অন্তত ১ জনও অনলাইনে থাকে → রুম ডিলিট হবে না
                // যদি রুমের সবাই অ্যাপ কিল করে দেয় (০ জন অনলাইন) → সাথে সাথে রুম মুছে যাবে
                val sessionPrefs = getSharedPreferences("listen_together_session", Context.MODE_PRIVATE)
                val currentRoomCode = sessionPrefs.getString("current_room_code", null)
                val deviceId = sessionPrefs.getString("device_id", null)
                val dbUrl = "https://lytrix-player-default-rtdb.asia-southeast1.firebasedatabase.app"
                if (!currentRoomCode.isNullOrBlank() && !deviceId.isNullOrBlank()) {
                    val db = com.google.firebase.database.FirebaseDatabase.getInstance(dbUrl)
                    val roomRef = db.getReference("ListenTogetherRooms").child(currentRoomCode)
                    val membersRef = roomRef.child("members")

                    // ১. নিজেকে অফলাইন (Away 💤) হিসেবে মার্ক করো
                    membersRef.child(deviceId).child("online").setValue(false)

                    // ২. চেক করো অন্য কোনো মেম্বার এখনো অনলাইনে আছে কি না (অ্যাসিঙ্ক IO-তে, মেইন থ্রেড ব্লক না করে)
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            membersRef.get().addOnCompleteListener { snapTask ->
                                try {
                                    if (snapTask.isSuccessful) {
                                        val snapshot = snapTask.result
                                        var hasOtherOnlineMember = false
                                        if (snapshot != null && snapshot.exists()) {
                                            for (child in snapshot.children) {
                                                val mId = child.key ?: continue
                                                if (mId != deviceId) {
                                                    val isOnline = child.child("online").getValue(Boolean::class.java) ?: false
                                                    if (isOnline) {
                                                        hasOtherOnlineMember = true
                                                        break
                                                    }
                                                }
                                            }
                                        }
                                        if (!hasOtherOnlineMember) {
                                            roomRef.removeValue()
                                            db.getReference("ListenTogetherVoices").child(currentRoomCode).removeValue()
                                            sessionPrefs.edit().clear().apply()
                                        }
                                    }
                                } catch (_: Throwable) {}
                            }
                        } catch (_: Throwable) {}
                    }
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
        if (stopMusicOnClear) {
            runCatching {
                is1to1VideoAudioActive = false
                serviceVideoModeActive = false
                activeVideoSongId = null
                serviceVideoTrackDisabledInBackground = false
                detach1to1VideoListenerOnly()
                serviceVideoPlayer?.playWhenReady = false
                serviceVideoPlayer?.pause()
                serviceVideoPlayer?.release()
                serviceVideoPlayer = null
                activeVideoPlayerRef = null
                overlapPlayer?.stop()
                overlapPlayer?.release()
                overlapPlayer = null
                mainPlayer?.playWhenReady = false
                mainPlayer?.pause()
                mainPlayer?.stop()
            }
            runCatching {
                if (playbackWakeLock?.isHeld == true) playbackWakeLock?.release()
            }
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
            }
            stopSelf()
            return
        }
        if (keepAlive) {
            ensureExplicitlyStarted()
            updatePlaybackWakeLock()
            return
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        volumeObserver?.let { obs -> runCatching { contentResolver.unregisterContentObserver(obs) } }
        volumeObserver = null
        btAudioDeviceCallback?.let { cb -> runCatching { audioManagerRef?.unregisterAudioDeviceCallback(cb) } }
        btAudioDeviceCallback = null
        clearPendingBluetoothResume()
        connectedBtOutputIds.clear()
        audioManagerRef = null
        runCatching {
            if (playbackWakeLock?.isHeld == true) playbackWakeLock?.release()
        }
        playbackWakeLock = null
        monitorJob?.cancel()
        preloadJob?.cancel()
        silenceSkipJob?.cancel()
        sponsorBlockJob?.cancel()
        clearPendingRecovery()
        transientRetryCounts.clear()
        serviceScope.cancel()
        LytrixEqualizerService.removeAudioProcessor(mainEqProcessor)
        LytrixEqualizerService.removeAudioProcessor(videoEqProcessor)
        overlapEqProcessor?.let {
            LytrixEqualizerService.removeAudioProcessor(it)
            overlapEqProcessor = null
        }
        is1to1VideoAudioActive = false
        serviceVideoModeActive = false
        activeVideoSongId = null
        serviceVideoTrackDisabledInBackground = false
        detach1to1VideoListenerOnly()
        AudioEffectManager.release()
        serviceVideoPlayer?.release()
        serviceVideoPlayer = null
        activeVideoPlayerRef = null
        overlapPlayer?.release()
        overlapPlayer = null
        sessionPlayerWrapper = null
        mediaSession?.let { session ->
            session.player.release()
            session.release()
            mediaSession = null
        }
        if (activeInstance === this) {
            activeInstance = null
            liveAudioLevel = 0f
        }
        mainPlayer = null
        com.musicplayer.lytrix.storage.SongAudioCacheManager.release()
        super.onDestroy()
    }
}