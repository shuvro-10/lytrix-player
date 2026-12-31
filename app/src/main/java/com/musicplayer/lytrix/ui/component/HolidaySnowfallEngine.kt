package com.musicplayer.lytrix.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure snow physics ported from Mornye's HolidaySnow engine (Canvas-based, zero external deps).
 * - Parallax falling snowflakes with auto-settle after 20s idle (wakes on touch).
 * - Organic snowbank accumulation along floating bar top edges matching exact corner radii.
 * - Interactive finger brush/sweep that clears snow and launches gravity-driven falling clumps.
 */
object HolidaySnowMath {
    const val MAX_FLAKES = 120
    const val AREA_PER_FLAKE_DP2 = 9_500f
    const val DRIFT_STEP_DP = 3f
    const val DRIFT_DEEPEST_DP = 7.5f
    const val DRIFT_THIN_DP = 0.35f
    const val DRIFT_SPREAD_DP = 9f
    const val SWEEP_REACH_DP = 34f
    const val SWEEP_SLOP_DP = 8f
    const val SETTLE_AFTER_SEC = 20f
    const val FADE_SEC = 2.4f
    const val MELT_SEC = 8f
    const val CLUMP_GRAVITY_DP_S2 = 520f
    const val CLUMP_LIFE_SEC = 0.78f
    const val MAX_CLUMPS = 120

    fun flakeCountForField(widthDp: Float, heightDp: Float, limit: Int = 88): Int {
        if (widthDp <= 1f || heightDp <= 1f) return 0
        val computed = (widthDp * heightDp / AREA_PER_FLAKE_DP2).toInt()
        return computed.coerceIn(14, limit.coerceIn(14, MAX_FLAKES))
    }

    /** Exact drop of a rounded corner below the top straight edge at [xDp]. */
    fun cornerFallDp(xDp: Float, widthDp: Float, radiusDp: Float): Float {
        if (radiusDp <= 0f) return 0f
        val edge = min(xDp, widthDp - xDp)
        if (edge >= radiusDp) return 0f
        val across = radiusDp - edge
        return radiusDp - sqrt(max(0f, radiusDp * radiusDp - across * across))
    }

    /** Organic maximum snow thickness at [xDp], tapering smoothly to 0 near curved corners. */
    fun maxSnowRoomDp(xDp: Float, widthDp: Float, radiusDp: Float): Float {
        val edge = min(xDp, widthDp - xDp)
        val taperRadius = min(radiusDp.coerceAtLeast(6f), (widthDp * 0.12f).coerceAtLeast(5f))
        val t = ((edge - taperRadius * 0.08f) / (taperRadius * 0.78f)).coerceIn(0f, 1f)
        val smooth = t * t * (3f - 2f * t)
        val lumps = 0.64f +
            0.20f * sin(xDp / 23f + 1.3f) +
            0.10f * sin(xDp / 9.5f + 4.1f) +
            0.06f * sin(xDp / 41f + 0.4f)
        return DRIFT_DEEPEST_DP * lumps * smooth
    }
}

data class SnowFlakeSpec(
    val xNorm: Float,
    val startNorm: Float,
    val depth: Float,
    val swayDp: Float,
    val swayRate: Float,
    val phase: Float,
) {
    val radiusDp: Float get() = 1.05f + depth * 1.85f
    val alpha: Float get() = 0.34f + depth * 0.42f
    private val speedDpPerSec: Float get() = 34f + depth * 46f

    fun xAtDp(timeSec: Float, fieldWidthDp: Float): Float =
        xNorm * fieldWidthDp + swayDp * sin(swayRate * timeSec + phase)

    fun yAtDp(timeSec: Float, fieldHeightDp: Float): Float {
        val margin = 8f
        val span = fieldHeightDp + margin * 2f
        val raw = (startNorm * span + speedDpPerSec * timeSec) % span
        return (if (raw < 0f) raw + span else raw) - margin
    }

    companion object {
        val sharedFlakes: List<SnowFlakeSpec> = run {
            val rng = Random(1225)
            List(HolidaySnowMath.MAX_FLAKES) {
                SnowFlakeSpec(
                    xNorm = rng.nextFloat(),
                    startNorm = rng.nextFloat(),
                    depth = rng.nextFloat(),
                    swayDp = 6f + rng.nextFloat() * 12f,
                    swayRate = 0.35f + rng.nextFloat() * 0.55f,
                    phase = rng.nextFloat() * (2f * PI.toFloat()),
                )
            }
        }
    }
}

