package com.musicplayer.lytrix.ui.screens.spotify

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.LibraryAddCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.spotify.SpotifyCardType
import com.musicplayer.lytrix.spotify.SpotifyCatalogCard
import com.musicplayer.lytrix.spotify.SpotifyHomeShelf
import com.musicplayer.lytrix.spotify.SpotifySearchCatalog
import com.musicplayer.lytrix.ui.LytrixSongListShimmer
import com.musicplayer.lytrix.ui.MetroSectionTitle
import com.musicplayer.lytrix.ui.screens.search.MetroSearchListItemRow
import com.musicplayer.lytrix.ui.screens.search.MetroSearchRowData
import com.musicplayer.lytrix.ui.screens.search.MetroSearchSectionHeader
import com.musicplayer.lytrix.ui.screens.search.MetroSearchSummaryShimmer
import com.musicplayer.lytrix.ui.screens.search.MetroSearchTopResultCard
import com.musicplayer.lytrix.ui.icons.LytrixIcons
import com.musicplayer.lytrix.ui.screens.library.DiscoverGroupedOnlineSongRow
import com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme
import compose.icons.TablerIcons
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.Music
import compose.icons.tablericons.Playlist
import compose.icons.tablericons.User

private val SpotifyGreen = Color(0xFF1DB954)

