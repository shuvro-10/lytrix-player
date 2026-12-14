@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.musicplayer.lytrix.ui.stats

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Typeface
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.musicplayer.lytrix.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

internal enum class WrappedChapter {
    COVER,
    TIME,
    HOURS,
    TRACKS,
    STREAK,
    ARTISTS,
    MIX,
    DAY,
    SUMMARY,
}

internal data class WrappedStatItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val circularArtwork: Boolean = false,
)

@Composable
internal fun rememberWrappedPhase(
    cycleMillis: Int,
    running: Boolean,
): State<Float> {
    if (!running || cycleMillis <= 0) {
        return remember { mutableFloatStateOf(0f) }
    }
    val transition = rememberInfiniteTransition(label = "wrappedPhase_$cycleMillis")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
}

@Composable
internal fun wrappedMotionEnabled(): Boolean {
    val context = LocalContext.current
    val animScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    val coroutineScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    return animScale > 0f && coroutineScale > 0f
}

/** Poster colors matching Metrolist Wrapped alternating tonal rhythm. */
@Immutable
internal data class WrappedPalette(
    val background: Color,
    val ink: Color,
    val fill: Color,
    val sticker: Color,
    val onSticker: Color,
    val pill: Color,
    val onPill: Color,
    val vinyl: Color,
    val glow: Color,
)

internal fun Color.asSrgb(): Color =
    if (this == Color.Unspecified || colorSpace == ColorSpaces.Srgb) this else convert(ColorSpaces.Srgb)

internal fun androidx.compose.material3.ColorScheme.asSrgbScheme(): androidx.compose.material3.ColorScheme = copy(
    primary = primary.asSrgb(),
    onPrimary = onPrimary.asSrgb(),
    primaryContainer = primaryContainer.asSrgb(),
    onPrimaryContainer = onPrimaryContainer.asSrgb(),
    inversePrimary = inversePrimary.asSrgb(),
    secondary = secondary.asSrgb(),
    onSecondary = onSecondary.asSrgb(),
    secondaryContainer = secondaryContainer.asSrgb(),
    onSecondaryContainer = onSecondaryContainer.asSrgb(),
    tertiary = tertiary.asSrgb(),
    onTertiary = onTertiary.asSrgb(),
    tertiaryContainer = tertiaryContainer.asSrgb(),
    onTertiaryContainer = onTertiaryContainer.asSrgb(),
    background = background.asSrgb(),
    onBackground = onBackground.asSrgb(),
    surface = surface.asSrgb(),
    onSurface = onSurface.asSrgb(),
    surfaceVariant = surfaceVariant.asSrgb(),
    onSurfaceVariant = onSurfaceVariant.asSrgb(),
    surfaceTint = surfaceTint.asSrgb(),
    inverseSurface = inverseSurface.asSrgb(),
    inverseOnSurface = inverseOnSurface.asSrgb(),
    error = error.asSrgb(),
    onError = onError.asSrgb(),
    errorContainer = errorContainer.asSrgb(),
    onErrorContainer = onErrorContainer.asSrgb(),
    outline = outline.asSrgb(),
    outlineVariant = outlineVariant.asSrgb(),
    scrim = scrim.asSrgb(),
    surfaceBright = surfaceBright.asSrgb(),
    surfaceDim = surfaceDim.asSrgb(),
    surfaceContainer = surfaceContainer.asSrgb(),
    surfaceContainerLow = surfaceContainerLow.asSrgb(),
    surfaceContainerLowest = surfaceContainerLowest.asSrgb(),
    surfaceContainerHigh = surfaceContainerHigh.asSrgb(),
    surfaceContainerHighest = surfaceContainerHighest.asSrgb(),
    primaryFixed = primaryFixed.asSrgb(),
    primaryFixedDim = primaryFixedDim.asSrgb(),
    onPrimaryFixed = onPrimaryFixed.asSrgb(),
    onPrimaryFixedVariant = onPrimaryFixedVariant.asSrgb(),
    secondaryFixed = secondaryFixed.asSrgb(),
    secondaryFixedDim = secondaryFixedDim.asSrgb(),
    onSecondaryFixed = onSecondaryFixed.asSrgb(),
    onSecondaryFixedVariant = onSecondaryFixedVariant.asSrgb(),
    tertiaryFixed = tertiaryFixed.asSrgb(),
    tertiaryFixedDim = tertiaryFixedDim.asSrgb(),
    onTertiaryFixed = onTertiaryFixed.asSrgb(),
    onTertiaryFixedVariant = onTertiaryFixedVariant.asSrgb(),
)