/**
 * Mutable snowbank profile along a single floating bar top edge (in dp units).
 */
@Stable
class SnowDriftState {
    private var depths = FloatArray(0)
    var widthDp: Float = 0f
        private set
    var radiusDp: Float = 0f
        private set
    var hasSnow: Boolean = false
        private set

    /** Bumped on every change so Compose Canvas redraws efficiently without recomposing parents. */
    var version by mutableIntStateOf(0)
        private set

    val binCount: Int get() = depths.size
    fun depthAt(index: Int): Float = depths[index]
    fun xDpAt(index: Int): Float = (index + 0.5f) * HolidaySnowMath.DRIFT_STEP_DP

    fun ensureGeometry(widthDp: Float, radiusDp: Float) {
        val count = max(0, floor(widthDp / HolidaySnowMath.DRIFT_STEP_DP).toInt())
        if (count != depths.size || abs(radiusDp - this.radiusDp) > 0.5f) {
            depths = FloatArray(count)
            hasSnow = false
            this.widthDp = widthDp
            this.radiusDp = radiusDp
            version++
        } else {
            this.widthDp = widthDp
        }
    }

    /** Seeds a pleasant initial dusting (used in interactive settings previews). */
    fun seedPreviewSnow(widthDp: Float, radiusDp: Float, fillFraction: Float = 0.72f) {
        ensureGeometry(widthDp, radiusDp)
        if (depths.isEmpty()) return
        var any = false
        for (i in depths.indices) {
            val x = xDpAt(i)
            val room = HolidaySnowMath.maxSnowRoomDp(x, widthDp, radiusDp)
            val d = room * fillFraction
            depths[i] = d
            if (d > HolidaySnowMath.DRIFT_THIN_DP) any = true
        }
        hasSnow = any
        version++
    }

    fun land(xDp: Float, amountDp: Float, widthDp: Float, radiusDp: Float) {
        if (!hasSnow && amountDp <= HolidaySnowMath.DRIFT_THIN_DP) return
        ensureGeometry(widthDp, radiusDp)
        val count = depths.size
        if (count == 0) return

        val spread = HolidaySnowMath.DRIFT_SPREAD_DP
        val first = floor((xDp - spread * 3f) / HolidaySnowMath.DRIFT_STEP_DP).toInt().coerceIn(0, count)
        val last = ceil((xDp + spread * 3f) / HolidaySnowMath.DRIFT_STEP_DP).toInt().coerceIn(0, count)
        var grew = false
        for (i in first until last) {
            val at = xDpAt(i)
            val away = (at - xDp) / spread
            val room = HolidaySnowMath.maxSnowRoomDp(at, widthDp, radiusDp)
            val next = min(room, depths[i] + amountDp * exp(-away * away / 2f))
            if (next > depths[i] + 0.01f) {
                depths[i] = next
                grew = true
            }
        }
        if (grew) {
            hasSnow = true
            version++
        }
    }

    /**
     * Sweeps snow around [atDp] within [reachDp] (or clears all when [atDp] is null).
     * Returns clump spawn coordinates in local dp relative to the bar's top-left corner.
     */
    fun sweep(atDp: Float? = null, reachDp: Float = HolidaySnowMath.SWEEP_REACH_DP): List<Offset> {
        if (!hasSnow || depths.isEmpty()) return emptyList()
        val clumps = ArrayList<Offset>(16)
        var remaining = false
        for (i in depths.indices) {
            val depth = depths[i]
            if (depth <= 0f) continue
            val x = xDpAt(i)
            val away = if (atDp == null) 0f else abs(x - atDp) / reachDp.coerceAtLeast(1f)
            val keep = ((away - 0.70f) / 0.30f).coerceIn(0f, 1f)
            val taken = depth * (1f - keep)
            val newDepth = depth - taken
            depths[i] = newDepth
            if (newDepth > 0.05f) remaining = true
            val lumpCount = ceil(taken / 4.8f).toInt().coerceAtMost(2)
            for (lump in 0 until lumpCount) {
                val y = HolidaySnowMath.cornerFallDp(x, widthDp, radiusDp) - taken * (lump + 0.45f) / 2.2f
                clumps.add(Offset(x, y))
            }
        }
        hasSnow = remaining
        version++
        return clumps
    }

