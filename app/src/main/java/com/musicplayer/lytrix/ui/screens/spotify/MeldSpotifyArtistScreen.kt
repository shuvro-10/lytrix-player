package com.musicplayer.lytrix.ui.screens.spotify

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.LibraryAddCheck
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.spotify.SpotifyArtistOverview
import com.musicplayer.lytrix.spotify.SpotifyCatalogCard
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.icons.LytrixIcons
import com.musicplayer.lytrix.ui.screens.album.LytrixGroupedListItem

/**
 * 1:1 port of Meld v1.1.0 Spotify Artist Page (`SpotifyTracksContent.kt` + `CollectionHeader.kt` + `ArtistAbout`):
 * - CollectionHeader artwork + surfaceContainerHigh CollectionInfoCard (Follow, Download, Overflow menu)
 * - Full-width Play & Shuffle HeaderPlaybackButtons
 * - Grouped Popular tracks list
 * - Vertical Meld grouped rows for Albums, Singles & EPs, Compilations, Playlists,
 *   Featured on, Appears on, and Related artists
 * - Clean borderless About section (grouped monthly listeners + tap-to-expand biography)
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MeldSpotifyArtistScreen(
    viewModel: PlayerViewModel,
    artistCard: SpotifyCatalogCard,
    overview: SpotifyArtistOverview?,
    isLoading: Boolean,
    isFollowing: Boolean = false,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleFollow: (follow: Boolean, name: String, imageUrl: String) -> Unit = { _, _, _ -> },
    onDownloadAll: (List<JioSaavnSong>) -> Unit = {},
    onPlayNextAll: (List<JioSaavnSong>) -> Unit = {},
    onAddToQueueAll: (List<JioSaavnSong>) -> Unit = {},
    onCopyToLocalPlaylist: (List<JioSaavnSong>) -> Unit = {},
    onOpenOnYouTube: (String) -> Unit,
    onOpenCatalogCard: (SpotifyCatalogCard) -> Unit,
    onPlayTrack: (song: JioSaavnSong, list: List<JioSaavnSong>, index: Int) -> Unit,
    onShufflePlay: (list: List<JioSaavnSong>) -> Unit,
    onTrackMenuClick: (JioSaavnSong) -> Unit,
    bottomPadding: Dp = 140.dp,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val spotifyGreen = Color(0xFF1DB954)
    val currentSong by viewModel.currentSong.collectAsState()
    val likedIds by viewModel.onlineLikedIds.collectAsState()
    val listState = rememberLazyListState()
    val showCollapsedTitle by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 300 }
    }
    var overflowExpanded by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val cleanArtistId = remember(artistCard.id) {
        artistCard.id.removePrefix("spotify_artist_").removePrefix("spotify:artist:").trim()
    }
    val artistName = overview?.name?.takeIf { it.isNotBlank() } ?: artistCard.title
    val avatarUrl = overview?.imageUrl?.takeIf { it.isNotBlank() } ?: artistCard.imageUrl
    val topTracks = overview?.topTracks.orEmpty()
    val listeners = overview?.monthlyListeners ?: 0L

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background,
        contentColor = cs.onBackground,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            when {
                isLoading && overview == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ContainedLoadingIndicator()
                    }
                }
                else -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 60.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val isMedium = maxWidth >= 600.dp
                        val itemModifier = Modifier.widthIn(max = 960.dp).fillMaxWidth()

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = bottomPadding),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // 1:1 Meld CollectionHeader (Artwork + CollectionInfoCard + Play/Shuffle buttons)
                            item(key = "sp_artist_header") {
                                Column(
                                    modifier = itemModifier
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    @Composable
                                    fun ArtistArtwork(modifier: Modifier) {
                                        Box(
                                            modifier = modifier
                                                .clip(CircleShape)
                                                .background(cs.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (avatarUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = avatarUrl,
                                                    contentDescription = artistName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    tint = cs.onSurfaceVariant,
                                                    modifier = Modifier.size(72.dp),
                                                )
                                            }
                                        }
                                    }

                                    @Composable
                                    fun ArtistInfoCardBody() {
                                        Text(
                                            text = artistName,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (listeners > 0L) {
                                                "Spotify • ${formatGroupedCount(listeners)} monthly listeners"
                                            } else {
                                                "Spotify"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            IconToggleButton(
                                                checked = isFollowing,
                                                onCheckedChange = { next ->
                                                    onToggleFollow(next, artistName, avatarUrl)
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = if (isFollowing) Icons.Outlined.LibraryAddCheck else Icons.Outlined.LibraryAdd,
                                                    contentDescription = if (isFollowing) "Remove from library" else "Add to library",
                                                    tint = if (isFollowing) spotifyGreen else cs.onSurface,
                                                )
                                            }
                                            if (topTracks.isNotEmpty()) {
                                                IconButton(onClick = { onDownloadAll(topTracks) }) {
                                                    Icon(
                                                        imageVector = LytrixIcons.Outlined.Download,
                                                        contentDescription = "Download popular tracks",
                                                        tint = cs.onSurface,
                                                    )
                                                }
                                            }
                                            Box {
                                                IconButton(onClick = { overflowExpanded = true }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = "More options",
                                                        tint = cs.onSurface,
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = overflowExpanded,
                                                    onDismissRequest = { overflowExpanded = false },
                                                    containerColor = cs.surfaceContainerHigh,
                                                ) {
                                                    if (topTracks.isNotEmpty()) {
                                                        DropdownMenuItem(
                                                            text = { Text("Play next") },
                                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                overflowExpanded = false
                                                                onPlayNextAll(topTracks)
                                                            },
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Add to queue") },
                                                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, null, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                overflowExpanded = false
                                                                onAddToQueueAll(topTracks)
                                                            },
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Add to playlist") },
                                                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, null, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                overflowExpanded = false
                                                                onCopyToLocalPlaylist(topTracks)
                                                            },
                                                        )
                                                    }
                                                    DropdownMenuItem(
                                                        text = { Text("Open on YouTube Music") },
                                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp)) },
                                                        onClick = {
                                                            overflowExpanded = false
                                                            onOpenOnYouTube(artistName)
                                                        },
                                                    )
                                                    if (cleanArtistId.isNotBlank()) {
                                                        DropdownMenuItem(
                                                            text = { Text("Copy link") },
                                                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                overflowExpanded = false
                                                                val url = "https://open.spotify.com/artist/$cleanArtistId"
                                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                                cm.setPrimaryClip(ClipData.newPlainText("Spotify Artist", url))
                                                                Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (isMedium) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            ArtistArtwork(Modifier.size(176.dp))
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(20.dp),
                                                color = cs.surfaceContainerHigh,
                                            ) {
                                                Column(modifier = Modifier.padding(16.dp)) {
                                                    ArtistInfoCardBody()
                                                }
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            ArtistArtwork(
                                                Modifier
                                                    .fillMaxWidth(0.68f)
                                                    .aspectRatio(1f),
                                            )
                                        }
                                        Spacer(Modifier.height(16.dp))
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(20.dp),
                                            color = cs.surfaceContainerHigh,
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                ArtistInfoCardBody()
                                            }
                                        }
                                    }

                                    if (topTracks.isNotEmpty()) {
                                        Spacer(Modifier.height(16.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Button(
                                                onClick = { onPlayTrack(topTracks.first(), topTracks, 0) },
                                                shape = RoundedCornerShape(16.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = cs.primary,
                                                    contentColor = cs.onPrimary,
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Play", fontWeight = FontWeight.SemiBold)
                                            }
                                            FilledTonalButton(
                                                onClick = { onShufflePlay(topTracks) },
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp),
                                            ) {
                                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Shuffle", fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }

                            if (overview?.errorMessage != null && topTracks.isEmpty()) {
                                item(key = "sp_artist_error") {
                                    Column(
                                        modifier = itemModifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = overview.errorMessage,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = cs.error,
                                            textAlign = TextAlign.Center,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(onClick = onRetry) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Retry")
                                            }
                                            FilledTonalButton(onClick = { onOpenOnYouTube(artistName) }) {
                                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("YouTube Music")
                                            }
                                        }
                                    }
                                }
                            } else if (overview != null) {
                                // 1:1 Meld Popular grouped list
                                if (topTracks.isNotEmpty()) {
                                    item(key = "sp_artist_popular_title") {
                                        MeldArtistSectionTitle("Popular", itemModifier)
                                    }
                                    itemsIndexed(topTracks, key = { idx, s -> "sp_top_${idx}_${s.id}" }) { index, song ->
                                        val isCurrent = currentSong?.originalId == song.id || currentSong?.title == song.name
                                        val isLiked = song.id in likedIds
                                        LytrixGroupedListItem(
                                            index = index,
                                            count = topTracks.size,
                                            isCurrent = isCurrent,
                                            modifier = itemModifier.padding(horizontal = 16.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 56.dp)
                                                    .clickable { onPlayTrack(song, topTracks, index) }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                AsyncImage(
                                                    model = song.imageUrl.ifBlank { avatarUrl },
                                                    contentDescription = song.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(cs.surfaceContainerHighest),
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = song.name,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isCurrent) cs.primary else cs.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = song.artist.ifBlank { artistName },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = cs.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (isLiked) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Favorite,
                                                        contentDescription = null,
                                                        tint = cs.error,
                                                        modifier = Modifier
                                                            .padding(horizontal = 6.dp)
                                                            .size(16.dp),
                                                    )
                                                }
                                                IconButton(onClick = { onTrackMenuClick(song) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = "More options",
                                                        tint = cs.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 1:1 Meld vertical entrySection shelves in exact Spotify order
                                meldArtistEntrySection("albums", "Albums", overview.albums, Icons.Outlined.Album, false, itemModifier, onOpenCatalogCard)
                                meldArtistEntrySection("singles", "Singles & EPs", overview.singles, Icons.Outlined.Album, false, itemModifier, onOpenCatalogCard)
                                meldArtistEntrySection("compilations", "Compilations", overview.compilations, Icons.Outlined.Album, false, itemModifier, onOpenCatalogCard)
                                meldArtistEntrySection("playlists", "Playlists", overview.playlists, Icons.AutoMirrored.Filled.QueueMusic, false, itemModifier, onOpenCatalogCard)
                                meldArtistEntrySection("featured", "Featured on", overview.featuredOn, Icons.AutoMirrored.Filled.QueueMusic, false, itemModifier, onOpenCatalogCard)
                                meldArtistEntrySection("appears", "Appears on", overview.appearsOn, Icons.Outlined.Album, false, itemModifier, onOpenCatalogCard)
                                meldArtistEntrySection("related", "Related artists", overview.relatedArtists, Icons.Rounded.Person, true, itemModifier, onOpenCatalogCard)

                                // 1:1 Meld ArtistAbout section (clean typography, tap bio to expand)
                                if (overview.biography.isNotBlank() || listeners > 0L) {
                                    item(key = "sp_artist_about") {
                                        MeldArtistAbout(
                                            text = overview.biography.takeIf { it.isNotBlank() },
                                            monthlyListeners = listeners.takeIf { it > 0L },
                                            modifier = itemModifier,
                                        )
                                    }
                                }
                            }
                            item(key = "sp_artist_end") { Spacer(Modifier.height(24.dp)) }
                        }
                    }
                }
            }

            // 1:1 Meld DetailBackButton Top Navigation Bar
            Surface(
                color = if (showCollapsedTitle) cs.surfaceContainer.copy(alpha = 0.96f) else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = cs.onSurface,
                        )
                    }
                    Text(
                        text = if (showCollapsedTitle) artistName else "",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MeldArtistSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/**
 * 1:1 port of Meld's `entrySection` + `SpotifyLibraryRow` (vertical grouped Material 3 rows).
 */
