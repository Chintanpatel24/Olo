package com.minimal.launcher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppListAdapter(
    private val onAppClick: (AppEntry) -> Unit,
    private val onAppLongClick: (AppEntry, Boolean, View) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<LauncherRow>()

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
            it is LauncherRow.App && !it.isFavorite && it.entry.sortLetter >= letter
        }
    }

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is LauncherRow.Header -> VIEW_TYPE_HEADER
        is LauncherRow.App -> VIEW_TYPE_APP
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_HEADER -> HeaderViewHolder(inflater.inflate(R.layout.item_header, parent, false))
            else -> AppViewHolder(inflater.inflate(R.layout.item_app, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is LauncherRow.Header -> (holder as HeaderViewHolder).bind(item.title)
            is LauncherRow.App -> (holder as AppViewHolder).bind(item.entry, item.isFavorite)
        }
    }

    override fun getItemCount(): Int = items.size

    private class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val titleView: TextView = view.findViewById(R.id.sectionTitle)
        fun bind(title: String) {
            titleView.text = title
        }
    }

    private inner class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val iconView: ImageView = view.findViewById(R.id.appIcon)
        private val labelView: TextView = view.findViewById(R.id.appLabel)

        fun bind(entry: AppEntry, isFavorite: Boolean) {
            iconView.setImageDrawable(entry.icon)
            labelView.text = entry.label
            itemView.setOnClickListener { onAppClick(entry) }
            itemView.setOnLongClickListener {
                onAppLongClick(entry, isFavorite, it)
                true
            }
        }
    }

    private companion object {
        const val VIEW_TYPE_HEADER = 0
        const val VIEW_TYPE_APP = 1
    }
}
