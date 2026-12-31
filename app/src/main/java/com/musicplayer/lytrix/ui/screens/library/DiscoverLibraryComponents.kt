package com.musicplayer.lytrix.ui.screens.library

import com.musicplayer.lytrix.ui.component.holidaySnowLedge

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.playback.DownloadFileHelper
import com.musicplayer.lytrix.ui.LytrixEqualizerWaves
import com.musicplayer.lytrix.ui.component.FrostedIceMath
import com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay
import com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActive
import com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActiveFor
import com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme
import compose.icons.TablerIcons
import compose.icons.tablericons.BrandSpotify

private val SpotifyGreen = Color(0xFF1DB954)

enum class DiscoverLibraryFilter(val label: String) {
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    SHOWS("Podcasts"),
    SONGS("Songs"),
}

enum class DiscoverLibrarySort(val label: String) {
    RECENT("Date added"),
    RECENTLY_PLAYED("Recently played"),
    NAME("Name"),
    COUNT("Song count"),
    ARTIST("Artist");

    fun isAvailableFor(filter: DiscoverLibraryFilter?): Boolean = when (this) {
        RECENT -> true
        RECENTLY_PLAYED -> filter == null || filter == DiscoverLibraryFilter.PLAYLISTS || filter == DiscoverLibraryFilter.ALBUMS
        NAME -> true
        COUNT -> filter == null || filter == DiscoverLibraryFilter.PLAYLISTS || filter == DiscoverLibraryFilter.ALBUMS
        ARTIST -> filter == DiscoverLibraryFilter.SONGS
    }
}

data class DiscoverCollectionEntry(
    val name: String,
    val coverUrl: String,
    val count: Int,
    val source: String,
    val addedTimeMs: Long,
    val isAlbum: Boolean,
    val isPinned: Boolean = false,
    val lastPlayedTimeMs: Long = 0L,
)

/**
 * Pure filtering & sorting rules for the Meld/Metrolist-style Discover Library (unit-tested).
 */
object DiscoverLibraryMath {

    fun shouldShowAutoCollections(
        filter: DiscoverLibraryFilter?,
        spotifyOnly: Boolean,
    ): Boolean = !spotifyOnly && (filter == null || filter == DiscoverLibraryFilter.PLAYLISTS)

    fun shouldShowSpotifyLikedCard(
        isSpotifyAvailable: Boolean,
        filter: DiscoverLibraryFilter?,
        spotifyOnly: Boolean,
    ): Boolean {
        if (!isSpotifyAvailable) return false
        return filter == null ||
            filter == DiscoverLibraryFilter.PLAYLISTS ||
            (spotifyOnly && filter == DiscoverLibraryFilter.SONGS)
    }

    fun filterAndSortCollections(
        items: List<DiscoverCollectionEntry>,
        query: String,
        spotifyOnly: Boolean,
        sort: DiscoverLibrarySort,
        ascending: Boolean,
    ): List<DiscoverCollectionEntry> {
        val term = query.trim()
        val filtered = items.filter { entry ->
            val matchesSource = !spotifyOnly || entry.source.equals("Spotify", ignoreCase = true)
            val matchesQuery = term.isEmpty() ||
                entry.name.contains(term, ignoreCase = true) ||
                entry.source.contains(term, ignoreCase = true)
            matchesSource && matchesQuery
        }
        val effectiveSort = if (sort == DiscoverLibrarySort.ARTIST) DiscoverLibrarySort.NAME else sort
        val comparator = when (effectiveSort) {
            DiscoverLibrarySort.NAME -> compareByDescending<DiscoverCollectionEntry> { it.isPinned }
                .thenComparing { a, b ->
                    val cmp = a.name.lowercase().compareTo(b.name.lowercase())
                    if (ascending) cmp else -cmp
                }
            DiscoverLibrarySort.COUNT -> compareByDescending<DiscoverCollectionEntry> { it.isPinned }
                .thenComparing { a, b ->
                    val cmp = a.count.compareTo(b.count)
                    if (ascending) cmp else -cmp
                }
            DiscoverLibrarySort.RECENTLY_PLAYED -> compareByDescending<DiscoverCollectionEntry> { it.isPinned }
                .thenComparing { a, b ->
                    val primary = a.lastPlayedTimeMs.compareTo(b.lastPlayedTimeMs)
                    val cmp = if (primary != 0) primary else a.addedTimeMs.compareTo(b.addedTimeMs)
                    if (ascending) cmp else -cmp
                }
            else -> compareByDescending<DiscoverCollectionEntry> { it.isPinned }
                .thenComparing { a, b ->
                    val cmp = a.addedTimeMs.compareTo(b.addedTimeMs)
                    if (ascending) cmp else -cmp
                }
        }
        return filtered.sortedWith(comparator)
    }

    fun filterAndSortSongs(
        likedSongs: List<JioSaavnSong>,
        downloadedSongs: List<JioSaavnSong>,
        spotifyLikedSongs: List<JioSaavnSong>,
        sourceFilter: String,
        spotifyOnly: Boolean,
        query: String,
        sort: DiscoverLibrarySort,
        ascending: Boolean,
    ): List<JioSaavnSong> {
        val allCombined = (likedSongs + downloadedSongs + spotifyLikedSongs)
            .distinctBy { it.name.trim().lowercase() }
        val base = when {
            spotifyOnly -> spotifyLikedSongs
            sourceFilter == "Liked" -> likedSongs.reversed()
            sourceFilter == "Downloaded" -> downloadedSongs.reversed()
            sourceFilter == "JioSaavn" -> allCombined.filter { it.imageUrl.contains("saavn", ignoreCase = true) }.reversed()
            sourceFilter == "YT Music" -> allCombined.filter {
                !it.imageUrl.contains("saavn", ignoreCase = true) && !it.id.startsWith("spotify_")
            }.reversed()
            sourceFilter == "Spotify" -> spotifyLikedSongs
            else -> allCombined.reversed()
        }
        val term = query.trim()
        val searched = if (term.isEmpty()) {
            base
        } else {
            base.filter {
                it.name.contains(term, ignoreCase = true) || it.artist.contains(term, ignoreCase = true)
            }
        }
        return when (sort) {
            DiscoverLibrarySort.NAME -> {
                val sorted = searched.sortedBy { it.name.lowercase() }
                if (ascending) sorted else sorted.reversed()
            }
            DiscoverLibrarySort.ARTIST -> {
                val sorted = searched.sortedBy { it.artist.lowercase() }
                if (ascending) sorted else sorted.reversed()
            }
            else -> if (ascending) searched.reversed() else searched
        }
    }
}

