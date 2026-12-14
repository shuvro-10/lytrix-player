@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.musicplayer.lytrix.ui.stats

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes as SystemAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.ConnectivityManager
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.musicplayer.lytrix.constants.AudioQuality
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.saavn.JioSaavnLiveRepository
import com.musicplayer.lytrix.stats.ListeningInsightsData
import com.musicplayer.lytrix.stats.ListeningInsightsRepository
import com.musicplayer.lytrix.stats.RankedTrackStat
import com.musicplayer.lytrix.stats.StatsPeriod
import com.musicplayer.lytrix.stats.WrappedSourceFilter
import com.musicplayer.lytrix.utils.YTPlayerUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val WRAPPED_CHAPTER_MILLIS = 10_000
private val LocalWrappedStage = staticCompositionLocalOf { 340.dp }

/**
 * Full-screen Metrolist-style animated Lytrix Wrapped reel.
 */
@Composable
fun WrappedStoryDialog(
    onDismiss: () -> Unit,
    onOpenReceipt: () -> Unit = {},
) {
    val context = LocalContext.current

    var data by remember { mutableStateOf<ListeningInsightsData?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var sourceFilter by rememberSaveable { mutableStateOf(WrappedSourceFilter.ALL) }

    LaunchedEffect(sourceFilter) {
        data = null
        loadError = null
        val result = withContext(Dispatchers.IO) {
            runCatching { ListeningInsightsRepository.load(context, StatsPeriod.ALL_TIME, sourceFilter) }
        }
        val loaded = result.getOrNull()
        if (loaded == null) {
            loadError = result.exceptionOrNull()?.localizedMessage ?: "Unable to load listening stats"
            return@LaunchedEffect
        }
        data = loaded
    }

    val appScheme = MaterialTheme.colorScheme
    val wrappedScheme = remember(appScheme) { appScheme.asSrgbScheme() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        MaterialTheme(
            colorScheme = wrappedScheme,
            motionScheme = MotionScheme.expressive(),
            typography = wrappedTypography(),
        ) {
            Surface(Modifier.fillMaxSize()) {
                val loaded = data
                val err = loadError
                if (err != null) {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("Couldn't open Wrapped right now.", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Text(err, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                            Button(onClick = onDismiss) { Text("Back") }
                        }
                    }
                } else if (loaded == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(14.dp))
                            Text("Composing your Wrapped...", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                } else if (loaded.totalPlaysCount == 0 && loaded.totalPlaytimeMs <= 0L) {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            WrappedSourceSelectorRow(
                                selected = sourceFilter,
                                foreground = MaterialTheme.colorScheme.onSurface,
                                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                onSelect = { sourceFilter = it },
                            )
                            Text(
                                text = when (sourceFilter) {
                                    WrappedSourceFilter.ALL -> "Listen to a few tracks first to unlock Wrapped."
                                    WrappedSourceFilter.ONLINE -> "No online listening stats yet."
                                    WrappedSourceFilter.OFFLINE -> "No offline file plays recorded yet. Make sure \"Pause listen history\" is off in Preferences."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Button(onClick = onDismiss) { Text("Back") }
                        }
                    }
                } else {
                    WrappedReport(
                        data = loaded,
                        sourceFilter = sourceFilter,
                        onSourceFilterChange = { sourceFilter = it },
                        onBack = onDismiss,
                        onOpenReceipt = {
                            onDismiss()
                            onOpenReceipt()
                        },
                    )
                }
            }
        }
    }
}

private class WrappedSoundtrackState(
    private val context: Context,
) {
    var enabled by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var available by mutableStateOf(false)

    private var player: ExoPlayer? = null
    private var currentSongKey: String? = null
    private val cacheUrls = HashMap<String, String>()
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private fun ensurePlayer(): ExoPlayer {
        val existing = player
        if (existing != null) return existing
        val created = ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                false,
            )
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0.72f
        }
        player = created
        return created
    }

    private fun requestFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (focusRequest == null) {
                focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        SystemAudioAttributes.Builder()
                            .setUsage(SystemAudioAttributes.USAGE_MEDIA)
                            .setContentType(SystemAudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .build()
            }
            focusRequest?.let { runCatching { am.requestAudioFocus(it) } }
        }
    }

    suspend fun playTrack(track: RankedTrackStat?) {
        if (!enabled || track == null) {
            runCatching { player?.pause() }
            loading = false
            return
        }
        val key = "${track.songId}|${track.uriString}|${track.title}"
        if (key == currentSongKey && player?.isPlaying == true) return
        currentSongKey = key
        loading = true
        val resolvedUrl = withContext(Dispatchers.IO) {
            cacheUrls[key] ?: resolveTrackPlayableUrl(context, track)?.also { cacheUrls[key] = it }
        }
        loading = false
        if (!enabled || currentSongKey != key || resolvedUrl.isNullOrBlank()) return
        requestFocus()
        runCatching {
            val exo = ensurePlayer()
            exo.setMediaItem(MediaItem.fromUri(resolvedUrl))
            exo.prepare()
            exo.playWhenReady = true
        }
    }

    fun pause() {
        runCatching { player?.pause() }
    }

    fun release() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { runCatching { audioManager?.abandonAudioFocusRequest(it) } }
        }
        runCatching { player?.release() }
        player = null
    }
}

