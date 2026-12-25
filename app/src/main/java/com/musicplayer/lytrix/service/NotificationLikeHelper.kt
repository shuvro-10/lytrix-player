package com.musicplayer.lytrix.service

import android.content.Context
import android.os.Bundle
import androidx.media3.common.MediaItem
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.db.SongMetadataEntity
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.widget.LytrixWidgetUpdater
import org.json.JSONObject

/**
 * Shared favorite / metadata helper used by both [PlaybackService] notifications and
 * [com.musicplayer.lytrix.ui.PlayerViewModel] so liking a track from the notification shade
 * stays synchronized with Room (local) and SharedPreferences (cloud/online) stores.
 */
object NotificationLikeHelper {
    const val EXTRA_SONG_ID = "lytrix_song_id"
    const val EXTRA_ORIGINAL_ID = "lytrix_original_id"
    const val EXTRA_FILE_PATH = "lytrix_file_path"
    const val EXTRA_MEDIA_TYPE = "lytrix_media_type"
    const val EXTRA_ALBUM = "lytrix_album"
    const val EXTRA_URI = "lytrix_uri"
    const val EXTRA_ARTWORK = "lytrix_artwork"
    const val EXTRA_CHANNEL_ID = "lytrix_channel_id"

    fun buildMetadataExtras(song: Song): Bundle = Bundle().apply {
        putLong(EXTRA_SONG_ID, song.id)
        song.originalId?.let { putString(EXTRA_ORIGINAL_ID, it) }
        song.filePath?.let { putString(EXTRA_FILE_PATH, it) }
        song.mediaType?.let { putString(EXTRA_MEDIA_TYPE, it) }
        putString(EXTRA_ALBUM, song.album)
        putString(EXTRA_URI, song.uriString)
        song.albumArtUriString?.let { putString(EXTRA_ARTWORK, it) }
        song.channelId?.let { putString(EXTRA_CHANNEL_ID, it) }
    }

    fun isOnlineSource(filePath: String?, uriString: String?): Boolean {
        val onlinePaths = setOf(
            "ONLINE", "ONLINE_LYTRIX", "OFFLINE",
            "ONLINE_PODCAST", "OFFLINE_PODCAST",
            "ONLINE_AUDIOBOOK", "OFFLINE_AUDIOBOOK",
            "ONLINE_RADIO",
        )
        return filePath in onlinePaths ||
            uriString?.startsWith("http", ignoreCase = true) == true ||
            filePath?.startsWith("http", ignoreCase = true) == true
    }

    fun resolveOnlinePrefsName(filePath: String?, mediaType: String?, album: String?): String {
        val isAb = mediaType.equals("AUDIOBOOK", ignoreCase = true) ||
            filePath == "ONLINE_AUDIOBOOK" ||
            filePath == "OFFLINE_AUDIOBOOK" ||
            (album?.contains("Audiobook", ignoreCase = true) == true &&
                !album.equals("Podcast/Audiobook", ignoreCase = true))
        if (isAb) return "online_liked_audiobooks"

        val isPod = mediaType.equals("PODCAST", ignoreCase = true) ||
            filePath == "ONLINE_PODCAST" ||
            filePath == "OFFLINE_PODCAST" ||
            (album?.contains("Podcast", ignoreCase = true) == true &&
                !album.equals("Podcast/Audiobook", ignoreCase = true))
        if (isPod) return "online_liked_podcasts"

        return "online_liked_songs"
    }

