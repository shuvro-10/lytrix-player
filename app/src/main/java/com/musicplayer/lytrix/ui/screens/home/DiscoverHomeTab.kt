package com.musicplayer.lytrix.ui.screens.home

import com.musicplayer.lytrix.ui.loadArchiveToonData

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.PodcastEpisode
import com.musicplayer.lytrix.innertube.pages.HomePage
import com.musicplayer.lytrix.media.MediaHubCard
import com.musicplayer.lytrix.media.MediaHubKind
import com.musicplayer.lytrix.media.MediaHubSection
import com.musicplayer.lytrix.media.MediaHubSource
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.saavn.SaavnCardItem
import com.musicplayer.lytrix.saavn.SaavnHomeData
import com.musicplayer.lytrix.saavn.SaavnHomeSection
import com.musicplayer.lytrix.saavn.SaavnItemType
import com.musicplayer.lytrix.ui.AtmosphereMood
import com.musicplayer.lytrix.ui.AtmosphericMoodCard
import com.musicplayer.lytrix.ui.BannerCounter
import com.musicplayer.lytrix.ui.LytrixHorizontalCardSectionShimmer
import com.musicplayer.lytrix.ui.LytrixSongItemShimmer
import com.musicplayer.lytrix.ui.MetroHomeShelfRenderer
import com.musicplayer.lytrix.ui.MetroMediaHubCarouselSection
import com.musicplayer.lytrix.ui.MetroSaavnMultiBrowseSection
import com.musicplayer.lytrix.ui.MetroSectionNavPayload
import com.musicplayer.lytrix.ui.YTMusicChip
import com.musicplayer.lytrix.ui.getEffectiveMoodInfo
import com.musicplayer.lytrix.ui.playOnlineSongWithAd
import com.musicplayer.lytrix.ui.rowWithBanner
import com.musicplayer.lytrix.ui.stats.WrappedHomeCard
import com.musicplayer.lytrix.ui.stats.WrappedHomeCardPrefs

