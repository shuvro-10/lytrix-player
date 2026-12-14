package com.musicplayer.lytrix.appicon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.musicplayer.lytrix.R

data class AppIconOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val aliasClassName: String,
    val previewBg: Color,
    val previewFg: Color,
    @DrawableRes val previewDrawableRes: Int,
    val launcherIconRes: Int,
    val isDefault: Boolean = false
)

/**
 * Dynamic launcher & widget icon switcher backed by `<activity-alias>` components
 * in `AndroidManifest.xml`.
 */
object AppIconManager {
    private const val PREF_NAME = "app_preferences"
    private const val KEY_SELECTED_ICON_ID = "selected_app_icon_id"
    private val LEGACY_ALIAS_NAMES = listOf(
        "com.musicplayer.lytrix.launcher.NeonIconAlias",
        "com.musicplayer.lytrix.launcher.MonoIconAlias",
        "com.musicplayer.lytrix.launcher.VinylIconAlias",
        "com.musicplayer.lytrix.launcher.SakuraIconAlias",
        "com.musicplayer.lytrix.launcher.WinterIconAlias",
    )

    val options: List<AppIconOption> = listOf(
        AppIconOption(
            id = "winter",
            title = "Winter Edition",
            subtitle = "Frosty snow season default",
            aliasClassName = "com.musicplayer.lytrix.launcher.DefaultIconAlias",
            previewBg = Color(0xFF071A43),
            previewFg = Color(0xFF60A5FA),
            previewDrawableRes = R.drawable.ic_icon_winter_preview,
            launcherIconRes = R.mipmap.ic_launcher_winter,
            isDefault = true
        ),
        AppIconOption(
            id = "default",
            title = "Lytrix Classic",
            subtitle = "Original signature logo",
            aliasClassName = "com.musicplayer.lytrix.launcher.ClassicIconAlias",
            previewBg = Color(0xFF141824),
            previewFg = Color(0xFF3DDC84),
            previewDrawableRes = R.drawable.ic_icon_classic_preview,
            launcherIconRes = R.mipmap.ic_launcher
        ),
        AppIconOption(
            id = "christmas",
            title = "Christmas Edition",
            subtitle = "Festive holiday celebration",
            aliasClassName = "com.musicplayer.lytrix.launcher.ChristmasIconAlias",
            previewBg = Color(0xFF0A0F28),
            previewFg = Color(0xFFF87171),
            previewDrawableRes = R.drawable.ic_icon_christmas_preview,
            launcherIconRes = R.mipmap.ic_launcher_christmas
        )
    )

    @Synchronized
    fun ensureValidLauncherAlias(context: Context) {
        val pm = context.packageManager
        val pkg = context.packageName
        disableLegacyAliases(pm, pkg)
        val activeOptions = options.filter { opt ->
            val state = pm.getComponentEnabledSetting(ComponentName(pkg, opt.aliasClassName))
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && opt.isDefault)
        }
        // Recover if zero aliases are active (e.g. removed alias) or >1 are active after update.
        if (activeOptions.size != 1) {
            val storedId = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SELECTED_ICON_ID, null)
            val target = options.firstOrNull { it.id == storedId }
                ?: activeOptions.firstOrNull { !it.isDefault }
                ?: options.first { it.isDefault }
            applyIcon(context, target.id)
        }
    }

    private fun disableLegacyAliases(pm: PackageManager, pkg: String) {
        LEGACY_ALIAS_NAMES.forEach { aliasClassName ->
            runCatching {
                val component = ComponentName(pkg, aliasClassName)
                if (pm.getComponentEnabledSetting(component) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
    }

    fun getCurrentIcon(context: Context): AppIconOption {
        val pm = context.packageManager
        options.firstOrNull { opt ->
            val state = pm.getComponentEnabledSetting(ComponentName(context.packageName, opt.aliasClassName))
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && opt.isDefault)
        }?.let { return it }

        val storedId = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED_ICON_ID, "winter")
        return options.firstOrNull { it.id == storedId } ?: options.first { it.isDefault }
    }

    @Synchronized
    fun applyIcon(context: Context, iconId: String): Boolean {
        val target = options.firstOrNull { it.id == iconId } ?: return false
        val pm = context.packageManager
        val pkg = context.packageName
        disableLegacyAliases(pm, pkg)

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.setComponentEnabledSettings(
                    options.map { option ->
                        PackageManager.ComponentEnabledSetting(
                            ComponentName(pkg, option.aliasClassName),
                            if (option.id == target.id) {
                                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                            } else {
                                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                            },
                            PackageManager.DONT_KILL_APP
                        )
                    }
                )
            } else {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, target.aliasClassName),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
                options.filter { it.id != target.id }.forEach { other ->
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, other.aliasClassName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SELECTED_ICON_ID, target.id)
                .apply()
            true
        }.getOrDefault(false)
    }
}
