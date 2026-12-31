package com.musicplayer.lytrix.ui

import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH
import com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE
import com.musicplayer.lytrix.feature.radio.LiveRadioArtworkLoader
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.ui.component.FrostedIceMath
import com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay
import com.musicplayer.lytrix.ui.component.holidaySnowLedge
import com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActiveFor
import com.musicplayer.lytrix.ui.theme.AppearanceMath
import com.musicplayer.lytrix.ui.theme.AppearanceSettingsState
import com.musicplayer.lytrix.ui.theme.LocalAppearanceSettings
import com.musicplayer.lytrix.ui.theme.MiniPlayerBackground
import com.musicplayer.lytrix.ui.theme.MiniPlayerButton
import com.musicplayer.lytrix.ui.theme.MiniPlayerStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Smooth 12-lobe Material 3 Expressive scalloped "cookie" shape for artwork.
 */
private val ScallopedCookieShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseRadius = min(size.width, size.height) / 2f
    val lobes = 12
    val amplitude = 0.068f
    val meanRadius = baseRadius * (1f - amplitude)
    val steps = 120
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val r = meanRadius + baseRadius * amplitude * cos(lobes * theta).toFloat()
        val x = cx + r * cos(theta).toFloat()
        val y = cy + r * sin(theta).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * Unified, borderless Material 3 Expressive MiniPlayer shared across BOTH Offline & Online playback.
 * Supports 3 layout styles (Expressive, Modern, Classic), 4 background modes (Themed, Song Gradient,
 * Blurred Artwork, Solid Black), customizable/reorderable buttons, and configurable swipe physics.
 */
