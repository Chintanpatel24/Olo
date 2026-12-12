package com.minimal.launcher

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView

enum class IconTreatment {
    ORIGINAL,
    MONOCHROME,
    TINTED,
    DOT
}

enum class OloTheme(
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
    val iconTreatment: IconTreatment
) {
    WALLPAPER(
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
    OBSIDIAN(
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
    PAPER(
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
    SAGE(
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
    MIDNIGHT(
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
    AMBER(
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
    DOTS(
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
    );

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

    companion object {
        fun fromId(id: String?): OloTheme = entries.firstOrNull { it.id == id } ?: WALLPAPER
    }
}
