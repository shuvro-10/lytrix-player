package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.screens.album.MetroAlbumScreen
import com.musicplayer.lytrix.ui.screens.album.MetroPlaylistScreen
import com.musicplayer.lytrix.ui.screens.album.MetroSaavnCollectionScreen
import com.musicplayer.lytrix.ui.screens.downloads.DownloadsScreen
import com.musicplayer.lytrix.ui.screens.profile.ProfileBottomSheet
import com.musicplayer.lytrix.ui.screens.rewards.requestDownloadWithAd

import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.ripple
import com.musicplayer.lytrix.ui.component.tactileSpringPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import com.musicplayer.lytrix.ui.library.*
import com.musicplayer.lytrix.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.musicplayer.lytrix.RetrofitInstance
import com.musicplayer.lytrix.model.JioSaavnSong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.musicplayer.lytrix.ui.screens.explore.DiscoverExploreTab
import com.musicplayer.lytrix.ui.screens.home.DiscoverHomeTab
import com.musicplayer.lytrix.ui.screens.library.DiscoverLibraryFilter
import com.musicplayer.lytrix.ui.screens.library.DiscoverLibraryTab
import com.musicplayer.lytrix.ui.screens.search.DiscoverSearchTab
import org.json.JSONObject
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.rounded.SwapHoriz
import compose.icons.TablerIcons
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.History
import compose.icons.tablericons.Playlist
import compose.icons.tablericons.Search
import compose.icons.tablericons.X


suspend fun fetchSongs(query: String, limit: Int = 30): List<JioSaavnSong> {
    val parsedSongs = mutableListOf<JioSaavnSong>()
    try {
        withContext(Dispatchers.IO) {
            val response = RetrofitInstance.api.searchSongs(query = query, limit = limit)
            var resultsArray: com.google.gson.JsonArray? = null
            if (response.has("data")) {
                val dataElem = response.get("data")
                if (dataElem.isJsonObject && dataElem.asJsonObject.has("results")) resultsArray = dataElem.asJsonObject.getAsJsonArray("results")
                else if (dataElem.isJsonArray) resultsArray = dataElem.asJsonArray
            } else if (response.has("results")) resultsArray = response.getAsJsonArray("results")
            if (resultsArray != null) {
                for (i in 0 until resultsArray.size()) {
                    try {
                        val songObj = resultsArray.get(i).asJsonObject
                        val id = if (songObj.has("id")) songObj.get("id").asString else ""
                        val name = when {
                            songObj.has("name") -> songObj.get("name").asString
                            songObj.has("title") -> songObj.get("title").asString
                            else -> "Unknown"
                        }.replace("&quot;", "\"").replace("&amp;", "&")
                        var artistName = "Unknown Artist"
                        if (songObj.has("primaryArtists") && songObj.get("primaryArtists").isJsonPrimitive) {
                            artistName = songObj.get("primaryArtists").asString
                        } else if (songObj.has("artists")) {
                            val artistsElement = songObj.get("artists")
                            if (artistsElement.isJsonObject && artistsElement.asJsonObject.has("primary") && artistsElement.asJsonObject.getAsJsonArray("primary").size() > 0) {
                                artistName = artistsElement.asJsonObject.getAsJsonArray("primary").get(0).asJsonObject.get("name").asString
                            } else if (artistsElement.isJsonPrimitive) {
                                artistName = artistsElement.asString
                            }
                        } else if (songObj.has("subtitle")) {
                            artistName = songObj.get("subtitle").asString
                        }
                        var imageUrl = ""
                        if (songObj.has("image") && songObj.get("image").isJsonArray) {
                            val imgArr = songObj.getAsJsonArray("image")
                            if (imgArr.size() > 0) {
                                val lastImg = imgArr.get(imgArr.size() - 1).asJsonObject
                                imageUrl = if (lastImg.has("url")) lastImg.get("url").asString else if (lastImg.has("link")) lastImg.get("link").asString else ""
                            }
                        } else if (songObj.has("image") && songObj.get("image").isJsonPrimitive) imageUrl = songObj.get("image").asString
                        var downloadUrl = ""
                        if (songObj.has("downloadUrl") && songObj.get("downloadUrl").isJsonArray) {
                            val dlArr = songObj.getAsJsonArray("downloadUrl")
                            if (dlArr.size() > 0) {
                                val lastDl = dlArr.get(dlArr.size() - 1).asJsonObject
                                downloadUrl = if (lastDl.has("url")) lastDl.get("url").asString else if (lastDl.has("link")) lastDl.get("link").asString else ""
                            }
                        } else if (songObj.has("downloadUrl") && songObj.get("downloadUrl").isJsonPrimitive) downloadUrl = songObj.get("downloadUrl").asString
                        else if (songObj.has("media_url")) downloadUrl = songObj.get("media_url").asString
                        if (id.isNotBlank()) parsedSongs.add(JioSaavnSong(id, name, artistName, imageUrl, downloadUrl))
                    } catch (e: Exception) { continue }
                }
            }
        }
    } catch (e: Exception) { e.printStackTrace() }
    return parsedSongs
}
suspend fun fetchPodcastsSafely(query: String): List<com.musicplayer.lytrix.PodcastEpisode> {
    val parsedEpisodes = mutableListOf<com.musicplayer.lytrix.PodcastEpisode>()
    try {
        withContext(Dispatchers.IO) {
            val response = RetrofitInstance.podcastApi.searchPodcastsRaw(query)
            if (response.has("results") && response.get("results").isJsonArray) {
                val resultsArray = response.getAsJsonArray("results")
                for (i in 0 until resultsArray.size()) {
                    try {
                        val epObj = resultsArray.get(i).asJsonObject
                        val id = if (epObj.has("trackId") && !epObj.get("trackId").isJsonNull) epObj.get("trackId").asString else System.currentTimeMillis().toString()
                        val title = if (epObj.has("trackName") && !epObj.get("trackName").isJsonNull) epObj.get("trackName").asString else "Unknown Episode"
                        val audio = if (epObj.has("episodeUrl") && !epObj.get("episodeUrl").isJsonNull) epObj.get("episodeUrl").asString else ""
                        var image = ""
                        if (epObj.has("artworkUrl600") && !epObj.get("artworkUrl600").isJsonNull) image = epObj.get("artworkUrl600").asString
                        else if (epObj.has("artworkUrl100") && !epObj.get("artworkUrl100").isJsonNull) image = epObj.get("artworkUrl100").asString
                        val durationSec = if (epObj.has("trackTimeMillis") && !epObj.get("trackTimeMillis").isJsonNull) epObj.get("trackTimeMillis").asInt / 1000 else 0
                        val publisher = if (epObj.has("collectionName") && !epObj.get("collectionName").isJsonNull) epObj.get("collectionName").asString else "Unknown Publisher"
                        if (audio.isNotBlank()) parsedEpisodes.add(com.musicplayer.lytrix.PodcastEpisode(id, title, audio, image, durationSec, com.musicplayer.lytrix.PodcastInfo(publisher)))
                    } catch (e: Exception) { continue }
                }
            }
        }
    } catch (e: Exception) { e.printStackTrace() }
    return parsedEpisodes
}

