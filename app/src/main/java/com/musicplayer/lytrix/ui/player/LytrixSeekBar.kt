package com.musicplayer.lytrix.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.ui.theme.SeasonalEventManager
import com.musicplayer.lytrix.ui.theme.WinterFrostEventRules
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class SeekbarStyleOption(
    val key: String,
    val title: String,
    val subtitle: String,
    val badge: String? = null,
)

val LYTRIX_SEEKBAR_STYLE_OPTIONS = listOf(
    SeekbarStyleOption(
        key = DataStoreManager.SEEKBAR_STYLE_DEFAULT,
        title = "Auto (Player)",
        subtitle = "Matches player design",
    ),
    SeekbarStyleOption(
        key = DataStoreManager.SEEKBAR_STYLE_CLASSIC,
        title = "Classic Line",
        subtitle = "Minimal capsule bar",
    ),
    SeekbarStyleOption(
        key = DataStoreManager.SEEKBAR_STYLE_WAVY,
        title = "M3 Wavy",
        subtitle = "Expressive live wave",
    ),
    SeekbarStyleOption(
        key = DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN,
        title = "Metro Train",
        subtitle = "Subway train on rails • 1 Ad Unlock",
        badge = "EVENT",
    ),
    SeekbarStyleOption(
        key = DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS,
        title = "Snow Express",
        subtitle = "Frosted winter train",
        badge = "EVENT",
    ),
)

data class TrainCarSpan(
    val leftX: Float,
    val rightX: Float,
    val isLeadEngine: Boolean,
)

data class TrainLayout(
    val headX: Float,
    val tailX: Float,
    val cars: List<TrainCarSpan>,
)

object LytrixSeekBarMath {
    fun clampFraction(value: Float): Float {
        if (value.isNaN() || value.isInfinite()) return 0f
        return value.coerceIn(0f, 1f)
    }

    fun computeFraction(
        positionMs: Long,
        durationMs: Long,
        isLiveOrDisabled: Boolean = false,
    ): Float {
        if (isLiveOrDisabled || durationMs <= 0L || positionMs <= 0L) return 0f
        return clampFraction(positionMs.toFloat() / durationMs.toFloat())
    }

    fun computeTargetPositionMs(
        fraction: Float,
        durationMs: Long,
    ): Long {
        if (durationMs <= 0L) return 0L
        return (clampFraction(fraction) * durationMs.toDouble()).toLong().coerceIn(0L, durationMs)
    }

    fun resolveEffectiveStyle(
        configuredStyle: String,
        nativeStyle: String,
    ): String = when (configuredStyle) {
        DataStoreManager.SEEKBAR_STYLE_CLASSIC,
        DataStoreManager.SEEKBAR_STYLE_WAVY,
        DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN,
        DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS -> configuredStyle
        else -> nativeStyle
    }

    /**
     * Computes multi-car train bounds aligned so the lead engine nose tracks [progressFraction]
     * smoothly across [0..trackWidthPx] without ever overflowing past the track ends.
     */
    fun computeTrainLayout(
        trackWidthPx: Float,
        progressFraction: Float,
        carWidthPx: Float,
        gapPx: Float,
        maxCars: Int = 5,
    ): TrainLayout {
        if (trackWidthPx <= 1f || carWidthPx <= 1f || maxCars <= 0) {
            return TrainLayout(headX = 0f, tailX = 0f, cars = emptyList())
        }
        val clamped = clampFraction(progressFraction)
        val safeCarWidth = carWidthPx.coerceAtMost(trackWidthPx * 0.24f).coerceAtLeast(8f)
        val safeGap = gapPx.coerceAtLeast(1f)
        // Always keep the full lead engine visible from the very start of the song (0:00 -> 100%).
        val travelSpan = (trackWidthPx - safeCarWidth).coerceAtLeast(0f)
        val leadLeft = clamped * travelSpan
        val headX = (leadLeft + safeCarWidth).coerceIn(safeCarWidth.coerceAtMost(trackWidthPx), trackWidthPx)

        val cars = mutableListOf<TrainCarSpan>()
        cars.add(
            TrainCarSpan(
                leftX = leadLeft,
                rightX = headX,
                isLeadEngine = true,
            )
        )
        var cursorRight = leadLeft - safeGap
        for (idx in 1 until maxCars) {
            if (cursorRight <= 2f) break
            val left = cursorRight - safeCarWidth
            val clippedLeft = left.coerceAtLeast(0f)
            if (cursorRight - clippedLeft >= safeCarWidth * 0.35f) {
                cars.add(
                    TrainCarSpan(
                        leftX = clippedLeft,
                        rightX = cursorRight,
                        isLeadEngine = false,
                    )
                )
            }
            cursorRight = left - safeGap
            if (cursorRight <= 0f) break
        }
        val tailX = cars.lastOrNull()?.leftX ?: leadLeft
        return TrainLayout(headX = headX, tailX = tailX, cars = cars)
    }
}

