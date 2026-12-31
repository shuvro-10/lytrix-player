@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.ui.LytrixMiniPlayer
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.SettingsViewModel
import com.musicplayer.lytrix.ui.theme.LocalAccentColor
import com.musicplayer.lytrix.ui.theme.MiniPlayerBackground
import com.musicplayer.lytrix.ui.theme.MiniPlayerButton
import com.musicplayer.lytrix.ui.theme.MiniPlayerStyle
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft

private val SamplePreviewSong = Song(
    id = -999L,
    title = "Midnight Echoes",
    artist = "Lytrix Studio",
    album = "Preview",
    duration = 214_000L,
    uriString = "",
    filePath = "",
    albumArtUriString = null,
    isVideo = false,
)

private fun MiniPlayerButton.icon(): ImageVector = when (this) {
    MiniPlayerButton.PREVIOUS -> Icons.Rounded.SkipPrevious
    MiniPlayerButton.PLAY_PAUSE -> Icons.Rounded.PlayArrow
    MiniPlayerButton.NEXT -> Icons.Rounded.SkipNext
    MiniPlayerButton.LIKE -> Icons.Rounded.FavoriteBorder
    MiniPlayerButton.PLAYLIST -> Icons.AutoMirrored.Rounded.PlaylistAdd
}

