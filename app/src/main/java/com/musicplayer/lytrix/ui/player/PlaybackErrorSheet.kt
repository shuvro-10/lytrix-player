@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.HttpDataSource
import com.musicplayer.lytrix.BuildConfig
import com.musicplayer.lytrix.crash.CrashHandler
import com.musicplayer.lytrix.crash.redactCrashReport
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class PlaybackFailureKind {
    LoginRefreshRequired,
    NoInternet,
    Timeout,
    NoStream,
    MalformedStream,
    Decoder,
    Http,
    Unknown,
}

/**
 * Terminal playback failure event surfaced above any active Now Playing style or MiniPlayer
 * via [PlaybackErrorSheet], matching ArchiveTune's centralized diagnostic dialog UX.
 */
data class PlaybackErrorEvent(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val artist: String?,
    val source: String?,
    val errorCodeName: String,
    val errorCode: Int,
    val httpStatusCode: Int?,
    val kind: PlaybackFailureKind,
    val headline: String,
    val reason: String,
    val technicalDetail: String,
) {
    val requiresLoginRefresh: Boolean
        get() = kind == PlaybackFailureKind.LoginRefreshRequired

    companion object {
        fun fromException(
            title: String?,
            artist: String?,
            source: String?,
            error: PlaybackException,
        ): PlaybackErrorEvent {
            val httpCode = findHttpStatusCode(error)
            val hasNetworkFailure = hasCause<UnknownHostException>(error) || hasCause<ConnectException>(error)
            val hasTimeout = hasCause<SocketTimeoutException>(error) ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT

            val kind = when {
                httpCode == 401 -> PlaybackFailureKind.LoginRefreshRequired
                hasTimeout -> PlaybackFailureKind.Timeout
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED && hasNetworkFailure ->
                    PlaybackFailureKind.NoInternet
                hasNetworkFailure -> PlaybackFailureKind.NoInternet
                httpCode in setOf(403, 404, 410, 416) -> PlaybackFailureKind.NoStream
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ->
                    PlaybackFailureKind.MalformedStream
                error.errorCode in setOf(
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                    PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED,
                ) -> PlaybackFailureKind.Decoder
                httpCode != null -> PlaybackFailureKind.Http
                else -> PlaybackFailureKind.Unknown
            }

            val headline = when (kind) {
                PlaybackFailureKind.LoginRefreshRequired -> "Sign-in refresh required"
                PlaybackFailureKind.NoInternet -> "No internet connection"
                PlaybackFailureKind.Timeout -> "Connection timed out"
                PlaybackFailureKind.NoStream -> "Stream unavailable"
                PlaybackFailureKind.MalformedStream -> "Corrupted or unsupported stream"
                PlaybackFailureKind.Decoder -> "Audio decoder error"
                PlaybackFailureKind.Http -> "Server returned HTTP ${httpCode ?: "error"}"
                PlaybackFailureKind.Unknown -> "Couldn't play this track"
            }

            val reason = when (kind) {
                PlaybackFailureKind.LoginRefreshRequired ->
                    "YouTube Music rejected the active session. Sign in again or retry with another track."
                PlaybackFailureKind.NoInternet ->
                    "Unable to reach the streaming server. Check Wi-Fi or mobile data and try again."
                PlaybackFailureKind.Timeout ->
                    "The stream server took too long to respond. Retry or skip to the next track."
                PlaybackFailureKind.NoStream ->
                    if (httpCode == 403) {
                        "All playback engines returned HTTP 403 for this stream URL. Try retrying or re-signing into YouTube in Online Settings."
                    } else {
                        "No playable stream was available for this track (HTTP ${httpCode ?: "unavailable"})."
                    }
                PlaybackFailureKind.MalformedStream ->
                    "The audio container or file header appears malformed or unsupported."
                PlaybackFailureKind.Decoder ->
                    "Your device's audio decoder or AudioTrack rejected this stream (${error.errorCodeName})."
                PlaybackFailureKind.Http ->
                    "Upstream server failed with HTTP $httpCode."
                PlaybackFailureKind.Unknown ->
                    redactCrashReport(
                        error.cause?.message?.takeIf { it.isNotBlank() }
                            ?: error.message?.takeIf { it.isNotBlank() }
                            ?: "Playback failed unexpectedly (${error.errorCodeName})."
                    )
            }

            val detailText = redactCrashReport(
                buildString {
                    appendLine("Track: ${title.orEmpty().ifBlank { "Unknown track" }}")
                    if (!artist.isNullOrBlank()) appendLine("Artist: $artist")
                    if (!source.isNullOrBlank()) appendLine("Engine/Source: $source")
                    appendLine("Code: ${error.errorCodeName} (${error.errorCode})")
                    if (httpCode != null) appendLine("HTTP Status: $httpCode")
                    appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) / Android ${Build.VERSION.RELEASE}")
                    appendLine("Message: ${error.message.orEmpty().ifBlank { "none" }}")
                    error.cause?.let { c ->
                        appendLine("Cause: ${c::class.java.simpleName}: ${c.message.orEmpty()}")
                    }
                }.trim()
            )

            return PlaybackErrorEvent(
                title = title?.takeIf { it.isNotBlank() } ?: "Current Track",
                artist = artist?.takeIf { it.isNotBlank() },
                source = source,
                errorCodeName = error.errorCodeName,
                errorCode = error.errorCode,
                httpStatusCode = httpCode,
                kind = kind,
                headline = headline,
                reason = reason,
                technicalDetail = detailText,
            )
        }

        private fun findHttpStatusCode(error: Throwable): Int? {
            var current: Throwable? = error
            while (current != null) {
                if (current is HttpDataSource.InvalidResponseCodeException) {
                    return current.responseCode
                }
                current = current.cause
            }
            return null
        }

        private inline fun <reified T : Throwable> hasCause(error: Throwable): Boolean {
            var current: Throwable? = error
            while (current != null) {
                if (current is T) return true
                current = current.cause
            }
            return false
        }
    }
}

