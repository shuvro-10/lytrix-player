package com.musicplayer.lytrix.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.ui.theme.SeasonalEventManager
import com.musicplayer.lytrix.ui.theme.WinterFrostEventRules
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure geometry and periodic path math for the AI Studio-inspired Frosted Ice Skaters theme.
 * All coordinates are normalized to [0f, 1f] so rendering scales cleanly across any capsule size.
 */
object FrostedIceMath {

    private const val TWO_PI = (2.0 * PI).toFloat()

    enum class FrostTarget {
        SEARCH_BAR,
        MINI_PLAYER,
        TABS_NAV,
        NOW_PLAYING,
    }

    data class CrackSegment(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val strokeWeight: Float,
        val alpha: Float,
    )

    data class SkaterPose(
        val x: Float,
        val y: Float,
        val facingSign: Float, // +1f right, -1f left
        val tiltDeg: Float,
        val stridePhase: Float,
        val coatColor: Color,
        val hatColor: Color,
        val scarfColor: Color,
        val scale: Float,
    )

    data class TrailPoint(
        val x: Float,
        val y: Float,
        val alpha: Float,
    )

    enum class SkaterRegion {
        FULL_SURFACE,
        BORDER_BANDS,
    }

    /** Delicate edge/corner hairline crystalline cracks keeping central text completely readable. */
    val capsuleCracks: List<CrackSegment> = listOf(
        // Left-side delicate hairlines
        CrackSegment(0.01f, 0.28f, 0.09f, 0.42f, 0.65f, 0.56f),
        CrackSegment(0.09f, 0.42f, 0.17f, 0.37f, 0.48f, 0.34f),
        CrackSegment(0.09f, 0.42f, 0.12f, 0.58f, 0.52f, 0.38f),
        CrackSegment(0.03f, 0.78f, 0.14f, 0.67f, 0.60f, 0.50f),
        CrackSegment(0.14f, 0.67f, 0.24f, 0.71f, 0.42f, 0.28f),
        // Right-side crystalline branches
        CrackSegment(0.985f, 0.20f, 0.89f, 0.36f, 0.68f, 0.60f),
        CrackSegment(0.89f, 0.36f, 0.78f, 0.48f, 0.52f, 0.40f),
        CrackSegment(0.78f, 0.48f, 0.71f, 0.43f, 0.38f, 0.24f),
        CrackSegment(0.89f, 0.36f, 0.94f, 0.55f, 0.45f, 0.32f),
        CrackSegment(0.96f, 0.84f, 0.86f, 0.73f, 0.56f, 0.44f),
        CrackSegment(0.86f, 0.73f, 0.79f, 0.79f, 0.38f, 0.25f),
    )

    // Tiny icy snow specks (x, y, sizeFactor, phaseOffset)
    internal val snowSpecks: List<FloatArray> = listOf(
        floatArrayOf(0.18f, 0.24f, 0.9f, 0.1f),
        floatArrayOf(0.32f, 0.78f, 1.1f, 0.3f),
        floatArrayOf(0.46f, 0.22f, 0.8f, 0.5f),
        floatArrayOf(0.61f, 0.66f, 1.2f, 0.7f),
        floatArrayOf(0.72f, 0.26f, 1.0f, 0.2f),
        floatArrayOf(0.82f, 0.72f, 0.9f, 0.9f),
        floatArrayOf(0.55f, 0.38f, 0.75f, 0.4f),
        floatArrayOf(0.24f, 0.62f, 0.85f, 0.6f),
    )

    private val skaterPalettes = listOf(
        // (Coat, Hat, Scarf) matching cozy warm-toned storybook palette on cool dark ice
        Triple(Color(0xFF475569), Color(0xFFF59E0B), Color(0xFFEF4444)), // Slate jacket + amber beanie + red scarf
        Triple(Color(0xFF60A5FA), Color(0xFFF8FAFC), Color(0xFF38BDF8)), // Winter sky hoodie + white pom beanie
        Triple(Color(0xFFEA580C), Color(0xFFFEF3C7), Color(0xFFF43F5E)), // Warm amber parka + cream hat + rose scarf
    )