    suspend fun isMediaItemLiked(context: Context, item: MediaItem?): Boolean {
        if (item == null) return false
        val appCtx = context.applicationContext
        val extras = item.mediaMetadata.extras
        val songId = extras?.getLong(EXTRA_SONG_ID, 0L)?.takeIf { it != 0L }
            ?: item.mediaId.toLongOrNull()
        val filePath = extras?.getString(EXTRA_FILE_PATH)
        val uriString = extras?.getString(EXTRA_URI)
            ?: item.localConfiguration?.uri?.toString()
        val originalId = extras?.getString(EXTRA_ORIGINAL_ID)?.ifBlank { null }
        val mediaType = extras?.getString(EXTRA_MEDIA_TYPE)
        val album = extras?.getString(EXTRA_ALBUM)
            ?: item.mediaMetadata.albumTitle?.toString()

        return if (isOnlineSource(filePath, uriString)) {
            val likeKey = originalId ?: songId?.toString() ?: item.mediaId
            val isRadio = filePath == com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH ||
                mediaType.equals(com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE, ignoreCase = true)
            if (isRadio) {
                return com.musicplayer.lytrix.feature.radio.RadioStore(appCtx).favorites()
                    .any { it.uuid.equals(likeKey, ignoreCase = true) }
            }
            val prefName = resolveOnlinePrefsName(filePath, mediaType, album)
            val liked = appCtx.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                .getStringSet("liked_ids", emptySet())
                ?: emptySet()
            likeKey in liked
        } else {
            if (songId == null) return false
            runCatching {
                AppDatabase.getDatabase(appCtx).songMetadataDao().getMetadata(songId)?.isFavorite == true
            }.getOrDefault(false)
        }
    }

    suspend fun toggleMediaItemLike(context: Context, item: MediaItem?): Boolean? {
        if (item == null) return null
        val appCtx = context.applicationContext
        val extras = item.mediaMetadata.extras
        val songId = extras?.getLong(EXTRA_SONG_ID, 0L)?.takeIf { it != 0L }
            ?: item.mediaId.toLongOrNull()
        val filePath = extras?.getString(EXTRA_FILE_PATH)
        val uriString = extras?.getString(EXTRA_URI)
            ?: item.localConfiguration?.uri?.toString()
            ?: ""
        val originalId = extras?.getString(EXTRA_ORIGINAL_ID)?.ifBlank { null }
        val mediaType = extras?.getString(EXTRA_MEDIA_TYPE)
        val album = extras?.getString(EXTRA_ALBUM)
            ?: item.mediaMetadata.albumTitle?.toString()

        val result = if (isOnlineSource(filePath, uriString)) {
            val likeKey = originalId ?: songId?.toString() ?: item.mediaId
            val isRadio = filePath == com.musicplayer.lytrix.feature.radio.LIVE_RADIO_FILE_PATH ||
                mediaType.equals(com.musicplayer.lytrix.feature.radio.LIVE_RADIO_MEDIA_TYPE, ignoreCase = true)
            if (isRadio) {
                val store = com.musicplayer.lytrix.feature.radio.RadioStore(appCtx)
                val currentlyFav = store.favorites().any { it.uuid.equals(likeKey, ignoreCase = true) }
                val existingStation = store.favorites().firstOrNull { it.uuid.equals(likeKey, ignoreCase = true) }
                    ?: store.recent().firstOrNull { it.uuid.equals(likeKey, ignoreCase = true) }
                val candidateArt = (extras?.getString(EXTRA_ARTWORK)
                    ?: item.mediaMetadata.artworkUri?.toString())
                    ?.takeUnless { it.startsWith("file://", ignoreCase = true) || it.startsWith("content://", ignoreCase = true) }
                    ?.takeIf(com.musicplayer.lytrix.feature.radio.RadioUrlPolicy::isAllowed)
                    .orEmpty()
                val station = existingStation ?: com.musicplayer.lytrix.feature.radio.RadioStation(
                    uuid = likeKey,
                    name = item.mediaMetadata.title?.toString()?.ifBlank { "Live Radio" } ?: "Live Radio",
                    streamUrl = uriString,
                    resolvedStreamUrl = uriString,
                    faviconUrl = candidateArt,
                    homepageUrl = "",
                    country = item.mediaMetadata.artist?.toString().orEmpty(),
                    countryCode = extras?.getString(EXTRA_CHANNEL_ID).orEmpty(),
                    language = "",
                    tags = emptyList(),
                    codec = "",
                    bitrateKbps = 0,
                    votes = 0,
                    clickCount = 0,
                    lastCheckOk = true,
                )
                store.setFavorite(station, !currentlyFav, System.currentTimeMillis())
                LytrixWidgetUpdater.scheduleUpdate(appCtx, immediate = true)
                return !currentlyFav
            }
            val prefName = resolveOnlinePrefsName(filePath, mediaType, album)
            val prefs = appCtx.getSharedPreferences(prefName, Context.MODE_PRIVATE)
            val oldSet = prefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
            val newSet = HashSet(oldSet)
            var trackArt = extras?.getString(EXTRA_ARTWORK)
                ?: item.mediaMetadata.artworkUri?.toString().orEmpty()
            val isLikedNow = if (likeKey in newSet) {
                newSet.remove(likeKey)
                prefs.edit()
                    .remove("song_data_$likeKey")
                    .remove("podcast_data_$likeKey")
                    .remove("audiobook_data_$likeKey")
                    .putStringSet("liked_ids", newSet)
                    .commit()
                false
            } else {
                newSet.add(likeKey)
                val title = item.mediaMetadata.title?.toString().orEmpty()
                val artist = item.mediaMetadata.artist?.toString().orEmpty()
                val jsonObj = JSONObject().apply {
                    put("id", likeKey)
                    put("title", title)
                    put("title_original", title)
                    put("name", title)
                    put("subtitle", artist)
                    put("artist", artist)
                    put("publisher", artist)
                    put("image", trackArt)
                    put("imageUrl", trackArt)
                    put("image_url", trackArt)
                    put("url", uriString)
                    put("downloadUrl", uriString)
                    put("stream_url", uriString)
                    put("audio", uriString)
                    extras?.getString(EXTRA_CHANNEL_ID)?.let { put("channelId", it) }
                }
                prefs.edit()
                    .putString("song_data_$likeKey", jsonObj.toString())
                    .putString("podcast_data_$likeKey", jsonObj.toString())
                    .putString("audiobook_data_$likeKey", jsonObj.toString())
                    .putStringSet("liked_ids", newSet)
                    .commit()
                true
            }
            if (prefName == "online_liked_songs" && !likeKey.startsWith("spotify_")) {
                com.musicplayer.lytrix.sync.YtmSyncMutations.syncSongLike(
                    context = appCtx,
                    songId = likeKey,
                    liked = isLikedNow,
                    imageUrl = trackArt,
                    mediaUrl = uriString,
                )
            }
            isLikedNow
        } else {
            val localId = songId ?: return null
            val dao = AppDatabase.getDatabase(appCtx).songMetadataDao()
            val existing = dao.getMetadata(localId)
            val newLiked = !(existing?.isFavorite == true)
            if (existing != null) {
                dao.updateFavorite(localId, newLiked)
            } else {
                dao.insertOrUpdate(SongMetadataEntity(songId = localId, isFavorite = newLiked))
            }
            newLiked
        }

        LytrixWidgetUpdater.scheduleUpdate(appCtx, immediate = true)
        return result
    }