/**
 * Pixel-faithful Meld / Metrolist Library Header:
 * - Row 1: Clean borderless text tabs (`Playlists`, `Artists`, `Albums`, `Shows`, `Songs`)
 *   with a tonal highlight only on the active tab, plus optional leading Spotify filter pill.
 * - Row 2: M3 Split Sort Button (`Date added | v`) + circular Search button on the left;
 *   2-icon List/Grid toggle (`[ = ] [ ## ]`, active rounded-square tonal pill) on the right.
 * - Row 3: Animated expandable search bar.
 */
@Composable
fun DiscoverLibraryHeader(
    selectedFilter: DiscoverLibraryFilter?,
    isSpotifyAvailable: Boolean,
    spotifyOnly: Boolean,
    sort: DiscoverLibrarySort,
    ascending: Boolean,
    isGridView: Boolean,
    isSearchOpen: Boolean,
    searchQuery: String,
    accentColor: Color,
    onFilterChange: (DiscoverLibraryFilter?) -> Unit,
    onToggleSpotifyOnly: () -> Unit,
    onSortChange: (DiscoverLibrarySort) -> Unit,
    onToggleAscending: () -> Unit,
    onGridViewChange: (Boolean) -> Unit,
    onSearchToggle: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val isWinterFrostTabs = rememberIsWinterFrostActiveFor(FrostedIceMath.FrostTarget.TABS_NAV)
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Row 1: Borderless Meld/Metrolist Text Tabs + clean optional Spotify filter
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSpotifyAvailable) {
                item(key = "chip_spotify_only") {
                    val chipShape = RoundedCornerShape(18.dp)
                    Box(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(
                                if (spotifyOnly) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            )
                            .clickable(onClick = onToggleSpotifyOnly),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_spotify),
                                contentDescription = null,
                                tint = if (spotifyOnly) SpotifyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Spotify",
                                fontSize = 14.sp,
                                fontWeight = if (spotifyOnly) FontWeight.Bold else FontWeight.Medium,
                                color = if (spotifyOnly) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            items(DiscoverLibraryFilter.entries, key = { it.name }) { filter ->
                val isSelected = selectedFilter == filter
                val chipShape = RoundedCornerShape(18.dp)
                Box(
                    modifier = Modifier
                        .then(
                            if (isSelected) {
                                Modifier.holidaySnowLedge(
                                    id = "online_lib_chip_${filter.name}",
                                    cornerRadius = 18.dp,
                                    open = true,
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(chipShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        )
                        .clickable {
                            // Tapping an active chip unselects it -> unified "All" view (exact Meld behavior)
                            onFilterChange(if (isSelected) null else filter)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    FrostedIceSkatersOverlay(
                        modifier = Modifier.matchParentSize(),
                        cornerRadius = 18.dp,
                        isLightSurface = !isDark,
                        compact = true,
                        skaterCount = 0,
                        enabled = isSelected && isWinterFrostTabs,
                    )
                    Text(
                        text = filter.label,
                        color = when {
                            isSelected && isWinterFrostTabs && isDark -> Color.White
                            isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
                        },
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Row 2: Exact Meld Control Bar ([ Date added | v ] [ Search ] ... [ List ] [ Grid ])
        // Hidden on Podcasts (SHOWS) where Search moves inline next to the Shows sub-tabs to avoid an empty stranded row.
        if (selectedFilter != DiscoverLibraryFilter.SHOWS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = { sortMenuExpanded = true },
                                shape = RoundedCornerShape(
                                    topStart = 20.dp,
                                    bottomStart = 20.dp,
                                    topEnd = 4.dp,
                                    bottomEnd = 4.dp,
                                ),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.height(40.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = sort.label,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Surface(
                                onClick = onToggleAscending,
                                shape = RoundedCornerShape(
                                    topStart = 4.dp,
                                    bottomStart = 4.dp,
                                    topEnd = 20.dp,
                                    bottomEnd = 20.dp,
                                ),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .height(40.dp)
                                    .width(42.dp),
                            ) {
                                val arrowRot by animateFloatAsState(
                                    targetValue = if (ascending) 180f else 0f,
                                    label = "sortDirectionRotation",
                                )
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (ascending) "Ascending" else "Descending",
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = arrowRot },
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            DiscoverLibrarySort.entries
                                .filter { it.isAvailableFor(selectedFilter) }
                                .forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                fontWeight = if (option == sort) FontWeight.Bold else FontWeight.Normal,
                                                color = if (option == sort) accentColor else MaterialTheme.colorScheme.onSurface,
                                            )
                                        },
                                        onClick = {
                                            onSortChange(option)
                                            sortMenuExpanded = false
                                        },
                                    )
                                }
                        }
                    }

                    // Circular Search Toggle
                    FilledTonalIconButton(
                        onClick = onSearchToggle,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isSearchOpen) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = if (isSearchOpen) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search library",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Right: Exact Meld 2-button List / Grid View Switcher
                if (selectedFilter != DiscoverLibraryFilter.SONGS) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = { onGridViewChange(false) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (!isGridView) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            contentColor = if (!isGridView) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                    contentDescription = "List view",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = { onGridViewChange(true) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isGridView) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            contentColor = if (isGridView) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = "Grid view",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Row 3: Animated Expandable Search Bar
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(46.dp)
                    .holidaySnowLedge(
                        id = "online_lib_search_bar",
                        cornerRadius = 23.dp,
                        open = isSearchOpen,
                    )
                    .clip(RoundedCornerShape(23.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.CenterStart,
            ) {
                FrostedIceSkatersOverlay(
                    cornerRadius = 23.dp,
                    isLightSurface = !isDark,
                    compact = true,
                    enabled = rememberIsWinterFrostActive(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    IconButton(
                        onClick = {
                            onSearchQueryChange("")
                            onSearchToggle()
                        },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close search",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp),
                        cursorBrush = SolidColor(accentColor),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                val hintTarget = selectedFilter?.label?.lowercase() ?: "library"
                                Text(
                                    text = "Search in $hintTarget...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.5.sp,
                                )
                            }
                            inner()
                        },
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Clear,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Meld/Metrolist Auto Playlist Card using real geometric artwork drawables (`coverRes`).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiscoverAutoPlaylistCard(
    title: String,
    subtitle: String,
    @DrawableRes coverRes: Int? = null,
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    fallbackGradient: List<Color> = DefaultAutoTileGradient,
    badge: String? = null,
    isGridView: Boolean,
    onClick: () -> Unit,
    onCopyToPlaylistClick: (() -> Unit)? = null,
    artworkModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    @Composable
    fun CardMenu() {
        if (menuExpanded && onCopyToPlaylistClick != null) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Copy to playlist") },
                    onClick = {
                        menuExpanded = false
                        onCopyToPlaylistClick()
                    },
                )
            }
        }
    }

    if (isGridView) {
        Box(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onCopyToPlaylistClick?.let { { menuExpanded = true } },
                    )
                    .padding(bottom = 2.dp),
            ) {
                Box(
                    modifier = artworkModifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(fallbackGradient)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (coverRes != null) {
                        Image(
                            painter = painterResource(id = coverRes),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = fallbackIcon,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    if (!badge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.68f),
                            contentColor = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                        ) {
                            Text(
                                text = badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CardMenu()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onCopyToPlaylistClick?.let { { menuExpanded = true } },
                    )
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = artworkModifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(fallbackGradient)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (coverRes != null) {
                        Image(
                            painter = painterResource(id = coverRes),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = fallbackIcon,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!badge.isNullOrBlank()) {
                    DiscoverSourceBadge(
                        text = badge,
                        isSpotify = badge.equals("Spotify", ignoreCase = true),
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
            }
            CardMenu()
        }
    }
}

/**
 * Clean Meld/Metrolist Playlist & Album Card:
 * - 3-column Grid mode: pure clean rounded artwork (long-press opens actions menu, zero overlay clutter!)
 * - List mode: 54dp rounded artwork + title/subtitle + subtle source pill + trailing 3-dot menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiscoverCollectionCard(
    entry: DiscoverCollectionEntry,
    isGridView: Boolean,
    onClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onPinClick: (() -> Unit)? = null,
    onCopyToPlaylistClick: (() -> Unit)? = null,
    onPlayCollectionClick: (() -> Unit)? = null,
    onShuffleCollectionClick: (() -> Unit)? = null,
    onPlayNextCollectionClick: (() -> Unit)? = null,
    onAddToQueueCollectionClick: (() -> Unit)? = null,
    artworkModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val countLabel = when {
        entry.count < 0 -> if (entry.isAlbum) "Album" else entry.source
        entry.count == 1 -> "1 song"
        else -> "${entry.count} songs"
    }
    val subtitle = when {
        entry.count >= 0 && entry.source.equals("Spotify", ignoreCase = true) -> "$countLabel • Spotify"
        entry.count >= 0 && entry.source.equals("JioSaavn", ignoreCase = true) -> "$countLabel • JioSaavn"
        entry.count >= 0 -> "$countLabel • ${if (entry.isAlbum) "Album" else entry.source}"
        else -> if (entry.isAlbum) "Album" else entry.source
    }

    @Composable
    fun ActionDropdown() {
        if (!menuExpanded) return
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            if (onPlayCollectionClick != null) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Play") },
                    onClick = {
                        menuExpanded = false
                        onPlayCollectionClick()
                    },
                )
            }
            if (onShuffleCollectionClick != null) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Shuffle") },
                    onClick = {
                        menuExpanded = false
                        onShuffleCollectionClick()
                    },
                )
            }
            if (onPlayNextCollectionClick != null) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Play next") },
                    onClick = {
                        menuExpanded = false
                        onPlayNextCollectionClick()
                    },
                )
            }
            if (onAddToQueueCollectionClick != null) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Add to queue") },
                    onClick = {
                        menuExpanded = false
                        onAddToQueueCollectionClick()
                    },
                )
            }
            if (onCopyToPlaylistClick != null) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Copy to playlist") },
                    onClick = {
                        menuExpanded = false
                        onCopyToPlaylistClick()
                    },
                )
            }
            if (onPinClick != null) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.PushPin, null, modifier = Modifier.size(18.dp)) },
                    text = { Text(if (entry.isPinned) "Unpin" else "Pin to top") },
                    onClick = {
                        menuExpanded = false
                        onPinClick()
                    },
                )
            }
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp)) },
                text = { Text("Rename") },
                onClick = {
                    menuExpanded = false
                    onRenameClick()
                },
            )
                DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Delete,
                        null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                },
                text = {
                    Text(
                        text = if (entry.source.equals("Spotify", ignoreCase = true)) "Remove from library" else "Delete",
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    menuExpanded = false
                    onDeleteClick()
                },
            )
        }
    }

    if (isGridView) {
        Box(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = { menuExpanded = true },
                    )
                    .padding(bottom = 2.dp),
            ) {
                Box(
                    modifier = artworkModifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    val usableCover = entry.coverUrl.takeUnless {
                        it.isBlank() || it.contains("images.unsplash.com/photo-1470225620780", ignoreCase = true)
                    }
                    Icon(
                        imageVector = if (entry.isAlbum) Icons.Rounded.Album else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(30.dp),
                    )
                    if (usableCover != null) {
                        val context = LocalContext.current
                        val gridImgReq = remember(usableCover) {
                            ImageRequest.Builder(context)
                                .data(usableCover)
                                .size(360)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = gridImgReq,
                            contentDescription = entry.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (entry.source.equals("Spotify", ignoreCase = true)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.65f),
                            contentColor = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                        ) {
                            Text(
                                text = "Spotify",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (entry.isPinned) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(11.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = entry.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ActionDropdown()
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true },
                )
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = artworkModifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                val usableListCover = entry.coverUrl.takeUnless {
                    it.isBlank() || it.contains("images.unsplash.com/photo-1470225620780", ignoreCase = true)
                }
                Icon(
                    imageVector = if (entry.isAlbum) Icons.Rounded.Album else Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp),
                )
                if (usableListCover != null) {
                    val context = LocalContext.current
                    val listImgReq = remember(usableListCover) {
                        ImageRequest.Builder(context)
                            .data(usableListCover)
                            .size(360)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = listImgReq,
                        contentDescription = entry.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 5.dp)
                                .size(13.dp),
                        )
                    }
                    Text(
                        text = entry.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (entry.source.equals("Spotify", ignoreCase = true)) {
                DiscoverSourceBadge(
                    text = "Spotify",
                    isSpotify = true,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                ActionDropdown()
            }
        }
    }
}

/**
 * Meld/Metrolist Artist Card with circular avatar in both 3-column Grid and List layouts.
 */
@Composable
fun DiscoverArtistCard(
    name: String,
    subtitle: String,
    thumbnailUrl: String,
    isGridView: Boolean,
    onClick: () -> Unit,
    isSpotify: Boolean = false,
    artworkModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    if (isGridView) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(0.9f).aspectRatio(1f),
            ) {
                Box(
                    modifier = artworkModifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(32.dp),
                    )
                    val gridArtCtx = LocalContext.current
                    val gridArtReq = remember(thumbnailUrl) {
                        ImageRequest.Builder(gridArtCtx).data(thumbnailUrl).size(320).crossfade(false).build()
                    }
                    AsyncImage(
                        model = gridArtReq,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (isSpotify) {
                    Surface(
                        shape = CircleShape,
                        color = SpotifyGreen,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(22.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = TablerIcons.BrandSpotify,
                                contentDescription = "Spotify Artist",
                                tint = Color.Black,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = if (isSpotify) SpotifyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(54.dp)) {
                Box(
                    modifier = artworkModifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(26.dp),
                    )
                    val listArtCtx = LocalContext.current
                    val listArtReq = remember(thumbnailUrl) {
                        ImageRequest.Builder(listArtCtx).data(thumbnailUrl).size(320).crossfade(false).build()
                    }
                    AsyncImage(
                        model = listArtReq,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (isSpotify) {
                    Surface(
                        shape = CircleShape,
                        color = SpotifyGreen,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = TablerIcons.BrandSpotify,
                                contentDescription = "Spotify Artist",
                                tint = Color.Black,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isSpotify) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = SpotifyGreen.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "Spotify",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SpotifyGreen,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Clean M3 themed Songs filter strip + Play All / Shuffle bar.
 */
@Composable
fun DiscoverSongsFilterAndActions(
    songFilter: String,
    isSpotifyAvailable: Boolean,
    spotifyOnly: Boolean,
    songCount: Int,
    onSelectFilter: (String) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onCopyAllToPlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val filters = remember(isSpotifyAvailable, spotifyOnly) {
        when {
            spotifyOnly -> listOf("Spotify")
            isSpotifyAvailable -> listOf("All Songs", "Liked", "Downloaded", "JioSaavn", "YT Music", "Spotify")
            else -> listOf("All Songs", "Liked", "Downloaded", "JioSaavn", "YT Music")
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (filters.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(filters, key = { it }) { filter ->
                    val selected = songFilter == filter
                    val isSpotify = filter == "Spotify"
                    Surface(
                        onClick = { onSelectFilter(filter) },
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            selected && isSpotify -> SpotifyGreen
                            selected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isSpotify) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_spotify),
                                    contentDescription = null,
                                    tint = if (selected) Color.White else SpotifyGreen,
                                    modifier = Modifier
                                        .padding(end = 5.dp)
                                        .size(13.dp),
                                )
                            }
                            Text(
                                text = filter,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    selected && isSpotify -> Color.White
                                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = if (spotifyOnly) "Spotify Liked Songs" else songFilter,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = if (songCount == 1) "1 song" else "$songCount songs",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onCopyAllToPlaylist != null && songCount > 0) {
                    FilledTonalIconButton(
                        onClick = onCopyAllToPlaylist,
                        modifier = Modifier.size(34.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Copy to playlist", modifier = Modifier.size(18.dp))
                    }
                }
                FilledTonalIconButton(
                    onClick = onShuffleAll,
                    enabled = songCount > 0,
                    modifier = Modifier.size(34.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", modifier = Modifier.size(18.dp))
                }
                FilledTonalIconButton(
                    onClick = onPlayAll,
                    enabled = songCount > 0,
                    modifier = Modifier.size(34.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play all", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/**
 * Clean M3 Expressive / Meld grouped song row (no outer borders; outer corners 16.dp, inner 4.dp, CircleShape pill when active).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiscoverGroupedSongRow(
    index: Int,
    count: Int,
    title: String,
    artist: String,
    artworkData: Any,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isSpotifySource: Boolean = false,
    isDownloadedLocally: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val topRadius = if (index == 0) 16.dp else 4.dp
    val bottomRadius = if (index == count - 1) 16.dp else 4.dp
    val containerColor by animateColorAsState(
        targetValue = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = tween(220),
        label = "discoverSongBg",
    )
    val titleColor by animateColorAsState(
        targetValue = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(220),
        label = "discoverSongTitle",
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "discoverSongSub",
    )
    val rotationTransition = rememberInfiniteTransition(label = "discoverSongSpin")
    val spinningAngle by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "discoverSongAngle",
    )
    val rowShape = if (isCurrent) {
        CircleShape
    } else {
        RoundedCornerShape(
            topStart = topRadius,
            topEnd = topRadius,
            bottomStart = bottomRadius,
            bottomEnd = bottomRadius,
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = rowShape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(rowShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onMoreClick ?: onClick,
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .graphicsLayer { rotationZ = if (isPlaying) spinningAngle else 0f }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = artworkData,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (isPlaying) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            LytrixEqualizerWaves(
                                isPlaying = true,
                                barColor = Color.White,
                                maxHeight = 14.dp,
                                barWidth = 2.5.dp,
                                spacing = 2.dp,
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp),
                    )
                    AsyncImage(
                        model = artworkData,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSpotifySource) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_spotify),
                            contentDescription = "Spotify",
                            tint = SpotifyGreen,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(12.dp),
                        )
                    }
                    Text(
                        text = artist,
                        fontSize = 12.5.sp,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isDownloadedLocally) {
                Icon(
                    imageVector = Icons.Rounded.DownloadDone,
                    contentDescription = "Downloaded",
                    tint = Color(0xFF00E676),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(18.dp),
                )
            }
            if (onMoreClick != null) {
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More",
                        tint = subtitleColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DiscoverGroupedOnlineSongRow(
    index: Int,
    count: Int,
    song: JioSaavnSong,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coverData = remember(song.id, song.name, song.imageUrl) {
        DownloadFileHelper.resolveCoverFile(context, song.id, song.name) ?: song.imageUrl
    }
    var isDownloadedLocally by remember(song.id) { mutableStateOf(false) }
    LaunchedEffect(song.id) {
        isDownloadedLocally = DownloadFileHelper.isSongDownloaded(context, song.id, song.name)
    }
    val isSpotifySource = song.id.startsWith("spotify_") || song.imageUrl.contains("scdn.co", ignoreCase = true)
    DiscoverGroupedSongRow(
        index = index,
        count = count,
        title = song.name,
        artist = song.artist,
        artworkData = coverData,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        isSpotifySource = isSpotifySource,
        isDownloadedLocally = isDownloadedLocally,
        onClick = onClick,
        onMoreClick = onMoreClick,
        modifier = modifier,
    )
}

@Composable
fun DiscoverSourceBadge(
    text: String,
    isSpotify: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (isSpotify) SpotifyGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (isSpotify) SpotifyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
        )
    }
}

val DefaultAutoTileGradient = listOf(Color(0xFF424558), Color(0xFF343646))
val AutoSpotifyLikedGradient = listOf(Color(0xFF1DB954), Color(0xFF15803D))

fun loadOrderedSongsFromPlaylistPrefs(
    prefs: android.content.SharedPreferences,
): List<JioSaavnSong> {
    return prefs.all.entries.mapNotNull { (key, json) ->
        try {
            val obj = org.json.JSONObject(json.toString())
            val orderIdx = obj.optInt("order_index", Int.MAX_VALUE)
            Triple(
                orderIdx,
                key,
                JioSaavnSong(
                    id = obj.optString("id", key),
                    name = obj.optString("name", "Unknown"),
                    artist = obj.optString("artist", "Unknown Artist"),
                    imageUrl = obj.optString("imageUrl", ""),
                    downloadUrl = obj.optString("downloadUrl", ""),
                ),
            )
        } catch (_: Exception) {
            null
        }
    }.sortedWith(compareBy<Triple<Int, String, JioSaavnSong>> { it.first }.thenBy { it.second })
        .map { it.third }
}

@Composable
fun CopyTracksToPlaylistDialog(
    tracks: List<JioSaavnSong>,
    customPlaylistNames: List<String>,
    onCopyToExisting: (String) -> Unit,
    onCreateAndCopy: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newPlaylistName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Copy ${tracks.size} tracks to playlist",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (customPlaylistNames.isNotEmpty()) {
                    Text(
                        text = "Choose a custom playlist:",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        customPlaylistNames.take(6).forEach { targetName ->
                            Surface(
                                onClick = { onCopyToExisting(targetName) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = targetName,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Or create new custom playlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = newPlaylistName.trim().isNotEmpty(),
                onClick = { onCreateAndCopy(newPlaylistName.trim()) },
            ) { Text("Create & Copy", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

data class DiscoverArtistSummary(
    val id: String,
    val title: String,
    val thumbnail: String,
    val isSpotify: Boolean = false,
    val isYouTube: Boolean = !isSpotify,
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DiscoverLibraryMusicGrid(
    selectedFilter: DiscoverLibraryFilter?,
    isGridView: Boolean,
    isSpotifyAvailable: Boolean,
    effectiveSpotifyOnly: Boolean,
    searchQuery: String,
    sort: DiscoverLibrarySort,
    sortAscending: Boolean,
    songFilter: String,
    artistFilter: String,
    playlistEntries: List<DiscoverCollectionEntry>,
    albumEntries: List<DiscoverCollectionEntry>,
    subscribedArtists: List<DiscoverArtistSummary>,
    spotifyFollowedArtists: List<DiscoverArtistSummary> = emptyList(),
    likedSongs: List<JioSaavnSong>,
    downloadedSongs: List<JioSaavnSong>,
    spotifyLikedSongs: List<JioSaavnSong>,
    top100Count: Int = 0,
    cachedSongsCount: Int = 0,
    topContentPadding: Dp = 0.dp,
    bottomListPadding: Dp,
    nestedScrollConnection: NestedScrollConnection,
    onOpenAutoSongs: (String) -> Unit,
    onOpenSpecialAutoView: (String) -> Unit = {},
    onCopySpotifyLikedToPlaylist: () -> Unit = {},
    onOpenCollection: (name: String, type: String) -> Unit,
    onRenameCollection: (name: String, type: String) -> Unit,
    onDeleteCollection: (name: String, type: String) -> Unit,
    onPinPlaylist: (name: String) -> Unit,
    onCopyPlaylistTracks: (name: String, type: String, source: String) -> Unit,
    onSpotifyCollectionAction: ((name: String, isAlbum: Boolean, action: String) -> Unit)? = null,
    onSelectSongFilter: (String) -> Unit,
    onPlaySongs: (JioSaavnSong, List<JioSaavnSong>) -> Unit,
    onCopySongsToPlaylist: (List<JioSaavnSong>) -> Unit,
    onSelectArtistFilter: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    songRowContent: @Composable (index: Int, totalCount: Int, song: JioSaavnSong, queue: List<JioSaavnSong>) -> Unit,
    emptyStateContent: @Composable (String) -> Unit,
) {
    val effectiveGrid = isGridView && selectedFilter != DiscoverLibraryFilter.SONGS
    val retainedScrollState = rememberLazyGridState()
    val artworkBounds = remember {
        BoundsTransform { _, _ ->
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        }
    }

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = effectiveGrid,
            transitionSpec = {
                fadeIn(tween(durationMillis = 190)) togetherWith fadeOut(tween(durationMillis = 130))
            },
            label = "discoverLibraryLayoutTransition",
        ) { gridMode ->
            val sharedArtwork: @Composable (String) -> Modifier = { key ->
                Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = key),
                    animatedVisibilityScope = this@AnimatedContent,
                    boundsTransform = artworkBounds,
                )
            }
            val gridScrollState = if (gridMode == effectiveGrid) {
                retainedScrollState
            } else {
                remember(gridMode, retainedScrollState) {
                    LazyGridState(
                        retainedScrollState.firstVisibleItemIndex,
                        retainedScrollState.firstVisibleItemScrollOffset,
                    )
                }
            }
            key(gridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (gridMode) 3 else 1),
                    state = gridScrollState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = topContentPadding + 4.dp,
                        bottom = bottomListPadding + 72.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(
                        when {
                            gridMode -> 14.dp
                            selectedFilter == DiscoverLibraryFilter.SONGS -> 3.dp
                            else -> 4.dp
                        },
                    ),
                ) {
        when (selectedFilter) {
            null, DiscoverLibraryFilter.PLAYLISTS -> {
                val showAutos = DiscoverLibraryMath.shouldShowAutoCollections(selectedFilter, effectiveSpotifyOnly)
                val showSpotifyLiked = DiscoverLibraryMath.shouldShowSpotifyLikedCard(
                    isSpotifyAvailable,
                    selectedFilter,
                    effectiveSpotifyOnly,
                )
                val term = searchQuery.trim()
                // Online auto playlists in Discover: Liked, Downloaded, My top 100, Cached (+ Spotify Liked)
                if (showAutos && (term.isEmpty() || "liked".contains(term, ignoreCase = true))) {
                    item(key = "auto_liked") {
                        DiscoverAutoPlaylistCard(
                            title = "Liked",
                            subtitle = "Favorite songs",
                            coverRes = R.drawable.library_cover_liked,
                            isGridView = gridMode,
                            onClick = { onOpenAutoSongs("Liked") },
                            artworkModifier = sharedArtwork("art_auto_liked"),
                        )
                    }
                }
                if (showAutos && (term.isEmpty() || "downloaded".contains(term, ignoreCase = true))) {
                    item(key = "auto_downloaded") {
                        DiscoverAutoPlaylistCard(
                            title = "Downloaded",
                            subtitle = "Offline songs",
                            coverRes = R.drawable.library_cover_downloaded,
                            isGridView = gridMode,
                            onClick = { onOpenAutoSongs("Downloaded") },
                            artworkModifier = sharedArtwork("art_auto_downloaded"),
                        )
                    }
                }
                if (showAutos && (term.isEmpty() || "my top 100".contains(term, ignoreCase = true))) {
                    item(key = "auto_top100") {
                        DiscoverAutoPlaylistCard(
                            title = "My top 100",
                            subtitle = if (top100Count > 0) "$top100Count top songs" else "Your top songs",
                            coverRes = R.drawable.library_cover_top100,
                            isGridView = gridMode,
                            onClick = { onOpenSpecialAutoView("TOP_100") },
                            artworkModifier = sharedArtwork("art_auto_top100"),
                        )
                    }
                }
                if (showAutos && (term.isEmpty() || "cached".contains(term, ignoreCase = true))) {
                    item(key = "auto_cached") {
                        DiscoverAutoPlaylistCard(
                            title = "Cached",
                            subtitle = if (cachedSongsCount > 0) "$cachedSongsCount cached" else "Cached songs",
                            coverRes = R.drawable.library_cover_cached,
                            isGridView = gridMode,
                            onClick = { onOpenSpecialAutoView("CACHED_SONGS") },
                            artworkModifier = sharedArtwork("art_auto_cached"),
                        )
                    }
                }
                if (showSpotifyLiked && (term.isEmpty() || "spotify liked".contains(term, ignoreCase = true) || "liked songs".contains(term, ignoreCase = true))) {
                    item(key = "auto_spotify_liked") {
                        DiscoverAutoPlaylistCard(
                            title = "Liked Songs",
                            subtitle = "${spotifyLikedSongs.size} songs",
                            coverRes = R.drawable.library_cover_liked,
                            badge = "Spotify",
                            isGridView = gridMode,
                            onClick = { onOpenAutoSongs("Spotify") },
                            onCopyToPlaylistClick = if (spotifyLikedSongs.isNotEmpty()) onCopySpotifyLikedToPlaylist else null,
                            artworkModifier = sharedArtwork("art_auto_spotify_liked"),
                        )
                    }
                }

                items(playlistEntries, key = { "pl_${it.name}" }) { entry ->
                    val isSpotifyEntry = entry.source.equals("Spotify", ignoreCase = true)
                    DiscoverCollectionCard(
                        entry = entry,
                        isGridView = gridMode,
                        onClick = { onOpenCollection(entry.name, "Playlist") },
                        onRenameClick = { onRenameCollection(entry.name, "Playlist") },
                        onDeleteClick = { onDeleteCollection(entry.name, "Playlist") },
                        onPinClick = { onPinPlaylist(entry.name) },
                        onCopyToPlaylistClick = { onCopyPlaylistTracks(entry.name, "Playlist", entry.source) },
                        onPlayCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, false, "PLAY") }) else null,
                        onShuffleCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, false, "SHUFFLE") }) else null,
                        onPlayNextCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, false, "NEXT") }) else null,
                        onAddToQueueCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, false, "QUEUE") }) else null,
                        artworkModifier = sharedArtwork("art_pl_${entry.name}"),
                    )
                }

                if (selectedFilter == null) {
                    items(albumEntries, key = { "all_alb_${it.name}" }) { entry ->
                        val isSpotifyEntry = entry.source.equals("Spotify", ignoreCase = true)
                        DiscoverCollectionCard(
                            entry = entry,
                            isGridView = gridMode,
                            onClick = { onOpenCollection(entry.name, "Album") },
                            onRenameClick = { onRenameCollection(entry.name, "Album") },
                            onDeleteClick = { onDeleteCollection(entry.name, "Album") },
                            onCopyToPlaylistClick = { onCopyPlaylistTracks(entry.name, "Album", entry.source) },
                            onPlayCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, true, "PLAY") }) else null,
                            onShuffleCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, true, "SHUFFLE") }) else null,
                            onPlayNextCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, true, "NEXT") }) else null,
                            onAddToQueueCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, true, "QUEUE") }) else null,
                            artworkModifier = sharedArtwork("art_all_alb_${entry.name}"),
                        )
                    }
                    if (!effectiveSpotifyOnly) {
                        val matchedSubArtists = subscribedArtists.filter {
                            term.isEmpty() || it.title.contains(term, ignoreCase = true)
                        }
                        items(matchedSubArtists, key = { "all_art_${it.id}" }) { artist ->
                            DiscoverArtistCard(
                                name = artist.title,
                                subtitle = "Artist",
                                thumbnailUrl = artist.thumbnail,
                                isGridView = gridMode,
                                onClick = { onOpenArtist(artist.id) },
                                artworkModifier = sharedArtwork("art_all_art_${artist.id}"),
                            )
                        }
                    }
                    if (isSpotifyAvailable) {
                        val matchedSpotArtists = spotifyFollowedArtists.filter {
                            term.isEmpty() || it.title.contains(term, ignoreCase = true)
                        }
                        items(matchedSpotArtists, key = { "all_sp_art_${it.id}" }) { artist ->
                            DiscoverArtistCard(
                                name = artist.title,
                                subtitle = "Spotify Artist",
                                thumbnailUrl = artist.thumbnail,
                                isGridView = gridMode,
                                isSpotify = true,
                                onClick = { onOpenArtist(artist.title) },
                                artworkModifier = sharedArtwork("art_all_sp_art_${artist.id}"),
                            )
                        }
                    }
                }

                if (playlistEntries.isEmpty() && (!showAutos && !showSpotifyLiked) && (selectedFilter != null || albumEntries.isEmpty())) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        emptyStateContent(if (effectiveSpotifyOnly) "No Spotify playlists synced yet" else "No playlists found")
                    }
                }
            }

            DiscoverLibraryFilter.SONGS -> {
                val sortedSongs = DiscoverLibraryMath.filterAndSortSongs(
                    likedSongs = likedSongs,
                    downloadedSongs = downloadedSongs,
                    spotifyLikedSongs = spotifyLikedSongs,
                    sourceFilter = songFilter,
                    spotifyOnly = effectiveSpotifyOnly,
                    query = searchQuery,
                    sort = sort,
                    ascending = sortAscending,
                )
                item(
                    key = "songs_filter_actions",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    DiscoverSongsFilterAndActions(
                        songFilter = songFilter,
                        isSpotifyAvailable = isSpotifyAvailable,
                        spotifyOnly = effectiveSpotifyOnly,
                        songCount = sortedSongs.size,
                        onSelectFilter = onSelectSongFilter,
                        onPlayAll = {
                            if (sortedSongs.isNotEmpty()) {
                                onPlaySongs(sortedSongs.first(), sortedSongs)
                            }
                        },
                        onShuffleAll = {
                            if (sortedSongs.isNotEmpty()) {
                                val shuffled = sortedSongs.shuffled()
                                onPlaySongs(shuffled.first(), shuffled)
                            }
                        },
                        onCopyAllToPlaylist = if (sortedSongs.isNotEmpty()) {
                            { onCopySongsToPlaylist(sortedSongs) }
                        } else null,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                if (sortedSongs.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        emptyStateContent("No songs found")
                    }
                } else {
                    items(
                        count = sortedSongs.size,
                        key = { idx -> "song_${sortedSongs[idx].id}_${sortedSongs[idx].name}_$idx" },
                        span = { GridItemSpan(maxLineSpan) },
                    ) { idx ->
                        songRowContent(idx, sortedSongs.size, sortedSongs[idx], sortedSongs)
                    }
                }
            }

            DiscoverLibraryFilter.ALBUMS -> {
                if (albumEntries.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        emptyStateContent(if (effectiveSpotifyOnly) "No Spotify albums saved yet" else "No albums saved yet")
                    }
                } else {
                    items(albumEntries, key = { "alb_${it.name}" }) { entry ->
                        val isSpotifyEntry = entry.source.equals("Spotify", ignoreCase = true)
                        DiscoverCollectionCard(
                            entry = entry,
                            isGridView = gridMode,
                            onClick = { onOpenCollection(entry.name, "Album") },
                            onRenameClick = { onRenameCollection(entry.name, "Album") },
                            onDeleteClick = { onDeleteCollection(entry.name, "Album") },
                            onCopyToPlaylistClick = { onCopyPlaylistTracks(entry.name, "Album", entry.source) },
                            onPlayCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, true, "PLAY") }) else null,
                            onShuffleCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, true, "SHUFFLE") }) else null,
                            onPlayNextCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, true, "NEXT") }) else null,
                            onAddToQueueCollectionClick = if (isSpotifyEntry && onSpotifyCollectionAction != null) ({ onSpotifyCollectionAction(entry.name, true, "QUEUE") }) else null,
                            artworkModifier = sharedArtwork("art_alb_${entry.name}"),
                        )
                    }
                }
            }

            DiscoverLibraryFilter.ARTISTS -> {
                val term = searchQuery.trim()
                if (effectiveSpotifyOnly && isSpotifyAvailable) {
                    val base = spotifyFollowedArtists.filter {
                        term.isEmpty() || it.title.contains(term, ignoreCase = true)
                    }
                    val sorted = when (sort) {
                        DiscoverLibrarySort.NAME -> {
                            val s = base.sortedBy { it.title.lowercase() }
                            if (sortAscending) s else s.reversed()
                        }
                        else -> if (sortAscending) base.reversed() else base
                    }
                    if (sorted.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            emptyStateContent("No followed Spotify artists yet")
                        }
                    } else {
                        items(sorted, key = { "sp_art_${it.id}" }) { artist ->
                            DiscoverArtistCard(
                                name = artist.title,
                                subtitle = "Spotify Artist",
                                thumbnailUrl = artist.thumbnail,
                                isGridView = gridMode,
                                isSpotify = true,
                                onClick = { onOpenArtist(artist.title) },
                                artworkModifier = sharedArtwork("art_sp_art_${artist.id}"),
                            )
                        }
                    }
                } else {
                    val combinedSub = run {
                        val merged = linkedMapOf<String, DiscoverArtistSummary>()
                        subscribedArtists.forEach { yt ->
                            val key = yt.title.trim().lowercase()
                            merged[key] = yt.copy(isYouTube = true)
                        }
                        if (isSpotifyAvailable) {
                            spotifyFollowedArtists.forEach { sp ->
                                val key = sp.title.trim().lowercase()
                                val existing = merged[key]
                                if (existing != null) {
                                    // Preserve YouTube id for instant exact artist page open while keeping Spotify badge!
                                    merged[key] = existing.copy(
                                        thumbnail = existing.thumbnail.ifBlank { sp.thumbnail },
                                        isSpotify = true,
                                        isYouTube = true,
                                    )
                                } else {
                                    merged[key] = sp.copy(isSpotify = true, isYouTube = false)
                                }
                            }
                        }
                        merged.values.toList()
                    }
                    val base = combinedSub.filter {
                        term.isEmpty() || it.title.contains(term, ignoreCase = true)
                    }
                    val sorted = when (sort) {
                        DiscoverLibrarySort.NAME -> {
                            val s = base.sortedBy { it.title.lowercase() }
                            if (sortAscending) s else s.reversed()
                        }
                        else -> if (sortAscending) base.reversed() else base
                    }
                    if (sorted.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            emptyStateContent("No subscribed artists yet")
                        }
                    } else {
                        items(sorted, key = { "sub_art_${if (it.isYouTube) "yt_" else "sp_"}${it.id}" }) { artist ->
                            val subtitleText = when {
                                artist.isYouTube && artist.isSpotify -> "YouTube + Spotify"
                                artist.isSpotify -> "Spotify • Following"
                                else -> "YouTube • Subscribed"
                            }
                            DiscoverArtistCard(
                                name = artist.title,
                                subtitle = subtitleText,
                                thumbnailUrl = artist.thumbnail,
                                isGridView = gridMode,
                                isSpotify = artist.isSpotify,
                                onClick = { onOpenArtist(if (artist.isYouTube) artist.id else artist.title) },
                                artworkModifier = sharedArtwork("art_sub_art_${artist.id}"),
                            )
                        }
                    }
                }
            }

            DiscoverLibraryFilter.SHOWS -> {}
        }
                }
            }
        }
    }
}