private suspend fun resolveTrackPlayableUrl(context: Context, track: RankedTrackStat): String? {
    if (track.source.equals("LOCAL", ignoreCase = true)) {
        if (track.uriString.isNotBlank()) return track.uriString
        val id = track.songId.toLongOrNull() ?: return null
        return android.content.ContentUris.withAppendedId(
            android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            id,
        ).toString()
    }
    if (track.source.equals("JIOSAAVN", ignoreCase = true)) {
        val fresh = if (track.songId.isNotBlank()) {
            withTimeoutOrNull(8_000) {
                runCatching {
                    JioSaavnLiveRepository.resolvePlayableSong(
                        JioSaavnSong(
                            id = track.songId.removePrefix("saavn:"),
                            name = track.title,
                            artist = track.artist,
                            imageUrl = track.artworkUrl.orEmpty(),
                            downloadUrl = "",
                        )
                    ).downloadUrl
                }.getOrNull()
            }
        } else null
        return fresh?.takeIf { it.isNotBlank() } ?: track.uriString.takeIf { it.isNotBlank() }
    }
    if (track.uriString.isNotBlank() && !track.uriString.contains("youtube.com", ignoreCase = true) && !track.uriString.contains("youtu.be", ignoreCase = true)) {
        return track.uriString
    }
    if (track.songId.isNotBlank()) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
        com.musicplayer.lytrix.utils.InnerTubeXPlayer.initialize(context.applicationContext)
        com.musicplayer.lytrix.utils.cipher.CipherDeobfuscator.initialize(context.applicationContext)
        return withTimeoutOrNull(8_000) {
            com.musicplayer.lytrix.utils.InnerTubeXPlayer.playerResponseForPlayback(
                videoId = track.songId,
                audioQuality = AudioQuality.AUTO,
                connectivityManager = cm,
            ).getOrNull()?.streamUrl ?: YTPlayerUtils.playerResponseForPlayback(
                videoId = track.songId,
                audioQuality = AudioQuality.AUTO,
                connectivityManager = cm,
            ).getOrNull()?.streamUrl
        }
    }
    return null
}