    fun melt(amountDp: Float): Boolean {
        if (!hasSnow || amountDp <= 0f) return false
        var remaining = false
        for (i in depths.indices) {
            val d = depths[i]
            if (d <= 0f) continue
            val next = max(0f, d - amountDp)
            depths[i] = next
            if (next > 0.05f) remaining = true
        }
        hasSnow = remaining
        version++
        return remaining
    }

    fun clear() {
        if (!hasSnow) return
        depths.fill(0f)
        hasSnow = false
        version++
    }
}

private class SnowClump(
    var xDp: Float,
    var yDp: Float,
    var vxDp: Float,
    var vyDp: Float,
    val radiusDp: Float,
    var ageSec: Float,
)

@Stable
class SweptSnowField {
    private val clumps = ArrayList<SnowClump>(64)
    private val rng = Random(947)
    var version by mutableIntStateOf(0)
        private set

    val isEmpty: Boolean get() = clumps.isEmpty()

    fun add(xDp: Float, yDp: Float, pushX: Float) {
        if (clumps.size >= HolidaySnowMath.MAX_CLUMPS) return
        clumps.add(
            SnowClump(
                xDp = xDp,
                yDp = yDp,
                vxDp = pushX * (0.28f + rng.nextFloat() * 0.48f) + (rng.nextFloat() - 0.5f) * 28f,
                vyDp = -(8f + rng.nextFloat() * 26f),
                radiusDp = 0.85f + rng.nextFloat() * 1.15f,
                ageSec = -rng.nextFloat() * 0.06f,
            )
        )
        version++
    }

    fun advance(dtSec: Float) {
        if (clumps.isEmpty()) return
        val iter = clumps.iterator()
        while (iter.hasNext()) {
            val c = iter.next()
            c.ageSec += dtSec
            if (c.ageSec < 0f) continue
            c.vyDp += HolidaySnowMath.CLUMP_GRAVITY_DP_S2 * dtSec
            c.xDp += c.vxDp * dtSec
            c.yDp += c.vyDp * dtSec
            if (c.ageSec >= HolidaySnowMath.CLUMP_LIFE_SEC) {
                iter.remove()
            }
        }
        version++
    }

    fun clear() {
        if (clumps.isEmpty()) return
        clumps.clear()
        version++
    }

    fun draw(scope: DrawScope, color: Color, rimColor: Color?) {
        // Read version so DrawScope subscribes to updates
        val v = version
        if (v < 0 || clumps.isEmpty()) return
        val density = scope.density
        for (i in clumps.indices) {
            val c = clumps[i]
            if (c.ageSec < 0f) continue
            val progress = (c.ageSec / HolidaySnowMath.CLUMP_LIFE_SEC).coerceIn(0f, 1f)
            val gone = ((progress - 0.42f) / 0.58f).coerceIn(0f, 1f)
            val alpha = 0.88f * (1f - gone)
            if (alpha <= 0.01f) continue
            val center = Offset(c.xDp * density, c.yDp * density)
            val r = c.radiusDp * (1f - gone * 0.25f) * density
            scope.drawCircle(color = color.copy(alpha = alpha), radius = r, center = center)
            if (rimColor != null) {
                scope.drawCircle(
                    color = rimColor.copy(alpha = 0.55f * (1f - gone)),
                    radius = r,
                    center = center,
                    style = Stroke(width = 0.7f * density),
                )
            }
        }
    }
}

internal class SnowLedgeRegistration(
    val id: String,
    val drift: SnowDriftState,
    var boundsDp: Rect? = null,
    var cornerRadiusDp: Float = 20f,
    var open: Boolean = true,
)

@Stable
class HolidaySnowfallController {
    var enabled by mutableStateOf(false)
    var snowOnLedges by mutableStateOf(true)
    var showFallingFlakes by mutableStateOf(true)

    var clockSec by mutableFloatStateOf(0f)
        private set
    var level by mutableFloatStateOf(0f)
        private set

