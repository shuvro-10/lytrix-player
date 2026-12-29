@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.musicplayer.lytrix.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.musicplayer.lytrix.data.preferences.BlockedArtistEntry
import com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences

/**
 * Exact 1:1 Metrolist Blocked Artists settings page (matching PrivacySettingsRegistration.kt).
 */
@Composable
fun BlockedArtistsSettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToArtist: (String) -> Unit = {},
) {
    BackHandler { onNavigateBack() }
    val context = LocalContext.current
    val cfg by PlaybackAndLocalePreferences.observe(context).collectAsState()
    val blockedArtists = cfg.blockedArtistEntries

    var pendingUnblock by remember { mutableStateOf<BlockedArtistEntry?>(null) }

    pendingUnblock?.let { entry ->
        Dialog(onDismissRequest = { pendingUnblock = null }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "Unblock artist?",
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Allow “${entry.name}” in queues, recommendations, and stats again?",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { pendingUnblock = null },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                PlaybackAndLocalePreferences.removeBlockedArtist(context, entry.name, id = entry.id)
                                Toast.makeText(context, "Unblocked \"${entry.name}\"", Toast.LENGTH_SHORT).show()
                                pendingUnblock = null
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text("Unblock")
                        }
                    }
                }
            }
        }
    }

    SettingsSubScreen(
        title = "Blocked artists",
        onNavigateBack = onNavigateBack,
    ) {
        if (blockedArtists.isEmpty()) {
            SettingsSubScreenGroup(
                title = "Blocked artists",
                items = listOf(
                    SettingsSubScreenItem(
                        title = "No blocked artists",
                        description = "Block an artist from the player menu to keep them out of playback and recommendations",
                        enabled = false,
                        onClick = null,
                    ),
                ),
            )
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Blocked artists",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp, start = 16.dp, end = 32.dp),
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val containerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    blockedArtists.forEachIndexed { index, entry ->
                        val shape = segmentedGroupShape(
                            isFirst = index == 0,
                            isLast = index == blockedArtists.lastIndex,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(color = containerBg, shape = shape)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onNavigateToArtist(entry.id?.takeIf { it.isNotBlank() } ?: entry.name)
                                    }
                                    .padding(vertical = 4.dp),
                            )
                            IconButton(
                                onClick = { pendingUnblock = entry },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Unblock",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
