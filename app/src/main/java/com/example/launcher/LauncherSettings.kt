package com.example.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color

data class LauncherPalette(
    val id: String,
    val name: String,
    val background: Int,
    val surface: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accent: Int,
    val compactMinimal: Boolean = false,
)

object LauncherSettings {
    private const val PREFS = "launcher_settings"
    private const val KEY_PALETTE = "palette"
    private const val KEY_ICON = "icon"
    private const val KEY_24_HOUR = "24_hour"
    private const val KEY_WALLPAPER = "wallpaper"
    private const val KEY_CUSTOM_WALLPAPER = "custom_wallpaper"

    val palettes = listOf(
        LauncherPalette("midnight", "Midnight", Color.rgb(16, 17, 16), Color.rgb(32, 34, 31), Color.rgb(245, 245, 242), Color.rgb(146, 149, 143), Color.rgb(212, 184, 120)),
        LauncherPalette("ocean", "Deep Ocean", Color.rgb(7, 25, 28), Color.rgb(15, 42, 48), Color.rgb(235, 244, 243), Color.rgb(141, 165, 167), Color.rgb(79, 195, 194)),
        LauncherPalette("ember", "Ember", Color.rgb(27, 19, 14), Color.rgb(48, 33, 24), Color.rgb(255, 244, 233), Color.rgb(184, 163, 149), Color.rgb(243, 167, 91)),
        LauncherPalette("paper", "Soft Paper", Color.rgb(243, 241, 234), Color.rgb(228, 225, 216), Color.rgb(36, 36, 31), Color.rgb(115, 115, 106), Color.rgb(122, 92, 46)),
        LauncherPalette("noir", "Noir Minimal", Color.rgb(4, 4, 4), Color.rgb(20, 20, 20), Color.rgb(245, 245, 245), Color.rgb(184, 184, 184), Color.rgb(245, 245, 245), compactMinimal = true),
        LauncherPalette("graphite", "Graphite", Color.rgb(13, 15, 18), Color.rgb(27, 30, 35), Color.rgb(238, 240, 244), Color.rgb(151, 158, 168), Color.rgb(159, 176, 199)),
        LauncherPalette("violet", "Violet Dusk", Color.rgb(18, 14, 31), Color.rgb(34, 27, 54), Color.rgb(244, 240, 255), Color.rgb(177, 166, 204), Color.rgb(190, 160, 255)),
        LauncherPalette("forest", "Deep Forest", Color.rgb(10, 22, 19), Color.rgb(22, 39, 34), Color.rgb(237, 245, 239), Color.rgb(157, 179, 165), Color.rgb(130, 205, 164)),
        LauncherPalette("nebula", "Nebula Night", Color.rgb(7, 9, 24), Color.rgb(17, 22, 43), Color.rgb(240, 242, 255), Color.rgb(143, 155, 190), Color.rgb(138, 157, 255)),
        LauncherPalette("inkgold", "Ink & Gold", Color.rgb(13, 12, 14), Color.rgb(28, 25, 27), Color.rgb(246, 241, 232), Color.rgb(166, 158, 149), Color.rgb(222, 184, 105)),
    )

    val iconStyles = listOf(
        "gold" to "Gold Wave",
        "ocean" to "Ocean Wave",
        "ember" to "Ember Wave",
    )

    private val iconAliases = mapOf(
        "gold" to "com.example.launcher.LauncherIconGold",
        "ocean" to "com.example.launcher.LauncherIconOcean",
        "ember" to "com.example.launcher.LauncherIconEmber",
    )

    fun palette(context: Context): LauncherPalette {
        val id = preferences(context).getString(KEY_PALETTE, "midnight")
        return palettes.firstOrNull { it.id == id } ?: palettes.first()
    }

    fun setPalette(context: Context, id: String) {
        preferences(context).edit().putString(KEY_PALETTE, id).apply()
    }

    fun iconStyle(context: Context): String =
        preferences(context).getString(KEY_ICON, "gold") ?: "gold"

    fun setIconStyle(context: Context, id: String) {
        preferences(context).edit().putString(KEY_ICON, id).apply()
        val packageManager = context.packageManager
        iconAliases.forEach { (style, className) ->
            packageManager.setComponentEnabledSetting(
                ComponentName(context.packageName, className),
                if (style == id) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    fun wallpaper(context: Context): String =
        preferences(context).getString(KEY_WALLPAPER, "none") ?: "none"

    fun setWallpaper(context: Context, id: String) {
        preferences(context).edit().putString(KEY_WALLPAPER, id).apply()
    }

    fun customWallpaperUri(context: Context): String? =
        preferences(context).getString(KEY_CUSTOM_WALLPAPER, null)

    fun setCustomWallpaper(context: Context, uri: String) {
        preferences(context).edit()
            .putString(KEY_WALLPAPER, "custom")
            .putString(KEY_CUSTOM_WALLPAPER, uri)
            .apply()
    }

    fun uses24HourClock(context: Context): Boolean =
        preferences(context).getBoolean(KEY_24_HOUR, false)

    fun setUses24HourClock(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_24_HOUR, enabled).apply()
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
