package com.musicplayer.lytrix.ui.crash

import android.app.Activity
import android.os.Bundle
import com.musicplayer.lytrix.crash.CrashHandler

/**
 * Isolated `:crash` entry activity invoked by Android app launcher shortcuts (`Crash logs`)
 * so opening diagnostics never initializes the main player process.
 */
class CrashLogsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashHandler.openLogs(this)
        finish()
    }
}
