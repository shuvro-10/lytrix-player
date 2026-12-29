@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.musicplayer.lytrix.ui.screens.videos

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Rational
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.musicplayer.lytrix.feature.video.VideoAspectMode
import com.musicplayer.lytrix.feature.video.VideoEnhanceConfig
import com.musicplayer.lytrix.feature.video.VideoPreferences
import com.musicplayer.lytrix.model.Video
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.VideosViewModel
import com.musicplayer.lytrix.ui.theme.LocalAccentColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ActiveVideoSheet {
    NONE,
    ENHANCE,
    AUDIO,
    SUBTITLES,
    SETTINGS_SPEED,
    SETTINGS_CONTROLS,
    SETTINGS_MORE,
    UP_NEXT,
}

/**
 * Local Video Player combining:
 * - Next Player 1:1 Player UI (ControlsTopView, 3-button ControlsMiddleView,
 *   ControlsBottomView + split MaterialYouSlider seekbar, VerticalProgressView, PlayerLockedControls)
 * - Nosved Player 1:1 Adaptive Portrait Bottom / Landscape Right-Side Sheets
 *   (Smart Enhance -100..+100, Audio & 200% Boost, Subtitles Tracks/Style/Sync, Settings Tabs, Up Next)
 * - Nosved gestures (double-tap, swipe brightness/volume/seek, long-press 2x, 2/3-finger tap, pinch zoom)
 */
