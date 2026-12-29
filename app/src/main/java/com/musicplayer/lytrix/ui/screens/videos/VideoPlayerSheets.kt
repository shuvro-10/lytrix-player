@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.musicplayer.lytrix.ui.screens.videos

import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.musicplayer.lytrix.feature.video.VideoAspectMode
import com.musicplayer.lytrix.feature.video.VideoEnhanceConfig
import com.musicplayer.lytrix.feature.video.VideoEnhancePreset
import com.musicplayer.lytrix.feature.video.VideoSubtitleEdge
import com.musicplayer.lytrix.feature.video.VideoSubtitleFont
import com.musicplayer.lytrix.model.Video
import com.musicplayer.lytrix.ui.VideosViewModel
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 1:1 port of Nosved Player's adaptive side/bottom sheet container:
 * - Landscape: slides in from the right edge (50% width, topStart/bottomStart 24.dp rounded, 1.dp border)
 * - Portrait: slides up from the bottom (full width, 40x4dp drag pill, topStart/topEnd 24.dp rounded, max 88% height)
 */
@Composable
internal fun NosvedAdaptiveSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    landscapeWidthFraction: Float = 0.48f,
    content: @Composable ColumnScope.(isLandscape: Boolean) -> Unit,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    BackHandler(enabled = visible) { onDismiss() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (isLandscape) Alignment.CenterEnd else Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        val enterAnim = if (isLandscape) {
            slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(280, easing = LinearOutSlowInEasing),
            )
        } else {
            slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(280, easing = LinearOutSlowInEasing),
            )
        }
        val exitAnim = if (isLandscape) {
            slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(220, easing = FastOutLinearInEasing),
            )
        } else {
            slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(220, easing = FastOutLinearInEasing),
            )
        }

        val sheetShape = if (isLandscape) {
            RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
        } else {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        }

        AnimatedVisibility(
            visible = visible,
            enter = enterAnim,
            exit = exitAnim,
            modifier = if (isLandscape) {
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(landscapeWidthFraction)
            } else {
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(Alignment.Bottom)
            },
        ) {
            Surface(
                modifier = (if (isLandscape) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .heightIn(max = (configuration.screenHeightDp * 0.86f).dp)
                        .animateContentSize()
                }).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
                shape = sheetShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = if (isLandscape) {
                        Modifier
                            .fillMaxSize()
                            .systemBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(top = 10.dp, bottom = 18.dp)
                    },
                ) {
                    if (!isLandscape) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)),
                            )
                        }
                    }
                    content(isLandscape)
                }
            }
        }
    }
}

@Composable
private fun NosvedSheetHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(
            onClick = onClose,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun NosvedSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun NosvedSliderCard(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (enabled) 0.78f else 0.34f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f),
                )
                Surface(
                    color = if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NosvedStepCircleButton(Icons.Rounded.Remove, "Decrease $label", enabled, onDecrement)
                Slider(
                    value = value.coerceIn(range.start, range.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = range,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        disabledThumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
                        disabledActiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        disabledInactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.14f),
                    ),
                )
                NosvedStepCircleButton(Icons.Rounded.Add, "Increase $label", enabled, onIncrement)
            }
        }
    }
}

@Composable
private fun NosvedStepCircleButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (enabled) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(18.dp),
            tint = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f),
        )
    }
}

/**
 * 1:1 Nosved Smart Enhance Sheet (Off | Default | Custom + quick presets + 5 bordered -100..+100 slider cards).
 */