// ==========================================

// 🔥 Dedicated Search Screen (ArchiveToon Style)

// ==========================================
@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun SearchScreen(
    viewModel: PlayerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onSongMoreClick: (JioSaavnSong) -> Unit,
    onPlaylistMoreClick: (PlayerViewModel.YtMusicTrack) -> Unit,
    onOpenSpotifyCard: (com.musicplayer.lytrix.spotify.SpotifyCatalogCard) -> Unit = {},
    onLongClickSpotifyCard: (com.musicplayer.lytrix.spotify.SpotifyCatalogCard) -> Unit = {},
    onOpenSpotifySettings: () -> Unit = {},
) {
    val context = LocalContext.current
    val bgColor = MaterialTheme.colorScheme.background
    val cardBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val accentColor = MaterialTheme.colorScheme.primary
    val onBgColor = MaterialTheme.colorScheme.onBackground
    var searchQuery by remember { mutableStateOf(viewModel.searchQuery.value) }
    var globalSearchSource by remember { mutableStateOf("YouTube Music") }
    var showGlobalSearchFilter by remember { mutableStateOf(false) }
    var currentSearchTab by remember { mutableStateOf(if (viewModel.searchQuery.value.isNotBlank()) "SEARCH_RESULTS" else "YT_SUGGESTIONS") }
    var searchFilterContext by remember { mutableStateOf("All") }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    BackHandler {
        if (currentSearchTab == "SEARCH_RESULTS" || searchQuery.isNotBlank()) {
            searchQuery = ""
            viewModel.setSearchQuery("")
            currentSearchTab = "YT_SUGGESTIONS"
            keyboardController?.hide()
        } else {
            viewModel.setSearchQuery("")
            keyboardController?.hide()
            onNavigateBack()
        }
    }
    LaunchedEffect(Unit) {
        viewModel.loadSearchHistory(context)
        kotlinx.coroutines.delay(100)

        // 🔥 ম্যাজিক: যদি আগে থেকেই গানের নাম থাকে, তবে কীবোর্ড ওপেন করবে না!
        if (searchQuery.isBlank()) {
            focusRequester.requestFocus()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Meld-style pill SearchBar with comfortable vertical breathing room above filter chips
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(54.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        viewModel.setSearchQuery("")
                        onNavigateBack()
                    }) {
                        Icon(
                            imageVector = com.musicplayer.lytrix.ui.icons.LytrixIcons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = onBgColor,
                        )
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            viewModel.setSearchQuery(it)
                            if (it.trim().length > 1 && globalSearchSource == "YouTube Music") {
                                viewModel.fetchSearchSuggestions(it.trim())
                            }
                            if (currentSearchTab != "YT_SUGGESTIONS") {
                                currentSearchTab = "YT_SUGGESTIONS"
                            }
                        },
                        modifier = Modifier.weight(1f).focusRequester(focusRequester),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = onBgColor, fontSize = 15.5.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(accentColor),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onSearch = {
                                if (searchQuery.trim().isNotEmpty()) {
                                    if (globalSearchSource == "YouTube Music" && searchQuery.trim().length > 2) {
                                        viewModel.prepareInnerTubeSearch()
                                    }
                                    viewModel.saveSearchQuery(context, searchQuery.trim())
                                    keyboardController?.hide()
                                    currentSearchTab = "SEARCH_RESULTS"
                                }
                            }
                        ),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search $globalSearchSource...",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            viewModel.setSearchQuery("")
                            currentSearchTab = "YT_SUGGESTIONS"
                        }) {
                            Icon(
                                imageVector = TablerIcons.X,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { showGlobalSearchFilter = true }) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter",
                                tint = if (globalSearchSource == "Spotify") Color(0xFF1DB954) else accentColor,
                            )
                        }
                        DropdownMenu(expanded = showGlobalSearchFilter, onDismissRequest = { showGlobalSearchFilter = false }, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            DropdownMenuItem(text = { Text("YouTube Music", color = if (globalSearchSource == "YouTube Music") accentColor else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "YouTube Music"; showGlobalSearchFilter = false })
                            DropdownMenuItem(text = { Text("Spotify", color = if (globalSearchSource == "Spotify") Color(0xFF1DB954) else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "Spotify"; showGlobalSearchFilter = false })
                            DropdownMenuItem(text = { Text("JioSaavn", color = if (globalSearchSource == "JioSaavn") accentColor else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "JioSaavn"; showGlobalSearchFilter = false })
                            DropdownMenuItem(text = { Text("Podcasts", color = if (globalSearchSource == "Podcasts") accentColor else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "Podcasts"; showGlobalSearchFilter = false })
                            DropdownMenuItem(text = { Text("Audiobooks", color = if (globalSearchSource == "Audiobooks") accentColor else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "Audiobooks"; showGlobalSearchFilter = false })
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            when (currentSearchTab) {
                "YT_SUGGESTIONS" -> {
                    val suggestions by viewModel.searchSuggestions.collectAsState()
                    val history by viewModel.searchHistory.collectAsState()
                    val searchHistoryClearedAt by viewModel.searchHistoryClearedAt.collectAsState()
                    val onlineHistoryDao = remember { com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).onlineHistoryDao() }
                    val allOnlineHistory by onlineHistoryDao.getAllOnlineHistory().collectAsState(initial = emptyList())
                    val recentPlayedCards = remember(allOnlineHistory, searchHistoryClearedAt) {
                        allOnlineHistory
                            .filter { it.timestamp > searchHistoryClearedAt }
                            .distinctBy { it.songId }
                            .take(12)
                            .map { h ->
                                JioSaavnSong(
                                    id = h.songId,
                                    name = h.title,
                                    artist = h.artist,
                                    imageUrl = h.imageUrl,
                                    downloadUrl = h.uriString,
                                )
                            }
                    }
                    val filteredHistory = if (searchQuery.isNotBlank()) {
                        history.filter { it.contains(searchQuery, ignoreCase = true) }
                    } else {
                        history
                    }
                    var confirmClearSearchHistory by remember { mutableStateOf(false) }
                    if (confirmClearSearchHistory) {
                        AlertDialog(
                            onDismissRequest = { confirmClearSearchHistory = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            title = { Text("Clear recent searches?") },
                            text = { Text("Remove all recent search queries from history?") },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.clearSearchHistory(context)
                                    confirmClearSearchHistory = false
                                }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmClearSearchHistory = false }) { Text("Cancel") }
                            },
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 120.dp),
                    ) {
                        if (searchQuery.isBlank() && recentPlayedCards.isNotEmpty()) {
                            item(key = "recent_played_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Recent from searches",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            item(key = "recent_played_carousel") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    items(recentPlayedCards, key = { "rec_${it.id}" }) { song ->
                                        Column(
                                            modifier = Modifier
                                                .width(128.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        keyboardController?.hide()
                                                        viewModel.playOnlineSongWithAd(context, song, recentPlayedCards)
                                                    },
                                                    onLongClick = { onSongMoreClick(song) },
                                                )
                                                .padding(4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(120.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                AsyncImage(
                                                    model = song.imageUrl,
                                                    contentDescription = song.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = song.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = song.artist,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                        if (searchQuery.isNotBlank() && globalSearchSource != "YouTube Music") {
                            item(key = "direct_source_search") {
                                val trimmed = searchQuery.trim()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            viewModel.saveSearchQuery(context, trimmed)
                                            keyboardController?.hide()
                                            currentSearchTab = "SEARCH_RESULTS"
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = TablerIcons.Search,
                                        contentDescription = null,
                                        tint = if (globalSearchSource == "Spotify") Color(0xFF1DB954) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = "Search \"$trimmed\" on $globalSearchSource",
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (filteredHistory.isNotEmpty()) {
                            item(key = "recent_searches_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Recent searches",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { confirmClearSearchHistory = true }) {
                                        Icon(
                                            imageVector = TablerIcons.X,
                                            contentDescription = "Clear search history",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            items(filteredHistory, key = { "hist_$it" }) { text ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (globalSearchSource == "YouTube Music" && text.trim().length > 2) {
                                                viewModel.prepareInnerTubeSearch()
                                            }
                                            searchQuery = text
                                            viewModel.saveSearchQuery(context, text)
                                            keyboardController?.hide()
                                            currentSearchTab = "SEARCH_RESULTS"
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = TablerIcons.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = text,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { viewModel.removeSearchQuery(context, text) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = TablerIcons.X,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            searchQuery = text
                                            viewModel.setSearchQuery(text)
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.Icons.Rounded.NorthWest,
                                            contentDescription = "Insert query",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (suggestions.isNotEmpty() && searchQuery.isNotBlank() && globalSearchSource == "YouTube Music") {
                            item(key = "suggestions_header") {
                                Text(
                                    text = "Suggestions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp),
                                )
                            }
                            items(suggestions, key = { "sug_$it" }) { text ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (text.trim().length > 2) {
                                                viewModel.prepareInnerTubeSearch()
                                            }
                                            searchQuery = text
                                            viewModel.saveSearchQuery(context, text)
                                            keyboardController?.hide()
                                            currentSearchTab = "SEARCH_RESULTS"
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = TablerIcons.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = text,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            searchQuery = text
                                            viewModel.setSearchQuery(text)
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.Icons.Rounded.NorthWest,
                                            contentDescription = "Insert suggestion",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        } else if (searchQuery.isBlank() && recentPlayedCards.isEmpty() && filteredHistory.isEmpty()) {
                            item(key = "start_typing") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Start typing to search",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 15.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                "SEARCH_RESULTS" -> {
                    var localJioResults by remember { mutableStateOf<List<JioSaavnSong>>(emptyList()) }
                    var localPodcastResults by remember { mutableStateOf<List<com.musicplayer.lytrix.PodcastEpisode>>(emptyList()) }
                    var spotifyCatalog by remember { mutableStateOf(com.musicplayer.lytrix.spotify.SpotifySearchCatalog()) }
                    val spotifyPrefs = remember { com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.getInstance(context) }
                    val isSpotifyConnected by spotifyPrefs.isLoggedIn.collectAsState(initial = false)
                    val activePlaybackSong by viewModel.currentSong.collectAsState()
                    val isPlaybackPlaying by viewModel.isPlaying.collectAsState()
                    var isLocalSearching by remember { mutableStateOf(false) }
                    var lastCompletedLocalKey by remember { mutableStateOf("") }
                    val innerTubeResults by viewModel.innerTubeSearchResults.collectAsState()
                    val isSearchingInnerTube by viewModel.isSearchingInnerTube.collectAsState()
                    val lastCompletedYtKey by viewModel.lastCompletedInnerTubeSearchKey.collectAsState()
                    var previousYtQuery by remember { mutableStateOf("") }
                    val trimmedYtQuery = searchQuery.trim()
                    val currentYtSearchKey = "$trimmedYtQuery|$searchFilterContext"
                    val currentLocalSearchKey = "$trimmedYtQuery|$globalSearchSource"
                    val isYtPendingRender = globalSearchSource == "YouTube Music" &&
                        trimmedYtQuery.length > 2 &&
                        (isSearchingInnerTube || lastCompletedYtKey != currentYtSearchKey)
                    val isLocalPendingRender = globalSearchSource != "YouTube Music" &&
                        trimmedYtQuery.length > 2 &&
                        (isLocalSearching || lastCompletedLocalKey != currentLocalSearchKey)
                    LaunchedEffect(searchQuery, globalSearchSource, searchFilterContext) {
                        val trimmed = searchQuery.trim()
                        if (trimmed.length > 2) {
                            if (globalSearchSource == "YouTube Music") {
                                val debounceMs = if (trimmed != previousYtQuery && previousYtQuery.isNotEmpty()) 400L else 0L
                                previousYtQuery = trimmed
                                viewModel.searchInnerTube(trimmed, searchFilterContext, debounceMs = debounceMs)
                            } else {
                                isLocalSearching = true
                                try {
                                    kotlinx.coroutines.delay(500)
                                    if (globalSearchSource == "JioSaavn") localJioResults = fetchSongs(trimmed, 30)
                                    else if (globalSearchSource == "Spotify") spotifyCatalog = com.musicplayer.lytrix.spotify.SpotifyRepository.searchCatalog(context, trimmed)
                                    else if (globalSearchSource == "Podcasts") localPodcastResults = fetchPodcastsSafely(trimmed)
                                    else if (globalSearchSource == "Audiobooks") localPodcastResults = fetchPodcastsSafely("$trimmed audiobook")
                                } finally {
                                    lastCompletedLocalKey = "$trimmed|$globalSearchSource"
                                    isLocalSearching = false
                                }
                            }
                        }
                    }
                    if (globalSearchSource == "YouTube Music") {
                        val searchChips = listOf("All", "Songs", "Videos", "Albums", "Artists", "Featured Playlists", "Community playlists", "Podcasts", "Episodes", "Profiles")
                        LazyRow(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(searchChips) { chip ->
                                val isSelected = searchFilterContext == chip
                                val isDark = LocalIsDarkTheme.current
                                val chipBg = if (isSelected) {
                                    if (isDark) Color.White else MaterialTheme.colorScheme.primary
                                } else {
                                    if (isDark) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                                val chipBorderModifier = if (!isSelected) {
                                    Modifier.border(
                                        1.dp,
                                        if (isDark) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        RoundedCornerShape(24.dp)
                                    )
                                } else Modifier
                                val chipTextColor = if (isSelected) {
                                    if (isDark) Color.Black else MaterialTheme.colorScheme.onPrimary
                                } else {
                                    if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
                                }
                                Box(modifier = Modifier.clip(RoundedCornerShape(24.dp)).background(chipBg)
                                    .then(chipBorderModifier)
                                    .clickable {
                                        if (!isSelected) {
                                            if (searchQuery.trim().length > 2) {
                                                viewModel.prepareInnerTubeSearch()
                                            }
                                            searchFilterContext = chip
                                        }
                                    }.padding(horizontal = 16.dp, vertical = 8.dp)
                                ) { Text(text = chip, color = chipTextColor, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                        }
                        if (isYtPendingRender) {
                            LytrixSongListShimmer()
                        } else if (innerTubeResults.all { it.tracks.isEmpty() }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Text(
                                    text = if (searchQuery.trim().length <= 2) "Type more characters to search"
                                    else "No results found for \"${searchQuery.trim()}\"",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp
                                )
                            }
                        } else {
                            val allSearchQueue = remember(innerTubeResults) {
                                filterQueueableYtSongs(innerTubeResults.flatMap { it.tracks })
                            }
                            val filteredTabQueue = remember(innerTubeResults) {
                                filterQueueableYtSongs(innerTubeResults.firstOrNull()?.tracks ?: emptyList())
                            }
                            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomListPadding)) {
                                if (searchFilterContext == "All") {
                                    val ads = BannerCounter("search")
                                    innerTubeResults.forEach { section ->
                                        val isVerticalSection = section.title.equals("Top results", ignoreCase = true) || section.title.equals("Songs", ignoreCase = true) || section.title.equals("Videos", ignoreCase = true) || section.title.equals("Episodes", ignoreCase = true)
                                        if (isVerticalSection) {
                                            item {
                                                Text(text = section.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp))
                                            }
                                            section.tracks.forEach { track ->
                                                rowWithBanner(ads) {
                                                    val kind = classifyYtTrack(track)
                                                    val isArtist = kind == YtTrackKind.ARTIST_OR_PROFILE
                                                    val isContainer = kind == YtTrackKind.ALBUM || kind == YtTrackKind.PLAYLIST || kind == YtTrackKind.PODCAST
                                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                                        SearchSongListItem(
                                                            title = track.title,
                                                            artist = track.artist,
                                                            playCount = track.playCount,
                                                            thumbnailUrl = track.thumbnailUrl ?: "",
                                                            isCircleShape = isArtist,
                                                            trackId = track.id,
                                                            explicit = track.explicit,
                                                            showMoreButton = !isContainer && !isArtist,
                                                            viewModel = viewModel,
                                                            onClick = {
                                                                handleSearchYtTrackClick(
                                                                    track = track,
                                                                    queueCandidates = allSearchQueue,
                                                                    viewModel = viewModel,
                                                                    context = context,
                                                                    onNavigateToArtist = onNavigateToArtist
                                                                )
                                                            },
                                                            onMoreClick = {
                                                                if (isContainer) onPlaylistMoreClick(track)
                                                                else {
                                                                    val isEp = kind == YtTrackKind.EPISODE || searchFilterContext == "Episodes" || section.title.equals("Episodes", ignoreCase = true)
                                                                    val albumTag = if (isEp) "Podcast" else null
                                                                    onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                                                                }
                                                            },
                                                            onLongClick = {
                                                                if (isContainer) onPlaylistMoreClick(track)
                                                                else if (!isArtist) {
                                                                    val isEp = kind == YtTrackKind.EPISODE || searchFilterContext == "Episodes" || section.title.equals("Episodes", ignoreCase = true)
                                                                    val albumTag = if (isEp) "Podcast" else null
                                                                    onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            rowWithBanner(ads) {
                                                SearchHorizontalSection(title = section.title, tracks = section.tracks, viewModel = viewModel, onNavigateToArtist = onNavigateToArtist, onSongMoreClick = onSongMoreClick, onPlaylistMoreClick = onPlaylistMoreClick, queueTracksOverride = allSearchQueue)
                                            }
                                        }
                                    }
                                } else {
                                    val tracks = innerTubeResults.firstOrNull()?.tracks ?: emptyList()
                                    itemsWithBanner(tracks, "search") { track ->
                                        val kind = classifyYtTrack(track)
                                        val isArtist = kind == YtTrackKind.ARTIST_OR_PROFILE
                                        val isContainer = kind == YtTrackKind.ALBUM || kind == YtTrackKind.PLAYLIST || kind == YtTrackKind.PODCAST
                                        SearchSongListItem(
                                            title = track.title,
                                            artist = track.artist,
                                            playCount = track.playCount,
                                            thumbnailUrl = track.thumbnailUrl ?: "",
                                            isCircleShape = isArtist,
                                            trackId = track.id,
                                            explicit = track.explicit,
                                            showMoreButton = !isContainer && !isArtist,
                                            viewModel = viewModel,
                                            onClick = {
                                                handleSearchYtTrackClick(
                                                    track = track,
                                                    queueCandidates = filteredTabQueue,
                                                    viewModel = viewModel,
                                                    context = context,
                                                    onNavigateToArtist = onNavigateToArtist
                                                )
                                            },
                                            onMoreClick = {
                                                if (isContainer) onPlaylistMoreClick(track)
                                                else {
                                                    val isEp = kind == YtTrackKind.EPISODE || searchFilterContext == "Episodes"
                                                    val albumTag = if (isEp) "Podcast" else null
                                                    onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                                                }
                                            },
                                            onLongClick = {
                                                if (isContainer) onPlaylistMoreClick(track)
                                                else if (!isArtist) {
                                                    val isEp = kind == YtTrackKind.EPISODE || searchFilterContext == "Episodes"
                                                    val albumTag = if (isEp) "Podcast" else null
                                                    onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else if (globalSearchSource == "Spotify") {
                        com.musicplayer.lytrix.ui.screens.spotify.SpotifySearchResultsContent(
                            searchQuery = searchQuery,
                            isLoggedIn = isSpotifyConnected,
                            isLoading = isLocalPendingRender,
                            catalog = spotifyCatalog,
                            activeSongId = activePlaybackSong?.originalId,
                            isPlaying = isPlaybackPlaying,
                            bottomListPadding = bottomListPadding,
                            onLoginClick = onOpenSpotifySettings,
                            onTrackClick = { song, list -> viewModel.playOnlineSongWithAd(context, song, list) },
                            onTrackMoreClick = onSongMoreClick,
                            onCardClick = onOpenSpotifyCard,
                            onCardLongClick = onLongClickSpotifyCard,
                        )
                    } else {
                        if (isLocalPendingRender) {
                            LytrixSongListShimmer()
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomListPadding)) {
                                if (globalSearchSource == "JioSaavn") {
                                    itemsWithBanner(localJioResults, "search") { song ->
                                        PremiumOnlineSongItem(song = song, onBgColor = onBgColor, cardBgColor = cardBgColor, onClick = { viewModel.playOnlineSongWithAd(context, song, localJioResults) }, onMoreClick = { onSongMoreClick(song) })
                                    }
                                } else {
                                    itemsWithBanner(localPodcastResults, "search") { ep ->
                                        val isAbSearch = globalSearchSource == "Audiobooks"
                                        val epId = ep.id.orEmpty()
                                        var isEpLiked by remember(epId, isAbSearch) {
                                            mutableStateOf(
                                                if (epId.isBlank()) false
                                                else {
                                                    val pName = if (isAbSearch) "online_liked_audiobooks" else "online_liked_podcasts"
                                                    context.getSharedPreferences(pName, Context.MODE_PRIVATE)
                                                        .getStringSet("liked_ids", emptySet())?.contains(epId) == true
                                                }
                                            )
                                        }
                                        PodcastEpisodeItem(
                                            episode = ep,
                                            isLiked = isEpLiked,
                                            isDownloadedView = false,
                                            onBgColor = onBgColor,
                                            cardBgColor = cardBgColor,
                                            onClick = {
                                                if (isAbSearch) viewModel.playAudiobookWithAd(context, ep, localPodcastResults)
                                                else viewModel.playPodcastWithAd(context, ep, localPodcastResults)
                                            },
                                            onLikeClick = {
                                                if (isAbSearch) toggleAudiobookFavorite(context, ep)
                                                else togglePodcastFavorite(context, ep)
                                                isEpLiked = !isEpLiked
                                            },
                                            onDownloadClick = {
                                                if (isAbSearch) downloadAudiobookSecurely(context, ep)
                                                else downloadPodcastSecurely(context, ep)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable

private fun VerticalYtSongListSection(
    title: String,
    tracks: List<PlayerViewModel.YtMusicTrack>,
    viewModel: PlayerViewModel,
    onBgColor: Color,
    context: Context,
    subtitle: String? = null,
    iconUrl: String? = null,
    artistId: String? = null,
    onNavigateToArtist: (String) -> Unit = {},
    onMoreClick: (PlayerViewModel.YtMusicTrack) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).clickable(enabled = artistId != null) { artistId?.let { onNavigateToArtist(it) } }) {
            if (iconUrl != null) {
                coil.compose.AsyncImage(
                    model = iconUrl,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                if (subtitle != null) {
                    Text(text = subtitle, color = onBgColor.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
                }
                Text(text = title, color = onBgColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            androidx.compose.material3.OutlinedButton(
                onClick = { 
                    if (tracks.isNotEmpty()) {
                        viewModel.playLytrixPlaylistWithAd(tracks, 0, context)
                    }
                },
                border = androidx.compose.foundation.BorderStroke(1.dp, onBgColor.copy(alpha = 0.5f)),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
            ) {
                Text(text = "Play all", color = onBgColor, fontSize = 12.sp)
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(tracks.chunked(4), key = { chunk -> chunk.joinToString(",") { it.id } }) { chunk ->
                Column(modifier = Modifier.animateItem().width(320.dp)) {
                    chunk.forEach { track ->
                        SearchSongListItem(
                            title = track.title,
                            artist = track.artist,
                            playCount = track.playCount,
                            thumbnailUrl = track.thumbnailUrl ?: "",
                            trackId = track.id,
                            explicit = track.explicit,
                            viewModel = viewModel,
                            onClick = {
                                viewModel.playLytrixPlaylistWithAd(tracks, tracks.indexOf(track).takeIf { it >= 0 } ?: 0, context)
                            },
                            onMoreClick = { onMoreClick(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable

private fun SearchSongListItem(
    title: String,
    artist: String,
    playCount: String,
    thumbnailUrl: String,
    isCircleShape: Boolean = false,
    trackId: String = "",
    explicit: Boolean = false,
    showMoreButton: Boolean = true,
    viewModel: PlayerViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val subtitleText = if (playCount.isNotBlank()) "$artist • $playCount" else artist
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .bouncePress()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val curPlayingSong = viewModel.currentSong.collectAsState().value
        val isCurPlaying = viewModel.isPlaying.collectAsState().value
        val videoIdFromThumb = if (thumbnailUrl.contains("ytimg.com/vi/")) {
            thumbnailUrl.substringAfter("vi/").substringBefore("/")
        } else ""
        val isThisSongActive = curPlayingSong != null && (
            (trackId.isNotBlank() && (
                curPlayingSong.originalId == trackId ||
                curPlayingSong.id.toString() == trackId ||
                curPlayingSong.uriString.contains(trackId)
            )) ||
            (videoIdFromThumb.isNotBlank() && (
                curPlayingSong.originalId == videoIdFromThumb ||
                curPlayingSong.uriString.contains(videoIdFromThumb)
            )) ||
            (trackId.isBlank() && curPlayingSong.title.equals(title, ignoreCase = true) && (
                artist.isBlank() || curPlayingSong.artist.isBlank() ||
                curPlayingSong.artist.equals(artist, ignoreCase = true)
            ))
        )
        val thumbContext = LocalContext.current
        val thumbRequest = remember(thumbnailUrl) {
            coil.request.ImageRequest.Builder(thumbContext)
                .data(thumbnailUrl)
                .size(226)
                .crossfade(true)
                .build()
        }
        Box(modifier = Modifier.size(52.dp).clip(if (isCircleShape) CircleShape else RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            AsyncImage(model = thumbRequest, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (isThisSongActive) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    LytrixEqualizerWaves(isPlaying = isCurPlaying, barColor = Color.White, maxHeight = 16.dp, barWidth = 3.dp, spacing = 2.dp)
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (explicit) {
                    LytrixExplicitBadge(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(text = subtitleText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (showMoreButton) {
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private enum class YtTrackKind {
    SONG_OR_VIDEO,
    EPISODE,
    PODCAST,
    ALBUM,
    ARTIST_OR_PROFILE,
    PLAYLIST
}

private fun classifyYtTrack(track: PlayerViewModel.YtMusicTrack): YtTrackKind {
    val type = track.itemType.trim()
    if (type.equals("Episode", ignoreCase = true)) return YtTrackKind.EPISODE
    if (type.equals("Podcast", ignoreCase = true)) return YtTrackKind.PODCAST
    if (type.equals("Album", ignoreCase = true)) return YtTrackKind.ALBUM
    if (type.equals("Artist", ignoreCase = true) || type.equals("Profile", ignoreCase = true)) {
        return YtTrackKind.ARTIST_OR_PROFILE
    }
    if (type.equals("Playlist", ignoreCase = true)) return YtTrackKind.PLAYLIST
    if (type.equals("Song", ignoreCase = true) || type.equals("Video", ignoreCase = true)) {
        return YtTrackKind.SONG_OR_VIDEO
    }

    return when {
        track.id.startsWith("MPSP") || track.artist.startsWith("Podcast", ignoreCase = true) -> YtTrackKind.PODCAST
        track.artist.contains("Album", ignoreCase = true) -> YtTrackKind.ALBUM
        track.artist.contains("Artist", ignoreCase = true) || track.artist.contains("Profile", ignoreCase = true) -> YtTrackKind.ARTIST_OR_PROFILE
        track.artist.contains("Playlist", ignoreCase = true) || track.artist.contains("Station", ignoreCase = true) -> YtTrackKind.PLAYLIST
        else -> YtTrackKind.SONG_OR_VIDEO
    }
}

private fun filterQueueableYtSongs(tracks: List<PlayerViewModel.YtMusicTrack>): List<PlayerViewModel.YtMusicTrack> {
    return tracks
        .filter {
            val kind = classifyYtTrack(it)
            it.id.isNotBlank() && (kind == YtTrackKind.SONG_OR_VIDEO || kind == YtTrackKind.EPISODE)
        }
        .distinctBy { it.id }
}

private fun handleSearchYtTrackClick(
    track: PlayerViewModel.YtMusicTrack,
    queueCandidates: List<PlayerViewModel.YtMusicTrack>,
    viewModel: PlayerViewModel,
    context: Context,
    onNavigateToArtist: (String) -> Unit
) {
    when (val kind = classifyYtTrack(track)) {
        YtTrackKind.ARTIST_OR_PROFILE -> {
            onNavigateToArtist(track.id)
        }
        YtTrackKind.ALBUM, YtTrackKind.PODCAST, YtTrackKind.PLAYLIST -> {
            com.musicplayer.lytrix.ui.globalActiveYtCover = track.thumbnailUrl ?: ""
            val type = when (kind) {
                YtTrackKind.ALBUM -> "Album"
                YtTrackKind.PODCAST -> "Podcast"
                else -> "Playlist"
            }
            viewModel.loadYtPlaylistDetails(track.id, type, track.title)
        }
        YtTrackKind.EPISODE, YtTrackKind.SONG_OR_VIDEO -> {
            val songsOnly = filterQueueableYtSongs(queueCandidates)
            val safeIndex = songsOnly.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
            viewModel.playLytrixPlaylistWithAd(
                songsOnly.ifEmpty { listOf(track) },
                safeIndex,
                context,
                albumTitle = "YouTube Music"
            )
        }
    }
}

@Composable
private fun SearchHorizontalSection(
    title: String,
    tracks: List<PlayerViewModel.YtMusicTrack>,
    viewModel: PlayerViewModel,
    onNavigateToArtist: (String) -> Unit,
    onSongMoreClick: (JioSaavnSong) -> Unit,
    onPlaylistMoreClick: (PlayerViewModel.YtMusicTrack) -> Unit,
    queueTracksOverride: List<PlayerViewModel.YtMusicTrack>? = null
) {
    val context = LocalContext.current
    val sectionQueue = remember(tracks, queueTracksOverride) {
        queueTracksOverride ?: filterQueueableYtSongs(tracks)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(text = title, color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(tracks) { track ->
                val kind = classifyYtTrack(track)
                val isArtist = kind == YtTrackKind.ARTIST_OR_PROFILE
                val isPlaylistOrAlbum = kind != YtTrackKind.SONG_OR_VIDEO && kind != YtTrackKind.EPISODE
                val curPlayingSong = viewModel.currentSong.collectAsState().value
                val isCurPlaying = viewModel.isPlaying.collectAsState().value
                val isThisSongActive = !isPlaylistOrAlbum && curPlayingSong != null && (
                    (track.id.isNotBlank() && (
                        curPlayingSong.originalId == track.id ||
                        curPlayingSong.id.toString() == track.id ||
                        curPlayingSong.uriString.contains(track.id)
                    )) ||
                    (curPlayingSong.title.equals(track.title, ignoreCase = true) && curPlayingSong.artist.equals(track.artist, ignoreCase = true))
                )
                val subtitleText = if (track.playCount.isNotBlank()) "${track.artist} • ${track.playCount}" else track.artist
                Column(modifier = Modifier.width(135.dp)) {
                    Box(modifier = Modifier.size(135.dp).clip(if (isArtist) CircleShape else RoundedCornerShape(12.dp)).combinedClickable(
                        onClick = {
                            handleSearchYtTrackClick(
                                track = track,
                                queueCandidates = sectionQueue,
                                viewModel = viewModel,
                                context = context,
                                onNavigateToArtist = onNavigateToArtist
                            )
                        },
                        onLongClick = {
                            if (isPlaylistOrAlbum) {
                                onPlaylistMoreClick(track)
                            } else if (!isArtist) {
                                val albumTag = if (kind == YtTrackKind.EPISODE) "Podcast" else null
                                onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                            }
                        }
                    )) {
                        val cardThumbRequest = remember(track.thumbnailUrl) {
                            coil.request.ImageRequest.Builder(context)
                                .data(track.thumbnailUrl)
                                .size(544)
                                .crossfade(true)
                                .build()
                        }
                        AsyncImage(model = cardThumbRequest, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (isThisSongActive) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                LytrixEqualizerWaves(isPlaying = isCurPlaying, barColor = Color.White, maxHeight = 24.dp, barWidth = 4.dp, spacing = 3.dp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = track.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = subtitleText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
