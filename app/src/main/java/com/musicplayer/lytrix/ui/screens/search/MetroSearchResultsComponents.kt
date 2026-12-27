package com.musicplayer.lytrix.ui.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.musicplayer.lytrix.ui.LytrixEqualizerWaves
import com.musicplayer.lytrix.ui.LytrixExplicitBadge
import com.musicplayer.lytrix.ui.shimmer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Seeded M3 Expressive scalloped artist shapes matching Metrolist `artistArtworkShape(seed)`
 * (Cookie4/6/7/9/12, Clover, Sunny, Puffy variants) without extra dependencies.
 */
fun metroArtistArtworkShape(seed: String): Shape {
    val hash = seed.hashCode() and Int.MAX_VALUE
    val presets = arrayOf(
        4 to 0.14f,   // Cookie4 / Clover4
        6 to 0.10f,   // Cookie6
        7 to 0.08f,   // Cookie7
        8 to 0.09f,   // Clover8
        9 to 0.07f,   // Cookie9
        12 to 0.055f, // Cookie12 / Sunny
    )
    val (lobes, depth) = presets[hash % presets.size]
    val rotationOffset = ((hash / presets.size) % 8) * (PI / 16.0)
    return object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            val path = Path()
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = min(cx, cy)
            val baseR = maxR * (1f - depth)
            val amp = maxR * depth
            val steps = 96
            for (i in 0..steps) {
                val theta = (2.0 * PI * i) / steps
                val r = baseR + amp * cos(lobes * theta + rotationOffset).toFloat()
                val x = cx + r * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            return Outline.Generic(path)
        }
    }
}

/**
 * 1:1 port of Metrolist `shared/.../ui/screens/SearchContent.kt` visual language,
 * shared cleanly across YouTube Music, Spotify, and JioSaavn while preserving Lytrix shimmer.
 */
fun metroSearchGroupShape(index: Int, count: Int): Shape = RoundedCornerShape(12.dp)

@Composable
fun MetroSearchSectionHeader(
    title: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(
                if (onClick != null) Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
                else Modifier
            )
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MetroSearchSummaryShimmer(
    sectioned: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (sectioned) 20.dp else 8.dp),
    ) {
        if (!sectioned) {
            repeat(10) { MetroSearchResultPlaceholderRow() }
            return@Column
        }
        repeat(3) { sectionIndex ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                        .width(if (sectionIndex == 0) 150.dp else 108.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmer(),
                )
                if (sectionIndex == 0) {
                    // Top result hero placeholder
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)).shimmer())
                                Spacer(Modifier.width(16.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.fillMaxWidth(0.75f).height(20.dp).clip(RoundedCornerShape(6.dp)).shimmer())
                                    Box(Modifier.fillMaxWidth(0.55f).height(14.dp).clip(RoundedCornerShape(6.dp)).shimmer())
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(100.dp)).shimmer())
                                Box(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(100.dp)).shimmer())
                            }
                        }
                    }
                } else {
                    repeat(4) { MetroSearchResultPlaceholderRow() }
                }
            }
        }
    }
}

@Composable
private fun MetroSearchResultPlaceholderRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .shimmer(),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(Modifier.fillMaxWidth(0.76f).height(14.dp).clip(RoundedCornerShape(6.dp)).shimmer())
            Box(Modifier.fillMaxWidth(0.48f).height(12.dp).clip(RoundedCornerShape(6.dp)).shimmer())
        }
        Box(Modifier.size(width = 4.dp, height = 24.dp).clip(CircleShape).shimmer())
    }
}

data class MetroSearchRowData(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val isCircle: Boolean = false,
    val isVideo: Boolean = false,
    val explicit: Boolean = false,
    val isCurrent: Boolean = false,
    val isPlaying: Boolean = false,
)

