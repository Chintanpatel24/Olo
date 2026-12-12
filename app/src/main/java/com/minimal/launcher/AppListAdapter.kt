package com.minimal.launcher

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppListAdapter(
    private val onAppClick: (AppEntry) -> Unit,
    private val onAppLongClick: (AppEntry, Boolean, View) -> Unit,
    private val onPrivateSpaceToggle: () -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<LauncherRow>()
    private var activeTheme: ThemeTemplate = ThemeStore.builtInThemes.first()

    fun setTheme(theme: ThemeTemplate) {
        if (activeTheme != theme) {
            activeTheme = theme
            notifyDataSetChanged()
        }
    }

    fun submitList(rows: List<LauncherRow>) {
        items.clear()
        items.addAll(rows)
        notifyDataSetChanged()
    }

    fun findPositionForLetter(letter: Char): Int {
        val headerIdx = items.indexOfFirst {
            it is LauncherRow.Header && it.title == letter.toString()
        }
        if (headerIdx >= 0) return headerIdx
        return items.indexOfFirst {
            it is LauncherRow.App && it.entry.sortLetter >= letter
        }
    }

    fun getLetterAt(position: Int): Char? {
        if (position < 0 || position >= items.size) return null
        return when (val item = items[position]) {
            is LauncherRow.Header -> item.title.firstOrNull()
            is LauncherRow.App -> item.entry.sortLetter
            is LauncherRow.PrivateSpaceToggle -> null
        }
    }

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is LauncherRow.Header -> VIEW_TYPE_HEADER
        is LauncherRow.App -> VIEW_TYPE_APP
        is LauncherRow.PrivateSpaceToggle -> VIEW_TYPE_PRIVATE_TOGGLE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_HEADER -> HeaderViewHolder(inflater.inflate(R.layout.item_header, parent, false))
            VIEW_TYPE_PRIVATE_TOGGLE -> PrivateToggleViewHolder(inflater.inflate(R.layout.item_app, parent, false))
            else -> AppViewHolder(inflater.inflate(R.layout.item_app, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is LauncherRow.Header -> (holder as HeaderViewHolder).bind(item.title, activeTheme)
            is LauncherRow.App -> (holder as AppViewHolder).bind(item.entry, item.isFavorite, activeTheme)
            is LauncherRow.PrivateSpaceToggle -> (holder as PrivateToggleViewHolder).bind(item.isLocked, activeTheme)
        }
    }

    override fun getItemCount(): Int = items.size

    private class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val titleView: TextView = view.findViewById(R.id.sectionTitle)
        fun bind(title: String, theme: ThemeTemplate) {
            titleView.text = title
            titleView.setTextColor(theme.textSecondary)
            if (theme.isWallpaperBacked) {
                titleView.setShadowLayer(4f, 0f, 1f, 0x80000000.toInt())
            } else {
                titleView.setShadowLayer(0f, 0f, 0f, 0)
            }
        }
    }

    private inner class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val iconView: ImageView = view.findViewById(R.id.appIcon)
        private val labelView: TextView = view.findViewById(R.id.appLabel)

        fun bind(entry: AppEntry, isFavorite: Boolean, theme: ThemeTemplate) {
            theme.applyToIcon(iconView, entry.icon)
            labelView.text = entry.label
            labelView.setTextColor(theme.textPrimary)
            if (theme.isWallpaperBacked) {
                labelView.setShadowLayer(5f, 0f, 1f, 0x80000000.toInt())
            } else {
                labelView.setShadowLayer(0f, 0f, 0f, 0)
            }
            itemView.setOnClickListener { onAppClick(entry) }
            itemView.setOnLongClickListener {
                onAppLongClick(entry, isFavorite, it)
                true
            }
        }
    }

    private inner class PrivateToggleViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val iconView: ImageView = view.findViewById(R.id.appIcon)
        private val labelView: TextView = view.findViewById(R.id.appLabel)

        fun bind(isLocked: Boolean, theme: ThemeTemplate) {
            iconView.setPadding(6, 6, 6, 6)
            iconView.colorFilter = null
            iconView.setImageResource(android.R.drawable.ic_lock_lock)
            iconView.imageTintList = ColorStateList.valueOf(theme.textSecondary)
            labelView.text = if (isLocked) "Private Space · Tap to unlock" else "Private Space · Tap to lock"
            labelView.setTextColor(theme.textSecondary)
            if (theme.isWallpaperBacked) {
                labelView.setShadowLayer(4f, 0f, 1f, 0x80000000.toInt())
            } else {
                labelView.setShadowLayer(0f, 0f, 0f, 0)
            }
            itemView.setOnClickListener { onPrivateSpaceToggle() }
            itemView.setOnLongClickListener(null)
        }
    }

    private companion object {
        const val VIEW_TYPE_HEADER = 0
        const val VIEW_TYPE_APP = 1
        const val VIEW_TYPE_PRIVATE_TOGGLE = 2
    }
}