@Composable
internal fun WrappedReport(
    data: ListeningInsightsData,
    sourceFilter: WrappedSourceFilter = WrappedSourceFilter.ALL,
    onSourceFilterChange: (WrappedSourceFilter) -> Unit = {},
    onBack: () -> Unit,
    onOpenReceipt: () -> Unit,
) {
    val context = LocalContext.current
    val year = remember { Calendar.getInstance().get(Calendar.YEAR) }

    val trackItems = remember(data) {
        data.topTracks.mapIndexed { idx, t ->
            val durStr = formatDurationShort(t.playTimeMs.takeIf { it > 0L } ?: (t.playCount * t.avgDurationSec * 1000L))
            val sub = buildString {
                append(t.artist)
                append(" · ")
                append("${t.playCount} ${if (t.playCount == 1) "play" else "plays"}")
                if (durStr.isNotEmpty()) {
                    append(" · ")
                    append(durStr)
                }
            }
            WrappedStatItem(
                id = t.songId.ifBlank { "track_$idx" },
                title = t.title,
                subtitle = sub,
                thumbnailUrl = t.artworkUrl,
                circularArtwork = false,
            )
        }
    }

    val artistItems = remember(data) {
        data.topArtists.mapIndexed { idx, a ->
            val durStr = formatDurationShort(a.playTimeMs)
            val sub = buildString {
                append("${a.playCount} ${if (a.playCount == 1) "play" else "plays"}")
                if (durStr.isNotEmpty()) {
                    append(" · ")
                    append(durStr)
                }
            }
            WrappedStatItem(
                id = "artist_$idx",
                title = a.artist,
                subtitle = sub,
                thumbnailUrl = a.artworkUrl,
                circularArtwork = true,
            )
        }
    }

    val chapters = remember(data, trackItems, artistItems) {
        buildList {
            add(WrappedChapter.COVER)
            if (data.totalPlaytimeMs > 0L) add(WrappedChapter.TIME)
            if (data.playsByHour.any { it > 0 }) add(WrappedChapter.HOURS)
            if (trackItems.isNotEmpty()) add(WrappedChapter.TRACKS)
            if (data.dailyPlaysMap.isNotEmpty()) add(WrappedChapter.STREAK)
            if (artistItems.isNotEmpty()) add(WrappedChapter.ARTISTS)
            if (artistItems.size >= 4) add(WrappedChapter.MIX)
            if (data.biggestDayDate != null) add(WrappedChapter.DAY)
            add(WrappedChapter.SUMMARY)
        }
    }

    val chapterSongs = remember(data, chapters) {
        val top = data.topTracks.firstOrNull()
        val others = data.topTracks.drop(1)
        chapters.map { ch ->
            when (ch) {
                WrappedChapter.COVER -> others.getOrNull(0)
                WrappedChapter.TIME -> others.getOrNull(1)
                WrappedChapter.HOURS -> others.getOrNull(2)
                WrappedChapter.STREAK -> others.getOrNull(3)
                WrappedChapter.DAY -> others.getOrNull(4)
                WrappedChapter.TRACKS, WrappedChapter.SUMMARY -> top
                WrappedChapter.ARTISTS -> {
                    val topArtist = data.topArtists.firstOrNull()?.artist
                    data.topTracks.firstOrNull { topArtist != null && it.artist.contains(topArtist, ignoreCase = true) }
                }
                WrappedChapter.MIX -> {
                    val secondArtist = data.topArtists.getOrNull(1)?.artist
                    data.topTracks.firstOrNull { secondArtist != null && it.artist.contains(secondArtist, ignoreCase = true) }
                }
            } ?: top
        }
    }

    val soundtrack = remember(context) { WrappedSoundtrackState(context) }
    LaunchedEffect(chapterSongs) {
        soundtrack.available = chapterSongs.any { it != null && (it.uriString.isNotBlank() || it.songId.isNotBlank()) }
    }
    DisposableEffect(soundtrack) {
        onDispose { soundtrack.release() }
    }

    val pager = rememberPagerState { chapters.size }
    val motionEnabled = wrappedMotionEnabled()
    var sharing by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(pager.settledPage, chapters.lastIndex) {
        val today = java.time.LocalDate.now()
        if (pager.settledPage == chapters.lastIndex && WrappedHomeCardPrefs.isPending(context, today)) {
            WrappedHomeCardPrefs.dismissForYear(context, today.year)
        }
    }

    val settledChapterSong = chapterSongs.getOrNull(pager.settledPage)
    LaunchedEffect(soundtrack.enabled, pager.settledPage, settledChapterSong) {
        if (soundtrack.enabled) {
            soundtrack.playTrack(settledChapterSong)
        } else {
            soundtrack.pause()
        }
    }

    if (sharing) {
        val sharePeriod = when (sourceFilter) {
            WrappedSourceFilter.ALL -> "Jan 1 – Today"
            WrappedSourceFilter.ONLINE -> "Online · Jan 1 – Today"
            WrappedSourceFilter.OFFLINE -> "Offline · Jan 1 – Today"
        }
        MetrolistWrappedShareDialog(
            year = year,
            periodLabel = sharePeriod,
            userName = data.userName,
            totalPlays = data.totalPlaysCount.coerceAtLeast(trackItems.sumOf { 1 }),
            durationText = formatDurationShort(data.totalPlaytimeMs).ifEmpty { "0m" },
            tracks = trackItems,
            artists = artistItems,
            onDismiss = { sharing = false },
        )
    }

    val scope = rememberCoroutineScope()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    fun moveTo(page: Int) {
        val target = page.coerceIn(0, chapters.lastIndex)
        scope.launch {
            if (motionEnabled) pager.animateScrollToPage(target, animationSpec = spatialSpec) else pager.scrollToPage(target)
        }
    }

    val currentChapter = chapters[pager.currentPage.coerceIn(0, chapters.lastIndex)]
    val palette = wrappedPalette(currentChapter)
    val foreground = palette.ink

    // Match status bar icons dynamically with the active chapter's luminance
    val view = LocalView.current
    val lightBg = palette.background.luminance() > 0.5f
    DisposableEffect(lightBg, view) {
        val controller = runCatching {
            val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            window?.let { WindowCompat.getInsetsController(it, view) }
        }.getOrNull()
        val prevStatus = runCatching { controller?.isAppearanceLightStatusBars }.getOrNull()
        if (controller != null) {
            runCatching { controller.isAppearanceLightStatusBars = lightBg }
        }
        onDispose {
            if (controller != null && prevStatus != null) {
                runCatching { controller.isAppearanceLightStatusBars = prevStatus }
            }
        }
    }

    var held by remember { mutableStateOf(false) }
    val scrolls = remember { WrappedChapter.entries.associateWith { ScrollState(0) } }
    val settledChapter = chapters[pager.settledPage.coerceIn(0, chapters.lastIndex)]
    val pageScroll = scrolls.getValue(settledChapter)
    val scrolling by remember(pageScroll) { derivedStateOf { pageScroll.isScrollInProgress } }
    val reading by remember(pageScroll) { derivedStateOf { pageScroll.isScrollInProgress || pageScroll.value > 0 } }
    val progress = remember { Animatable(0f) }
    var progressChapter by remember { mutableStateOf<WrappedChapter?>(null) }

    LaunchedEffect(settledChapter, chapters.lastIndex, held && !scrolling, reading, pager.isScrollInProgress, motionEnabled, sharing) {
        if (progressChapter != settledChapter) {
            progressChapter = settledChapter
            progress.snapTo(0f)
        }
        if (!motionEnabled || sharing || (held && !scrolling) || pager.isScrollInProgress) return@LaunchedEffect
        val remaining = ((1f - progress.value) * WRAPPED_CHAPTER_MILLIS * if (reading) 4 else 1).toInt().coerceAtLeast(1)
        progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        if (pager.settledPage < chapters.lastIndex) moveTo(pager.settledPage + 1)
    }

    val density = LocalDensity.current
    val topInset = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    val bottomInset = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }

    CompositionLocalProvider(LocalContentColor provides foreground) {
        Box(Modifier.fillMaxSize()) {
            wrappedBackdrop(
                chapters = chapters,
                position = { pager.currentPage + pager.currentPageOffsetFraction },
                motionEnabled = motionEnabled,
                modifier = Modifier.matchParentSize(),
            )

            HorizontalPager(
                state = pager,
                key = { chapters[it].name },
                flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = if (motionEnabled) spatialSpec else snap()),
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Top,
            ) { page ->
                val ch = chapters[page]
                val scroll = scrolls.getValue(ch)
                val direction = LocalLayoutDirection.current
                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(chapters.size, direction, scroll, pager, motionEnabled) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                held = true
                                try {
                                    val scrollingAtDown = scroll.isScrollInProgress || pager.isScrollInProgress
                                    val consumedAtDown = down.isConsumed
                                    val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                                    if (consumedAtDown) return@awaitEachGesture
                                    if (scrollingAtDown || scroll.isScrollInProgress || pager.isScrollInProgress) return@awaitEachGesture
                                    if (up.id != down.id || up.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) {
                                        return@awaitEachGesture
                                    }
                                    if ((up.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
                                    val leading = if (direction == LayoutDirection.Ltr) {
                                        down.position.x < size.width * 0.3f
                                    } else {
                                        down.position.x > size.width * 0.7f
                                    }
                                    val forward = !leading
                                    val target = (pager.currentPage + if (forward) 1 else -1).coerceIn(0, chapters.lastIndex)
                                    if (target != pager.currentPage) {
                                        up.consume()
                                        moveTo(target)
                                    }
                                } finally {
                                    held = false
                                }
                            }
                        },
                ) {
                    val stage = (maxHeight - topInset - bottomInset - 360.dp).coerceIn(220.dp, 440.dp)
                    val visible = abs(pager.currentPage + pager.currentPageOffsetFraction - page) < 1f
                    CompositionLocalProvider(LocalWrappedStage provides stage) {
                        WrappedChapterContent(
                            chapter = ch,
                            year = year,
                            data = data,
                            trackItems = trackItems,
                            artistItems = artistItems,
                            visible = visible,
                            motionEnabled = motionEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(scroll)
                                .heightIn(min = maxHeight)
                                .padding(start = 24.dp, top = topInset + 96.dp, end = 24.dp, bottom = bottomInset + 32.dp),
                            spin = { page - pager.currentPage - pager.currentPageOffsetFraction },
                            onShare = { sharing = true },
                            onOpenReceipt = onOpenReceipt,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, top = topInset + 8.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    WrappedChapterRail(
                        count = chapters.size,
                        current = pager.currentPage,
                        progress = { progress.value },
                        modifier = Modifier.weight(1f),
                        onSelect = { moveTo(it) },
                    )
                    WrappedSoundtrackButton(soundtrack, foreground, palette.background)
                }
                WrappedSourceSelectorRow(
                    selected = sourceFilter,
                    foreground = foreground,
                    container = foreground.copy(alpha = 0.14f),
                    selectedText = palette.background,
                    onSelect = onSourceFilterChange,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@Composable
private fun WrappedSourceSelectorRow(
    selected: WrappedSourceFilter,
    foreground: Color,
    container: Color,
    selectedText: Color = MaterialTheme.colorScheme.surface,
    onSelect: (WrappedSourceFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(container, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WrappedSourceFilter.entries.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .background(if (isSelected) foreground else Color.Transparent, CircleShape)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) selectedText else foreground.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WrappedSoundtrackButton(
    soundtrack: WrappedSoundtrackState,
    foreground: Color,
    background: Color,
) {
    FilledIconToggleButton(
        checked = soundtrack.enabled,
        onCheckedChange = { soundtrack.enabled = !soundtrack.enabled },
        enabled = soundtrack.enabled || soundtrack.available,
        colors = IconButtonDefaults.filledIconToggleButtonColors(
            containerColor = foreground.copy(alpha = 0.14f),
            contentColor = foreground,
            checkedContainerColor = foreground,
            checkedContentColor = background,
            disabledContainerColor = foreground.copy(alpha = 0.08f),
            disabledContentColor = foreground.copy(alpha = 0.38f),
        ),
        modifier = Modifier.semantics { contentDescription = "Toggle soundtrack" },
    ) {
        if (soundtrack.enabled && soundtrack.loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = background)
        } else {
            Icon(
                imageVector = if (soundtrack.enabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = null,
            )
        }
    }
}

@Composable
private fun WrappedChapterRail(
    count: Int,
    current: Int,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    val ink = LocalContentColor.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable { onSelect(index) }
                    .semantics {
                        contentDescription = "Chapter ${index + 1} of $count"
                        selected = index == current
                    }
                    .drawBehind {
                        val height = 5.dp.toPx()
                        val top = (size.height - height) / 2f
                        val radius = CornerRadius(height / 2f)
                        drawRoundRect(ink.copy(alpha = 0.28f), Offset(0f, top), Size(size.width, height), radius)
                        val fill = when {
                            index < current -> 1f
                            index == current -> progress().coerceIn(0f, 1f)
                            else -> 0f
                        }
                        val start = if (layoutDirection == LayoutDirection.Rtl) size.width * (1f - fill) else 0f
                        if (fill > 0f) drawRoundRect(ink, Offset(start, top), Size(size.width * fill, height), radius)
                    },
            )
        }
    }
}

@Composable
private fun WrappedChapterContent(
    chapter: WrappedChapter,
    year: Int,
    data: ListeningInsightsData,
    trackItems: List<WrappedStatItem>,
    artistItems: List<WrappedStatItem>,
    visible: Boolean,
    motionEnabled: Boolean,
    modifier: Modifier = Modifier,
    spin: () -> Float = { 0f },
    onShare: () -> Unit,
    onOpenReceipt: () -> Unit,
) {
    val palette = wrappedPalette(chapter)
    CompositionLocalProvider(LocalContentColor provides palette.ink) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)) {
            when (chapter) {
                WrappedChapter.COVER -> WrappedCover(year, data, trackItems, palette, visible, motionEnabled, spin)
                WrappedChapter.TIME -> WrappedTime(data, palette, visible, motionEnabled, spin)
                WrappedChapter.HOURS -> WrappedHours(data, palette, visible, motionEnabled, spin)
                WrappedChapter.TRACKS -> WrappedLeaders(WrappedChapter.TRACKS, data, trackItems, artistItems, palette, visible, motionEnabled, spin)
                WrappedChapter.STREAK -> WrappedStreak(data, year, palette, visible, motionEnabled, spin)
                WrappedChapter.ARTISTS -> WrappedLeaders(WrappedChapter.ARTISTS, data, trackItems, artistItems, palette, visible, motionEnabled, spin)
                WrappedChapter.MIX -> WrappedMix(data, artistItems, palette, visible, motionEnabled, spin)
                WrappedChapter.DAY -> WrappedBiggestDay(data, palette, visible, motionEnabled, spin)
                WrappedChapter.SUMMARY -> WrappedSummary(year, data, trackItems, artistItems, palette, visible, motionEnabled, spin, onShare, onOpenReceipt)
            }
        }
    }
}

