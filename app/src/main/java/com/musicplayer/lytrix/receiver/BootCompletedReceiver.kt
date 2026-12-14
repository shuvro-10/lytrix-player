package com.musicplayer.lytrix.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.musicplayer.lytrix.alarm.MusicAlarmScheduler
import com.musicplayer.lytrix.backup.ScheduledBackupManager
import com.musicplayer.lytrix.sync.NewReleaseChecker

/**
 * Reschedules alarms, auto-backups, and release checks after device reboot.
 * Internal action triggers remain on non-exported receivers.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        MusicAlarmScheduler.rescheduleAll(context)
        ScheduledBackupManager.rescheduleIfEnabled(context)
        if (NewReleaseChecker.isEnabled(context)) {
            NewReleaseChecker.schedulePeriodicChecks(context)
        }
    }
}