@Composable
internal fun wrappedPalette(chapter: WrappedChapter): WrappedPalette {
    val c = MaterialTheme.colorScheme
    val pureBlack = c.surface == Color.Black && c.surfaceContainer == Color.Black
    val darkTheme = c.surface.luminance() < 0.5f
    val light: Color
    val deep: Color
    val container: Color
    val onContainer: Color
    val accent: Color
    val inverted = chapter.ordinal % 2 == 1
    when (chapter.ordinal % 3) {
        0 -> {
            light = c.primaryFixed.asSrgb()
            deep = c.onPrimaryFixed.asSrgb()
            container = c.primaryContainer.asSrgb()
            onContainer = c.onPrimaryContainer.asSrgb()
            accent = c.tertiaryFixedDim.asSrgb()
        }
        1 -> {
            light = c.tertiaryFixed.asSrgb()
            deep = c.onTertiaryFixed.asSrgb()
            container = c.tertiaryContainer.asSrgb()
            onContainer = c.onTertiaryContainer.asSrgb()
            accent = c.primaryFixedDim.asSrgb()
        }
        else -> {
            light = c.secondaryFixed.asSrgb()
            deep = c.onSecondaryFixed.asSrgb()
            container = c.secondaryContainer.asSrgb()
            onContainer = c.onSecondaryContainer.asSrgb()
            accent = (if (inverted) c.tertiaryFixedDim else c.primaryFixedDim).asSrgb()
        }
    }
    return when {
        pureBlack || inverted -> {
            val background = if (pureBlack) Color.Black else deep
            WrappedPalette(background, light, accent, accent, deep, light, deep, accent, accent)
        }
        darkTheme && container.luminance() < 0.5f -> {
            WrappedPalette(container, onContainer, accent, accent, deep, onContainer, container, deep, accent)
        }
        else -> {
            WrappedPalette(light, deep, deep, deep, accent, deep, light, deep, accent)
        }
    }
}

@Composable
internal fun wrappedBackdrop(
    chapters: List<WrappedChapter>,
    position: () -> Float,
    motionEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val palettes = chapters.map { wrappedPalette(it) }
    val drift = rememberWrappedPhase(cycleMillis = 60_000, running = motionEnabled)
    Canvas(modifier) {
        val raw = position().coerceIn(0f, palettes.lastIndex.toFloat())
        val progress = if (motionEnabled) raw else raw.roundToInt().toFloat()
        val index = floor(progress).toInt()
        val next = (index + 1).coerceAtMost(palettes.lastIndex)
        val fraction = progress - index
        // Compose lerp() interpolates in Oklab (ColorSpace ID 17), which crashes Paint.setColor on Android < 14 (API < 34).
        val background = lerp(palettes[index].background, palettes[next].background, fraction).asSrgb()
        val glow = lerp(palettes[index].glow, palettes[next].glow, fraction).asSrgb()
        val light = background.luminance() > 0.5f
        drawRect(background)
        val turn = drift.value * 2f * PI.toFloat()
        val span = maxOf(size.width, size.height)
        repeat(3) { pool ->
            val d = turn * (pool + 2)
            val center = Offset(
                size.width * (0.5f + 0.38f * sin(d + pool * 2.1f)) -
                    size.width * 0.2f * sin(fraction * PI.toFloat()) * (pool + 1),
                size.height * (0.3f + 0.25f * pool + 0.12f * cos(d + pool * 1.7f)),
            )
            val radius = span * (0.42f + 0.08f * pool)
            val color = if (pool == 1) (if (light) Color.White else glow) else glow
            val alpha = if (light) (if (pool == 1) 0.55f else 0.5f) else (if (pool == 1) 0.18f else 0.3f)
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), center, radius),
                radius,
                center,
            )
        }
    }
}

