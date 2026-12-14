package com.musicplayer.lytrix.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat

enum class OnboardingPage {
    WELCOME,
    MEDIA_ACCESS,
    NOTIFICATIONS,
    QUICK_SETUP,
    FINISH,
}

enum class OnboardingDestination {
    HOME,
    BACKUP_RESTORE,
}

data class OnboardingPageContent(
    val page: OnboardingPage,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val step: Int,
    val stepCount: Int,
    val primaryLabel: String,
    val secondaryLabel: String?,
    val isWorking: Boolean,
    val error: String?,
    val backLabel: String,
    val onPrimary: () -> Unit,
    val onSecondary: (() -> Unit)?,
    val onBack: (() -> Unit)?,
)

object OnboardingPreferences {
    private const val PREF_NAME = "lytrix_onboarding"
    private const val KEY_COMPLETE = "completed_v1"

    fun isCompleted(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMPLETE, false)

    fun markCompleted(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETE, true)
            .commit()
    }

    fun reset(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETE, false)
            .commit()
    }

    fun mediaPermissionsForSdk(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> =
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_IMAGES,
            )
        } else {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            )
        }

    fun startupPermissionsForSdk(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> =
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            mediaPermissionsForSdk(sdkInt) + Manifest.permission.POST_NOTIFICATIONS
        } else {
            mediaPermissionsForSdk(sdkInt)
        }

    fun hasAllMediaPermissions(context: Context, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        mediaPermissionsForSdk(sdkInt).all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }

    fun hasAnyMediaPermission(context: Context, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        mediaPermissionsForSdk(sdkInt).any { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }

    fun hasNotificationPermission(context: Context, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
}
