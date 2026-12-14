@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.musicplayer.lytrix.ui.stats

import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.ui.component.LyricsImageGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

internal data class WrappedShareSectionColors(
    val container: Color,
    val content: Color,
    val accent: Color,
    val muted: Color,
)

internal data class WrappedShareColors(
    val background: Color,
    val glow: Color?,
    val content: Color,
    val muted: Color,
    val accent: Color,
    val heroContainer: Color,
    val heroContent: Color,
    val sections: List<WrappedShareSectionColors>,
    val artworkPlaceholder: Color,
)

@Composable
internal fun rememberWrappedShareColors(): WrappedShareColors {
    val c = MaterialTheme.colorScheme
    return WrappedShareColors(
        background = c.primaryFixed.asSrgb(),
        glow = c.tertiaryFixedDim.asSrgb(),
        content = c.onPrimaryFixed.asSrgb(),
        muted = c.onPrimaryFixed.asSrgb(),
        accent = c.onPrimaryFixed.asSrgb(),
        heroContainer = c.onPrimaryFixed.asSrgb(),
        heroContent = c.primaryFixed.asSrgb(),
        sections = listOf(
            WrappedShareSectionColors(c.tertiaryFixedDim.asSrgb(), c.onTertiaryFixed.asSrgb(), c.onTertiaryFixed.asSrgb(), c.onTertiaryFixed.asSrgb()),
            WrappedShareSectionColors(c.onSecondaryFixed.asSrgb(), c.secondaryFixed.asSrgb(), c.tertiaryFixedDim.asSrgb(), c.secondaryFixed.asSrgb()),
            WrappedShareSectionColors(c.primaryFixedDim.asSrgb(), c.onPrimaryFixed.asSrgb(), c.onPrimaryFixed.asSrgb(), c.onPrimaryFixed.asSrgb()),
        ),
        artworkPlaceholder = c.secondaryFixedDim.asSrgb(),
    )
}

internal fun wrappedArtworkShape(circular: Boolean, index: Int): Shape =
    if (circular) {
        when (index % 3) {
            0 -> MaterialShapes.Cookie9Sided
            1 -> MaterialShapes.Circle
            else -> MaterialShapes.Cookie12Sided
        }.toPolygonShape()
    } else {
        when (index % 3) {
            0 -> RoundedCornerShape(24.dp)
            1 -> MaterialShapes.Cookie4Sided.toPolygonShape()
            else -> MaterialShapes.Sunny.toPolygonShape()
        }
    }

private fun sectionShape(isFirst: Boolean, isLast: Boolean): Shape =
    when {
        isFirst && isLast -> RoundedCornerShape(28.dp)
        isFirst -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
        isLast -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 28.dp, bottomEnd = 28.dp)
        else -> RoundedCornerShape(8.dp)
    }