@Composable
internal fun NosvedEnhanceSheet(
    visible: Boolean,
    config: VideoEnhanceConfig,
    onUpdate: (VideoEnhanceConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    NosvedAdaptiveSheet(visible = visible, onDismiss = onDismiss, landscapeWidthFraction = 0.50f) { isLandscape ->
        val isCustomEditable = config.preset != VideoEnhancePreset.OFF && config.preset != VideoEnhancePreset.DEFAULT
        NosvedSheetHeader(
            icon = Icons.Rounded.AutoAwesome,
            title = "Smart Enhance",
            subtitle = "Active: ${config.preset.label}",
            onClose = onDismiss,
        )
        Spacer(Modifier.height(14.dp))
        NosvedSectionTitle("Enhancement Mode")
        val primaryModes = listOf(VideoEnhancePreset.OFF, VideoEnhancePreset.DEFAULT, VideoEnhancePreset.CUSTOM)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            primaryModes.forEach { mode ->
                val selected = if (mode == VideoEnhancePreset.CUSTOM) isCustomEditable else config.preset == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable {
                            when (mode) {
                                VideoEnhancePreset.OFF -> onUpdate(VideoEnhanceConfig.forPreset(VideoEnhancePreset.OFF))
                                VideoEnhancePreset.DEFAULT -> onUpdate(VideoEnhanceConfig.forPreset(VideoEnhancePreset.DEFAULT))
                                VideoEnhancePreset.CUSTOM -> onUpdate(
                                    config.copy(
                                        preset = VideoEnhancePreset.CUSTOM,
                                        saturation = config.effectiveSaturation,
                                        contrast = config.effectiveContrast,
                                        brightness = config.effectiveBrightness,
                                        gamma = config.effectiveGamma,
                                        hue = config.effectiveHue,
                                    ),
                                )
                                else -> Unit
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                VideoEnhancePreset.VIVID,
                VideoEnhancePreset.CINEMA,
                VideoEnhancePreset.WARM,
                VideoEnhancePreset.COOL,
                VideoEnhancePreset.NIGHT,
                VideoEnhancePreset.CRISP,
            ).forEach { preset ->
                val selected = config.preset == preset
                FilterChip(
                    selected = selected,
                    onClick = { onUpdate(VideoEnhanceConfig.forPreset(preset)) },
                    label = { Text(preset.label, fontSize = 12.sp) },
                    shape = RoundedCornerShape(10.dp),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Text(
                text = "Brightness overlay mode on Android 11 and below (full GPU ColorMatrix on Android 12+).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        NosvedSectionTitle("Color & Contrast Tuning")
        Column(
            modifier = Modifier
                .then(if (isLandscape) Modifier.weight(1f) else Modifier.weight(1f, fill = false))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val sat = config.effectiveSaturation
            val con = config.effectiveContrast
            val bri = config.effectiveBrightness
            val gam = config.effectiveGamma
            val hue = config.effectiveHue
            val fmt: (Int) -> String = { if (it > 0) "+$it" else "$it" }

            NosvedSliderCard(
                label = "Saturation",
                valueText = fmt(sat),
                value = sat.toFloat(),
                range = -100f..100f,
                enabled = isCustomEditable,
                onValueChange = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, saturation = it.roundToInt())) },
                onDecrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, saturation = (sat - 1).coerceIn(-100, 100))) },
                onIncrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, saturation = (sat + 1).coerceIn(-100, 100))) },
            )
            NosvedSliderCard(
                label = "Contrast",
                valueText = fmt(con),
                value = con.toFloat(),
                range = -100f..100f,
                enabled = isCustomEditable,
                onValueChange = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, contrast = it.roundToInt())) },
                onDecrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, contrast = (con - 1).coerceIn(-100, 100))) },
                onIncrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, contrast = (con + 1).coerceIn(-100, 100))) },
            )
            NosvedSliderCard(
                label = "Brightness",
                valueText = fmt(bri),
                value = bri.toFloat(),
                range = -100f..100f,
                enabled = isCustomEditable,
                onValueChange = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, brightness = it.roundToInt())) },
                onDecrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, brightness = (bri - 1).coerceIn(-100, 100))) },
                onIncrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, brightness = (bri + 1).coerceIn(-100, 100))) },
            )
            NosvedSliderCard(
                label = "Gamma",
                valueText = fmt(gam),
                value = gam.toFloat(),
                range = -100f..100f,
                enabled = isCustomEditable,
                onValueChange = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, gamma = it.roundToInt())) },
                onDecrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, gamma = (gam - 1).coerceIn(-100, 100))) },
                onIncrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, gamma = (gam + 1).coerceIn(-100, 100))) },
            )
            NosvedSliderCard(
                label = "Hue",
                valueText = fmt(hue),
                value = hue.toFloat(),
                range = -100f..100f,
                enabled = isCustomEditable,
                onValueChange = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, hue = it.roundToInt())) },
                onDecrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, hue = (hue - 1).coerceIn(-100, 100))) },
                onIncrement = { onUpdate(config.copy(preset = VideoEnhancePreset.CUSTOM, hue = (hue + 1).coerceIn(-100, 100))) },
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

