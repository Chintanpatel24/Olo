package com.minimal.launcher

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextClock
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

/**
 * Olo: pure UI-layer home launcher.
 * - Home mode shows Clock/Date + Favorites.
 * - Right-edge A-Z wave scrubber reveals All Apps + Android 15+ Private Space.
 * - Right-to-left swipe cycles enabled theme templates.
 * - Zero background services, zero network access, zero tracking.
 */
class HomeActivity : AppCompatActivity() {

    private enum class ViewMode { HOME, ALL_APPS, SEARCH }

    private lateinit var rootContainer: View
    private lateinit var recyclerView: RecyclerView
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var adapter: AppListAdapter
    private lateinit var searchInput: EditText
    private lateinit var searchButton: ImageButton
    private lateinit var emptyFavoritesHint: TextView
    private lateinit var letterBubble: TextView
    private lateinit var themeToastPill: TextView
    private lateinit var scrubber: AlphabetScrubberView
    private lateinit var clockText: TextClock
    private lateinit var dateText: TextClock
    private lateinit var swipeDetector: GestureDetector

    private lateinit var launcherApps: LauncherApps
    private lateinit var userManager: UserManager

    private val prefs by lazy {
        getSharedPreferences("olo_launcher_prefs", Context.MODE_PRIVATE)
    }

    private var allApps: List<AppEntry> = emptyList()
    private var privateApps: List<AppEntry> = emptyList()
    private var privateSpaceUser: UserHandle? = null
    private var favoriteKeys: MutableSet<String> = mutableSetOf()
    private var viewMode: ViewMode = ViewMode.HOME
    private var currentTheme: ThemeTemplate = ThemeStore.builtInThemes.first()
    private var isScrubbing: Boolean = false
    private var defaultPromptShown: Boolean = false

