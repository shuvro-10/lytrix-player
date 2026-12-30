package com.musicplayer.lytrix.ui

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicplayer.lytrix.feature.video.VideoPreferences
import com.musicplayer.lytrix.feature.video.VideoSortField
import com.musicplayer.lytrix.model.Video
import com.musicplayer.lytrix.utils.CustomMediaTitleStore
import com.musicplayer.lytrix.utils.MediaFileOps
import com.musicplayer.lytrix.utils.TrashManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

data class VideoFolderItem(
    val folderPath: String,
    val folderName: String,
    val videoCount: Int,
    val totalSizeBytes: Long,
    val latestModified: Long,
    val thumbnailUri: String,
    val videos: List<Video>,
)

class VideosViewModel : ViewModel() {

    private val _videosList = MutableStateFlow<List<Video>>(emptyList())
    val videosList: StateFlow<List<Video>> = _videosList.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasLoadedOnce = MutableStateFlow(false)
    val hasLoadedOnce: StateFlow<Boolean> = _hasLoadedOnce.asStateFlow()

    /**
     * Loads local videos from MediaStore with full metadata (resolution, folder bucket,
     * durationMs, sizeBytes, mimeType, dateAdded). Safe against redundant concurrent calls.
     */
    fun loadVideos(
        context: Context,
        hiddenIds: List<Long> = emptyList(),
        forceRefresh: Boolean = false,
    ) {
        if (_isLoading.value && !forceRefresh) return
        _isLoading.value = true
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val list = mutableListOf<Video>()
            val projection = buildList {
                add(MediaStore.Video.Media._ID)
                add(MediaStore.Video.Media.TITLE)
                add(MediaStore.Video.Media.DISPLAY_NAME)
                add(MediaStore.Video.Media.DURATION)
                add(MediaStore.Video.Media.SIZE)
                add(MediaStore.Video.Media.DATA)
                add(MediaStore.Video.Media.DATE_MODIFIED)
                add(MediaStore.Video.Media.DATE_ADDED)
                add(MediaStore.Video.Media.WIDTH)
                add(MediaStore.Video.Media.HEIGHT)
                add(MediaStore.Video.Media.MIME_TYPE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                    add(MediaStore.Video.Media.RELATIVE_PATH)
                }
            }.toTypedArray()

            val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
            val hiddenSet = hiddenIds.filter { it < 0L }.mapTo(HashSet()) { -it }

            runCatching {
                appContext.contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                    val displayCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                    val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                    val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                    val dateModCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                    val dateAddCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                    val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                    val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                    val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                    } else -1
                    val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                    } else -1

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        if (hiddenSet.contains(id)) continue

                        val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                        val displayName = if (displayCol >= 0) cursor.getString(displayCol) else null
                        val fallbackTitle = rawTitle?.takeIf { it.isNotBlank() }
                            ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                            ?: "Unknown"
                        val title = CustomMediaTitleStore.resolveTitle(appContext, -id, displayName) ?: fallbackTitle
                        val durationMs = if (durationCol >= 0) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L
                        val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                        val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                        val dateModified = if (dateModCol >= 0) cursor.getLong(dateModCol) else 0L
                        val dateAdded = if (dateAddCol >= 0) cursor.getLong(dateAddCol) else 0L
                        val width = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0
                        val height = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0
                        val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                        val bucketName = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty() else ""

