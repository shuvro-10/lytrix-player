package com.musicplayer.lytrix.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicplayer.lytrix.car.AndroidAutoSettings
import com.musicplayer.lytrix.car.AutomotiveAutoPlaylist
import com.musicplayer.lytrix.car.AutomotiveMediaLibrary
import com.musicplayer.lytrix.car.AutomotivePinnedPlaylist
import com.musicplayer.lytrix.car.AutomotivePinnedPlaylistPlaybackMode
import com.musicplayer.lytrix.car.AutomotivePlaylistOption
import com.musicplayer.lytrix.car.AutomotivePlaylistSource
import com.musicplayer.lytrix.car.AutomotiveQuickAddOption
import com.musicplayer.lytrix.car.AutomotiveQuickAddTarget
import com.musicplayer.lytrix.car.AutomotiveSongPlaybackMode
import com.musicplayer.lytrix.car.AutomotiveVoiceSearchNameConflict
import com.musicplayer.lytrix.car.MAX_AUTOMOTIVE_PINNED_PLAYLISTS

@Composable
fun AndroidAutoSettingsScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        AndroidAutoSettings.getConfig(context)
    }

    val config by AndroidAutoSettings.configFlow.collectAsState()
    val library = remember(context) { AutomotiveMediaLibrary(context) }

    var pinnedOptions by remember { mutableStateOf<List<AutomotivePlaylistOption>>(emptyList()) }
    var localQuickAddOptions by remember { mutableStateOf<List<AutomotiveQuickAddOption>>(emptyList()) }
    var onlineQuickAddOptions by remember { mutableStateOf<List<AutomotiveQuickAddOption>>(emptyList()) }

    var showLocalQuickAddDialog by remember { mutableStateOf(false) }
    var showOnlineQuickAddDialog by remember { mutableStateOf(false) }
    var showPinnedDialog by remember { mutableStateOf(false) }
    var showPinnedModeDialog by remember { mutableStateOf(false) }
    var showSongModeDialog by remember { mutableStateOf(false) }
    var showVoiceConflictDialog by remember { mutableStateOf(false) }

    LaunchedEffect(context, showLocalQuickAddDialog, showOnlineQuickAddDialog, showPinnedDialog) {
        pinnedOptions = library.getAllPinnedPlaylistOptions()
        localQuickAddOptions = library.getLocalQuickAddOptions()
        onlineQuickAddOptions = library.getOnlineQuickAddOptions()
    }

    val localQuickAddSummary = remember(config.quickAddLocalTarget, localQuickAddOptions) {
        when (val target = config.quickAddLocalTarget) {
            null -> "Off"
            else -> localQuickAddOptions.firstOrNull { it.target == target }?.title
                ?: "Local playlist #${target.playlistId}"
        }
    }

    val onlineQuickAddSummary = remember(config.quickAddOnlineTarget, onlineQuickAddOptions) {
        when (val target = config.quickAddOnlineTarget) {
            null -> "Off"
            else -> "${target.playlistName} (Custom)"
        }
    }

    val pinnedSummary = remember(config.pinnedPlaylists, pinnedOptions) {
        if (config.pinnedPlaylists.isEmpty()) {
            "None selected (tap to pin up to $MAX_AUTOMOTIVE_PINNED_PLAYLISTS)"
        } else {
            val names = config.pinnedPlaylists.mapNotNull { pin ->
                pinnedOptions.firstOrNull { it.source == pin.source && it.id == pin.id }?.title
                    ?: when (pin.source) {
                        AutomotivePlaylistSource.AUTO -> AutomotiveAutoPlaylist.fromId(pin.id)?.displayTitle
                        AutomotivePlaylistSource.ONLINE_SAVED -> pin.id
                        AutomotivePlaylistSource.LOCAL -> "Local #${pin.id}"
                    }
            }
            val preview = names.take(3).joinToString(", ")
            val suffix = if (names.size > 3) " +${names.size - 3} more" else ""
            "${config.pinnedPlaylists.size}/$MAX_AUTOMOTIVE_PINNED_PLAYLISTS • $preview$suffix"
        }
    }

    SettingsSubScreen(
        title = "Android Auto",
        onNavigateBack = onNavigateBack,
    ) {
        SettingsSubScreenGroup(
            title = "Driving library",
            description = "Choose separate quick-add playlists for local offline files and online tracks, plus pinned shortcuts.",
            items = listOf(
                SettingsSubScreenItem(
                    icon = Icons.Rounded.PlaylistAdd,
                    title = "Quick add playlist (Local)",
                    description = localQuickAddSummary,
                    onClick = { showLocalQuickAddDialog = true },
                ),
                SettingsSubScreenItem(
                    icon = Icons.Rounded.PlaylistAdd,
                    title = "Quick add playlist (Online)",
                    description = onlineQuickAddSummary,
                    onClick = { showOnlineQuickAddDialog = true },
                ),
                SettingsSubScreenItem(
                    icon = Icons.Rounded.PushPin,
                    title = "Pinned playlists",
                    description = pinnedSummary,
                    onClick = { showPinnedDialog = true },
                ),
            ),
        )

        SettingsSubScreenGroup(
            title = "Playback behavior",
            description = "Control what happens when tapping playlists or individual songs in Android Auto.",
            items = listOf(
                SettingsSubScreenItem(
                    icon = Icons.Rounded.QueueMusic,
                    title = "Pinned playlist playback mode",
                    description = config.pinnedPlaylistPlaybackMode.title,
                    onClick = { showPinnedModeDialog = true },
                ),
                SettingsSubScreenItem(
                    icon = Icons.Rounded.MusicNote,
                    title = "Song playback mode",
                    description = config.songPlaybackMode.title,
                    onClick = { showSongModeDialog = true },
                ),
            ),
        )

        SettingsSubScreenGroup(
            title = "Voice assistant",
            description = "Resolve ambiguous Google Assistant voice commands while driving.",
            items = listOf(
                SettingsSubScreenItem(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = "Voice search name conflict",
                    description = config.voiceSearchNameConflict.title,
                    onClick = { showVoiceConflictDialog = true },
                ),
            ),
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "About Android Auto support",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Connect to your car via USB or wireless Android Auto (or Desktop Head Unit) to browse Home, Downloads, Liked songs, Local tracks, Saved playlists, and Live radio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showLocalQuickAddDialog) {
        QuickAddPlaylistDialog(
            title = "Quick add playlist (Local)",
            emptyHint = "No local playlists yet. Create one in Playlists first.",
            currentTarget = config.quickAddLocalTarget,
            options = localQuickAddOptions,
            onSelect = { target ->
                AndroidAutoSettings.setQuickAddLocalTarget(context, target as? AutomotiveQuickAddTarget.Local)
                showLocalQuickAddDialog = false
            },
            onDismiss = { showLocalQuickAddDialog = false },
        )
    }

    if (showOnlineQuickAddDialog) {
        QuickAddPlaylistDialog(
            title = "Quick add playlist (Online)",
            emptyHint = "No custom online playlists yet. Read-only JioSaavn, YouTube, and Spotify playlists are excluded.",
            currentTarget = config.quickAddOnlineTarget,
            options = onlineQuickAddOptions,
            onSelect = { target ->
                AndroidAutoSettings.setQuickAddOnlineTarget(context, target as? AutomotiveQuickAddTarget.Online)
                showOnlineQuickAddDialog = false
            },
            onDismiss = { showOnlineQuickAddDialog = false },
        )
    }

    if (showPinnedDialog) {
        PinnedPlaylistsDialog(
            currentPins = config.pinnedPlaylists,
            options = pinnedOptions,
            onSave = { updated ->
                AndroidAutoSettings.setPinnedPlaylists(context, updated)
                showPinnedDialog = false
            },
            onDismiss = { showPinnedDialog = false },
        )
    }

    if (showPinnedModeDialog) {
        SingleChoiceEnumDialog(
            title = "Pinned playlist playback mode",
            options = AutomotivePinnedPlaylistPlaybackMode.entries.map {
                Triple(it, it.title, it.description)
            },
            selected = config.pinnedPlaylistPlaybackMode,
            onSelect = { mode ->
                AndroidAutoSettings.setPinnedPlaylistPlaybackMode(context, mode)
                showPinnedModeDialog = false
            },
            onDismiss = { showPinnedModeDialog = false },
        )
    }

    if (showSongModeDialog) {
        SingleChoiceEnumDialog(
            title = "Song playback mode",
            options = AutomotiveSongPlaybackMode.entries.map {
                Triple(it, it.title, it.description)
            },
            selected = config.songPlaybackMode,
            onSelect = { mode ->
                AndroidAutoSettings.setSongPlaybackMode(context, mode)
                showSongModeDialog = false
            },
            onDismiss = { showSongModeDialog = false },
        )
    }

    if (showVoiceConflictDialog) {
        SingleChoiceEnumDialog(
            title = "Voice search name conflict",
            options = AutomotiveVoiceSearchNameConflict.entries.map {
                Triple(it, it.title, it.description)
            },
            selected = config.voiceSearchNameConflict,
            onSelect = { mode ->
                AndroidAutoSettings.setVoiceSearchNameConflict(context, mode)
                showVoiceConflictDialog = false
            },
            onDismiss = { showVoiceConflictDialog = false },
        )
    }
}

