package com.minimal.launcher

import android.content.ComponentName
import android.graphics.drawable.Drawable

data class AppEntry(
    val label: String,
    val componentName: ComponentName,
    val icon: Drawable
) {
    val key: String
        get() = componentName.flattenToShortString()

    val sortLetter: Char
        get() {
            val first = label.trim().firstOrNull()?.uppercaseChar() ?: return '#'
            return if (first in 'A'..'Z') first else '#'
        }
}

sealed class LauncherRow {
    data class Header(val title: String) : LauncherRow()
    data class App(val entry: AppEntry, val isFavorite: Boolean) : LauncherRow()
}
