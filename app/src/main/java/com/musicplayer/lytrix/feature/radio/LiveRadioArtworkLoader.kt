package com.musicplayer.lytrix.feature.radio

import android.content.Context
import coil.ImageLoader
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

internal object LiveRadioArtworkLoader {
    @Volatile
    private var instance: ImageLoader? = null

    val client: OkHttpClient by lazy {
        RadioHttpClients.apiClient.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .dns(RadioUrlPolicy.publicDns)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(RadioRedirectInterceptor())
            .addNetworkInterceptor { chain ->
                if (!RadioUrlPolicy.isAllowed(chain.request().url.toString())) {
                    throw IOException("Blocked unsafe live radio artwork URL")
                }
                chain.proceed(chain.request())
            }
            .build()
    }

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }
    }

    private fun build(context: Context): ImageLoader {
        return ImageLoader.Builder(context)
            .okHttpClient(client)
            .crossfade(true)
            .build()
    }
}
