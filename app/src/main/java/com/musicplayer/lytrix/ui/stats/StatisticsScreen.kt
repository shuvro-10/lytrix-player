@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.musicplayer.lytrix.ui.stats

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.musicplayer.lytrix.stats.ListeningInsightsData
import com.musicplayer.lytrix.stats.ListeningInsightsRepository
import com.musicplayer.lytrix.stats.RankedArtistStat
import com.musicplayer.lytrix.stats.RankedTrackStat
import com.musicplayer.lytrix.stats.StatsPeriod
import com.musicplayer.lytrix.stats.WrappedSourceFilter
import com.musicplayer.lytrix.ui.SettingsViewModel
import com.musicplayer.lytrix.ui.screens.settings.segmentedGroupShape
import com.musicplayer.lytrix.ui.theme.LocalAccentColor
import com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme
import com.musicplayer.lytrix.ui.theme.LocalIsPureBlack
import com.musicplayer.lytrix.widget.CapsuleDeckWidgetReceiver
import com.musicplayer.lytrix.widget.InsightsWidgetReceiver
import com.musicplayer.lytrix.widget.PlaylistsWidgetReceiver
import com.musicplayer.lytrix.widget.TurntableWidgetReceiver
import compose.icons.TablerIcons
import compose.icons.tablericons.FileText
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Metrolist-style Statistics screen backed by [ListeningInsightsRepository], preserving all
 * existing Room `PlaytimeEntity` and `detailed_playtime` backup data while adding Overview Grid,
 * GitHub-style Activity Heatmap, 24h Hourly Activity Chart, Top Songs/Artists, Wrapped & Share tools.
 */