    fun wrapProgress(progress: Float): Float {
        if (!progress.isFinite()) return 0f
        val mod = progress % 1f
        return if (mod < 0f) mod + 1f else mod
    }

    /**
     * Evaluates closed C1-continuous normalized skater coordinates on the frosted surface.
     * Curves favor lower & wide gentle figure-8 ice loops just like Google AI Studio.
     */
    fun evaluatePosition(
        skaterIndex: Int,
        progress: Float,
        region: SkaterRegion = SkaterRegion.FULL_SURFACE,
    ): Offset {
        val t = wrapProgress(progress) * TWO_PI
        return when (region) {
            SkaterRegion.BORDER_BANDS -> {
                when (skaterIndex % 2) {
                    0 -> Offset(
                        (0.50f + 0.36f * sin(t + 0.3f)).coerceIn(0.06f, 0.94f),
                        (0.068f + 0.015f * cos(2f * t + 0.5f)).coerceIn(0.03f, 0.11f),
                    )
                    else -> Offset(
                        (0.50f - 0.35f * cos(t + 1.1f)).coerceIn(0.06f, 0.94f),
                        (0.942f + 0.014f * sin(2f * t + 0.9f)).coerceIn(0.90f, 0.975f),
                    )
                }
            }
            SkaterRegion.FULL_SURFACE -> {
                when (skaterIndex % 3) {
                    0 -> {
                        val x = (0.50f + 0.34f * sin(t + 0.25f) + 0.04f * cos(2f * t)).coerceIn(0.07f, 0.93f)
                        val y = (0.64f + 0.16f * sin(2f * t + 0.3f)).coerceIn(0.24f, 0.84f)
                        Offset(x, y)
                    }
                    1 -> {
                        val x = (0.48f - 0.36f * cos(t + 1.25f)).coerceIn(0.07f, 0.93f)
                        val y = (0.58f + 0.19f * sin(t + 0.7f) * cos(t + 0.1f)).coerceIn(0.22f, 0.82f)
                        Offset(x, y)
                    }
                    else -> {
                        val x = (0.56f + 0.29f * cos(t + 2.5f)).coerceIn(0.07f, 0.93f)
                        val y = (0.60f + 0.17f * sin(2f * t + 1.7f)).coerceIn(0.24f, 0.82f)
                        Offset(x, y)
                    }
                }
            }
        }
    }

    fun evaluateSkaterPose(
        skaterIndex: Int,
        progress: Float,
        region: SkaterRegion = SkaterRegion.FULL_SURFACE,
    ): SkaterPose {
        val dt = 0.004f
        val pCurr = evaluatePosition(skaterIndex, progress, region)
        val pNext = evaluatePosition(skaterIndex, progress + dt, region)
        val dx = pNext.x - pCurr.x
        val dy = pNext.y - pCurr.y
        val facingSign = if (dx >= 0f) 1f else -1f
        val leanFromSlope = if (hypot(dx, dy) > 1e-6f) {
            (atan2(dy, kotlin.math.abs(dx) + 0.002f) * 14f).coerceIn(-12f, 12f)
        } else 0f
        val (coat, hat, scarf) = skaterPalettes[skaterIndex % skaterPalettes.size]
        val stridePhase = wrapProgress(progress * if (skaterIndex == 1) 7f else 6f) * TWO_PI
        val scale = when {
            region == SkaterRegion.BORDER_BANDS -> 0.85f
            skaterIndex == 0 -> 1.0f
            skaterIndex == 1 -> 0.92f
            else -> 0.86f
        }
        return SkaterPose(
            x = pCurr.x,
            y = pCurr.y,
            facingSign = facingSign,
            tiltDeg = leanFromSlope * facingSign + facingSign * 8f,
            stridePhase = stridePhase,
            coatColor = coat,
            hatColor = hat,
            scarfColor = scarf,
            scale = scale,
        )
    }

