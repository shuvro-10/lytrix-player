package com.musicplayer.lytrix.ui.radio

import com.musicplayer.lytrix.ui.component.holidaySnowLedge

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH
import com.musicplayer.lytrix.feature.radio.LiveRadioArtworkLoader
import com.musicplayer.lytrix.feature.radio.LiveRadioUiState
import com.musicplayer.lytrix.feature.radio.LiveRadioViewModel
import com.musicplayer.lytrix.feature.radio.RadioCategory
import com.musicplayer.lytrix.feature.radio.RadioDirectoryEntry
import com.musicplayer.lytrix.feature.radio.RadioFavoriteSort
import com.musicplayer.lytrix.feature.radio.RadioStation
import com.musicplayer.lytrix.feature.radio.radioFavoriteGroups
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.icons.MorphingMetroIcon
import java.util.Locale

private val RadioGutter = 16.dp
private val BentoHeight = 186.dp
private val BentoGap = 10.dp
private val PickTileSize = 106.dp
private val FavoriteGold = Color(0xFFFFC845)
private val LiveRedDot = Color(0xFFFF4D4F)

private val EditorialPlaceholderIcons = listOf(
    Icons.Rounded.CellTower,
    Icons.Rounded.GraphicEq,
    Icons.Rounded.Mic,
    Icons.Rounded.Headphones,
    Icons.Rounded.Podcasts,
    Icons.Rounded.Sensors
)

