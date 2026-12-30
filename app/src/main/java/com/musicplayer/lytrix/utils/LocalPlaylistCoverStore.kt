package com.musicplayer.lytrix.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Persistent storage for user-chosen custom cover images on local offline playlists.
 * Saves downscaled JPEGs under `filesDir/local_playlist_covers/` and publishes a live [StateFlow]
 * so PlaylistsTabContent and PlaylistDetailScreen update immediately upon selection or removal.
 */
object LocalPlaylistCoverStore {
    private const val PREFS_NAME = "local_playlist_covers"
    private const val DIR_NAME = "local_playlist_covers"
    private const val MAX_DIMENSION = 1024

    private val _covers = MutableStateFlow<Map<Long, String>>(emptyMap())
    private var loaded = false

    fun observeCovers(context: Context): StateFlow<Map<Long, String>> {
        if (!loaded) {
            refreshFromPrefs(context)
        }
        return _covers.asStateFlow()
    }

    fun getCoverPath(context: Context, playlistId: Long): String? {
        if (!loaded) refreshFromPrefs(context)
        val path = _covers.value[playlistId] ?: return null
        return path.takeIf { File(it).let { f -> f.exists() && f.length() > 0L } }
    }

    fun getCoverFile(context: Context, playlistId: Long): File? =
        getCoverPath(context, playlistId)?.let { File(it) }

    private fun refreshFromPrefs(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = mutableMapOf<Long, String>()
        prefs.all.forEach { (k, v) ->
            val id = k.toLongOrNull()
            val path = v as? String
            if (id != null && !path.isNullOrBlank() && File(path).let { it.exists() && it.length() > 0L }) {
                map[id] = path
            }
        }
        _covers.value = map
        loaded = true
    }

    suspend fun saveCoverFromUri(context: Context, playlistId: Long, sourceUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                val dir = File(appCtx.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }
                val destFile = File(dir, "pl_${playlistId}_${System.currentTimeMillis()}.jpg")

                // Decode bounds first to downscale huge gallery photos safely
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appCtx.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                if (maxSide > MAX_DIMENSION) {
                    while (maxSide / (sampleSize * 2) >= MAX_DIMENSION) {
                        sampleSize *= 2
                    }
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = appCtx.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching false

                try {
                    val scaled = if (bitmap.width > MAX_DIMENSION || bitmap.height > MAX_DIMENSION) {
                        val scale = MAX_DIMENSION.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
                        Bitmap.createScaledBitmap(
                            bitmap,
                            (bitmap.width * scale).toInt().coerceAtLeast(1),
                            (bitmap.height * scale).toInt().coerceAtLeast(1),
                            true,
                        )
                    } else {
                        bitmap
                    }
                    FileOutputStream(destFile).use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    if (scaled !== bitmap) scaled.recycle()
                } finally {
                    bitmap.recycle()
                }

                if (!destFile.exists() || destFile.length() <= 0L) return@runCatching false

                // Ensure existing covers are loaded before updating StateFlow
                if (!loaded) refreshFromPrefs(appCtx)
                // Delete previous cover file for this playlist if any
                val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val oldPath = prefs.getString(playlistId.toString(), null)
                if (!oldPath.isNullOrBlank() && oldPath != destFile.absolutePath) {
                    runCatching { File(oldPath).delete() }
                }

                prefs.edit().putString(playlistId.toString(), destFile.absolutePath).apply()
                _covers.value = _covers.value + (playlistId to destFile.absolutePath)
                loaded = true
                true
            }.getOrDefault(false)
        }

    fun removeCover(context: Context, playlistId: Long) {
        val appCtx = context.applicationContext
        if (!loaded) refreshFromPrefs(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldPath = prefs.getString(playlistId.toString(), null)
        if (!oldPath.isNullOrBlank()) {
            runCatching { File(oldPath).delete() }
        }
        prefs.edit().remove(playlistId.toString()).apply()
        _covers.value = _covers.value - playlistId
        loaded = true
    }
}