    fun sampleTrail(
        skaterIndex: Int,
        progress: Float,
        region: SkaterRegion = SkaterRegion.FULL_SURFACE,
        steps: Int = 24,
        spanFraction: Float = 0.16f,
    ): List<TrailPoint> {
        if (steps <= 1) return emptyList()
        return (0 until steps).map { idx ->
            val ratio = idx.toFloat() / (steps - 1).toFloat()
            val sampleT = progress - (1f - ratio) * spanFraction
            val pos = evaluatePosition(skaterIndex, sampleT, region)
            TrailPoint(
                x = pos.x,
                y = pos.y,
                alpha = (ratio * ratio * 0.62f).coerceIn(0f, 1f),
            )
        }
    }
}

@Composable
fun rememberIsWinterFrostActive(): Boolean =
    rememberIsWinterFrostActiveFor(FrostedIceMath.FrostTarget.SEARCH_BAR)

@Composable
fun rememberIsWinterFrostActiveFor(target: FrostedIceMath.FrostTarget): Boolean {
    val context = LocalContext.current
    val dataStore = remember(context) { DataStoreManager(context.applicationContext) }
    val eventState by SeasonalEventManager.state.collectAsState()
    LaunchedEffect(context) {
        SeasonalEventManager.ensureLoaded(context)
    }

    val seasonalTheme by dataStore.seasonalThemeFlow.collectAsState(initial = DataStoreManager.SEASONAL_THEME_NONE)
    if (seasonalTheme != DataStoreManager.SEASONAL_THEME_WINTER_FROST) return false

    val targetEnabled by when (target) {
        FrostedIceMath.FrostTarget.SEARCH_BAR ->
            dataStore.surfaceEffectOnSearchFlow.collectAsState(initial = true)
        FrostedIceMath.FrostTarget.MINI_PLAYER ->
            dataStore.surfaceEffectOnMiniPlayerFlow.collectAsState(initial = true)
        FrostedIceMath.FrostTarget.TABS_NAV ->
            dataStore.surfaceEffectOnTabsFlow.collectAsState(initial = true)
        FrostedIceMath.FrostTarget.NOW_PLAYING ->
            dataStore.surfaceEffectOnNowPlayingFlow.collectAsState(initial = false)
    }
    if (!targetEnabled) return false

    return eventState.isItemUsable(WinterFrostEventRules.ITEM_FROSTED_ICE_PILL)
}

/**
 * Refined AI Studio-style Frosted Ice Skaters overlay:
 * - Translucent icy edge frost + razor-thin hairline crystalline fractures
 * - Floating snow dust particles
 * - 3/4-angle miniature winter skaters gliding on smooth double-blade trails
 * - Purely visual (does not consume pointer/touch events)
 */