    var hostOriginRootPx: Offset = Offset.Zero
    var hostWidthDp: Float = 0f
    var hostHeightDp: Float = 0f

    private var untouchedSec: Float = 0f
    private var wakeTrigger by mutableIntStateOf(0)
    internal val swept = SweptSnowField()
    private val ledges = LinkedHashMap<String, SnowLedgeRegistration>()
    private var ledgeRenderTick by mutableIntStateOf(0)

    val wakeGeneration: Int get() = wakeTrigger
    val renderTick: Int get() = ledgeRenderTick

    val isIdleSettled: Boolean
        get() = untouchedSec >= HolidaySnowMath.SETTLE_AFTER_SEC && level <= 0.001f && swept.isEmpty

    fun wake() {
        untouchedSec = 0f
        wakeTrigger++
    }

    internal fun activeLedges(): List<SnowLedgeRegistration> =
        ledges.values.filter { it.open && it.boundsDp != null }

    internal fun registerLedge(id: String, drift: SnowDriftState, cornerRadiusDp: Float): SnowLedgeRegistration {
        val existing = ledges[id]
        if (existing != null) {
            existing.cornerRadiusDp = cornerRadiusDp
            return existing
        }
        val reg = SnowLedgeRegistration(id = id, drift = drift, cornerRadiusDp = cornerRadiusDp)
        ledges[id] = reg
        ledgeRenderTick++
        return reg
    }

    internal fun unregisterLedge(id: String) {
        if (ledges.remove(id) != null) {
            ledgeRenderTick++
        }
    }

    internal fun notifyLedgeChanged() {
        ledgeRenderTick++
    }

    internal fun spawnClumpsFromLedge(reg: SnowLedgeRegistration, localClumpsDp: List<Offset>, pushX: Float) {
        if (!enabled || localClumpsDp.isEmpty()) return
        val bounds = reg.boundsDp ?: return
        for (pt in localClumpsDp) {
            swept.add(bounds.left + pt.x, bounds.top + pt.y, pushX)
        }
        ledgeRenderTick++
        wake()
    }

    internal fun step(dtSec: Float, showPageSnow: Boolean) {
        val dt = dtSec.coerceIn(0f, 0.08f)
        untouchedSec += dt
        val settling = untouchedSec >= HolidaySnowMath.SETTLE_AFTER_SEC
        val deltaLevel = (if (settling || !showPageSnow) -dt else dt) / HolidaySnowMath.FADE_SEC
        level = (level + deltaLevel).coerceIn(0f, 1f)

        val before = clockSec
        clockSec += dt

        if (!showPageSnow) {
            val meltAmt = dt * HolidaySnowMath.DRIFT_DEEPEST_DP / HolidaySnowMath.MELT_SEC
            for (reg in ledges.values) {
                reg.drift.melt(meltAmt)
            }
        } else if (snowOnLedges && level > 0.05f && hostWidthDp > 1f && hostHeightDp > 1f && ledges.isNotEmpty()) {
            val activeLedges = ledges.values.filter { it.open && it.boundsDp != null }
            if (activeLedges.isNotEmpty()) {
                val count = HolidaySnowMath.flakeCountForField(hostWidthDp, hostHeightDp)
                val flakes = SnowFlakeSpec.sharedFlakes
                var landedAny = false
                for (i in 0 until count) {
                    val f = flakes[i]
                    val x = f.xAtDp(clockSec, hostWidthDp)
                    val yNow = f.yAtDp(clockSec, hostHeightDp)
                    val yPrev = f.yAtDp(before, hostHeightDp)
                    if (yNow < yPrev) continue // wrapped around screen bottom -> top
                    for (reg in activeLedges) {
                        val b = reg.boundsDp ?: continue
                        if (x < b.left || x > b.right) continue
                        if (yNow >= b.top && yPrev < b.top) {
                            reg.drift.land(
                                xDp = x - b.left,
                                amountDp = (2.1f + f.depth * 2.2f) * level,
                                widthDp = b.width,
                                radiusDp = min(reg.cornerRadiusDp, b.height * 0.5f),
                            )
                            landedAny = true
                        }
                    }
                }
                if (landedAny) {
                    ledgeRenderTick++
                }
            }
        }

        swept.advance(dt)
    }