@Composable
fun DiscoverHomeTab(
    viewModel: PlayerViewModel,
    selectedMoodChip: HomePage.Chip?,
    onSelectMoodChip: (HomePage.Chip?) -> Unit,
    activeMood: AtmosphereMood,
    isAtmosphereLoading: Boolean,
    onMoodSelected: (AtmosphereMood) -> Unit,
    moodSongs: List<PlayerViewModel.YtMusicTrack>,
    moodPlaylists: List<PlayerViewModel.YtMusicTrack>,
    moodPodcasts: List<PodcastEpisode>,
    moodAudiobooks: List<PodcastEpisode>,
    newReleasesList: List<JioSaavnSong>,
    trendingList: List<JioSaavnSong>,
    saavnHomeData: SaavnHomeData?,
    nestedScrollConnection: NestedScrollConnection,
    bottomListPadding: Dp,
    topContentPadding: Dp = 0.dp,
    onShowWrappedStory: () -> Unit,
    onTrackClick: (PlayerViewModel.YtMusicTrack, List<PlayerViewModel.YtMusicTrack>, Int) -> Unit,
    onTrackLongClick: (PlayerViewModel.YtMusicTrack) -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onOpenMetroSectionDetail: (MetroSectionNavPayload) -> Unit,
    onMediaHubCardClick: (MediaHubCard, List<MediaHubCard>) -> Unit,
    onMediaHubCardLongClick: (MediaHubCard, List<MediaHubCard>) -> Unit,
    onOpenMediaHubSection: (MediaHubSection) -> Unit,
    onSongMoreClick: (JioSaavnSong) -> Unit,
    onOpenSaavnSection: (SaavnHomeSection) -> Unit,
    homeListState: LazyListState = rememberLazyListState(),
) {
    val context = LocalContext.current
    val archiveToonMoods by viewModel.archiveToonMoods.collectAsState()
    val homeYtMusicSections by viewModel.homeYtMusicSections.collectAsState()
    val notInterestedSongIds by viewModel.notInterestedSongIds.collectAsState()
    val wrappedEligibleHistory by WrappedHomeCardPrefs.hasEligibleHistoryFlow.collectAsState()
    var hasUserScrolledHome by remember { mutableStateOf(false) }

    LaunchedEffect(homeListState) {
        homeListState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                hasUserScrolledHome = true
            }
        }
    }
    LaunchedEffect(archiveToonMoods.isNotEmpty(), wrappedEligibleHistory) {
        if (!hasUserScrolledHome && homeListState.firstVisibleItemIndex == 0 && homeListState.firstVisibleItemScrollOffset == 0) {
            homeListState.scrollToItem(0)
        }
    }

    val homeSaavnShelves = remember(newReleasesList, trendingList, saavnHomeData) {
        val direct = listOf(
            "New Releases" to newReleasesList,
            "Trending Now" to trendingList,
        ).filter { it.second.isNotEmpty() }
        if (direct.isNotEmpty()) {
            direct
        } else {
            saavnHomeData?.sections.orEmpty()
                .mapNotNull { sec ->
                    val songs = sec.items.mapNotNull { it.song }
                    if (songs.isNotEmpty()) sec.title to songs else null
                }
                .take(2)
        }
    }

    val sectionConfig by com.musicplayer.lytrix.data.preferences.DiscoverSectionPreferences.observe(context).collectAsState()

    LazyColumn(
        state = homeListState,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
        contentPadding = PaddingValues(top = topContentPadding, bottom = bottomListPadding),
    ) {
        val ads = BannerCounter()
        if (sectionConfig.showHomeMoodChips) item(key = "home_mood_chips") {
            if (archiveToonMoods.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(archiveToonMoods.distinctBy { it.title }) { chip ->
                        YTMusicChip(text = chip.title, isSelected = selectedMoodChip == chip) {
                            if (selectedMoodChip == chip) {
                                onSelectMoodChip(null)
                                viewModel.loadArchiveToonData(null)
                            } else {
                                onSelectMoodChip(chip)
                                viewModel.loadArchiveToonData(chip)
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(78.dp, 88.dp, 70.dp, 84.dp).forEach { chipWidth ->
                        Box(
                            modifier = Modifier
                                .width(chipWidth)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)),
                        )
                    }
                }
            }
        }
        if (archiveToonMoods.isNotEmpty() && selectedMoodChip != null) {
            if (homeYtMusicSections.isEmpty()) {
                item { LytrixHorizontalCardSectionShimmer() }
                items(4) { LytrixSongItemShimmer() }
            } else {
                homeYtMusicSections.forEach { section ->
                    rowWithBanner(ads) {
                        MetroHomeShelfRenderer(
                            section = section,
                            viewModel = viewModel,
                            context = context,
                            onTrackClick = onTrackClick,
                            onTrackLongClick = onTrackLongClick,
                            onNavigateToArtist = onNavigateToArtist,
                            onOpenSectionDetail = onOpenMetroSectionDetail,
                        )
                    }
                }
            }
        }
        if (selectedMoodChip == null) {
            item(key = "wrapped_home_card") {
                WrappedHomeCard(
                    onClick = onShowWrappedStory,
                    onDismissed = { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    },
                )
            }
        }
        if (sectionConfig.showHomeAtmosphereCard) item {
            AtmosphericMoodCard(
                activeMood = activeMood,
                isLoading = isAtmosphereLoading,
                onMoodSelected = onMoodSelected,
            )
        }
        val currentMoodInfo = getEffectiveMoodInfo(activeMood)
        val visibleMoodSongs = moodSongs.filterNot { notInterestedSongIds.contains(it.id) }

        if (sectionConfig.showHomeMoodTracks && visibleMoodSongs.isNotEmpty()) {
            rowWithBanner(ads) {
                MetroHomeShelfRenderer(
                    section = PlayerViewModel.YtMusicSection(
                        title = "${currentMoodInfo.title} Tracks",
                        tracks = visibleMoodSongs,
                        subtitle = "YouTube Music",
                    ),
                    viewModel = viewModel,
                    context = context,
                    onTrackClick = onTrackClick,
                    onTrackLongClick = onTrackLongClick,
                    onNavigateToArtist = onNavigateToArtist,
                    onOpenSectionDetail = onOpenMetroSectionDetail,
                )
            }
        }

        if (sectionConfig.showHomeMoodPlaylists && moodPlaylists.isNotEmpty()) {
            rowWithBanner(ads) {
                MetroHomeShelfRenderer(
                    section = PlayerViewModel.YtMusicSection(
                        title = "${currentMoodInfo.title} Playlists",
                        tracks = moodPlaylists,
                        subtitle = "YouTube Music Playlists",
                    ),
                    viewModel = viewModel,
                    context = context,
                    onTrackClick = onTrackClick,
                    onTrackLongClick = onTrackLongClick,
                    onNavigateToArtist = onNavigateToArtist,
                    onOpenSectionDetail = onOpenMetroSectionDetail,
                )
            }
        }

        if (sectionConfig.showHomeMoodPodcasts && moodPodcasts.isNotEmpty()) {
            val moodPodSection = MediaHubSection(
                id = "home_mood_podcasts_${currentMoodInfo.title}",
                title = "${currentMoodInfo.title} Podcasts",
                items = moodPodcasts.map { ep ->
                    MediaHubCard(
                        id = ep.id,
                        title = ep.title_original ?: "Podcast Episode",
                        subtitle = ep.podcast?.publisher_original ?: "Podcast",
                        imageUrl = ep.image.orEmpty(),
                        kind = MediaHubKind.PODCAST,
                        source = if (ep.audio.orEmpty().startsWith("yt:")) MediaHubSource.YOUTUBE else MediaHubSource.APPLE,
                        isCollection = false,
                        audioUrl = ep.audio.orEmpty(),
                        durationSec = ep.audio_length_sec,
                    )
                },
            )
            rowWithBanner(ads) {
                MetroMediaHubCarouselSection(
                    section = moodPodSection,
                    onCardClick = { card -> onMediaHubCardClick(card, moodPodSection.items) },
                    onCardLongClick = { card -> onMediaHubCardLongClick(card, moodPodSection.items) },
                    onSeeAllClick = onOpenMediaHubSection,
                )
            }
        }

        if (sectionConfig.showHomeMoodAudiobooks && moodAudiobooks.isNotEmpty()) {
            val moodAbSection = MediaHubSection(
                id = "home_mood_audiobooks_${currentMoodInfo.title}",
                title = "${currentMoodInfo.title} Audiobooks",
                items = moodAudiobooks.map { ep ->
                    MediaHubCard(
                        id = ep.id,
                        title = ep.title_original ?: "Audiobook",
                        subtitle = ep.podcast?.publisher_original ?: "Audiobook",
                        imageUrl = ep.image.orEmpty(),
                        kind = MediaHubKind.AUDIOBOOK,
                        source = if (ep.audio.orEmpty().startsWith("yt:")) MediaHubSource.YOUTUBE else MediaHubSource.APPLE,
                        isCollection = false,
                        audioUrl = ep.audio.orEmpty(),
                        durationSec = ep.audio_length_sec,
                    )
                },
            )
            rowWithBanner(ads) {
                MetroMediaHubCarouselSection(
                    section = moodAbSection,
                    onCardClick = { card -> onMediaHubCardClick(card, moodAbSection.items) },
                    onCardLongClick = { card -> onMediaHubCardLongClick(card, moodAbSection.items) },
                    onSeeAllClick = onOpenMediaHubSection,
                )
            }
        }

        if (sectionConfig.showHomeJioSaavn) homeSaavnShelves.forEach { (title, songs) ->
            val homeSaavnSection = SaavnHomeSection(
                id = "home_$title",
                title = title,
                items = songs.map { s ->
                    SaavnCardItem(
                        id = s.id,
                        title = s.name,
                        subtitle = s.artist,
                        imageUrl = s.imageUrl,
                        type = SaavnItemType.SONG,
                        song = s,
                    )
                },
            )
            rowWithBanner(ads) {
                MetroSaavnMultiBrowseSection(
                    section = homeSaavnSection,
                    onItemClick = { card ->
                        val clicked = card.song ?: return@MetroSaavnMultiBrowseSection
                        viewModel.playOnlineSongWithAd(context, clicked, songs)
                    },
                    onSongMoreClick = onSongMoreClick,
                    onSeeAllClick = onOpenSaavnSection,
                )
            }
        }
    }
}
