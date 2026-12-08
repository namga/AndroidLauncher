package com.example.launcher

import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.launcher.databinding.ActivityMainBinding
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var pins: PinStore
    private lateinit var adapter: AppAdapter
    private val wallpaperExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var wallpaperLoadVersion = 0
    private var allApps: List<AppItem> = emptyList()
    private var query: String = ""
    private var selectedLetter: Char? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        pins = PinStore(this)
        adapter = AppAdapter(onLaunch = ::launch, onLongPress = ::togglePin)
        binding.appList.layoutManager = LinearLayoutManager(this)
        binding.appList.adapter = adapter
        binding.alphabetIndex.setOnScrubListener { letter ->
            selectedLetter = letter
            render()
        }
        binding.settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.searchToggle.setOnClickListener {
            if (binding.searchContainer.visibility == View.GONE) {
                binding.searchContainer.visibility = View.VISIBLE
                binding.search.requestFocus()
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showSoftInput(binding.search, InputMethodManager.SHOW_IMPLICIT)
            } else {
                binding.search.setText("")
                binding.search.clearFocus()
                binding.searchContainer.visibility = View.GONE
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(binding.search.windowToken, 0)
            }
        }

        binding.search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                query = s?.toString().orEmpty().trim()
                selectedLetter = null
                binding.alphabetIndex.clearSelection()
                render()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.search.setOnEditorActionListener { _, actionId, event ->
            val isEnter = event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
            if (actionId == EditorInfo.IME_ACTION_DONE || isEnter) {
                adapter.itemAt(0)?.let(::launch)
                true
            } else false
        }
    }

    override fun onResume() {
        super.onResume()
        if (::binding.isInitialized) {
            applyPalette()
            applyWallpaper()
            loadApps()
        }
    }

    override fun onDestroy() {
        wallpaperLoadVersion++
        wallpaperExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        selectedLetter = null
        binding.alphabetIndex.clearSelection()
        binding.search.setText("")
        if (LauncherSettings.palette(this).compactMinimal) {
            binding.searchContainer.visibility = View.GONE
        }
    }

    private fun applyPalette() {
        val palette = LauncherSettings.palette(this)
        binding.homeRoot.setBackgroundColor(palette.background)
        val compactMinimal = palette.compactMinimal
        binding.clock.setTextColor(palette.primaryText)
        binding.clock.typeface = if (compactMinimal) {
            Typeface.create("sans-serif-condensed-light", Typeface.NORMAL)
        } else {
            Typeface.create("sans-serif", Typeface.NORMAL)
        }
        binding.clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (compactMinimal) 50f else 62f)
        val clockFormat = if (LauncherSettings.uses24HourClock(this)) "HH:mm" else "h:mm"
        binding.clock.format12Hour = clockFormat
        binding.clock.format24Hour = clockFormat
        binding.date.setTextColor(palette.secondaryText)
        binding.date.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (compactMinimal) 13f else 15f)
        binding.searchToggle.visibility = if (compactMinimal) View.VISIBLE else View.GONE
        binding.alphabetIndex.visibility = View.VISIBLE
        binding.alphabetIndex.setTextColor(palette.secondaryText)
        binding.alphabetIndex.setAccentColor(palette.accent)
        binding.searchToggle.setTextColor(palette.primaryText)
        binding.searchContainer.visibility = if (compactMinimal) View.GONE else View.VISIBLE
        binding.appsTitle.visibility = if (compactMinimal) View.GONE else View.VISIBLE
        binding.settingsButton.setTextColor(palette.accent)
        binding.searchContainer.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 18 * resources.displayMetrics.density
            setColor(palette.surface)
        }
        binding.searchIcon.setTextColor(palette.secondaryText)
        binding.search.setTextColor(palette.primaryText)
        binding.search.setHintTextColor(palette.secondaryText)
        binding.appsTitle.setTextColor(palette.secondaryText)

        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = palette.background
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            if (isLight(palette.background)) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else 0
    }

    private fun applyWallpaper() {
        val wallpaper = LauncherSettings.wallpaper(this)
        wallpaperLoadVersion++
        val loadVersion = wallpaperLoadVersion
        val image = binding.wallpaperImage
        val scrim = binding.wallpaperScrim

        if (wallpaper == "none") {
            image.setImageDrawable(null)
            image.visibility = View.GONE
            scrim.visibility = View.GONE
            return
        }

        val palette = LauncherSettings.palette(this)
        val alpha = when {
            isLight(palette.background) -> 150
            wallpaper == "fog" || wallpaper == "lunar" -> 35
            else -> 125
        }
        scrim.setBackgroundColor(Color.argb(
            alpha,
            Color.red(palette.background),
            Color.green(palette.background),
            Color.blue(palette.background),
        ))
        scrim.visibility = View.VISIBLE
        image.visibility = View.VISIBLE

        when (wallpaper) {
            "sunset" -> image.setImageResource(R.drawable.wallpaper_sunset)
            "coast" -> image.setImageResource(R.drawable.wallpaper_coast)
            "aurora" -> image.setImageResource(R.drawable.wallpaper_aurora)
            "violet" -> image.setImageResource(R.drawable.wallpaper_violet)
            "forest" -> image.setImageResource(R.drawable.wallpaper_forest)
            "lunar" -> image.setImageResource(R.drawable.wallpaper_lunar)
            "fog" -> image.setImageResource(R.drawable.wallpaper_fog)
            "starfall" -> image.setImageResource(R.drawable.wallpaper_starfall)
            "moonwave" -> image.setImageResource(R.drawable.wallpaper_moonwave)
            "moonsea" -> image.setImageResource(R.drawable.wallpaper_moonsea)
            "blueforest" -> image.setImageResource(R.drawable.wallpaper_blue_mist_forest)
            "custom" -> {
                val uriText = LauncherSettings.customWallpaperUri(this)
                if (uriText.isNullOrBlank()) {
                    LauncherSettings.setWallpaper(this, "none")
                    image.visibility = View.GONE
                    scrim.visibility = View.GONE
                    return
                }
                val uri = Uri.parse(uriText)
                val width = resources.displayMetrics.widthPixels
                val height = resources.displayMetrics.heightPixels
                wallpaperExecutor.execute {
                    val bitmap = runCatching {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        val options = BitmapFactory.Options().apply {
                            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, width, height)
                        }
                        contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, options)
                        }
                    }.getOrNull()
                    mainHandler.post {
                        if (!isFinishing && !isDestroyed && loadVersion == wallpaperLoadVersion) {
                            if (bitmap != null) {
                                image.setImageBitmap(bitmap)
                            } else {
                                image.setImageDrawable(null)
                                image.visibility = View.GONE
                                scrim.visibility = View.GONE
                                Toast.makeText(this, R.string.wallpaper_load_error, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
            else -> {
                image.setImageDrawable(null)
                image.visibility = View.GONE
                scrim.visibility = View.GONE
            }
        }
    }

    private fun sampleSize(sourceWidth: Int, sourceHeight: Int, targetWidth: Int, targetHeight: Int): Int {
        var sample = 1
        while (sourceWidth / (sample * 2) >= targetWidth &&
            sourceHeight / (sample * 2) >= targetHeight
        ) {
            sample *= 2
        }
        return sample
    }

    private fun isLight(color: Int): Boolean =
        (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000 >= 150

    private fun loadApps() {
        val launcherApps = getSystemService(LauncherApps::class.java)
        allApps = launcherApps.getActivityList(null, Process.myUserHandle())
            .map { info ->
                AppItem(
                    label = info.label.toString(),
                    packageName = info.componentName.packageName,
                    icon = info.getIcon(0),
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
        render()
    }

    private fun render() {
        val pinnedSet = pins.pinned().toSet()
        val matches = allApps.filter { query.isEmpty() || it.label.contains(query, ignoreCase = true) }
        val favoriteOrSearchResults = if (query.isEmpty()) {
            matches.filter { it.packageName in pinnedSet }
        } else {
            matches
        }
        val letter = selectedLetter
        val filtered = when {
            letter == null -> favoriteOrSearchResults
            letter == '#' -> {
                val symbols = favoriteOrSearchResults.filter { app ->
                    val initial = app.label.firstOrNull()?.uppercaseChar() ?: '#'
                    !initial.isLetterOrDigit()
                }
                symbols.ifEmpty { favoriteOrSearchResults }
            }
            else -> favoriteOrSearchResults.filter { app ->
                (app.label.firstOrNull()?.uppercaseChar() ?: '#') == letter
            }
        }
        val ordered = filtered.sortedWith(
            compareByDescending<AppItem> { pinnedSet.contains(it.packageName) }
                .thenBy { it.label.lowercase() }
        )
        val palette = LauncherSettings.palette(this)
        binding.appsTitle.text = getString(
            if (query.isEmpty()) R.string.your_favorites else R.string.search_results,
        )
        val emptyMessage = when {
            ordered.isNotEmpty() -> null
            query.isNotEmpty() && favoriteOrSearchResults.isEmpty() -> getString(R.string.no_search_results)
            letter != null -> getString(R.string.no_apps_for_letter, letter)
            else -> getString(R.string.no_favorites_yet)
        }
        binding.appEmptyState.text = emptyMessage.orEmpty()
        binding.appEmptyState.setTextColor(palette.secondaryText)
        binding.appEmptyState.visibility = if (emptyMessage == null) View.GONE else View.VISIBLE
        val canBrowse = if (query.isEmpty()) pinnedSet.isNotEmpty() else allApps.isNotEmpty()
        binding.alphabetIndex.visibility = if (canBrowse) View.VISIBLE else View.GONE
        adapter.submit(
            ordered,
            pinnedSet,
            palette.primaryText,
            palette.accent,
            palette.compactMinimal,
            showPinnedMarkInCompact = query.isNotEmpty(),
        )
        binding.appList.scrollToPosition(0)
    }

    private fun launch(app: AppItem) {
        val intent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            binding.search.setText("")
        } else {
            Toast.makeText(this, "Can't open ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun togglePin(app: AppItem) {
        pins.toggle(app.packageName)
        render()
    }

    @Deprecated("Back clears the launcher search.")
    override fun onBackPressed() {
        if (binding.search.text.isNotEmpty()) {
            binding.search.setText("")
        } else if (selectedLetter != null) {
            selectedLetter = null
            binding.alphabetIndex.clearSelection()
            render()
        } else if (
            LauncherSettings.palette(this).compactMinimal &&
            binding.searchContainer.visibility == View.VISIBLE
        ) {
            binding.searchContainer.visibility = View.GONE
            binding.search.clearFocus()
        }
    }
}
