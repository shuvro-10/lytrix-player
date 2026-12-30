package com.musicplayer.lytrix.utils

import android.content.Context
import android.content.IntentSender

/**
 * Shared, pure-Kotlin helpers for local audio/video rename, hide/auto-hide filtering,
 * and persisting user-renamed display titles against Android MediaStore ID3 resets.
 */
object MediaFileOps {
    private val FORBIDDEN_FILE_CHARS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    private val MULTI_SPACE = Regex("\\s+")

    sealed class RenameResult {
        data class Success(val newTitle: String, val newFilePath: String?) : RenameResult()
        data class NeedsWritePermission(val intentSender: IntentSender) : RenameResult()
        data class Failed(val reason: String) : RenameResult()
    }

    /**
     * Sanitizes a user-provided media title into a safe filename stem.
     * Returns an empty string if no valid characters remain.
     */
    fun sanitizeMediaFileName(rawName: String): String {
        val cleaned = rawName
            .replace(FORBIDDEN_FILE_CHARS, " ")
            .replace(MULTI_SPACE, " ")
            .trim()
            .trim('.')
            .trim()
        return cleaned
    }

    /**
     * Extracts the lowercase extension (without leading dot) from a path or filename, or "" if none.
     */
    fun extractExtension(pathOrName: String?): String {
        val raw = pathOrName?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        val fileName = raw.substringAfterLast('/').substringAfterLast('\\')
        val dotIndex = fileName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex >= fileName.lastIndex) return ""
        val ext = fileName.substring(dotIndex + 1).trim()
        return if (ext.length in 1..10 && ext.all { it.isLetterOrDigit() }) ext else ""
    }

    /**
     * Combines a clean title with the original file extension without producing duplicate extensions
     * (e.g., typing "My Song.mp3" for an ".mp3" file yields "My Song.mp3", not "My Song.mp3.mp3").
     */
    fun buildRenamedFileName(cleanTitle: String, currentPathOrName: String?): String {
        val ext = extractExtension(currentPathOrName)
        if (ext.isEmpty()) return cleanTitle
        val suffix = ".$ext"
        return if (cleanTitle.endsWith(suffix, ignoreCase = true)) {
            cleanTitle
        } else {
            "$cleanTitle$suffix"
        }
    }

    /**
     * Strips the matching file extension from a clean display title if the user typed it explicitly.
     */
    fun stripExtensionIfMatching(cleanTitle: String, currentPathOrName: String?): String {
        val ext = extractExtension(currentPathOrName)
        if (ext.isEmpty()) return cleanTitle
        val suffix = ".$ext"
        return if (cleanTitle.endsWith(suffix, ignoreCase = true) && cleanTitle.length > suffix.length) {
            cleanTitle.dropLast(suffix.length).trim().ifBlank { cleanTitle }
        } else {
            cleanTitle
        }
    }

    /**
     * Replaces the filename segment of [oldPath] with [newFileName], preserving the directory.
     */
    fun replaceFileNameInPath(oldPath: String?, newFileName: String): String? {
        val raw = oldPath?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val slashIndex = maxOf(raw.lastIndexOf('/'), raw.lastIndexOf('\\'))
        return if (slashIndex >= 0) {
            raw.substring(0, slashIndex + 1) + newFileName
        } else {
            newFileName
        }
    }

    /**
     * Determines whether an audio track should appear in the Hidden Files screen.
     * Auto-hidden tracks that were explicitly unhidden (whitelisted) must NOT remain in Hidden Files.
     */
    fun shouldShowInHiddenAudioList(
        songId: Long,
        isSystemAutoHidden: Boolean,
        hiddenIds: Set<Long>,
        whitelistIds: Set<Long>,
    ): Boolean {
        if (hiddenIds.contains(songId)) return true
        return isSystemAutoHidden && !whitelistIds.contains(songId)
    }

    /**
     * Determines whether an audio track should appear in the main visible Songs library.
     */
    fun shouldIncludeInVisibleAudioList(
        songId: Long,
        isSystemAutoHidden: Boolean,
        hiddenIds: Set<Long>,
        whitelistIds: Set<Long>,
    ): Boolean {
        if (hiddenIds.contains(songId)) return false
        return !isSystemAutoHidden || whitelistIds.contains(songId)
    }

    fun isSystemAutoHiddenAudio(durationMs: Long, filePath: String?): Boolean {
        if (durationMs < 45_000L) return true
        val lower = filePath?.lowercase().orEmpty()
        return lower.contains("/ringtones/") ||
            lower.contains("/alarms/") ||
            lower.contains("/notifications/") ||
            lower.contains("/voice messages/") ||
            lower.contains("/whatsapp audio/")
    }

    fun normalizeAlbumName(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isEmpty() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals("unknown", ignoreCase = true) ||
            trimmed.equals("unknown album", ignoreCase = true)
        ) {
            "Unknown Album"
        } else {
            trimmed
        }
    }

    fun normalizeArtistName(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isEmpty() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals("unknown", ignoreCase = true) ||
            trimmed.equals("unknown artist", ignoreCase = true)
        ) {
            "Unknown Artist"
        } else {
            trimmed
        }
    }

    fun normalizeFolderName(filePath: String?): String {
        val path = filePath?.trim().orEmpty()
        if (path.isEmpty() || path == "ONLINE" || path == "ONLINE_LYTRIX" || path == "ONLINE_PODCAST" || path == "OFFLINE") {
            return "Unknown Folder"
        }
        val parent = java.io.File(path).parentFile?.name?.trim().orEmpty()
        return when {
            parent.isEmpty() -> "Unknown Folder"
            parent == "0" -> "Internal storage"
            else -> parent
        }
    }

    /**
     * Summarizes total duration of a song collection cleanly (e.g. "48 min", "1 hr 22 min", "3 min").
     */
    fun formatTotalDuration(totalDurationMs: Long): String {
        val totalMinutes = (totalDurationMs / 60_000L).coerceAtLeast(0L)
        if (totalMinutes <= 0L) {
            val secs = (totalDurationMs / 1000L).coerceAtLeast(0L)
            return if (secs > 0L) "$secs sec" else ""
        }
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L && mins > 0L -> "$hours hr $mins min"
            hours > 0L -> "$hours hr"
            else -> "$mins min"
        }
    }

    /**
     * Resolves a human-friendly artist subtitle for an album's tracks.
     */
    fun resolveAlbumArtistSummary(artists: List<String>): String {
        val distinct = artists
            .map { normalizeArtistName(it) }
            .filter { it != "Unknown Artist" }
            .distinctBy { it.lowercase() }
        return when {
            distinct.isEmpty() -> "Unknown Artist"
            distinct.size == 1 -> distinct.first()
            distinct.size == 2 -> "${distinct[0]}, ${distinct[1]}"
            else -> "Various Artists"
        }
    }
}

