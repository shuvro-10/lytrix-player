package com.musicplayer.lytrix.ui.screens.spotify

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import compose.icons.TablerIcons
import compose.icons.tablericons.Check
import compose.icons.tablericons.Music
import compose.icons.tablericons.Refresh
import compose.icons.tablericons.X
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.spotify.SpotifyTrackResolver
import com.musicplayer.lytrix.spotify.SpotifyYoutubeCandidate

@Composable
fun SpotifyChooseVersionDialog(
    song: JioSaavnSong,
    accentColor: Color,
    onDismiss: () -> Unit,
    onVersionSelected: (youtubeId: String?) -> Unit,
) {
    val context = LocalContext.current
    var isLoading by remember(song.id) { mutableStateOf(true) }
    var reloadNonce by remember(song.id) { mutableStateOf(0) }
    var candidates by remember(song.id) { mutableStateOf<List<SpotifyYoutubeCandidate>>(emptyList()) }
    var currentMatchId by remember(song.id) { mutableStateOf(SpotifyTrackResolver.getCurrentMatchId(context, song.id)) }
    var isManual by remember(song.id) { mutableStateOf(SpotifyTrackResolver.isManuallyOverridden(context, song.id)) }
    var linkText by remember(song.id) { mutableStateOf("") }
    var linkRejected by remember(song.id) { mutableStateOf(false) }

    LaunchedEffect(song.id, reloadNonce) {
        isLoading = true
        candidates = SpotifyTrackResolver.searchCandidates(
            context = context,
            title = song.name,
            artist = song.artist,
            spotifyTrackId = song.id,
        )
        currentMatchId = SpotifyTrackResolver.getCurrentMatchId(context, song.id)
        isManual = SpotifyTrackResolver.isManuallyOverridden(context, song.id)
        isLoading = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = 600.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Choose YouTube version",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${song.name} • ${song.artist}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(TablerIcons.X, contentDescription = "Close", modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = accentColor, modifier = Modifier.size(30.dp))
                    }
                } else if (candidates.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "No automatic YouTube versions found.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                        )
                        TextButton(onClick = { reloadNonce++ }) {
                            Icon(TablerIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                } else {
                    if (isManual) {
                        TextButton(
                            onClick = {
                                SpotifyTrackResolver.clearManualOverride(context, song.id)
                                isManual = false
                                currentMatchId = null
                                reloadNonce++
                                Toast.makeText(context, "Reset to automatic match", Toast.LENGTH_SHORT).show()
                                onVersionSelected(null)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text("Reset to automatic")
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                    ) {
                        items(candidates, key = { it.id }) { candidate ->
                            val isSelected = candidate.id == currentMatchId
                            val durLabel = candidate.durationSec?.takeIf { it > 0 }?.let { sec ->
                                "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"
                            }
                            val statusTag = when {
                                isSelected && isManual -> "Chosen"
                                isSelected -> "Current"
                                else -> null
                            }
                            val subtitle = listOfNotNull(
                                statusTag,
                                candidate.artist.takeIf { it.isNotBlank() },
                                durLabel,
                            ).joinToString(" • ")

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        SpotifyTrackResolver.saveManualOverride(context, song.id, candidate.id)
                                        currentMatchId = candidate.id
                                        isManual = true
                                        Toast.makeText(context, "YouTube version saved", Toast.LENGTH_SHORT).show()
                                        onVersionSelected(candidate.id)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        TablerIcons.Music,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    if (candidate.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = candidate.thumbnailUrl,
                                            contentDescription = candidate.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.title,
                                        fontSize = 14.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = subtitle,
                                        fontSize = 12.sp,
                                        color = if (isSelected) accentColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = TablerIcons.Check,
                                        contentDescription = "Selected",
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Paste custom YouTube link / video ID field (matching Meld's VersionLinkField)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = linkText,
                        onValueChange = {
                            linkText = it
                            linkRejected = false
                        },
                        label = { Text("Paste YouTube link or video ID") },
                        isError = linkRejected,
                        supportingText = if (linkRejected) {
                            { Text("Invalid YouTube video URL or 11-char ID") }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            val extracted = SpotifyTrackResolver.extractYouTubeVideoId(linkText)
                            if (extracted == null) {
                                linkRejected = true
                            } else {
                                SpotifyTrackResolver.saveManualOverride(context, song.id, extracted)
                                Toast.makeText(context, "Custom YouTube link applied", Toast.LENGTH_SHORT).show()
                                onVersionSelected(extracted)
                                onDismiss()
                            }
                        },
                        enabled = linkText.isNotBlank(),
                        modifier = Modifier.padding(start = 4.dp),
                    ) {
                        Text("Use")
                    }
                }
            }
        }
    }
}
