package com.musicplayer.lytrix.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.TypedValue
import androidx.annotation.OptIn
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.SizeLimitedBitmapLoader
import coil.imageLoader
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val NOTIFICATION_ARTWORK_MAX_PX = 1080
private const val LEGACY_METADATA_BITMAP_MAX_DP = 320f

/**
 * Media3 [BitmapLoader] backed by the app's shared Coil [coil.ImageLoader] so online
 * (YouTube/JioSaavn/Podcast), offline audio, and SnapTube/VidMate video cover art are served
 * cleanly from memory/disk cache with 404 thumbnail fallback and Android 8–12 size limits.
 */
@OptIn(UnstableApi::class)
class CoilBitmapLoader(
    context: Context,
    private val scope: CoroutineScope,
) : BitmapLoader {
    private val applicationContext = context.applicationContext
    private val maxDimensionPx = resolveMaximumArtworkDimensionPx(applicationContext)

    override fun supportsMimeType(mimeType: String): Boolean = mimeType.startsWith("image/")

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        launchFuture(scope, Dispatchers.Default) {
            require(data.isNotEmpty()) { "Empty image data" }
            val decoded = checkNotNull(decodeSampledBitmap(data, maxDimensionPx)) {
                "Could not decode artwork bytes"
            }
            ensureActive()
            val scaled = decoded.scaleToMaxDimension(maxDimensionPx)
            val owned = scaled.toOwnedMediaSessionBitmap()
            if (scaled !== decoded) scaled.recycle()
            if (owned !== decoded && !decoded.isRecycled) decoded.recycle()
            owned
        }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        launchFuture(scope, Dispatchers.IO) {
            val request = ImageRequest.Builder(applicationContext)
                .data(uri)
                .allowHardware(false)
                .size(maxDimensionPx, maxDimensionPx)
                .build()

            val result = applicationContext.imageLoader.execute(request)
            var resolvedResult = if (result is ErrorResult && uri.scheme?.startsWith("http", ignoreCase = true) == true) {
                com.musicplayer.lytrix.feature.radio.LiveRadioArtworkLoader
                    .get(applicationContext)
                    .execute(request)
            } else {
                result
            }
            if (resolvedResult is ErrorResult) {
                val uriText = uri.toString()
                val ytFallback = when {
                    uriText.contains("i.ytimg.com/vi/") || uriText.contains("img.youtube.com/vi/") -> {
                        uriText
                            .replace("maxresdefault.jpg", "hqdefault.jpg")
                            .replace("sddefault.jpg", "hqdefault.jpg")
                            .replace("hq720.jpg", "hqdefault.jpg")
                            .takeIf { it != uriText }
                    }
                    uriText.startsWith("http://", ignoreCase = true) ->
                        "https://" + uriText.removePrefix("http://")
                    else -> null
                }
                if (ytFallback != null) {
                    val fallbackRequest = ImageRequest.Builder(applicationContext)
                        .data(ytFallback)
                        .allowHardware(false)
                        .size(maxDimensionPx, maxDimensionPx)
                        .build()
                    val retryResult = applicationContext.imageLoader.execute(fallbackRequest)
                    if (retryResult is SuccessResult) {
                        resolvedResult = retryResult
                    }
                }
            }

            when (resolvedResult) {
                is SuccessResult -> withContext(Dispatchers.Default) {
                    ensureActive()
                    val raw = resolvedResult.drawable.toBitmap()
                    val scaled = raw.scaleToMaxDimension(maxDimensionPx)
                    val owned = scaled.toOwnedMediaSessionBitmap()
                    if (scaled !== raw) scaled.recycle()
                    owned
                }
                is ErrorResult -> throw resolvedResult.throwable
            }
        }

    companion object {
        fun createSessionBitmapLoader(
            context: Context,
            scope: CoroutineScope,
        ): BitmapLoader {
            val appCtx = context.applicationContext
            val limit = resolveMaximumArtworkDimensionPx(appCtx)
            val coilLoader = CoilBitmapLoader(appCtx, scope)
            return SizeLimitedBitmapLoader(coilLoader, limit, false)
        }
    }
}

private fun <T> launchFuture(
    scope: CoroutineScope,
    dispatcher: CoroutineDispatcher,
    block: suspend CoroutineScope.() -> T,
): ListenableFuture<T> {
    val future = SettableFuture.create<T>()
    val job = scope.launch(dispatcher) {
        try {
            future.set(block())
        } catch (c: CancellationException) {
            future.cancel(false)
            throw c
        } catch (t: Throwable) {
            future.setException(t)
        }
    }
    future.addListener({
        if (future.isCancelled) {
            job.cancel()
        }
    }, MoreExecutors.directExecutor())
    return future
}

private fun decodeSampledBitmap(data: ByteArray, maximumDimensionPx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    val largest = maxOf(bounds.outWidth, bounds.outHeight)
    while (largest / sampleSize / 2 >= maximumDimensionPx) {
        sampleSize *= 2
    }

    return BitmapFactory.decodeByteArray(
        data,
        0,
        data.size,
        BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        },
    )
}

private fun Bitmap.scaleToMaxDimension(maximumDimensionPx: Int): Bitmap {
    check(!isRecycled) { "Artwork bitmap has been recycled" }
    check(width > 0 && height > 0) { "Invalid artwork dimensions" }
    if (width <= maximumDimensionPx && height <= maximumDimensionPx) return this

    val scale = minOf(
        maximumDimensionPx.toFloat() / width.toFloat(),
        maximumDimensionPx.toFloat() / height.toFloat(),
    )
    val targetW = (width * scale).roundToInt().coerceIn(1, maximumDimensionPx)
    val targetH = (height * scale).roundToInt().coerceIn(1, maximumDimensionPx)
    return Bitmap.createScaledBitmap(this, targetW, targetH, true)
}

private fun Bitmap.toOwnedMediaSessionBitmap(): Bitmap {
    check(!isRecycled) { "Artwork bitmap has been recycled" }
    return checkNotNull(copy(Bitmap.Config.ARGB_8888, false)) {
        "Could not copy artwork bitmap"
    }
}

@SuppressLint("DiscouragedApi")
internal fun resolveMaximumArtworkDimensionPx(context: Context): Int {
    val resources = context.resources
    val legacyPx = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        LEGACY_METADATA_BITMAP_MAX_DP,
        resources.displayMetrics,
    ).roundToInt().coerceAtLeast(1)

    val dimenId = resources.getIdentifier("config_mediaMetadataBitmapMaxSize", "dimen", "android")
    val frameworkLimitPx: Int = if (dimenId != 0) {
        resources.getDimensionPixelSize(dimenId).takeIf { it > 0 } ?: legacyPx
    } else {
        legacyPx
    }

    val pixelId = resources.getIdentifier("config_maxBitmapSizePx", "integer", "android")
    val romPixelLimit: Int = if (pixelId != 0) {
        resources.getInteger(pixelId).takeIf { it > 0 } ?: frameworkLimitPx
    } else {
        frameworkLimitPx
    }

    return minOf(NOTIFICATION_ARTWORK_MAX_PX, frameworkLimitPx, romPixelLimit).coerceAtLeast(1)
}