@Composable
internal fun LytrixRadioTab(
    playerViewModel: PlayerViewModel,
    onBgColor: Color,
    bottomListPadding: Dp,
    topContentPadding: Dp = 0.dp,
    nestedScrollConnection: NestedScrollConnection,
    exploreChipsRow: @Composable () -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val radioViewModel: LiveRadioViewModel = viewModel(
        factory = remember(context) { LiveRadioViewModel.factory(context.applicationContext) }
    )
    val state by radioViewModel.state.collectAsState()
    val currentLiveStation by playerViewModel.currentLiveRadioStation.collectAsState()
    val currentSong by playerViewModel.currentSong.collectAsState()
    val isPlaying by playerViewModel.isPlaying.collectAsState()
    val nowPlaying by playerViewModel.liveRadioNowPlaying.collectAsState()
    val artworkLoader = remember(context) { LiveRadioArtworkLoader.get(context.applicationContext) }

    LaunchedEffect(Unit) {
        radioViewModel.activate(Locale.getDefault())
    }

    // Reconcile cold-started paused radio item from PlaybackController/MediaStore metadata
    val currentSongRadioUuid = currentSong
        ?.takeIf { it.filePath == LIVE_RADIO_FILE_PATH }
        ?.originalId
        ?.takeIf { it.isNotBlank() }
    val currentSongArtwork = currentSong
        ?.takeIf { it.filePath == LIVE_RADIO_FILE_PATH }
        ?.albumArtUriString
        ?.takeIf { it.isNotBlank() }

    val activeStation = remember(currentLiveStation, currentSongRadioUuid, state.stations, state.favorites, state.recent) {
        currentLiveStation ?: currentSongRadioUuid?.let { uuid ->
            state.stations.firstOrNull { it.uuid == uuid }
                ?: state.recent.firstOrNull { it.uuid == uuid }
                ?: state.favorites.firstOrNull { it.uuid == uuid }
        }
    }

    var showCountryDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showCategorySheet by rememberSaveable { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var showCustomSheet by rememberSaveable { mutableStateOf(false) }
    var editingCustom by remember { mutableStateOf<RadioStation?>(null) }

    LaunchedEffect(state.customError, showCustomSheet) {
        val err = state.customError
        if (err != null && !showCustomSheet) {
            android.widget.Toast.makeText(context, err.message, android.widget.Toast.LENGTH_SHORT).show()
            radioViewModel.clearCustomError()
        }
    }

    val isSearching = state.query.isNotBlank()
    val favoriteIds = state.favoriteIds

    val bentoPool = remember(activeStation, state.stations, isSearching) {
        if (isSearching) emptyList()
        else (listOfNotNull(activeStation) + state.stations).distinctBy { it.uuid }.take(3)
    }
    val bentoIds = remember(bentoPool) { bentoPool.mapTo(hashSetOf()) { it.uuid } }

    val topPicks = remember(state.stations, bentoIds, isSearching) {
        if (isSearching || state.stations.size < 5) emptyList()
        else state.stations.filterNot { bentoIds.contains(it.uuid) }.take(12)
    }
    val recentStations = remember(state.recent, isSearching) {
        if (isSearching) emptyList() else state.recent.take(12)
    }
    val mainStations = remember(state.stations, isSearching, bentoIds, topPicks) {
        if (isSearching) {
            state.stations
        } else {
            val topPickIds = topPicks.mapTo(hashSetOf()) { it.uuid }
            val remainder = state.stations.filterNot {
                bentoIds.contains(it.uuid) || topPickIds.contains(it.uuid)
            }
            remainder.ifEmpty { state.stations }
        }
    }
    val favoriteGroups = remember(
        state.favorites,
        state.favoriteSort,
        state.favoriteOrder
    ) {
        radioFavoriteGroups(
            items = state.favorites,
            sort = state.favoriteSort,
            locale = Locale.getDefault(),
            customOrder = state.favoriteOrder
        )
    }

    val playStation: (RadioStation, List<RadioStation>) -> Unit = { station, queue ->
        if (activeStation?.uuid == station.uuid) {
            playerViewModel.playPause()
        } else {
            playerViewModel.playLiveRadioStation(station, queue.ifEmpty { listOf(station) })
        }
    }

    val closeSearchSafely: () -> Unit = {
        searchExpanded = false
        focusManager.clearFocus()
        if (state.query.isNotEmpty()) {
            radioViewModel.setQuery("")
        }
    }

    val extraArtFor: (RadioStation) -> String? = { station ->
        if (station.uuid == currentSongRadioUuid) currentSongArtwork else null
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
        contentPadding = PaddingValues(top = topContentPadding, bottom = bottomListPadding)
    ) {
        item(key = "explore_chips") {
            exploreChipsRow()
        }

        item(key = "minimal_toolbar") {
            Spacer(modifier = Modifier.height(4.dp))
            RadioMinimalToolbar(
                state = state,
                onBgColor = onBgColor,
                searchActive = searchExpanded || isSearching,
                onOpenCountries = { showCountryDialog = true },
                onOpenCategoryPicker = { showCategorySheet = true },
                onOpenLanguages = { showLanguageDialog = true },
                onToggleSearch = {
                    if (searchExpanded || isSearching) {
                        closeSearchSafely()
                    } else {
                        searchExpanded = true
                    }
                },
                onOpenAddCustom = {
                    editingCustom = null
                    radioViewModel.clearCustomError()
                    showCustomSheet = true
                }
            )
        }

        item(key = "expandable_search") {
            AnimatedVisibility(
                visible = searchExpanded || isSearching,
                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
            ) {
                RadioInlineSearchField(
                    query = state.query,
                    onBgColor = onBgColor,
                    onQueryChange = radioViewModel::setQuery,
                    onClearOrClose = {
                        if (state.query.isNotEmpty()) {
                            radioViewModel.setQuery("")
                        } else {
                            searchExpanded = false
                            focusManager.clearFocus()
                        }
                    },
                    onSearchSubmit = { focusManager.clearFocus() }
                )
            }
        }

        if (!isSearching) {
            item(key = "underline_categories") {
                Spacer(modifier = Modifier.height(2.dp))
                RadioUnderlineCategoryStrip(
                    selected = state.category,
                    onBgColor = onBgColor,
                    onSelect = radioViewModel::selectCategory
                )
            }
        }

        if (state.showingCachedCatalog && !isSearching) {
            item(key = "cached_notice") {
                Spacer(modifier = Modifier.height(8.dp))
                RadioSubtleStatusBanner(
                    message = "Offline directory cache · Refresh when online",
                    actionLabel = "Retry",
                    onBgColor = onBgColor,
                    onAction = radioViewModel::retry
                )
            }
        }

        if (state.loading && state.stations.isEmpty()) {
            item(key = "loading_state") {
                RadioLoadingPlaceholder(onBgColor = onBgColor)
            }
        } else if (state.error != null && state.stations.isEmpty()) {
            item(key = "error_state") {
                RadioErrorPlaceholder(
                    message = state.error ?: "Unable to reach global radio directory",
                    onBgColor = onBgColor,
                    onRetry = radioViewModel::retry
                )
            }
        } else {
            if (bentoPool.isNotEmpty()) {
                item(key = "bento_hero") {
                    Spacer(modifier = Modifier.height(10.dp))
                    RadioEditorialBentoHero(
                        stations = bentoPool,
                        activeStation = activeStation,
                        isPlaying = isPlaying,
                        nowPlaying = nowPlaying,
                        favoriteIds = favoriteIds,
                        extraArtFor = extraArtFor,
                        artworkLoader = artworkLoader,
                        onPlayToggle = { station -> playStation(station, state.stations) },
                        onToggleFavorite = radioViewModel::toggleFavorite
                    )
                }
            }

            if (topPicks.isNotEmpty()) {
                item(key = "top_picks_header") {
                    Spacer(modifier = Modifier.height(18.dp))
                    RadioEditorialSectionHeader(
                        title = "Top Picks",
                        trailingLabel = if (state.selectedCountryCode == null) "Worldwide" else null,
                        onBgColor = onBgColor
                    )
                }
                item(key = "top_picks_rail") {
                    Spacer(modifier = Modifier.height(9.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = RadioGutter),
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        itemsIndexed(topPicks, key = { _, s -> "pick_${s.uuid}" }) { idx, station ->
                            RadioFullBleedPickCard(
                                station = station,
                                slotOffset = idx + 1,
                                isCurrent = activeStation?.uuid == station.uuid,
                                isPlaying = isPlaying && activeStation?.uuid == station.uuid,
                                isFavorite = favoriteIds.contains(station.uuid.lowercase(Locale.ROOT)),
                                nowPlaying = nowPlaying,
                                extraArtworkUrl = extraArtFor(station),
                                onBgColor = onBgColor,
                                artworkLoader = artworkLoader,
                                onClick = { playStation(station, state.stations) },
                                onToggleFavorite = { radioViewModel.toggleFavorite(station) }
                            )
                        }
                    }
                }
            }

            if (recentStations.isNotEmpty()) {
                item(key = "recent_header") {
                    Spacer(modifier = Modifier.height(18.dp))
                    RadioEditorialSectionHeader(
                        title = "Recently Tuned",
                        trailingLabel = "${recentStations.size}",
                        onBgColor = onBgColor
                    )
                }
                item(key = "recent_rail") {
                    Spacer(modifier = Modifier.height(9.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = RadioGutter),
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        itemsIndexed(recentStations, key = { _, s -> "recent_${s.uuid}" }) { idx, station ->
                            RadioFullBleedPickCard(
                                station = station,
                                slotOffset = idx,
                                isCurrent = activeStation?.uuid == station.uuid,
                                isPlaying = isPlaying && activeStation?.uuid == station.uuid,
                                isFavorite = favoriteIds.contains(station.uuid.lowercase(Locale.ROOT)),
                                nowPlaying = nowPlaying,
                                extraArtworkUrl = extraArtFor(station),
                                onBgColor = onBgColor,
                                artworkLoader = artworkLoader,
                                onClick = { playStation(station, recentStations) },
                                onToggleFavorite = { radioViewModel.toggleFavorite(station) }
                            )
                        }
                    }
                }
            }

            if (state.favorites.isNotEmpty() && !isSearching) {
                item(key = "favorites_header") {
                    Spacer(modifier = Modifier.height(18.dp))
                    RadioFavoritesHeaderRow(
                        count = state.favorites.size,
                        sort = state.favoriteSort,
                        listMode = state.stationListMode,
                        onBgColor = onBgColor,
                        onSelectSort = radioViewModel::setFavoriteSort,
                        onToggleListMode = { radioViewModel.setStationListMode(!state.stationListMode) }
                    )
                }

                if (state.stationListMode) {
                    favoriteGroups.forEach { group ->
                        if (!group.title.isNullOrBlank()) {
                            item(key = "fav_group_${group.key}") {
                                Text(
                                    text = group.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onBgColor.copy(alpha = 0.65f),
                                    modifier = Modifier.padding(
                                        start = RadioGutter,
                                        end = RadioGutter,
                                        top = 10.dp,
                                        bottom = 4.dp
                                    )
                                )
                            }
                        }
                        itemsIndexed(
                            items = group.items,
                            key = { _, s -> "fav_row_${s.uuid}" }
                        ) { index, station ->
                            RadioMinimalStationRow(
                                station = station,
                                slotOffset = index,
                                isCurrent = activeStation?.uuid == station.uuid,
                                isPlaying = isPlaying && activeStation?.uuid == station.uuid,
                                isFavorite = true,
                                nowPlaying = nowPlaying,
                                extraArtworkUrl = extraArtFor(station),
                                showDivider = index < group.items.lastIndex,
                                onBgColor = onBgColor,
                                artworkLoader = artworkLoader,
                                onClick = { playStation(station, state.favorites) },
                                onToggleFavorite = { radioViewModel.toggleFavorite(station) }
                            )
                        }
                    }
                } else {
                    item(key = "favorites_rail") {
                        Spacer(modifier = Modifier.height(9.dp))
                        val orderedFavorites = remember(favoriteGroups) {
                            favoriteGroups.flatMap { it.items }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = RadioGutter),
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            itemsIndexed(orderedFavorites, key = { _, s -> "fav_card_${s.uuid}" }) { idx, station ->
                                RadioFullBleedPickCard(
                                    station = station,
                                    slotOffset = idx + 2,
                                    isCurrent = activeStation?.uuid == station.uuid,
                                    isPlaying = isPlaying && activeStation?.uuid == station.uuid,
                                    isFavorite = true,
                                    nowPlaying = nowPlaying,
                                    extraArtworkUrl = extraArtFor(station),
                                    onBgColor = onBgColor,
                                    artworkLoader = artworkLoader,
                                    onClick = { playStation(station, orderedFavorites) },
                                    onToggleFavorite = { radioViewModel.toggleFavorite(station) }
                                )
                            }
                        }
                    }
                }
            }

            if (state.customStations.isNotEmpty() && !isSearching) {
                item(key = "custom_header") {
                    Spacer(modifier = Modifier.height(18.dp))
                    RadioEditorialSectionHeader(
                        title = "Your Custom Streams",
                        trailingLabel = "${state.customStations.size}",
                        onBgColor = onBgColor
                    )
                }
                itemsIndexed(
                    items = state.customStations,
                    key = { _, s -> "custom_${s.uuid}" }
                ) { index, station ->
                    RadioCustomStationRow(
                        station = station,
                        slotOffset = index,
                        isCurrent = activeStation?.uuid == station.uuid,
                        isPlaying = isPlaying && activeStation?.uuid == station.uuid,
                        isFavorite = favoriteIds.contains(station.uuid.lowercase(Locale.ROOT)),
                        nowPlaying = nowPlaying,
                        extraArtworkUrl = extraArtFor(station),
                        showDivider = index < state.customStations.lastIndex,
                        onBgColor = onBgColor,
                        artworkLoader = artworkLoader,
                        onClick = { playStation(station, state.customStations) },
                        onToggleFavorite = { radioViewModel.toggleFavorite(station) },
                        onEdit = {
                            editingCustom = station
                            radioViewModel.clearCustomError()
                            showCustomSheet = true
                        },
                        onDelete = { radioViewModel.deleteCustom(station) {} }
                    )
                }
            }

            item(key = "main_stations_header") {
                Spacer(modifier = Modifier.height(18.dp))
                val langSuffix = state.selectedLanguage?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                val sectionTitle = when {
                    isSearching -> "Search Results"
                    state.category == RadioCategory.Popular ->
                        "Popular Stations · ${shortCountryLabel(state)}$langSuffix"
                    else -> "${state.category.displayName} Stations$langSuffix"
                }
                RadioEditorialSectionHeader(
                    title = sectionTitle,
                    trailingLabel = if (state.stations.isNotEmpty()) "${state.stations.size} live" else null,
                    onBgColor = onBgColor
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (mainStations.isEmpty()) {
                item(key = "empty_stations") {
                    RadioEmptyPlaceholder(
                        isSearching = isSearching,
                        onBgColor = onBgColor,
                        onResetFilters = {
                            closeSearchSafely()
                            radioViewModel.selectCountry(null)
                            radioViewModel.selectLanguage(null)
                            radioViewModel.selectCategory(RadioCategory.Popular)
                        }
                    )
                }
            } else {
                itemsIndexed(
                    items = mainStations,
                    key = { _, s -> "main_${s.uuid}" }
                ) { index, station ->
                    RadioMinimalStationRow(
                        station = station,
                        slotOffset = index,
                        isCurrent = activeStation?.uuid == station.uuid,
                        isPlaying = isPlaying && activeStation?.uuid == station.uuid,
                        isFavorite = favoriteIds.contains(station.uuid.lowercase(Locale.ROOT)),
                        nowPlaying = nowPlaying,
                        extraArtworkUrl = extraArtFor(station),
                        showDivider = index < mainStations.lastIndex,
                        onBgColor = onBgColor,
                        artworkLoader = artworkLoader,
                        onClick = { playStation(station, state.stations) },
                        onToggleFavorite = { radioViewModel.toggleFavorite(station) }
                    )
                }
            }

            if (state.canLoadMore || state.loadingMore) {
                item(key = "load_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = RadioGutter, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.loadingMore) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            OutlinedButton(
                                onClick = radioViewModel::loadMore,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, onBgColor.copy(alpha = 0.14f))
                            ) {
                                Text(
                                    text = "Load more stations",
                                    color = onBgColor.copy(alpha = 0.88f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCountryDialog) {
        RadioDirectoryDialog(
            title = "Select Country",
            allLabel = "All Regions (Worldwide)",
            entries = state.countries,
            selectedKey = state.selectedCountryCode,
            isCountry = true,
            onDismiss = { showCountryDialog = false },
            onSelect = { entry ->
                radioViewModel.selectCountry(entry?.code)
                showCountryDialog = false
            }
        )
    }

    if (showLanguageDialog) {
        RadioDirectoryDialog(
            title = "Select Language",
            allLabel = "All Languages",
            entries = state.languages,
            selectedKey = state.selectedLanguage,
            isCountry = false,
            onDismiss = { showLanguageDialog = false },
            onSelect = { entry ->
                radioViewModel.selectLanguage(entry?.name)
                showLanguageDialog = false
            }
        )
    }

    if (showCategorySheet) {
        RadioCategoryPickerSheet(
            selected = state.category,
            onDismiss = { showCategorySheet = false },
            onSelect = { category ->
                radioViewModel.selectCategory(category)
                showCategorySheet = false
            }
        )
    }

    if (showCustomSheet) {
        CustomRadioSheet(
            station = editingCustom,
            saving = state.savingCustom,
            error = state.customError,
            imported = state.customImport,
            onDismiss = {
                showCustomSheet = false
                editingCustom = null
                radioViewModel.clearCustomError()
            },
            onChanged = radioViewModel::clearCustomError,
            onImport = radioViewModel::importCustom,
            onSave = { name, streamUrl, imageUrl ->
                radioViewModel.saveCustom(
                    name = name,
                    url = streamUrl,
                    image = imageUrl,
                    existing = editingCustom
                ) {
                    showCustomSheet = false
                    editingCustom = null
                }
            }
        )
    }
}

@Composable
private fun RadioMinimalToolbar(
    state: LiveRadioUiState,
    onBgColor: Color,
    searchActive: Boolean,
    onOpenCountries: () -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onOpenLanguages: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenAddCustom: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val countryFlag = state.selectedCountryCode?.let(::countryFlagEmoji)
    val countryText = shortCountryLabel(state)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RadioGutter, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Full un-truncated Country selector matching Concept 2 editorial breathing room
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenCountries)
                .padding(vertical = 6.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!countryFlag.isNullOrBlank()) {
                Text(text = countryFlag, fontSize = 15.sp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = countryText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = onBgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Choose country",
                tint = onBgColor.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }

        // Right: Clean uncrowded icon utilities
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val languageSelected = !state.selectedLanguage.isNullOrBlank()
            IconButton(
                onClick = onOpenLanguages,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = state.selectedLanguage ?: "Language filter",
                    tint = if (languageSelected) colors.primary else onBgColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onOpenCategoryPicker,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Browse genres",
                    tint = if (state.category != RadioCategory.Popular) colors.primary else onBgColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (searchActive) "Close search" else "Search radio",
                    tint = if (searchActive) colors.primary else onBgColor.copy(alpha = 0.82f),
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(
                onClick = onOpenAddCustom,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add custom stream",
                    tint = onBgColor.copy(alpha = 0.86f),
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun RadioInlineSearchField(
    query: String,
    onBgColor: Color,
    onQueryChange: (String) -> Unit,
    onClearOrClose: () -> Unit,
    onSearchSubmit: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val isWinterFrostRadio = com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActive()
    val isLightRadioSurface = (onBgColor.red + onBgColor.green + onBgColor.blue) < 1.5f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RadioGutter, vertical = 6.dp)
            .height(42.dp)
            .holidaySnowLedge(
                id = "radio_search_bar",
                cornerRadius = 16.dp,
                open = true,
            )
            .clip(RoundedCornerShape(16.dp))
            .background(onBgColor.copy(alpha = 0.08f))
    ) {
        com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay(
            modifier = Modifier.matchParentSize(),
            cornerRadius = 16.dp,
            isLightSurface = isLightRadioSurface,
            compact = true,
            enabled = isWinterFrostRadio,
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = onBgColor.copy(alpha = 0.55f),
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search FM, city, genre or country...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = onBgColor.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = onBgColor),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            IconButton(onClick = onClearOrClose, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = onBgColor.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun RadioUnderlineCategoryStrip(
    selected: RadioCategory,
    onBgColor: Color,
    onSelect: (RadioCategory) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = RadioGutter),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(RadioCategory.entries, key = { it.name }) { category ->
            val isSelected = category == selected
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) onBgColor else onBgColor.copy(alpha = 0.55f),
                animationSpec = tween(200),
                label = "radioCatColor"
            )
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(category) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MorphingMetroIcon(
                        selected = isSelected,
                        outlinedIcon = category.outlinedIcon(),
                        filledIcon = category.filledIcon(),
                        contentDescription = null,
                        tint = if (isSelected) colors.primary else contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = category.displayName,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(if (isSelected) 20.dp else 0.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.primary else Color.Transparent)
                )
            }
        }
    }
}

@Composable
private fun RadioEditorialBentoHero(
    stations: List<RadioStation>,
    activeStation: RadioStation?,
    isPlaying: Boolean,
    nowPlaying: String,
    favoriteIds: Set<String>,
    extraArtFor: (RadioStation) -> String?,
    artworkLoader: coil.ImageLoader,
    onPlayToggle: (RadioStation) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit
) {
    val lead = stations.firstOrNull() ?: return
    val side = stations.drop(1)

    if (side.isEmpty()) {
        BentoLeadHeroCard(
            station = lead,
            slotOffset = 0,
            isCurrent = activeStation?.uuid == lead.uuid,
            isPlaying = isPlaying && activeStation?.uuid == lead.uuid,
            isFavorite = favoriteIds.contains(lead.uuid.lowercase(Locale.ROOT)),
            nowPlaying = nowPlaying,
            extraArtworkUrl = extraArtFor(lead),
            artworkLoader = artworkLoader,
            onPlayToggle = { onPlayToggle(lead) },
            onToggleFavorite = { onToggleFavorite(lead) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = RadioGutter)
                .height(164.dp)
        )
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RadioGutter)
            .height(BentoHeight),
        horizontalArrangement = Arrangement.spacedBy(BentoGap)
    ) {
        BentoLeadHeroCard(
            station = lead,
            slotOffset = 0,
            isCurrent = activeStation?.uuid == lead.uuid,
            isPlaying = isPlaying && activeStation?.uuid == lead.uuid,
            isFavorite = favoriteIds.contains(lead.uuid.lowercase(Locale.ROOT)),
            nowPlaying = nowPlaying,
            extraArtworkUrl = extraArtFor(lead),
            artworkLoader = artworkLoader,
            onPlayToggle = { onPlayToggle(lead) },
            onToggleFavorite = { onToggleFavorite(lead) },
            modifier = Modifier
                .weight(1.06f)
                .fillMaxHeight()
        )

        Column(
            modifier = Modifier
                .weight(0.94f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(BentoGap)
        ) {
            side.forEachIndexed { idx, station ->
                BentoCompactGradientCard(
                    station = station,
                    slotOffset = idx + 1,
                    isCurrent = activeStation?.uuid == station.uuid,
                    isPlaying = isPlaying && activeStation?.uuid == station.uuid,
                    extraArtworkUrl = extraArtFor(station),
                    artworkLoader = artworkLoader,
                    onClick = { onPlayToggle(station) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun BentoLeadHeroCard(
    station: RadioStation,
    slotOffset: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    nowPlaying: String,
    extraArtworkUrl: String?,
    artworkLoader: coil.ImageLoader,
    onPlayToggle: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = rememberStationVisual(station, extraArtworkUrl, slotOffset)
    val style = visual.style
    val startColor by animateColorAsState(style.heroStartColor, tween(320), label = "heroStart")
    val endColor by animateColorAsState(style.heroEndColor, tween(320), label = "heroEnd")
    var imageFailed by remember(station.uuid, visual.artworkUrl) { mutableStateOf(false) }
    val showArtwork = visual.artworkUrl.isNotBlank() && !imageFailed

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        lerp(endColor, startColor, 0.35f),
                        startColor,
                        endColor
                    )
                )
            )
            .clickable(onClick = onPlayToggle)
    ) {
        // Warm atmospheric glow aligned right-center
        Box(
            modifier = Modifier
                .size(160.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 34.dp, y = (-8).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            style.accentColor.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Organic blended disc artwork on right (no pasted neon sticker box!) OR subtle radio watermark
        if (showArtwork) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 18.dp, y = (-6).dp)
                    .size(92.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .background(Color.Black.copy(alpha = 0.22f))
            ) {
                val context = LocalContext.current
                AsyncImage(
                    model = remember(visual.artworkUrl) {
                        ImageRequest.Builder(context)
                            .data(visual.artworkUrl)
                            .crossfade(180)
                            .build()
                    },
                    imageLoader = artworkLoader,
                    contentDescription = station.name,
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.92f)
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.Sensors,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 12.dp, y = (-10).dp)
                    .size(96.dp)
            )
        }

        // Bottom contrast scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveBadgePill(
                    label = if (isCurrent) "ON AIR" else "FEATURED",
                    pulse = isCurrent && isPlaying
                )

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.26f))
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) FavoriteGold else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = station.name,
                    color = Color.White,
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (isCurrent && isPlaying) Modifier.basicMarquee() else Modifier
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = when {
                    isCurrent && nowPlaying.isNotBlank() -> nowPlaying
                    else -> formatCompactMeta(station)
                }
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCurrent) {
                        RadioEqualizerBars(
                            playing = isPlaying,
                            color = Color.White,
                            modifier = Modifier.height(13.dp)
                        )
                    } else {
                        val badgeText = station.qualityLabel.ifBlank {
                            countryFlagEmoji(station.countryCode) ?: "LIVE FM"
                        }
                        Text(
                            text = badgeText,
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(onClick = onPlayToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color(0xFF0E1118),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoCompactGradientCard(
    station: RadioStation,
    slotOffset: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    extraArtworkUrl: String?,
    artworkLoader: coil.ImageLoader,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = rememberStationVisual(station, extraArtworkUrl, slotOffset)
    val style = visual.style
    val startColor by animateColorAsState(style.heroStartColor, tween(320), label = "sideStart")
    val endColor by animateColorAsState(style.heroEndColor, tween(320), label = "sideEnd")
    var imageFailed by remember(station.uuid, visual.artworkUrl) { mutableStateOf(false) }
    val showArtwork = visual.artworkUrl.isNotBlank() && !imageFailed
    val fallbackIcon = editorialPlaceholderIcon(station.uuid)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = station.name,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                // Clean translucent emblem / blended circle art (no boxy white monogram square)
                if (showArtwork) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .background(Color.Black.copy(alpha = 0.25f))
                    ) {
                        AsyncImage(
                            model = visual.artworkUrl,
                            imageLoader = artworkLoader,
                            contentDescription = station.name,
                            contentScale = ContentScale.Crop,
                            onError = { imageFailed = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCurrent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioEqualizerBars(
                            playing = isPlaying,
                            color = Color.White,
                            modifier = Modifier.height(11.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isPlaying) "LIVE" else "PAUSED",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = station.tags.firstOrNull()
                            ?.replaceFirstChar { it.uppercase() }
                            ?: station.country.ifBlank { "Live FM" },
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurrent) Color.White else Color.White.copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = if (isCurrent) Color(0xFF0E1118) else Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RadioFullBleedPickCard(
    station: RadioStation,
    slotOffset: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    nowPlaying: String,
    extraArtworkUrl: String?,
    onBgColor: Color,
    artworkLoader: coil.ImageLoader,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visual = rememberStationVisual(station, extraArtworkUrl, slotOffset)

    Column(
        modifier = Modifier
            .width(PickTileSize)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.size(PickTileSize)) {
            RadioColorMatchedArtworkTile(
                station = station,
                visual = visual,
                artworkLoader = artworkLoader,
                cornerRadius = 16.dp,
                uniformInset = 6.dp,
                modifier = Modifier.fillMaxSize()
            )

            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.dp, colors.primary, RoundedCornerShape(16.dp))
                )
            }

            // Minimal translucent Favorite toggle top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(25.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) FavoriteGold else Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(14.dp)
                )
            }

            if (isCurrent) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioEqualizerBars(
                        playing = isPlaying,
                        color = colors.primary,
                        modifier = Modifier.height(9.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPlaying) "LIVE" else "PAUSED",
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = station.name,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isCurrent) colors.primary else onBgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (isCurrent && isPlaying) Modifier.basicMarquee() else Modifier
        )

        val subtitle = when {
            isCurrent && nowPlaying.isNotBlank() -> nowPlaying
            else -> {
                val flag = countryFlagEmoji(station.countryCode)
                listOfNotNull(station.country.ifBlank { null }, flag).joinToString(" ")
                    .ifBlank { station.tags.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: "Live FM" }
            }
        }
        Text(
            text = subtitle,
            fontSize = 11.sp,
            color = if (isCurrent && nowPlaying.isNotBlank()) {
                colors.primary.copy(alpha = 0.85f)
            } else {
                onBgColor.copy(alpha = 0.58f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RadioMinimalStationRow(
    station: RadioStation,
    slotOffset: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    nowPlaying: String,
    extraArtworkUrl: String?,
    showDivider: Boolean,
    onBgColor: Color,
    artworkLoader: coil.ImageLoader,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    trailingExtra: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val visual = rememberStationVisual(station, extraArtworkUrl, slotOffset)
    val rowBg = if (isCurrent) colors.primary.copy(alpha = 0.11f) else Color.Transparent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isCurrent) 10.dp else 0.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCurrent) 10.dp else RadioGutter,
                    vertical = 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioColorMatchedArtworkTile(
                station = station,
                visual = visual,
                artworkLoader = artworkLoader,
                cornerRadius = 11.dp,
                uniformInset = 3.dp,
                modifier = Modifier.size(46.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCurrent) colors.primary else onBgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (isCurrent && isPlaying) Modifier.basicMarquee() else Modifier
                )
                Spacer(modifier = Modifier.height(2.dp))
                val metaLine = when {
                    isCurrent && nowPlaying.isNotBlank() -> nowPlaying
                    else -> formatRowMeta(station)
                }
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCurrent && nowPlaying.isNotBlank()) {
                        colors.primary.copy(alpha = 0.88f)
                    } else {
                        onBgColor.copy(alpha = 0.58f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isCurrent) {
                Spacer(modifier = Modifier.width(8.dp))
                RadioEqualizerBars(
                    playing = isPlaying,
                    color = colors.primary,
                    modifier = Modifier.height(14.dp)
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) FavoriteGold else onBgColor.copy(alpha = 0.48f),
                    modifier = Modifier.size(17.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCurrent) colors.primary else onBgColor.copy(alpha = 0.08f)
                    )
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = if (isCurrent) colors.onPrimary else onBgColor.copy(alpha = 0.86f),
                    modifier = Modifier.size(17.dp)
                )
            }

            if (trailingExtra != null) {
                trailingExtra()
            }
        }

        if (showDivider && !isCurrent) {
            HorizontalDivider(
                modifier = Modifier.padding(start = RadioGutter + 58.dp, end = RadioGutter),
                thickness = 0.6.dp,
                color = onBgColor.copy(alpha = 0.07f)
            )
        }
    }
}

@Composable
private fun RadioCustomStationRow(
    station: RadioStation,
    slotOffset: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    nowPlaying: String,
    extraArtworkUrl: String?,
    showDivider: Boolean,
    onBgColor: Color,
    artworkLoader: coil.ImageLoader,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    RadioMinimalStationRow(
        station = station,
        slotOffset = slotOffset,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        isFavorite = isFavorite,
        nowPlaying = nowPlaying,
        extraArtworkUrl = extraArtworkUrl,
        showDivider = showDivider,
        onBgColor = onBgColor,
        artworkLoader = artworkLoader,
        onClick = onClick,
        onToggleFavorite = onToggleFavorite,
        trailingExtra = {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Stream options",
                        tint = onBgColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit stream") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove stream") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    )
}

/**
 * Full-bleed color-matched square/rounded station artwork:
 * - Uniform solid-backdrop logos use exact sampled background + subtle inset so seams vanish.
 * - Photo/complex logos render true edge-to-edge Crop (0dp padding) to prevent ugly purple/blue borders.
 * - Stations without artwork render Concept-2 style two-tone gradients + glowing vector emblems.
 */
@Composable
private fun RadioColorMatchedArtworkTile(
    station: RadioStation,
    visual: ResolvedStationVisual,
    artworkLoader: coil.ImageLoader,
    cornerRadius: Dp,
    uniformInset: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val style = visual.style
    val fillColor by animateColorAsState(
        targetValue = style.tileFillColor,
        animationSpec = tween(260),
        label = "tileFill"
    )
    var imageFailed by remember(station.uuid, visual.artworkUrl) { mutableStateOf(false) }
    val showFallback = visual.artworkUrl.isBlank() || imageFailed
    val shape = RoundedCornerShape(cornerRadius)
    val subtleRing = if (fillColor.luminance() < 0.05f) Color.White.copy(alpha = 0.1f) else Color.Transparent

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (showFallback) {
                    Brush.linearGradient(
                        colors = listOf(
                            style.heroStartColor,
                            lerp(style.heroStartColor, style.heroEndColor, 0.7f)
                        )
                    )
                } else {
                    SolidColor(fillColor)
                }
            )
            .then(
                if (subtleRing.alpha > 0f) Modifier.border(0.75.dp, subtleRing, shape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!showFallback) {
            val useUniformFit = style.tileHasUniformEdge
            AsyncImage(
                model = remember(visual.artworkUrl) {
                    ImageRequest.Builder(context)
                        .data(visual.artworkUrl)
                        .crossfade(180)
                        .build()
                },
                imageLoader = artworkLoader,
                contentDescription = station.name,
                contentScale = if (useUniformFit) ContentScale.Fit else ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (useUniformFit) uniformInset else 0.dp)
            )
        } else {
            // Concept-2 editorial placeholder emblem: soft radial glow + crisp vector radio wave/mic/tower
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                style.accentColor.copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = editorialPlaceholderIcon(station.uuid),
                    contentDescription = station.name,
                    tint = style.accentColor.copy(alpha = 0.90f),
                    modifier = Modifier.fillMaxSize(0.46f)
                )
            }
        }
    }
}