@Composable
private fun WrappedStage(
    pattern: WrappedPattern,
    palette: WrappedPalette,
    motionEnabled: Boolean,
    spin: () -> Float,
    bottomBleed: Dp = 56.dp,
    content: @Composable BoxScope.(side: Dp) -> Unit,
) {
    val stage = LocalWrappedStage.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val side = minOf(maxWidth, stage)
        Box(
            Modifier.fillMaxWidth().height(side).wrappedPattern(pattern, palette, motionEnabled, spin, bottomBleed = bottomBleed),
            contentAlignment = Alignment.Center,
        ) { content(side) }
    }
}

@Composable
private fun WrappedCover(
    year: Int,
    data: ListeningInsightsData,
    tracks: List<WrappedStatItem>,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
) {
    val items = tracks.take(3)
    WrappedStage(WrappedPattern.RAYS, palette, motionEnabled, spin) { side ->
        items.getOrNull(1)?.let {
            WrappedShapedArtwork(
                it,
                MaterialShapes.Clover4Leaf,
                visible,
                motionEnabled,
                Modifier.size(side * 0.32f).align(Alignment.TopStart),
                delayMillis = 140,
                turnMillis = 18_000,
                tilt = -10f,
            )
        }
        items.getOrNull(2)?.let {
            WrappedShapedArtwork(
                it,
                MaterialShapes.Cookie6Sided,
                visible,
                motionEnabled,
                Modifier.size(side * 0.28f).align(Alignment.BottomEnd),
                delayMillis = 220,
                turnMillis = 22_000,
                tilt = 8f,
            )
        }
        items.firstOrNull()?.let {
            WrappedShapedArtwork(it, MaterialShapes.Sunny, visible, motionEnabled, Modifier.size(side * 0.6f), turnMillis = 30_000)
        }
    }
    WrappedSticker("LYTRIX WRAPPED", palette, visible, motionEnabled)
    WrappedHeadline(
        text = year.toString(),
        palette = palette,
        modifier = Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        maxFontSize = 168.sp,
        maxLines = 1,
        visible = visible,
        motionEnabled = motionEnabled,
    )
    WrappedPills(
        labels = listOf(
            "${formatNumber(data.totalPlaysCount.toLong())} plays",
            "${data.uniqueArtistsCount} artists",
            "${data.uniqueTracksCount} songs",
        ),
        palette = palette,
        visible = visible,
        motionEnabled = motionEnabled,
    )
}