/**
 * Unified, safe seekbar shared across all 4 Now Playing designs.
 *
 * Safeguards:
 * - Isolates drag state so ExoPlayer's 200ms ticks never fight finger scrubbing.
 * - Snaps cleanly when [songKey] changes so track transitions never animate backward.
 * - Syncs proportionally with 2x / variable playback speeds via [progressFraction].
 * - Safely disables interaction when [enabled] is false (Live Radio, unknown duration, Guest lock).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LytrixSeekBar(
    progressFraction: Float,
    isPlaying: Boolean,
    style: String,
    nativeStyle: String = DataStoreManager.SEEKBAR_STYLE_CLASSIC,
    activeColor: Color,
    trackColor: Color,
    thumbColor: Color = activeColor,
    enabled: Boolean = true,
    songKey: Any? = null,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    isPreview: Boolean = false,
) {
    val context = LocalContext.current
    val appearance = com.musicplayer.lytrix.ui.theme.LocalAppearanceSettings.current
    val trackThicknessDp = appearance.sliderTrackThicknessDp.dp
    val hapticsEnabled = appearance.hapticsEnabled
    LaunchedEffect(context) {
        SeasonalEventManager.ensureLoaded(context)
    }
    val eventState by SeasonalEventManager.state.collectAsState()
    val rawEffectiveStyle = LytrixSeekBarMath.resolveEffectiveStyle(style, nativeStyle)
    val effectiveStyle = if (!isPreview) {
        when {
            rawEffectiveStyle == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS &&
                !eventState.isItemUsable(WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR) -> nativeStyle
            rawEffectiveStyle == DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN &&
                !eventState.isItemUsable(WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR) -> nativeStyle
            else -> rawEffectiveStyle
        }
    } else {
        rawEffectiveStyle
    }
    val safeTarget = LytrixSeekBarMath.clampFraction(progressFraction)

    if (effectiveStyle == DataStoreManager.SEEKBAR_STYLE_WAVY) {
        var lastFraction by remember(songKey) { mutableFloatStateOf(safeTarget) }
        WavySeekBarExpressive(
            progressFraction = safeTarget,
            isPlaying = isPlaying,
            activeColor = activeColor,
            trackColor = trackColor,
            thumbColor = thumbColor,
            enabled = enabled,
            strokeWidth = trackThicknessDp,
            hapticsEnabled = hapticsEnabled,
            onProgressChange = { frac ->
                if (enabled) {
                    val c = LytrixSeekBarMath.clampFraction(frac)
                    lastFraction = c
                    onProgressChange(c)
                }
            },
            onProgressChangeFinished = {
                if (enabled) {
                    onProgressChangeFinished(lastFraction)
                }
            },
            modifier = modifier.height(height.coerceAtLeast(36.dp)),
        )
        return
    }

    if (effectiveStyle == DataStoreManager.SEEKBAR_STYLE_CLASSIC) {
        // Material 3 Slider supporting configurable track thickness (2..10 dp)
        var isDraggingClassic by remember(songKey) { mutableStateOf(false) }
        var dragFractionClassic by remember(songKey) { mutableFloatStateOf(safeTarget) }
        val sliderFraction = if (isDraggingClassic) dragFractionClassic else safeTarget
        val sliderColors = SliderDefaults.colors(
            thumbColor = thumbColor,
            activeTrackColor = activeColor,
            inactiveTrackColor = trackColor,
            disabledThumbColor = if (isPreview) thumbColor else thumbColor.copy(alpha = 0.75f),
            disabledActiveTrackColor = if (isPreview) activeColor else activeColor.copy(alpha = 0.75f),
            disabledInactiveTrackColor = trackColor,
        )
        val sliderState = remember(songKey) {
            androidx.compose.material3.SliderState(value = sliderFraction)
        }
        if (!isDraggingClassic) {
            sliderState.value = sliderFraction
        }
        Slider(
            state = sliderState,
            onValueChange = { frac: Float ->
                if (enabled) {
                    val clamped = LytrixSeekBarMath.clampFraction(frac)
                    isDraggingClassic = true
                    dragFractionClassic = clamped
                    sliderState.value = clamped
                    onProgressChange(clamped)
                }
            },
            onValueChangeFinished = {
                if (isDraggingClassic && enabled) {
                    isDraggingClassic = false
                    onProgressChangeFinished(dragFractionClassic)
                } else {
                    isDraggingClassic = false
                }
            },
            enabled = enabled,
            colors = sliderColors,
            track = { s ->
                SliderDefaults.Track(
                    sliderState = s,
                    enabled = enabled,
                    colors = sliderColors,
                    drawStopIndicator = null,
                    modifier = Modifier.height(trackThicknessDp),
                )
            },
            modifier = modifier
                .fillMaxWidth()
                .height(height.coerceAtLeast(28.dp)),
        )
        return
    }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var widthPx by remember { mutableIntStateOf(0) }
    var isDragging by remember(songKey) { mutableStateOf(false) }
    var dragFraction by remember(songKey) { mutableFloatStateOf(safeTarget) }
    val smoothFraction = remember(songKey) { Animatable(safeTarget) }

    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnChange by rememberUpdatedState(onProgressChange)
    val latestOnFinish by rememberUpdatedState(onProgressChangeFinished)

    LaunchedEffect(safeTarget, isDragging, songKey) {
        if (isDragging) return@LaunchedEffect
        val delta = abs(smoothFraction.value - safeTarget)
        if (delta > 0.25f) {
            smoothFraction.snapTo(safeTarget)
        } else {
            smoothFraction.animateTo(
                targetValue = safeTarget,
                animationSpec = tween(durationMillis = 215, easing = LinearEasing),
            )
        }
    }

    val displayedFraction = LytrixSeekBarMath.clampFraction(
        if (isDragging) dragFraction else smoothFraction.value
    )

    val isTrainStyle = effectiveStyle == DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN ||
        effectiveStyle == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS
    val isSnowExpress = effectiveStyle == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS

    var motionPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isTrainStyle, isPlaying, isDragging) {
        if (!isTrainStyle || !isPlaying || isDragging) return@LaunchedEffect
        var lastNs = 0L
        while (isActive) {
            withInfiniteAnimationFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs).coerceIn(0L, 64_000_000L)) / 1_000_000_000f
                    motionPhase = (motionPhase + dt * 7.5f) % (2f * PI.toFloat())
                }
                lastNs = ns
            }
        }
    }

    val beamPath = remember { Path() }
    val interactionScale by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "seekbarDragScale",
    )

    fun fractionAt(x: Float): Float =
        if (widthPx <= 0) 0f else LytrixSeekBarMath.clampFraction(x / widthPx.toFloat())

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(height.coerceAtLeast(32.dp))
            .onSizeChanged { widthPx = it.width }
            .pointerInput(songKey, enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    if (!latestEnabled) return@detectTapGestures
                    val f = fractionAt(offset.x)
                    dragFraction = f
                    scope.launch { smoothFraction.snapTo(f) }
                    if (hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    latestOnChange(f)
                    latestOnFinish(f)
                }
            }
            .pointerInput(songKey, enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (!latestEnabled) return@detectHorizontalDragGestures
                        isDragging = true
                        val f = fractionAt(offset.x)
                        dragFraction = f
                        if (hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        latestOnChange(f)
                    },
                    onHorizontalDrag = { change, _ ->
                        if (!latestEnabled) return@detectHorizontalDragGestures
                        change.consume()
                        val f = fractionAt(change.position.x)
                        dragFraction = f
                        latestOnChange(f)
                    },
                    onDragEnd = {
                        if (isDragging) {
                            val target = dragFraction
                            scope.launch { smoothFraction.snapTo(target) }
                            isDragging = false
                            latestOnFinish(target)
                        }
                    },
                    onDragCancel = {
                        if (isDragging) {
                            val target = dragFraction
                            scope.launch { smoothFraction.snapTo(target) }
                            isDragging = false
                            latestOnFinish(target)
                        }
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@Canvas

            if (!isTrainStyle) {
                // Classic Material 3 capsule seekbar with compact vertical bar handle
                val cy = h * 0.5f
                val trackH = with(density) { 8.dp.toPx() }
                val handleW = with(density) { (3.8.dp - (0.6.dp * interactionScale)).toPx() }
                val handleH = with(density) { (23.dp + (4.dp * interactionScale)).toPx() }
                val gapPx = with(density) { 4.5.dp.toPx() }
                val halfSpan = handleW * 0.5f + gapPx
                val handleX = (displayedFraction * w).coerceIn(handleW * 0.5f, (w - handleW * 0.5f).coerceAtLeast(handleW * 0.5f))

                // Left active capsule track (stops before thumb gap)
                val leftEnd = (handleX - halfSpan).coerceAtLeast(0f)
                if (leftEnd > 1f) {
                    drawLine(
                        color = activeColor,
                        start = Offset(0f, cy),
                        end = Offset(leftEnd, cy),
                        strokeWidth = trackH,
                        cap = StrokeCap.Round,
                    )
                }

                // Right inactive capsule track (starts after thumb gap)
                val rightStart = (handleX + halfSpan).coerceAtMost(w)
                if (w - rightStart > 1f) {
                    drawLine(
                        color = trackColor,
                        start = Offset(rightStart, cy),
                        end = Offset(w, cy),
                        strokeWidth = trackH,
                        cap = StrokeCap.Round,
                    )
                    // Subtle M3 stop-indicator dot on far right end
                    drawCircle(
                        color = activeColor.copy(alpha = 0.72f),
                        radius = with(density) { 1.8.dp.toPx() },
                        center = Offset(w - with(density) { 4.dp.toPx() }, cy),
                    )
                }

                // Compact M3 vertical bar handle
                drawRoundRect(
                    color = thumbColor,
                    topLeft = Offset(handleX - handleW * 0.5f, cy - handleH * 0.5f),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(handleW * 0.5f, handleW * 0.5f),
                )
                return@Canvas
            }

            // Metro Train / Snow Express Seekbar
            val railY = h * 0.72f
            val railStroke = with(density) { 2.dp.toPx() }
            val carHeight = with(density) { (11.5.dp + (1.2.dp * interactionScale)).toPx() }
            val carWidth = with(density) { 24.dp.toPx() }
            val carGap = with(density) { 2.2.dp.toPx() }
            val bounceY = if (isPlaying && !isDragging) {
                sin(motionPhase) * with(density) { 0.55.dp.toPx() }
            } else {
                0f
            }

            val layout = LytrixSeekBarMath.computeTrainLayout(
                trackWidthPx = w,
                progressFraction = displayedFraction,
                carWidthPx = carWidth,
                gapPx = carGap,
                maxCars = 6,
            )

            // 1. Railway sleeper ticks along unplayed track ahead
            val tieSpacing = with(density) { 8.dp.toPx() }
            val tieHalfH = with(density) { 1.8.dp.toPx() }
            val tieColor = if (isSnowExpress) {
                Color(0xFFB3E5FC).copy(alpha = 0.25f)
            } else {
                trackColor.copy(alpha = (trackColor.alpha * 0.85f).coerceIn(0.18f, 0.45f))
            }
            var tx = ((layout.headX / tieSpacing).toInt() + 1) * tieSpacing
            while (tx < w - 2f) {
                drawLine(
                    color = tieColor,
                    start = Offset(tx, railY - tieHalfH),
                    end = Offset(tx, railY + tieHalfH),
                    strokeWidth = with(density) { 1.dp.toPx() },
                )
                tx += tieSpacing
            }

            // 2. Unplayed rail (right) + Played glowing rail (left, extending cleanly to lead engine nose)
            drawLine(
                color = if (isSnowExpress) Color(0xFF90CAF9).copy(alpha = 0.30f) else trackColor,
                start = Offset(0f, railY),
                end = Offset(w, railY),
                strokeWidth = railStroke,
                cap = StrokeCap.Round,
            )
            if (layout.headX > 1f) {
                drawLine(
                    color = if (isSnowExpress) Color(0xFF81D4FA) else activeColor.copy(alpha = 0.90f),
                    start = Offset(0f, railY),
                    end = Offset(layout.headX, railY),
                    strokeWidth = railStroke * 1.15f,
                    cap = StrokeCap.Round,
                )
            }

            // 3. Soft headlight beam ahead of the lead engine
            if (layout.headX < w - 4f && layout.cars.isNotEmpty()) {
                val beamLen = with(density) { (18.dp + (6.dp * interactionScale)).toPx() }
                    .coerceAtMost(w - layout.headX)
                val beamColor = if (isSnowExpress) Color(0xFF80D8FF) else Color(0xFFFFF59D)
                beamPath.reset()
                beamPath.moveTo(layout.headX, railY - carHeight * 0.34f + bounceY)
                beamPath.lineTo(layout.headX + beamLen, railY - carHeight * 0.72f)
                beamPath.lineTo(layout.headX + beamLen, railY + with(density) { 1.dp.toPx() })
                beamPath.lineTo(layout.headX, railY - with(density) { 1.dp.toPx() })
                beamPath.close()
                drawPath(
                    path = beamPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(beamColor.copy(alpha = 0.45f), Color.Transparent),
                        startX = layout.headX,
                        endX = layout.headX + beamLen,
                    ),
                )
            }

            // 4. Frost sparkles trailing behind Snow Express while playing
            if (isSnowExpress && isPlaying && !isDragging && layout.tailX > 8f) {
                val trailCount = 5
                for (i in 0 until trailCount) {
                    val phase = (motionPhase + i * 1.35f) % (2f * PI.toFloat())
                    val t = phase / (2f * PI.toFloat())
                    val px = (layout.tailX - t * with(density) { 36.dp.toPx() }).coerceAtLeast(2f)
                    val py = railY - carHeight * 0.4f - sin(phase * 2f) * with(density) { 3.dp.toPx() }
                    drawCircle(
                        color = Color(0xFFE1F5FE).copy(alpha = (1f - t) * 0.75f),
                        radius = with(density) { (1.4.dp * (1f - t * 0.5f)).toPx() },
                        center = Offset(px, py),
                    )
                }
            }

            // 5. Draw linked Metro / Snow Express train carriages
            val bodyColor = if (isSnowExpress) Color(0xFFEBF7FF) else Color(0xFFECEFF4)
            val roofColor = if (isSnowExpress) Color(0xFF4FC3F7) else Color(0xFF263238)
            val windowColor = if (isSnowExpress) Color(0xFF0277BD) else Color(0xFF1A222C)
            val accentStripe = if (isSnowExpress) Color(0xFF29B6F6) else activeColor
            val cornerR = with(density) { 2.6.dp.toPx() }
            val carBottom = railY - with(density) { 1.5.dp.toPx() } + bounceY
            val carTop = carBottom - carHeight

            layout.cars.forEachIndexed { idx, car ->
                val cw = (car.rightX - car.leftX).coerceAtLeast(2f)

                // Coupler connecting to previous car
                if (idx > 0) {
                    drawLine(
                        color = Color(0xFF37474F),
                        start = Offset(car.rightX, carBottom - carHeight * 0.35f),
                        end = Offset(car.rightX + carGap, carBottom - carHeight * 0.35f),
                        strokeWidth = with(density) { 2.dp.toPx() },
                    )
                }

                // Carriage main body
                drawRoundRect(
                    color = bodyColor,
                    topLeft = Offset(car.leftX, carTop),
                    size = Size(cw, carHeight),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                )

                // Roof trim (plus snow cap on Snow Express)
                drawRoundRect(
                    color = roofColor,
                    topLeft = Offset(car.leftX + 1f, carTop),
                    size = Size((cw - 2f).coerceAtLeast(1f), carHeight * 0.22f),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                )
                if (isSnowExpress) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(car.leftX + 2f, carTop - with(density) { 1.dp.toPx() }),
                        size = Size((cw - 4f).coerceAtLeast(1f), with(density) { 2.dp.toPx() }),
                        cornerRadius = CornerRadius(cornerR, cornerR),
                    )
                }

                // Accent waist stripe
                drawRect(
                    color = accentStripe.copy(alpha = 0.90f),
                    topLeft = Offset(car.leftX + 1f, carBottom - carHeight * 0.26f),
                    size = Size((cw - 2f).coerceAtLeast(1f), carHeight * 0.14f),
                )

                // Windows (up to 3 crisp panes per car)
                val winTop = carTop + carHeight * 0.30f
                val winH = carHeight * 0.34f
                val padX = with(density) { 2.2.dp.toPx() }
                val usableW = cw - padX * 2f
                if (usableW > with(density) { 5.dp.toPx() }) {
                    val winCount = if (car.isLeadEngine) 2 else 3
                    val winGap = with(density) { 1.6.dp.toPx() }
                    val winW = ((usableW - winGap * (winCount - 1)) / winCount).coerceAtLeast(2f)
                    for (wIdx in 0 until winCount) {
                        val wx = car.leftX + padX + wIdx * (winW + winGap)
                        drawRoundRect(
                            color = windowColor,
                            topLeft = Offset(wx, winTop),
                            size = Size(winW, winH),
                            cornerRadius = CornerRadius(1.5f, 1.5f),
                        )
                    }
                    // Glowing front windshield / headlight dot on lead engine
                    if (car.isLeadEngine) {
                        drawCircle(
                            color = if (isSnowExpress) Color(0xFF80D8FF) else Color(0xFFFFF176),
                            radius = with(density) { (1.7.dp + (0.5.dp * interactionScale)).toPx() },
                            center = Offset(car.rightX - with(density) { 1.8.dp.toPx() }, carBottom - carHeight * 0.32f),
                        )
                    }
                }

                // Tiny wheels along the rail
                val wheelR = with(density) { 1.4.dp.toPx() }
                if (cw > wheelR * 5f) {
                    drawCircle(
                        color = Color(0xFF263238),
                        radius = wheelR,
                        center = Offset(car.leftX + wheelR * 2.2f, railY - wheelR * 0.4f),
                    )
                    drawCircle(
                        color = Color(0xFF263238),
                        radius = wheelR,
                        center = Offset(car.rightX - wheelR * 2.2f, railY - wheelR * 0.4f),
                    )
                }
            }
        }
    }
}

/**
 * Self-animating live preview of [LytrixSeekBar] used inside ThemeScreen cards.
 */
@Composable
fun LytrixSeekBarLivePreview(
    style: String,
    activeColor: Color,
    trackColor: Color = activeColor.copy(alpha = 0.24f),
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
) {
    val transition = rememberInfiniteTransition(label = "seekbarPreview")
    val previewProgress by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "seekbarPreviewProgress",
    )
    LytrixSeekBar(
        progressFraction = previewProgress,
        isPlaying = true,
        style = style,
        nativeStyle = DataStoreManager.SEEKBAR_STYLE_CLASSIC,
        activeColor = activeColor,
        trackColor = trackColor,
        thumbColor = activeColor,
        enabled = false,
        songKey = "preview_$style",
        onProgressChange = {},
        onProgressChangeFinished = {},
        modifier = modifier,
        height = height,
        isPreview = true,
    )
}