@Composable
private fun rememberStationVisual(
    station: RadioStation,
    extraArtworkUrl: String?,
    slotOffset: Int
): ResolvedStationVisual {
    val context = LocalContext.current
    val peek = remember(station.uuid, station.faviconUrl, extraArtworkUrl, slotOffset) {
        RadioPaletteCache.peekVisual(station, extraArtworkUrl, slotOffset)
    }
    val visualState by produceState(
        initialValue = peek,
        key1 = station.uuid,
        key2 = station.faviconUrl,
        key3 = Triple(extraArtworkUrl, slotOffset, station.homepageUrl)
    ) {
        value = RadioPaletteCache.resolveStationVisual(
            context = context,
            station = station,
            extraArtworkUrl = extraArtworkUrl,
            slotOffset = slotOffset
        )
    }
    return visualState
}

@Composable
private fun LiveBadgePill(
    label: String,
    pulse: Boolean
) {
    val transition = rememberInfiniteTransition(label = "liveDot")
    val dotScale by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotScale"
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.34f))
            .padding(horizontal = 8.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.5.dp)
                .scale(if (pulse) dotScale else 1f)
                .clip(CircleShape)
                .background(if (pulse) LiveRedDot else Color.White.copy(alpha = 0.82f))
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun RadioEqualizerBars(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radioEq")
    val animA by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "eqA"
    )
    val animB by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "eqB"
    )
    val animC by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(360), RepeatMode.Reverse),
        label = "eqC"
    )

    val a by animateFloatAsState(if (playing) animA else 0.38f, label = "staticA")
    val b by animateFloatAsState(if (playing) animB else 0.72f, label = "staticB")
    val c by animateFloatAsState(if (playing) animC else 0.48f, label = "staticC")

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(a, b, c).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight(fraction.coerceIn(0.2f, 1f))
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun RadioEditorialSectionHeader(
    title: String,
    trailingLabel: String?,
    onBgColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RadioGutter),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = onBgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (!trailingLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.labelMedium,
                color = onBgColor.copy(alpha = 0.52f),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun RadioFavoritesHeaderRow(
    count: Int,
    sort: RadioFavoriteSort,
    listMode: Boolean,
    onBgColor: Color,
    onSelectSort: (RadioFavoriteSort) -> Unit,
    onToggleListMode: () -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RadioGutter),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Favorites",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = onBgColor
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = onBgColor.copy(alpha = 0.55f)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { sortMenuExpanded = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort favorites",
                        tint = onBgColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = sort.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = onBgColor.copy(alpha = 0.75f),
                        maxLines = 1
                    )
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    RadioFavoriteSort.entries
                        .filterNot { it == RadioFavoriteSort.Custom }
                        .forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                trailingIcon = if (option == sort) {
                                    { Icon(Icons.Rounded.Check, null) }
                                } else null,
                                onClick = {
                                    sortMenuExpanded = false
                                    onSelectSort(option)
                                }
                            )
                        }
                }
            }

            IconButton(onClick = onToggleListMode, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (listMode) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                    contentDescription = "Toggle layout",
                    tint = onBgColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun RadioSubtleStatusBanner(
    message: String,
    actionLabel: String,
    onBgColor: Color,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RadioGutter)
            .clip(RoundedCornerShape(12.dp))
            .background(onBgColor.copy(alpha = 0.07f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium,
            color = onBgColor.copy(alpha = 0.78f),
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
            Text(actionLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RadioLoadingPlaceholder(onBgColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Tuning global stations...",
            style = MaterialTheme.typography.bodyMedium,
            color = onBgColor.copy(alpha = 0.68f)
        )
    }
}

@Composable
private fun RadioErrorPlaceholder(
    message: String,
    onBgColor: Color,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Radio,
            contentDescription = null,
            tint = onBgColor.copy(alpha = 0.5f),
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = onBgColor.copy(alpha = 0.76f)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(onClick = onRetry, shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Retry")
        }
    }
}

@Composable
private fun RadioEmptyPlaceholder(
    isSearching: Boolean,
    onBgColor: Color,
    onResetFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isSearching) "No matching radio stations found" else "No stations for this filter yet",
            style = MaterialTheme.typography.bodyMedium,
            color = onBgColor.copy(alpha = 0.72f)
        )
        Spacer(modifier = Modifier.height(10.dp))
        TextButton(onClick = onResetFilters) {
            Text("Show Worldwide Popular")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RadioCategoryPickerSheet(
    selected: RadioCategory,
    onDismiss: () -> Unit,
    onSelect: (RadioCategory) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Browse Radio Genres",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            RadioCategory.entries.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { category ->
                        val active = category == selected
                        Surface(
                            onClick = { onSelect(category) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MorphingMetroIcon(
                                    selected = active,
                                    outlinedIcon = category.outlinedIcon(),
                                    filledIcon = category.filledIcon(),
                                    contentDescription = null,
                                    tint = if (active) colors.onPrimaryContainer else colors.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = category.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioDirectoryDialog(
    title: String,
    allLabel: String,
    entries: List<RadioDirectoryEntry>,
    selectedKey: String?,
    isCountry: Boolean,
    onDismiss: () -> Unit,
    onSelect: (RadioDirectoryEntry?) -> Unit
) {
    var filter by rememberSaveable(title) { mutableStateOf("") }
    var sortByName by rememberSaveable(title) { mutableStateOf(true) }
    val filtered = remember(entries, filter, sortByName) {
        val needle = filter.trim().lowercase(Locale.ROOT)
        val deduplicated = entries.distinctBy { "${it.code.trim().uppercase(Locale.ROOT)}_${it.name.trim().lowercase(Locale.ROOT)}" }
        val matched = if (needle.isEmpty()) deduplicated else deduplicated.filter {
            it.name.lowercase(Locale.ROOT).contains(needle) ||
                it.code.lowercase(Locale.ROOT).contains(needle)
        }
        if (sortByName) {
            matched.sortedWith(
                compareBy<RadioDirectoryEntry> { it.name.lowercase(Locale.ROOT) }
                    .thenByDescending { it.stationCount }
            )
        } else {
            matched.sortedByDescending { it.stationCount }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold)
                Surface(
                    onClick = { sortByName = !sortByName },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (sortByName) "A–Z" else "Popular",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text("Filter list...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    item(key = "all_entry") {
                        val isAll = selectedKey.isNullOrBlank()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(null) }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = allLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isAll) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (isAll) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    items(
                        items = filtered,
                        key = { "${it.code.trim().uppercase(Locale.ROOT)}_${it.name.trim().lowercase(Locale.ROOT)}" }
                    ) { entry ->
                        val active = if (isCountry) {
                            entry.code.equals(selectedKey, ignoreCase = true)
                        } else {
                            entry.name.equals(selectedKey, ignoreCase = true)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(entry) }
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val flag = if (isCountry) countryFlagEmoji(entry.code) else null
                            if (!flag.isNullOrBlank()) {
                                Text(text = flag, fontSize = 15.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${entry.stationCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (active) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

private fun editorialPlaceholderIcon(seed: String): ImageVector =
    EditorialPlaceholderIcons[curatedPaletteIndex(seed) % EditorialPlaceholderIcons.size]

private fun shortCountryLabel(state: LiveRadioUiState): String {
    val code = state.selectedCountryCode?.trim().orEmpty()
    if (code.isEmpty()) return "Worldwide"
    val match = state.countries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.name
    if (!match.isNullOrBlank()) return match
    return runCatching { Locale.Builder().setRegion(code.uppercase(Locale.ROOT)).build().displayCountry }
        .getOrNull().orEmpty().ifBlank { code }
}

private fun formatCompactMeta(station: RadioStation): String {
    val flag = countryFlagEmoji(station.countryCode)
    val countryPart = listOfNotNull(flag, station.country.ifBlank { null }).joinToString(" ")
    val tag = station.tags.firstOrNull()?.replaceFirstChar { it.uppercase() }
    return listOfNotNull(
        countryPart.ifBlank { null },
        tag,
        station.qualityLabel.ifBlank { null }
    ).joinToString(" · ").ifBlank { "Live FM Stream" }
}

private fun formatRowMeta(station: RadioStation): String {
    val flag = countryFlagEmoji(station.countryCode)
    val quality = station.qualityLabel.ifBlank { null }
    val tag = station.tags.firstOrNull()?.replaceFirstChar { it.uppercase() }
    val place = station.country.ifBlank { null }
    return listOfNotNull(
        listOfNotNull(flag, quality ?: place).joinToString(" ").ifBlank { null },
        if (quality != null) place else null,
        tag
    ).distinct().joinToString(" · ").ifBlank { "Live FM Stream" }
}

private fun countryFlagEmoji(code: String): String? {
    val normalized = code.trim().uppercase(Locale.ROOT)
    if (normalized.length != 2 || normalized.any { it !in 'A'..'Z' }) return null
    val first = Character.toChars(0x1F1E6 + (normalized[0].code - 'A'.code))
    val second = Character.toChars(0x1F1E6 + (normalized[1].code - 'A'.code))
    return String(first) + String(second)
}