internal enum class WrappedPattern(val periodMillis: Int) {
    RAYS(48_000),
    DIAL(6_000),
    GROOVES(5_000),
    RINGS(2_600),
    STRIPES(1_800),
    WAVES(3_200),
    CHEVRONS(2_400),
}

@Composable
internal fun Modifier.wrappedPattern(
    pattern: WrappedPattern,
    palette: WrappedPalette,
    motionEnabled: Boolean,
    spin: () -> Float,
    bleed: Dp = 24.dp,
    bottomBleed: Dp = 64.dp,
): Modifier {
    val phase = rememberWrappedPhase(cycleMillis = pattern.periodMillis, running = motionEnabled)
    return drawBehind {
        if (size.width <= 1f || size.height <= 1f) return@drawBehind
        val edge = bleed.toPx()
        val bottom = size.height + bottomBleed.toPx()
        val area = Rect(-edge, -edge, size.width + edge, bottom)
        val safeH = area.height.coerceAtLeast(1f)
        val fade = (40.dp.toPx() / safeH).coerceIn(0.01f, 0.45f)
        val tail = (bottomBleed.toPx() / safeH).coerceIn(0f, 0.45f)
        val midStop = (1f - tail).coerceIn(fade, 0.99f)
        drawContext.canvas.saveLayer(area, Paint())
        try {
            clipRect(area.left, area.top, area.right, area.bottom) {
                val swipe = if (motionEnabled) spin() else 0f
                drawWrappedPattern(pattern, palette, phase.value, swipe, edge, bottomBleed.toPx())
            }
            drawRect(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    fade to Color.Black,
                    midStop to Color.Black,
                    1f to if (tail > 0f) Color.Transparent else Color.Black,
                    startY = area.top,
                    endY = area.bottom,
                ),
                area.topLeft,
                area.size,
                blendMode = BlendMode.DstIn,
            )
        } finally {
            drawContext.canvas.restore()
        }
    }
}

