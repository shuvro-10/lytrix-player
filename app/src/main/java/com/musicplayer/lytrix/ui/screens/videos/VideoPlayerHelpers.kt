@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.videos

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.musicplayer.lytrix.feature.video.VideoEnhanceConfig
import com.musicplayer.lytrix.feature.video.VideoSubtitleEdge
import com.musicplayer.lytrix.feature.video.VideoSubtitleFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

internal val NextButtonBlackAlpha = Color.Black.copy(alpha = 0.36f)

internal data class VideoTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val subLabel: String,
    val isSelected: Boolean,
    val trackGroup: TrackGroup,
)

/**
 * Nosved-inspired Dolby Vision -> H.265 (HEVC) fallback selector.
 * Prevents black-screen playback on devices without native Dolby Vision decoders.
 */
@OptIn(UnstableApi::class)
internal object DolbyVisionFallbackCodecSelector : MediaCodecSelector {
    override fun getDecoderInfos(
        mimeType: String,
        requiresSecureDecoder: Boolean,
        requiresTunnelingDecoder: Boolean,
    ): List<MediaCodecInfo> {
        val primary = MediaCodecUtil.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
        if (primary.isNotEmpty() || mimeType != MimeTypes.VIDEO_DOLBY_VISION) {
            return primary
        }
        return MediaCodecUtil.getDecoderInfos(MimeTypes.VIDEO_H265, requiresSecureDecoder, requiresTunnelingDecoder)
    }
}

internal fun extractVideoTracks(player: ExoPlayer, trackType: Int): List<VideoTrackOption> {
    val result = mutableListOf<VideoTrackOption>()
    player.currentTracks.groups.forEachIndexed { gIdx, group ->
        if (group.type != trackType) return@forEachIndexed
        for (tIdx in 0 until group.length) {
            val fmt = group.getTrackFormat(tIdx)
            val lang = fmt.language?.takeIf { it.isNotBlank() && it != "und" }?.let { code ->
                runCatching { Locale.forLanguageTag(code).getDisplayLanguage(Locale.ENGLISH) }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: code.uppercase(Locale.ROOT)
            }
            val rawLabel = fmt.label?.takeIf { it.isNotBlank() }
            val title = when {
                rawLabel != null && lang != null && !rawLabel.contains(lang, ignoreCase = true) -> "$rawLabel ($lang)"
                rawLabel != null -> rawLabel
                lang != null -> lang
                else -> "Track ${result.size + 1}"
            }
            val sub = buildList {
                fmt.sampleMimeType?.substringAfterLast('/')?.uppercase(Locale.ROOT)?.let { add(it) }
                if (trackType == C.TRACK_TYPE_AUDIO) {
                    if (fmt.channelCount > 0) add("${fmt.channelCount}ch")
                    if (fmt.sampleRate > 0) add("${fmt.sampleRate / 1000} kHz")
                }
            }.joinToString(" • ")
            result.add(
                VideoTrackOption(
                    groupIndex = gIdx,
                    trackIndex = tIdx,
                    label = title,
                    subLabel = sub,
                    isSelected = group.isTrackSelected(tIdx),
                    trackGroup = group.mediaTrackGroup,
                ),
            )
        }
    }
    return result
}

internal fun selectVideoTrack(player: ExoPlayer, trackType: Int, option: VideoTrackOption) {
    val params = player.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(trackType, false)
        .setOverrideForType(TrackSelectionOverride(option.trackGroup, option.trackIndex))
        .build()
    player.trackSelectionParameters = params
}

internal fun disableVideoTrackType(player: ExoPlayer, trackType: Int) {
    val params = player.trackSelectionParameters
        .buildUpon()
        .clearOverridesOfType(trackType)
        .setTrackTypeDisabled(trackType, true)
        .build()
    player.trackSelectionParameters = params
}

internal fun setWindowBrightness(activity: Activity?, fraction: Float) {
    val window = activity?.window ?: return
    val lp = window.attributes
    lp.screenBrightness = fraction.coerceIn(0.02f, 1.0f)
    window.attributes = lp
}