    fun songFromMediaItem(item: MediaItem?): com.musicplayer.lytrix.model.Song? {
        if (item == null) return null
        val extras = item.mediaMetadata.extras
        val uriString = extras?.getString(EXTRA_URI)
            ?: item.localConfiguration?.uri?.toString()
            ?: ""
        if (uriString.isBlank() && item.mediaId.isBlank()) return null
        val originalId = extras?.getString(EXTRA_ORIGINAL_ID)?.ifBlank { null }
        val rawSongId = extras?.getLong(EXTRA_SONG_ID, 0L)?.takeIf { it != 0L }
            ?: item.mediaId.toLongOrNull()
            ?: (originalId ?: uriString.ifBlank { item.mediaId }).hashCode().toLong()
        val artwork = extras?.getString(EXTRA_ARTWORK)?.ifBlank { null }
            ?: item.mediaMetadata.artworkUri?.toString()?.ifBlank { null }
        return com.musicplayer.lytrix.model.Song(
            id = rawSongId,
            title = item.mediaMetadata.title?.toString()?.ifBlank { null } ?: "Unknown",
            artist = item.mediaMetadata.artist?.toString()?.ifBlank { null } ?: "Unknown Artist",
            album = extras?.getString(EXTRA_ALBUM)?.ifBlank { null }
                ?: item.mediaMetadata.albumTitle?.toString()?.ifBlank { null }
                ?: "",
            duration = item.mediaMetadata.durationMs?.takeIf { it > 0L } ?: 0L,
            uriString = uriString,
            albumArtUriString = artwork,
            filePath = extras?.getString(EXTRA_FILE_PATH),
            originalId = originalId,
            channelId = extras?.getString(EXTRA_CHANNEL_ID),
            mediaType = extras?.getString(EXTRA_MEDIA_TYPE),
        )
    }
}
