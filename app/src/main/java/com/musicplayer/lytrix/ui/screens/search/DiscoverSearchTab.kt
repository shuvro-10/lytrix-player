package com.musicplayer.lytrix.ui.screens.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.ui.HorizontalYtMusicSection
import com.musicplayer.lytrix.ui.LytrixHorizontalCardSectionShimmer
import com.musicplayer.lytrix.ui.SimpMoodCategoryCard
import com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay
import com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActive
import com.musicplayer.lytrix.ui.shimmer
import com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay

@Composable
fun DiscoverSearchTab(
    viewModel: PlayerViewModel,
    selectedExploreCategoryName: String?,
    onSelectExploreCategoryName: (String?) -> Unit,
    onOpenSearchOverlay: () -> Unit,
    onBgColor: Color,
    bottomListPadding: Dp,
    onOpenYtPlaylistSheet: (PlayerViewModel.YtMusicTrack, String) -> Unit,
    onOpenSongSheet: (JioSaavnSong) -> Unit,
) {
    val explorePageMoods by viewModel.explorePageMoods.collectAsState()
    val exploreMoodSections by viewModel.exploreMoodSections.collectAsState()
    val moodArtworks by viewModel.moodArtworks.collectAsState()
    val exploreCategoryPlaylists by viewModel.exploreCategoryPlaylists.collectAsState()

    val searchPlaceholders = remember {
        listOf(
            "Search for music...",
            "Search for playlists...",
            "Search for artists...",
            "Search for albums...",
            "Search for podcasts...",
            "Search for moods & genres...",
        )
    }
    var placeholderIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000L)
            placeholderIndex = (placeholderIndex + 1) % searchPlaceholders.size
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = selectedExploreCategoryName == null,
            enter = slideInVertically(initialOffsetY = { -it }) + expandVertically(),
            exit = slideOutVertically(targetOffsetY = { -it }) + shrinkVertically(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                        .clickable { onOpenSearchOverlay() },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    FrostedIceSkatersOverlay(
                        cornerRadius = 28.dp,
                        isLightSurface = !LocalIsDarkTheme.current,
                        compact = true,
                        enabled = rememberIsWinterFrostActive(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.width(12.dp))
                        AnimatedContent(
                            targetState = searchPlaceholders[placeholderIndex],
                            transitionSpec = {
                                (slideInVertically { height -> height } + fadeIn()).togetherWith(
                                    slideOutVertically { height -> -height } + fadeOut(),
                                )
                            },
                            label = "SearchPlaceholderAnimation",
                        ) { text ->
                            Text(
                                text = text,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (selectedExploreCategoryName == null) {
            if (exploreMoodSections.isEmpty() && explorePageMoods.isEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomListPadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(span = { GridItemSpan(2) }) {
                        Box(modifier = Modifier.width(160.dp).height(24.dp).clip(RoundedCornerShape(6.dp)).shimmer())
                    }
                    items(8) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f)
                                .clip(RoundedCornerShape(10.dp))
                                .shimmer(),
                        )
                    }
                }
            } else if (exploreMoodSections.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomListPadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    exploreMoodSections.forEach { section ->
                        item(span = { GridItemSpan(2) }) {
                            Text(
                                text = section.title,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                            )
                        }
                        items(section.items, key = { "${section.title}_${it.title}_${it.endpoint.params}" }) { item ->
                            LaunchedEffect(item.endpoint.params) {
                                item.endpoint.params?.let { params ->
                                    viewModel.loadMoodArtwork(params)
                                }
                            }
                            val artUrl = item.endpoint.params?.let { moodArtworks[it] }
                            SimpMoodCategoryCard(
                                title = item.title,
                                artworkUrl = artUrl,
                                onClick = {
                                    onSelectExploreCategoryName(item.title)
                                    viewModel.loadExploreCategory(item.endpoint)
                                },
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomListPadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "Mood & Genres",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(explorePageMoods, key = { it.title }) { item ->
                        LaunchedEffect(item.endpoint.params) {
                            item.endpoint.params?.let { params ->
                                viewModel.loadMoodArtwork(params)
                            }
                        }
                        val artUrl = item.endpoint.params?.let { moodArtworks[it] }
                        SimpMoodCategoryCard(
                            title = item.title,
                            artworkUrl = artUrl,
                            onClick = {
                                onSelectExploreCategoryName(item.title)
                                viewModel.loadExploreCategory(item.endpoint)
                            },
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                    IconButton(onClick = { onSelectExploreCategoryName(null) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Text(
                        text = selectedExploreCategoryName,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (exploreCategoryPlaylists.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LytrixHorizontalCardSectionShimmer()
                        LytrixHorizontalCardSectionShimmer()
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomListPadding)) {
                        items(exploreCategoryPlaylists) { section ->
                            HorizontalYtMusicSection(
                                title = section.title,
                                tracks = section.tracks,
                                viewModel = viewModel,
                                onBgColor = onBgColor,
                            ) { track ->
                                val isAlbum = track.itemType == "Album" || track.artist.contains("Album", ignoreCase = true)
                                val isPlaylistOrAlbum = isAlbum || track.artist.contains("Playlist", ignoreCase = true) || track.artist.contains("Station", ignoreCase = true)
                                if (isPlaylistOrAlbum) {
                                    onOpenYtPlaylistSheet(track, if (isAlbum) "Album" else "Playlist")
                                } else {
                                    onOpenSongSheet(JioSaavnSong(track.id, track.title, track.artist, track.thumbnailUrl ?: "", ""))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