internal fun resetWindowBrightness(activity: Activity?) {
    val window = activity?.window ?: return
    val lp = window.attributes
    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    window.attributes = lp
}

internal fun readInitialBrightness(activity: Activity?): Float {
    val attr = activity?.window?.attributes?.screenBrightness ?: -1f
    if (attr in 0f..1f) return attr
    return runCatching {
        val sys = android.provider.Settings.System.getInt(
            activity?.contentResolver,
            android.provider.Settings.System.SCREEN_BRIGHTNESS,
            128,
        )
        (sys / 255f).coerceIn(0.05f, 1f)
    }.getOrDefault(0.5f)
}

/**
 * Applies real-time Smart Enhance ColorMatrix via GPU RenderEffect on API 31+ (zero APK bloat).
 */
internal fun applyVideoEnhanceRenderEffect(view: View?, config: VideoEnhanceConfig) {
    if (view == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    if (config.isNeutral) {
        view.setRenderEffect(null)
    } else {
        val matrix = ColorMatrix(VideoEnhanceConfig.buildColorMatrixValues(config))
        val filter = ColorMatrixColorFilter(matrix)
        view.setRenderEffect(RenderEffect.createColorFilterEffect(filter))
    }
}

internal fun resolveSubtitleTypeface(font: VideoSubtitleFont, bold: Boolean): Typeface {
    val base = when (font) {
        VideoSubtitleFont.DEFAULT -> Typeface.DEFAULT
        VideoSubtitleFont.SANS -> Typeface.SANS_SERIF
        VideoSubtitleFont.SERIF -> Typeface.SERIF
        VideoSubtitleFont.MONOSPACE -> Typeface.MONOSPACE
    }
    return Typeface.create(base, if (bold) Typeface.BOLD else Typeface.NORMAL)
}

internal fun resolveSubtitleEdgeType(edge: VideoSubtitleEdge): Int = when (edge) {
    VideoSubtitleEdge.OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
    VideoSubtitleEdge.DROP_SHADOW -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
    VideoSubtitleEdge.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
}

internal fun grabVideoFrameBitmap(playerView: PlayerView?): Bitmap? {
    val textureView = playerView?.videoSurfaceView as? TextureView ?: return null
    if (!textureView.isAvailable || textureView.width <= 0 || textureView.height <= 0) return null
    return runCatching { textureView.bitmap }.getOrNull()
}

internal suspend fun saveBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    videoTitle: String,
): Boolean = withContext(Dispatchers.IO) {
    try {
        val safeTitle = videoTitle
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(36)
            .ifBlank { "video" }
        val fileName = "Lytrix_${safeTitle}_${System.currentTimeMillis()}.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Lytrix")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    resolver.delete(uri, null, null)
                    return@withContext false
                }
            } ?: return@withContext false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Lytrix")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) return@withContext false
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                @Suppress("DEPRECATION")
                put(MediaStore.Images.Media.DATA, file.absolutePath)
            }
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            true
        }
    } catch (_: Exception) {
        false
    } finally {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}

internal fun formatSleepTimerShort(remainingSec: Int?, endOfVideo: Boolean): String? = when {
    endOfVideo -> "End of video"
    remainingSec != null && remainingSec > 0 -> {
        val m = remainingSec / 60
        val s = remainingSec % 60
        String.format(Locale.US, "%02d:%02d", m, s)
    }
    else -> null
}