    private val homeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* System updates default home automatically */ }

    private val profileCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refreshAppsOnUi()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refreshAppsOnUi()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = refreshAppsOnUi()
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refreshAppsOnUi()
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refreshAppsOnUi()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_home)

        launcherApps = getSystemService(LauncherApps::class.java)
        userManager = getSystemService(UserManager::class.java)
        launcherApps.registerCallback(profileCallback)

        rootContainer = findViewById(R.id.rootContainer)
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        recyclerView = findViewById(R.id.appRecyclerView)
        searchInput = findViewById(R.id.searchInput)
        searchButton = findViewById(R.id.searchButton)
        emptyFavoritesHint = findViewById(R.id.emptyFavoritesHint)
        letterBubble = findViewById(R.id.letterBubble)
        themeToastPill = findViewById(R.id.themeToastPill)
        scrubber = findViewById(R.id.alphabetScrubber)
        clockText = findViewById(R.id.clockText)
        dateText = findViewById(R.id.dateText)

        layoutManager = LinearLayoutManager(this)
        recyclerView.layoutManager = layoutManager

        adapter = AppListAdapter(
            onAppClick = { launchApp(it) },
            onAppLongClick = { entry, isFav, anchor -> showAppMenu(entry, isFav, anchor) },
            onPrivateSpaceToggle = { togglePrivateSpace() }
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

        swipeDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (isScrubbing || e1 == null) return false
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                val startedNearScrubber = e1.x >= scrubber.left
                if (!startedNearScrubber && dx < -100f && abs(dx) > abs(dy) * 1.5f && abs(velocityX) > 250f) {
                    cycleThemeBySwipe()
                    return true
                }
                return false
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
            openOloSettings()
            true
        }

        scrubber.onScrubStateChanged = { active ->
            isScrubbing = active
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
        val curveDp = prefs.getFloat(KEY_WAVE_CURVE_DP, 26f)
        scrubber.setWaveAmplitudeDp(curveDp)

        currentTheme = ThemeStore.getSelectedTheme(prefs)
        applyTheme(currentTheme)
    }

    override fun onDestroy() {
        launcherApps.unregisterCallback(profileCallback)
        super.onDestroy()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        swipeDetector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onResume() {
        super.onResume()
        loadInstalledApps()
        rebuildRows()
        maybePromptDefaultLauncher()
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

    private fun refreshAppsOnUi() {
        runOnUiThread {
            loadInstalledApps()
            rebuildRows()
        }
    }

    private fun findPrivateSpaceUser(): UserHandle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return null
        return runCatching {
            launcherApps.profiles.firstOrNull { profile ->
                launcherApps.getLauncherUserInfo(profile)?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
            }
        }.getOrNull()
    }

    private fun isPrivateSpaceLocked(): Boolean {
        val user = privateSpaceUser ?: return true
        return userManager.isQuietModeEnabled(user)
    }

    private fun togglePrivateSpace() {
        val user = privateSpaceUser ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val currentlyLocked = userManager.isQuietModeEnabled(user)
            userManager.requestQuietModeEnabled(!currentlyLocked, user)
        }
    }

    private fun cycleThemeBySwipe() {
        val next = ThemeStore.nextSwipeTheme(prefs, currentTheme.id)
        applyTheme(next)
        showThemeToast(next.displayName)
    }

    private fun showThemeToast(name: String) {
        themeToastPill.animate().cancel()
        themeToastPill.text = name
        themeToastPill.alpha = 1f
        themeToastPill.visibility = View.VISIBLE
        themeToastPill.animate()
            .alpha(0f)
            .setStartDelay(900L)
            .setDuration(250L)
            .withEndAction { themeToastPill.visibility = View.GONE }
            .start()
    }

    private fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == packageName
    }

    private fun maybePromptDefaultLauncher() {
        if (defaultPromptShown || isDefaultLauncher()) return
        defaultPromptShown = true
        AlertDialog.Builder(this)
            .setTitle(R.string.set_default_title)
            .setMessage(R.string.set_default_message)
            .setPositiveButton(R.string.set_default_action) { _, _ -> requestDefaultLauncher() }
            .setNegativeButton(R.string.not_now, null)
            .show()
    }

    private fun requestDefaultLauncher() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                homeRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
    }

    private fun openOloSettings() {
        val currentCurve = prefs.getFloat(KEY_WAVE_CURVE_DP, 26f)
        OloSettingsDialog.show(
            context = this,
            prefs = prefs,
            currentCurveDp = currentCurve,
            isDefaultLauncher = isDefaultLauncher(),
            onCurveChanged = { dp ->
                prefs.edit().putFloat(KEY_WAVE_CURVE_DP, dp).apply()
                scrubber.setWaveAmplitudeDp(dp)
            },
            onThemeSelected = { theme ->
                applyTheme(theme)
            },
            onRequestDefaultLauncher = {
                requestDefaultLauncher()
            }
        )
    }

    private fun applyTheme(theme: ThemeTemplate) {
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

        val pillBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * resources.displayMetrics.density
            setColor(theme.surfaceColor)
        }
        themeToastPill.background = pillBg
        themeToastPill.setTextColor(theme.textPrimary)

        scrubber.setThemeColors(theme.textPrimary, theme.isWallpaperBacked)
        adapter.setTheme(theme)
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
        val myUser = Process.myUserHandle()
        allApps = launcherApps.getActivityList(null, myUser)
            .asSequence()
            .filter { it.componentName.packageName != packageName }
            .map { info ->
                AppEntry(
                    label = info.label.toString(),
                    componentName = info.componentName,
                    icon = info.getIcon(0),
                    userHandle = myUser
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()

        privateSpaceUser = findPrivateSpaceUser()
        val pUser = privateSpaceUser
        privateApps = if (pUser != null && !userManager.isQuietModeEnabled(pUser)) {
            launcherApps.getActivityList(null, pUser)
                .asSequence()
                .map { info ->
                    AppEntry(
                        label = info.label.toString(),
                        componentName = info.componentName,
                        icon = info.getIcon(0),
                        userHandle = pUser
                    )
                }
                .sortedBy { it.label.lowercase() }
                .toList()
        } else {
            emptyList()
        }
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
                if (privateSpaceUser != null) {
                    val locked = isPrivateSpaceLocked()
                    rows.add(LauncherRow.Header("Private Space"))
                    rows.add(LauncherRow.PrivateSpaceToggle(locked))
                    if (!locked) {
                        privateApps.forEach { rows.add(LauncherRow.App(it, isFavorite = false)) }
                    }
                }
            }
            ViewMode.SEARCH -> {
                emptyFavoritesHint.visibility = View.GONE
                val trimmed = searchInput.text?.toString()?.trim().orEmpty()
                val combined = allApps + privateApps
                val filtered = if (trimmed.isEmpty()) {
                    combined
                } else {
                    combined.filter { it.label.contains(trimmed, ignoreCase = true) }
                }
                filtered.forEach { rows.add(LauncherRow.App(it, favoriteKeys.contains(it.key))) }
            }
        }
        adapter.submitList(rows)
    }

    private fun launchApp(entry: AppEntry) {
        runCatching {
            launcherApps.startMainActivity(entry.componentName, entry.userHandle, null, null)
        }
        if (viewMode != ViewMode.HOME) {
            enterHomeMode()
        }
    }

    private fun showAppMenu(entry: AppEntry, isFavorite: Boolean, anchor: View) {
        val menu = PopupMenu(this, anchor)
        val isPersonal = entry.userHandle == Process.myUserHandle()
        val toggleId = 1
        val infoId = 2
        val settingsId = 3
        if (isPersonal) {
            menu.menu.add(0, toggleId, 0, if (isFavorite) R.string.unpin_favorite else R.string.pin_favorite)
        }
        menu.menu.add(0, infoId, 1, R.string.app_info)
        menu.menu.add(0, settingsId, 2, R.string.olo_settings)
        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                toggleId -> {
                    if (isFavorite) favoriteKeys.remove(entry.key) else favoriteKeys.add(entry.key)
                    prefs.edit().putStringSet(KEY_FAVORITES, favoriteKeys.toSet()).apply()
                    rebuildRows()
                    true
                }
                infoId -> {
                    runCatching {
                        launcherApps.startAppDetailsActivity(entry.componentName, entry.userHandle, null, null)
                    }
                    true
                }
                settingsId -> {
                    openOloSettings()
                    true
                }
                else -> false
            }
        }
        menu.show()
    }

    private companion object {
        const val KEY_FAVORITES = "favorite_components"
        const val KEY_WAVE_CURVE_DP = "wave_curve_dp"
    }
}