@Composable
fun StatisticsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
) {
    val audioPlaytimeMs by viewModel.audioPlaytimeMs.collectAsStateWithLifecycle()
    val videoPlaytimeMs by viewModel.videoPlaytimeMs.collectAsStateWithLifecycle()
    val weeklyPlaytimeMs by viewModel.weeklyPlaytimeMs.collectAsStateWithLifecycle()

    StatisticsScreenContent(
        audioPlaytimeMs = audioPlaytimeMs,
        videoPlaytimeMs = videoPlaytimeMs,
        weeklyPlaytimeMs = weeklyPlaytimeMs,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
internal fun StatisticsScreenContent(
    audioPlaytimeMs: Long,
    videoPlaytimeMs: Long,
    weeklyPlaytimeMs: Long,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isPureBlack = LocalIsPureBlack.current
    val isDark = LocalIsDarkTheme.current
    val bgColor = if (isPureBlack && isDark) Color.Black else MaterialTheme.colorScheme.background
    val accentColor = LocalAccentColor.current

    var selectedPeriod by rememberSaveable { mutableStateOf(StatsPeriod.ALL_TIME) }
    var selectedSource by rememberSaveable { mutableStateOf(WrappedSourceFilter.ALL) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var insightsData by remember { mutableStateOf<ListeningInsightsData?>(null) }

    var showWrappedDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var shareSheetTab by remember { mutableStateOf<ShareStatsTab?>(null) }
    var showTimeTransferDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedPeriod, selectedSource, refreshKey) {
        insightsData = ListeningInsightsRepository.load(
            context = context,
            period = selectedPeriod,
            sourceFilter = selectedSource,
        )
    }

    val currentData = insightsData

    Scaffold(
        containerColor = bgColor,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Statistics",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, shapes = IconButtonDefaults.shapes()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    if (currentData != null && currentData.totalPlaysCount > 0) {
                        IconButton(onClick = { showShareDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share Statistics",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bgColor,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "filters") {
                StatisticsFiltersBar(
                    selectedPeriod = selectedPeriod,
                    selectedSource = selectedSource,
                    onPeriodSelected = { selectedPeriod = it },
                    onSourceSelected = { selectedSource = it },
                )
            }

            item(key = "wrapped_banner") {
                WrappedPromoBanner(onClick = { showWrappedDialog = true })
            }

            if (currentData == null) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                val displayTotalMs = when {
                    selectedSource == WrappedSourceFilter.ALL && selectedPeriod == StatsPeriod.ALL_TIME ->
                        maxOf(currentData.totalPlaytimeMs, audioPlaytimeMs + videoPlaytimeMs)
                    selectedSource == WrappedSourceFilter.ALL && selectedPeriod == StatsPeriod.LAST_7_DAYS ->
                        maxOf(currentData.periodPlaytimeMs, weeklyPlaytimeMs)
                    else -> currentData.periodPlaytimeMs
                }

                item(key = "overview") {
                    StatisticsSectionCard(title = "Overview") {
                        OverviewGrid(
                            totalPlays = currentData.totalPlaysCount,
                            totalTimeMs = displayTotalMs,
                            audioMs = audioPlaytimeMs,
                            videoMs = videoPlaytimeMs,
                            showAudioVideoSplit = selectedSource == WrappedSourceFilter.ALL && selectedPeriod == StatsPeriod.ALL_TIME,
                            uniqueTracks = currentData.uniqueTracksCount,
                            uniqueArtists = currentData.uniqueArtistsCount,
                            longestStreakDays = currentData.longestStreakDays,
                        )
                    }
                }

                item(key = "heatmap") {
                    StatisticsSectionCard(title = "Activity") {
                        ActivityHeatmapCard(
                            dailyPlaysMap = currentData.dailyPlaysMap,
                            currentStreakDays = currentData.currentStreakDays,
                            longestStreakDays = currentData.longestStreakDays,
                        )
                    }
                }

                item(key = "hourly") {
                    StatisticsSectionCard(title = "Listening by Hour") {
                        HourlyActivityCard(
                            playsByHour = currentData.playsByHour,
                            peakHour = currentData.peakHour,
                            bandTitle = currentData.listeningBand.title,
                        )
                    }
                }

                if (currentData.topTracks.isNotEmpty()) {
                    item(key = "top_songs") {
                        StatisticsSectionCard(title = "Top Songs") {
                            TopTracksCarousel(tracks = currentData.topTracks.take(10))
                        }
                    }
                }

                if (currentData.topArtists.isNotEmpty()) {
                    item(key = "top_artists") {
                        StatisticsSectionCard(title = "Top Artists") {
                            TopArtistsCarousel(artists = currentData.topArtists.take(10))
                        }
                    }
                }
            }

            item(key = "tools") {
                StatisticsSectionCard(title = "Share & Tools") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatisticsToolRow(
                            title = "Receiptify & Taste Card",
                            subtitle = "Print Receiptify slip or export shareable Taste Poster",
                            icon = TablerIcons.FileText,
                            isFirst = true,
                            isLast = false,
                            onClick = { shareSheetTab = ShareStatsTab.RECEIPT },
                        )
                        StatisticsToolRow(
                            title = "Time & Stats Transfer",
                            subtitle = "Merge play counts & listening history between songs",
                            icon = Icons.Outlined.SwapHoriz,
                            isFirst = false,
                            isLast = true,
                            onClick = { showTimeTransferDialog = true },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Home Screen Widgets",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    val widgetChoices = listOf(
                        "Turntable" to TurntableWidgetReceiver::class.java,
                        "Capsule" to CapsuleDeckWidgetReceiver::class.java,
                        "Insights" to InsightsWidgetReceiver::class.java,
                        "Playlists" to PlaylistsWidgetReceiver::class.java,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        widgetChoices.forEach { (label, receiverCls) ->
                            Surface(
                                onClick = {
                                    val awm = AppWidgetManager.getInstance(context)
                                    val provider = ComponentName(context, receiverCls)
                                    if (awm.isRequestPinAppWidgetSupported) {
                                        awm.requestPinAppWidget(provider, null, null)
                                    } else {
                                        Toast.makeText(context, "Add from launcher widget picker", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = label,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWrappedDialog) {
        WrappedStoryDialog(
            onDismiss = { showWrappedDialog = false },
            onOpenReceipt = { shareSheetTab = ShareStatsTab.RECEIPT },
        )
    }

    if (showShareDialog && currentData != null) {
        val shareTimeMs = when {
            selectedSource == WrappedSourceFilter.ALL && selectedPeriod == StatsPeriod.ALL_TIME ->
                maxOf(currentData.totalPlaytimeMs, audioPlaytimeMs + videoPlaytimeMs)
            selectedSource == WrappedSourceFilter.ALL && selectedPeriod == StatsPeriod.LAST_7_DAYS ->
                maxOf(currentData.periodPlaytimeMs, weeklyPlaytimeMs)
            else -> currentData.periodPlaytimeMs
        }
        MetrolistWrappedShareDialog(
            year = LocalDate.now().year,
            periodLabel = "${selectedPeriod.label} • ${selectedSource.label}",
            userName = currentData.userName,
            totalPlays = currentData.totalPlaysCount,
            durationText = ListeningInsightsRepository.formatDurationReadable(shareTimeMs).ifEmpty { "0m" },
            tracks = currentData.topTracks.take(3).map { it.toShareStatItem() },
            artists = currentData.topArtists.take(3).map { it.toShareStatItem() },
            onDismiss = { showShareDialog = false },
        )
    }

    if (showTimeTransferDialog) {
        TimeTransferDialog(
            accentColor = accentColor,
            onDismiss = { showTimeTransferDialog = false },
            onTransferComplete = {
                showTimeTransferDialog = false
                scope.launch { refreshKey++ }
            },
        )
    }

    shareSheetTab?.let { tab ->
        ShareReceiptAndTasteDialog(
            initialTab = tab,
            accentColor = accentColor,
            onDismiss = { shareSheetTab = null },
        )
    }
}

@Composable
private fun StatisticsFiltersBar(
    selectedPeriod: StatsPeriod,
    selectedSource: WrappedSourceFilter,
    onPeriodSelected: (StatsPeriod) -> Unit,
    onSourceSelected: (WrappedSourceFilter) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatsPeriod.entries.forEach { period ->
                FilterChip(
                    selected = period == selectedPeriod,
                    onClick = { onPeriodSelected(period) },
                    label = { Text(period.label) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WrappedSourceFilter.entries.forEach { source ->
                FilterChip(
                    selected = source == selectedSource,
                    onClick = { onSourceSelected(source) },
                    label = { Text(source.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
            }
        }
    }
}

@Composable
private fun WrappedPromoBanner(onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = cs.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(cs.primaryContainer, cs.tertiaryContainer.copy(alpha = 0.85f))
                    )
                )
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.primary,
                contentColor = cs.onPrimary,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lytrix Wrapped ${LocalDate.now().year}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onPrimaryContainer,
                )
                Text(
                    text = "Reveal animated story reel & top moments",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = cs.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun StatisticsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = cs.primary,
            modifier = Modifier.semantics { heading() },
        )
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surfaceContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun OverviewGrid(
    totalPlays: Int,
    totalTimeMs: Long,
    audioMs: Long,
    videoMs: Long,
    showAudioVideoSplit: Boolean,
    uniqueTracks: Int,
    uniqueArtists: Int,
    longestStreakDays: Int,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(totalPlays, totalTimeMs, uniqueTracks, uniqueArtists) {
        anim.snapTo(0f)
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 750, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)),
        )
    }
    val p = anim.value
    val animPlays = (totalPlays * p).roundToInt()
    val animTime = (totalTimeMs * p).toLong()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OverviewTile(
                label = "Listening time",
                value = ListeningInsightsRepository.formatDurationReadable(animTime).ifEmpty { "0m" },
                modifier = Modifier.weight(1f),
            )
            OverviewTile(
                label = "Plays",
                value = animPlays.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        if (showAudioVideoSplit) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OverviewTile(
                    label = "Music playtime",
                    value = ListeningInsightsRepository.formatDurationReadable(audioMs).ifEmpty { "0m" },
                    modifier = Modifier.weight(1f),
                )
                OverviewTile(
                    label = "Video playtime",
                    value = ListeningInsightsRepository.formatDurationReadable(videoMs).ifEmpty { "0m" },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OverviewTile(
                label = "Unique tracks",
                value = uniqueTracks.toString(),
                modifier = Modifier.weight(1f),
            )
            OverviewTile(
                label = "Artists • Streak",
                value = "$uniqueArtists • ${longestStreakDays}d",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OverviewTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActivityHeatmapCard(
    dailyPlaysMap: Map<LocalDate, Int>,
    currentStreakDays: Int,
    longestStreakDays: Int,
) {
    val cs = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    val weeks = 16
    val startDate = remember(today) { today.minusWeeks((weeks - 1).toLong()).minusDays((today.dayOfWeek.value - 1).toLong()) }
    val maxPlays = remember(dailyPlaysMap) { (dailyPlaysMap.values.maxOrNull() ?: 1).coerceAtLeast(1) }
    var selectedDay by remember { mutableStateOf<Pair<LocalDate, Int>?>(null) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedDay?.let { (d, c) -> "${d.format(dateFmt)}: $c ${if (c == 1) "play" else "plays"}" }
                    ?: "Last $weeks weeks",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cs.primaryContainer.copy(alpha = 0.55f),
            ) {
                Text(
                    text = "Streak: ${currentStreakDays}d • Best ${longestStreakDays}d",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (week in 0 until weeks) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (dayOfWeek in 0 until 7) {
                        val date = startDate.plusWeeks(week.toLong()).plusDays(dayOfWeek.toLong())
                        val isFuture = date.isAfter(today)
                        val count = if (isFuture) 0 else (dailyPlaysMap[date] ?: 0)
                        val ratio = if (count <= 0) 0f else (count.toFloat() / maxPlays.toFloat()).coerceIn(0.2f, 1f)
                        val cellColor = when {
                            isFuture -> Color.Transparent
                            count == 0 -> cs.surfaceContainerHighest
                            else -> cs.primary.copy(alpha = 0.25f + 0.75f * ratio)
                        }
                        val isSelected = selectedDay?.first == date
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(cellColor)
                                .then(
                                    if (isSelected) Modifier.border(1.5.dp, cs.onSurface, RoundedCornerShape(4.dp)) else Modifier
                                )
                                .clickable(enabled = !isFuture) { selectedDay = date to count },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyActivityCard(
    playsByHour: List<Int>,
    peakHour: Int,
    bandTitle: String,
) {
    val cs = MaterialTheme.colorScheme
    val maxVal = remember(playsByHour) { (playsByHour.maxOrNull() ?: 1).coerceAtLeast(1) }
    var selectedHour by remember { mutableStateOf<Int?>(null) }
    val activeHour = selectedHour ?: peakHour
    val activeCount = playsByHour.getOrElse(activeHour) { 0 }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${ListeningInsightsRepository.formatHourShort(activeHour)}: $activeCount plays",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            Text(
                text = bandTitle,
                style = MaterialTheme.typography.labelMedium,
                color = cs.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(92.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            for (h in 0 until 24) {
                val count = playsByHour.getOrElse(h) { 0 }
                val frac = (count.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                val highlighted = h == activeHour
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((84f * frac).dp)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(
                            if (highlighted) cs.primary else cs.primary.copy(alpha = if (count > 0) 0.45f else 0.14f)
                        )
                        .clickable { selectedHour = h },
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("12 AM", "6 AM", "12 PM", "6 PM", "11 PM").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TopTracksCarousel(tracks: List<RankedTrackStat>) {
    val cs = MaterialTheme.colorScheme
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(tracks) { index, track ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.width(140.dp),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceContainerHighest),
                    ) {
                        AsyncImage(
                            model = track.artworkUrl,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer.copy(alpha = 0.92f),
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.playCount} plays • ${track.artist}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopArtistsCarousel(artists: List<RankedArtistStat>) {
    val cs = MaterialTheme.colorScheme
    val badgeShape = remember { MaterialShapes.Cookie9Sided.toPolygonShape() }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(artists) { index, artist ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.width(130.dp),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(badgeShape)
                            .background(cs.surfaceContainerHighest),
                    ) {
                        AsyncImage(
                            model = artist.artworkUrl,
                            contentDescription = artist.artist,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Text(
                        text = "#${index + 1} ${artist.artist}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${artist.playCount} plays",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatisticsToolRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = segmentedGroupShape(isFirst = isFirst, isLast = isLast),
        color = cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

private fun RankedTrackStat.toShareStatItem(): WrappedStatItem {
    val dur = if (playTimeMs > 0L) ListeningInsightsRepository.formatDurationReadable(playTimeMs) else ""
    val sub = listOfNotNull(
        artist.takeIf { it.isNotBlank() },
        "$playCount ${if (playCount == 1) "play" else "plays"}",
        dur.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    return WrappedStatItem(
        id = songId.ifBlank { title },
        title = title,
        subtitle = sub,
        thumbnailUrl = artworkUrl,
        circularArtwork = false,
    )
}

private fun RankedArtistStat.toShareStatItem(): WrappedStatItem {
    val dur = if (playTimeMs > 0L) ListeningInsightsRepository.formatDurationReadable(playTimeMs) else ""
    val sub = listOfNotNull(
        "$playCount ${if (playCount == 1) "play" else "plays"}",
        dur.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    return WrappedStatItem(
        id = artist,
        title = artist,
        subtitle = sub,
        thumbnailUrl = artworkUrl,
        circularArtwork = true,
    )
}