                        val folderPath = resolveFolderPath(path, relPath)
                        val folderName = resolveFolderName(bucketName, folderPath)
                        val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                        list.add(
                            Video(
                                id = id,
                                title = title,
                                durationText = formatDuration(durationMs),
                                sizeText = formatSize(sizeBytes),
                                path = path,
                                uriString = uri.toString(),
                                dateModified = dateModified,
                                durationMs = durationMs,
                                sizeBytes = sizeBytes,
                                width = width,
                                height = height,
                                folderPath = folderPath,
                                folderName = folderName,
                                mimeType = mimeType,
                                dateAdded = dateAdded,
                            ),
                        )
                    }
                }
            }

            withContext(Dispatchers.Main) {
                _videosList.value = list
                _hasLoadedOnce.value = true
                _isLoading.value = false
            }
        }
    }

    fun onVideosTrashedBySystem(context: Context, videos: List<Video>) {
        if (videos.isEmpty()) return
        val trashedIds = videos.mapTo(HashSet()) { it.id }
        videos.forEach { video ->
            VideoPreferences.clearResumePosition(context, video.uriString)
        }
        _videosList.value = _videosList.value.filterNot { it.id in trashedIds }
    }

    fun deleteVideo(context: Context, video: Video) {
        deleteVideos(context, listOf(video))
    }

    fun deleteVideos(context: Context, videos: List<Video>, onDone: (Int) -> Unit = {}) {
        if (videos.isEmpty()) {
            onDone(0)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val trashedIds = HashSet<Long>()
            videos.forEach { video ->
                runCatching {
                    val moved = TrashManager.moveToTrash(
                        context,
                        Uri.parse(video.uriString),
                        video.path,
                        true,
                    )
                    if (moved) {
                        trashedIds.add(video.id)
                        VideoPreferences.clearResumePosition(context, video.uriString)
                    }
                }
            }
            if (trashedIds.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    _videosList.value = _videosList.value.filterNot { it.id in trashedIds }
                }
            }
            withContext(Dispatchers.Main) { onDone(trashedIds.size) }
        }
    }

    fun hideVideos(context: Context, videos: List<Video>) {
        if (videos.isEmpty()) return
        val ids = videos.mapTo(HashSet()) { it.id }
        _videosList.value = _videosList.value.filterNot { it.id in ids }
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).hiddenSongDao()
            ids.forEach { id ->
                dao.insertHiddenSong(com.musicplayer.lytrix.db.HiddenSongEntity(-id))
            }
        }
    }

    // Legacy overloads retained for VideoPlayerFullscreen compatibility
    fun hideVideo(context: Context, video: Video) {
        hideVideos(context, listOf(video))
    }

    fun hideVideo(video: Video) {
        _videosList.value = _videosList.value.filter { it.id != video.id }
    }

    private fun queryVideoDisplayNameAndData(context: Context, uri: Uri): Pair<String?, String?> {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATA),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val dn = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME).let { if (it >= 0) c.getString(it) else null }
                    val data = c.getColumnIndex(MediaStore.MediaColumns.DATA).let { if (it >= 0) c.getString(it) else null }
                    dn to data
                } else null
            }
        }.getOrNull() ?: (null to null)
    }

    suspend fun renameVideoDetailed(
        context: Context,
        video: Video,
        newName: String,
    ): MediaFileOps.RenameResult = withContext(Dispatchers.IO) {
        val sanitized = MediaFileOps.sanitizeMediaFileName(newName)
        if (sanitized.isEmpty()) {
            return@withContext MediaFileOps.RenameResult.Failed("Please enter a valid name")
        }

        val contentUri = if (video.uriString.startsWith("content://", ignoreCase = true)) {
            Uri.parse(video.uriString)
        } else {
            ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, video.id)
        }
        val (queriedDisplayName, queriedData) = if (contentUri.scheme.equals("content", ignoreCase = true)) {
            queryVideoDisplayNameAndData(context, contentUri)
        } else {
            null to null
        }
        val currentPath = video.path.takeIf { it.isNotBlank() } ?: queriedData.orEmpty()
        val extensionSource = queriedDisplayName?.takeIf { it.isNotBlank() } ?: currentPath
        val cleanTitle = MediaFileOps.stripExtensionIfMatching(sanitized, extensionSource)
        val newDisplayName = MediaFileOps.buildRenamedFileName(cleanTitle, extensionSource)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            contentUri.scheme.equals("content", ignoreCase = true)
        ) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, newDisplayName)
                    put(MediaStore.MediaColumns.TITLE, cleanTitle)
                }
                val rowsUpdated = context.contentResolver.update(contentUri, values, null, null)
                val (afterDisplayName, afterData) = queryVideoDisplayNameAndData(context, contentUri)
                val verified = rowsUpdated > 0 || afterDisplayName.equals(newDisplayName, ignoreCase = true)
                if (!verified) {
                    return@withContext MediaFileOps.RenameResult.Failed("Could not rename video (name may already exist)")
                }
                val resolvedDisplay = afterDisplayName?.takeIf { it.isNotBlank() } ?: newDisplayName
                val newPath = afterData?.takeIf { it.isNotBlank() }
                    ?: MediaFileOps.replaceFileNameInPath(currentPath, resolvedDisplay)
                    ?: video.path

                CustomMediaTitleStore.save(context, -video.id, cleanTitle, resolvedDisplay)
                withContext(Dispatchers.Main) {
                    _videosList.value = _videosList.value.map {
                        if (it.id == video.id) it.copy(title = cleanTitle, path = newPath) else it
                    }
                    PlayerViewModel.activeInstance?.onExternalMediaRenamed(-video.id, cleanTitle, newPath)
                }
                return@withContext MediaFileOps.RenameResult.Success(cleanTitle, newPath)
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val pendingIntent = MediaStore.createWriteRequest(context.contentResolver, listOf(contentUri))
                    return@withContext MediaFileOps.RenameResult.NeedsWritePermission(pendingIntent.intentSender)
                }
                if (e is android.app.RecoverableSecurityException) {
                    return@withContext MediaFileOps.RenameResult.NeedsWritePermission(e.userAction.actionIntent.intentSender)
                }
                return@withContext MediaFileOps.RenameResult.Failed("Permission required to rename video")
            } catch (e: Exception) {
                e.printStackTrace()
                return@withContext MediaFileOps.RenameResult.Failed(e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Rename failed")
            }
        }

        // Legacy Android 9 & direct file fallback
        try {
            val file = File(currentPath)
            if (!file.exists()) {
                return@withContext MediaFileOps.RenameResult.Failed("Video file not found")
            }
            val newFile = File(file.parentFile, newDisplayName)
            if (newFile.exists() && newFile.canonicalPath != file.canonicalPath) {
                return@withContext MediaFileOps.RenameResult.Failed("A video with this name already exists")
            }
            if (file.renameTo(newFile)) {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(file.absolutePath, newFile.absolutePath),
                    null,
                    null,
                )
                CustomMediaTitleStore.save(context, -video.id, cleanTitle, newFile.name)
                val updatedUri = if (video.uriString.startsWith("file://")) "file://${newFile.absolutePath}" else video.uriString
                withContext(Dispatchers.Main) {
                    _videosList.value = _videosList.value.map {
                        if (it.id == video.id) {
                            it.copy(title = cleanTitle, uriString = updatedUri, path = newFile.absolutePath)
                        } else it
                    }
                    PlayerViewModel.activeInstance?.onExternalMediaRenamed(-video.id, cleanTitle, newFile.absolutePath)
                }
                return@withContext MediaFileOps.RenameResult.Success(cleanTitle, newFile.absolutePath)
            }
            return@withContext MediaFileOps.RenameResult.Failed("Storage did not allow renaming this video")
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext MediaFileOps.RenameResult.Failed(e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Rename failed")
        }
    }

    suspend fun renameVideo(context: Context, video: Video, newName: String): IntentSender? {
        return when (val result = renameVideoDetailed(context, video, newName)) {
            is MediaFileOps.RenameResult.NeedsWritePermission -> result.intentSender
            else -> null
        }
    }

    companion object {
        fun resolveFolderPath(dataPath: String, relativePath: String): String {
            if (dataPath.isNotBlank()) {
                val parent = File(dataPath).parent
                if (!parent.isNullOrBlank()) return parent
            }
            return relativePath.trimEnd('/').ifBlank { "Videos" }
        }

        fun resolveFolderName(bucketName: String, folderPath: String): String {
            val normalizedPath = folderPath.trimEnd('/')
            val candidate = bucketName.trim().ifBlank { normalizedPath.substringAfterLast('/') }
            if (candidate == "0" || normalizedPath.equals("/storage/emulated/0", ignoreCase = true)) {
                return "Internal storage"
            }
            return candidate.ifBlank { "Videos" }
        }

        fun filterAndSort(
            videos: List<Video>,
            query: String,
            sortField: VideoSortField,
            ascending: Boolean,
        ): List<Video> {
            val filtered = if (query.isBlank()) {
                videos
            } else {
                val q = query.trim().lowercase(Locale.ROOT)
                videos.filter {
                    it.title.lowercase(Locale.ROOT).contains(q) ||
                        it.folderName.lowercase(Locale.ROOT).contains(q)
                }
            }
            val sorted = when (sortField) {
                VideoSortField.TITLE -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
                VideoSortField.DATE -> filtered.sortedBy { it.dateModified }
                VideoSortField.DURATION -> filtered.sortedBy { it.durationMs }
                VideoSortField.SIZE -> filtered.sortedBy { it.sizeBytes }
            }
            return if (ascending) sorted else sorted.reversed()
        }

        fun groupIntoFolders(
            videos: List<Video>,
            sortField: VideoSortField,
            ascending: Boolean,
        ): List<VideoFolderItem> {
            val grouped = videos.groupBy { it.folderPath.ifBlank { it.folderName } }
                .map { (path, items) ->
                    val latest = items.maxByOrNull { it.dateModified } ?: items.first()
                    VideoFolderItem(
                        folderPath = path,
                        folderName = latest.folderName.ifBlank { "Videos" },
                        videoCount = items.size,
                        totalSizeBytes = items.sumOf { it.sizeBytes },
                        latestModified = items.maxOfOrNull { it.dateModified } ?: 0L,
                        thumbnailUri = latest.uriString,
                        videos = items,
                    )
                }
            val sorted = when (sortField) {
                VideoSortField.TITLE -> grouped.sortedBy { it.folderName.lowercase(Locale.ROOT) }
                VideoSortField.DATE -> grouped.sortedBy { it.latestModified }
                VideoSortField.DURATION -> grouped.sortedBy { it.videos.sumOf { v -> v.durationMs } }
                VideoSortField.SIZE -> grouped.sortedBy { it.totalSizeBytes }
            }
            return if (ascending) sorted else sorted.reversed()
        }

        fun formatDuration(durationMillis: Long): String {
            val totalSecs = (durationMillis / 1000L).coerceAtLeast(0L)
            val hours = totalSecs / 3600L
            val mins = (totalSecs % 3600L) / 60L
            val secs = totalSecs % 60L
            return if (hours > 0L) {
                String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
            } else {
                String.format(Locale.US, "%02d:%02d", mins, secs)
            }
        }

        fun formatSize(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
            return DecimalFormat("#,##0.#").format(bytes / 1024.0.pow(digitGroups.toDouble())) + " " + units[digitGroups]
        }
    }
}
