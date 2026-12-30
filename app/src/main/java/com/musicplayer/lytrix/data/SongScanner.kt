package com.musicplayer.lytrix.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.utils.CustomMediaTitleStore
import com.musicplayer.lytrix.utils.MediaFileOps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SongScanner(private val context: Context) {

    suspend fun scanSongs(whitelistIds: List<Long> = emptyList()): List<Song> = withContext(Dispatchers.IO) {
        val songList = mutableListOf<Song>()
        val whitelistSet = whitelistIds.toHashSet()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATA
        )

        // Select all music files (is_music != 0)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            // Scan Music first
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val displayNameColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val filePath = if (dataColumn != -1) cursor.getString(dataColumn) else null
                    val duration = cursor.getLong(durationColumn)
                    val isAutoHidden = MediaFileOps.isSystemAutoHiddenAudio(duration, filePath)

                    if (isAutoHidden && !whitelistSet.contains(id)) {
                        continue
                    }

                    val albumId = cursor.getLong(albumIdColumn)
                    var hasLyrics = false
                    val displayName = if (displayNameColumn != -1) cursor.getString(displayNameColumn) else null
                    val mediaTitle = cursor.getString(titleColumn)?.takeIf { it.isNotBlank() }
                        ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                        ?: "Unknown Track"
                    val title = CustomMediaTitleStore.resolveTitle(context, id, displayName) ?: mediaTitle
                    val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                    val album = cursor.getString(albumColumn) ?: "Unknown Album"

                    val uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                    )

                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()

                    val tempSong = Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        duration = duration,
                        uriString = uri.toString(),
                        albumArtUriString = albumArtUri,
                        filePath = filePath
                    )

                    if (com.musicplayer.lytrix.utils.LyricsFetcher.hasLyricsFast(tempSong)) {
                        hasLyrics = true
                    }

                    songList.add(tempSong.copy(hasLyrics = hasLyrics))
                }
            }

            // Scan Video (MVs)
            val videoProjection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.TITLE,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.ARTIST,
                MediaStore.Video.Media.ALBUM,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.DATA
            )
            val videoSelection = "${MediaStore.Video.Media.DURATION} >= 90000 AND ${MediaStore.Video.Media.DURATION} <= 600000" // 1.5 mins to 10 mins
            val videoSortOrder = "${MediaStore.Video.Media.TITLE} ASC"

            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                videoProjection,
                videoSelection,
                null,
                videoSortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val displayNameColumn = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dataColumn = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val filePath = if (dataColumn != -1) cursor.getString(dataColumn) else null
                    val duration = cursor.getLong(durationColumn)

                    if (filePath != null) {
                        val lowerPath = filePath.lowercase()
                        if (lowerPath.contains("/dcim/camera/") ||
                            lowerPath.contains("/screenrecord") ||
                            lowerPath.contains("/whatsapp video/") ||
                            lowerPath.contains("/movies/") ||
                            lowerPath.contains("/telegram video/")) {
                            continue
                        }
                    }

                    val displayName = if (displayNameColumn != -1) cursor.getString(displayNameColumn) else null
                    val mediaTitle = cursor.getString(titleColumn)?.takeIf { it.isNotBlank() }
                        ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                        ?: "Unknown Video"
                    val title = CustomMediaTitleStore.resolveTitle(context, -id, displayName) ?: mediaTitle
                    val artist = "Music Video"
                    val album = "Video"

                    val uri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id
                    )

                    val tempSong = Song(
                        id = -id,
                        title = title,
                        artist = artist,
                        album = album,
                        duration = duration,
                        uriString = uri.toString(),
                        albumArtUriString = null,
                        filePath = filePath,
                        isVideo = true
                    )

                    songList.add(tempSong)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Return local songs
        songList
    }

    suspend fun scanHiddenSongs(
        hiddenIds: List<Long>,
        whitelistIds: List<Long> = emptyList(),
    ): List<Song> = withContext(Dispatchers.IO) {
        val songList = mutableListOf<Song>()
        val hiddenSet = hiddenIds.toHashSet()
        val whitelistSet = whitelistIds.toHashSet()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATA
        )

        // Select all music files
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            // Scan Audio
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val displayNameColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val duration = cursor.getLong(durationColumn)
                    val albumId = cursor.getLong(albumIdColumn)
                    val filePath = if (dataColumn != -1) cursor.getString(dataColumn) else null
                    val isAutoHidden = MediaFileOps.isSystemAutoHiddenAudio(duration, filePath)

                    if (MediaFileOps.shouldShowInHiddenAudioList(id, isAutoHidden, hiddenSet, whitelistSet)) {
                        val displayName = if (displayNameColumn != -1) cursor.getString(displayNameColumn) else null
                        val mediaTitle = cursor.getString(titleColumn)?.takeIf { it.isNotBlank() }
                            ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                            ?: "Unknown Track"
                        val title = CustomMediaTitleStore.resolveTitle(context, id, displayName) ?: mediaTitle
                        val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                        val album = cursor.getString(albumColumn) ?: "Unknown Album"

                        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                        val albumArtUri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId).toString()

                        val tempSong = Song(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            duration = duration,
                            uriString = uri.toString(),
                            albumArtUriString = albumArtUri,
                            filePath = filePath
                        )
                        songList.add(tempSong)
                    }
                }
            }

            // Scan explicitly hidden Videos
            val hiddenVideoPositiveIds = hiddenSet.filter { it < 0L }.map { -it }
            if (hiddenVideoPositiveIds.isNotEmpty()) {
                val videoProjection = arrayOf(
                    MediaStore.Video.Media._ID,
                    MediaStore.Video.Media.TITLE,
                    MediaStore.Video.Media.DISPLAY_NAME,
                    MediaStore.Video.Media.DURATION,
                    MediaStore.Video.Media.DATA
                )
                val videoSelection = "${MediaStore.Video.Media._ID} IN (${hiddenVideoPositiveIds.joinToString(",")})"
                context.contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    videoProjection,
                    videoSelection,
                    null,
                    "${MediaStore.Video.Media.TITLE} ASC"
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                    val displayNameColumn = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                    val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                    val dataColumn = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idColumn)
                        val negId = -id
                        val duration = cursor.getLong(durationColumn)
                        val filePath = if (dataColumn != -1) cursor.getString(dataColumn) else null
                        val displayName = if (displayNameColumn != -1) cursor.getString(displayNameColumn) else null
                        val mediaTitle = cursor.getString(titleColumn)?.takeIf { it.isNotBlank() }
                            ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                            ?: "Unknown Video"
                        val title = CustomMediaTitleStore.resolveTitle(context, negId, displayName) ?: mediaTitle
                        val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id).toString()

                        songList.add(
                            Song(
                                id = negId,
                                title = title,
                                artist = "Video File",
                                album = "Hidden Video",
                                duration = duration,
                                uriString = uri,
                                albumArtUriString = uri,
                                filePath = filePath,
                                isVideo = true
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        songList
    }
}