private fun DrawScope.drawWrappedPattern(
    pattern: WrappedPattern,
    palette: WrappedPalette,
    phase: Float,
    swipe: Float,
    edge: Float,
    bottomEdge: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val reach = hypot(size.width / 2f + edge, size.height / 2f + max(edge, bottomEdge))
    val side = min(size.width, size.height)
    val ink = palette.ink
    when (pattern) {
        WrappedPattern.RAYS -> {
            val count = 16
            val sweep = 360f / count
            rotate(phase * 360f + swipe * 90f, center) {
                repeat(count / 2) {
                    drawArc(ink, it * sweep * 2f, sweep, true, center - Offset(reach, reach), Size(reach * 2, reach * 2))
                }
            }
        }
        WrappedPattern.DIAL -> {
            val radius = side * 0.47f
            val hand = phase * 360f + swipe * 120f
            repeat(60) {
                val angle = it * 6f
                val distance = abs(((angle - hand) % 360f + 540f) % 360f - 180f)
                val wave = (1f - distance / 180f).pow(10)
                val length = 10.dp.toPx() + (if (it % 5 == 0) 10.dp.toPx() else 0f) + wave * 34.dp.toPx()
                val radians = (angle - 90f) * PI.toFloat() / 180f
                val direction = Offset(cos(radians), sin(radians))
                drawLine(
                    ink,
                    center + direction * radius,
                    center + direction * (radius - length),
                    if (it % 5 == 0) 6.dp.toPx() else 3.dp.toPx(),
                    StrokeCap.Round,
                )
            }
        }
        WrappedPattern.GROOVES -> {
            val radius = side * 0.49f
            drawCircle(ink, radius, center)
            val groove = palette.background.copy(alpha = 0.22f)
            var r = side * 0.25f
            while (r < radius - 3.dp.toPx()) {
                drawCircle(groove, r, center, style = Stroke(1.dp.toPx()))
                r += 5.dp.toPx()
            }
            rotate(phase * 360f + swipe * 180f, center) {
                val sheen = palette.background.copy(alpha = 0.16f)
                val box = Size(radius * 2, radius * 2)
                drawArc(sheen, -20f, 40f, true, center - Offset(radius, radius), box)
                drawArc(sheen, 160f, 40f, true, center - Offset(radius, radius), box)
            }
        }
        WrappedPattern.RINGS -> {
            val width = 16.dp.toPx()
            val period = width * 2f
            var r = ((phase + swipe) % 1f + 1f) % 1f * period
            while (r < reach + width) {
                drawCircle(ink, r, center, style = Stroke(width))
                r += period
            }
        }
        WrappedPattern.STRIPES -> {
            val width = 22.dp.toPx()
            val period = width * 2f
            rotate(-32f, center) {
                var x = center.x - reach - period + ((phase + swipe) % 1f + 1f) % 1f * period
                while (x < center.x + reach) {
                    drawRect(ink, Offset(x, center.y - reach), Size(width, reach * 2))
                    x += period
                }
            }
        }
        WrappedPattern.WAVES -> {
            val spacing = 30.dp.toPx()
            val amplitude = 7.dp.toPx()
            val wavelength = 72.dp.toPx()
            val shift = (phase + swipe) * 2f * PI.toFloat()
            val stroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            var y = -edge + spacing / 2f
            var row = 0
            while (y < size.height + bottomEdge) {
                val path = Path()
                var x = -edge
                val offset = if (row % 2 == 0) shift else -shift
                path.moveTo(x, y + sin(x / wavelength * 2f * PI.toFloat() + offset) * amplitude)
                while (x < size.width + edge) {
                    x += 6.dp.toPx()
                    path.lineTo(x, y + sin(x / wavelength * 2f * PI.toFloat() + offset) * amplitude)
                }
                drawPath(path, ink, style = stroke)
                y += spacing
                row++
            }
        }
        WrappedPattern.CHEVRONS -> {
            val spacing = 34.dp.toPx()
            val depth = 12.dp.toPx()
            val run = 22.dp.toPx()
            val shift = ((phase + swipe) % 1f + 1f) % 1f * run * 2f
            val stroke = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            var y = -edge + spacing / 2f
            while (y < size.height + bottomEdge) {
                val path = Path()
                var x = -edge - run * 2f + shift
                var up = true
                path.moveTo(x, y)
                while (x < size.width + edge) {
                    x += run
                    path.lineTo(x, if (up) y - depth else y)
                    up = !up
                }
                drawPath(path, ink, style = stroke)
                y += spacing
            }
        }
    }
}

@Composable
internal fun rememberWrappedReveal(
    visible: Boolean,
    motionEnabled: Boolean,
    delayMillis: Long = 0,
    stiffness: Float = Spring.StiffnessMediumLow,
    damping: Float = 0.52f,
    onLanded: (() -> Unit)? = null,
): Animatable<Float, AnimationVector1D> {
    var seen by rememberSaveable { mutableStateOf(false) }
    val reveal = remember { Animatable(if (seen || !motionEnabled) 1f else 0f) }
    LaunchedEffect(visible, motionEnabled) {
        if (!motionEnabled || seen) {
            reveal.snapTo(1f)
        } else if (visible) {
            seen = true
            delay(delayMillis)
            launch {
                delay(70)
                onLanded?.invoke()
            }
            reveal.animateTo(1f, spring(damping, stiffness))
        }
    }
    return reveal
}

@Composable
internal fun Modifier.wrappedEntrance(
    visible: Boolean,
    motionEnabled: Boolean,
    order: Int = 0,
): Modifier {
    val reveal = rememberWrappedReveal(visible, motionEnabled, order * 60L)
    val distance = with(LocalDensity.current) { 48.dp.toPx() }
    return graphicsLayer {
        val v = reveal.value
        translationY = distance * (1f - v)
        scaleX = 0.86f + v * 0.14f
        scaleY = scaleX
        alpha = (v * 2.5f).coerceIn(0f, 1f)
    }
}

