/*
 * Lytrix Player (2026)
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

package com.musicplayer.lytrix.innertube.models

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ThumbnailRenderer(
    @JsonNames("croppedSquareThumbnailRenderer")
    val musicThumbnailRenderer: MusicThumbnailRenderer? = null,
    val musicAnimatedThumbnailRenderer: MusicAnimatedThumbnailRenderer? = null,
    val croppedSquareThumbnailRenderer: MusicThumbnailRenderer? = null,
) {
    fun getThumbnailUrl(): String? =
        musicThumbnailRenderer?.getThumbnailUrl()
            ?: musicAnimatedThumbnailRenderer?.backupRenderer?.getThumbnailUrl()
            ?: croppedSquareThumbnailRenderer?.getThumbnailUrl()

    @Serializable
    data class MusicThumbnailRenderer(
        val thumbnail: Thumbnails,
        val thumbnailCrop: String? = null,
        val thumbnailScale: String? = null,
    ) {
        fun getBestThumbnail(): Thumbnail? {
            val thumbnails = thumbnail.thumbnails
            return thumbnails
                .filter { candidate ->
                    candidate.normalizedUrl.isNotBlank() &&
                            (candidate.width ?: 0) > 0 &&
                            (candidate.height ?: 0) > 0
                }.maxByOrNull { candidate ->
                    val width = candidate.width ?: 0
                    val height = candidate.height ?: 0
                    width.toLong() * height.toLong()
                } ?: thumbnails.lastOrNull { it.normalizedUrl.isNotBlank() }
        }

        fun getThumbnailUrl(): String? {
            val best = getBestThumbnail()
            val raw = best?.normalizedUrl ?: thumbnail.thumbnails.lastOrNull()?.normalizedUrl ?: return null
            val url = if (raw.startsWith("//")) "https:$raw" else raw
            return when {
                // On i.ytimg.com/vi/... even ?sqp= thumbnails can safely step up from tiny variants to hq720.jpg
                url.contains("ytimg.com") && url.contains("/vi/") -> {
                    url.substringBefore("?")
                        .replace("/default.jpg", "/hq720.jpg")
                        .replace("/mqdefault.jpg", "/hq720.jpg")
                        .replace("/hqdefault.jpg", "/hq720.jpg")
                        .replace("/sddefault.jpg", "/maxresdefault.jpg")
                }
                // Do not corrupt signed query parameters on googleusercontent / ggpht artworks
                url.contains("?sqp=") || url.contains("&rs=") -> url
                url.contains("googleusercontent.com") || url.contains("ggpht.com") -> {
                    url
                        .replace(Regex("=w\\d+-h\\d+"), "=w1080-h1080")
                        .replace(Regex("=s\\d+(?=-|\\?|$)"), "=s1080")
                }
                else -> url
            }
        }
    }

    @Serializable
    data class MusicAnimatedThumbnailRenderer(
        val animatedThumbnail: Thumbnails,
        val backupRenderer: MusicThumbnailRenderer,
    )
}