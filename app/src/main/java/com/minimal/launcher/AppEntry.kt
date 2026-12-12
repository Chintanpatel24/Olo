package com.minimal.launcher

import android.content.ComponentName
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle

data class AppEntry(
    val label: String,
    val componentName: ComponentName,
    val icon: Drawable,
    val userHandle: UserHandle = Process.myUserHandle()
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
    data class PrivateSpaceToggle(val isLocked: Boolean) : LauncherRow()
}