    fun clearAllSnow() {
        level = 0f
        swept.clear()
        for (reg in ledges.values) {
            reg.drift.clear()
        }
    }
}

val LocalHolidaySnowfallController = compositionLocalOf<HolidaySnowfallController?> { null }
val LocalSnowLedgeVisible = compositionLocalOf { true }

/**
 * Draws a [SnowDriftState] bank with smooth quadratic Bézier curves along the top of a bar.
 */
internal fun DrawScope.drawSnowDrift(
    drift: SnowDriftState,
    bankColor: Color,
    rimColor: Color?,
) {
    // Subscribe to drift updates
    val v = drift.version
    if (v < 0 || !drift.hasSnow || drift.binCount == 0) return

    val d = density
    val step = HolidaySnowMath.DRIFT_STEP_DP
    val thin = HolidaySnowMath.DRIFT_THIN_DP
    val fillColor = bankColor.copy(alpha = 0.92f)
    val rimStroke = if (rimColor != null) Stroke(width = 0.8f * d) else null

    fun edgeYAtDp(xDp: Float): Float =
        HolidaySnowMath.cornerFallDp(xDp.coerceIn(0f, drift.widthDp), drift.widthDp, drift.radiusDp)

    fun edgeY(i: Int): Float = edgeYAtDp(drift.xDpAt(i))

    var from = -1
    val n = drift.binCount
    for (i in 0..n) {
        val lying = i < n && drift.depthAt(i) > thin
        if (lying && from < 0) from = i
        if (lying || from < 0) continue

        val path = Path()
        val startXDp = (drift.xDpAt(from) - step / 2f).coerceAtLeast(0f)
        val startX = startXDp * d
        val startY = (edgeYAtDp(startXDp) + 0.65f) * d
        var lastX = startX
        var lastY = startY
        path.moveTo(startX, startY)

        for (k in from until i) {
            val nx = drift.xDpAt(k) * d
            val ny = (edgeY(k) - drift.depthAt(k)) * d
            val mx = (lastX + nx) * 0.5f
            val my = (lastY + ny) * 0.5f
            path.quadraticTo(lastX, lastY, mx, my)
            lastX = nx
            lastY = ny
        }
        val endXDp = (drift.xDpAt(i - 1) + step / 2f).coerceAtMost(drift.widthDp)
        val endX = endXDp * d
        val endY = (edgeYAtDp(endXDp) + 0.65f) * d
        path.quadraticTo(lastX, lastY, endX, endY)

        for (k in i - 1 downTo from) {
            val rest = min(drift.depthAt(k) * 0.48f + 0.65f, 1.9f)
            path.lineTo(drift.xDpAt(k) * d, (edgeY(k) + rest) * d)
        }
        path.close()

        drawPath(path = path, color = fillColor)
        if (rimColor != null && rimStroke != null) {
            drawPath(path = path, color = rimColor.copy(alpha = 0.55f), style = rimStroke)
        }
        from = -1
    }
}

/**
 * Root host that renders falling snowflakes and swept falling snow clumps across Lytrix.
 * Automatically pauses when the app leaves foreground or after 20s idle, and wakes on touch.
 */