@Composable
fun LytrixMiniPlayer(
    song: Song,
    isOnline: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    currentPosition: Long,
    duration: Long,
    accentColor: Color,
    isFavorite: Boolean = false,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onExpand: () -> Unit,
    onDismiss: () -> Unit = {},
    currentTheme: String = "Solid Default",
    themeFont: FontFamily = FontFamily.Default,
    appearanceOverride: AppearanceSettingsState? = null,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val appearance = appearanceOverride ?: LocalAppearanceSettings.current

    val style = appearance.miniPlayerStyle
    val bgStyle = appearance.miniPlayerBackground
    val buttons = appearance.miniPlayerButtons
    val isVideoThemeActive = isPremiumVideoThemeActive(currentTheme)

    val isRadioStream = song.filePath == LIVE_RADIO_FILE_PATH ||
        song.mediaType.equals(LIVE_RADIO_MEDIA_TYPE, ignoreCase = true)

    val artData = if (isPreview && song.uriString.isBlank() && song.albumArtUriString.isNullOrBlank()) {
        null
    } else {
        rememberEmbeddedArt(context, song)
    }

    val safeArtModel = remember(artData, isRadioStream, song.albumArtUriString, song.uriString, isPreview) {
        when {
            isRadioStream -> artData ?: song.albumArtUriString?.takeIf { it.isNotBlank() }
            isPreview -> artData ?: song.albumArtUriString?.takeIf { it.isNotBlank() } ?: song.uriString.takeIf { it.isNotBlank() }
            else -> artData ?: song.uriString.takeIf { it.isNotBlank() }
        }
    }

    val artworkLoader = remember(isRadioStream, context) {
        if (isRadioStream) LiveRadioArtworkLoader.get(context.applicationContext) else context.imageLoader
    }

    // Extract dynamic song palette only when Song Gradient background is selected
    var paletteColors by remember(song.id, bgStyle) { mutableStateOf<List<Color>>(emptyList()) }
    LaunchedEffect(song.id, safeArtModel, isRadioStream, bgStyle) {
        if (bgStyle != MiniPlayerBackground.GRADIENT || safeArtModel == null) {
            paletteColors = emptyList()
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            try {
                val req = ImageRequest.Builder(context)
                    .data(safeArtModel)
                    .allowHardware(false)
                    .apply {
                        if (!isRadioStream && (artData == null || artData == song.uriString) && song.isVideo) {
                            videoFrameMillis(1000)
                        }
                    }
                    .build()
                val result = artworkLoader.execute(req)
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    val palette = Palette.from(bitmap).maximumColorCount(8).generate()
                    val swatches = listOfNotNull(
                        palette.dominantSwatch,
                        palette.vibrantSwatch,
                        palette.mutedSwatch,
                        palette.darkVibrantSwatch,
                    )
                    if (swatches.isNotEmpty()) {
                        paletteColors = swatches.map { Color(it.rgb) }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    val videoThemeColors = remember(currentTheme, accentColor) {
        when (currentTheme) {
            "Cyber City" -> listOf(Color(0xFF9D4EDD), Color(0xFF00F2FE))
            "Campside Rain" -> listOf(Color(0xFF10B981), Color(0xFFA5D6A7))
            "Cat Rain" -> listOf(Color(0xFF3B82F6), Color(0xFF87CEEB))
            "Cartoon Walk" -> listOf(Color(0xFFF59E0B), Color(0xFFFFD700))
            "Summer Home" -> listOf(Color(0xFF00E5FF), Color(0xFF84FFFF))
            "Summer Village" -> listOf(Color(0xFF00E676), Color(0xFF69F0AE))
            "Snowy Home" -> listOf(Color(0xFF00BFFF), Color(0xFFE0FFFF))
            else -> listOf(accentColor, accentColor.copy(alpha = 0.65f))
        }
    }

    val scheme = MaterialTheme.colorScheme
    val isLightAppTheme = scheme.background.luminance() > 0.5f
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isLifecycleActive = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    // Effective background: only fallback Blurred Artwork -> Themed if non-preview song has no cover
    val effectiveBgStyle = if (!isPreview && bgStyle == MiniPlayerBackground.BLURRED_ARTWORK && safeArtModel == null) {
        MiniPlayerBackground.THEMED
    } else {
        bgStyle
    }

    val usesDarkForeground = when (effectiveBgStyle) {
        MiniPlayerBackground.GRADIENT,
        MiniPlayerBackground.BLURRED_ARTWORK,
        MiniPlayerBackground.SOLID_BLACK -> true
        MiniPlayerBackground.THEMED -> isVideoThemeActive
    }

    val themedContainerColor = when {
        isVideoThemeActive -> Color(0xFF161618)
        style == MiniPlayerStyle.EXPRESSIVE -> scheme.primaryContainer
        else -> scheme.surfaceContainerHigh
    }

    val primaryTextColor = when {
        usesDarkForeground -> Color.White
        style == MiniPlayerStyle.EXPRESSIVE -> scheme.onPrimaryContainer
        else -> scheme.onSurface
    }
    val secondaryTextColor = when {
        usesDarkForeground -> Color.White.copy(alpha = 0.74f)
        style == MiniPlayerStyle.EXPRESSIVE -> scheme.onPrimaryContainer.copy(alpha = 0.76f)
        else -> scheme.onSurfaceVariant
    }

    val playButtonContainer = when {
        effectiveBgStyle == MiniPlayerBackground.GRADIENT ||
            effectiveBgStyle == MiniPlayerBackground.BLURRED_ARTWORK -> Color.White.copy(alpha = 0.92f)
        effectiveBgStyle == MiniPlayerBackground.SOLID_BLACK -> scheme.primary
        isVideoThemeActive -> videoThemeColors[0]
        style == MiniPlayerStyle.EXPRESSIVE -> scheme.primary
        else -> scheme.primary
    }
    val playButtonContent = when {
        effectiveBgStyle == MiniPlayerBackground.GRADIENT ||
            effectiveBgStyle == MiniPlayerBackground.BLURRED_ARTWORK -> Color.Black
        effectiveBgStyle == MiniPlayerBackground.SOLID_BLACK -> scheme.onPrimary
        isVideoThemeActive -> if (videoThemeColors[0].luminance() > 0.5f) Color.Black else Color.White
        else -> scheme.onPrimary
    }

    val configuration = LocalConfiguration.current
    val isLandscape = !isPreview && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val cardHeight = when {
        isLandscape -> 54.dp
        style == MiniPlayerStyle.EXPRESSIVE -> 66.dp
        else -> 68.dp
    }
    val cornerRadius = when {
        style == MiniPlayerStyle.EXPRESSIVE -> cardHeight / 2
        isLandscape -> 18.dp
        else -> 20.dp
    }
    val cardShape = RoundedCornerShape(cornerRadius)

    val isWinterFrost = !isPreview && rememberIsWinterFrostActiveFor(FrostedIceMath.FrostTarget.MINI_PLAYER)

    val targetProgress = when {
        isRadioStream -> if (isPlaying) 1f else 0f
        duration > 0L -> (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 280),
        label = "unified_mini_progress",
    )

    // Smooth rotation for Expressive Cookie Artwork shape motion (paused when app leaves foreground)
    var cookieRotationDeg by remember { mutableFloatStateOf(0f) }
    val shouldSpinCookie = isLifecycleActive &&
        style == MiniPlayerStyle.EXPRESSIVE &&
        appearance.miniPlayerCookieArtwork &&
        appearance.miniPlayerShapeMotion &&
        isPlaying &&
        !isBuffering

    LaunchedEffect(shouldSpinCookie) {
        if (!shouldSpinCookie) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withInfiniteAnimationFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((nanos - lastNanos).coerceIn(0L, 64_000_000L)) / 1_000_000_000f
                    cookieRotationDeg = (cookieRotationDeg + dtSec * 14f) % 360f
                }
                lastNanos = nanos
            }
        }
    }

    // Swipe physics (configured via Appearance -> Gestures)
    val offsetXAnimatable = remember { Animatable(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    val baseSwipePx = with(density) { 80.dp.toPx() }
    val swipeThresholdPx = remember(baseSwipePx, appearance.swipeSensitivity) {
        AppearanceMath.computeSwipeThresholdPx(baseSwipePx, appearance.swipeSensitivity)
    }
    val verticalSwipeThresholdPx = with(density) { 52.dp.toPx() }

    val c1 by animateColorAsState(
        targetValue = paletteColors.getOrNull(0) ?: if (isPreview) Color(0xFFE11D48) else accentColor,
        animationSpec = tween(durationMillis = 420),
        label = "mini_c1",
    )
    val c2 by animateColorAsState(
        targetValue = paletteColors.getOrNull(1) ?: Color(0xFF7C3AED),
        animationSpec = tween(durationMillis = 420),
        label = "mini_c2",
    )
    val c3 by animateColorAsState(
        targetValue = paletteColors.getOrNull(2) ?: c1,
        animationSpec = tween(durationMillis = 420),
        label = "mini_c3",
    )
    val c4 by animateColorAsState(
        targetValue = paletteColors.getOrNull(3) ?: if (isPreview) Color(0xFF0EA5E9) else c2,
        animationSpec = tween(durationMillis = 420),
        label = "mini_c4",
    )

    val outerModifier = if (isPreview) {
        modifier.fillMaxWidth()
    } else {
        modifier
            .fillMaxWidth()
            .padding(
                start = if (isLandscape) 0.dp else 12.dp,
                end = if (isLandscape) 0.dp else 12.dp,
                top = 4.dp,
                bottom = if (isLandscape) 6.dp else 40.dp,
            )
    }

    Box(
        modifier = outerModifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        val cardWidthModifier = if (isLandscape) Modifier.width(420.dp) else Modifier.fillMaxWidth()
        val gestureModifier = if (isPreview) {
            Modifier
        } else {
            Modifier
                .clickable(onClick = onExpand)
                .pointerInput(appearance.swipeToChangeTrack, swipeThresholdPx, appearance.hapticsEnabled) {
                    detectDragGestures(
                        onDragEnd = {
                            if (totalDragY > verticalSwipeThresholdPx) {
                                if (appearance.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onDismiss()
                            } else if (totalDragY < -verticalSwipeThresholdPx) {
                                onExpand()
                            } else if (appearance.swipeToChangeTrack && offsetXAnimatable.value > swipeThresholdPx) {
                                if (appearance.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSkipPrevious()
                            } else if (appearance.swipeToChangeTrack && offsetXAnimatable.value < -swipeThresholdPx) {
                                if (appearance.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSkipNext()
                            }
                            coroutineScope.launch {
                                offsetXAnimatable.animateTo(0f, spring(stiffness = Spring.StiffnessLow))
                            }
                            totalDragY = 0f
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                offsetXAnimatable.animateTo(0f, spring(stiffness = Spring.StiffnessLow))
                            }
                            totalDragY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDragY += dragAmount.y
                            if (appearance.swipeToChangeTrack) {
                                coroutineScope.launch {
                                    offsetXAnimatable.snapTo(offsetXAnimatable.value + dragAmount.x)
                                }
                            }
                        },
                    )
                }
        }

        val backgroundModifier = when (effectiveBgStyle) {
            MiniPlayerBackground.SOLID_BLACK -> Modifier.background(Color.Black)
            MiniPlayerBackground.GRADIENT -> Modifier.drawWithCache {
                val width = size.width
                val height = size.height
                val startGlow = Brush.radialGradient(
                    listOf(c1.copy(alpha = 0.82f), c1.copy(alpha = 0.38f), Color.Transparent),
                    center = Offset(width * 0.12f, height * 0.42f),
                    radius = width * 0.72f,
                )
                val endGlow = Brush.radialGradient(
                    listOf(c2.copy(alpha = 0.78f), c2.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(width * 0.88f, height * 0.58f),
                    radius = width * 0.72f,
                )
                val topGlow = Brush.radialGradient(
                    listOf(c3.copy(alpha = 0.58f), Color.Transparent),
                    center = Offset(width * 0.52f, height * 0.05f),
                    radius = width * 0.54f,
                )
                val bottomGlow = Brush.radialGradient(
                    listOf(c4.copy(alpha = 0.46f), Color.Transparent),
                    center = Offset(width * 0.46f, height * 1.05f),
                    radius = width * 0.54f,
                )
                onDrawBehind {
                    drawRect(Color.Black)
                    drawRect(startGlow)
                    drawRect(endGlow)
                    drawRect(topGlow)
                    drawRect(bottomGlow)
                    drawRect(Color.Black.copy(alpha = 0.24f))
                }
            }
            MiniPlayerBackground.BLURRED_ARTWORK -> Modifier.background(Color.Black)
            MiniPlayerBackground.THEMED -> {
                if (isVideoThemeActive) {
                    Modifier.background(
                        Brush.horizontalGradient(
                            listOf(
                                videoThemeColors[0].copy(alpha = 0.22f),
                                Color(0xFF161618),
                                videoThemeColors.getOrElse(1) { videoThemeColors[0] }.copy(alpha = 0.14f),
                            )
                        )
                    )
                } else {
                    Modifier.background(themedContainerColor)
                }
            }
        }

        Box(
            modifier = cardWidthModifier
                .height(cardHeight)
                .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
                .then(
                    if (!isPreview) {
                        Modifier.holidaySnowLedge(
                            id = "lytrix_mini_player",
                            cornerRadius = cornerRadius,
                            open = true,
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(cardShape)
                    .then(backgroundModifier)
                    .then(gestureModifier)
                    .testTag("mini_player"),
            ) {
            // Optional Blurred Artwork backdrop layer (also renders rich blurred sample in preview)
            if (effectiveBgStyle == MiniPlayerBackground.BLURRED_ARTWORK) {
                if (safeArtModel != null) {
                    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.fillMaxSize().blur(22.dp)
                    } else {
                        Modifier.fillMaxSize().graphicsLayer {
                            scaleX = 1.25f
                            scaleY = 1.25f
                        }
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(safeArtModel)
                            .crossfade(true)
                            .apply {
                                if (!isRadioStream && (artData == null || artData == song.uriString) && song.isVideo) {
                                    videoFrameMillis(1000)
                                }
                            }
                            .build(),
                        imageLoader = artworkLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = blurMod,
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.48f else 0.62f))
                    )
                } else if (isPreview) {
                    // Simulated softly blurred album cover backdrop when no real song is playing
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF312E81),
                                        Color(0xFF831843),
                                        Color(0xFF0F172A),
                                    )
                                )
                            )
                            .background(Color.Black.copy(alpha = 0.36f))
                    )
                }
            }

            val artSlotMaskCenterX = 10.dp + if (style == MiniPlayerStyle.CLASSIC || (appearance.miniPlayerShowProgress && (style == MiniPlayerStyle.EXPRESSIVE || style == MiniPlayerStyle.MODERN))) 23.dp else 22.dp
            val artSlotMaskRadius = if (style == MiniPlayerStyle.CLASSIC || (appearance.miniPlayerShowProgress && (style == MiniPlayerStyle.EXPRESSIVE || style == MiniPlayerStyle.MODERN))) 24.dp else 23.dp
            FrostedIceSkatersOverlay(
                cornerRadius = cornerRadius,
                isLightSurface = !usesDarkForeground && isLightAppTheme,
                compact = true,
                artworkMaskCenterX = artSlotMaskCenterX,
                artworkMaskRadius = artSlotMaskRadius,
                enabled = isWinterFrost,
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (style == MiniPlayerStyle.EXPRESSIVE) 10.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // ======================================================
                // 1. Artwork + Optional Progress Ring (Style-Aware)
                // ======================================================
                val showRingProgress = appearance.miniPlayerShowProgress &&
                    (style == MiniPlayerStyle.EXPRESSIVE || style == MiniPlayerStyle.MODERN)
                val artworkClickable = !isPreview &&
                    style == MiniPlayerStyle.EXPRESSIVE &&
                    appearance.miniPlayerArtworkPlayback

                val artworkShape: Shape = when (style) {
                    MiniPlayerStyle.EXPRESSIVE -> if (appearance.miniPlayerCookieArtwork) ScallopedCookieShape else CircleShape
                    MiniPlayerStyle.MODERN -> CircleShape
                    MiniPlayerStyle.CLASSIC -> RoundedCornerShape(12.dp)
                }

                val artSlotSize = when {
                    style == MiniPlayerStyle.CLASSIC -> 46.dp
                    showRingProgress -> 46.dp
                    else -> 44.dp
                }
                val innerArtSize = when {
                    style == MiniPlayerStyle.CLASSIC -> 46.dp
                    style == MiniPlayerStyle.EXPRESSIVE && showRingProgress -> 34.dp
                    style == MiniPlayerStyle.MODERN && showRingProgress -> 30.dp
                    else -> 42.dp
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(artSlotSize),
                ) {
                    if (showRingProgress) {
                        LytrixWavyCircularProgress(
                            progress = animatedProgress,
                            isBuffering = isOnline && isBuffering && isLifecycleActive,
                            isPlaying = isPlaying && isLifecycleActive,
                            color = primaryTextColor,
                            trackColor = primaryTextColor.copy(alpha = 0.20f),
                            strokeWidth = 2.6.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    val artContainerMod = Modifier
                        .size(innerArtSize)
                        .graphicsLayer {
                            if (style == MiniPlayerStyle.EXPRESSIVE && appearance.miniPlayerCookieArtwork) {
                                rotationZ = cookieRotationDeg
                            }
                        }
                        .clip(artworkShape)
                        .background(
                            if (usesDarkForeground) Color.White.copy(alpha = 0.16f)
                            else scheme.surfaceContainerHighest
                        )
                        .then(
                            if (artworkClickable) {
                                Modifier.clickable {
                                    if (appearance.hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onPlayPause()
                                }
                            } else {
                                Modifier
                            }
                        )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = artContainerMod,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (style == MiniPlayerStyle.EXPRESSIVE && appearance.miniPlayerCookieArtwork) {
                                        rotationZ = -cookieRotationDeg
                                    }
                                },
                        ) {
                            var artFailed by remember(song.id, safeArtModel) { mutableStateOf(false) }
                            if (safeArtModel != null && !artFailed) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(safeArtModel)
                                        .crossfade(true)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .apply {
                                            if (!isRadioStream && (artData == null || artData == song.uriString) && song.isVideo) {
                                                videoFrameMillis(1000)
                                            }
                                        }
                                        .build(),
                                    imageLoader = artworkLoader,
                                    contentDescription = "Cover",
                                    contentScale = ContentScale.Crop,
                                    onError = { artFailed = true },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (isPreview) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFFE11D48), Color(0xFF7C3AED), Color(0xFF0EA5E9))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (isRadioStream) Icons.Rounded.Radio else Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = primaryTextColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(11.dp))

                // ======================================================
                // 2. Song Title & Artist (Metrolist-style smooth marquee)
                // ======================================================
                val marqueeMod = if (!isPreview && isLifecycleActive) {
                    Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 2_500,
                    )
                } else {
                    Modifier
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = song.title,
                        fontFamily = themeFont,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = marqueeMod,
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = song.artist,
                        fontFamily = themeFont,
                        fontSize = 12.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = marqueeMod,
                    )
                }

                // ======================================================
                // 3. Customizable & Reorderable Transport/Action Buttons
                // ======================================================
                if (buttons.isNotEmpty()) {
                    val compactButtons = buttons.size >= 4
                    val iconBtnSize = if (compactButtons) 34.dp else 38.dp
                    val playBtnSize = if (compactButtons) 38.dp else 42.dp
                    val iconSize = if (compactButtons) 20.dp else 23.dp

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (compactButtons) 2.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        buttons.forEach { button ->
                            when (button) {
                                MiniPlayerButton.PREVIOUS -> {
                                    IconButton(
                                        onClick = {
                                            if (!isPreview) {
                                                if (appearance.hapticsEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                onSkipPrevious()
                                            }
                                        },
                                        modifier = Modifier.size(iconBtnSize),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipPrevious,
                                            contentDescription = "Previous",
                                            tint = primaryTextColor.copy(alpha = 0.90f),
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }
                                }
                                MiniPlayerButton.PLAY_PAUSE -> {
                                    FilledIconButton(
                                        onClick = {
                                            if (!isPreview) {
                                                if (appearance.hapticsEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                onPlayPause()
                                            }
                                        },
                                        modifier = Modifier.size(playBtnSize).bouncePress(),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = playButtonContainer,
                                            contentColor = playButtonContent,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }
                                }
                                MiniPlayerButton.NEXT -> {
                                    IconButton(
                                        onClick = {
                                            if (!isPreview) {
                                                if (appearance.hapticsEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                onSkipNext()
                                            }
                                        },
                                        modifier = Modifier.size(iconBtnSize),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = "Next",
                                            tint = primaryTextColor.copy(alpha = 0.90f),
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }
                                }
                                MiniPlayerButton.LIKE -> {
                                    IconButton(
                                        onClick = {
                                            if (!isPreview) {
                                                if (appearance.hapticsEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                onToggleFavorite()
                                            }
                                        },
                                        modifier = Modifier.size(iconBtnSize),
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (isFavorite) Color(0xFFFF4D6D) else primaryTextColor.copy(alpha = 0.88f),
                                            modifier = Modifier.size(iconSize - 1.dp),
                                        )
                                    }
                                }
                                MiniPlayerButton.PLAYLIST -> {
                                    IconButton(
                                        onClick = {
                                            if (!isPreview) {
                                                if (appearance.hapticsEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                onAddToPlaylist()
                                            }
                                        },
                                        modifier = Modifier.size(iconBtnSize),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                            contentDescription = "Add to playlist",
                                            tint = primaryTextColor.copy(alpha = 0.88f),
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ======================================================
            // 4. Classic Bottom Slim Progress Bar
            // ======================================================
            if (style == MiniPlayerStyle.CLASSIC && appearance.miniPlayerShowProgress) {
                val trackColor = when {
                    isWinterFrost && isLightAppTheme && !usesDarkForeground -> Color(0xFF1D4ED8).copy(alpha = 0.14f)
                    isWinterFrost -> Color(0xFF7DD3FC).copy(alpha = 0.18f)
                    usesDarkForeground -> Color.White.copy(alpha = 0.16f)
                    else -> scheme.surfaceContainerHighest
                }
                val fillBrush = when {
                    isWinterFrost && isLightAppTheme && !usesDarkForeground -> Brush.horizontalGradient(
                        listOf(Color(0xFF2563EB), Color(0xFF38BDF8))
                    )
                    isWinterFrost -> Brush.horizontalGradient(listOf(Color(0xFF7DD3FC), Color.White))
                    usesDarkForeground -> Brush.horizontalGradient(listOf(Color.White, Color.White.copy(alpha = 0.82f)))
                    isVideoThemeActive -> Brush.horizontalGradient(videoThemeColors)
                    else -> Brush.horizontalGradient(listOf(scheme.primary, scheme.primary.copy(alpha = 0.78f)))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isWinterFrost) {
                                Modifier.padding(horizontal = 12.dp, vertical = 2.dp).height(2.5.dp).clip(CircleShape)
                            } else {
                                Modifier.height(2.5.dp)
                            }
                        )
                        .align(Alignment.BottomCenter)
                        .background(trackColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(2.5.dp)
                            .background(fillBrush),
                    )
                }
            }
            }
        }
    }
}