@Composable
fun FrostedIceSkatersOverlay(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    isLightSurface: Boolean = false,
    compact: Boolean = false,
    borderOnly: Boolean = false,
    skaterCount: Int = if (compact) 2 else 3,
    artworkMaskCenterX: Dp = 0.dp,
    artworkMaskRadius: Dp = 0.dp,
    enabled: Boolean = true,
) {
    if (!enabled) return

    val transition = rememberInfiniteTransition(label = "frosted_ice_skaters_v2")
    val loopProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ice_rink_cycle_v2",
    )

    val activeSkaters = skaterCount.coerceIn(0, 3)
    val coatPath = remember { Path() }
    val scarfPath = remember { Path() }
    val artworkHolePath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        val cornerPx = cornerRadius.toPx().coerceAtMost(size.minDimension * 0.5f)
        val radius = CornerRadius(cornerPx, cornerPx)

        // 1. Subtle Glacial Tint & Edge-Focused Frost Mist (clean center!)
        if (!borderOnly) {
            val baseFrost = if (isLightSurface) {
                Brush.verticalGradient(
                    0.0f to Color(0xFFE3F3FF).copy(alpha = 0.50f),
                    0.5f to Color(0xFFCDE9FC).copy(alpha = 0.34f),
                    1.0f to Color(0xFFBAE0FA).copy(alpha = 0.56f),
                )
            } else {
                Brush.verticalGradient(
                    0.0f to Color(0xFF102438).copy(alpha = 0.54f),
                    0.5f to Color(0xFF0A1826).copy(alpha = 0.38f),
                    1.0f to Color(0xFF173652).copy(alpha = 0.62f),
                )
            }
            drawRoundRect(brush = baseFrost, cornerRadius = radius)
        }

        // Bottom & edge frost haze (mirrors AI Studio capsule mist)
        val frostGlow = if (isLightSurface) Color.White else Color(0xFF9FE1FF)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(frostGlow.copy(alpha = if (borderOnly) 0.14f else 0.22f), Color.Transparent),
                center = Offset(w * 0.10f, h * 0.90f),
                radius = w * 0.45f,
            ),
            cornerRadius = radius,
        )
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(frostGlow.copy(alpha = if (borderOnly) 0.14f else 0.22f), Color.Transparent),
                center = Offset(w * 0.92f, h * 0.85f),
                radius = w * 0.45f,
            ),
            cornerRadius = radius,
        )

        // Helper block for cracks, specks, and skaters (clipped around circular artwork hole if requested)
        val drawIceDetails: DrawScope.() -> Unit = {
            // 2. Razor-Thin Branched Ice Cracks (both left & right corners & perimeter!)
            val crackGlowColor = if (isLightSurface) Color(0xFF478AC9) else Color(0xFF7DD3FC)
            val crackAlphaScale = if (borderOnly) 0.52f else 0.85f
            FrostedIceMath.capsuleCracks.forEach { seg ->
                if (borderOnly && seg.y1 in 0.16f..0.84f && seg.y2 in 0.16f..0.84f) return@forEach
                val p1 = Offset(seg.x1 * w, seg.y1 * h)
                val p2 = Offset(seg.x2 * w, seg.y2 * h)
                drawLine(
                    color = crackGlowColor.copy(alpha = (seg.alpha * 0.22f * crackAlphaScale).coerceIn(0f, 1f)),
                    start = p1,
                    end = p2,
                    strokeWidth = (seg.strokeWeight * 1.9f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = (seg.alpha * 0.65f * crackAlphaScale).coerceIn(0f, 1f)),
                    start = p1,
                    end = p2,
                    strokeWidth = seg.strokeWeight.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // 3. Delicate Floating Snow Specks
            val speckBaseColor = if (isLightSurface) Color(0xFF3B82F6) else Color.White
            FrostedIceMath.snowSpecks.forEach { speck ->
                val sx = ((speck[0] + loopProgress * 0.12f) % 1f) * w
                val sy = ((speck[1] + sin((loopProgress + speck[3]) * 2f * PI.toFloat()) * 0.04f + 1f) % 1f) * h
                if (borderOnly && sy in (h * 0.18f)..(h * 0.82f)) return@forEach
                drawCircle(
                    color = speckBaseColor.copy(alpha = if (isLightSurface) 0.25f else 0.42f),
                    radius = (speck[2] * 1.0f).dp.toPx(),
                    center = Offset(sx, sy),
                )
            }

            // 4. Double Blade Skate Trails + 3/4-Angle Miniature Skaters
            if (!borderOnly && activeSkaters > 0) {
                val trailMainColor = if (isLightSurface) Color(0xFF1E40AF) else Color(0xFFE0F7FF)
                val trailSteps = if (compact) 20 else 28
                val baseHeightPx = if (compact) 11.dp.toPx() else 13.5.dp.toPx()
                val bladeGapPx = 1.6.dp.toPx()

                for (i in 0 until activeSkaters) {
                    val trail = FrostedIceMath.sampleTrail(
                        skaterIndex = i,
                        progress = loopProgress,
                        region = FrostedIceMath.SkaterRegion.FULL_SURFACE,
                        steps = trailSteps,
                        spanFraction = 0.17f,
                    )
                    for (k in 1 until trail.size) {
                        val prev = trail[k - 1]
                        val curr = trail[k]
                        val pStart = Offset(prev.x * w, prev.y * h)
                        val pEnd = Offset(curr.x * w, curr.y * h)
                        val segAlpha = prev.alpha * (if (isLightSurface) 0.34f else 0.46f)
                        drawLine(
                            color = trailMainColor.copy(alpha = segAlpha),
                            start = pStart,
                            end = pEnd,
                            strokeWidth = 0.65.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.White.copy(alpha = segAlpha * 0.65f),
                            start = pStart + Offset(0f, bladeGapPx),
                            end = pEnd + Offset(0f, bladeGapPx),
                            strokeWidth = 0.42.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    val pose = FrostedIceMath.evaluateSkaterPose(
                        skaterIndex = i,
                        progress = loopProgress,
                        region = FrostedIceMath.SkaterRegion.FULL_SURFACE,
                    )
                    drawThreeQuarterSkater(
                        feetCenter = Offset(pose.x * w, pose.y * h),
                        pose = pose,
                        heightPx = baseHeightPx * pose.scale,
                        coatPath = coatPath,
                        scarfPath = scarfPath,
                    )
                }
            }
        }

        val holeRadiusPx = artworkMaskRadius.toPx()
        if (holeRadiusPx > 1f) {
            val holeCenterXPx = artworkMaskCenterX.toPx()
            val holeCenterYPx = h * 0.5f
            artworkHolePath.reset()
            artworkHolePath.addOval(
                Rect(
                    left = holeCenterXPx - holeRadiusPx,
                    top = holeCenterYPx - holeRadiusPx,
                    right = holeCenterXPx + holeRadiusPx,
                    bottom = holeCenterYPx + holeRadiusPx,
                )
            )
            clipPath(path = artworkHolePath, clipOp = ClipOp.Difference) {
                drawIceDetails()
            }
        } else {
            drawIceDetails()
        }

        // 5. Crisp Frosted Glass Perimeter Rim
        val rimBrush = if (isLightSurface) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color(0xFF7DD3FC).copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.85f),
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (borderOnly) 0.16f else 0.36f),
                    Color(0xFF93D5FF).copy(alpha = if (borderOnly) 0.14f else 0.28f),
                    Color.White.copy(alpha = if (borderOnly) 0.14f else 0.32f),
                )
            )
        }
        drawRoundRect(
            brush = rimBrush,
            topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
            size = Size((w - 1.dp.toPx()).coerceAtLeast(1f), (h - 1.dp.toPx()).coerceAtLeast(1f)),
            cornerRadius = radius,
            style = Stroke(width = if (borderOnly) 0.8.dp.toPx() else 1.05.dp.toPx(), join = StrokeJoin.Round),
        )
    }
}

