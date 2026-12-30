package com.musicplayer.lytrix.ui.screens.explore

import com.musicplayer.lytrix.ui.loadExploreMoods
import com.musicplayer.lytrix.ui.loadNextExploreChipFeed
import com.musicplayer.lytrix.ui.loadYtPlaylistDetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.innertube.pages.MoodAndGenres
import com.musicplayer.lytrix.media.MediaHubCard
import com.musicplayer.lytrix.media.MediaHubFeedData
import com.musicplayer.lytrix.media.MediaHubRepository
import com.musicplayer.lytrix.media.MediaHubSection
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.saavn.JioSaavnLiveRepository
import com.musicplayer.lytrix.saavn.SaavnCardItem
import com.musicplayer.lytrix.saavn.SaavnHomeData
import com.musicplayer.lytrix.saavn.SaavnHomeSection
import com.musicplayer.lytrix.saavn.SaavnItemType
import com.musicplayer.lytrix.spotify.SpotifyCatalogCard
import com.musicplayer.lytrix.spotify.SpotifyHomeShelf
import com.musicplayer.lytrix.ui.screens.spotify.spotifyHomeShelvesItems
import com.musicplayer.lytrix.ui.BannerCounter
import com.musicplayer.lytrix.ui.CommunityPlaylistSection
import com.musicplayer.lytrix.ui.LottieErrorStateScreen
import com.musicplayer.lytrix.ui.LytrixHorizontalCardSectionShimmer
import com.musicplayer.lytrix.ui.LytrixSongItemShimmer
import com.musicplayer.lytrix.ui.MetroChipGroupDividerHeader
import com.musicplayer.lytrix.ui.MetroHomeShelfRenderer
import com.musicplayer.lytrix.ui.MetroMediaHubCarouselSection
import com.musicplayer.lytrix.ui.MetroMoodsAndGenresShelf
import com.musicplayer.lytrix.ui.MetroSaavnMultiBrowseSection
import com.musicplayer.lytrix.ui.MetroSectionNavPayload
import com.musicplayer.lytrix.ui.MixesSection
import com.musicplayer.lytrix.ui.SpeedDialSection
import com.musicplayer.lytrix.ui.YTMusicChip
import com.musicplayer.lytrix.ui.globalActiveYtCover
import com.musicplayer.lytrix.ui.playLytrixPlaylistWithAd
import com.musicplayer.lytrix.ui.playOnlineSongWithAd
import com.musicplayer.lytrix.ui.radio.LytrixRadioTab
import com.musicplayer.lytrix.ui.rowWithBanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverExploreTab(
    viewModel: PlayerViewModel,
    exploreTopChip: String,
    onExploreTopChipChange: (String) -> Unit,
    onBgColor: Color,
    nestedScrollConnection: NestedScrollConnection,
    bottomListPadding: Dp,
    topContentPadding: Dp = 0.dp,
    saavnLanguageKey: String,
    onSaavnLanguageKeyChange: (String) -> Unit,
    saavnHomeData: SaavnHomeData?,
    isSaavnLoading: Boolean,
    isSaavnRefreshing: Boolean,
    onLoadSaavnLiveHome: (String, Boolean) -> Unit,
    onStartSaavnRefresh: () -> Unit,
    podcastTopicKey: String,
    onPodcastTopicKeyChange: (String) -> Unit,
    audiobookTopicKey: String,
    podcastFeedData: MediaHubFeedData?,
    audiobookFeedData: MediaHubFeedData?,
    isPodcastHubLoading: Boolean,
    isPodcastHubRefreshing: Boolean,
    isAudiobookHubLoading: Boolean,
    isAudiobookHubRefreshing: Boolean,
    onLoadPodcastHub: (String, Boolean) -> Unit,
    onLoadAudiobookHub: (String, Boolean) -> Unit,
    onStartShowsRefresh: () -> Unit,
    onTrackTap: (PlayerViewModel.YtMusicTrack, List<PlayerViewModel.YtMusicTrack>, Int) -> Unit,
    onTrackMore: (PlayerViewModel.YtMusicTrack) -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onOpenMetroSectionDetail: (MetroSectionNavPayload) -> Unit,
    onOpenExploreMood: (MoodAndGenres.Item) -> Unit,
    onOpenSearchTab: () -> Unit,
    onOpenYtPlaylistSheet: (PlayerViewModel.YtMusicTrack) -> Unit,
    onOpenSongSheet: (JioSaavnSong) -> Unit,
    onOpenSaavnCollection: (SaavnCardItem) -> Unit,
    onOpenSaavnSection: (SaavnHomeSection) -> Unit,
    onMediaHubCardClick: (MediaHubCard, List<MediaHubCard>) -> Unit,
    onMediaHubCardLongClick: (MediaHubCard, List<MediaHubCard>) -> Unit,
    onOpenMediaHubSection: (MediaHubSection) -> Unit,
    isSpotifyAvailable: Boolean = false,
    spotifyHomeShelves: List<SpotifyHomeShelf> = emptyList(),
    isSpotifyHomeLoading: Boolean = false,
    isSpotifyHomeRefreshing: Boolean = false,
    isSpotifySessionExpired: Boolean = false,
    onRefreshSpotifyExplore: () -> Unit = {},
    onOpenSpotifyCard: (SpotifyCatalogCard) -> Unit = {},
    onLongClickSpotifyCard: (SpotifyCatalogCard) -> Unit = {},
    onOpenSpotifySettings: () -> Unit = {},
    ytExploreListState: LazyListState = rememberLazyListState(),
    spotifyExploreListState: LazyListState = rememberLazyListState(),
    saavnExploreListState: LazyListState = rememberLazyListState(),
    showsExploreListState: LazyListState = rememberLazyListState(),
    radioExploreListState: LazyListState = rememberLazyListState(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speedDialItems by viewModel.speedDialItems.collectAsState()
    val featuredCards by viewModel.featuredCards.collectAsState()
    val accountPlaylists by viewModel.accountPlaylists.collectAsState()
    val exploreYtMusicSections by viewModel.exploreYtMusicSections.collectAsState()
    val exploreChipFeeds by viewModel.exploreChipFeeds.collectAsState()
    val isLoadingExploreChipFeed by viewModel.isLoadingExploreChipFeed.collectAsState()
    val hasMoreExploreChipFeeds by viewModel.hasMoreExploreChipFeeds.collectAsState()
    val explorePageMoods by viewModel.explorePageMoods.collectAsState()
    val exploreMoodSections by viewModel.exploreMoodSections.collectAsState()

    LaunchedEffect(isSpotifyAvailable, exploreTopChip) {
        if (!isSpotifyAvailable && exploreTopChip == "Spotify") {
            onExploreTopChipChange("YouTube Music")
        }
    }

    LaunchedEffect(exploreYtMusicSections) {
        if (exploreYtMusicSections.isNotEmpty()) {
            com.musicplayer.lytrix.data.preferences.DiscoverSectionPreferences
                .rememberDiscoveredYtSections(context, exploreYtMusicSections.map { it.title })
        }
    }

    val exploreChipsRow: @Composable () -> Unit = {
        val exploreChipsList = remember(isSpotifyAvailable) {
            buildList {
                add("YouTube Music")
                if (isSpotifyAvailable) add("Spotify")
                add("JioSaavn")
                add("Shows")
                add("Radio")
            }
        }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(exploreChipsList) { chip ->
                YTMusicChip(
                    text = chip,
                    isSelected = exploreTopChip == chip,
                ) { onExploreTopChipChange(chip) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (exploreTopChip) {
            "Spotify" -> {
                ExplorePullToRefresh(topContentPadding,
                    isRefreshing = isSpotifyHomeRefreshing,
                    onRefresh = onRefreshSpotifyExplore,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (isSpotifyHomeLoading && spotifyHomeShelves.isEmpty()) {
                        Column(modifier = Modifier.fillMaxSize().padding(top = topContentPadding)) {
                            exploreChipsRow()
                            LytrixHorizontalCardSectionShimmer()
                            LytrixHorizontalCardSectionShimmer()
                        }
                    } else {
                        LazyColumn(
                            state = spotifyExploreListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(nestedScrollConnection),
                            contentPadding = PaddingValues(top = topContentPadding, bottom = bottomListPadding),
                        ) {
                            item { exploreChipsRow() }
                            if (isSpotifySessionExpired) {
                                item {
                                    LottieErrorStateScreen(
                                        state = PlayerViewModel.OnlineUiState.Error(
                                            "Spotify session expired. Open Spotify settings to sign in again.",
                                            false,
                                        ),
                                        onRetry = onOpenSpotifySettings,
                                    )
                                }
                            } else if (spotifyHomeShelves.isEmpty()) {
                                item {
                                    LottieErrorStateScreen(
                                        state = PlayerViewModel.OnlineUiState.Error(
                                            "Could not load Spotify feed. Pull or tap to retry.",
                                            false,
                                        ),
                                        onRetry = onRefreshSpotifyExplore,
                                    )
                                }
                            } else {
                                spotifyHomeShelvesItems(
                                    shelves = spotifyHomeShelves,
                                    onCardClick = { card, _ -> onOpenSpotifyCard(card) },
                                    onCardLongClick = { card, _ -> onLongClickSpotifyCard(card) },
                                )
                            }
                        }
                    }
                }
            }
            "YouTube Music" -> {
                var isYtMusicRefreshing by remember { mutableStateOf(false) }
                val combinedMoodItems = remember(exploreMoodSections, explorePageMoods) {
                    (exploreMoodSections.flatMap { it.items }.ifEmpty { explorePageMoods })
                        .distinctBy { it.title.trim().lowercase() }
                }
                LaunchedEffect(Unit) {
                    if (exploreMoodSections.isEmpty() && explorePageMoods.isEmpty()) {
                        viewModel.loadExploreMoods()
                    }
                }
                val shouldLoadNextChipFeed by remember(
                    ytExploreListState,
                    hasMoreExploreChipFeeds,
                    isLoadingExploreChipFeed,
                    exploreYtMusicSections.size,
                ) {
                    derivedStateOf {
                        if (!hasMoreExploreChipFeeds || isLoadingExploreChipFeed || exploreYtMusicSections.isEmpty()) {
                            false
                        } else {
                            val info = ytExploreListState.layoutInfo
                            val total = info.totalItemsCount
                            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                            total > 0 && lastVisible >= (total - 3).coerceAtLeast(0)
                        }
                    }
                }
                LaunchedEffect(shouldLoadNextChipFeed) {
                    if (shouldLoadNextChipFeed) {
                        viewModel.loadNextExploreChipFeed()
                    }
                }
                val exploreSectionConfig by com.musicplayer.lytrix.data.preferences.DiscoverSectionPreferences.observe(context).collectAsState()
                ExplorePullToRefresh(topContentPadding,
                    isRefreshing = isYtMusicRefreshing,
                    onRefresh = {
                        isYtMusicRefreshing = true
                        viewModel.refreshExploreYtMusic {
                            isYtMusicRefreshing = false
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        state = ytExploreListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(nestedScrollConnection),
                        contentPadding = PaddingValues(top = topContentPadding, bottom = bottomListPadding),
                    ) {
                        item { exploreChipsRow() }
                        if (exploreSectionConfig.showExploreSpeedDial && speedDialItems.isNotEmpty()) {
                            item {
                                SpeedDialSection(
                                    items = speedDialItems,
                                    viewModel = viewModel,
                                    onClick = { track ->
                                        onTrackTap(track, speedDialItems, speedDialItems.indexOf(track).coerceAtLeast(0))
                                    },
                                    onLongClick = onTrackMore,
                                )
                            }
                        }
                        if (exploreSectionConfig.showExploreCommunityPlaylists && featuredCards.isNotEmpty()) {
                            item {
                                CommunityPlaylistSection(
                                    cards = featuredCards,
                                    viewModel = viewModel,
                                    context = context,
                                    onBgColor = onBgColor,
                                    onCardClick = { card ->
                                        globalActiveYtCover = card.thumbnailUrl
                                        viewModel.ytPlaylistType.value = "Playlist"
                                        viewModel.loadYtPlaylistDetails(card.id.removePrefix("VL"), "Playlist", card.title)
                                    },
                                    onCardLongClick = { card ->
                                        viewModel.ytPlaylistType.value = "Playlist"
                                        onOpenYtPlaylistSheet(
                                            PlayerViewModel.YtMusicTrack(card.id.removePrefix("VL"), card.title, card.subtitle, card.thumbnailUrl),
                                        )
                                    },
                                    onSongClick = { song, card ->
                                        viewModel.playLytrixPlaylistWithAd(card.previewSongs, card.previewSongs.indexOf(song).takeIf { it >= 0 } ?: 0, context)
                                    },
                                    onSongLongClick = { song ->
                                        onOpenSongSheet(JioSaavnSong(song.id, song.title, song.artist, song.thumbnailUrl ?: "", ""))
                                    },
                                    onSeeAllClick = {
                                        val commTracks = featuredCards.map { c ->
                                            PlayerViewModel.YtMusicTrack(
                                                id = c.id.removePrefix("VL"),
                                                title = c.title,
                                                artist = c.subtitle.ifBlank { "Playlist" },
                                                thumbnailUrl = c.thumbnailUrl,
                                                itemType = "Playlist",
                                            )
                                        }
                                        val sec = viewModel.communityPlaylistSections.value.firstOrNull()
                                        onOpenMetroSectionDetail(
                                            MetroSectionNavPayload(
                                                title = "Trending community playlists",
                                                subtitle = sec?.subtitle,
                                                tracks = commTracks,
                                                browseId = sec?.browseId,
                                                params = sec?.params,
                                                isVideoSection = false,
                                            )
                                        )
                                    },
                                )
                            }
                        }
                        if (exploreSectionConfig.showExploreMixes && !accountPlaylists.isNullOrEmpty()) {
                            item {
                                MixesSection(items = accountPlaylists!!, viewModel = viewModel, onBgColor = onBgColor)
                            }
                        }
                        if (!exploreSectionConfig.showExploreYtSections) {
                            // Hidden by user preference
                        } else if (exploreYtMusicSections.isEmpty()) {
                            item { LytrixHorizontalCardSectionShimmer() }
                            items(4) { LytrixSongItemShimmer() }
                        } else {
                            val ads = BannerCounter()
                            exploreYtMusicSections
                                .filter { exploreSectionConfig.isYtSectionVisible(it.title) }
                                .forEach { section ->
                                rowWithBanner(ads) {
                                    MetroHomeShelfRenderer(
                                        section = section,
                                        viewModel = viewModel,
                                        context = context,
                                        onTrackClick = onTrackTap,
                                        onTrackLongClick = onTrackMore,
                                        onNavigateToArtist = onNavigateToArtist,
                                        onOpenSectionDetail = onOpenMetroSectionDetail,
                                    )
                                }
                            }
                            if (combinedMoodItems.isNotEmpty()) {
                                item(key = "metro_moods_and_genres") {
                                    MetroMoodsAndGenresShelf(
                                        items = combinedMoodItems,
                                        onItemClick = onOpenExploreMood,
                                        onSeeAllClick = onOpenSearchTab,
                                    )
                                }
                            }
                            exploreChipFeeds.forEach { group ->
                                item(key = "chip_group_header_${group.chipTitle}") {
                                    MetroChipGroupDividerHeader(title = group.chipTitle)
                                }
                                group.sections.forEachIndexed { secIdx, sec ->
                                    item(key = "chip_group_${group.chipTitle}_${secIdx}_${sec.title}") {
                                        MetroHomeShelfRenderer(
                                            section = sec,
                                            viewModel = viewModel,
                                            context = context,
                                            onTrackClick = onTrackTap,
                                            onTrackLongClick = onTrackMore,
                                            onNavigateToArtist = onNavigateToArtist,
                                            onOpenSectionDetail = onOpenMetroSectionDetail,
                                        )
                                    }
                                }
                            }
                            if (isLoadingExploreChipFeed) {
                                item(key = "chip_feed_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 20.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 2.5.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "JioSaavn" -> {
                LaunchedEffect(saavnLanguageKey) {
                    onLoadSaavnLiveHome(saavnLanguageKey, false)
                }
                val saavnLanguageChipsRow: @Composable () -> Unit = {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(JioSaavnLiveRepository.LANGUAGE_CHIPS) { (key, label) ->
                            val selected = saavnLanguageKey == key
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (saavnLanguageKey != key) {
                                        JioSaavnLiveRepository.setSelectedLanguage(context, key)
                                        onSaavnLanguageKeyChange(key)
                                    }
                                },
                                label = { Text(label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                    }
                }
                ExplorePullToRefresh(topContentPadding,
                    isRefreshing = isSaavnRefreshing,
                    onRefresh = onStartSaavnRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val liveSections = saavnHomeData?.sections.orEmpty()
                    if (isSaavnLoading && liveSections.isEmpty()) {
                        Column(modifier = Modifier.fillMaxSize().padding(top = topContentPadding)) {
                            exploreChipsRow()
                            saavnLanguageChipsRow()
                            LytrixHorizontalCardSectionShimmer()
                            LytrixHorizontalCardSectionShimmer()
                        }
                    } else {
                        LazyColumn(
                            state = saavnExploreListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(nestedScrollConnection),
                            contentPadding = PaddingValues(top = topContentPadding, bottom = bottomListPadding),
                        ) {
                            item { exploreChipsRow() }
                            item { saavnLanguageChipsRow() }
                            val ads = BannerCounter()
                            liveSections.forEach { section ->
                                rowWithBanner(ads) {
                                    MetroSaavnMultiBrowseSection(
                                        section = section,
                                        onItemClick = { card ->
                                            if (card.type == SaavnItemType.SONG && card.song != null) {
                                                val songList = section.items.mapNotNull { it.song }
                                                scope.launch(Dispatchers.IO) {
                                                    val playable = JioSaavnLiveRepository.resolvePlayableSong(card.song)
                                                    withContext(Dispatchers.Main) {
                                                        val queue = songList.map { if (it.id == playable.id) playable else it }
                                                        viewModel.playOnlineSongWithAd(context, playable, queue.ifEmpty { listOf(playable) })
                                                    }
                                                }
                                            } else {
                                                onOpenSaavnCollection(card)
                                            }
                                        },
                                        onSongMoreClick = onOpenSongSheet,
                                        onSeeAllClick = onOpenSaavnSection,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "Shows", "Podcast", "Audiobooks" -> {
                LaunchedEffect(podcastTopicKey, audiobookTopicKey) {
                    onLoadPodcastHub(podcastTopicKey, false)
                    onLoadAudiobookHub(audiobookTopicKey, false)
                }
                ExplorePullToRefresh(topContentPadding,
                    isRefreshing = isPodcastHubRefreshing || isAudiobookHubRefreshing,
                    onRefresh = onStartShowsRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val livePodcastSections = podcastFeedData?.sections.orEmpty()
                    val liveAudiobookSections = audiobookFeedData?.sections.orEmpty()
                    val allShowSections = livePodcastSections + liveAudiobookSections
                    if ((isPodcastHubLoading || isAudiobookHubLoading) && allShowSections.isEmpty()) {
                        Column(modifier = Modifier.fillMaxSize().padding(top = topContentPadding)) {
                            exploreChipsRow()
                            LytrixHorizontalCardSectionShimmer()
                            LytrixHorizontalCardSectionShimmer()
                        }
                    } else {
                        LazyColumn(
                            state = showsExploreListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(nestedScrollConnection),
                            contentPadding = PaddingValues(top = topContentPadding, bottom = bottomListPadding),
                        ) {
                            item { exploreChipsRow() }
                            item {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(MediaHubRepository.PODCAST_TOPIC_CHIPS) { (key, label) ->
                                        val selected = podcastTopicKey == key
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                if (podcastTopicKey != key) {
                                                    onPodcastTopicKeyChange(key)
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = label,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                )
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                    }
                                }
                            }
                            if (allShowSections.isEmpty() && !isPodcastHubLoading && !isAudiobookHubLoading) {
                                item {
                                    LottieErrorStateScreen(
                                        state = PlayerViewModel.OnlineUiState.Error("Could not load live shows. Tap to retry.", false),
                                        onRetry = {
                                            onLoadPodcastHub(podcastTopicKey, true)
                                            onLoadAudiobookHub(audiobookTopicKey, true)
                                        },
                                    )
                                }
                            } else {
                                val ads = BannerCounter()
                                allShowSections.forEach { section ->
                                    rowWithBanner(ads) {
                                        MetroMediaHubCarouselSection(
                                            section = section,
                                            onCardClick = { card -> onMediaHubCardClick(card, section.items) },
                                            onCardLongClick = { card -> onMediaHubCardLongClick(card, section.items) },
                                            onSeeAllClick = onOpenMediaHubSection,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "Radio" -> {
                LytrixRadioTab(
                    playerViewModel = viewModel,
                    listState = radioExploreListState,
                    onBgColor = onBgColor,
                    bottomListPadding = bottomListPadding,
                    topContentPadding = topContentPadding,
                    nestedScrollConnection = nestedScrollConnection,
                    exploreChipsRow = exploreChipsRow,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExplorePullToRefresh(
    topPadding: Dp,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = topPadding),
            )
        },
        content = content,
    )
}
