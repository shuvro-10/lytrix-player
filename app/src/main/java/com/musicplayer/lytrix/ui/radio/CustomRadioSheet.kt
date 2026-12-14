package com.musicplayer.lytrix.ui.radio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.musicplayer.lytrix.feature.radio.CustomRadioError
import com.musicplayer.lytrix.feature.radio.LiveRadioArtworkLoader
import com.musicplayer.lytrix.feature.radio.RadioImportResult
import com.musicplayer.lytrix.feature.radio.RadioStation
import com.musicplayer.lytrix.feature.radio.RadioUrlPolicy
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomRadioSheet(
    station: RadioStation?,
    saving: Boolean,
    error: CustomRadioError?,
    imported: RadioImportResult?,
    onDismiss: () -> Unit,
    onChanged: () -> Unit,
    onImport: (Uri) -> Unit,
    onSave: (name: String, streamUrl: String, imageUrl: String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var name by rememberSaveable(station?.uuid) { mutableStateOf(station?.name.orEmpty()) }
    var stream by rememberSaveable(station?.uuid) { mutableStateOf(station?.streamUrl.orEmpty()) }
    var image by rememberSaveable(station?.uuid) { mutableStateOf(station?.faviconUrl.orEmpty()) }
    var importing by rememberSaveable { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importing = true
            onImport(uri)
        }
    }
    val busy by rememberUpdatedState(saving)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value -> value != androidx.compose.material3.SheetValue.Hidden || !busy }
    )
    val importFailed = error == CustomRadioError.Playlist
    val importDone = station == null && imported != null && name.isBlank() && stream.isBlank()
    val fieldShape = RoundedCornerShape(18.dp)

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        dragHandle = null,
        containerColor = colors.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))

            CustomRadioPreviewRow(
                title = if (station == null) "Add Live Radio" else "Edit Custom Station",
                name = name,
                stream = stream,
                image = image
            )

            if (station == null) {
                Surface(
                    onClick = {
                        onChanged()
                        picker.launch(
                            arrayOf(
                                "audio/x-mpegurl",
                                "audio/mpegurl",
                                "application/x-mpegurl",
                                "audio/x-scpls",
                                "application/pls+xml",
                                "*/*"
                            )
                        )
                    },
                    enabled = !saving,
                    shape = fieldShape,
                    color = colors.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (saving && importing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.onPrimaryContainer
                                )
                            } else {
                                Icon(
                                    when {
                                        importFailed -> Icons.Rounded.ErrorOutline
                                        imported != null -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.FileOpen
                                    },
                                    contentDescription = null,
                                    tint = if (importFailed) colors.error else colors.onPrimaryContainer
                                )
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Import M3U / PLS Playlist",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface
                            )
                            Text(
                                when {
                                    importFailed -> CustomRadioError.Playlist.message
                                    imported != null -> "Imported ${imported.added} stations (${imported.skipped} skipped)"
                                    else -> "Batch-import stations from an .m3u or .pls file"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (importFailed) colors.error else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CustomRadioField(
                    value = name,
                    label = "Station name",
                    icon = Icons.Rounded.Radio,
                    shape = fieldShape,
                    enabled = !saving,
                    isError = error == CustomRadioError.Name,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                    onValueChange = { name = it.take(160); onChanged() }
                )
                CustomRadioField(
                    value = stream,
                    label = "Stream URL (http / https / .m3u / .pls)",
                    icon = Icons.Rounded.Link,
                    shape = fieldShape,
                    enabled = !saving,
                    isError = error == CustomRadioError.StreamUrl || error == CustomRadioError.Duplicate,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                    onValueChange = { stream = it.take(4096); onChanged() }
                )
                CustomRadioField(
                    value = image,
                    label = "Artwork URL (optional)",
                    icon = Icons.Rounded.Image,
                    shape = fieldShape,
                    enabled = !saving,
                    isError = error == CustomRadioError.ImageUrl,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                    onValueChange = { image = it.take(4096); onChanged() }
                )
            }

            if (error != null && !importFailed) {
                Text(
                    error.message,
                    color = colors.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!importDone) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                    ) { Text("Cancel") }
                }
                Button(
                    onClick = {
                        if (importDone) {
                            onDismiss()
                        } else {
                            importing = false
                            onSave(name, stream, image)
                        }
                    },
                    enabled = importDone || !saving,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                ) {
                    if (saving && !importing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = colors.onPrimary
                        )
                    } else {
                        Text(if (importDone) "Done" else "Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomRadioPreviewRow(title: String, name: String, stream: String, image: String) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val imageLoader = remember(context.applicationContext) { LiveRadioArtworkLoader.get(context.applicationContext) }
    val validImage = remember(image) { image.trim().takeIf { RadioUrlPolicy.isAllowed(it) } }
    val host = remember(stream) { stream.trim().toHttpUrlOrNull()?.host.orEmpty() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.tertiaryContainer))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Podcasts, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(28.dp))
            if (validImage != null) {
                AsyncImage(
                    model = remember(validImage) { ImageRequest.Builder(context).data(validImage).crossfade(true).build() },
                    imageLoader = imageLoader,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                when {
                    name.isNotBlank() -> name
                    host.isNotBlank() -> host
                    else -> "Enter a live stream URL or import a playlist"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CustomRadioField(
    value: String,
    label: String,
    icon: ImageVector,
    shape: RoundedCornerShape,
    enabled: Boolean,
    isError: Boolean,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        singleLine = true,
        enabled = enabled,
        isError = isError,
        shape = shape,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        modifier = Modifier.fillMaxWidth()
    )
}