@Composable
fun DiscoverLibraryNewPlaylistFab(
    isShowsTab: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = {
            Text(
                text = if (isShowsTab) "New show list" else "New playlist",
                fontWeight = FontWeight.SemiBold,
            )
        },
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier,
    )
}

@Composable
fun DiscoverLibraryDeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1C1C1C),
        title = { Text("Delete Playlist?", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "Are you sure you want to delete this playlist? This action cannot be undone.",
                color = Color.LightGray,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = Color.Red, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White) }
        },
    )
}

@Composable
fun DiscoverLibraryRenameDialog(
    initialName: String,
    cardBgColor: Color,
    accentColor: Color,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBgColor,
        title = { Text("Rename Playlist", color = Color.White) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(input.trim()) }) {
                Text("Save", color = accentColor)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White) }
        },
    )
}

data class DiscoverSpecialSongRow(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUrl: String,
    val durationLabel: String = "",
)

@Composable
fun DiscoverSpecialSongsScreen(
    title: String,
    subtitle: String,
    @DrawableRes coverRes: Int?,
    fallbackIcon: ImageVector,
    rows: List<DiscoverSpecialSongRow>,
    emptyMessage: String,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onRowClick: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, start = 8.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(DefaultAutoTileGradient)),
                contentAlignment = Alignment.Center,
            ) {
                if (coverRes != null) {
                    Image(
                        painter = painterResource(id = coverRes),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (rows.isNotEmpty()) {
                FilledTonalIconButton(
                    onClick = onShuffleAll,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = onPlayAll,
                    modifier = Modifier.size(38.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play all", modifier = Modifier.size(22.dp))
                }
            }
        }
        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = emptyMessage,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.5.sp,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = bottomPadding + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items(count = rows.size, key = { idx -> "${rows[idx].id}_$idx" }) { idx ->
                    val row = rows[idx]
                    DiscoverGroupedSongRow(
                        index = idx,
                        count = rows.size,
                        title = row.title,
                        artist = if (row.durationLabel.isNotBlank()) "${row.artist} • ${row.durationLabel}" else row.artist,
                        artworkData = row.artworkUrl,
                        isCurrent = false,
                        isPlaying = false,
                        isSpotifySource = row.id.startsWith("spotify_") || row.artworkUrl.contains("scdn.co", ignoreCase = true),
                        onClick = { onRowClick(idx) },
                    )
                }
            }
        }
    }
}