@Composable
private fun QuickAddPlaylistDialog(
    title: String,
    emptyHint: String,
    currentTarget: AutomotiveQuickAddTarget?,
    options: List<AutomotiveQuickAddOption>,
    onSelect: (AutomotiveQuickAddTarget?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
            ) {
                item(key = "off") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(null) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = currentTarget == null,
                            onClick = { onSelect(null) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Off",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Hide quick add button for these tracks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (options.isEmpty()) {
                    item(key = "empty_hint") {
                        Text(
                            text = emptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
                items(options, key = { it.target.storageKey }) { option ->
                    val selected = option.target == currentTarget
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(option.target) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelect(option.target) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun PinnedPlaylistsDialog(
    currentPins: List<AutomotivePinnedPlaylist>,
    options: List<AutomotivePlaylistOption>,
    onSave: (List<AutomotivePinnedPlaylist>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var draft by remember(currentPins) { mutableStateOf(currentPins) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Pinned playlists", fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${draft.size} / $MAX_AUTOMOTIVE_PINNED_PLAYLISTS selected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
            ) {
                items(options, key = { "${it.source.wireName}:${it.id}" }) { option ->
                    val entry = option.pinnedEntry
                    val isSelected = draft.any { it.storageKey == entry.storageKey }
                    val toggle = {
                        if (isSelected) {
                            draft = draft.filterNot { it.storageKey == entry.storageKey }
                        } else if (draft.size >= MAX_AUTOMOTIVE_PINNED_PLAYLISTS) {
                            Toast.makeText(
                                context,
                                "You can pin up to $MAX_AUTOMOTIVE_PINNED_PLAYLISTS playlists",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            draft = draft + entry
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = toggle)
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { toggle() },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) { Text("Save") }
        },
    )
}

@Composable
private fun <T> SingleChoiceEnumDialog(
    title: String,
    options: List<Triple<T, String, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { (value, label, description) ->
                    val isSelected = value == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(value) }
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