private fun buildWrappedFontFamily(
    context: android.content.Context,
    weight: Int,
    width: Float = 100f,
    round: Float = 0f,
): FontFamily {
    val nativeTypeface = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val w = weight.coerceIn(400, 1000)
            val wd = width.coerceIn(75f, 125f)
            val rd = round.coerceIn(0f, 100f)
            val font = android.graphics.fonts.Font.Builder(context.resources, R.font.wrapped_flex)
                .setFontVariationSettings("'wght' $w, 'wdth' $wd, 'ROND' $rd")
                .build()
            val family = android.graphics.fonts.FontFamily.Builder(font).build()
            android.graphics.Typeface.CustomFallbackBuilder(family).build()
        } else {
            androidx.core.content.res.ResourcesCompat.getFont(context, R.font.wrapped_flex)
        }
    }.getOrNull()
    return if (nativeTypeface != null) {
        FontFamily(Typeface(nativeTypeface))
    } else {
        FontFamily.SansSerif
    }
}

@Composable
internal fun wrappedTypography(): Typography {
    val context = LocalContext.current
    val text = remember(context) { buildWrappedFontFamily(context, weight = 500) }
    val display = remember(context) { buildWrappedFontFamily(context, weight = 800, width = 104f, round = 40f) }
    val displayBold = remember(context) { buildWrappedFontFamily(context, weight = 900, width = 104f, round = 40f) }
    val base = MaterialTheme.typography
    return remember(base, text, display, displayBold) {
        base.copy(
            displayLarge = base.displayLarge.copy(fontFamily = display),
            displayMedium = base.displayMedium.copy(fontFamily = display),
            displaySmall = base.displaySmall.copy(fontFamily = display),
            headlineLarge = base.headlineLarge.copy(fontFamily = display),
            headlineMedium = base.headlineMedium.copy(fontFamily = display),
            headlineSmall = base.headlineSmall.copy(fontFamily = display),
            titleLarge = base.titleLarge.copy(fontFamily = text),
            titleMedium = base.titleMedium.copy(fontFamily = text),
            titleSmall = base.titleSmall.copy(fontFamily = text),
            bodyLarge = base.bodyLarge.copy(fontFamily = text),
            bodyMedium = base.bodyMedium.copy(fontFamily = text),
            bodySmall = base.bodySmall.copy(fontFamily = text),
            labelLarge = base.labelLarge.copy(fontFamily = text),
            labelMedium = base.labelMedium.copy(fontFamily = text),
            labelSmall = base.labelSmall.copy(fontFamily = text),
            displayLargeEmphasized = base.displayLarge.copy(fontFamily = displayBold, fontWeight = FontWeight.Black),
            displayMediumEmphasized = base.displayMedium.copy(fontFamily = displayBold, fontWeight = FontWeight.Black),
            displaySmallEmphasized = base.displaySmall.copy(fontFamily = displayBold, fontWeight = FontWeight.Black),
            headlineLargeEmphasized = base.headlineLarge.copy(fontFamily = displayBold, fontWeight = FontWeight.Black),
            headlineMediumEmphasized = base.headlineMedium.copy(fontFamily = displayBold, fontWeight = FontWeight.Black),
            headlineSmallEmphasized = base.headlineSmall.copy(fontFamily = displayBold, fontWeight = FontWeight.ExtraBold),
            titleLargeEmphasized = base.titleLarge.copy(fontFamily = displayBold, fontWeight = FontWeight.ExtraBold),
            titleMediumEmphasized = base.titleMedium.copy(fontFamily = displayBold, fontWeight = FontWeight.ExtraBold),
            titleSmallEmphasized = base.titleSmall.copy(fontFamily = displayBold, fontWeight = FontWeight.ExtraBold),
            bodyLargeEmphasized = base.bodyLarge.copy(fontFamily = text, fontWeight = FontWeight.Bold),
            bodyMediumEmphasized = base.bodyMedium.copy(fontFamily = text, fontWeight = FontWeight.Bold),
            bodySmallEmphasized = base.bodySmall.copy(fontFamily = text, fontWeight = FontWeight.Bold),
            labelLargeEmphasized = base.labelLarge.copy(fontFamily = text, fontWeight = FontWeight.Bold),
            labelMediumEmphasized = base.labelMedium.copy(fontFamily = text, fontWeight = FontWeight.Bold),
            labelSmallEmphasized = base.labelSmall.copy(fontFamily = text, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
internal fun wrappedTitleStyle(): TextStyle {
    val context = LocalContext.current
    return remember(context) {
        TextStyle(
            fontFamily = buildWrappedFontFamily(context, weight = 900, width = 104f, round = 40f),
            fontWeight = FontWeight.Black,
            fontSize = 24.sp,
            lineHeight = 28.sp,
        )
    }
}

@Composable
internal fun wrappedLabelStyle(): TextStyle {
    val context = LocalContext.current
    return remember(context) {
        TextStyle(
            fontFamily = buildWrappedFontFamily(context, weight = 800, width = 88f),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
            lineHeight = 26.sp,
        )
    }
}

@Composable
internal fun wrappedNumberStyle(): TextStyle {
    val context = LocalContext.current
    return remember(context) {
        TextStyle(
            fontFamily = buildWrappedFontFamily(context, weight = 700),
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontFeatureSettings = "tnum",
        )
    }
}

@Composable
internal fun WrappedHeadline(
    text: String,
    palette: WrappedPalette,
    modifier: Modifier = Modifier,
    maxFontSize: TextUnit = 96.sp,
    minFontSize: TextUnit = 28.sp,
    maxLines: Int = 2,
    textAlign: TextAlign = TextAlign.Start,
    visible: Boolean = true,
    motionEnabled: Boolean = false,
) {
    val context = LocalContext.current
    val flex = rememberWrappedReveal(visible, motionEnabled, 60, Spring.StiffnessLow, 0.32f)
    // Pre-cache discrete native Typeface steps safely outside render loops.
    val stepFamilies = remember(context) {
        listOf(
            buildWrappedFontFamily(context, 440, width = 84f, round = 40f),
            buildWrappedFontFamily(context, 640, width = 92f, round = 40f),
            buildWrappedFontFamily(context, 800, width = 100f, round = 40f),
            buildWrappedFontFamily(context, 920, width = 108f, round = 40f),
        )
    }
    val stepIndex = (flex.value.coerceIn(0f, 1f) * 3f).roundToInt().coerceIn(0, stepFamilies.lastIndex)
    val finalStyle = remember(textAlign, stepFamilies) {
        TextStyle(
            fontFamily = stepFamilies.last(),
            fontWeight = FontWeight.Black,
            lineHeight = 1.0.em,
            letterSpacing = (-0.02).em,
            fontFeatureSettings = "tnum",
            textAlign = textAlign,
        )
    }
    val style = remember(finalStyle, stepIndex) {
        finalStyle.copy(fontFamily = stepFamilies[stepIndex])
    }
    val measurer = rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val room = (constraints.maxWidth * 0.96f).toInt()
        val (lines, size) = remember(text, finalStyle, maxFontSize, minFontSize, room, maxLines) {
            fun widthOf(value: String) =
                measurer.measure(value, finalStyle.copy(fontSize = maxFontSize), softWrap = false, maxLines = 1).size.width

            fun fit(w: Int) = if (w > room && room > 0) maxFontSize.value * room / w else maxFontSize.value
            val single = fit(widthOf(text))
            if (maxLines == 1 || single >= maxOf(minFontSize.value, maxFontSize.value * 0.4f)) {
                1 to single
            } else {
                var sz = fit(text.split(' ').filter { it.isNotEmpty() }.maxOfOrNull { widthOf(it) } ?: 0)
                while (sz > minFontSize.value &&
                    measurer.measure(
                        text,
                        finalStyle.copy(fontSize = sz.sp),
                        maxLines = maxLines,
                        constraints = Constraints(maxWidth = room.coerceAtLeast(1)),
                    ).hasVisualOverflow
                ) {
                    sz -= 2f
                }
                maxLines to sz
            }
        }
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val s = 0.94f + 0.06f * flex.value
                    scaleX = s
                    scaleY = s
                },
            color = palette.fill,
            style = style.copy(fontSize = maxOf(size, minFontSize.value).sp),
            maxLines = lines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun WrappedFigure(
    value: Long,
    format: (Long) -> String,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    modifier: Modifier = Modifier,
    maxFontSize: TextUnit = 104.sp,
    textAlign: TextAlign = TextAlign.Start,
) {
    var seen by rememberSaveable { mutableStateOf(false) }
    val progress = remember(value) { Animatable(if (seen || !motionEnabled) 1f else 0f) }
    val motion = MaterialTheme.motionScheme
    LaunchedEffect(value, visible, motionEnabled) {
        if (seen || !motionEnabled) {
            progress.snapTo(1f)
        } else if (visible) {
            seen = true
            progress.animateTo(1f, motion.slowEffectsSpec())
        }
    }
    WrappedHeadline(
        text = format((value * progress.value).roundToLong().coerceIn(0L, value)),
        palette = palette,
        modifier = modifier.clearAndSetSemantics { contentDescription = format(value) },
        maxFontSize = maxFontSize,
        maxLines = 1,
        textAlign = textAlign,
        visible = visible,
        motionEnabled = motionEnabled,
    )
}

@Composable
internal fun WrappedSticker(
    text: String,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    modifier: Modifier = Modifier,
    tilt: Float = -2f,
    delayMillis: Long = 260,
) {
    val haptics = LocalHapticFeedback.current
    val reveal = rememberWrappedReveal(visible, motionEnabled, delayMillis, Spring.StiffnessMedium, 0.6f) {
        runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }
    Text(
        text = text,
        modifier = modifier
            .graphicsLayer {
                val v = reveal.value
                scaleX = 1.25f - 0.25f * v
                scaleY = scaleX
                rotationZ = tilt - 6f * (1f - v)
                alpha = (v * 4f).coerceIn(0f, 1f)
            }
            .background(palette.sticker, RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        color = palette.onSticker,
        style = wrappedLabelStyle(),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun WrappedPills(
    labels: List<String>,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    modifier: Modifier = Modifier,
    delayMillis: Long = 420,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { index, label ->
            val reveal = rememberWrappedReveal(visible, motionEnabled, delayMillis + index * 80L, Spring.StiffnessMedium, 0.5f)
            Text(
                text = label,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = reveal.value
                        scaleY = reveal.value
                    }
                    .background(palette.pill, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                color = palette.onPill,
                style = wrappedNumberStyle(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal class WrappedMorphShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotation: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (size.width <= 0.5f || size.height <= 0.5f) {
            return Outline.Rectangle(Rect.Zero)
        }
        return runCatching {
            val p = progress.coerceIn(0f, 1f)
            val cubics = morph.asCubics(p)
            val points = cubics.flatMap { cubic ->
                (0..8).map { step ->
                    val t = step / 8f
                    val u = 1f - t
                    val a = u * u * u
                    val b = 3f * u * u * t
                    val c = 3f * u * t * t
                    val d = t * t * t
                    Offset(
                        a * cubic.anchor0X + b * cubic.control0X + c * cubic.control1X + d * cubic.anchor1X,
                        a * cubic.anchor0Y + b * cubic.control0Y + c * cubic.control1Y + d * cubic.anchor1Y,
                    )
                }
            }
            if (points.isEmpty()) {
                return@runCatching Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
            }
            val centerX = (points.minOf { it.x } + points.maxOf { it.x }) / 2f
            val centerY = (points.minOf { it.y } + points.maxOf { it.y }) / 2f
            val reach = points.maxOf { hypot(it.x - centerX, it.y - centerY) }
            val fit = if (reach > 0.5f) 0.5f / reach else 1f
            val path = morph.toPath(p, Path())
            path.transform(
                Matrix().apply {
                    scale(size.width, size.height)
                    translate(0.5f, 0.5f)
                    rotateZ(rotation)
                    scale(fit, fit)
                    translate(-centerX, -centerY)
                },
            )
            Outline.Generic(path)
        }.getOrElse {
            Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }
    }
}

internal fun RoundedPolygon.toPolygonShape(): Shape {
    val morph = Morph(this, this)
    return WrappedMorphShape(morph, 1f, 0f)
}

@Composable
internal fun WrappedShapedArtwork(
    item: WrappedStatItem,
    polygon: RoundedPolygon,
    visible: Boolean,
    motionEnabled: Boolean,
    modifier: Modifier = Modifier,
    delayMillis: Long = 0,
    turnMillis: Int = 0,
    tilt: Float = 0f,
) {
    val morph = remember(polygon) { Morph(MaterialShapes.Circle, polygon) }
    val reveal = rememberWrappedReveal(visible, motionEnabled, delayMillis, Spring.StiffnessLow, 0.48f)
    val turn = rememberWrappedPhase(cycleMillis = turnMillis, running = visible && motionEnabled && turnMillis > 0)
    val poke = remember { Animatable(0f) }
    val squish = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    Box(
        modifier
            .then(
                if (motionEnabled) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                scope.launch { squish.animateTo(0.86f, spring(0.6f, Spring.StiffnessHigh)) }
                                val released = tryAwaitRelease()
                                scope.launch { squish.animateTo(1f, spring(0.3f, Spring.StiffnessMedium)) }
                                if (released) {
                                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
                                    scope.launch { poke.animateTo(poke.targetValue + 120f, spring(0.55f, Spring.StiffnessLow)) }
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                },
            )
            .graphicsLayer {
                val v = reveal.value
                val scale = (0.35f + 0.65f * v) * squish.value
                scaleX = scale
                scaleY = scale
                rotationZ = tilt - 50f * (1f - v)
                alpha = (v * 3f).coerceIn(0f, 1f)
            }
            .graphicsLayer {
                shape = WrappedMorphShape(morph, reveal.value, turn.value * 360f + poke.value)
                clip = true
            }
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (item.thumbnailUrl.isNullOrBlank()) {
            Icon(Icons.Rounded.MusicNote, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        } else {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.thumbnailUrl)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun WrappedRankBadge(
    rank: String,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val reveal = rememberWrappedReveal(visible, motionEnabled, 520, Spring.StiffnessMedium, 0.4f)
    val turn = rememberWrappedPhase(cycleMillis = 14_000, running = visible && motionEnabled)
    val morph = remember { Morph(MaterialShapes.SoftBurst, MaterialShapes.SoftBurst) }
    val context = LocalContext.current
    val rankStyle = remember(context) {
        TextStyle(
            fontFamily = buildWrappedFontFamily(context, 900, width = 104f),
            fontWeight = FontWeight.Black,
            fontSize = 34.sp,
        )
    }
    Box(
        modifier
            .graphicsLayer {
                scaleX = reveal.value
                scaleY = reveal.value
                rotationZ = -12f
            }
            .graphicsLayer {
                shape = WrappedMorphShape(morph, 1f, turn.value * 360f)
                clip = true
            }
            .background(palette.sticker),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rank,
            color = palette.onSticker,
            style = rankStyle,
            maxLines = 1,
        )
    }
}

@Composable
internal fun WrappedArtwork(
    item: WrappedStatItem,
    modifier: Modifier,
    shape: Shape,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, shape)
            .graphicsLayer {
                this.shape = shape
                clip = true
            },
        contentAlignment = Alignment.Center,
    ) {
        if (item.thumbnailUrl.isNullOrBlank()) {
            Icon(Icons.Rounded.MusicNote, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        } else {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.thumbnailUrl)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun ArtworkMosaicBackdrop(
    mosaicUrls: List<String>,
    modifier: Modifier = Modifier,
    tileAspectRatio: Float = 1.15f,
) {
    if (mosaicUrls.isEmpty()) return
    BoxWithConstraints(modifier = modifier) {
        val cols = 4
        val tileW = maxWidth / cols
        val tileH = tileW * tileAspectRatio
        val rows = kotlin.math.ceil(maxHeight / tileH).toInt().coerceAtLeast(4)
        Column {
            repeat(rows) { r ->
                Row {
                    repeat(cols) { c ->
                        AsyncImage(
                            model = mosaicUrls[(r * cols + c) % mosaicUrls.size],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(tileW)
                                .height(tileH)
                        )
                    }
                }
            }
        }
    }
}
