package com.musicplayer.lytrix.ui.radio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.musicplayer.lytrix.feature.radio.LiveRadioArtworkLoader
import com.musicplayer.lytrix.feature.radio.LiveRadioArtworkResolver
import com.musicplayer.lytrix.feature.radio.RadioStation
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
internal data class RadioCardVisualStyle(
    val tileFillColor: Color,
    val tileIsLight: Boolean,
    val tileHasUniformEdge: Boolean,
    val heroStartColor: Color,
    val heroEndColor: Color,
    val accentColor: Color,
    val hasArtworkBitmap: Boolean
)

@Immutable
internal data class ResolvedStationVisual(
    val artworkUrl: String,
    val style: RadioCardVisualStyle
)

private data class CuratedRadioGradient(
    val heroStart: Color,
    val heroEnd: Color,
    val tileFill: Color,
    val accent: Color
)

private val CuratedEditorialPalettes = listOf(
    CuratedRadioGradient(
        heroStart = Color(0xFF7D1F2E),
        heroEnd = Color(0xFF280B13),
        tileFill = Color(0xFF6B1826),
        accent = Color(0xFFFFA5B4)
    ),
    CuratedRadioGradient(
        heroStart = Color(0xFF0E685B),
        heroEnd = Color(0xFF082622),
        tileFill = Color(0xFF0D5B4E),
        accent = Color(0xFF67E8D0)
    ),
    CuratedRadioGradient(
        heroStart = Color(0xFF9C5D18),
        heroEnd = Color(0xFF331B06),
        tileFill = Color(0xFF8B5212),
        accent = Color(0xFFFCD34D)
    ),
    CuratedRadioGradient(
        heroStart = Color(0xFF312E81),
        heroEnd = Color(0xFF13113A),
        tileFill = Color(0xFF262369),
        accent = Color(0xFFA5B4FC)
    ),
    CuratedRadioGradient(
        heroStart = Color(0xFF144B6E),
        heroEnd = Color(0xFF081D2B),
        tileFill = Color(0xFF12405E),
        accent = Color(0xFF7DD3FC)
    ),
    CuratedRadioGradient(
        heroStart = Color(0xFF5D2275),
        heroEnd = Color(0xFF200B2B),
        tileFill = Color(0xFF4A1A5E),
        accent = Color(0xFFE9B5FF)
    )
)

internal object RadioPaletteCache {
    private val cache = LruCache<String, RadioCardVisualStyle>(200)
    private val resolvedUrlCache = LruCache<String, String>(200)

    fun fallbackStyle(stationUuid: String, slotOffset: Int = 0): RadioCardVisualStyle {
        val curated = CuratedEditorialPalettes[(curatedPaletteIndex(stationUuid) + slotOffset) % CuratedEditorialPalettes.size]
        return RadioCardVisualStyle(
            tileFillColor = curated.tileFill,
            tileIsLight = false,
            tileHasUniformEdge = false,
            heroStartColor = curated.heroStart,
            heroEndColor = curated.heroEnd,
            accentColor = curated.accent,
            hasArtworkBitmap = false
        )
    }

    fun peekVisual(station: RadioStation, extraArtworkUrl: String? = null, slotOffset: Int = 0): ResolvedStationVisual {
        val direct = extraArtworkUrl?.takeIf { it.isNotBlank() }
            ?: LiveRadioArtworkResolver.cachedArtworkFor(station)
            ?: resolvedUrlCache.get(station.uuid)
            ?: station.safeFaviconUrl
        val cachedStyle = if (direct.isNotBlank()) cache.get("${station.uuid}|$direct|$slotOffset") else null
        return ResolvedStationVisual(
            artworkUrl = direct,
            style = cachedStyle ?: fallbackStyle(station.uuid, slotOffset)
        )
    }

    suspend fun resolveStationVisual(
        context: Context,
        station: RadioStation,
        extraArtworkUrl: String? = null,
        slotOffset: Int = 0
    ): ResolvedStationVisual {
        val appContext = context.applicationContext
        var url = extraArtworkUrl?.takeIf { it.isNotBlank() }
            ?: LiveRadioArtworkResolver.cachedArtworkFor(station)
            ?: resolvedUrlCache.get(station.uuid)
            ?: station.safeFaviconUrl

        if (url.isBlank() && station.homepageUrl.isNotBlank()) {
            url = withContext(Dispatchers.IO) {
                LiveRadioArtworkResolver.resolve(station.homepageUrl).orEmpty()
            }
            if (url.isNotBlank()) {
                resolvedUrlCache.put(station.uuid, url)
            }
        }

        if (url.isBlank()) {
            return ResolvedStationVisual("", fallbackStyle(station.uuid, slotOffset))
        }

        val cacheKey = "${station.uuid}|$url|$slotOffset"
        cache.get(cacheKey)?.let { cached ->
            return ResolvedStationVisual(url, cached)
        }

        val computed = withContext(Dispatchers.IO) {
            try {
                val loader = LiveRadioArtworkLoader.get(appContext)
                val request = ImageRequest.Builder(appContext)
                    .data(url)
                    .size(96)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request) as? SuccessResult ?: return@withContext null
                val bitmap = result.drawable.toBitmap(
                    width = result.drawable.intrinsicWidth.coerceIn(32, 96),
                    height = result.drawable.intrinsicHeight.coerceIn(32, 96),
                    config = Bitmap.Config.ARGB_8888
                )
                buildStyleFromBitmap(bitmap, station.uuid, slotOffset)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null
            }
        }