@Composable
private fun WrappedTime(
    data: ListeningInsightsData,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
) {
    WrappedStage(WrappedPattern.DIAL, palette, motionEnabled, spin, bottomBleed = 0.dp) { side ->
        WrappedFigure(
            value = data.totalPlaytimeMs / 60_000L,
            format = ::formatNumber,
            palette = palette,
            visible = visible,
            motionEnabled = motionEnabled,
            modifier = Modifier.width(side * 0.6f),
            maxFontSize = 88.sp,
            textAlign = TextAlign.Center,
        )
    }
    Text(
        text = "minutes listened",
        modifier = Modifier.fillMaxWidth(),
        style = wrappedLabelStyle(),
        textAlign = TextAlign.Center,
    )
    WrappedSticker("TIME IN SOUND", palette, visible, motionEnabled)
    WrappedPills(listOf(formatDurationShort(data.totalPlaytimeMs).ifEmpty { "0m" }), palette, visible, motionEnabled)
    val total = data.totalPlaysCount.coerceAtLeast(1)
    val measured = data.measuredPlaysCount.coerceIn(0, total)
    val coverage = (measured.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val fill = rememberWrappedReveal(visible, motionEnabled, 500, Spring.StiffnessVeryLow, 0.9f)
    val stroke = Stroke(with(LocalDensity.current) { 8.dp.toPx() }, cap = StrokeCap.Round)
    LinearWavyProgressIndicator(
        progress = { coverage * fill.value.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(20.dp),
        color = palette.ink,
        trackColor = palette.ink.copy(alpha = 0.2f),
        stroke = stroke,
        trackStroke = stroke,
    )
    Text(
        text = "Measured across ${formatNumber(measured.toLong())} of ${formatNumber(total.toLong())} plays",
        style = MaterialTheme.typography.bodyMedium,
    )
}

private fun Modifier.wrappedCard(palette: WrappedPalette, shape: Shape): Modifier =
    background(palette.background, shape).border(4.dp, palette.ink, shape)

@Composable
private fun WrappedHours(
    data: ListeningInsightsData,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
) {
    val counts = remember(data) {
        IntArray(24) { idx -> data.playsByHour.getOrElse(idx) { 0 } }
    }
    val peak = counts.indices.maxByOrNull { counts[it] } ?: data.peakHour
    val hours = remember(counts) { listeningWindow(counts) }
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium
    val density = LocalDensity.current
    val widest = remember(hours, labelStyle, density) {
        with(density) { hours.maxOf { measurer.measure(formatHourShortLabel(it), labelStyle).size.width }.toDp() }
    }
    val grow = rememberWrappedReveal(visible, motionEnabled, 120, Spring.StiffnessLow, 0.6f)

    WrappedStage(WrappedPattern.WAVES, palette, motionEnabled, spin) { side ->
        val edge = maxOf(24.dp, widest / 2)
        val slot = maxOf(1.dp, (side * 0.86f - edge * 2 + 3.dp) / hours.size)
        val step = ceil((widest + 8.dp) / slot).toInt().coerceAtLeast(2)
        Column(
            Modifier
                .width(side * 0.86f)
                .height(side * 0.62f)
                .wrappedCard(palette, RoundedCornerShape(28.dp))
                .clearAndSetSemantics {}
                .padding(horizontal = edge, vertical = 20.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .drawBehind {
                        val dash = 6.dp.toPx()
                        drawLine(
                            palette.ink.copy(alpha = 0.45f),
                            Offset.Zero,
                            Offset(size.width, 0f),
                            2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                        )
                        drawLine(palette.ink, Offset(0f, size.height), Offset(size.width, size.height), 3.dp.toPx())
                    },
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                val most = counts[peak].coerceAtLeast(1)
                hours.forEach { hour ->
                    val count = counts[hour]
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(if (count > 0) max(count.toFloat() / most, 0.04f) else 0f)
                            .graphicsLayer {
                                scaleY = grow.value.coerceAtLeast(0f)
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                            .background(palette.ink.copy(alpha = if (hour == peak) 1f else 0.4f)),
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                hours.forEachIndexed { index, hour ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (index % step == 0) {
                            Text(
                                text = formatHourShortLabel(hour),
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.ink,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }

    WrappedSticker("PEAK HOUR", palette, visible, motionEnabled, Modifier.semantics { heading() })
    WrappedHeadline(
        text = formatHourFullLabel(peak),
        palette = palette,
        modifier = Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        maxLines = 1,
        visible = visible,
        motionEnabled = motionEnabled,
    )
    WrappedPills(
        labels = listOf("${counts[peak]} ${if (counts[peak] == 1) "play" else "plays"}", data.listeningBand.title),
        palette = palette,
        visible = visible,
        motionEnabled = motionEnabled,
    )
}

private fun listeningWindow(counts: IntArray): List<Int> {
    var gapStart = 0
    var gap = 0
    for (start in 0 until 24) {
        if (counts[start] > 0 || counts[(start + 23) % 24] == 0) continue
        var length = 0
        while (counts[(start + length) % 24] == 0 && length < 24) length++
        if (length > gap) {
            gapStart = start
            gap = length
        }
    }
    if (gap < 2) return (0 until 24).map { (gapStart + gap + it) % 24 }
    val margin = ((9 - (24 - gap) + 1) / 2).coerceIn(1, gap / 2)
    val first = gapStart + gap - margin
    return (0 until 24 - gap + margin * 2).map { (first + it) % 24 }
}

@Composable
private fun WrappedStreak(
    data: ListeningInsightsData,
    year: Int,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
) {
    val plays = data.dailyPlaysMap
    val first = data.longestStreakStart
    val last = data.longestStreakEnd
    val most = plays.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val today = remember { LocalDate.now() }
    val pop = rememberWrappedReveal(visible, motionEnabled, 120, Spring.StiffnessLow, 0.6f)

    WrappedStage(WrappedPattern.CHEVRONS, palette, motionEnabled, spin) { side ->
        Canvas(Modifier.size(side * 0.86f).wrappedCard(palette, RoundedCornerShape(28.dp))) {
            val pad = size.width * 0.07f
            val monthWidth = (size.width - pad * 2) / 3
            val monthHeight = (size.height - pad * 2) / 4
            val cell = min(monthWidth / 8, monthHeight / 6)
            for (month in 1..12) {
                val ym = YearMonth.of(year, month)
                val start = ym.atDay(1)
                val left = pad + (month - 1) % 3 * monthWidth + (monthWidth - cell * 7) / 2
                val top = pad + (month - 1) / 3 * monthHeight + (monthHeight - cell * 5) / 2
                val daysInMonth = ym.lengthOfMonth()
                for (index in 0 until daysInMonth) {
                    val day = start.plusDays(index.toLong())
                    val count = plays[day] ?: 0
                    val inStreak = first != null && last != null && !day.isBefore(first) && !day.isAfter(last)
                    val x = left + (index % 7 + 0.5f) * cell
                    drawCircle(
                        color = palette.ink.copy(
                            alpha = when {
                                inStreak -> 1f
                                count > 0 -> 0.35f + 0.4f * count / most
                                day.isAfter(today) -> 0.06f
                                else -> 0.16f
                            },
                        ),
                        radius = cell * (if (inStreak) 0.46f else 0.34f) * pop.value.coerceAtLeast(0f),
                        center = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, top + (index / 7 + 0.5f) * cell),
                    )
                }
            }
        }
    }

    val streakLen = if (first != null && last != null) (ChronoUnit.DAYS.between(first, last).toInt() + 1) else data.longestStreakDays
    WrappedSticker("LONGEST STREAK", palette, visible, motionEnabled, Modifier.semantics { heading() })
    WrappedHeadline(
        text = "$streakLen ${if (streakLen == 1) "day" else "days"}",
        palette = palette,
        modifier = Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        maxLines = 1,
        visible = visible,
        motionEnabled = motionEnabled,
    )
    if (first != null && last != null) {
        val fmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }
        val rangeText = if (first == last) first.format(fmt) else "${first.format(fmt)} – ${last.format(fmt)}"
        WrappedPills(listOf(rangeText), palette, visible, motionEnabled)
    }
}

@Composable
private fun WrappedBiggestDay(
    data: ListeningInsightsData,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
) {
    val day = data.biggestDayDate ?: return
    val plays = data.dailyPlaysMap[day] ?: 1
    val drop = rememberWrappedReveal(visible, motionEnabled, 80, Spring.StiffnessLow, 0.45f)
    WrappedStage(WrappedPattern.RAYS, palette, motionEnabled, spin) { side ->
        val page = side * 0.58f
        Column(
            Modifier
                .size(page)
                .graphicsLayer {
                    rotationZ = -6f * drop.value
                    scaleX = 0.6f + 0.4f * drop.value
                    scaleY = scaleX
                    alpha = (drop.value * 3f).coerceIn(0f, 1f)
                }
                .wrappedCard(palette, RoundedCornerShape(page * 0.14f))
                .clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = day.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()),
                style = wrappedLabelStyle(),
                maxLines = 1,
            )
            Text(
                text = day.dayOfMonth.toString(),
                style = wrappedNumberStyle().copy(
                    fontSize = with(LocalDensity.current) { (page * 0.48f).toSp() },
                    lineHeight = 1.0.em,
                ),
                maxLines = 1,
            )
        }
    }
    WrappedSticker("BIGGEST DAY", palette, visible, motionEnabled, Modifier.semantics { heading() })
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault()) }
    WrappedHeadline(
        text = day.format(dateFmt),
        palette = palette,
        modifier = Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        visible = visible,
        motionEnabled = motionEnabled,
    )
    WrappedPills(
        labels = listOf(
            "$plays ${if (plays == 1) "play" else "plays"}",
            day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
            "${data.biggestDayMinutes}m",
        ),
        palette = palette,
        visible = visible,
        motionEnabled = motionEnabled,
    )
}

@Composable
private fun WrappedLeaders(
    chapter: WrappedChapter,
    data: ListeningInsightsData,
    tracks: List<WrappedStatItem>,
    artists: List<WrappedStatItem>,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
) {
    val items = if (chapter == WrappedChapter.TRACKS) tracks else artists
    val lead = items.firstOrNull() ?: return
    val (byline, plays, timeMs) = if (chapter == WrappedChapter.TRACKS) {
        val raw = data.topTracks.first()
        Triple(raw.artist, raw.playCount, raw.playTimeMs)
    } else {
        val raw = data.topArtists.first()
        Triple("", raw.playCount, raw.playTimeMs)
    }
    val sticker = if (chapter == WrappedChapter.TRACKS) "TOP SONG" else "TOP ARTIST"
    val headline = @Composable {
        WrappedHeadline(
            text = lead.title,
            palette = palette,
            modifier = Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 2),
            visible = visible,
            motionEnabled = motionEnabled,
        )
    }

    if (chapter == WrappedChapter.ARTISTS) {
        WrappedSticker(sticker, palette, visible, motionEnabled, Modifier.semantics { heading() }, tilt = 3f, delayMillis = 80)
        headline()
    }

    WrappedStage(
        pattern = if (chapter == WrappedChapter.TRACKS) WrappedPattern.GROOVES else WrappedPattern.RINGS,
        palette = palette,
        motionEnabled = motionEnabled,
        spin = spin,
        bottomBleed = if (chapter == WrappedChapter.TRACKS) 0.dp else 56.dp,
    ) { side ->
        if (chapter == WrappedChapter.TRACKS) {
            WrappedRecordSleeve(lead, palette, visible, motionEnabled, side)
        } else {
            WrappedShapedArtwork(
                item = lead,
                polygon = MaterialShapes.Cookie9Sided,
                visible = visible,
                motionEnabled = motionEnabled,
                modifier = Modifier.size(side * 0.66f),
                turnMillis = 24_000,
            )
        }
        WrappedRankBadge("#1", palette, visible, motionEnabled, Modifier.size(side * 0.22f).align(Alignment.TopEnd))
    }

    if (chapter != WrappedChapter.ARTISTS) {
        WrappedSticker(sticker, palette, visible, motionEnabled, Modifier.semantics { heading() })
        headline()
    }

    WrappedPills(
        labels = listOfNotNull(
            byline.takeIf { it.isNotBlank() },
            "$plays ${if (plays == 1) "play" else "plays"}",
            formatDurationShort(timeMs).takeIf { it.isNotEmpty() },
        ),
        palette = palette,
        visible = visible,
        motionEnabled = motionEnabled,
    )
    WrappedRankings(items.drop(1).take(4), 2, palette, visible, motionEnabled)
}

@Composable
private fun BoxScope.WrappedRecordSleeve(
    item: WrappedStatItem,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    side: Dp,
) {
    BoxWithConstraints(Modifier.matchParentSize()) {
        val sleeve = minOf(side * 0.84f, maxWidth * 0.6f)
        val travel = sleeve * 0.4f
        val start = (maxWidth - sleeve - travel) / 2
        val reveal = rememberWrappedReveal(visible, motionEnabled, 120, Spring.StiffnessLow, 0.6f)
        val slide = rememberWrappedReveal(visible, motionEnabled, 520, Spring.StiffnessVeryLow, 0.7f)
        val turn: State<Float>? = if (motionEnabled) {
            rememberInfiniteTransition(label = "vinylSpin").animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(4_000, easing = LinearEasing)),
                label = "deg",
            )
        } else {
            null
        }
        val disc = sleeve * 0.94f
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(((start + (sleeve - disc) / 2 + travel * slide.value).toPx()).roundToInt(), 0) }
                .size(disc)
                .graphicsLayer {
                    rotationZ = turn?.value ?: 0f
                    alpha = slide.value.coerceIn(0f, 1f)
                }
                .drawBehind {
                    drawCircle(palette.vinyl)
                    var r = size.minDimension * 0.22f
                    while (r < size.minDimension / 2f - 3.dp.toPx()) {
                        drawCircle(palette.background.copy(alpha = 0.18f), r, style = Stroke(1.dp.toPx()))
                        r += 4.dp.toPx()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            WrappedArtwork(item, Modifier.size(disc * 0.36f), CircleShape)
        }
        WrappedArtwork(
            item = item,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(start.roundToPx(), 0) }
                .size(sleeve)
                .graphicsLayer {
                    val v = reveal.value
                    scaleX = 0.4f + 0.6f * v
                    scaleY = scaleX
                    rotationZ = -3f - 20f * (1f - v)
                    alpha = (v * 3f).coerceIn(0f, 1f)
                },
            shape = RoundedCornerShape(6.dp),
        )
    }
}

