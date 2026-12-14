package com.musicplayer.lytrix.utils

import android.net.Uri
import coil.intercept.Interceptor
import coil.request.ImageResult
import coil.request.SuccessResult
import coil.size.Dimension

/**
 * Metrolist-inspired Coil display interceptor.
 *
 * Keeps model/download URLs untouched at high resolution for downloads and Save-to-device,
 * while rewriting remote UI display image requests to the closest pixel bucket needed by the
 * Compose container (256 / 544 / 1080). If any resized URL fails (e.g. strict signed ?sqp=
 * podcast URLs), it automatically retries with the original untouched URL so artwork never blanks.
 */
class ArtworkSizingInterceptor : Interceptor {
    private val googleArtworkSizeSuffix =
        Regex("=(?:s(\\d+)|w(\\d+)(?:-[^-?#=]+)*-h\\d+)([^?#]*)")
    private val youtubeVideoArtworkPath =
        Regex("(/vi(?:_webp)?/[^/?#]+/)(mqdefault|hqdefault|sddefault|hq720|maxresdefault)(\\.(?:jpg|webp))(?=[?#]|$)")

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val originalUrl = (request.data as? String)
            ?: (request.data as? Uri)?.toString()
            ?: return chain.proceed(request)

        if (!originalUrl.startsWith("https://") && !originalUrl.startsWith("http://")) {
            return chain.proceed(request)
        }

        val widthPx = (chain.size.width as? Dimension.Pixels)?.px ?: 0
        val heightPx = (chain.size.height as? Dimension.Pixels)?.px ?: 0
        val targetPx = maxOf(widthPx, heightPx)
        if (targetPx <= 0) {
            return chain.proceed(request)
        }

        val sizedUrl = bucketedArtworkUrl(originalUrl, targetPx)
        if (sizedUrl == originalUrl) {
            return chain.proceed(request)
        }

        val sizedRequest = request.newBuilder()
            .data(sizedUrl)
            .memoryCacheKey(sizedUrl)
            .diskCacheKey(sizedUrl)
            .build()

        val result = chain.proceed(sizedRequest)
        if (result is SuccessResult) {
            return result
        }

        // Safety fallback: if a signed CDN URL (e.g. strict ?sqp= podcast thumb) rejects resizing,
        // transparently retry the original URL rather than breaking artwork.
        return chain.proceed(request)
    }

    internal fun bucketedArtworkUrl(url: String, resolvedSizePx: Int): String {
        val bucketPx = when {
            resolvedSizePx <= 256 -> 256
            resolvedSizePx <= 544 -> 544
            else -> 1080
        }

        val host = url
            .substringAfter("://", missingDelimiterValue = "")
            .substringBefore('/')
            .substringBefore(':')
            .lowercase()

        val isGoogleHost = host.endsWith(".googleusercontent.com") || host.endsWith(".ggpht.com")
        val isYouTubeHost = host == "i.ytimg.com" || host.endsWith(".ytimg.com")

        if (isYouTubeHost) {
            val sourcePath = url.substringBefore('#').substringBefore('?')
            val videoMatch = youtubeVideoArtworkPath.find(sourcePath) ?: return url
            val variant = videoMatch.groupValues[2]
            val targetVariant = when {
                bucketPx <= 256 -> "mqdefault"
                bucketPx <= 544 -> "hq720"
                else -> variant
            }
            if (targetVariant == variant) return url
            return sourcePath.replaceRange(
                videoMatch.range,
                "${videoMatch.groupValues[1]}$targetVariant${videoMatch.groupValues[3]}",
            )
        }

        if (!isGoogleHost) return url
        // Keep explicitly signed "&rs=" URLs intact unless they already use Google's size suffix
        if (url.contains("&rs=") && !googleArtworkSizeSuffix.containsMatchIn(url)) return url

        if (googleArtworkSizeSuffix.containsMatchIn(url)) {
            val match = googleArtworkSizeSuffix.find(url) ?: return url
            val suffix = match.groupValues[3].substringBefore("?").substringBefore("#")
            val currentSize = match.groupValues[1].ifEmpty { match.groupValues[2] }.toIntOrNull() ?: 0
            // Avoid upscaling/downscaling unnecessarily if bucket already matches or is higher-res requested cleanly
            if (currentSize == bucketPx && !url.contains("?sqp=")) return url
            // Metrolist guard: Google's standalone "-s" square-crop flag returns HTTP 400 alongside "=sNNN".
            val sizeToken = if ("s" in suffix.split('-')) "w$bucketPx-h$bucketPx" else "s$bucketPx"
            val beforeMatch = url.substring(0, match.range.first)
            return "$beforeMatch=$sizeToken$suffix"
        }

        val suffixIndex = url.indexOfAny(charArrayOf('?', '#')).takeIf { it >= 0 } ?: url.length
        return url.substring(0, suffixIndex) + "=s$bucketPx" + url.substring(suffixIndex)
    }
}
