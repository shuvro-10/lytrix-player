package com.musicplayer.lytrix.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.lytrix.artwork.ArtworkPreferencesManager
import com.musicplayer.lytrix.artwork.CanvasContentSource
import com.musicplayer.lytrix.artwork.YouTubeCanvasMode
import com.musicplayer.lytrix.artwork.isEnabled
import com.musicplayer.lytrix.spotify.SpotifyPreferencesManager
import com.musicplayer.lytrix.spotify.canvas.VisualMediaManager
import com.musicplayer.lytrix.ui.screens.settings.ExpressiveSwitch
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreen
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreenGroup
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreenItem
import com.musicplayer.lytrix.ui.screens.settings.switchSettingsItem
import compose.icons.TablerIcons
import compose.icons.tablericons.Adjustments
import compose.icons.tablericons.DeviceMobile
import compose.icons.tablericons.Movie
import compose.icons.tablericons.Photo
import compose.icons.tablericons.User
import compose.icons.tablericons.Video

@Composable
fun ArtworkSettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSpotifyLogin: () -> Unit = {}
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val artworkPrefs = remember { ArtworkPreferencesManager.getInstance(context) }
    val spotifyPrefs = remember { SpotifyPreferencesManager.getInstance(context) }

    val canvasEnabled by artworkPrefs.canvasEnabled.collectAsState()
    val animatedCoversEnabled by artworkPrefs.animatedCoversEnabled.collectAsState()
    val disableOnMobileData by artworkPrefs.disableOnMobileData.collectAsState()
    val animatedCoverResolution by artworkPrefs.animatedCoverResolution.collectAsState()

    val contentOrder by artworkPrefs.canvasContentOrder.collectAsState()
    val enabledSources by artworkPrefs.canvasEnabledSources.collectAsState()

    val youtubeCanvasQuality by artworkPrefs.youtubeCanvasQuality.collectAsState()
    val youtubeCanvasMode by artworkPrefs.youtubeCanvasMode.collectAsState()

    val appleArtistImages by artworkPrefs.appleArtistImages.collectAsState()
    val appleArtistVideos by artworkPrefs.appleArtistVideos.collectAsState()
    val appleArtistVideoResolution by artworkPrefs.appleArtistVideoResolution.collectAsState()

    val isSpotifyLoggedIn by spotifyPrefs.isLoggedIn.collectAsState(initial = false)

    var showCoverResolutionDialog by remember { mutableStateOf(false) }
    var showYtQualityDialog by remember { mutableStateOf(false) }
    var showYtModeDialog by remember { mutableStateOf(false) }
    var showArtistResolutionDialog by remember { mutableStateOf(false) }

    SettingsSubScreen(
        title = "Artwork",
        onNavigateBack = onNavigateBack,
    ) {
        // 1. Playback
        SettingsSubScreenGroup(
            title = "Playback",
            items = listOf(
                switchSettingsItem(
                    title = "Canvas",
                    description = "Display animated looping visuals in player",
                    checked = canvasEnabled,
                    onCheckedChange = {
                        artworkPrefs.setCanvasEnabled(it)
                        VisualMediaManager.clearCache(context)
                    },
                ).copy(icon = TablerIcons.Video),
                switchSettingsItem(
                    title = "Enable animated covers",
                    description = "Display official animated album covers from Apple Music",
                    checked = animatedCoversEnabled,
                    onCheckedChange = {
                        artworkPrefs.setAnimatedCoversEnabled(it)
                        VisualMediaManager.clearCache(context)
                    },
                ).copy(icon = TablerIcons.Photo),
                switchSettingsItem(
                    title = "Disable on mobile data",
                    description = "Save mobile cellular data by pausing animated artwork",
                    checked = disableOnMobileData,
                    onCheckedChange = { artworkPrefs.setDisableOnMobileData(it) },
                ).copy(icon = TablerIcons.DeviceMobile),
                SettingsSubScreenItem(
                    icon = TablerIcons.Adjustments,
                    title = "Animated cover resolution",
                    description = "Current: $animatedCoverResolution",
                    enabled = animatedCoversEnabled,
                    onClick = { showCoverResolutionDialog = true },
                ),
            ),
        )

        // 2. Artwork sources (Reorderable priority + toggle)
        SettingsSubScreenGroup(
            title = "Artwork sources",
            description = "Reorder canvas sources to choose which visual displays first. If a visual is not found, the next source will be tried.",
            items = contentOrder.mapIndexed { index, source ->
                val label = when (source) {
                    CanvasContentSource.YOUTUBE_MUSIC_VIDEO -> "YouTube Music video"
                    CanvasContentSource.SPOTIFY_CANVAS -> "Spotify Canvas"
                    CanvasContentSource.APPLE_MUSIC -> "Apple Music"
                }
                val isSourceActive = source.isEnabled(canvasEnabled, animatedCoversEnabled)
                val isChecked = source in enabledSources
                val subtitle = if (source == CanvasContentSource.SPOTIFY_CANVAS && !isSpotifyLoggedIn) {
                    "Priority #${index + 1} • Tap row to sign in to Spotify"
                } else {
                    "Priority #${index + 1}"
                }

                SettingsSubScreenItem(
                    title = label,
                    description = subtitle,
                    enabled = isSourceActive,
                    onClick = {
                        if (source == CanvasContentSource.SPOTIFY_CANVAS && !isSpotifyLoggedIn) {
                            onNavigateToSpotifyLogin()
                        } else if (isSourceActive) {
                            val updated = if (isChecked) enabledSources - source else enabledSources + source
                            artworkPrefs.setCanvasEnabledSources(updated)
                            VisualMediaManager.clearCache(context)
                        }
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val updated = contentOrder.toMutableList()
                                        val temp = updated[index]
                                        updated[index] = updated[index - 1]
                                        updated[index - 1] = temp
                                        artworkPrefs.setCanvasContentOrder(updated)
                                        VisualMediaManager.clearCache(context)
                                    }
                                },
                                enabled = index > 0 && isSourceActive,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Move Up",
                                    tint = if (index > 0 && isSourceActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (index < contentOrder.lastIndex) {
                                        val updated = contentOrder.toMutableList()
                                        val temp = updated[index]
                                        updated[index] = updated[index + 1]
                                        updated[index + 1] = temp
                                        artworkPrefs.setCanvasContentOrder(updated)
                                        VisualMediaManager.clearCache(context)
                                    }
                                },
                                enabled = index < contentOrder.lastIndex && isSourceActive,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Move Down",
                                    tint = if (index < contentOrder.lastIndex && isSourceActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            ExpressiveSwitch(
                                checked = isChecked,
                                enabled = isSourceActive,
                                onCheckedChange = { checked ->
                                    val updated = if (checked) enabledSources + source else enabledSources - source
                                    artworkPrefs.setCanvasEnabledSources(updated)
                                    VisualMediaManager.clearCache(context)
                                },
                            )
                        }
                    },
                )
            },
        )

        // 3. YouTube video canvas
        SettingsSubScreenGroup(
            title = "YouTube video canvas",
            items = listOf(
                SettingsSubScreenItem(
                    icon = TablerIcons.Video,
                    title = "YouTube canvas quality",
                    description = "Current: $youtubeCanvasQuality",
                    enabled = canvasEnabled,
                    onClick = { showYtQualityDialog = true },
                ),
                SettingsSubScreenItem(
                    icon = TablerIcons.Movie,
                    title = "YouTube canvas mode",
                    description = if (youtubeCanvasMode == YouTubeCanvasMode.SHORT_CLIPS) "Short clips (3-second highlights)" else "Full video",
                    enabled = canvasEnabled,
                    onClick = { showYtModeDialog = true },
                ),
            ),
        )

        // 4. Artist artwork
        SettingsSubScreenGroup(
            title = "Artist artwork",
            items = listOf(
                switchSettingsItem(
                    title = "Apple Music artist images",
                    description = "Display high-quality artist images from Apple Music",
                    checked = appleArtistImages,
                    onCheckedChange = { artworkPrefs.setAppleArtistImages(it) },
                ).copy(icon = TablerIcons.User),
                switchSettingsItem(
                    title = "Apple Music artist videos",
                    description = "Display animated artist video headers from Apple Music",
                    checked = appleArtistVideos,
                    onCheckedChange = { artworkPrefs.setAppleArtistVideos(it) },
                ).copy(icon = TablerIcons.Video),
                SettingsSubScreenItem(
                    icon = TablerIcons.Adjustments,
                    title = "Artist video quality",
                    description = "Current: $appleArtistVideoResolution",
                    enabled = appleArtistVideos,
                    onClick = { showArtistResolutionDialog = true },
                ),
            ),
        )
    }

    if (showCoverResolutionDialog) {
        ArtworkSingleChoiceDialog(
            title = "Animated cover resolution",
            options = listOf("LOW" to "Low (480p)", "MEDIUM" to "Medium (720p)", "HIGH" to "High (1080p)"),
            selected = animatedCoverResolution,
            onSelect = {
                artworkPrefs.setAnimatedCoverResolution(it)
                VisualMediaManager.clearCache(context)
                showCoverResolutionDialog = false
            },
            onDismiss = { showCoverResolutionDialog = false },
        )
    }

    if (showYtQualityDialog) {
        ArtworkSingleChoiceDialog(
            title = "YouTube canvas quality",
            options = listOf(
                "AUTO" to "Auto",
                "2160p" to "2160p",
                "1080p" to "1080p",
                "720p" to "720p",
                "480p" to "480p",
            ),
            selected = youtubeCanvasQuality,
            onSelect = {
                artworkPrefs.setYouTubeCanvasQuality(it)
                VisualMediaManager.clearCache(context)
                showYtQualityDialog = false
            },
            onDismiss = { showYtQualityDialog = false },
        )
    }

    if (showYtModeDialog) {
        ArtworkSingleChoiceDialog(
            title = "YouTube canvas mode",
            options = listOf(
                YouTubeCanvasMode.SHORT_CLIPS.name to "Short clips (3-second highlights)",
                YouTubeCanvasMode.FULL_VIDEO.name to "Full video",
            ),
            selected = youtubeCanvasMode.name,
            onSelect = {
                artworkPrefs.setYouTubeCanvasMode(YouTubeCanvasMode.valueOf(it))
                VisualMediaManager.clearCache(context)
                showYtModeDialog = false
            },
            onDismiss = { showYtModeDialog = false },
        )
    }

    if (showArtistResolutionDialog) {
        ArtworkSingleChoiceDialog(
            title = "Artist video quality",
            options = listOf("LOW" to "Low (480p)", "MEDIUM" to "Medium (720p)", "HIGH" to "High (1080p)"),
            selected = appleArtistVideoResolution,
            onSelect = {
                artworkPrefs.setAppleArtistVideoResolution(it)
                showArtistResolutionDialog = false
            },
            onDismiss = { showArtistResolutionDialog = false },
        )
    }
}

@Composable
private fun ArtworkSingleChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onBackground

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { (id, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(id) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = (selected == id),
                            onClick = { onSelect(id) },
                            colors = RadioButtonDefaults.colors(selectedColor = accentColor),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, fontSize = 15.sp, color = textColor)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = accentColor)
            }
        },
    )
}