private fun LazyListScope.meldArtistEntrySection(
    key: String,
    title: String,
    entries: List<SpotifyCatalogCard>,
    fallbackIcon: ImageVector,
    isArtistCircle: Boolean,
    itemModifier: Modifier,
    onOpenCatalogCard: (SpotifyCatalogCard) -> Unit,
) {
    if (entries.isEmpty()) return
    item(key = "sp_artist_sec_$key") {
        MeldArtistSectionTitle(title, itemModifier)
    }
    itemsIndexed(entries, key = { idx, card -> "sp_sec_${key}_${idx}_${card.id}" }) { index, card ->
        LytrixGroupedListItem(
            index = index,
            count = entries.size,
            isCurrent = false,
            modifier = itemModifier.padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { onOpenCatalogCard(card) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(if (isArtistCircle) CircleShape else RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (card.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = card.imageUrl,
                            contentDescription = card.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = fallbackIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (card.subtitle.isNotBlank()) {
                        Text(
                            text = card.subtitle,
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
}

@Composable
private fun MeldArtistAbout(
    text: String?,
    monthlyListeners: Long?,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier) {
        MeldArtistSectionTitle("About", Modifier.fillMaxWidth())
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
        ) {
            if (monthlyListeners != null) {
                Text(
                    text = "${formatGroupedCount(monthlyListeners)} monthly listeners",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!text.isNullOrBlank()) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (open) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clickable { open = !open },
                )
            }
        }
    }
}

/** 1:1 Meld `Long.grouped()`: 12345678 -> "12 345 678" using thin space. */
private fun formatGroupedCount(value: Long): String =
    value.toString()
        .reversed()
        .chunked(3)
        .joinToString("\u202F")
        .reversed()