private val WrappedMixShapes = listOf(
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Sunny,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Cookie6Sided,
    MaterialShapes.Puffy,
    MaterialShapes.Cookie4Sided,
    MaterialShapes.Clover8Leaf,
    MaterialShapes.Cookie12Sided,
    MaterialShapes.Bun,
    MaterialShapes.Cookie7Sided,
    MaterialShapes.SoftBurst,
    MaterialShapes.Circle,
)

@Composable
private fun WrappedMix(
    data: ListeningInsightsData,
    artistItems: List<WrappedStatItem>,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
) {
    val artists = artistItems.take(12)
    val columns = 4
    val rows = (artists.size + columns - 1) / columns
    WrappedStage(WrappedPattern.CHEVRONS, palette, motionEnabled, spin) { side ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val drop = if (artists.size > 1) 0.5f else 0f
            val cell = minOf(maxWidth / columns, side / (rows + drop))
            val left = (maxWidth - cell * columns) / 2
            val top = (side - cell * (rows + drop)) / 2
            artists.forEachIndexed { index, artist ->
                val column = index % columns
                val row = index / columns
                val scale = 1f - 0.22f * index / artists.size
                val sz = cell * scale
                WrappedShapedArtwork(
                    item = artist,
                    polygon = WrappedMixShapes[index % WrappedMixShapes.size],
                    visible = visible,
                    motionEnabled = motionEnabled,
                    modifier = Modifier
                        .offset(
                            x = left + cell * column + (cell - sz) / 2,
                            y = top + cell * (row + if (column % 2 == 1) drop else 0f) + (cell - sz) / 2,
                        )
                        .size(sz)
                        .padding(3.dp),
                    delayMillis = index * 55L,
                    turnMillis = 12_000 + (index % 5) * 3_000,
                    tilt = ((index % 3) - 1) * 9f,
                )
            }
        }
    }
    WrappedSticker("YOUR ARTIST MIX", palette, visible, motionEnabled, Modifier.semantics { heading() })
    WrappedHeadline(
        text = "${data.uniqueArtistsCount} artists",
        palette = palette,
        modifier = Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        maxLines = 1,
        visible = visible,
        motionEnabled = motionEnabled,
    )
    WrappedPills(
        labels = listOf("${data.uniqueTracksCount} songs", data.archetype.title),
        palette = palette,
        visible = visible,
        motionEnabled = motionEnabled,
    )
}