/**
 * 1:1 Nosved Audio Settings Sheet (Smart Audio Boost 100-200% card + bordered Audio Tracks + Disable).
 */
@Composable
internal fun NosvedAudioSheet(
    visible: Boolean,
    tracks: List<VideoTrackOption>,
    audioBoostPercent: Int,
    onSelectTrack: (VideoTrackOption) -> Unit,
    onDisableAudio: () -> Unit,
    onBoostChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    NosvedAdaptiveSheet(visible = visible, onDismiss = onDismiss, landscapeWidthFraction = 0.48f) { isLandscape ->
        val activeTrack = tracks.firstOrNull { it.isSelected }
        NosvedSheetHeader(
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            title = "Audio Settings",
            subtitle = activeTrack?.label ?: if (tracks.isEmpty()) "Default audio" else "Audio muted",
            onClose = onDismiss,
        )
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .then(if (isLandscape) Modifier.weight(1f) else Modifier.weight(1f, fill = false))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NosvedSectionTitle("Smart Audio Boost")
            val gainDb = VideoEnhanceConfig.boostPercentToMillibels(audioBoostPercent) / 100f
            NosvedSliderCard(
                label = if (audioBoostPercent > 100) "Loudness Boost (+${String.format(Locale.US, "%.1f", gainDb)} dB)" else "Loudness Boost",
                valueText = "$audioBoostPercent%",
                value = audioBoostPercent.toFloat(),
                range = 100f..200f,
                onValueChange = { onBoostChange(it.roundToInt()) },
                onDecrement = { onBoostChange((audioBoostPercent - 5).coerceIn(100, 200)) },
                onIncrement = { onBoostChange((audioBoostPercent + 5).coerceIn(100, 200)) },
            )
            Spacer(Modifier.height(4.dp))
            NosvedSectionTitle("Audio Tracks")
            if (tracks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Single default audio track",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                tracks.forEach { track ->
                    NosvedSelectableCard(
                        title = track.label,
                        subtitle = track.subLabel,
                        selected = track.isSelected,
                        onClick = { onSelectTrack(track) },
                    )
                }
                NosvedSelectableCard(
                    title = "Disable audio",
                    subtitle = "Mute all audio tracks",
                    selected = tracks.none { it.isSelected },
                    leadingIcon = Icons.AutoMirrored.Rounded.VolumeOff,
                    onClick = onDisableAudio,
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/**
 * 1:1 Nosved Subtitle Settings Sheet with Material 3 Segmented Tabs (Tracks | Style | Sync).
 */
@Composable
internal fun NosvedSubtitleSheet(
    visible: Boolean,
    tracks: List<VideoTrackOption>,
    subtitleScale: Float,
    subtitleTextColor: Int,
    subtitleBgColor: Int,
    subtitleFont: VideoSubtitleFont,
    subtitleBold: Boolean,
    subtitleEdge: VideoSubtitleEdge,
    subtitleBottomPaddingFraction: Float,
    subtitleDelayMs: Long,
    onSelectTrack: (VideoTrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onPickExternalFile: () -> Unit,
    onDelayChange: (Long) -> Unit,
    onStyleChange: (
        scale: Float,
        textColor: Int,
        bgColor: Int,
        font: VideoSubtitleFont,
        bold: Boolean,
        edge: VideoSubtitleEdge,
        bottomPad: Float,
    ) -> Unit,
    onResetStyle: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val textColors = listOf(
        0xFFFFFFFF.toInt(), // White
        0xFFFFEB3B.toInt(), // Yellow
        0xFF42A5F5.toInt(), // Blue
        0xFF80DEEA.toInt(), // Cyan
        0xFFAED581.toInt(), // Light Green
        0xFFFFB74D.toInt(), // Orange
        0xFFF48FB1.toInt(), // Pink
        0xFFEF5350.toInt(), // Red
        0xFFBA68C8.toInt(), // Purple
        0xFF1A1A1A.toInt(), // Black
    )
    val bgOptions = listOf("Box" to 0x88000000.toInt(), "Soft" to 0x44000000, "None" to 0x00000000)

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    NosvedAdaptiveSheet(visible = visible, onDismiss = onDismiss, landscapeWidthFraction = 0.48f) { isLandscape ->
        val selectedTrack = tracks.firstOrNull { it.isSelected }
        NosvedSheetHeader(
            icon = Icons.Rounded.Subtitles,
            title = "Subtitle Settings",
            subtitle = selectedTrack?.label ?: "No Subtitles Active",
            onClose = onDismiss,
        )
        Spacer(Modifier.height(14.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                icon = { Icon(Icons.AutoMirrored.Rounded.List, null, modifier = Modifier.size(16.dp)) },
            ) { Text("Tracks", fontSize = 12.sp) }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                icon = { Icon(Icons.Rounded.Style, null, modifier = Modifier.size(16.dp)) },
            ) { Text("Style", fontSize = 12.sp) }
            SegmentedButton(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                icon = { Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(16.dp)) },
            ) { Text("Sync", fontSize = 12.sp) }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .then(if (isLandscape) Modifier.weight(1f) else Modifier.weight(1f, fill = false))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (selectedTab) {
                0 -> {
                    Surface(
                        onClick = onPickExternalFile,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null)
                            Column {
                                Text("Load external subtitle", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text("Pick .srt, .vtt, or .ass from device", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    NosvedSelectableCard(
                        title = "Off",
                        subtitle = "Disable subtitles",
                        selected = tracks.none { it.isSelected },
                        onClick = onDisableSubtitles,
                    )
                    tracks.forEach { track ->
                        NosvedSelectableCard(
                            title = track.label,
                            subtitle = track.subLabel,
                            selected = track.isSelected,
                            onClick = { onSelectTrack(track) },
                        )
                    }
                }
                1 -> {
                    NosvedSliderCard(
                        label = "Text Size",
                        valueText = "${(subtitleScale * 100).roundToInt()}%",
                        value = subtitleScale,
                        range = 0.65f..1.8f,
                        onValueChange = {
                            onStyleChange(it, subtitleTextColor, subtitleBgColor, subtitleFont, subtitleBold, subtitleEdge, subtitleBottomPaddingFraction)
                        },
                        onDecrement = {
                            onStyleChange((subtitleScale - 0.05f).coerceAtLeast(0.65f), subtitleTextColor, subtitleBgColor, subtitleFont, subtitleBold, subtitleEdge, subtitleBottomPaddingFraction)
                        },
                        onIncrement = {
                            onStyleChange((subtitleScale + 0.05f).coerceAtMost(1.8f), subtitleTextColor, subtitleBgColor, subtitleFont, subtitleBold, subtitleEdge, subtitleBottomPaddingFraction)
                        },
                    )
                    NosvedSliderCard(
                        label = "Bottom Position",
                        valueText = "${(subtitleBottomPaddingFraction * 100).roundToInt()}%",
                        value = subtitleBottomPaddingFraction,
                        range = 0.04f..0.32f,
                        onValueChange = {
                            onStyleChange(subtitleScale, subtitleTextColor, subtitleBgColor, subtitleFont, subtitleBold, subtitleEdge, it)
                        },
                        onDecrement = {
                            onStyleChange(subtitleScale, subtitleTextColor, subtitleBgColor, subtitleFont, subtitleBold, subtitleEdge, (subtitleBottomPaddingFraction - 0.02f).coerceAtLeast(0.04f))
                        },
                        onIncrement = {
                            onStyleChange(subtitleScale, subtitleTextColor, subtitleBgColor, subtitleFont, subtitleBold, subtitleEdge, (subtitleBottomPaddingFraction + 0.02f).coerceAtMost(0.32f))
                        },
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Text Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                textColors.forEach { argb ->
                                    val selected = subtitleTextColor == argb
                                    val swatchColor = Color(argb)
                                    val isDarkSwatch = argb == 0xFF1A1A1A.toInt() ||
                                        argb == 0xFFEF5350.toInt() ||
                                        argb == 0xFF42A5F5.toInt() ||
                                        argb == 0xFFBA68C8.toInt()
                                    val checkTint = if (isDarkSwatch) Color.White else Color.Black
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                when {
                                                    selected -> Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                                    argb == 0xFF1A1A1A.toInt() -> Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                                    else -> Modifier
                                                },
                                            )
                                            .clickable {
                                                onStyleChange(subtitleScale, argb, subtitleBgColor, subtitleFont, subtitleBold, subtitleEdge, subtitleBottomPaddingFraction)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected color",
                                                tint = checkTint,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Text("Background Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                bgOptions.forEach { (label, bgArgb) ->
                                    FilterChip(
                                        selected = subtitleBgColor == bgArgb,
                                        onClick = {
                                            onStyleChange(subtitleScale, subtitleTextColor, bgArgb, subtitleFont, subtitleBold, subtitleEdge, subtitleBottomPaddingFraction)
                                        },
                                        label = { Text(label) },
                                        border = null,
                                        colors = chipColors,
                                    )
                                }
                            }
                            Text("Edge Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VideoSubtitleEdge.entries.forEach { edge ->
                                    FilterChip(
                                        selected = subtitleEdge == edge,
                                        onClick = {
                                            onStyleChange(subtitleScale, subtitleTextColor, subtitleBgColor, subtitleFont, subtitleBold, edge, subtitleBottomPaddingFraction)
                                        },
                                        label = { Text(edge.label) },
                                        border = null,
                                        colors = chipColors,
                                    )
                                }
                            }
                            Text("Font Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VideoSubtitleFont.entries.forEach { font ->
                                    FilterChip(
                                        selected = subtitleFont == font,
                                        onClick = {
                                            onStyleChange(subtitleScale, subtitleTextColor, subtitleBgColor, font, subtitleBold, subtitleEdge, subtitleBottomPaddingFraction)
                                        },
                                        label = { Text(font.label) },
                                        border = null,
                                        colors = chipColors,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Bold text",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = subtitleBold,
                                    onCheckedChange = {
                                        onStyleChange(subtitleScale, subtitleTextColor, subtitleBgColor, subtitleFont, it, subtitleEdge, subtitleBottomPaddingFraction)
                                    },
                                )
                            }
                        }
                    }
                    TextButton(onClick = onResetStyle) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset subtitle style")
                    }
                }
                else -> {
                    val safeDelay = subtitleDelayMs.coerceIn(0L, 5000L)
                    NosvedSliderCard(
                        label = "Subtitle Delay",
                        valueText = String.format(Locale.US, "+%.1fs", safeDelay / 1000f),
                        value = safeDelay.toFloat(),
                        range = 0f..5000f,
                        onValueChange = { onDelayChange((it / 100f).roundToInt() * 100L) },
                        onDecrement = { onDelayChange((safeDelay - 100L).coerceAtLeast(0L)) },
                        onIncrement = { onDelayChange((safeDelay + 100L).coerceAtMost(5000L)) },
                    )
                    if (safeDelay > 0L) {
                        TextButton(onClick = { onDelayChange(0L) }) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset delay")
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/**
 * 1:1 Nosved Player Settings Sheet (Speed | Controls | Actions | Info icon-tab strip).
 */
@Composable
internal fun NosvedPlayerSettingsSheet(
    visible: Boolean,
    initialTab: Int = 0,
    currentSpeed: Float,
    video: Video,
    durationMs: Long,
    repeatMode: Int,
    autoPlayNext: Boolean,
    seekSeconds: Int,
    aspectMode: VideoAspectMode,
    sleepTimerRemainingSec: Int?,
    sleepTimerEndOfVideo: Boolean,
    onSpeedChange: (Float) -> Unit,
    onCycleRepeat: (Int) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onSeekSecondsChange: (Int) -> Unit,
    onAspectModeChange: (VideoAspectMode) -> Unit,
    onPlayAsAudio: () -> Unit,
    onEnterPiP: () -> Unit,
    onShare: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onSetSleepTimerMinutes: (Int?) -> Unit,
    onSetSleepTimerEndOfVideo: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var activeTab by remember(initialTab, visible) { mutableIntStateOf(initialTab) }
    var showSleepTimerPicker by remember(visible) {
        mutableStateOf(sleepTimerRemainingSec != null || sleepTimerEndOfVideo)
    }
    var showCustomSleepSlider by remember(visible) { mutableStateOf(false) }
    var customSleepMinutes by remember { mutableIntStateOf(20) }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    NosvedAdaptiveSheet(visible = visible, onDismiss = onDismiss, landscapeWidthFraction = 0.50f) { isLandscape ->
        val tabs = listOf(
            Icons.Rounded.Speed to "Speed",
            Icons.Rounded.Tune to "Controls",
            Icons.Rounded.Bolt to "Actions",
            Icons.Rounded.Info to "Info",
        )
        // Nosved exact rounded icon-tab strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, (icon, label) ->
                val selected = activeTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { activeTab = index },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .then(if (isLandscape) Modifier.weight(1f) else Modifier.weight(1f, fill = false))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                0 -> {
                    NosvedSectionTitle("Playback Speed")
                    NosvedSliderCard(
                        label = "Speed",
                        valueText = String.format(Locale.US, "%.2f×", currentSpeed),
                        value = currentSpeed,
                        range = 0.25f..3.0f,
                        onValueChange = { onSpeedChange(((it * 20f).roundToInt() / 20f).coerceIn(0.25f, 3.0f)) },
                        onDecrement = { onSpeedChange((((currentSpeed - 0.05f) * 20f).roundToInt() / 20f).coerceIn(0.25f, 3.0f)) },
                        onIncrement = { onSpeedChange((((currentSpeed + 0.05f) * 20f).roundToInt() / 20f).coerceIn(0.25f, 3.0f)) },
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f).forEach { preset ->
                            FilterChip(
                                selected = abs(currentSpeed - preset) < 0.02f,
                                onClick = { onSpeedChange(preset) },
                                label = { Text(if (preset % 1f == 0f) "${preset.toInt()}×" else "${preset}×") },
                                border = null,
                                colors = chipColors,
                            )
                        }
                    }
                }
                1 -> {
                    NosvedSectionTitle("Playback & Gestures")
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto-play next", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Continue to next video in folder", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = autoPlayNext, onCheckedChange = onToggleAutoPlayNext)
                            }
                            Text("Double-tap seek step", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5, 10, 15, 30).forEach { sec ->
                                    FilterChip(
                                        selected = seekSeconds == sec,
                                        onClick = { onSeekSecondsChange(sec) },
                                        label = { Text("${sec}s") },
                                        border = null,
                                        colors = chipColors,
                                    )
                                }
                            }
                            Text("Repeat mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Player.REPEAT_MODE_OFF to "Off",
                                    Player.REPEAT_MODE_ALL to "All",
                                    Player.REPEAT_MODE_ONE to "One",
                                ).forEach { (mode, label) ->
                                    FilterChip(
                                        selected = repeatMode == mode,
                                        onClick = { onCycleRepeat(mode) },
                                        label = { Text(label) },
                                        border = null,
                                        colors = chipColors,
                                    )
                                }
                            }
                            Text("Aspect ratio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VideoAspectMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = aspectMode == mode,
                                        onClick = { onAspectModeChange(mode) },
                                        label = { Text(mode.label) },
                                        border = null,
                                        colors = chipColors,
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    NosvedSectionTitle("Quick Actions")
                    val sleepLabel = formatSleepTimerShort(sleepTimerRemainingSec, sleepTimerEndOfVideo)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        NosvedActionTile(Icons.Rounded.Headphones, "Audio Mode", Modifier.weight(1f)) { onDismiss(); onPlayAsAudio() }
                        NosvedActionTile(Icons.Rounded.PictureInPictureAlt, "PiP", Modifier.weight(1f)) { onDismiss(); onEnterPiP() }
                        NosvedActionTile(Icons.Rounded.Share, "Share", Modifier.weight(1f)) { onDismiss(); onShare() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        NosvedActionTile(Icons.Rounded.PhotoCamera, "Screenshot", Modifier.weight(1f)) {
                            onDismiss()
                            onCaptureScreenshot()
                        }
                        NosvedActionTile(
                            icon = Icons.Rounded.Bedtime,
                            label = sleepLabel ?: "Sleep Timer",
                            modifier = Modifier.weight(1f),
                            highlighted = sleepLabel != null,
                        ) {
                            showSleepTimerPicker = !showSleepTimerPicker
                        }
                    }
                    AnimatedVisibility(visible = showSleepTimerPicker) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Sleep Timer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    if (sleepLabel != null) {
                                        Text(
                                            text = "Active: $sleepLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FilterChip(
                                        selected = sleepTimerRemainingSec == null && !sleepTimerEndOfVideo,
                                        onClick = { onSetSleepTimerMinutes(null) },
                                        label = { Text("Off") },
                                        border = null,
                                        colors = chipColors,
                                    )
                                    listOf(15, 30, 45, 60).forEach { mins ->
                                        val isApprox = sleepTimerRemainingSec != null &&
                                            !sleepTimerEndOfVideo &&
                                            sleepTimerRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60)
                                        FilterChip(
                                            selected = isApprox,
                                            onClick = { onSetSleepTimerMinutes(mins) },
                                            label = { Text("${mins} min") },
                                            border = null,
                                            colors = chipColors,
                                        )
                                    }
                                    FilterChip(
                                        selected = sleepTimerEndOfVideo,
                                        onClick = {
                                            showCustomSleepSlider = false
                                            onSetSleepTimerEndOfVideo()
                                        },
                                        label = { Text("End of video") },
                                        border = null,
                                        colors = chipColors,
                                    )
                                    FilterChip(
                                        selected = showCustomSleepSlider,
                                        onClick = { showCustomSleepSlider = !showCustomSleepSlider },
                                        label = { Text("Custom") },
                                        border = null,
                                        colors = chipColors,
                                    )
                                }
                                AnimatedVisibility(visible = showCustomSleepSlider) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        NosvedSliderCard(
                                            label = "Custom Duration",
                                            valueText = "$customSleepMinutes min",
                                            value = customSleepMinutes.toFloat(),
                                            range = 1f..180f,
                                            onValueChange = { customSleepMinutes = it.roundToInt().coerceIn(1, 180) },
                                            onDecrement = { customSleepMinutes = (customSleepMinutes - 5).coerceAtLeast(1) },
                                            onIncrement = { customSleepMinutes = (customSleepMinutes + 5).coerceAtMost(180) },
                                        )
                                        Surface(
                                            onClick = {
                                                onSetSleepTimerMinutes(customSleepMinutes)
                                                showCustomSleepSlider = false
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "Start $customSleepMinutes min timer",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        onClick = { onDismiss(); onDelete() },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null)
                            Text("Move to Trash", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                else -> {
                    NosvedSectionTitle("Video Information")
                    val dateText = remember(video.dateModified) {
                        if (video.dateModified > 0L) {
                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                .format(Date(video.dateModified * 1000L))
                        } else "Unknown"
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            NosvedInfoRow("Title", video.title)
                            NosvedInfoRow("Duration", VideosViewModel.formatDuration(durationMs))
                            if (video.sizeText.isNotBlank()) NosvedInfoRow("Size", video.sizeText)
                            if (video.width > 0 && video.height > 0) {
                                NosvedInfoRow("Resolution", "${video.width} × ${video.height}${video.resolutionBadge?.let { " ($it)" }.orEmpty()}")
                            }
                            if (video.mimeType.isNotBlank()) NosvedInfoRow("Format", video.mimeType)
                            NosvedInfoRow("Modified", dateText)
                            NosvedInfoRow("Location", video.path.ifBlank { video.folderName })
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/**
 * Adaptive Nosved Up Next Queue Panel.
 */
@Composable
internal fun NosvedUpNextSheet(
    visible: Boolean,
    videos: List<Video>,
    currentVideoId: Long,
    accentColor: Color,
    onSelectVideo: (Video) -> Unit,
    onDismiss: () -> Unit,
) {
    NosvedAdaptiveSheet(visible = visible, onDismiss = onDismiss, landscapeWidthFraction = 0.48f) { isLandscape ->
        NosvedSheetHeader(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            title = "Up Next",
            subtitle = "${videos.size} videos in queue",
            onClose = onDismiss,
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isLandscape) Modifier.weight(1f) else Modifier.heightIn(max = 360.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(videos, key = { "upnext_${it.id}" }) { item ->
                val isCurrent = item.id == currentVideoId
                Surface(
                    onClick = { onSelectVideo(item) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VideoThumbnailBox(
                            uriString = item.uriString,
                            durationText = item.durationText,
                            qualityBadge = item.resolutionBadge,
                            resumeProgress = null,
                            accentColor = accentColor,
                            isSelected = false,
                            modifier = Modifier
                                .width(92.dp)
                                .height(52.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.sizeText.isNotBlank()) {
                                Text(
                                    text = item.sizeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (isCurrent) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NosvedSelectableCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun NosvedActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.height(76.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NosvedInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