/**
 * Draws an upright 3/4-angle miniature ice skater (boots & blades on ice, cozy coat, trailing scarf, beanie & pom-pom).
 */
private fun DrawScope.drawThreeQuarterSkater(
    feetCenter: Offset,
    pose: FrostedIceMath.SkaterPose,
    heightPx: Float,
    coatPath: Path,
    scarfPath: Path,
) {
    val dir = pose.facingSign // +1 facing right, -1 facing left
    val stride = sin(pose.stridePhase) * heightPx * 0.18f
    val glideBounce = kotlin.math.abs(cos(pose.stridePhase)) * heightPx * 0.04f

    // 1. Soft drop shadow directly under skates
    drawOval(
        color = Color(0xFF04101B).copy(alpha = 0.36f),
        topLeft = Offset(feetCenter.x - heightPx * 0.44f, feetCenter.y - heightPx * 0.08f),
        size = Size(heightPx * 0.88f, heightPx * 0.22f),
    )

    val footBackX = feetCenter.x - dir * heightPx * 0.16f - stride
    val footFrontX = feetCenter.x + dir * heightPx * 0.16f + stride
    val hipY = feetCenter.y - heightPx * 0.28f - glideBounce
    val hipX = feetCenter.x + dir * heightPx * 0.03f
    val shoulderY = feetCenter.y - heightPx * 0.62f - glideBounce
    val shoulderX = hipX + dir * heightPx * 0.08f

    // 2. Gleaming steel skate blades & boots
    drawLine(
        color = Color(0xFFE0F7FF),
        start = Offset(footBackX - heightPx * 0.11f, feetCenter.y + heightPx * 0.02f),
        end = Offset(footBackX + heightPx * 0.13f, feetCenter.y + heightPx * 0.02f),
        strokeWidth = heightPx * 0.065f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFFE0F7FF),
        start = Offset(footFrontX - heightPx * 0.11f, feetCenter.y - heightPx * 0.02f),
        end = Offset(footFrontX + heightPx * 0.14f, feetCenter.y - heightPx * 0.02f),
        strokeWidth = heightPx * 0.065f,
        cap = StrokeCap.Round,
    )
    // Dark winter pants / legs connecting hip -> boots
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(hipX - dir * heightPx * 0.04f, hipY),
        end = Offset(footBackX, feetCenter.y - heightPx * 0.02f),
        strokeWidth = heightPx * 0.13f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF334155),
        start = Offset(hipX + dir * heightPx * 0.04f, hipY),
        end = Offset(footFrontX, feetCenter.y - heightPx * 0.05f),
        strokeWidth = heightPx * 0.13f,
        cap = StrokeCap.Round,
    )

    // 3. Fluttering scarf streaming behind the skater
    val scarfWave = sin(pose.stridePhase * 1.4f) * heightPx * 0.09f
    scarfPath.reset()
    scarfPath.moveTo(shoulderX - dir * heightPx * 0.04f, shoulderY)
    scarfPath.quadraticTo(
        shoulderX - dir * heightPx * 0.28f,
        shoulderY + heightPx * 0.08f + scarfWave,
        shoulderX - dir * heightPx * 0.48f,
        shoulderY + heightPx * 0.02f - scarfWave,
    )
    drawPath(
        path = scarfPath,
        color = pose.scarfColor,
        style = Stroke(width = heightPx * 0.11f, cap = StrokeCap.Round),
    )

    // 4. Cozy winter parka silhouette (rounded bell trapezoid)
    coatPath.reset()
    coatPath.moveTo(shoulderX - heightPx * 0.13f, shoulderY)
    coatPath.lineTo(shoulderX + heightPx * 0.14f, shoulderY)
    coatPath.lineTo(hipX + heightPx * 0.20f, hipY + heightPx * 0.04f)
    coatPath.lineTo(hipX - heightPx * 0.20f, hipY + heightPx * 0.04f)
    coatPath.close()
    drawPath(path = coatPath, color = pose.coatColor)

    // Scarf collar wrap at neck
    drawOval(
        color = pose.scarfColor,
        topLeft = Offset(shoulderX - heightPx * 0.14f, shoulderY - heightPx * 0.06f),
        size = Size(heightPx * 0.28f, heightPx * 0.11f),
    )

    // Extended balancing skating arms + mittens
    drawLine(
        color = pose.coatColor,
        start = Offset(shoulderX, shoulderY + heightPx * 0.06f),
        end = Offset(shoulderX + dir * heightPx * 0.28f, shoulderY + heightPx * 0.14f),
        strokeWidth = heightPx * 0.09f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = pose.coatColor,
        start = Offset(shoulderX - dir * heightPx * 0.05f, shoulderY + heightPx * 0.06f),
        end = Offset(shoulderX - dir * heightPx * 0.24f, shoulderY + heightPx * 0.20f),
        strokeWidth = heightPx * 0.085f,
        cap = StrokeCap.Round,
    )

    // 5. Head & knit winter beanie with white pom-pom
    val headCenter = Offset(shoulderX + dir * heightPx * 0.04f, shoulderY - heightPx * 0.14f)
    drawCircle(
        color = Color(0xFFF6D5B8),
        radius = heightPx * 0.155f,
        center = headCenter,
    )
    drawArc(
        color = pose.hatColor,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(headCenter.x - heightPx * 0.165f, headCenter.y - heightPx * 0.18f),
        size = Size(heightPx * 0.33f, heightPx * 0.28f),
    )
    // Pom-pom on top of beanie
    drawCircle(
        color = Color.White,
        radius = heightPx * 0.065f,
        center = Offset(headCenter.x - dir * heightPx * 0.04f, headCenter.y - heightPx * 0.20f),
    )
}