@Composable
private fun WrappedRankings(
    items: List<WrappedStatItem>,
    startRank: Int,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
) {
    Column {
        items.forEachIndexed { index, item ->
            Row(
                Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, index + 5).padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatNumber((startRank + index).toLong()),
                    modifier = Modifier.widthIn(min = 32.dp),
                    style = wrappedNumberStyle().copy(fontSize = 28.sp),
                )
                WrappedArtwork(
                    item = item,
                    modifier = Modifier.size(52.dp),
                    shape = wrappedArtworkShape(item.circularArtwork, startRank + index - 1),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (index < items.lastIndex) {
                HorizontalDivider(thickness = 2.dp, color = palette.ink.copy(alpha = 0.18f))
            }
        }
    }
}

@Composable
private fun WrappedSummary(
    year: Int,
    data: ListeningInsightsData,
    tracks: List<WrappedStatItem>,
    artists: List<WrappedStatItem>,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
    onShare: () -> Unit,
    onOpenReceipt: () -> Unit,
) {
    val trio = listOfNotNull(
        artists.firstOrNull()?.to(MaterialShapes.Cookie9Sided),
        tracks.firstOrNull()?.to(MaterialShapes.Sunny),
        tracks.getOrNull(1)?.to(MaterialShapes.Cookie4Sided),
    )
    WrappedStage(WrappedPattern.WAVES, palette, motionEnabled, spin, bottomBleed = 0.dp) { side ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val art = minOf((maxWidth - 24.dp) / 3, side * 0.62f)
            Row(
                Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trio.forEachIndexed { index, (item, shape) ->
                    WrappedShapedArtwork(
                        item = item,
                        polygon = shape,
                        visible = visible,
                        motionEnabled = motionEnabled,
                        modifier = Modifier.size(art),
                        delayMillis = index * 90L,
                        turnMillis = 20_000 + index * 4_000,
                        tilt = (index - 1) * 8f,
                    )
                }
            }
        }
    }
    WrappedSticker("LYTRIX SUMMARY", palette, visible, motionEnabled, Modifier.semantics { heading() })
    WrappedHeadline(
        text = "Wrapped $year",
        palette = palette,
        modifier = Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        maxFontSize = 72.sp,
        visible = visible,
        motionEnabled = motionEnabled,
    )
    Column {
        WrappedFigure(
            value = data.totalPlaysCount.toLong(),
            format = ::formatNumber,
            palette = palette,
            visible = visible,
            motionEnabled = motionEnabled,
            maxFontSize = 72.sp,
        )
        Text("TOTAL PLAYS", style = wrappedLabelStyle(), maxLines = 1)
    }
    WrappedPills(
        labels = listOfNotNull(formatDurationShort(data.totalPlaytimeMs).takeIf { it.isNotEmpty() }) + trio.map { it.first.title },
        palette = palette,
        visible = visible,
        motionEnabled = motionEnabled,
    )
    Button(
        onClick = onShare,
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        colors = ButtonDefaults.buttonColors(containerColor = palette.ink, contentColor = palette.background),
    ) {
        Icon(Icons.Outlined.Share, contentDescription = null)
        Spacer(Modifier.width(10.dp))
        Text("Share Summary", style = wrappedLabelStyle(), maxLines = 1)
    }
    OutlinedButton(
        onClick = onOpenReceipt,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, palette.ink.copy(alpha = 0.55f)),
    ) {
        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Listening Receipt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

private fun formatNumber(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

private fun formatDurationShort(ms: Long): String {
    if (ms <= 0L) return ""
    val totalMins = ms / 60_000L
    val hours = totalMins / 60L
    val mins = totalMins % 60L
    return when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m"
        hours > 0L -> "${hours}h"
        else -> "${mins}m"
    }
}

private fun formatHourShortLabel(hour24: Int): String {
    val h = ((hour24 % 24) + 24) % 24
    return when {
        h == 0 -> "12a"
        h < 12 -> "${h}a"
        h == 12 -> "12p"
        else -> "${h - 12}p"
    }
}

private fun formatHourFullLabel(hour24: Int): String {
    val h = ((hour24 % 24) + 24) % 24
    val amPm = if (h < 12) "AM" else "PM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return "$h12:00 $amPm"
}
