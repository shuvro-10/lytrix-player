package com.musicplayer.lytrix.model

data class Video(
    val id: Long,
    val title: String,
    val durationText: String,
    val sizeText: String,
    val path: String,
    val uriString: String,
    val dateModified: Long,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val folderPath: String = "",
    val folderName: String = "Videos",
    val mimeType: String = "",
    val dateAdded: Long = 0L,
) {
    /** Compact quality badge derived from video pixel dimensions (e.g. "4K", "1080p", "720p"). */
    val resolutionBadge: String?
        get() {
            val shortEdge = minOf(width, height)
            val longEdge = maxOf(width, height)
            return when {
                shortEdge <= 0 || longEdge <= 0 -> null
                longEdge >= 3800 || shortEdge >= 2100 -> "4K"
                longEdge >= 2500 || shortEdge >= 1400 -> "2K"
                longEdge >= 1900 || shortEdge >= 1050 -> "1080p"
                longEdge >= 1200 || shortEdge >= 700 -> "720p"
                shortEdge >= 460 -> "480p"
                else -> "${shortEdge}p"
            }
        }

    /** Short uppercase file container label (e.g. "MP4", "MKV"). */
    val extensionBadge: String?
        get() {
            val fromPath = path.substringAfterLast('.', "").trim()
            if (fromPath.isNotEmpty() && fromPath.length <= 5 && !fromPath.contains('/')) {
                return fromPath.uppercase()
            }
            val fromMime = mimeType.substringAfterLast('/', "").trim()
            return fromMime.takeIf { it.isNotEmpty() && it.length <= 6 }?.uppercase()
        }
}