@Composable
fun MiniPlayerSettingsScreen(
    viewModel: SettingsViewModel,
    playerViewModel: PlayerViewModel?,
    onNavigateBack: () -> Unit,
) {
    val appearance by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val accentColor = LocalAccentColor.current

    val currentSongState = playerViewModel?.currentSong?.collectAsState()
    val isPlayingState = playerViewModel?.isPlaying?.collectAsState()
    val currentThemeState = playerViewModel?.playerTheme?.collectAsState(initial = "Solid Default")

    val previewSong = currentSongState?.value ?: SamplePreviewSong
    val previewIsPlaying = if (currentSongState?.value != null) (isPlayingState?.value ?: false) else true
    val activeTheme = currentThemeState?.value ?: "Solid Default"

    val activeButtons = appearance.miniPlayerButtons
    val inactiveButtons = remember(activeButtons) {
        MiniPlayerButton.entries.filter { it !in activeButtons }
    }
    val atMaxButtons = activeButtons.size >= MiniPlayerButton.MAX_BUTTONS
    val isDefaultButtons = activeButtons == MiniPlayerButton.DEFAULT_BUTTONS

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "MiniPlayer",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = TablerIcons.ArrowLeft,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // ==========================================================
            // 1. LIVE INTERACTIVE PREVIEW PANE
            // ==========================================================
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f),
                                        MaterialTheme.colorScheme.surfaceContainer,
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = "LIVE PREVIEW • OFFLINE & ONLINE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.TopStart),
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                        ) {
                            LytrixMiniPlayer(
                                song = previewSong,
                                isOnline = false,
                                isPlaying = previewIsPlaying,
                                isBuffering = false,
                                currentPosition = 88_000L,
                                duration = 214_000L,
                                accentColor = accentColor,
                                isFavorite = true,
                                onPlayPause = {},
                                onSkipNext = {},
                                onSkipPrevious = {},
                                onToggleFavorite = {},
                                onAddToPlaylist = {},
                                onExpand = {},
                                onDismiss = {},
                                currentTheme = activeTheme,
                                appearanceOverride = appearance,
                                isPreview = true,
                            )
                        }
                    }
                }
            }

            // ==========================================================
            // 2. LAYOUT STYLE
            // ==========================================================
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    AppearanceSectionHeader("Style")
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MiniPlayerStyle.entries.forEach { style ->
                                    val selected = appearance.miniPlayerStyle == style
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { viewModel.setMiniPlayerStyle(style) },
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = style.label,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = appearance.miniPlayerStyle.subtitle,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // ==========================================================
            // 3. BACKGROUND STYLE (SOLVES SONG-COLOR SYNC FOR BOTH!)
            // ==========================================================
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    AppearanceSectionHeader("Background")
                    val backgrounds = MiniPlayerBackground.entries
                    backgrounds.forEachIndexed { index, bg ->
                        val selected = appearance.miniPlayerBackground == bg
                        val shape = groupedCardShape(index, backgrounds.size)
                        Surface(
                            shape = shape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .clickable { viewModel.setMiniPlayerBackground(bg) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val swatchBrush = when (bg) {
                                    MiniPlayerBackground.THEMED -> Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondaryContainer,
                                        )
                                    )
                                    MiniPlayerBackground.GRADIENT -> Brush.linearGradient(
                                        listOf(Color(0xFFEC4899), Color(0xFF6366F1), Color(0xFF06B6D4))
                                    )
                                    MiniPlayerBackground.BLURRED_ARTWORK -> Brush.linearGradient(
                                        listOf(Color(0xFF475569), Color(0xFF1E293B))
                                    )
                                    MiniPlayerBackground.SOLID_BLACK -> Brush.linearGradient(
                                        listOf(Color.Black, Color(0xFF111111))
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchBrush),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bg.label,
                                        fontSize = 15.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = bg.subtitle,
                                        fontSize = 12.5.sp,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================================
            // 4. ARTWORK & PROGRESS OPTIONS
            // ==========================================================
            item {
                val isExpressive = appearance.miniPlayerStyle == MiniPlayerStyle.EXPRESSIVE
                val showShapeMotion = isExpressive && appearance.miniPlayerCookieArtwork
                val itemCount = if (isExpressive) {
                    if (showShapeMotion) 4 else 3
                } else {
                    1
                }
                var idx = 0

                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    AppearanceSectionHeader(if (isExpressive) "Expressive Artwork & Progress" else "Progress")

                    AppearanceSwitchRow(
                        title = "Progress indicator",
                        subtitle = if (appearance.miniPlayerStyle == MiniPlayerStyle.CLASSIC) {
                            "Show slim progress bar along the bottom edge"
                        } else {
                            "Show wavy circular progress ring around artwork"
                        },
                        checked = appearance.miniPlayerShowProgress,
                        shape = groupedCardShape(idx++, itemCount),
                        onCheckedChange = { viewModel.setMiniPlayerShowProgress(it) },
                    )

                    if (isExpressive) {
                        AppearanceSwitchRow(
                            title = "Scalloped cookie artwork",
                            subtitle = "Use Material 3 Expressive scalloped frame for album art",
                            checked = appearance.miniPlayerCookieArtwork,
                            shape = groupedCardShape(idx++, itemCount),
                            onCheckedChange = { viewModel.setMiniPlayerCookieArtwork(it) },
                        )

                        if (showShapeMotion) {
                            AppearanceSwitchRow(
                                title = "Shape motion",
                                subtitle = "Gently rotate the scalloped frame while playing",
                                checked = appearance.miniPlayerShapeMotion,
                                shape = groupedCardShape(idx++, itemCount),
                                onCheckedChange = { viewModel.setMiniPlayerShapeMotion(it) },
                            )
                        }

                        AppearanceSwitchRow(
                            title = "Tap artwork to play / pause",
                            subtitle = "Control playback directly by tapping the cover image",
                            checked = appearance.miniPlayerArtworkPlayback,
                            shape = groupedCardShape(idx, itemCount),
                            onCheckedChange = { viewModel.setMiniPlayerArtworkPlayback(it) },
                        )
                    }
                }
            }

            // ==========================================================
            // 5. CUSTOMIZABLE & REORDERABLE BUTTONS (UP TO 4)
            // ==========================================================
            item {
                val totalRows = activeButtons.size + inactiveButtons.size
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 4.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Buttons (${activeButtons.size}/${MiniPlayerButton.MAX_BUTTONS})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (!isDefaultButtons) {
                            FilledTonalButton(
                                onClick = { viewModel.setMiniPlayerButtons(MiniPlayerButton.DEFAULT_BUTTONS) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Reset", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    activeButtons.forEachIndexed { index, button ->
                        val shape = groupedCardShape(index, totalRows)
                        Surface(
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = button.icon(),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = button.label,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val updated = activeButtons.toMutableList().apply {
                                                add(index - 1, removeAt(index))
                                            }
                                            viewModel.setMiniPlayerButtons(updated)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Move left",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index < activeButtons.lastIndex) {
                                            val updated = activeButtons.toMutableList().apply {
                                                add(index + 1, removeAt(index))
                                            }
                                            viewModel.setMiniPlayerButtons(updated)
                                        }
                                    },
                                    enabled = index < activeButtons.lastIndex,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Move right",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Switch(
                                    checked = true,
                                    onCheckedChange = {
                                        viewModel.setMiniPlayerButtons(activeButtons - button)
                                    },
                                )
                            }
                        }
                    }

                    inactiveButtons.forEachIndexed { offset, button ->
                        val rowIndex = activeButtons.size + offset
                        val shape = groupedCardShape(rowIndex, totalRows)
                        Surface(
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (atMaxButtons) 0.48f else 1f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = button.icon(),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = button.label,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = false,
                                    enabled = !atMaxButtons,
                                    onCheckedChange = {
                                        viewModel.setMiniPlayerButtons(activeButtons + button)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
