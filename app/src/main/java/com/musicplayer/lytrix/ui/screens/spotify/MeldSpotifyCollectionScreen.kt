package com.musicplayer.lytrix.ui.screens.spotify

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.LibraryAddCheck
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.ui.screens.album.LytrixGroupedListItem
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.icons.LytrixIcons
import compose.icons.TablerIcons
import compose.icons.tablericons.Playlist
import compose.icons.tablericons.Search
import compose.icons.tablericons.X

enum class SpotifySortField(val label: String) {
    SPOTIFY("Original"),
    TITLE("Title"),
    ARTIST("Artist"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MeldSpotifyCollectionScreen(
    viewModel: PlayerViewModel,
    collectionId: String,
    title: String,
    subtitle: String,
    artworkUrl: String,
    songs: List<JioSaavnSong>,
    isAlbum: Boolean,
    isLoading: Boolean,
    isSaved: Boolean,
    isFullyDownloaded: Boolean,
    description: String = "",
    missingOnYouTubeCount: Int = 0,
    missingTrackIds: Set<String> = emptySet(),
    errorMessage: String? = null,
    canEditDetails: Boolean = false,
    canEditItems: Boolean = false,
    canDelete: Boolean = false,
    trackUids: Map<String, String> = emptyMap(),
    onBack: () -> Unit,
    onRetry: (() -> Unit)? = null,
    onToggleSave: (displayImage: String) -> Unit,
    onDownloadAll: () -> Unit,
    onPlayTrack: (song: JioSaavnSong, list: List<JioSaavnSong>, index: Int) -> Unit,
    onShufflePlay: (list: List<JioSaavnSong>) -> Unit,
    onTrackMenuClick: (JioSaavnSong) -> Unit,
    onPlayNextAll: ((List<JioSaavnSong>) -> Unit)? = null,
    onAddToQueueAll: ((List<JioSaavnSong>) -> Unit)? = null,
    onCopyToLocalPlaylist: ((List<JioSaavnSong>) -> Unit)? = null,
    onEditDetails: ((newName: String, newDescription: String) -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
    onRemoveTrackFromSpotify: ((song: JioSaavnSong, uid: String) -> Unit)? = null,
    onMoveTrackInSpotify: ((fromUid: String, beforeUid: String?, newOrderedSongs: List<JioSaavnSong>) -> Unit)? = null,
    bottomPadding: Dp = 140.dp,
) {
    val context = LocalContext.current
    val spotifyGreen = Color(0xFF1DB954)
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val likedIds by viewModel.onlineLikedIds.collectAsState()

    val sortPrefsKey = remember(collectionId, isAlbum) { "sp_${if (isAlbum) "alb" else "pl"}_$collectionId" }
    var sortField by remember(sortPrefsKey) {
        mutableStateOf(
            runCatching {
                val saved = context.getSharedPreferences("collection_sort_prefs", Context.MODE_PRIVATE)
                    .getString("sort_$sortPrefsKey", null)
                if (saved != null) SpotifySortField.valueOf(saved) else SpotifySortField.SPOTIFY
            }.getOrDefault(SpotifySortField.SPOTIFY),
        )
    }
    var descending by remember(sortPrefsKey) {
        mutableStateOf(
            context.getSharedPreferences("collection_sort_prefs", Context.MODE_PRIVATE)
                .getBoolean("desc_$sortPrefsKey", false),
        )
    }
    var isSearchOpen by remember(sortPrefsKey) { mutableStateOf(false) }
    var searchQuery by remember(sortPrefsKey) { mutableStateOf("") }
    var reorderMode by remember(sortPrefsKey) { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val showCollapsedTitle by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 280 }
    }

    BackHandler {
        when {
            isSearchOpen -> {
                isSearchOpen = false
                searchQuery = ""
            }
            reorderMode -> reorderMode = false
            else -> onBack()
        }
    }

    val isPlainOrder = searchQuery.isBlank() && sortField == SpotifySortField.SPOTIFY && !descending
    val sortedSongs = remember(songs, sortField, descending) {
        val base = when (sortField) {
            SpotifySortField.SPOTIFY -> songs
            SpotifySortField.TITLE -> songs.sortedBy { it.name.lowercase() }
            SpotifySortField.ARTIST -> songs.sortedBy { it.artist.lowercase() }
        }
        if (descending) base.reversed() else base
    }
    val displayedSongs = remember(sortedSongs, searchQuery) {
        if (searchQuery.isBlank()) sortedSongs
        else {
            val q = searchQuery.trim()
            sortedSongs.filter {
                it.name.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
            }
        }
    }

    val cleanId = remember(collectionId) {
        collectionId
            .removePrefix("spotify_album_")
            .removePrefix("spotify_playlist_")
            .removePrefix("spotify:album:")
            .removePrefix("spotify:playlist:")
            .trim()
    }
    val displayArt = artworkUrl.ifBlank { songs.firstOrNull { it.imageUrl.isNotBlank() }?.imageUrl.orEmpty() }
    val shareUrl = remember(cleanId, isAlbum) {
        if (cleanId.isBlank() || cleanId == "liked_songs" || cleanId == "collection") ""
        else if (isAlbum) "https://open.spotify.com/album/$cleanId"
        else "https://open.spotify.com/playlist/$cleanId"
    }
    val isLikedCollection = cleanId == "liked_songs" || cleanId == "collection" || title.equals("Liked Songs", ignoreCase = true)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            when {
                isLoading && songs.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(top = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.ContainedLoadingIndicator()
                    }
                }
                else -> {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize().padding(top = 60.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val itemModifier = Modifier.widthIn(max = 960.dp).fillMaxWidth()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().imePadding(),
                            contentPadding = PaddingValues(bottom = bottomPadding),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (!isSearchOpen) {
                                item(key = "sp_header") {
                                    val songCountText = when {
                                        songs.isEmpty() -> null
                                        songs.size == 1 -> "1 song"
                                        else -> "${songs.size} songs"
                                    }
                                    val metaLine = listOfNotNull(
                                        "Spotify",
                                        subtitle.takeIf { it.isNotBlank() && !it.equals("Spotify", ignoreCase = true) } ?: "Spotify",
                                        songCountText,
                                    ).joinToString(" • ")

                                    @Composable
                                    fun CollectionInfoBody() {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (description.isNotBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        val effectiveMissing = maxOf(missingOnYouTubeCount, missingTrackIds.size)
                                        if (effectiveMissing > 0) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = if (effectiveMissing == 1) {
                                                    "1 song here is not on YouTube Music"
                                                } else {
                                                    "$effectiveMissing songs here are not on YouTube Music"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Start,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (songs.isNotEmpty()) {
                                                IconButton(onClick = { isSearchOpen = true }) {
                                                    Icon(TablerIcons.Search, contentDescription = "Search in list")
                                                }
                                                Box {
                                                    IconToggleButton(
                                                        checked = sortField != SpotifySortField.SPOTIFY || descending,
                                                        onCheckedChange = { sortMenuExpanded = true },
                                                    ) {
                                                        Icon(Icons.Outlined.Tune, contentDescription = "Sort tracks")
                                                    }
                                                    DropdownMenu(
                                                        expanded = sortMenuExpanded,
                                                        onDismissRequest = { sortMenuExpanded = false },
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    ) {
                                                        SpotifySortField.entries.forEach { field ->
                                                            DropdownMenuItem(
                                                                text = { Text(field.label) },
                                                                leadingIcon = {
                                                                    if (sortField == field) Icon(Icons.Filled.Check, contentDescription = null)
                                                                },
                                                                onClick = {
                                                                    sortField = field
                                                                    context.getSharedPreferences("collection_sort_prefs", Context.MODE_PRIVATE)
                                                                        .edit().putString("sort_$sortPrefsKey", field.name).apply()
                                                                    sortMenuExpanded = false
                                                                },
                                                            )
                                                        }
                                                        HorizontalDivider()
                                                        DropdownMenuItem(
                                                            text = { Text("Ascending") },
                                                            leadingIcon = { if (!descending) Icon(Icons.Filled.Check, contentDescription = null) },
                                                            onClick = {
                                                                descending = false
                                                                context.getSharedPreferences("collection_sort_prefs", Context.MODE_PRIVATE)
                                                                    .edit().putBoolean("desc_$sortPrefsKey", false).apply()
                                                                sortMenuExpanded = false
                                                            },
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Descending") },
                                                            leadingIcon = { if (descending) Icon(Icons.Filled.Check, contentDescription = null) },
                                                            onClick = {
                                                                descending = true
                                                                context.getSharedPreferences("collection_sort_prefs", Context.MODE_PRIVATE)
                                                                    .edit().putBoolean("desc_$sortPrefsKey", true).apply()
                                                                sortMenuExpanded = false
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                            if (!isLikedCollection) {
                                                IconToggleButton(
                                                    checked = isSaved,
                                                    onCheckedChange = { onToggleSave(displayArt) },
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSaved) Icons.Outlined.LibraryAddCheck else Icons.Outlined.LibraryAdd,
                                                        contentDescription = if (isSaved) "Remove from library" else "Add to library",
                                                        tint = if (isSaved) spotifyGreen else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                            if (songs.isNotEmpty()) {
                                                IconButton(onClick = onDownloadAll) {
                                                    Icon(
                                                        imageVector = if (isFullyDownloaded) LytrixIcons.Outlined.OfflinePin else LytrixIcons.Outlined.Download,
                                                        contentDescription = if (isFullyDownloaded) "Downloaded" else "Download all",
                                                        tint = if (isFullyDownloaded) spotifyGreen else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                            if (canEditDetails && onEditDetails != null) {
                                                IconButton(onClick = { showEditDialog = true }) {
                                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit playlist")
                                                }
                                            }
                                            if (canDelete && onDeletePlaylist != null) {
                                                IconButton(onClick = { showDeleteConfirm = true }) {
                                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete playlist")
                                                }
                                            }
                                            if (canEditItems && isPlainOrder && songs.size > 1 && onMoveTrackInSpotify != null) {
                                                IconToggleButton(
                                                    checked = reorderMode,
                                                    onCheckedChange = { reorderMode = it },
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DragHandle,
                                                        contentDescription = "Reorder tracks",
                                                        tint = if (reorderMode) spotifyGreen else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                            if (songs.isNotEmpty() || shareUrl.isNotBlank()) {
                                                Box {
                                                    IconButton(onClick = { overflowExpanded = true }) {
                                                        Icon(LytrixIcons.Default.MoreVert, contentDescription = "More options")
                                                    }
                                                    DropdownMenu(
                                                        expanded = overflowExpanded,
                                                        onDismissRequest = { overflowExpanded = false },
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    ) {
                                                        if (songs.isNotEmpty() && onPlayNextAll != null) {
                                                            DropdownMenuItem(
                                                                text = { Text("Play next") },
                                                                leadingIcon = { Icon(LytrixIcons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                                                                onClick = {
                                                                    overflowExpanded = false
                                                                    onPlayNextAll(sortedSongs)
                                                                },
                                                            )
                                                        }
                                                        if (songs.isNotEmpty() && onAddToQueueAll != null) {
                                                            DropdownMenuItem(
                                                                text = { Text("Add to queue") },
                                                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = null) },
                                                                onClick = {
                                                                    overflowExpanded = false
                                                                    onAddToQueueAll(sortedSongs)
                                                                },
                                                            )
                                                        }
                                                        if (songs.isNotEmpty() && onCopyToLocalPlaylist != null) {
                                                            DropdownMenuItem(
                                                                text = { Text("Add to playlist") },
                                                                leadingIcon = { Icon(TablerIcons.Playlist, contentDescription = null) },
                                                                onClick = {
                                                                    overflowExpanded = false
                                                                    onCopyToLocalPlaylist(sortedSongs)
                                                                },
                                                            )
                                                        }
                                                        if (shareUrl.isNotBlank()) {
                                                            DropdownMenuItem(
                                                                text = { Text("Share Spotify link") },
                                                                leadingIcon = { Icon(LytrixIcons.Outlined.Share, contentDescription = null) },
                                                                onClick = {
                                                                    overflowExpanded = false
                                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                                        type = "text/plain"
                                                                        putExtra(Intent.EXTRA_TEXT, "$title - $subtitle\n$shareUrl")
                                                                    }
                                                                    context.startActivity(Intent.createChooser(intent, "Share"))
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    val isMediumHeader = this@BoxWithConstraints.maxWidth >= 600.dp
                                    Column(
                                        modifier = itemModifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        if (isMediumHeader) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(176.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = when {
                                                            isLikedCollection -> Icons.Rounded.Favorite
                                                            isAlbum -> LytrixIcons.Outlined.Album
                                                            else -> Icons.AutoMirrored.Filled.QueueMusic
                                                        },
                                                        contentDescription = null,
                                                        tint = if (isLikedCollection) spotifyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(64.dp),
                                                    )
                                                    if (displayArt.isNotBlank()) {
                                                        AsyncImage(
                                                            model = displayArt,
                                                            contentDescription = title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    CollectionInfoBody()
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        isLikedCollection -> Icons.Rounded.Favorite
                                                        isAlbum -> LytrixIcons.Outlined.Album
                                                        else -> Icons.AutoMirrored.Filled.QueueMusic
                                                    },
                                                    contentDescription = null,
                                                    tint = if (isLikedCollection) spotifyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(72.dp),
                                                )
                                                if (displayArt.isNotBlank()) {
                                                    AsyncImage(
                                                        model = displayArt,
                                                        contentDescription = title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(18.dp))
                                            CollectionInfoBody()
                                        }

                                        if (songs.isNotEmpty()) {
                                            Spacer(Modifier.height(14.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Button(
                                                    onClick = { onShufflePlay(sortedSongs) },
                                                    modifier = Modifier.weight(1f).height(44.dp),
                                                    shape = CircleShape,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                                    ),
                                                ) {
                                                    Icon(LytrixIcons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Shuffle", fontWeight = FontWeight.SemiBold)
                                                }
                                                FilledTonalButton(
                                                    onClick = { onPlayTrack(sortedSongs.first(), sortedSongs, 0) },
                                                    modifier = Modifier.weight(1f).height(44.dp),
                                                    shape = CircleShape,
                                                ) {
                                                    Icon(LytrixIcons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Play", fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                        }
                                    }
                                }
                            } else {
                                item(key = "sp_inline_search") {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("Filter in $title...") },
                                        singleLine = true,
                                        trailingIcon = {
                                            IconButton(onClick = {
                                                if (searchQuery.isNotEmpty()) searchQuery = ""
                                                else isSearchOpen = false
                                            }) {
                                                Icon(TablerIcons.X, contentDescription = "Close search")
                                            }
                                        },
                                        modifier = itemModifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    )
                                }
                            }

                            if (!errorMessage.isNullOrBlank() && songs.isEmpty()) {
                                item(key = "sp_error_state") {
                                    Column(
                                        modifier = itemModifier.padding(horizontal = 24.dp, vertical = 36.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = errorMessage,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        if (onRetry != null) {
                                            FilledTonalButton(onClick = onRetry, shape = CircleShape) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Retry")
                                            }
                                        }
                                    }
                                }
                            } else if (songs.isEmpty()) {
                                item(key = "sp_empty_state") {
                                    Column(
                                        modifier = itemModifier.padding(horizontal = 24.dp, vertical = 40.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Text(
                                            text = if (isAlbum) "No tracks found in this album" else "This Spotify playlist is empty",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        if (onRetry != null) {
                                            OutlinedButton(onClick = onRetry, shape = CircleShape) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Refresh")
                                            }
                                        }
                                    }
                                }
                            } else if (displayedSongs.isEmpty() && searchQuery.isNotBlank()) {
                                item(key = "sp_search_empty") {
                                    Box(
                                        modifier = itemModifier.padding(vertical = 36.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "No results found for \"${searchQuery.trim()}\"",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = displayedSongs,
                                    key = { index, song -> "${song.id}_${trackUids[song.id] ?: index}" },
                                ) { index, song ->
                                    val isCurrent = currentSong?.originalId == song.id || currentSong?.id?.toString() == song.id
                                    val isRowLiked = song.id in likedIds
                                    val isMissingTrack = song.id in missingTrackIds
                                    LytrixGroupedListItem(
                                        index = index,
                                        count = displayedSongs.size,
                                        isCurrent = isCurrent,
                                        modifier = itemModifier.padding(horizontal = 16.dp).alpha(if (isMissingTrack) 0.5f else 1f),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .combinedClickable(
                                                    onClick = { onPlayTrack(song, sortedSongs, index) },
                                                    onLongClick = { onTrackMenuClick(song) },
                                                )
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                AsyncImage(
                                                    model = song.imageUrl.ifBlank { displayArt },
                                                    contentDescription = song.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = song.name,
                                                    color = if (isCurrent) spotifyGreen else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (isCurrent && isPlaying) FontWeight.Bold else FontWeight.SemiBold,
                                                    fontSize = 15.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    if (isRowLiked) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Favorite,
                                                            contentDescription = null,
                                                            tint = spotifyGreen,
                                                            modifier = Modifier.size(12.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = if (isMissingTrack) {
                                                            "Not on YouTube Music • ${song.artist}"
                                                        } else {
                                                            song.artist
                                                        },
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 13.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            val rowUid = trackUids[song.id]
                                            if (reorderMode && rowUid != null && onMoveTrackInSpotify != null) {
                                                if (index > 0) {
                                                    IconButton(
                                                        onClick = {
                                                            val reordered = songs.toMutableList()
                                                            val item = reordered.removeAt(index)
                                                            reordered.add(index - 1, item)
                                                            val beforeUid = trackUids[reordered.getOrNull(index)?.id]
                                                            onMoveTrackInSpotify(rowUid, beforeUid, reordered)
                                                        },
                                                        modifier = Modifier.size(34.dp),
                                                    ) {
                                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                if (index < songs.lastIndex) {
                                                    IconButton(
                                                        onClick = {
                                                            val reordered = songs.toMutableList()
                                                            val item = reordered.removeAt(index)
                                                            reordered.add(index + 1, item)
                                                            val beforeUid = reordered.getOrNull(index + 2)?.id?.let { trackUids[it] }
                                                            onMoveTrackInSpotify(rowUid, beforeUid, reordered)
                                                        },
                                                        modifier = Modifier.size(34.dp),
                                                    ) {
                                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                if (onRemoveTrackFromSpotify != null) {
                                                    IconButton(
                                                        onClick = { onRemoveTrackFromSpotify(song, rowUid) },
                                                        modifier = Modifier.size(34.dp),
                                                    ) {
                                                        Icon(
                                                            TablerIcons.X,
                                                            contentDescription = "Remove from playlist",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            } else {
                                                IconButton(onClick = { onTrackMenuClick(song) }) {
                                                    Icon(
                                                        LytrixIcons.Default.MoreVert,
                                                        contentDescription = "More options",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "sp_bottom_spacer") {
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }

            // Sticky Top Bar matching Meld
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f)),
            ) {
                IconButton(
                    onClick = {
                        when {
                            isSearchOpen -> {
                                isSearchOpen = false
                                searchQuery = ""
                            }
                            reorderMode -> reorderMode = false
                            else -> onBack()
                        }
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp),
                ) {
                    Icon(LytrixIcons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }

                AnimatedVisibility(
                    visible = showCollapsedTitle && !isSearchOpen && !isLoading,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 56.dp, end = 56.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showEditDialog && onEditDetails != null) {
        var nameInput by remember(title) { mutableStateOf(title) }
        var descInput by remember(description) { mutableStateOf(description) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Edit Spotify playlist", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it },
                        label = { Text("Description") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nameInput.isNotBlank(),
                    onClick = {
                        showEditDialog = false
                        onEditDetails(nameInput.trim(), descInput.trim())
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteConfirm && onDeletePlaylist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Remove playlist from Spotify?", fontWeight = FontWeight.Bold) },
            text = { Text("\"$title\" will be removed from your Spotify Library.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeletePlaylist()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}