@Composable
fun VideoPlayerFullscreen(
    video: Video,
    onClose: () -> Unit,
    onPlayAsAudio: (Video, Long) -> Unit,
    initialPositionMs: Long? = null,
    videosViewModel: VideosViewModel = viewModel(),
    playerViewModel: PlayerViewModel,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val gestureScope = rememberCoroutineScope()
    val accentColor = LocalAccentColor.current

    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxSystemVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    val cfg by VideoPreferences.observe(context).collectAsState()
    val appQueue by playerViewModel.currentQueueList.collectAsState()
    val baseVideosList by videosViewModel.videosList.collectAsState()

    val playlist by remember(appQueue, baseVideosList, video.id, video.folderPath) {
        derivedStateOf {
            when {
                video.id < 0 || baseVideosList.none { it.id == video.id } -> {
                    val qVideos = appQueue.filter { it.isVideo }.map { s ->
                        Video(
                            id = if (s.id < 0) s.id else -s.id,
                            title = s.title,
                            durationText = if (s.duration > 0L) VideosViewModel.formatDuration(s.duration) else "",
                            sizeText = "",
                            path = s.filePath.orEmpty(),
                            uriString = s.uriString,
                            dateModified = 0L,
                            durationMs = s.duration.coerceAtLeast(0L),
                        )
                    }
                    if (qVideos.any { it.id == video.id }) qVideos else listOf(video)
                }
                video.folderPath.isNotBlank() -> {
                    val folderItems = baseVideosList.filter { it.folderPath == video.folderPath }
                    if (folderItems.isNotEmpty()) folderItems else baseVideosList
                }
                else -> baseVideosList
            }
        }
    }

    var currentVideo by remember(video.id) { mutableStateOf(video) }
    val currentPlaylistRef by rememberUpdatedState(playlist)
    val currentVideoRef by rememberUpdatedState(currentVideo)
    val cfgRef by rememberUpdatedState(cfg)

    var isInPiPMode by remember { mutableStateOf(false) }
    var isControlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(video.durationMs.coerceAtLeast(0L)) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var isSpeedLocked2x by remember { mutableStateOf(false) }
    var isLongPressing2x by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var sessionOrientation by remember { mutableIntStateOf(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) }
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var isZooming by remember { mutableStateOf(false) }

    // Gesture HUD state
    var showBrightnessHud by remember { mutableStateOf(false) }
    var brightnessLevel by remember { mutableFloatStateOf(readInitialBrightness(activity)) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var volumeHudValue by remember { mutableIntStateOf(100) }
    var seekHudText by remember { mutableStateOf<String?>(null) }
    var seekHudIsForward by remember { mutableStateOf(true) }
    var toastHudText by remember { mutableStateOf<String?>(null) }
    var resumeBannerPositionMs by remember { mutableLongStateOf(0L) }

    // Scrubbing state
    var isUserScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }

    // Tracks & Active Sheet
    var audioTracks by remember { mutableStateOf<List<VideoTrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<VideoTrackOption>>(emptyList()) }
    var activeSheet by remember { mutableStateOf(ActiveVideoSheet.NONE) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Sleep Timer state (countdown seconds or end-of-video)
    var sleepTimerRemainingSec by remember { mutableStateOf<Int?>(null) }
    var sleepTimerEndOfVideo by remember { mutableStateOf(false) }
    val sleepTimerEndOfVideoRef by rememberUpdatedState(sleepTimerEndOfVideo)

    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    val cueHandler = remember { Handler(Looper.getMainLooper()) }

    val exoPlayer = remember(context) {
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setMediaCodecSelector(DolbyVisionFallbackCodecSelector)
        ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    val refreshTracks: () -> Unit = {
        audioTracks = extractVideoTracks(exoPlayer, C.TRACK_TYPE_AUDIO)
        subtitleTracks = extractVideoTracks(exoPlayer, C.TRACK_TYPE_TEXT)
    }

    val loadMediaForVideo: (Video, Long?) -> Unit = { target, explicitStartPosMs ->
        val startPos: Long
        val showResumeBanner: Boolean
        if (explicitStartPosMs != null && explicitStartPosMs > 0L) {
            startPos = explicitStartPosMs
            showResumeBanner = false
        } else {
            val resume = VideoPreferences.read(context).resumePositions[target.uriString]
            startPos = if (resume != null && resume.isMeaningful) resume.positionMs else 0L
            showResumeBanner = startPos > 0L
        }
        exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(target.uriString)), startPos)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        resumeBannerPositionMs = if (showResumeBanner) startPos else 0L
        zoomScale = 1f
        panX = 0f
        panY = 0f
    }

    val playRelativeVideo: (Int) -> Unit = { delta ->
        val items = currentPlaylistRef
        if (items.size > 1) {
            val idx = items.indexOfFirst { it.id == currentVideoRef.id }
            if (idx >= 0) {
                val targetIdx = (idx + delta + items.size) % items.size
                val next = items[targetIdx]
                VideoPreferences.saveResumePosition(context, currentVideoRef.uriString, exoPlayer.currentPosition, exoPlayer.duration)
                currentVideo = next
                loadMediaForVideo(next, null)
            }
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val currentPos = exoPlayer.currentPosition
            val subMime = when (uri.toString().substringAfterLast('.', "").lowercase(Locale.ROOT)) {
                "vtt" -> MimeTypes.TEXT_VTT
                "ass", "ssa" -> MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(currentVideo.uriString))
                .setSubtitleConfigurations(
                    listOf(
                        MediaItem.SubtitleConfiguration.Builder(uri)
                            .setMimeType(subMime)
                            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                            .build(),
                    ),
                )
                .build()
            exoPlayer.setMediaItem(mediaItem, currentPos)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            Toast.makeText(context, "Subtitle loaded", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (baseVideosList.isEmpty()) videosViewModel.loadVideos(context)
        loadMediaForVideo(video, initialPositionMs)
    }

    // Smart Audio Boost via native LoudnessEnhancer
    LaunchedEffect(exoPlayer.audioSessionId, cfg.audioBoostPercent) {
        val sessionId = exoPlayer.audioSessionId
        if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
            runCatching {
                val enhancer = loudnessEnhancer ?: LoudnessEnhancer(sessionId).also { loudnessEnhancer = it }
                val gainMb = VideoEnhanceConfig.boostPercentToMillibels(cfg.audioBoostPercent)
                enhancer.setTargetGain(gainMb)
                enhancer.enabled = gainMb > 0
            }
        }
    }

    // GPU Smart Enhance RenderEffect (API 31+ TextureView)
    LaunchedEffect(playerViewRef, cfg.enhanceConfig) {
        applyVideoEnhanceRenderEffect(playerViewRef?.videoSurfaceView, cfg.enhanceConfig)
    }

    // Live Subtitle Styling (size, color, background, font, bold, edge, vertical position)
    LaunchedEffect(
        playerViewRef,
        cfg.subtitleTextScale,
        cfg.subtitleTextColor,
        cfg.subtitleBgColor,
        cfg.subtitleFont,
        cfg.subtitleBold,
        cfg.subtitleEdge,
        cfg.subtitleBottomPaddingFraction,
    ) {
        val subView = playerViewRef?.subtitleView ?: return@LaunchedEffect
        subView.setStyle(
            CaptionStyleCompat(
                cfg.subtitleTextColor,
                cfg.subtitleBgColor,
                android.graphics.Color.TRANSPARENT,
                resolveSubtitleEdgeType(cfg.subtitleEdge),
                android.graphics.Color.BLACK,
                resolveSubtitleTypeface(cfg.subtitleFont, cfg.subtitleBold),
            ),
        )
        subView.setFractionalTextSize(0.0533f * cfg.subtitleTextScale)
        subView.setBottomPaddingFraction(cfg.subtitleBottomPaddingFraction)
    }

    // Sleep Timer 1-second countdown
    LaunchedEffect(sleepTimerRemainingSec != null) {
        if (sleepTimerRemainingSec == null) return@LaunchedEffect
        while (true) {
            val rem = sleepTimerRemainingSec ?: break
            if (rem <= 0) {
                sleepTimerRemainingSec = null
                exoPlayer.pause()
                isControlsVisible = true
                toastHudText = "Sleep timer ended"
                break
            }
            delay(1_000L)
            val current = sleepTimerRemainingSec ?: break
            sleepTimerRemainingSec = (current - 1).coerceAtLeast(0)
        }
    }

    // Session-only orientation (never permanently forces landscape; follows system auto-rotate by default)
    LaunchedEffect(sessionOrientation, activity) {
        activity?.requestedOrientation = sessionOrientation
    }

    val toggleSessionOrientation: () -> Unit = {
        val isCurrentlyLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        sessionOrientation = if (isCurrentlyLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        toastHudText = if (isCurrentlyLandscape) "Portrait" else "Landscape"
    }

    // Immersive mode & full cleanup
    DisposableEffect(activity) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        insetsController?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            VideoPreferences.saveResumePosition(context, currentVideoRef.uriString, exoPlayer.currentPosition, exoPlayer.duration)
            resetWindowBrightness(activity)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
            exoPlayer.release()
        }
    }

    // Player listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    refreshTracks()
                }
                if (state == Player.STATE_ENDED) {
                    VideoPreferences.clearResumePosition(context, currentVideoRef.uriString)
                    if (sleepTimerEndOfVideoRef) {
                        sleepTimerEndOfVideo = false
                        exoPlayer.pause()
                        isControlsVisible = true
                        toastHudText = "Sleep timer: video ended"
                    } else if (cfgRef.autoPlayNext && currentPlaylistRef.size > 1 && repeatMode != Player.REPEAT_MODE_ONE) {
                        playRelativeVideo(1)
                    } else {
                        isControlsVisible = true
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                refreshTracks()
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspectRatio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                runCatching { loudnessEnhancer?.release() }
                loudnessEnhancer = null
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0) {
                    runCatching {
                        val enhancer = LoudnessEnhancer(audioSessionId)
                        val gainMb = VideoEnhanceConfig.boostPercentToMillibels(cfgRef.audioBoostPercent)
                        enhancer.setTargetGain(gainMb)
                        enhancer.enabled = gainMb > 0
                        loudnessEnhancer = enhancer
                    }
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                val delayMs = cfgRef.subtitleDelayMs.coerceAtLeast(0L)
                if (delayMs > 0L) {
                    val snapshot = cueGroup.cues
                    playerViewRef?.subtitleView?.setCues(emptyList())
                    cueHandler.postDelayed({
                        playerViewRef?.subtitleView?.setCues(snapshot)
                    }, delayMs)
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Toast.makeText(context, "Playback error: ${error.errorCodeName}", Toast.LENGTH_SHORT).show()
                isControlsVisible = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            cueHandler.removeCallbacksAndMessages(null)
            exoPlayer.removeListener(listener)
        }
    }

    // Lifecycle & PiP observer
    DisposableEffect(lifecycleOwner, activity) {
        val observer = LifecycleEventObserver { _, event ->
            val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity?.isInPictureInPictureMode == true
            isInPiPMode = inPip
            if (event == Lifecycle.Event.ON_PAUSE && !inPip) {
                VideoPreferences.saveResumePosition(context, currentVideoRef.uriString, exoPlayer.currentPosition, exoPlayer.duration)
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Progress polling & resume auto-save
    LaunchedEffect(exoPlayer, isPlaying, isUserScrubbing) {
        var tick = 0
        while (true) {
            if (!isUserScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val d = exoPlayer.duration
                if (d > 0L) durationMs = d
            }
            if (isPlaying && ++tick % 10 == 0 && durationMs > 0L) {
                VideoPreferences.saveResumePosition(context, currentVideoRef.uriString, positionMs, durationMs)
            }
            delay(500)
        }
    }

    // Auto-hide controls after 3.5s
    val anySheetOpen = activeSheet != ActiveVideoSheet.NONE || showDeleteConfirm
    LaunchedEffect(isControlsVisible, isPlaying, isLocked, anySheetOpen, isUserScrubbing) {
        if (isControlsVisible && isPlaying && !isLocked && !anySheetOpen && !isUserScrubbing) {
            delay(3500)
            isControlsVisible = false
        }
    }

    LaunchedEffect(seekHudText) {
        if (seekHudText != null) {
            delay(900)
            seekHudText = null
        }
    }
    LaunchedEffect(toastHudText) {
        if (toastHudText != null) {
            delay(1400)
            toastHudText = null
        }
    }
    LaunchedEffect(resumeBannerPositionMs) {
        if (resumeBannerPositionMs > 0L) {
            delay(4500)
            resumeBannerPositionMs = 0L
        }
    }
    LaunchedEffect(playbackSpeed, isSpeedLocked2x, isLongPressing2x) {
        exoPlayer.setPlaybackSpeed(if (isLongPressing2x || isSpeedLocked2x) 2.0f else playbackSpeed)
    }
    LaunchedEffect(repeatMode) {
        exoPlayer.repeatMode = repeatMode
    }

    val enterPiP: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            runCatching {
                val safeRatio = videoAspectRatio.coerceIn(0.45f, 2.3f)
                val rational = Rational((safeRatio * 1000).roundToInt(), 1000)
                val params = PictureInPictureParams.Builder().setAspectRatio(rational).build()
                isControlsVisible = false
                isInPiPMode = true
                activity.enterPictureInPictureMode(params)
            }.onFailure {
                Toast.makeText(context, "PiP unavailable on this device", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler {
        when {
            activeSheet != ActiveVideoSheet.NONE -> activeSheet = ActiveVideoSheet.NONE
            isLocked -> {
                isControlsVisible = true
                toastHudText = "Tap lock to unlock"
            }
            else -> onClose()
        }
    }

    val resizeMode = when (cfg.aspectMode) {
        VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoAspectMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        VideoAspectMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        VideoAspectMode.ORIGINAL -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
    }

    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val isCompactWidth = maxWidth < 560.dp

        // 1. Hardware TextureView Video Surface
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panX
                    translationY = panY
                },
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(
                    com.musicplayer.lytrix.R.layout.lytrix_texture_player_view,
                    null,
                    false,
                ) as PlayerView).apply {
                    player = exoPlayer
                    this.resizeMode = resizeMode
                    playerViewRef = this
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
                if (view.resizeMode != resizeMode) view.resizeMode = resizeMode
            },
        )

        // Android 11 and below brightness overlay fallback
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !cfg.enhanceConfig.isNeutral) {
            val b = cfg.enhanceConfig.effectiveBrightness / 100f
            if (abs(b) > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (b > 0f) Color.White.copy(alpha = (b * 0.30f).coerceIn(0f, 0.30f))
                            else Color.Black.copy(alpha = (-b * 0.55f).coerceIn(0f, 0.55f)),
                        ),
                )
            }
        }

        // 2. Unified Nosved Gesture Layer
        if (!isInPiPMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked, cfg.seekSeconds, maxSystemVolume) {
                        var lastTapTime = 0L
                        var lastTapX = 0f
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val downTime = System.currentTimeMillis()
                            val startX = firstDown.position.x
                            val startY = firstDown.position.y
                            val widthPx = size.width.toFloat().coerceAtLeast(1f)
                            val heightPx = size.height.toFloat().coerceAtLeast(1f)
                            var maxPointers = 1
                            var moved = false
                            var dragMode = 0 // 0=none, 1=seek, 2=brightness, 3=volume
                            var startSeekPos = exoPlayer.currentPosition
                            var startBrightness = brightnessLevel
                            var startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                            var triggeredLongPress = false

                            // Real 500ms coroutine timer so holding finger completely still triggers 2x speed
                            val longPressJob = gestureScope.launch {
                                delay(500L)
                                if (!isLocked && !moved && dragMode == 0 && maxPointers == 1) {
                                    triggeredLongPress = true
                                    isLongPressing2x = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    isControlsVisible = false
                                }
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size > maxPointers) {
                                        maxPointers = pressed.size
                                        longPressJob.cancel()
                                    }

                                    if (pressed.isEmpty()) {
                                        longPressJob.cancel()
                                        if (isZooming) isZooming = false
                                        if (triggeredLongPress) {
                                            isLongPressing2x = false
                                        } else if (dragMode == 1) {
                                            exoPlayer.seekTo(scrubPositionMs)
                                            isUserScrubbing = false
                                        } else if (dragMode == 2) {
                                            showBrightnessHud = false
                                        } else if (dragMode == 3) {
                                            showVolumeHud = false
                                        } else if (!moved) {
                                            val elapsed = System.currentTimeMillis() - downTime
                                            if (maxPointers == 2 && !isLocked && elapsed < 350L) {
                                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                                toastHudText = if (exoPlayer.isPlaying) "Playing" else "Paused"
                                            } else if (maxPointers == 3 && !isLocked && elapsed < 450L) {
                                                isSpeedLocked2x = !isSpeedLocked2x
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                toastHudText = if (isSpeedLocked2x) "2× Speed Locked" else "Normal Speed"
                                            } else if (maxPointers == 1) {
                                                val now = System.currentTimeMillis()
                                                val isDoubleTap = !isLocked && (now - lastTapTime) < 280L && abs(startX - lastTapX) < widthPx * 0.25f
                                                if (isDoubleTap) {
                                                    lastTapTime = 0L
                                                    val stepMs = cfg.seekSeconds * 1000L
                                                    when {
                                                        startX < widthPx / 3f -> {
                                                            val target = (exoPlayer.currentPosition - stepMs).coerceAtLeast(0L)
                                                            exoPlayer.seekTo(target)
                                                            seekHudIsForward = false
                                                            seekHudText = "-${cfg.seekSeconds}s"
                                                        }
                                                        startX > widthPx * 2f / 3f -> {
                                                            val target = (exoPlayer.currentPosition + stepMs).coerceAtMost(exoPlayer.duration.coerceAtLeast(0L))
                                                            exoPlayer.seekTo(target)
                                                            seekHudIsForward = true
                                                            seekHudText = "+${cfg.seekSeconds}s"
                                                        }
                                                        else -> {
                                                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                                        }
                                                    }
                                                } else {
                                                    lastTapTime = now
                                                    lastTapX = startX
                                                    isControlsVisible = !isControlsVisible
                                                }
                                            }
                                        }
                                        break
                                    }

                                    // Pinch zoom & pan
                                    if (pressed.size >= 2 && !isLocked && maxPointers == 2) {
                                        longPressJob.cancel()
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        if (abs(zoomChange - 1f) > 0.01f || panChange.getDistance() > 2f) {
                                            moved = true
                                            isZooming = true
                                            val newScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                                            zoomScale = newScale
                                            if (newScale > 1.02f) {
                                                val maxX = widthPx * (newScale - 1f) / 2f
                                                val maxY = heightPx * (newScale - 1f) / 2f
                                                panX = (panX + panChange.x).coerceIn(-maxX, maxX)
                                                panY = (panY + panChange.y).coerceIn(-maxY, maxY)
                                            } else {
                                                panX = 0f
                                                panY = 0f
                                            }
                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                        }
                                        continue
                                    }

                                    val cur = pressed.first()
                                    val dx = cur.position.x - startX
                                    val dy = cur.position.y - startY

                                    if (isLocked || triggeredLongPress) continue

                                    if (dragMode == 0 && (abs(dx) > 22f || abs(dy) > 22f)) {
                                        longPressJob.cancel()
                                        moved = true
                                        dragMode = when {
                                            abs(dx) > abs(dy) -> {
                                                isUserScrubbing = true
                                                startSeekPos = exoPlayer.currentPosition
                                                1
                                            }
                                            startX < widthPx / 2f -> {
                                                startBrightness = brightnessLevel
                                                showBrightnessHud = true
                                                2
                                            }
                                            else -> {
                                                startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                                                showVolumeHud = true
                                                3
                                            }
                                        }
                                    }

                                    when (dragMode) {
                                        1 -> {
                                            val deltaMs = ((dx / widthPx) * 90_000f).toLong()
                                            val target = (startSeekPos + deltaMs).coerceIn(0L, durationMs.coerceAtLeast(1L))
                                            scrubPositionMs = target
                                            positionMs = target
                                            val sign = if (deltaMs >= 0) "+" else "-"
                                            seekHudIsForward = deltaMs >= 0
                                            seekHudText = "$sign${VideosViewModel.formatDuration(abs(deltaMs))}\n[${VideosViewModel.formatDuration(target)}]"
                                            cur.consume()
                                        }
                                        2 -> {
                                            val nextB = (startBrightness - (dy / (heightPx * 0.7f))).coerceIn(0.02f, 1f)
                                            brightnessLevel = nextB
                                            setWindowBrightness(activity, nextB)
                                            cur.consume()
                                        }
                                        3 -> {
                                            val nextVolFloat = (startVolume - (dy / (heightPx * 0.7f)) * maxSystemVolume)
                                                .coerceIn(0f, maxSystemVolume.toFloat())
                                            val nextVolInt = nextVolFloat.roundToInt()
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVolInt, 0)
                                            val basePct = ((nextVolInt.toFloat() / maxSystemVolume.toFloat()) * 100f).roundToInt()
                                            volumeHudValue = if (basePct >= 100 && cfg.audioBoostPercent > 100) cfg.audioBoostPercent else basePct
                                            cur.consume()
                                        }
                                    }
                                }
                            } finally {
                                longPressJob.cancel()
                                if (triggeredLongPress) isLongPressing2x = false
                            }
                        }
                    },
            )
        }

        // 3. Buffering Spinner
        if (isBuffering && !isInPiPMode) {
            CircularProgressIndicator(color = accentColor, modifier = Modifier.align(Alignment.Center))
        }

        // 4. Next Player Vertical Progress HUDs (Brightness / Volume + Boost)
        if (showBrightnessHud && !isInPiPMode) {
            NextVerticalProgressView(
                icon = Icons.Rounded.BrightnessHigh,
                value = (brightnessLevel * 100).roundToInt(),
                maxValue = 100,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp),
            )
        }
        if (showVolumeHud && !isInPiPMode) {
            NextVerticalProgressView(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                value = volumeHudValue,
                maxValue = if (cfg.audioBoostPercent > 100) 200 else 100,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp),
            )
        }

        // 5. Next Player Centered Info Badge (Seek / Zoom / 2x Speed / Toast)
        if (!isInPiPMode) {
            when {
                isZooming -> NextInfoBadge(
                    text = "${(zoomScale * 100).roundToInt()}%",
                    modifier = Modifier.align(Alignment.Center),
                )
                isLongPressing2x || isSpeedLocked2x -> NextInfoBadge(
                    icon = Icons.Rounded.FastForward,
                    text = if (isSpeedLocked2x) "2× Speed (Locked)" else "2× Speed",
                    accentColor = accentColor,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = safeInsets.calculateTopPadding() + 18.dp),
                )
                seekHudText != null -> NextInfoBadge(
                    icon = if (seekHudIsForward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                    text = seekHudText!!,
                    accentColor = accentColor,
                    modifier = Modifier.align(Alignment.Center),
                )
                toastHudText != null -> NextInfoBadge(
                    text = toastHudText!!,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }

        // Resume banner with "Start over"
        AnimatedVisibility(
            visible = resumeBannerPositionMs > 0L && !isInPiPMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = safeInsets.calculateBottomPadding() + 112.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Resumed from ${VideosViewModel.formatDuration(resumeBannerPositionMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(
                        onClick = {
                            exoPlayer.seekTo(0L)
                            resumeBannerPositionMs = 0L
                        },
                    ) {
                        Text("Start over", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 6. 1:1 Next Player Locked Controls (top-left circular lock button)
        AnimatedVisibility(
            visible = isLocked && isControlsVisible && !isInPiPMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(start = 16.dp, top = 24.dp),
            ) {
                NextPlayerButton(
                    containerColor = Color.Black.copy(alpha = 0.52f),
                    onClick = {
                        isLocked = false
                        isControlsVisible = true
                        toastHudText = "Unlocked"
                    },
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Unlock controls", modifier = Modifier.size(24.dp))
                }
            }
        }

        // 7. 1:1 Next Player Controls Overlay (TopView + 3-button MiddleView + BottomView with MaterialYouSlider)
        AnimatedVisibility(
            visible = isControlsVisible && !isLocked && !isInPiPMode && activeSheet == ActiveVideoSheet.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.68f),
                            0.22f to Color.Transparent,
                            0.70f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
            ) {
                // --- TOP VIEW (exact ControlsTopView.kt) ---
                val extraTopPad = if (safeInsets.calculateTopPadding() == 0.dp) 16.dp else 8.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(
                            top = safeInsets.calculateTopPadding() + extraTopPad,
                            start = 16.dp,
                            end = 16.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NextPlayerButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentVideo.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sleepShort = formatSleepTimerShort(sleepTimerRemainingSec, sleepTimerEndOfVideo)
                        val meta = listOfNotNull(
                            currentVideo.resolutionBadge,
                            currentVideo.folderName.takeIf { it.isNotBlank() },
                            sleepShort?.let { "Sleep: $it" },
                        ).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!isCompactWidth && playlist.size > 1) {
                            NextPlayerButton(onClick = { activeSheet = ActiveVideoSheet.UP_NEXT }) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Up Next", modifier = Modifier.size(24.dp))
                            }
                        }
                        NextPlayerButton(
                            onClick = {
                                refreshTracks()
                                activeSheet = ActiveVideoSheet.AUDIO
                            },
                            contentColor = if (cfg.audioBoostPercent > 100) accentColor else Color.White,
                        ) {
                            Icon(Icons.Rounded.Audiotrack, contentDescription = "Audio", modifier = Modifier.size(24.dp))
                        }
                        NextPlayerButton(
                            onClick = {
                                refreshTracks()
                                activeSheet = ActiveVideoSheet.SUBTITLES
                            },
                        ) {
                            Icon(Icons.Rounded.ClosedCaption, contentDescription = "Subtitles", modifier = Modifier.size(24.dp))
                        }
                        NextPlayerButton(onClick = { activeSheet = ActiveVideoSheet.SETTINGS_MORE }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More", modifier = Modifier.size(24.dp))
                        }
                    }
                }

                // --- MIDDLE VIEW (exact Next Player ControlsMiddleView.kt: clean borderless/boxless 48dp Play/Pause & 28dp Prev/Next) ---
                if (seekHudText == null && !isZooming && toastHudText == null) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NextPlayerButton(
                            modifier = Modifier.size(48.dp),
                            enabled = playlist.size > 1,
                            onClick = { playRelativeVideo(-1) },
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(28.dp))
                        }

                        NextPlayerButton(
                            modifier = Modifier.size(64.dp),
                            onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(48.dp),
                            )
                        }

                        NextPlayerButton(
                            modifier = Modifier.size(48.dp),
                            enabled = playlist.size > 1,
                            onClick = { playRelativeVideo(1) },
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(28.dp))
                        }
                    }
                }

                // --- BOTTOM VIEW (exact ControlsBottomView.kt + PlayerSeekbar.kt) ---
                val extraBottomPad = if (safeInsets.calculateBottomPadding() == 0.dp) 16.dp else 8.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = safeInsets.calculateBottomPadding() + extraBottomPad,
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Row 1: Tappable "00:21 / 04:11" pill (left) + Speed & Rotate on wide screens (right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val effectivePos = if (isUserScrubbing) scrubPositionMs else positionMs
                        val posText = if (showRemainingTime && durationMs > 0L) {
                            "-${VideosViewModel.formatDuration((durationMs - effectivePos).coerceAtLeast(0L))}"
                        } else {
                            VideosViewModel.formatDuration(effectivePos)
                        }
                        NextPlayerButton(
                            onClick = { showRemainingTime = !showRemainingTime },
                            containerColor = NextButtonBlackAlpha,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "$posText / ${VideosViewModel.formatDuration(durationMs)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }

                        if (!isCompactWidth) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val speedText = if (isSpeedLocked2x) "2×" else {
                                    if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}×"
                                    else String.format(Locale.US, "%.2g×", playbackSpeed)
                                }
                                NextPlayerButton(
                                    onClick = { activeSheet = ActiveVideoSheet.SETTINGS_SPEED },
                                    contentColor = if (isSpeedLocked2x || abs(playbackSpeed - 1f) > 0.02f) accentColor else Color.White,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Text(speedText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                                NextPlayerButton(onClick = toggleSessionOrientation) {
                                    Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate", modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }

                    // Row 2: Next Player's exact split MaterialYouSlider Seekbar
                    NextPlayerSeekbar(
                        value = (if (isUserScrubbing) scrubPositionMs else positionMs).toFloat(),
                        duration = durationMs.toFloat(),
                        accentColor = accentColor,
                        onValueChange = { next ->
                            isUserScrubbing = true
                            scrubPositionMs = next.toLong()
                        },
                        onValueChangeFinished = {
                            exoPlayer.seekTo(scrubPositionMs)
                            positionMs = scrubPositionMs
                            isUserScrubbing = false
                        },
                    )

                    // Row 3: Exact Next Player clean 24.dp white icon row (no heavy circle boxes)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NextPlayerButton(
                            onClick = {
                                isLocked = true
                                isControlsVisible = true
                                toastHudText = "Locked"
                            },
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Lock", modifier = Modifier.size(24.dp))
                        }

                        NextPlayerButton(
                            onClick = {
                                val modes = VideoAspectMode.entries
                                val next = modes[(modes.indexOf(cfg.aspectMode) + 1) % modes.size]
                                VideoPreferences.setAspectMode(context, next)
                                zoomScale = 1f
                                panX = 0f
                                panY = 0f
                                toastHudText = next.label
                            },
                            onLongClick = { activeSheet = ActiveVideoSheet.SETTINGS_CONTROLS },
                        ) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = "Scale", modifier = Modifier.size(24.dp))
                        }

                        NextPlayerButton(
                            onClick = { activeSheet = ActiveVideoSheet.ENHANCE },
                            contentColor = if (!cfg.enhanceConfig.isNeutral) accentColor else Color.White,
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Smart Enhance", modifier = Modifier.size(24.dp))
                        }

                        NextPlayerButton(onClick = enterPiP) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", modifier = Modifier.size(24.dp))
                        }

                        NextPlayerButton(
                            onClick = {
                                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                                VideoPreferences.saveResumePosition(context, currentVideo.uriString, pos, exoPlayer.duration)
                                onPlayAsAudio(currentVideo, pos)
                            },
                        ) {
                            Icon(Icons.Rounded.Headphones, contentDescription = "Play as audio", modifier = Modifier.size(24.dp))
                        }

                        if (isCompactWidth && playlist.size > 1) {
                            NextPlayerButton(onClick = { activeSheet = ActiveVideoSheet.UP_NEXT }) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Up Next", modifier = Modifier.size(24.dp))
                            }
                        }

                        if (isCompactWidth) {
                            val speedText = if (isSpeedLocked2x) "2×" else {
                                if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}×"
                                else String.format(Locale.US, "%.2g×", playbackSpeed)
                            }
                            NextPlayerButton(
                                onClick = { activeSheet = ActiveVideoSheet.SETTINGS_SPEED },
                                contentColor = if (isSpeedLocked2x || abs(playbackSpeed - 1f) > 0.02f) accentColor else Color.White,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Text(speedText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }

                            NextPlayerButton(onClick = toggleSessionOrientation) {
                                Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate", modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }
        }

        // 8. 1:1 Nosved Adaptive Portrait Bottom / Landscape Side Sheets
        NosvedEnhanceSheet(
            visible = activeSheet == ActiveVideoSheet.ENHANCE,
            config = cfg.enhanceConfig,
            onUpdate = { VideoPreferences.setEnhanceConfig(context, it) },
            onDismiss = { activeSheet = ActiveVideoSheet.NONE },
        )

        NosvedAudioSheet(
            visible = activeSheet == ActiveVideoSheet.AUDIO,
            tracks = audioTracks,
            audioBoostPercent = cfg.audioBoostPercent,
            onSelectTrack = { track ->
                selectVideoTrack(exoPlayer, C.TRACK_TYPE_AUDIO, track)
                refreshTracks()
            },
            onDisableAudio = {
                disableVideoTrackType(exoPlayer, C.TRACK_TYPE_AUDIO)
                refreshTracks()
            },
            onBoostChange = { VideoPreferences.setAudioBoostPercent(context, it) },
            onDismiss = { activeSheet = ActiveVideoSheet.NONE },
        )

        NosvedSubtitleSheet(
            visible = activeSheet == ActiveVideoSheet.SUBTITLES,
            tracks = subtitleTracks,
            subtitleScale = cfg.subtitleTextScale,
            subtitleTextColor = cfg.subtitleTextColor,
            subtitleBgColor = cfg.subtitleBgColor,
            subtitleFont = cfg.subtitleFont,
            subtitleBold = cfg.subtitleBold,
            subtitleEdge = cfg.subtitleEdge,
            subtitleBottomPaddingFraction = cfg.subtitleBottomPaddingFraction,
            subtitleDelayMs = cfg.subtitleDelayMs,
            onSelectTrack = { track ->
                selectVideoTrack(exoPlayer, C.TRACK_TYPE_TEXT, track)
                refreshTracks()
            },
            onDisableSubtitles = {
                disableVideoTrackType(exoPlayer, C.TRACK_TYPE_TEXT)
                refreshTracks()
            },
            onPickExternalFile = { subtitlePicker.launch(arrayOf("*/*")) },
            onDelayChange = { VideoPreferences.setSubtitleDelayMs(context, it) },
            onStyleChange = { scale, color, bg, font, bold, edge, bottomPad ->
                VideoPreferences.setSubtitleStyle(context, scale, color, bg, font, bold, edge, bottomPad)
            },
            onResetStyle = { VideoPreferences.resetSubtitleStyle(context) },
            onDismiss = { activeSheet = ActiveVideoSheet.NONE },
        )

        val settingsInitialTab = when (activeSheet) {
            ActiveVideoSheet.SETTINGS_SPEED -> 0
            ActiveVideoSheet.SETTINGS_CONTROLS -> 1
            else -> 2
        }
        NosvedPlayerSettingsSheet(
            visible = activeSheet == ActiveVideoSheet.SETTINGS_SPEED ||
                activeSheet == ActiveVideoSheet.SETTINGS_CONTROLS ||
                activeSheet == ActiveVideoSheet.SETTINGS_MORE,
            initialTab = settingsInitialTab,
            currentSpeed = if (isSpeedLocked2x) 2.0f else playbackSpeed,
            video = currentVideo,
            durationMs = durationMs,
            repeatMode = repeatMode,
            autoPlayNext = cfg.autoPlayNext,
            seekSeconds = cfg.seekSeconds,
            aspectMode = cfg.aspectMode,
            sleepTimerRemainingSec = sleepTimerRemainingSec,
            sleepTimerEndOfVideo = sleepTimerEndOfVideo,
            onSpeedChange = { next ->
                isSpeedLocked2x = false
                playbackSpeed = next
            },
            onCycleRepeat = { repeatMode = it },
            onToggleAutoPlayNext = { VideoPreferences.setAutoPlayNext(context, it) },
            onSeekSecondsChange = { VideoPreferences.setSeekSeconds(context, it) },
            onAspectModeChange = { next ->
                VideoPreferences.setAspectMode(context, next)
                zoomScale = 1f
                panX = 0f
                panY = 0f
            },
            onPlayAsAudio = {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                VideoPreferences.saveResumePosition(context, currentVideo.uriString, pos, exoPlayer.duration)
                onPlayAsAudio(currentVideo, pos)
            },
            onEnterPiP = enterPiP,
            onShare = {
                runCatching {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = currentVideo.mimeType.ifBlank { "video/*" }
                        putExtra(Intent.EXTRA_STREAM, Uri.parse(currentVideo.uriString))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share video"))
                }
            },
            onCaptureScreenshot = {
                val frame = grabVideoFrameBitmap(playerViewRef)
                if (frame == null) {
                    toastHudText = "Unable to capture frame"
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    gestureScope.launch {
                        val saved = saveBitmapToGallery(context, frame, currentVideo.title)
                        toastHudText = if (saved) "Screenshot saved to Pictures/Lytrix" else "Failed to save screenshot"
                    }
                }
            },
            onSetSleepTimerMinutes = { mins ->
                sleepTimerEndOfVideo = false
                if (mins == null) {
                    sleepTimerRemainingSec = null
                    toastHudText = "Sleep timer off"
                } else {
                    sleepTimerRemainingSec = mins * 60
                    toastHudText = "Sleep timer: $mins min"
                }
            },
            onSetSleepTimerEndOfVideo = {
                sleepTimerRemainingSec = null
                sleepTimerEndOfVideo = true
                toastHudText = "Sleep at end of video"
            },
            onDelete = { showDeleteConfirm = true },
            onDismiss = { activeSheet = ActiveVideoSheet.NONE },
        )

        NosvedUpNextSheet(
            visible = activeSheet == ActiveVideoSheet.UP_NEXT,
            videos = playlist,
            currentVideoId = currentVideo.id,
            accentColor = accentColor,
            onSelectVideo = { target ->
                activeSheet = ActiveVideoSheet.NONE
                if (target.id != currentVideo.id) {
                    VideoPreferences.saveResumePosition(context, currentVideo.uriString, exoPlayer.currentPosition, exoPlayer.duration)
                    currentVideo = target
                    loadMediaForVideo(target, null)
                }
            },
            onDismiss = { activeSheet = ActiveVideoSheet.NONE },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Move to Trash?", fontWeight = FontWeight.Bold) },
            text = { Text("Move \"${currentVideo.title}\" to Recently Deleted?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        exoPlayer.pause()
                        videosViewModel.deleteVideo(context, currentVideo)
                        onClose()
                    },
                ) {
                    Text("Move to Trash", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}