/**
 * 1:1 port of Next Player's PlayerButton.kt (circular tonal/glass button with optional long-click).
 */
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NextPlayerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    containerColor: Color = Color.Transparent,
    contentColor: Color = Color.White,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val resolvedContainer = if (enabled) containerColor else containerColor.copy(alpha = 0.2f)
    val resolvedContent = if (enabled) contentColor else contentColor.copy(alpha = 0.38f)

    CompositionLocalProvider(LocalContentColor provides resolvedContent) {
        Box(
            modifier = modifier
                .clip(CircleShape)
                .background(resolvedContainer)
                .combinedClickable(
                    enabled = enabled,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * 1:1 port of Next Player's MaterialYouSlider from PlayerSeekbar.kt:
 * 8.dp rounded track with 12.dp split gap around a sleek 4.dp x 20.dp rounded pill thumb.
 */
@Composable
internal fun NextPlayerSeekbar(
    value: Float,
    duration: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeMax = duration.coerceAtLeast(1f)
    val clampedValue = value.coerceIn(0f, safeMax)
    val interactionSource = remember { MutableInteractionSource() }
    val sliderState = remember(safeMax) {
        SliderState(value = clampedValue, trackRange = 0f..safeMax)
    }
    sliderState.value = clampedValue
    val trackHeight = 8.dp
    val trackThumbGapWidth = 12.dp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Slider(
            state = sliderState,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            interactionSource = interactionSource,
            modifier = modifier
                .fillMaxWidth()
                .height(26.dp),
            track = { state ->
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackHeight),
                ) {
                    val range = (state.trackRange.endInclusive - state.trackRange.start).coerceAtLeast(1f)
                    val playedFraction = ((state.value - state.trackRange.start) / range).coerceIn(0f, 1f)
                    val playedPixels = size.width * playedFraction
                    val endRadius = size.height / 2f
                    val innerRadius = 2.dp.toPx()
                    val gapHalf = trackThumbGapWidth.toPx() / 2f
                    val leftEnd = (playedPixels - gapHalf).coerceIn(0f, size.width)
                    val rightStart = (playedPixels + gapHalf).coerceIn(0f, size.width)

                    if (rightStart < size.width) {
                        drawSplitRoundedRect(
                            offset = Offset(rightStart, 0f),
                            size = Size(size.width - rightStart, size.height),
                            color = accentColor.copy(alpha = 0.36f),
                            startCornerRadius = innerRadius,
                            endCornerRadius = endRadius,
                        )
                    }
                    if (leftEnd > 0f) {
                        drawSplitRoundedRect(
                            offset = Offset(0f, 0f),
                            size = Size(leftEnd, size.height),
                            color = accentColor,
                            startCornerRadius = endRadius,
                            endCornerRadius = innerRadius,
                        )
                    }
                }
            },
            thumb = {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(20.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            },
        )
    }
}

private fun DrawScope.drawSplitRoundedRect(
    offset: Offset,
    size: Size,
    color: Color,
    startCornerRadius: Float,
    endCornerRadius: Float,
) {
    val path = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(offset = offset, size = size),
                topLeft = CornerRadius(startCornerRadius, startCornerRadius),
                bottomLeft = CornerRadius(startCornerRadius, startCornerRadius),
                topRight = CornerRadius(endCornerRadius, endCornerRadius),
                bottomRight = CornerRadius(endCornerRadius, endCornerRadius),
            ),
        )
    }
    drawPath(path = path, color = color)
}

/**
 * 1:1 port of Next Player's VerticalProgressView.kt for Volume / Brightness / Boost HUD.
 */
@Composable
internal fun NextVerticalProgressView(
    icon: ImageVector,
    value: Int,
    maxValue: Int = 100,
    accentColor: Color,
    modifier: Modifier = Modifier,
    width: Dp = 32.dp,
    boostColor: Color = Color(0xFFFC6E6E),
) {
    val normalizedValue = value.coerceIn(0, maxValue)
    val fillFraction = normalizedValue.toFloat() / maxValue.coerceAtLeast(1).toFloat()
    val isBoostActive = maxValue > 100 && value > 100
    val fillColor = if (isBoostActive) boostColor else accentColor

    Column(
        modifier = modifier
            .heightIn(max = 220.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier.size(width),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = normalizedValue.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .width(width)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(width)
                    .fillMaxHeight(fillFraction)
                    .background(fillColor),
            )
        }
        Box(
            modifier = Modifier.size(width),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isBoostActive) boostColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Next Player style centered info pill (seek delta, zoom %, aspect ratio, 2x speed).
 */
@Composable
internal fun NextInfoBadge(
    text: String,
    icon: ImageVector? = null,
    accentColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.72f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}
