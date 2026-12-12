package com.minimal.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextClock
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Olo: pure UI-layer home launcher.
 * Home mode shows Clock/Date + Favorites; scrubbing A-Z or tapping Search reveals All Apps.
 * Zero background services, zero network access, zero analytics or tracking.
 */
class HomeActivity : AppCompatActivity() {

    private enum class ViewMode { HOME, ALL_APPS, SEARCH }

    private lateinit var rootContainer: View
    private lateinit var recyclerView: RecyclerView
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var adapter: AppListAdapter
    private lateinit var searchInput: EditText
    private lateinit var searchButton: ImageButton
    private lateinit var themeButton: ImageButton
    private lateinit var emptyFavoritesHint: TextView
    private lateinit var letterBubble: TextView
    private lateinit var scrubber: AlphabetScrubberView
    private lateinit var clockText: TextClock
    private lateinit var dateText: TextClock

    private val prefs by lazy {
        getSharedPreferences("olo_launcher_prefs", Context.MODE_PRIVATE)
    }

    private var allApps: List<AppEntry> = emptyList()
    private var favoriteKeys: MutableSet<String> = mutableSetOf()
    private var viewMode: ViewMode = ViewMode.HOME
    private var currentTheme: OloTheme = OloTheme.WALLPAPER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_home)

        rootContainer = findViewById(R.id.rootContainer)
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        recyclerView = findViewById(R.id.appRecyclerView)
        searchInput = findViewById(R.id.searchInput)
        searchButton = findViewById(R.id.searchButton)
        themeButton = findViewById(R.id.themeButton)
        emptyFavoritesHint = findViewById(R.id.emptyFavoritesHint)
        letterBubble = findViewById(R.id.letterBubble)
        scrubber = findViewById(R.id.alphabetScrubber)
        clockText = findViewById(R.id.clockText)
        dateText = findViewById(R.id.dateText)

        layoutManager = LinearLayoutManager(this)
        recyclerView.layoutManager = layoutManager

        adapter = AppListAdapter(
            onAppClick = { launchApp(it) },
            onAppLongClick = { entry, isFav, anchor -> showAppMenu(entry, isFav, anchor) }
        )
        recyclerView.adapter = adapter

        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (viewMode == ViewMode.ALL_APPS) {
                    val firstPos = layoutManager.findFirstVisibleItemPosition()
                    scrubber.setHighlightedLetter(adapter.getLetterAt(firstPos))
                } else {
                    scrubber.setHighlightedLetter(null)
                }
            }
        })

        clockText.setOnClickListener {
            runCatching { startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
        }
        dateText.setOnClickListener {
            runCatching {
                startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))
            }
        }
        findViewById<View>(R.id.headerContainer).setOnLongClickListener {
            showThemePicker()
            true
        }

        scrubber.onScrubStateChanged = { active ->
            letterBubble.visibility = if (active) View.VISIBLE else View.GONE
        }
        scrubber.onLetterSelected = { letter ->
            if (viewMode != ViewMode.ALL_APPS) {
                enterAllAppsMode()
            }
            letterBubble.text = letter.toString()
            val pos = adapter.findPositionForLetter(letter)
            if (pos >= 0) {
                layoutManager.scrollToPositionWithOffset(pos, 0)
            }
        }

        themeButton.setOnClickListener { showThemePicker() }

        searchButton.setOnClickListener {
            if (viewMode == ViewMode.SEARCH) {
                enterHomeMode()
            } else {
                enterSearchMode()
            }
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (viewMode == ViewMode.SEARCH) {
                    rebuildRows()
                }
            }
        })

        favoriteKeys = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toMutableSet() ?: mutableSetOf()
        currentTheme = OloTheme.fromId(prefs.getString(KEY_THEME, OloTheme.WALLPAPER.id))
        applyTheme(currentTheme)
    }

    override fun onResume() {
        super.onResume()
        loadInstalledApps()
        rebuildRows()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        enterHomeMode()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (viewMode != ViewMode.HOME) {
            enterHomeMode()
        }
    }

    private fun applyTheme(theme: OloTheme) {
        currentTheme = theme
        if (theme.isWallpaperBacked) {
            rootContainer.setBackgroundResource(R.drawable.bg_scrim_gradient)
        } else {
            rootContainer.setBackgroundColor(theme.backgroundColor)
        }

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = theme.isLightBackground
        controller.isAppearanceLightNavigationBars = theme.isLightBackground

        clockText.setTextColor(theme.textPrimary)
        dateText.setTextColor(theme.textSecondary)
        emptyFavoritesHint.setTextColor(theme.textSecondary)

        val shadowColor = if (theme.isWallpaperBacked) 0x80000000.toInt() else 0
        clockText.setShadowLayer(if (theme.isWallpaperBacked) 8f else 0f, 0f, 2f, shadowColor)
        dateText.setShadowLayer(if (theme.isWallpaperBacked) 5f else 0f, 0f, 1f, shadowColor)

        searchButton.imageTintList = ColorStateList.valueOf(theme.textSecondary)
        themeButton.imageTintList = ColorStateList.valueOf(theme.textSecondary)

        searchInput.setTextColor(theme.textPrimary)
        searchInput.setHintTextColor(theme.textMuted)
        val searchBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 28f * resources.displayMetrics.density
            setColor(theme.surfaceColor)
        }
        searchInput.background = searchBg

        val bubbleBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(theme.surfaceColor)
        }
        letterBubble.background = bubbleBg
        letterBubble.setTextColor(theme.textPrimary)

        scrubber.setThemeColors(theme.textPrimary, theme.isWallpaperBacked)
        adapter.setTheme(theme)
    }

    private fun showThemePicker() {
        val themes = OloTheme.entries
        val names = themes.map { it.displayName }.toTypedArray()
        val checked = themes.indexOf(currentTheme).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_theme)
            .setSingleChoiceItems(names, checked) { dialog, which ->
                val selected = themes[which]
                prefs.edit().putString(KEY_THEME, selected.id).apply()
                applyTheme(selected)
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun enterHomeMode() {
        viewMode = ViewMode.HOME
        scrubber.setHighlightedLetter(null)
        searchInput.text?.clear()
        searchInput.clearFocus()
        searchInput.visibility = View.GONE
        hideKeyboard()
        rebuildRows()
        layoutManager.scrollToPositionWithOffset(0, 0)
    }

    private fun enterAllAppsMode() {
        viewMode = ViewMode.ALL_APPS
        searchInput.text?.clear()
        searchInput.visibility = View.GONE
        hideKeyboard()
        rebuildRows()
    }

    private fun enterSearchMode() {
        viewMode = ViewMode.SEARCH
        scrubber.setHighlightedLetter(null)
        searchInput.visibility = View.VISIBLE
        searchInput.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT)
        rebuildRows()
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(searchInput.windowToken, 0)
    }

    private fun loadInstalledApps() {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = packageManager.queryIntentActivities(mainIntent, 0)
        allApps = resolved
            .asSequence()
            .filter { it.activityInfo.packageName != packageName }
            .map { info ->
                AppEntry(
                    label = info.loadLabel(packageManager).toString(),
                    componentName = ComponentName(info.activityInfo.packageName, info.activityInfo.name),
                    icon = info.loadIcon(packageManager)
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun rebuildRows() {
        val rows = mutableListOf<LauncherRow>()
        when (viewMode) {
            ViewMode.HOME -> {
                val favorites = allApps.filter { favoriteKeys.contains(it.key) }
                emptyFavoritesHint.visibility = if (favorites.isEmpty()) View.VISIBLE else View.GONE
                favorites.forEach { rows.add(LauncherRow.App(it, isFavorite = true)) }
            }
            ViewMode.ALL_APPS -> {
                emptyFavoritesHint.visibility = View.GONE
                var currentLetter: Char? = null
                for (app in allApps) {
                    val letter = app.sortLetter
                    if (letter != currentLetter) {
                        currentLetter = letter
                        rows.add(LauncherRow.Header(letter.toString()))
                    }
                    rows.add(LauncherRow.App(app, isFavorite = favoriteKeys.contains(app.key)))
                }
            }
            ViewMode.SEARCH -> {
                emptyFavoritesHint.visibility = View.GONE
                val trimmed = searchInput.text?.toString()?.trim().orEmpty()
                val filtered = if (trimmed.isEmpty()) {
                    allApps
                } else {
                    allApps.filter { it.label.contains(trimmed, ignoreCase = true) }
                }
                filtered.forEach { rows.add(LauncherRow.App(it, favoriteKeys.contains(it.key))) }
            }
        }
        adapter.submitList(rows)
    }

    private fun launchApp(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = entry.componentName
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        startActivity(intent)
        if (viewMode != ViewMode.HOME) {
            enterHomeMode()
        }
    }

    private fun showAppMenu(entry: AppEntry, isFavorite: Boolean, anchor: View) {
        val menu = PopupMenu(this, anchor)
        val toggleId = 1
        val infoId = 2
        menu.menu.add(0, toggleId, 0, if (isFavorite) R.string.unpin_favorite else R.string.pin_favorite)
        menu.menu.add(0, infoId, 1, R.string.app_info)
        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                toggleId -> {
                    if (isFavorite) favoriteKeys.remove(entry.key) else favoriteKeys.add(entry.key)
                    prefs.edit().putStringSet(KEY_FAVORITES, favoriteKeys.toSet()).apply()
                    rebuildRows()
                    true
                }
                infoId -> {
                    val infoIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", entry.componentName.packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(infoIntent)
                    true
                }
                else -> false
            }
        }
        menu.show()
    }

    private companion object {
        const val KEY_FAVORITES = "favorite_components"
        const val KEY_THEME = "selected_theme"
    }
}