@Composable
fun HolidaySnowfallHost(
    enabled: Boolean,
    showOnCurrentPage: Boolean,
    snowOnLedges: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val controller = remember { HolidaySnowfallController() }
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isForeground = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    controller.enabled = enabled
    controller.snowOnLedges = snowOnLedges

    LaunchedEffect(enabled) {
        if (enabled) controller.wake() else controller.clearAllSnow()
    }

    LaunchedEffect(enabled, isForeground, showOnCurrentPage, controller.wakeGeneration) {
        if (!enabled || !isForeground) return@LaunchedEffect
        var lastNs = 0L
        while (isActive) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dtSec = (ns - lastNs) / 1_000_000_000f
                    controller.step(dtSec = dtSec, showPageSnow = showOnCurrentPage)
                }
                lastNs = ns
            }
            if (controller.isIdleSettled) break
        }
    }

    val flakeColor = if (isDark) Color.White else scheme.outline
    val bankColor = if (isDark) Color.White else scheme.surfaceContainerLowest
    val rimColor = if (isDark) null else scheme.outline

    CompositionLocalProvider(LocalHolidaySnowfallController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords: LayoutCoordinates ->
                    controller.hostOriginRootPx = coords.positionInRoot()
                    controller.hostWidthDp = coords.size.width / density.density
                    controller.hostHeightDp = coords.size.height / density.density
                }
                .pointerInput(enabled, snowOnLedges, showOnCurrentPage) {
                    if (!enabled) return@pointerInput
                    val slopPx = HolidaySnowMath.SWEEP_SLOP_DP * density.density
                    awaitPointerEventScope {
                        var downPosPx: Offset? = null
                        var lastXpx = 0f
                        var lockedLedge: SnowLedgeRegistration? = null
                        var allowConsumeBrush = false
                        var isBrushingSnow = false

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.pressed) {
                                controller.wake()
                                if (downPosPx == null) {
                                    downPosPx = change.position
                                    lastXpx = change.position.x
                                    isBrushingSnow = false
                                    lockedLedge = null
                                    allowConsumeBrush = false

                                    if (snowOnLedges && showOnCurrentPage) {
                                        val touchXDp = change.position.x / density.density
                                        val touchYDp = change.position.y / density.density
                                        val hit = controller.activeLedges().firstOrNull { reg ->
                                            val b = reg.boundsDp ?: return@firstOrNull false
                                            reg.drift.hasSnow &&
                                                touchXDp in (b.left - 8f)..(b.right + 8f) &&
                                                touchYDp in (b.top - 22f)..(b.bottom + 4f)
                                        }
                                        lockedLedge = hit
                                        // Only consume drag across the whole body for bars that have no swipe gestures of their own
                                        // (Online Bottom Nav Bar). For MiniPlayer, Selected Tab, and Search Bars, only consume when
                                        // wiping directly along the top snow crest so swipes, tab scrolling, and text editing ALWAYS work!
                                        allowConsumeBrush = if (hit != null) {
                                            val b = hit.boundsDp
                                            val consumeWholeBody = hit.id == "online_bottom_nav"
                                            consumeWholeBody || (b != null && touchYDp <= b.top + 10f)
                                        } else {
                                            false
                                        }
                                    }
                                } else {
                                    val target = lockedLedge
                                    if (target != null && target.drift.hasSnow) {
                                        val dxFromDown = change.position.x - downPosPx.x
                                        val dyFromDown = change.position.y - downPosPx.y
                                        val dist = sqrt(dxFromDown * dxFromDown + dyFromDown * dyFromDown)
                                        if (dist >= slopPx) {
                                            val b = target.boundsDp
                                            if (b != null) {
                                                if (!isBrushingSnow && abs(dyFromDown) > abs(dxFromDown) * 1.3f) {
                                                    // Vertical swipe (expand/dismiss MiniPlayer): shake all snow off, NEVER consume!
                                                    val clumps = target.drift.sweep()
                                                    controller.spawnClumpsFromLedge(target, clumps, pushX = 0f)
                                                    lockedLedge = null
                                                } else {
                                                    // Horizontal wipe: brush snow; only consume if on Bottom Bar or snow crest above MiniPlayer
                                                    val deltaX = change.position.x - lastXpx
                                                    val localXDp = (change.position.x / density.density) - b.left
                                                    val clumps = target.drift.sweep(
                                                        atDp = localXDp,
                                                        reachDp = HolidaySnowMath.SWEEP_REACH_DP,
                                                    )
                                                    val push = (if (deltaX == 0f) 1f else sign(deltaX)) * 56f
                                                    controller.spawnClumpsFromLedge(target, clumps, pushX = push)
                                                    if (allowConsumeBrush) {
                                                        isBrushingSnow = true
                                                        change.consume()
                                                    }
                                                }
                                            }
                                        }
                                    } else if (isBrushingSnow && allowConsumeBrush) {
                                        change.consume()
                                    }
                                    lastXpx = change.position.x
                                }
                            } else {
                                if (isBrushingSnow && allowConsumeBrush) {
                                    change.consume()
                                }
                                downPosPx = null
                                lockedLedge = null
                                allowConsumeBrush = false
                                isBrushingSnow = false
                            }
                        }
                    }
                },
        ) {
            content()

            // Falling flakes + Unclipped Ledge Snowbanks + Swept Clumps overlay (zero touch interception!)
            if (enabled) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(98f),
                ) {
                    val shown = controller.level
                    val t = controller.clockSec
                    // Subscribe to ledge updates so snowbanks always redraw even after idle settle or touch brush
                    val tick = controller.renderTick
                    if (tick >= 0 && shown > 0.01f && controller.showFallingFlakes && showOnCurrentPage) {
                        val wDp = size.width / this.density
                        val hDp = size.height / this.density
                        val count = HolidaySnowMath.flakeCountForField(wDp, hDp)
                        val flakes = SnowFlakeSpec.sharedFlakes
                        for (i in 0 until count) {
                            val f = flakes[i]
                            val xPx = f.xAtDp(t, wDp) * this.density
                            val yPx = f.yAtDp(t, hDp) * this.density
                            if (xPx < -6f || xPx > size.width + 6f || yPx < -6f || yPx > size.height + 6f) continue
                            drawCircle(
                                color = flakeColor.copy(alpha = f.alpha * shown),
                                radius = f.radiusDp * this.density,
                                center = Offset(xPx, yPx),
                            )
                        }
                    }

                    // Draw unclipped snowbanks directly above every active registered ledge
                    if (controller.snowOnLedges && showOnCurrentPage) {
                        val activeLedges = controller.activeLedges()
                        for (i in activeLedges.indices) {
                            val reg = activeLedges[i]
                            val b = reg.boundsDp ?: continue
                            val driftVersion = reg.drift.version
                            if (driftVersion >= 0 && reg.drift.hasSnow) {
                                translate(left = b.left * this.density, top = b.top * this.density) {
                                    drawSnowDrift(
                                        drift = reg.drift,
                                        bankColor = bankColor,
                                        rimColor = rimColor,
                                    )
                                }
                            }
                        }
                    }

                    controller.swept.draw(this, bankColor, rimColor)
                }
            }
        }
    }
}