/**
 * Persists renamed titles keyed by media ID alongside the renamed file's `DISPLAY_NAME`.
 *
 * On Android 11+, MediaStore renames the file (`DISPLAY_NAME`) on disk, but MediaProvider frequently
 * re-reads embedded ID3 tags on the next scan and reverts `Audio.Media.TITLE` to the old tag.
 * Storing `(title, expectedDisplayName)` keeps the app UI in sync with the renamed file on disk,
 * while automatically clearing the override if the file is later renamed externally in another app.
 */
object CustomMediaTitleStore {
    private const val PREFS_NAME = "custom_local_titles"
    private const val DELIMITER = "|||"

    fun save(context: Context, mediaId: Long, title: String, expectedDisplayName: String?) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val expected = expectedDisplayName?.trim().orEmpty()
        val encoded = if (expected.isNotEmpty()) "$cleanTitle$DELIMITER$expected" else cleanTitle
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(mediaId.toString(), encoded)
            .apply()
    }

    fun resolveTitle(context: Context, mediaId: Long, currentDisplayName: String?): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(mediaId.toString(), null) ?: return null
        val idx = raw.indexOf(DELIMITER)
        if (idx < 0) {
            return raw.takeIf { it.isNotBlank() }
        }
        val savedTitle = raw.substring(0, idx).trim()
        val expectedDisplayName = raw.substring(idx + DELIMITER.length).trim()
        val actualDisplay = currentDisplayName?.trim().orEmpty()
        if (expectedDisplayName.isNotEmpty() && actualDisplay.isNotEmpty() &&
            !expectedDisplayName.equals(actualDisplay, ignoreCase = true)
        ) {
            // File was renamed externally outside Lytrix — drop stale override
            prefs.edit().remove(mediaId.toString()).apply()
            return null
        }
        return savedTitle.takeIf { it.isNotBlank() }
    }

    fun remove(context: Context, mediaId: Long) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(mediaId.toString())
            .apply()
    }
}
