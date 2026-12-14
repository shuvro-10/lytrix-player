package com.musicplayer.lytrix.constants

import com.musicplayer.lytrix.BuildConfig

object LytrixSecurityConstants {
    const val SAAVN_SECRET_HEADER = "X-Lytrix-Auth"
    val SAAVN_SECRET_TOKEN: String
        get() = BuildConfig.SAAVN_SECRET_TOKEN

    const val SYNC_SECRET_HEADER = "X-Lytrix-Sync-Auth"
    val SYNC_SECRET_TOKEN: String
        get() = BuildConfig.SYNC_SECRET_TOKEN
}