/**
 * Turns any floating bar (MiniPlayer, Online Bottom Nav Pill) into an interactive snow ledge:
 * - Falling snowflakes naturally accumulate into soft curved snowbanks along the top edge.
 * - Dragging a finger across the bar brushes snow away and launches falling snow clumps
 *   WITHOUT blocking clicks, tab taps, or horizontal MiniPlayer swipes.
 */
fun Modifier.holidaySnowLedge(
    id: String,
    cornerRadius: Dp,
    open: Boolean = true,
): Modifier = composed {
    val controller = LocalHolidaySnowfallController.current
    if (controller == null) return@composed this

    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val drift = remember(id) { SnowDriftState() }
    val registration = remember(controller, id) {
        controller.registerLedge(id, drift, cornerRadius.value)
    }

    val clampedRadius = registration.boundsDp?.let { b -> min(cornerRadius.value, b.height * 0.5f) } ?: cornerRadius.value
    registration.cornerRadiusDp = clampedRadius
    val effectiveOpen = open && LocalSnowLedgeVisible.current
    val prevOpen = remember(id) { mutableStateOf(effectiveOpen) }
    if (prevOpen.value && !effectiveOpen) {
        val dropped = drift.sweep()
        controller.spawnClumpsFromLedge(registration, dropped, pushX = 0f)
    }
    prevOpen.value = effectiveOpen
    registration.open = effectiveOpen

    DisposableEffect(controller, id) {
        onDispose {
            controller.unregisterLedge(id)
        }
    }

    this
        .onGloballyPositioned { coords ->
            if (!coords.isAttached) return@onGloballyPositioned
            val wDp = coords.size.width / density.density
            val hDp = coords.size.height / density.density
            if (wDp <= 4f || hDp <= 4f) return@onGloballyPositioned
            val rootPos = coords.positionInRoot()
            val relX = (rootPos.x - controller.hostOriginRootPx.x) / density.density
            val relY = (rootPos.y - controller.hostOriginRootPx.y) / density.density
            val actualCornerRadius = min(cornerRadius.value, hDp * 0.5f)
            registration.cornerRadiusDp = actualCornerRadius
            registration.boundsDp = Rect(relX, relY, relX + wDp, relY + hDp)
            drift.ensureGeometry(wDp, actualCornerRadius)
            controller.notifyLedgeChanged()
        }
}