@Composable
internal fun MetrolistWrappedShareDialog(
    year: Int,
    periodLabel: String,
    userName: String,
    totalPlays: Int,
    durationText: String,
    tracks: List<WrappedStatItem>,
    artists: List<WrappedStatItem>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val direction = LocalLayoutDirection.current
    val colors = rememberWrappedShareColors()
    val typography = MaterialTheme.typography
    val logo = painterResource(R.drawable.app_icon)
    val logoShape: Shape? = null
    val heroShape = MaterialTheme.shapes.extraLarge

    val sections = remember(tracks, artists) {
        listOf(
            "Top Songs" to tracks,
            "Top Artists" to artists,
        ).filter { it.second.isNotEmpty() }
    }
    val artworkShapes = remember(sections) {
        sections.map { (_, items) ->
            items.take(3).mapIndexed { index, item -> wrappedArtworkShape(item.circularArtwork, index) }
        }
    }
    val sectionShapes = remember(sections) {
        sections.indices.map { sectionShape(it == 0, it == sections.lastIndex) }
    }

    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(year, periodLabel, userName, totalPlays, durationText, sections) {
        bitmap = null
        failed = false
        try {
            val artworkMap = coroutineScope {
                sections
                    .flatMap { it.second.take(3) }
                    .mapNotNull { it.thumbnailUrl }
                    .distinct()
                    .map { url ->
                        async(Dispatchers.IO) {
                            val bmp = try {
                                withTimeoutOrNull(8_000) {
                                    val req = ImageRequest.Builder(context)
                                        .data(url)
                                        .allowHardware(false)
                                        .size(256)
                                        .build()
                                    val result = context.imageLoader.execute(req) as? SuccessResult
                                    (result?.drawable as? BitmapDrawable)?.bitmap?.asImageBitmap()
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                null
                            }
                            bmp?.let { url to it }
                        }
                    }
                    .awaitAll()
                    .filterNotNull()
                    .toMap()
            }

            bitmap = withContext(Dispatchers.Default) {
                renderWrappedSharePoster(
                    appName = "Lytrix Player",
                    title = "Wrapped $year",
                    period = periodLabel,
                    summary = if (userName.isNotBlank()) "Curated for $userName" else "",
                    plays = totalPlays.toString(),
                    duration = durationText,
                    playsLabel = "Plays",
                    timeLabel = "Listening time",
                    sections = sections,
                    artwork = artworkMap,
                    artworkShapes = artworkShapes,
                    colors = colors,
                    typography = typography,
                    heroShape = heroShape,
                    sectionShapes = sectionShapes,
                    textMeasurer = measurer,
                    layoutDirection = direction,
                    logo = logo,
                    logoShape = logoShape,
                    footer = "LYTRIX PLAYER · WRAPPED $year",
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
        title = { Text("Share Wrapped $year", fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                bitmap?.let { img ->
                    Image(
                        bitmap = img,
                        contentDescription = "Wrapped summary preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                    )
                }
                if ((bitmap == null && !failed) || busy) {
                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                if (failed) {
                    Text("Could not render Wrapped poster.", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onDismiss, enabled = !busy) { Text("Close") }
                OutlinedButton(
                    enabled = bitmap != null && !busy,
                    onClick = {
                        val img = bitmap ?: return@OutlinedButton
                        busy = true
                        scope.launch {
                            try {
                                LyricsImageGenerator.saveBitmapAsFile(
                                    context,
                                    img.asAndroidBitmap(),
                                    "Lytrix_Wrapped_${year}_${System.currentTimeMillis()}",
                                )
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Saved to Pictures/Lytrix Player", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = bitmap != null && !busy,
                onClick = {
                    val img = bitmap ?: return@Button
                    busy = true
                    scope.launch {
                        try {
                            val uri = LyricsImageGenerator.saveBitmapAsFile(
                                context,
                                img.asAndroidBitmap(),
                                "Lytrix_Wrapped_${year}_${System.currentTimeMillis()}",
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            withContext(Dispatchers.Main) {
                                context.startActivity(Intent.createChooser(intent, "Share Lytrix Wrapped $year"))
                            }
                            onDismiss()
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Share failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        } finally {
                            busy = false
                        }
                    }
                },
            ) {
                Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share")
            }
        },
    )
}

private fun renderWrappedSharePoster(
    appName: String,
    title: String,
    period: String,
    summary: String,
    plays: String,
    duration: String,
    playsLabel: String,
    timeLabel: String,
    sections: List<Pair<String, List<WrappedStatItem>>>,
    artwork: Map<String, ImageBitmap>,
    artworkShapes: List<List<Shape>>,
    colors: WrappedShareColors,
    typography: Typography,
    heroShape: Shape,
    sectionShapes: List<Shape>,
    textMeasurer: TextMeasurer,
    layoutDirection: LayoutDirection,
    logo: Painter? = null,
    logoShape: Shape? = null,
    footer: String = "",
): ImageBitmap {
    val width = 1080
    val padding = 48f
    val contentWidth = width - padding.toInt() * 2
    val density = Density(2f)
    val gap = 16f
    val inset = 24f
    val artworkSize = 128
    val rankWidth = 60
    val textWidth = contentWidth - (inset * 2).toInt() - rankWidth - artworkSize - 48

    fun measure(
        text: String,
        style: TextStyle,
        color: Color = colors.content,
        maxWidth: Int = contentWidth,
        lines: Int = 1,
    ) = textMeasurer.measure(
        text = text,
        style = style.copy(color = color),
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        constraints = Constraints(maxWidth = maxWidth),
        density = density,
        layoutDirection = layoutDirection,
    )

    val branding = measure(appName, if (logo != null) typography.headlineMediumEmphasized else typography.labelLarge, colors.accent)
    val logoContainerHeight = if (logo != null) (branding.size.height * 1.6f).roundToInt() else 0
    val logoContainerWidth = logoContainerHeight
    val logoSize = if (logo != null) {
        (logoContainerHeight * if (logoShape != null) 0.72f else 0.92f).roundToInt()
    } else {
        0
    }
    val brandingHeight = maxOf(branding.size.height, logoContainerHeight)
    val heading = measure(title, typography.headlineLargeEmphasized, lines = 2)
    val range = measure(period, typography.titleMedium, colors.accent, lines = 2)
    val description = summary.takeIf { it.isNotBlank() }?.let { measure(it, typography.bodyMedium, colors.muted, lines = Int.MAX_VALUE) }
    val footerText = footer.takeIf { it.isNotBlank() }?.let { measure(it, typography.bodySmall, colors.muted, lines = Int.MAX_VALUE) }
    val metricWidth = (contentWidth - inset * 3).toInt() / 2
    val metrics = listOf(
        measure(plays, typography.displayLargeEmphasized, colors.heroContent, metricWidth, 2) to
            measure(playsLabel, typography.titleMediumEmphasized, colors.heroContent, metricWidth, 2),
        measure(duration, typography.displaySmallEmphasized, colors.heroContent, metricWidth, 2) to
            measure(timeLabel, typography.titleMediumEmphasized, colors.heroContent, metricWidth, 2),
    )
    val valueHeight = metrics.maxOf { (value, _) -> value.size.height }
    val metricHeight = valueHeight + metrics.maxOf { (_, label) -> label.size.height } + inset * 2
    val sectionColors = sections.indices.map { colors.sections[it % colors.sections.size] }
    val labels = sections.mapIndexed { index, (label, _) -> measure(label, typography.titleLargeEmphasized, sectionColors[index].accent) }
    val rankings = sections.mapIndexed { sectionIndex, (_, items) ->
        val section = sectionColors[sectionIndex]
        items.take(3).mapIndexed { index, item ->
            Triple(
                measure((index + 1).toString(), typography.headlineSmallEmphasized, section.accent, rankWidth),
                measure(item.title, typography.titleLargeEmphasized, section.content, textWidth, 2),
                measure(item.subtitle, typography.bodyMedium, section.muted, textWidth),
            )
        }
    }
    val rowHeights = rankings.map { rows ->
        rows.map { (_, name, subtitle) -> maxOf(artworkSize, name.size.height + subtitle.size.height + 8) }
    }
    val sectionHeights = labels.mapIndexed { index, label ->
        inset * 2 + label.size.height + gap + rowHeights[index].sum() + gap * (rowHeights[index].size - 1).coerceAtLeast(0)
    }
    val headerHeight =
        brandingHeight + heading.size.height + range.size.height +
            (description?.let { it.size.height + gap } ?: 0f).toInt() +
            gap * 3 + metricHeight
    val height = (padding * 2 + headerHeight + sectionHeights.sum() + gap * sections.size + (footerText?.size?.height ?: 0)).roundToInt()

    val bitmap = ImageBitmap(width, height.coerceAtLeast(400))
    CanvasDrawScope().draw(density, layoutDirection, Canvas(bitmap), Size(width.toFloat(), height.toFloat())) {
        drawRect(colors.background)
        colors.glow?.let { glow ->
            val lights = listOf(Offset(width * 0.85f, height * 0.08f) to 0.55f, Offset(width * 0.1f, height * 0.55f) to 0.4f)
            lights.forEach { (center, alpha) ->
                val radius = width * 0.9f
                drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = alpha), glow.copy(alpha = 0f)), center, radius), radius, center)
            }
        }
        val rtl = layoutDirection == LayoutDirection.Rtl
        fun xPos(start: Float, elementWidth: Int): Float = if (rtl) width - start - elementWidth else start
        fun textAt(res: TextLayoutResult, start: Float, top: Float) {
            drawText(res, topLeft = Offset(xPos(start, res.size.width), top))
        }

        var y = padding
        if (logo != null) {
            val containerSize = Size(logoContainerWidth.toFloat(), logoContainerHeight.toFloat())
            translate(xPos(padding, logoContainerWidth), y + (brandingHeight - logoContainerHeight) / 2f) {
                val badgeOutline = logoShape?.createOutline(containerSize, layoutDirection, this)
                badgeOutline?.let { drawOutline(it, colors.accent) }
                translate((logoContainerWidth - logoSize) / 2f, (logoContainerHeight - logoSize) / 2f) {
                    val iconSize = Size(logoSize.toFloat(), logoSize.toFloat())
                    if (logoShape == null) {
                        val iconOutline = RoundedCornerShape((logoSize * 0.22f).coerceAtLeast(8f))
                            .createOutline(iconSize, layoutDirection, this)
                        clipPath(Path().apply { addOutline(iconOutline) }) {
                            with(logo) {
                                draw(iconSize)
                            }
                        }
                    } else {
                        with(logo) {
                            draw(iconSize)
                        }
                    }
                }
            }
            textAt(branding, padding + logoContainerWidth + 20f, y + (brandingHeight - branding.size.height) / 2f)
        } else {
            textAt(branding, padding, y)
        }
        y += brandingHeight + gap
        for (text in listOfNotNull(heading, range, description)) {
            textAt(text, padding, y)
            y += text.size.height + gap
        }
        translate(padding, y) {
            drawOutline(heroShape.createOutline(Size(contentWidth.toFloat(), metricHeight), layoutDirection, this), colors.heroContainer)
        }
        metrics.forEachIndexed { index, (value, label) ->
            val start = padding + inset + index * (metricWidth + inset)
            textAt(value, start, y + inset + valueHeight - value.size.height)
            textAt(label, start, y + inset + valueHeight)
        }
        y += metricHeight + gap
        sections.forEachIndexed { sectionIndex, (_, items) ->
            translate(padding, y) {
                drawOutline(
                    sectionShapes[sectionIndex].createOutline(
                        Size(contentWidth.toFloat(), sectionHeights[sectionIndex]),
                        layoutDirection,
                        this,
                    ),
                    sectionColors[sectionIndex].container,
                )
            }
            y += inset
            textAt(labels[sectionIndex], padding + inset, y)
            y += labels[sectionIndex].size.height + gap
            rankings[sectionIndex].forEachIndexed { index, (rank, name, subtitle) ->
                val rowHeight = rowHeights[sectionIndex][index]
                val imageStart = padding + inset + rankWidth + 16
                val imageTop = y + (rowHeight - artworkSize) / 2f
                textAt(rank, padding + inset, y + (rowHeight - rank.size.height) / 2f)
                translate(xPos(imageStart, artworkSize), imageTop) {
                    val outline = artworkShapes[sectionIndex][index].createOutline(
                        Size(artworkSize.toFloat(), artworkSize.toFloat()),
                        layoutDirection,
                        this,
                    )
                    val path = Path().apply { addOutline(outline) }
                    clipPath(path) {
                        drawRect(colors.artworkPlaceholder)
                        artwork[items[index].thumbnailUrl]?.let { image ->
                            val crop = minOf(image.width, image.height)
                            drawImage(
                                image = image,
                                srcOffset = IntOffset((image.width - crop) / 2, (image.height - crop) / 2),
                                srcSize = IntSize(crop, crop),
                                dstSize = IntSize(artworkSize, artworkSize),
                            )
                        }
                    }
                }
                val textStart = imageStart + artworkSize + 24
                val textTop = y + (rowHeight - name.size.height - subtitle.size.height - 8) / 2f
                textAt(name, textStart, textTop)
                textAt(subtitle, textStart, textTop + name.size.height + 8)
                y += rowHeight + gap
            }
            y += inset
        }
        footerText?.let { textAt(it, padding, y) }
    }
    return bitmap
}