@OptIn(ExperimentalFoundationApi::class)
fun LazyListScope.spotifyHomeShelvesItems(
    shelves: List<SpotifyHomeShelf>,
    onCardClick: (SpotifyCatalogCard, SpotifyHomeShelf) -> Unit,
    onCardLongClick: (SpotifyCatalogCard, SpotifyHomeShelf) -> Unit = { _, _ -> },
) {
    items(
        items = shelves,
        key = { "spotify_home_${it.id}" },
        contentType = { "spotify_home_shelf" },
    ) { shelf ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_spotify),
                    contentDescription = null,
                    tint = SpotifyGreen,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = shelf.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))

            if (shelf.isCompactGrid) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shelf.items.take(8).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { card ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .combinedClickable(
                                            onClick = { onCardClick(card, shelf) },
                                            onLongClick = { onCardLongClick(card, shelf) },
                                        ),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = when (card.type) {
                                                    SpotifyCardType.ARTIST -> TablerIcons.User
                                                    SpotifyCardType.ALBUM -> LytrixIcons.Outlined.Album
                                                    SpotifyCardType.PLAYLIST -> TablerIcons.Playlist
                                                    SpotifyCardType.TRACK -> TablerIcons.Music
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            if (card.imageUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = card.imageUrl,
                                                    contentDescription = card.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.matchParentSize(),
                                                )
                                            }
                                        }
                                        Text(
                                            text = card.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(shelf.items, key = { "${shelf.id}_${it.type}_${it.id}" }) { card ->
                        val isArtist = card.type == SpotifyCardType.ARTIST
                        Column(
                            modifier = Modifier
                                .width(142.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = { onCardClick(card, shelf) },
                                    onLongClick = { onCardLongClick(card, shelf) },
                                ),
                            horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(if (isArtist) CircleShape else RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = when (card.type) {
                                        SpotifyCardType.ARTIST -> TablerIcons.User
                                        SpotifyCardType.ALBUM -> LytrixIcons.Outlined.Album
                                        SpotifyCardType.PLAYLIST -> TablerIcons.Playlist
                                        SpotifyCardType.TRACK -> TablerIcons.Music
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp),
                                )
                                if (card.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = card.imageUrl,
                                        contentDescription = card.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = card.title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = card.subtitle,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class SpotifySearchCategory(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
}

@Composable
fun SpotifySearchResultsContent(
    searchQuery: String,
    isLoggedIn: Boolean,
    isLoading: Boolean,
    catalog: SpotifySearchCatalog,
    activeSongId: String?,
    isPlaying: Boolean,
    bottomListPadding: Dp,
    onLoginClick: () -> Unit,
    onTrackClick: (JioSaavnSong, List<JioSaavnSong>) -> Unit,
    onTrackMoreClick: (JioSaavnSong) -> Unit,
    onTrackAddToPlaylistClick: (JioSaavnSong) -> Unit = onTrackMoreClick,
    onCardClick: (SpotifyCatalogCard) -> Unit,
    onCardLongClick: (SpotifyCatalogCard) -> Unit = {},
) {
    var selectedCategory by rememberSaveable { mutableStateOf(SpotifySearchCategory.ALL) }
    val isDark = LocalIsDarkTheme.current

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SpotifySearchCategory.entries) { category ->
                val isSelected = selectedCategory == category
                val chipBg = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                val chipText = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(chipBg)
                        .clickable { selectedCategory = category }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = category.label,
                        color = chipText,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }

        when {
            !isLoggedIn -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_spotify),
                        contentDescription = null,
                        tint = SpotifyGreen,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Connect Spotify in Discover Settings to search Spotify catalog.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.5.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onLoginClick) {
                        Text("Open Spotify Settings")
                    }
                }
            }

            isLoading -> MetroSearchSummaryShimmer(
                sectioned = selectedCategory == SpotifySearchCategory.ALL,
            )

            searchQuery.trim().length <= 2 -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        text = "Type more characters to search Spotify",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp,
                    )
                }
            }

            catalog.isEmpty -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        text = "No Spotify results for \"${searchQuery.trim()}\"",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp,
                    )
                }
            }

            else -> {
                val previewLimit = if (selectedCategory == SpotifySearchCategory.ALL) 4 else Int.MAX_VALUE
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomListPadding),
                ) {
                    if (selectedCategory == SpotifySearchCategory.ALL) {
                        val topTrack = catalog.tracks.firstOrNull()
                        val topCard = if (topTrack == null) {
                            catalog.artists.firstOrNull() ?: catalog.albums.firstOrNull() ?: catalog.playlists.firstOrNull()
                        } else null
                        if (topTrack != null) {
                            val isActive = topTrack.id == activeSongId
                            item(key = "sp_top_header") {
                                MetroSearchSectionHeader(title = "Top result")
                            }
                            item(key = "sp_top_track_${topTrack.id}") {
                                MetroSearchTopResultCard(
                                    title = topTrack.name,
                                    subtitle = topTrack.artist,
                                    badgeText = "Song",
                                    thumbnailUrl = topTrack.imageUrl,
                                    isCurrent = isActive,
                                    isPlaying = isActive && isPlaying,
                                    primaryLabel = "Play",
                                    secondaryLabel = "Save",
                                    accentColor = SpotifyGreen,
                                    onPrimaryClick = { onTrackClick(topTrack, catalog.tracks) },
                                    onSecondaryClick = { onTrackAddToPlaylistClick(topTrack) },
                                    onMoreClick = { onTrackMoreClick(topTrack) },
                                    onLongClick = { onTrackMoreClick(topTrack) },
                                )
                            }
                            item(key = "sp_top_gap") { Spacer(Modifier.height(16.dp)) }
                        } else if (topCard != null) {
                            item(key = "sp_top_header") {
                                MetroSearchSectionHeader(title = "Top result")
                            }
                            item(key = "sp_top_card_${topCard.id}") {
                                MetroSearchTopResultCard(
                                    title = topCard.title,
                                    subtitle = topCard.subtitle,
                                    badgeText = topCard.type.name.lowercase().replaceFirstChar { it.uppercase() },
                                    thumbnailUrl = topCard.imageUrl,
                                    isCircle = topCard.type == SpotifyCardType.ARTIST,
                                    primaryLabel = "Play",
                                    secondaryLabel = if (topCard.type == SpotifyCardType.ARTIST) null else "Save",
                                    accentColor = SpotifyGreen,
                                    onPrimaryClick = { onCardClick(topCard) },
                                    onSecondaryClick = if (topCard.type == SpotifyCardType.ARTIST) null else { { onCardLongClick(topCard) } },
                                    onMoreClick = { onCardLongClick(topCard) },
                                    onLongClick = { onCardLongClick(topCard) },
                                )
                            }
                            item(key = "sp_top_gap") { Spacer(Modifier.height(16.dp)) }
                        }
                    }

                    val showTracks = selectedCategory == SpotifySearchCategory.ALL || selectedCategory == SpotifySearchCategory.SONGS
                    if (showTracks && catalog.tracks.isNotEmpty()) {
                        val tracks = if (selectedCategory == SpotifySearchCategory.ALL) {
                            catalog.tracks.drop(1).take(previewLimit)
                        } else {
                            catalog.tracks
                        }
                        if (tracks.isNotEmpty()) {
                            if (selectedCategory == SpotifySearchCategory.ALL) {
                                item(key = "sp_header_songs") {
                                    MetroSearchSectionHeader(
                                        title = "Songs",
                                        onClick = { selectedCategory = SpotifySearchCategory.SONGS },
                                    )
                                }
                            }
                            itemsIndexed(
                                items = tracks,
                                key = { idx, t -> "sp_track_${t.id}_$idx" },
                            ) { _, song ->
                                val isActive = song.id == activeSongId
                                MetroSearchListItemRow(
                                    item = MetroSearchRowData(
                                        id = song.id,
                                        title = song.name,
                                        subtitle = song.artist,
                                        thumbnailUrl = song.imageUrl,
                                        isCurrent = isActive,
                                        isPlaying = isActive && isPlaying,
                                    ),
                                    onClick = { onTrackClick(song, catalog.tracks) },
                                    onMoreClick = { onTrackMoreClick(song) },
                                )
                            }
                            if (selectedCategory == SpotifySearchCategory.ALL) {
                                item(key = "sp_songs_gap") { Spacer(Modifier.height(16.dp)) }
                            }
                        }
                    }

                    val showAlbums = selectedCategory == SpotifySearchCategory.ALL || selectedCategory == SpotifySearchCategory.ALBUMS
                    if (showAlbums && catalog.albums.isNotEmpty()) {
                        val albums = catalog.albums.take(previewLimit)
                        if (selectedCategory == SpotifySearchCategory.ALL) {
                            item(key = "sp_header_albums") {
                                MetroSearchSectionHeader(
                                    title = "Albums",
                                    onClick = { selectedCategory = SpotifySearchCategory.ALBUMS },
                                )
                            }
                        }
                        items(albums, key = { "sp_alb_${it.id}" }) { card ->
                            MetroSearchListItemRow(
                                item = MetroSearchRowData(
                                    id = card.id,
                                    title = card.title,
                                    subtitle = card.subtitle,
                                    thumbnailUrl = card.imageUrl,
                                ),
                                onClick = { onCardClick(card) },
                                onMoreClick = { onCardLongClick(card) },
                            )
                        }
                        if (selectedCategory == SpotifySearchCategory.ALL) {
                            item(key = "sp_albums_gap") { Spacer(Modifier.height(16.dp)) }
                        }
                    }

                    val showArtists = selectedCategory == SpotifySearchCategory.ALL || selectedCategory == SpotifySearchCategory.ARTISTS
                    if (showArtists && catalog.artists.isNotEmpty()) {
                        val artists = catalog.artists.take(previewLimit)
                        if (selectedCategory == SpotifySearchCategory.ALL) {
                            item(key = "sp_header_artists") {
                                MetroSearchSectionHeader(
                                    title = "Artists",
                                    onClick = { selectedCategory = SpotifySearchCategory.ARTISTS },
                                )
                            }
                        }
                        items(artists, key = { "sp_art_${it.id}" }) { card ->
                            MetroSearchListItemRow(
                                item = MetroSearchRowData(
                                    id = card.id,
                                    title = card.title,
                                    subtitle = card.subtitle,
                                    thumbnailUrl = card.imageUrl,
                                    isCircle = true,
                                ),
                                onClick = { onCardClick(card) },
                                onMoreClick = { onCardLongClick(card) },
                            )
                        }
                        if (selectedCategory == SpotifySearchCategory.ALL) {
                            item(key = "sp_artists_gap") { Spacer(Modifier.height(16.dp)) }
                        }
                    }

                    val showPlaylists = selectedCategory == SpotifySearchCategory.ALL || selectedCategory == SpotifySearchCategory.PLAYLISTS
                    if (showPlaylists && catalog.playlists.isNotEmpty()) {
                        val playlists = catalog.playlists.take(previewLimit)
                        if (selectedCategory == SpotifySearchCategory.ALL) {
                            item(key = "sp_header_playlists") {
                                MetroSearchSectionHeader(
                                    title = "Playlists",
                                    onClick = { selectedCategory = SpotifySearchCategory.PLAYLISTS },
                                )
                            }
                        }
                        items(playlists, key = { "sp_pl_${it.id}" }) { card ->
                            MetroSearchListItemRow(
                                item = MetroSearchRowData(
                                    id = card.id,
                                    title = card.title,
                                    subtitle = card.subtitle,
                                    thumbnailUrl = card.imageUrl,
                                ),
                                onClick = { onCardClick(card) },
                                onMoreClick = { onCardLongClick(card) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotifySearchHorizontalCarousel(
    cards: List<SpotifyCatalogCard>,
    onCardClick: (SpotifyCatalogCard) -> Unit,
    onCardLongClick: (SpotifyCatalogCard) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(cards, key = { "sp_car_${it.id}" }) { card ->
            val isArtist = card.type == SpotifyCardType.ARTIST
            Column(
                modifier = Modifier
                    .width(135.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        onClick = { onCardClick(card) },
                        onLongClick = { onCardLongClick(card) },
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .size(135.dp)
                        .clip(if (isArtist) CircleShape else RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (card.type) {
                            SpotifyCardType.ARTIST -> TablerIcons.User
                            SpotifyCardType.ALBUM -> LytrixIcons.Outlined.Album
                            SpotifyCardType.PLAYLIST -> TablerIcons.Playlist
                            SpotifyCardType.TRACK -> TablerIcons.Music
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp),
                    )
                    if (card.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = card.imageUrl,
                            contentDescription = card.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = card.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card.subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SpotifySearchSectionHeader(
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Icon(
            imageVector = TablerIcons.ChevronRight,
            contentDescription = "See all $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotifyCatalogListRow(
    card: SpotifyCatalogCard,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
) {
    val isArtist = card.type == SpotifyCardType.ARTIST
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(if (isArtist) CircleShape else RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when (card.type) {
                    SpotifyCardType.ARTIST -> TablerIcons.User
                    SpotifyCardType.ALBUM -> LytrixIcons.Outlined.Album
                    SpotifyCardType.PLAYLIST -> TablerIcons.Playlist
                    SpotifyCardType.TRACK -> TablerIcons.Music
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            if (card.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = card.imageUrl,
                    contentDescription = card.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = card.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = card.subtitle,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = TablerIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyCollectionActionSheet(
    card: SpotifyCatalogCard,
    isSavedInLibrary: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleSaveLibrary: () -> Unit,
    onDownloadAll: () -> Unit,
    onShareLink: () -> Unit,
) {
    val isArtist = card.type == SpotifyCardType.ARTIST
    val isLikedShortcut = card.id == "liked_songs" || card.id == "collection"
    val cleanId = remember(card.id) {
        card.id.removePrefix("spotify_album_").removePrefix("spotify_playlist_").removePrefix("spotify:album:").removePrefix("spotify:playlist:").trim()
    }
    val hasShare = !isLikedShortcut && cleanId.isNotBlank()

    com.musicplayer.lytrix.ui.component.LytrixFluidBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        onOpen()
                    }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(if (isArtist) CircleShape else RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (card.type) {
                            SpotifyCardType.ARTIST -> TablerIcons.User
                            SpotifyCardType.ALBUM -> LytrixIcons.Outlined.Album
                            SpotifyCardType.PLAYLIST -> TablerIcons.Playlist
                            SpotifyCardType.TRACK -> TablerIcons.Music
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                    if (card.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = card.imageUrl,
                            contentDescription = card.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            "Spotify",
                            card.subtitle.takeIf { it.isNotBlank() && !it.equals("Spotify", ignoreCase = true) },
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = TablerIcons.ChevronRight,
                    contentDescription = "Open",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(Modifier.height(10.dp))

            @Composable
            fun ActionRow(
                icon: androidx.compose.ui.graphics.vector.ImageVector,
                label: String,
                tint: Color = MaterialTheme.colorScheme.onSurface,
                onClick: () -> Unit,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onClick()
                        }
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = tint,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (isArtist) {
                ActionRow(TablerIcons.User, "Open artist page") { onOpen() }
                if (hasShare) {
                    ActionRow(LytrixIcons.Outlined.Share, "Share Spotify link") { onShareLink() }
                }
            } else {
                ActionRow(LytrixIcons.Default.PlayArrow, "Play") { onPlay() }
                ActionRow(LytrixIcons.Default.Shuffle, "Shuffle") { onShuffle() }
                ActionRow(LytrixIcons.AutoMirrored.Filled.PlaylistPlay, "Play next") { onPlayNext() }
                ActionRow(Icons.AutoMirrored.Outlined.PlaylistAdd, "Add to queue") { onAddToQueue() }
                if (!isLikedShortcut) {
                    ActionRow(
                        icon = if (isSavedInLibrary) Icons.Outlined.LibraryAddCheck else Icons.Outlined.LibraryAdd,
                        label = if (isSavedInLibrary) "Remove from Library" else "Save to Library",
                        tint = if (isSavedInLibrary) SpotifyGreen else MaterialTheme.colorScheme.onSurface,
                    ) { onToggleSaveLibrary() }
                }
                ActionRow(LytrixIcons.Outlined.Download, "Download") { onDownloadAll() }
                if (hasShare) {
                    ActionRow(LytrixIcons.Outlined.Share, "Share Spotify link") { onShareLink() }
                }
            }
        }
    }
}