        if (computed != null) {
            cache.put(cacheKey, computed)
            return ResolvedStationVisual(url, computed)
        }
        return ResolvedStationVisual(url, fallbackStyle(station.uuid, slotOffset))
    }

    internal fun buildStyleFromBitmap(
        bitmap: Bitmap,
        stationUuid: String,
        slotOffset: Int = 0
    ): RadioCardVisualStyle {
        val fallback = fallbackStyle(stationUuid, slotOffset)
        val palette = Palette.from(bitmap).maximumColorCount(12).generate()

        val vibrant = palette.vibrantSwatch?.rgb
        val darkVibrant = palette.darkVibrantSwatch?.rgb
        val muted = palette.mutedSwatch?.rgb
        val darkMuted = palette.darkMutedSwatch?.rgb
        val dominant = palette.dominantSwatch?.rgb
        val lightVibrant = palette.lightVibrantSwatch?.rgb

        val edgeSample = sampleUniformOpaqueEdgeColor(bitmap)
        val tileColor = edgeSample
            ?: darkVibrant?.let(::Color)
            ?: vibrant?.let(::Color)
            ?: dominant?.let(::Color)
            ?: fallback.tileFillColor

        val tileIsLight = tileColor.luminance() > 0.44f

        val heroPrimaryRaw = (vibrant ?: darkVibrant ?: dominant)?.let(::Color)
            ?: edgeSample?.takeIf { it.luminance() < 0.7f }
            ?: fallback.heroStartColor
        val heroSecondaryRaw = (darkMuted ?: darkVibrant ?: muted ?: dominant)?.let(::Color)
            ?: fallback.heroEndColor

        val heroStart = ensureEditorialHeroColor(heroPrimaryRaw, minDarkFactor = 0.28f, maxLuminance = 0.24f)
        val heroEnd = ensureEditorialHeroColor(heroSecondaryRaw, minDarkFactor = 0.62f, maxLuminance = 0.10f)
        val accent = (lightVibrant ?: vibrant ?: dominant)?.let(::Color)?.let { color ->
            if (color.luminance() < 0.35f) lerp(color, Color.White, 0.45f) else color
        } ?: fallback.accentColor

        return RadioCardVisualStyle(
            tileFillColor = tileColor,
            tileIsLight = tileIsLight,
            tileHasUniformEdge = edgeSample != null,
            heroStartColor = heroStart,
            heroEndColor = heroEnd,
            accentColor = accent,
            hasArtworkBitmap = true
        )
    }
}

internal fun curatedPaletteIndex(seed: String): Int {
    if (seed.isEmpty()) return 0
    var hash = 0x811C9DC5.toInt()
    for (ch in seed) {
        hash = hash xor ch.code
        hash *= 0x01000193
    }
    return abs(hash) % CuratedEditorialPalettes.size
}

/**
 * Checks outer edge + subtle inset perimeter. Only returns a color if the image genuinely shares
 * a uniform solid backdrop along its edges (like white/solid logos). Otherwise returns null so the
 * tile renders true full-bleed Crop with zero inner border gap.
 */
internal fun sampleUniformOpaqueEdgeColor(bitmap: Bitmap): Color? {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 8 || h < 8) return null

    val xInset = (w * 0.08f).toInt().coerceIn(1, w / 4)
    val yInset = (h * 0.08f).toInt().coerceIn(1, h / 4)
    val xMax = (w - 1 - xInset).coerceAtLeast(xInset + 1)
    val yMax = (h - 1 - yInset).coerceAtLeast(yInset + 1)
    val xMid = w / 2
    val yMid = h / 2

    val points = arrayOf(
        xInset to yInset,
        xMax to yInset,
        xInset to yMax,
        xMax to yMax,
        xMid to yInset,
        xMid to yMax,
        xInset to yMid,
        xMax to yMid
    )

    val opaquePixels = ArrayList<Int>(points.size)
    for ((x, y) in points) {
        val px = bitmap.getPixel(x, y)
        if (AndroidColor.alpha(px) >= 220) {
            opaquePixels.add(px)
        }
    }

    if (opaquePixels.size < 7) return null

    val avgR = opaquePixels.sumOf { AndroidColor.red(it) } / opaquePixels.size
    val avgG = opaquePixels.sumOf { AndroidColor.green(it) } / opaquePixels.size
    val avgB = opaquePixels.sumOf { AndroidColor.blue(it) } / opaquePixels.size

    val maxChannelDelta = opaquePixels.maxOf { px ->
        maxOf(
            abs(AndroidColor.red(px) - avgR),
            abs(AndroidColor.green(px) - avgG),
            abs(AndroidColor.blue(px) - avgB)
        )
    }

    if (maxChannelDelta > 26) return null

    return Color(red = avgR / 255f, green = avgG / 255f, blue = avgB / 255f, alpha = 1f)
}

internal fun ensureEditorialHeroColor(
    source: Color,
    minDarkFactor: Float,
    maxLuminance: Float
): Color {
    val darkened = lerp(source, Color(0xFF0C0E16), minDarkFactor.coerceIn(0f, 1f))
    val lum = darkened.luminance()
    if (lum <= maxLuminance) return darkened
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(darkened.toArgb(), hsl)
    hsl[2] = (hsl[2] * 0.50f).coerceAtMost(maxLuminance + 0.06f)
    return Color(ColorUtils.HSLToColor(hsl))
}