/**
 * ArchiveTune-inspired `ModalBottomSheet` displayed on terminal playback failure so all 4
 * Now Playing styles and the MiniPlayer share one non-intrusive diagnostic & retry flow.
 */
@Composable
fun PlaybackErrorSheet(
    event: PlaybackErrorEvent,
    accentColor: Color,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenLogin: () -> Unit = {},
) {
    val context = LocalContext.current
    var showDetails by remember(event.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val badgeColor = MaterialTheme.colorScheme.errorContainer
                val badgeTint = MaterialTheme.colorScheme.onErrorContainer
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (event.kind) {
                            PlaybackFailureKind.NoInternet, PlaybackFailureKind.Timeout -> Icons.Outlined.WifiOff
                            PlaybackFailureKind.LoginRefreshRequired -> Icons.Outlined.Lock
                            else -> Icons.Outlined.MusicOff
                        },
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(event.title)
                            event.artist?.let { append(" • $it") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = event.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp),
                )
            }

            TextButton(
                onClick = { showDetails = !showDetails },
                modifier = Modifier.align(Alignment.Start),
            ) {
                Icon(
                    imageVector = if (showDetails) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (showDetails) "Hide technical details" else "Technical details")
            }

            AnimatedVisibility(visible = showDetails) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = event.technicalDetail,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp),
                        )
                    }
                }
            }

            val onAccentText = if (accentColor.luminance() > 0.5f) Color.Black else Color.White
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccentText,
                    ),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = onSkipNext,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Next track", fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        copyTextToClipboard(context, event.technicalDetail)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy error", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        CrashHandler.openLogs(context)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Outlined.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Crash logs", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (event.requiresLoginRefresh || event.httpStatusCode == 403) {
                TextButton(
                    onClick = onOpenLogin,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open YouTube Sign-In")
                }
            }
        }
    }
}

private fun copyTextToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Lytrix Playback Error", text))
    Toast.makeText(context, "Error details copied", Toast.LENGTH_SHORT).show()
}