/**
 * Clean borderless Metrolist `YTListItem` row used across All tab sections & every filtered tab.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetroSearchListItemRow(
    item: MetroSearchRowData,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = onMoreClick,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val thumbModifier = if (item.isVideo) {
            Modifier.width(96.dp).aspectRatio(16f / 9f)
        } else {
            Modifier.size(56.dp)
        }
        val thumbShape = when {
            item.isCircle -> metroArtistArtworkShape(item.id.ifBlank { item.title })
            else -> RoundedCornerShape(12.dp)
        }
        Box(
            modifier = thumbModifier
                .clip(thumbShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (item.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (item.isCurrent) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    LytrixEqualizerWaves(
                        isPlaying = item.isPlaying,
                        barColor = Color.White,
                        maxHeight = 16.dp,
                        barWidth = 3.dp,
                        spacing = 2.dp,
                    )
                }
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = if (item.isVideo) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                color = if (item.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            if (item.subtitle.isNotBlank() || item.explicit) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.explicit) {
                        LytrixExplicitBadge(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (onMoreClick != null) {
            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * 1:1 port of Metrolist `TopResultCard` (`surfaceBright` + blurred artwork background +
 * Artist variant with related rows inside divider, OR Song/Album/Playlist variant with Play & Save pills).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetroSearchTopResultCard(
    title: String,
    subtitle: String,
    badgeText: String,
    thumbnailUrl: String,
    isCircle: Boolean = false,
    isVideo: Boolean = false,
    explicit: Boolean = false,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    primaryLabel: String = "Play",
    secondaryLabel: String? = "Save",
    accentColor: Color = MaterialTheme.colorScheme.primary,
    relatedItems: List<MetroSearchRowData> = emptyList(),
    onRelatedItemClick: ((MetroSearchRowData) -> Unit)? = null,
    onRelatedItemMoreClick: ((MetroSearchRowData) -> Unit)? = null,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: (() -> Unit)? = null,
    onCardClick: () -> Unit = onPrimaryClick,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cardBg = MaterialTheme.colorScheme.surfaceContainerHigh
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Blurred artwork background (Metrolist TopResultCard exact layers)
            if (thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .blur(40.dp)
                        .graphicsLayer { alpha = 0.36f },
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(cardBg.copy(alpha = 0.66f)),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            ) {
                if (isCircle) {
                    // Artist top result card + related items separated by HorizontalDivider
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = onCardClick, onLongClick = onLongClick)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(metroArtistArtworkShape(title))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (thumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = thumbnailUrl,
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitle.ifBlank { badgeText },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (onMoreClick != null) {
                            IconButton(onClick = onMoreClick) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More options")
                            }
                        }
                    }
                    if (relatedItems.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            relatedItems.forEach { rel ->
                                MetroSearchListItemRow(
                                    item = rel,
                                    onClick = { onRelatedItemClick?.invoke(rel) },
                                    onMoreClick = onRelatedItemMoreClick?.let { cb -> { cb(rel) } },
                                    modifier = Modifier.padding(horizontal = 0.dp),
                                )
                            }
                        }
                    }
                } else {
                    // Song / Album / Playlist / Video top result card + 2 pill action buttons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = onCardClick, onLongClick = onLongClick)
                            .padding(horizontal = 8.dp, vertical = 14.dp),
                    ) {
                        val thumbModifier = if (isVideo) {
                            Modifier.width(116.dp).aspectRatio(16f / 9f)
                        } else {
                            Modifier.size(80.dp)
                        }
                        Box(
                            modifier = thumbModifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (thumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = thumbnailUrl,
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LytrixEqualizerWaves(
                                        isPlaying = isPlaying,
                                        barColor = Color.White,
                                        maxHeight = 20.dp,
                                        barWidth = 3.dp,
                                        spacing = 2.5.dp,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (explicit) {
                                    LytrixExplicitBadge(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = listOfNotNull(
                                        badgeText.takeIf { it.isNotBlank() && !subtitle.startsWith(it, ignoreCase = true) },
                                        subtitle.takeIf { it.isNotBlank() },
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (onMoreClick != null) {
                            IconButton(onClick = onMoreClick) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More options")
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Surface(
                            onClick = onPrimaryClick,
                            modifier = Modifier.height(36.dp).weight(1f),
                            shape = RoundedCornerShape(100.dp),
                            color = accentColor,
                            contentColor = if (accentColor == Color(0xFF1DB954)) Color.Black else MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(primaryLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (secondaryLabel != null && onSecondaryClick != null) {
                            Surface(
                                onClick = onSecondaryClick,
                                modifier = Modifier.height(36.dp).weight(1f),
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(secondaryLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class MetroSearchVideoItemData(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val explicit: Boolean = false,
    val isCurrent: Boolean = false,
    val isPlaying: Boolean = false,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetroSearchVideoRow(
    item: MetroSearchVideoItemData,
    shape: Shape = RoundedCornerShape(12.dp),
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    MetroSearchListItemRow(
        item = MetroSearchRowData(
            id = item.id,
            title = item.title,
            subtitle = item.subtitle,
            thumbnailUrl = item.thumbnailUrl,
            isVideo = true,
            explicit = item.explicit,
            isCurrent = item.isCurrent,
            isPlaying = item.isPlaying,
        ),
        onClick = onClick,
        onMoreClick = onMoreClick,
        onLongClick = onLongClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetroSearchVideoCarousel(
    items: List<MetroSearchVideoItemData>,
    onItemClick: (MetroSearchVideoItemData) -> Unit,
    onItemLongClick: (MetroSearchVideoItemData) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { "vid_${it.id}" }) { item ->
            Column(
                modifier = Modifier
                    .width(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) },
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (item.isCurrent) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            LytrixEqualizerWaves(
                                isPlaying = item.isPlaying,
                                barColor = Color.White,
                                maxHeight = 20.dp,
                                barWidth = 3.dp,
                                spacing = 2.5.dp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.explicit) {
                        LytrixExplicitBadge(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
