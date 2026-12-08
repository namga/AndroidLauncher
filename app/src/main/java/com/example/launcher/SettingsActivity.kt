package com.example.launcher

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var homeButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        applyPalette()

        homeButton = findViewById(R.id.setDefaultHome)
        homeButton.setOnClickListener { requestDefaultHome() }
        findViewById<Button>(R.id.chooseHomeApp).setOnClickListener { openHomeAppSettings() }
        findViewById<TextView>(R.id.homeSelectionHelp).setText(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                R.string.home_selection_help_role
            } else {
                R.string.home_selection_help_legacy
            }
        )

        val paletteGroup = findViewById<RadioGroup>(R.id.paletteGroup)
        LauncherSettings.palettes.forEach { palette ->
            val option = RadioButton(this).apply {
                id = View.generateViewId()
                text = palette.name
                textSize = 16f
                setTextColor(LauncherSettings.palette(this@SettingsActivity).primaryText)
                buttonTintList = android.content.res.ColorStateList.valueOf(palette.accent)
                setPadding(8, 16, 8, 16)
                tag = palette.id
            }
            paletteGroup.addView(option)
            if (LauncherSettings.palette(this).id == palette.id) paletteGroup.check(option.id)
        }
        paletteGroup.setOnCheckedChangeListener { group, checkedId ->
            val selected = group.findViewById<RadioButton>(checkedId) ?: return@setOnCheckedChangeListener
            LauncherSettings.setPalette(this, selected.tag as String)
            applyPalette()
            group.radioButtons().forEach { it.setTextColor(LauncherSettings.palette(this).primaryText) }
        }

        val wallpaperGroup = findViewById<RadioGroup>(R.id.wallpaperGroup)
        val wallpapers = listOf(
            "none" to getString(R.string.wallpaper_none),
            "sunset" to getString(R.string.wallpaper_sunset),
            "coast" to getString(R.string.wallpaper_coast),
            "aurora" to getString(R.string.wallpaper_aurora),
            "violet" to getString(R.string.wallpaper_violet),
            "forest" to getString(R.string.wallpaper_forest),
            "lunar" to getString(R.string.wallpaper_lunar),
            "fog" to getString(R.string.wallpaper_fog),
            "starfall" to getString(R.string.wallpaper_starfall),
            "moonwave" to getString(R.string.wallpaper_moonwave),
            "moonsea" to getString(R.string.wallpaper_moonsea),
            "blueforest" to getString(R.string.wallpaper_blueforest),
        )
        wallpapers.forEach { (id, label) ->
            val option = RadioButton(this).apply {
                this.id = View.generateViewId()
                text = label
                textSize = 16f
                setTextColor(LauncherSettings.palette(this@SettingsActivity).primaryText)
                buttonTintList = android.content.res.ColorStateList.valueOf(LauncherSettings.palette(this@SettingsActivity).accent)
                setPadding(8, 14, 8, 14)
                tag = id
            }
            wallpaperGroup.addView(option)
            if (LauncherSettings.wallpaper(this) == id) wallpaperGroup.check(option.id)
        }
        wallpaperGroup.setOnCheckedChangeListener { group, checkedId ->
            val selected = group.findViewById<RadioButton>(checkedId) ?: return@setOnCheckedChangeListener
            LauncherSettings.setWallpaper(this, selected.tag as String)
        }

        findViewById<Button>(R.id.chooseWallpaper).setOnClickListener { chooseWallpaper() }

        val iconGroup = findViewById<RadioGroup>(R.id.iconGroup)
        LauncherSettings.iconStyles.forEach { (id, label) ->
            val option = RadioButton(this).apply {
                this.id = View.generateViewId()
                text = label
                textSize = 16f
                setTextColor(LauncherSettings.palette(this@SettingsActivity).primaryText)
                buttonTintList = android.content.res.ColorStateList.valueOf(LauncherSettings.palette(this@SettingsActivity).accent)
                setPadding(8, 16, 8, 16)
                tag = id
            }
            iconGroup.addView(option)
            if (LauncherSettings.iconStyle(this) == id) iconGroup.check(option.id)
        }
        iconGroup.setOnCheckedChangeListener { group, checkedId ->
            val selected = group.findViewById<RadioButton>(checkedId) ?: return@setOnCheckedChangeListener
            LauncherSettings.setIconStyle(this, selected.tag as String)
            Toast.makeText(this, R.string.icon_updated, Toast.LENGTH_SHORT).show()
        }

        findViewById<Switch>(R.id.clockFormatSwitch).apply {
            isChecked = LauncherSettings.uses24HourClock(this@SettingsActivity)
            setOnCheckedChangeListener { _, checked ->
                LauncherSettings.setUses24HourClock(this@SettingsActivity, checked)
            }
        }
        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        updateHomeButton()
    }

    private fun applyPalette() {
        val palette = LauncherSettings.palette(this)
        window.statusBarColor = palette.background
        window.navigationBarColor = palette.background
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                if (isLight(palette.background)) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else 0
        }
        findViewById<View>(R.id.settingsRoot).setBackgroundColor(palette.background)
        findViewById<TextView>(R.id.settingsTitle).setTextColor(palette.primaryText)
        findViewById<TextView>(R.id.settingsDescription).setTextColor(palette.secondaryText)
        findViewById<TextView>(R.id.appearanceTitle).setTextColor(palette.primaryText)
        findViewById<TextView>(R.id.tipsTitle).setTextColor(palette.primaryText)
        findViewById<TextView>(R.id.tipsDescription).setTextColor(palette.secondaryText)
        findViewById<TextView>(R.id.wallpaperTitle).setTextColor(palette.primaryText)
        findViewById<TextView>(R.id.wallpaperDescription).setTextColor(palette.secondaryText)
        findViewById<TextView>(R.id.iconTitle).setTextColor(palette.primaryText)
        findViewById<TextView>(R.id.iconDescription).setTextColor(palette.secondaryText)
        findViewById<TextView>(R.id.clockTitle).setTextColor(palette.primaryText)
        findViewById<TextView>(R.id.clockDescription).setTextColor(palette.secondaryText)
        listOf(R.id.homeCard, R.id.appearanceCard, R.id.tipsCard, R.id.wallpaperCard, R.id.iconCard, R.id.clockCard)
            .forEach { findViewById<LinearLayout>(it).setBackgroundColor(palette.surface) }
        findViewById<Button>(R.id.setDefaultHome).setTextColor(palette.accent)
        findViewById<Button>(R.id.chooseHomeApp).setTextColor(palette.accent)
        findViewById<TextView>(R.id.homeSelectionHelp).setTextColor(palette.secondaryText)
        findViewById<Button>(R.id.chooseWallpaper).setTextColor(palette.accent)
        findViewById<Button>(R.id.backButton).setTextColor(palette.accent)
        findViewById<Switch>(R.id.clockFormatSwitch).apply {
            setTextColor(palette.primaryText)
            buttonTintList = android.content.res.ColorStateList.valueOf(palette.accent)
        }
        listOf(R.id.paletteGroup, R.id.wallpaperGroup, R.id.iconGroup).forEach { groupId ->
            findViewById<RadioGroup>(groupId).radioButtons().forEach { option ->
                option.setTextColor(palette.primaryText)
                option.buttonTintList = android.content.res.ColorStateList.valueOf(palette.accent)
            }
        }
    }

    private fun requestDefaultHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                if (roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                    Toast.makeText(this, R.string.already_default_home, Toast.LENGTH_SHORT).show()
                } else {
                    startActivityForResult(
                        roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME),
                        REQUEST_HOME_ROLE,
                    )
                }
                return
            }
        }
        openHomeAppSettings()
    }

    private fun openHomeAppSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS)
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, R.string.home_settings_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    private fun chooseWallpaper() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_WALLPAPER)
    }

    @Deprecated("Handles role and wallpaper picker results.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        when (requestCode) {
            REQUEST_HOME_ROLE -> {
                updateHomeButton()
                Toast.makeText(this, R.string.default_home_set, Toast.LENGTH_SHORT).show()
            }
            REQUEST_WALLPAPER -> {
                val uri: Uri = data?.data ?: return
                runCatching {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                LauncherSettings.setCustomWallpaper(this, uri.toString())
                Toast.makeText(this, R.string.wallpaper_saved, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateHomeButton() {
        val isDefault = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)
        } else {
            val homeIntent = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addCategory(Intent.CATEGORY_DEFAULT)
            packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName == packageName
        }
        homeButton.text = getString(if (isDefault) R.string.current_default_home else R.string.set_default_home)
    }

    private fun isLight(color: Int): Boolean =
        (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000 >= 150

    private fun RadioGroup.radioButtons(): List<RadioButton> =
        (0 until childCount).mapNotNull { getChildAt(it) as? RadioButton }

    companion object {
        private const val REQUEST_HOME_ROLE = 401
        private const val REQUEST_WALLPAPER = 402
    }
}
