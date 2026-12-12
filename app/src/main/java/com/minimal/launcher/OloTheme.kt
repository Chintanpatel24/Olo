package com.minimal.launcher

import android.content.SharedPreferences
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView
import org.json.JSONArray
import org.json.JSONObject

enum class IconTreatment(val label: String) {
    ORIGINAL("Original"),
    MONOCHROME("Monochrome"),
    TINTED("Tinted"),
    DOT("Minimal Dots");

    companion object {
        fun fromName(name: String?): IconTreatment =
            entries.firstOrNull { it.name == name } ?: ORIGINAL
    }
}

data class ThemeTemplate(
    val id: String,
    val displayName: String,
    val isWallpaperBacked: Boolean,
    val isLightBackground: Boolean,
    val backgroundColor: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accentColor: Int,
    val surfaceColor: Int,
    val iconTreatment: IconTreatment,
    val wallpaperPath: String? = null,
    val isBuiltIn: Boolean = true
) {
    fun applyToIcon(imageView: ImageView, originalIcon: Drawable) {
        when (iconTreatment) {
            IconTreatment.ORIGINAL -> {
                imageView.setImageDrawable(originalIcon)
                imageView.colorFilter = null
                imageView.setPadding(0, 0, 0, 0)
            }
            IconTreatment.MONOCHROME -> {
                imageView.setImageDrawable(originalIcon)
                val matrix = ColorMatrix().apply { setSaturation(0f) }
                imageView.colorFilter = ColorMatrixColorFilter(matrix)
                imageView.setPadding(0, 0, 0, 0)
            }
            IconTreatment.TINTED -> {
                imageView.setImageDrawable(originalIcon)
                val r = ((accentColor shr 16) and 0xFF) / 255f
                val g = ((accentColor shr 8) and 0xFF) / 255f
                val b = (accentColor and 0xFF) / 255f
                val desat = ColorMatrix().apply { setSaturation(0f) }
                val tint = ColorMatrix(
                    floatArrayOf(
                        r, 0f, 0f, 0f, 0f,
                        0f, g, 0f, 0f, 0f,
                        0f, 0f, b, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                tint.preConcat(desat)
                imageView.colorFilter = ColorMatrixColorFilter(tint)
                imageView.setPadding(0, 0, 0, 0)
            }
            IconTreatment.DOT -> {
                val dot = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(accentColor)
                }
                val pad = (12 * imageView.resources.displayMetrics.density).toInt()
                imageView.colorFilter = null
                imageView.setPadding(pad, pad, pad, pad)
                imageView.setImageDrawable(dot)
            }
        }
    }
}

object ThemeStore {
    private const val KEY_CUSTOM_TEMPLATES = "custom_theme_templates"
    private const val KEY_SWIPE_IDS = "swipe_theme_ids"
    private const val KEY_SELECTED_THEME = "selected_theme"

    val builtInThemes: List<ThemeTemplate> = listOf(
        ThemeTemplate(
            id = "wallpaper",
            displayName = "Wallpaper",
            isWallpaperBacked = true,
            isLightBackground = false,
            backgroundColor = 0x00000000,
            textPrimary = 0xFFFFFFFF.toInt(),
            textSecondary = 0xCCFFFFFF.toInt(),
            textMuted = 0x80FFFFFF.toInt(),
            accentColor = 0xFFFFFFFF.toInt(),
            surfaceColor = 0xE61C1C1E.toInt(),
            iconTreatment = IconTreatment.ORIGINAL
        ),
        ThemeTemplate(
            id = "obsidian",
            displayName = "Obsidian (Monochrome)",
            isWallpaperBacked = false,
            isLightBackground = false,
            backgroundColor = 0xFF09090B.toInt(),
            textPrimary = 0xFFF4F4F5.toInt(),
            textSecondary = 0xFFA1A1AA.toInt(),
            textMuted = 0xFF71717A.toInt(),
            accentColor = 0xFFE4E4E7.toInt(),
            surfaceColor = 0xFF18181B.toInt(),
            iconTreatment = IconTreatment.MONOCHROME
        ),
        ThemeTemplate(
            id = "paper",
            displayName = "Paper (Light)",
            isWallpaperBacked = false,
            isLightBackground = true,
            backgroundColor = 0xFFF5F4F0.toInt(),
            textPrimary = 0xFF18181B.toInt(),
            textSecondary = 0xFF52525B.toInt(),
            textMuted = 0xFF71717A.toInt(),
            accentColor = 0xFF27272A.toInt(),
            surfaceColor = 0xFFE4E4E0.toInt(),
            iconTreatment = IconTreatment.MONOCHROME
        ),
        ThemeTemplate(
            id = "sage",
            displayName = "Sage",
            isWallpaperBacked = false,
            isLightBackground = false,
            backgroundColor = 0xFF131E18.toInt(),
            textPrimary = 0xFFE3EFE8.toInt(),
            textSecondary = 0xFFA7C4B5.toInt(),
            textMuted = 0xFF6B8F7D.toInt(),
            accentColor = 0xFFA7D7BE.toInt(),
            surfaceColor = 0xFF1D2D24.toInt(),
            iconTreatment = IconTreatment.TINTED
        ),
        ThemeTemplate(
            id = "midnight",
            displayName = "Midnight",
            isWallpaperBacked = false,
            isLightBackground = false,
            backgroundColor = 0xFF0B1120.toInt(),
            textPrimary = 0xFFE2E8F0.toInt(),
            textSecondary = 0xFF94A3B8.toInt(),
            textMuted = 0xFF64748B.toInt(),
            accentColor = 0xFF93C5FD.toInt(),
            surfaceColor = 0xFF1E293B.toInt(),
            iconTreatment = IconTreatment.TINTED
        ),
        ThemeTemplate(
            id = "amber",
            displayName = "Amber",
            isWallpaperBacked = false,
            isLightBackground = false,
            backgroundColor = 0xFF17120E.toInt(),
            textPrimary = 0xFFF5E9D8.toInt(),
            textSecondary = 0xFFC7B299.toInt(),
            textMuted = 0xFF8C7760.toInt(),
            accentColor = 0xFFFDBA74.toInt(),
            surfaceColor = 0xFF261E17.toInt(),
            iconTreatment = IconTreatment.TINTED
        ),
        ThemeTemplate(
            id = "dots",
            displayName = "Minimal Dots",
            isWallpaperBacked = true,
            isLightBackground = false,
            backgroundColor = 0x00000000,
            textPrimary = 0xFFFFFFFF.toInt(),
            textSecondary = 0xCCFFFFFF.toInt(),
            textMuted = 0x80FFFFFF.toInt(),
            accentColor = 0xFFFFFFFF.toInt(),
            surfaceColor = 0xE61C1C1E.toInt(),
            iconTreatment = IconTreatment.DOT
        )
    )

    fun getAllThemes(prefs: SharedPreferences): List<ThemeTemplate> {
        return builtInThemes + loadCustomThemes(prefs)
    }

    fun getSelectedTheme(prefs: SharedPreferences): ThemeTemplate {
        val id = prefs.getString(KEY_SELECTED_THEME, "wallpaper")
        return getAllThemes(prefs).firstOrNull { it.id == id } ?: builtInThemes.first()
    }

    fun setSelectedTheme(prefs: SharedPreferences, id: String) {
        prefs.edit().putString(KEY_SELECTED_THEME, id).apply()
    }

    fun getSwipeThemeIds(prefs: SharedPreferences): Set<String> {
        val saved = prefs.getStringSet(KEY_SWIPE_IDS, null)
        return saved ?: getAllThemes(prefs).map { it.id }.toSet()
    }

    fun setSwipeThemeIds(prefs: SharedPreferences, ids: Set<String>) {
        prefs.edit().putStringSet(KEY_SWIPE_IDS, ids).apply()
    }

    fun nextSwipeTheme(prefs: SharedPreferences, currentId: String): ThemeTemplate {
        val all = getAllThemes(prefs)
        val enabledIds = getSwipeThemeIds(prefs)
        val cycle = all.filter { enabledIds.contains(it.id) }.ifEmpty { all }
        val idx = cycle.indexOfFirst { it.id == currentId }
        val next = cycle[(idx + 1) % cycle.size]
        setSelectedTheme(prefs, next.id)
        return next
    }

    fun addCustomTheme(prefs: SharedPreferences, template: ThemeTemplate) {
        val existing = loadCustomThemes(prefs).toMutableList()
        existing.add(template)
        saveCustomThemes(prefs, existing)
        val swipeIds = getSwipeThemeIds(prefs).toMutableSet()
        swipeIds.add(template.id)
        setSwipeThemeIds(prefs, swipeIds)
    }

    private fun loadCustomThemes(prefs: SharedPreferences): List<ThemeTemplate> {
        val raw = prefs.getString(KEY_CUSTOM_TEMPLATES, null) ?: return emptyList()
        val list = mutableListOf<ThemeTemplate>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    ThemeTemplate(
                        id = obj.getString("id"),
                        displayName = obj.getString("displayName"),
                        isWallpaperBacked = obj.getBoolean("isWallpaperBacked"),
                        isLightBackground = obj.getBoolean("isLightBackground"),
                        backgroundColor = obj.getInt("backgroundColor"),
                        textPrimary = obj.getInt("textPrimary"),
                        textSecondary = obj.getInt("textSecondary"),
                        textMuted = obj.getInt("textMuted"),
                        accentColor = obj.getInt("accentColor"),
                        surfaceColor = obj.getInt("surfaceColor"),
                        iconTreatment = IconTreatment.fromName(obj.optString("iconTreatment")),
                        wallpaperPath = obj.optString("wallpaperPath", "").ifEmpty { null },
                        isBuiltIn = false
                    )
                )
            }
        }
        return list
    }

    private fun saveCustomThemes(prefs: SharedPreferences, list: List<ThemeTemplate>) {
        val arr = JSONArray()
        for (t in list) {
            val obj = JSONObject().apply {
                put("id", t.id)
                put("displayName", t.displayName)
                put("isWallpaperBacked", t.isWallpaperBacked)
                put("isLightBackground", t.isLightBackground)
                put("backgroundColor", t.backgroundColor)
                put("textPrimary", t.textPrimary)
                put("textSecondary", t.textSecondary)
                put("textMuted", t.textMuted)
                put("accentColor", t.accentColor)
                put("surfaceColor", t.surfaceColor)
                put("iconTreatment", t.iconTreatment.name)
                if (t.wallpaperPath != null) put("wallpaperPath", t.wallpaperPath)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_TEMPLATES, arr.toString()).apply()
    }
}
