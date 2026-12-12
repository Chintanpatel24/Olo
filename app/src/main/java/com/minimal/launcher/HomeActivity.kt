package com.minimal.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Pure UI-layer home launcher.
 * No background services, no network access, no analytics, no sensors or usage tracking.
 */
class HomeActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var adapter: AppListAdapter
    private lateinit var searchInput: EditText
    private lateinit var letterBubble: TextView
    private lateinit var scrubber: AlphabetScrubberView

    private val prefs by lazy {
        getSharedPreferences("minimal_launcher_prefs", Context.MODE_PRIVATE)
    }

    private var allApps: List<AppEntry> = emptyList()
    private var favoriteKeys: MutableSet<String> = mutableSetOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_home)

        val rootContainer: View = findViewById(R.id.rootContainer)
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        recyclerView = findViewById(R.id.appRecyclerView)
        searchInput = findViewById(R.id.searchInput)
        letterBubble = findViewById(R.id.letterBubble)
        scrubber = findViewById(R.id.alphabetScrubber)

        layoutManager = LinearLayoutManager(this)
        recyclerView.layoutManager = layoutManager

        adapter = AppListAdapter(
            onAppClick = { launchApp(it) },
            onAppLongClick = { entry, isFav, anchor -> showAppMenu(entry, isFav, anchor) }
        )
        recyclerView.adapter = adapter

        scrubber.onScrubStateChanged = { active ->
            letterBubble.visibility = if (active) View.VISIBLE else View.GONE
        }
        scrubber.onLetterSelected = { letter ->
            letterBubble.text = letter.toString()
            val pos = adapter.findPositionForLetter(letter)
            if (pos >= 0) {
                layoutManager.scrollToPositionWithOffset(pos, 0)
            }
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                rebuildRows(s?.toString().orEmpty())
            }
        })

        favoriteKeys = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    override fun onResume() {
        super.onResume()
        loadInstalledApps()
        rebuildRows(searchInput.text?.toString().orEmpty())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        searchInput.text?.clear()
        searchInput.clearFocus()
        layoutManager.scrollToPositionWithOffset(0, 0)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!searchInput.text.isNullOrEmpty()) {
            searchInput.text?.clear()
        } else {
            layoutManager.scrollToPositionWithOffset(0, 0)
        }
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

    private fun rebuildRows(query: String) {
        val trimmed = query.trim()
        val rows = mutableListOf<LauncherRow>()

        if (trimmed.isNotEmpty()) {
            val filtered = allApps.filter { it.label.contains(trimmed, ignoreCase = true) }
            filtered.forEach { rows.add(LauncherRow.App(it, favoriteKeys.contains(it.key))) }
            adapter.submitList(rows)
            return
        }

        val favorites = allApps.filter { favoriteKeys.contains(it.key) }
        if (favorites.isNotEmpty()) {
            rows.add(LauncherRow.Header(getString(R.string.favorites_header)))
            favorites.forEach { rows.add(LauncherRow.App(it, isFavorite = true)) }
        }

        var currentLetter: Char? = null
        for (app in allApps) {
            val letter = app.sortLetter
            if (letter != currentLetter) {
                currentLetter = letter
                rows.add(LauncherRow.Header(letter.toString()))
            }
            rows.add(LauncherRow.App(app, isFavorite = false))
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
                    rebuildRows(searchInput.text?.toString().orEmpty())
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
    }
}