/**
 * Self-contained interactive snowfall preview widget for SurfaceEffectsScreen & Event Shop.
 * Users can swipe their finger across the miniature bottom bar to actually brush snow off!
 */
@Composable
fun InteractiveSnowfallPreviewBox(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val density = LocalDensity.current
    val drift = remember { SnowDriftState() }
    val swept = remember { SweptSnowField() }
    var clockSec by remember { mutableFloatStateOf(0f) }
    var boxWidthDp by remember { mutableFloatStateOf(0f) }
    var boxHeightDp by remember { mutableFloatStateOf(0f) }
    var barRectDp by remember { mutableStateOf<Rect?>(null) }
    var seeded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (isActive) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.06f)
                    val prev = clockSec
                    clockSec += dt
                    val b = barRectDp
                    if (b != null && boxWidthDp > 1f && boxHeightDp > 1f) {
                        if (!seeded) {
                            drift.seedPreviewSnow(b.width, 18f, fillFraction = 0.78f)
                            seeded = true
                        }
                        val flakes = SnowFlakeSpec.sharedFlakes
                        val count = if (compact) 18 else 32
                        for (i in 0 until count) {
                            val f = flakes[i]
                            val x = f.xAtDp(clockSec, boxWidthDp)
                            val yNow = f.yAtDp(clockSec, boxHeightDp)
                            val yPrev = f.yAtDp(prev, boxHeightDp)
                            if (yNow >= yPrev && x in b.left..b.right && yNow >= b.top && yPrev < b.top) {
                                drift.land(x - b.left, 1.15f + f.depth, b.width, 18f)
                            }
                        }
                    }
                    swept.advance(dt)
                }
                lastNs = ns
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) 74.dp else 112.dp)
            .clip(RoundedCornerShape(if (compact) 12.dp else 18.dp))
            .background(Color(0xFF0A141E))
            .onGloballyPositioned { coords ->
                boxWidthDp = coords.size.width / density.density
                boxHeightDp = coords.size.height / density.density
                val barW = (boxWidthDp - if (compact) 20f else 36f).coerceAtLeast(40f)
                val barH = if (compact) 30f else 42f
                val left = (boxWidthDp - barW) / 2f
                val top = boxHeightDp - barH - if (compact) 10f else 16f
                barRectDp = Rect(left, top, left + barW, top + barH)
            }
            .pointerInput(compact) {
                if (compact) return@pointerInput
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val b = barRectDp ?: return@detectDragGestures
                    val xDp = change.position.x / density.density - b.left
                    val clumps = drift.sweep(atDp = xDp, reachDp = 28f)
                    val push = (if (dragAmount.x == 0f) 1f else sign(dragAmount.x)) * 68f
                    for (pt in clumps) {
                        swept.add(b.left + pt.x, b.top + pt.y, push)
                    }
                }
            },
    ) {
        // Falling flakes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val wDp = size.width / this.density
            val hDp = size.height / this.density
            val count = if (compact) 18 else 32
            val flakes = SnowFlakeSpec.sharedFlakes
            for (i in 0 until count) {
                val f = flakes[i]
                drawCircle(
                    color = Color.White.copy(alpha = f.alpha),
                    radius = f.radiusDp * this.density,
                    center = Offset(f.xAtDp(clockSec, wDp) * this.density, f.yAtDp(clockSec, hDp) * this.density),
                )
            }
        }

        if (!compact) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AcUnit,
                    contentDescription = null,
                    tint = Color(0xFF7DD3FC),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Swipe across the bar to brush off snow",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFBAE6FD),
                )
            }
        }

        // Miniature floating pill bar with real snowbank on top
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = if (compact) 10.dp else 18.dp, vertical = if (compact) 10.dp else 16.dp)
                .fillMaxWidth()
                .height(if (compact) 30.dp else 42.dp)
                .drawWithContent {
                    drawContent()
                    drawSnowDrift(drift = drift, bankColor = Color.White, rimColor = null)
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF172536)),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(if (compact) 14.dp else 18.dp))
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(if (compact) 14.dp else 18.dp))
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(if (compact) 14.dp else 18.dp))
                }
            }
        }

        // Falling swept clumps on top
        Canvas(modifier = Modifier.fillMaxSize()) {
            swept.draw(this, Color.White, null)
        }
    }
}
