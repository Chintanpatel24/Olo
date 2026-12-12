package com.minimal.launcher

import android.content.Context
import android.content.SharedPreferences
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

object OloSettingsDialog {

    fun show(
        context: Context,
        prefs: SharedPreferences,
        currentCurveDp: Float,
        isDefaultLauncher: Boolean,
        onCurveChanged: (Float) -> Unit,
        onThemeSelected: (ThemeTemplate) -> Unit,
        onRequestDefaultLauncher: () -> Unit,
        onPickWallpaperImage: ((String?) -> Unit) -> Unit
    ) {
        val dp = context.resources.displayMetrics.density
        val pad = (18 * dp).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        // 1. A-Z Wave Curve Slider
        val curveLabel = TextView(context).apply {
            text = "A-Z Wave Curve: ${currentCurveDp.toInt()} dp"
            textSize = 15f
        }
        root.addView(curveLabel)

        val seekBar = SeekBar(context).apply {
            max = 52
            progress = currentCurveDp.toInt().coerceIn(0, 52)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    curveLabel.text = "A-Z Wave Curve: $value dp"
                    if (fromUser) onCurveChanged(value.toFloat())
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) = Unit
            })
        }
        root.addView(seekBar)

        // 2. Swipe-Left Theme Templates
        val templatesTitle = TextView(context).apply {
            text = "Swipe-Left Theme Templates (checked = in swipe cycle)"
            textSize = 14f
            setPadding(0, (16 * dp).toInt(), 0, (6 * dp).toInt())
        }
        root.addView(templatesTitle)

        val templatesContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(templatesContainer)

        fun populateTemplates(dialog: AlertDialog? = null) {
            templatesContainer.removeAllViews()
            val all = ThemeStore.getAllThemes(prefs)
            val enabledIds = ThemeStore.getSwipeThemeIds(prefs).toMutableSet()
            val currentId = ThemeStore.getSelectedTheme(prefs).id

            for (theme in all) {
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, (4 * dp).toInt(), 0, (4 * dp).toInt())
                }
                val cb = CheckBox(context).apply {
                    isChecked = enabledIds.contains(theme.id)
                    text = if (theme.id == currentId) "${theme.displayName} (active)" else theme.displayName
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    setOnCheckedChangeListener { _, checked ->
                        if (checked) enabledIds.add(theme.id) else enabledIds.remove(theme.id)
                        if (enabledIds.isNotEmpty()) {
                            ThemeStore.setSwipeThemeIds(prefs, enabledIds)
                        } else {
                            isChecked = true
                        }
                    }
                }
                val applyBtn = Button(context, null, android.R.attr.borderlessButtonStyle).apply {
                    text = "Use"
                    setOnClickListener {
                        ThemeStore.setSelectedTheme(prefs, theme.id)
                        onThemeSelected(theme)
                        dialog?.dismiss()
                    }
                }
                row.addView(cb)
                row.addView(applyBtn)
                templatesContainer.addView(row)
            }
        }

        val addTemplateBtn = Button(context).apply {
            text = "Add Custom Template"
            setOnClickListener {
                showCreateTemplateDialog(context, prefs, onPickWallpaperImage) { created ->
                    ThemeStore.setSelectedTheme(prefs, created.id)
                    onThemeSelected(created)
                    populateTemplates()
                }
            }
        }
        root.addView(addTemplateBtn)

        if (!isDefaultLauncher) {
            val defaultBtn = Button(context).apply {
                text = "Set Olo as Default Launcher"
                setOnClickListener { onRequestDefaultLauncher() }
            }
            root.addView(defaultBtn)
        }

        val scroll = ScrollView(context).apply { addView(root) }
        val dialog = AlertDialog.Builder(context)
            .setTitle("Olo Settings")
            .setView(scroll)
            .setPositiveButton(android.R.string.ok, null)
            .create()

        populateTemplates(dialog)
        dialog.show()
    }

    private fun showCreateTemplateDialog(
        context: Context,
        prefs: SharedPreferences,
        onPickWallpaperImage: ((String?) -> Unit) -> Unit,
        onCreated: (ThemeTemplate) -> Unit
    ) {
        val dp = context.resources.displayMetrics.density
        val pad = (18 * dp).toInt()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val nameInput = EditText(context).apply {
            hint = "Template name (e.g. Dusk)"
        }
        container.addView(nameInput)

        var selectedWallpaperPath: String? = null
        val wallpaperStatus = TextView(context).apply {
            text = "No image selected"
            textSize = 12f
            visibility = View.GONE
            setPadding(0, (4 * dp).toInt(), 0, (4 * dp).toInt())
        }
        val pickImageBtn = Button(context).apply {
            text = "Choose Wallpaper Image"
            visibility = View.GONE
            setOnClickListener {
                onPickWallpaperImage { path ->
                    if (path != null) {
                        selectedWallpaperPath = path
                        wallpaperStatus.text = "Wallpaper image selected"
                    }
                }
            }
        }

        val bgOptions = listOf(
            "System Wallpaper" to Triple(true, false, 0x00000000),
            "Custom Image" to Triple(true, false, 0x00000000),
            "OLED Black" to Triple(false, false, 0xFF09090B.toInt()),
            "Paper Light" to Triple(false, true, 0xFFF5F4F0.toInt()),
            "Deep Navy" to Triple(false, false, 0xFF0B1120.toInt()),
            "Deep Forest" to Triple(false, false, 0xFF101C16.toInt())
        )
        val bgSpinner = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, bgOptions.map { it.first })
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                    val isCustomImage = pos == 1
                    pickImageBtn.visibility = if (isCustomImage) View.VISIBLE else View.GONE
                    wallpaperStatus.visibility = if (isCustomImage) View.VISIBLE else View.GONE
                }
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
        container.addView(TextView(context).apply { text = "Background"; setPadding(0, (10 * dp).toInt(), 0, 0) })
        container.addView(bgSpinner)
        container.addView(pickImageBtn)
        container.addView(wallpaperStatus)

        val accentOptions = listOf(
            "White" to 0xFFFFFFFF.toInt(),
            "Charcoal" to 0xFF18181B.toInt(),
            "Sage" to 0xFFA7D7BE.toInt(),
            "Ice Blue" to 0xFF93C5FD.toInt(),
            "Amber" to 0xFFFDBA74.toInt(),
            "Rose" to 0xFFFDA4AF.toInt()
        )
        val accentSpinner = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, accentOptions.map { it.first })
        }
        container.addView(TextView(context).apply { text = "Accent & Icon Tint"; setPadding(0, (10 * dp).toInt(), 0, 0) })
        container.addView(accentSpinner)

        val iconTreatments = IconTreatment.entries
        val iconSpinner = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, iconTreatments.map { it.label })
        }
        container.addView(TextView(context).apply { text = "Icon Style"; setPadding(0, (10 * dp).toInt(), 0, 0) })
        container.addView(iconSpinner)

        AlertDialog.Builder(context)
            .setTitle("New Swipe Template")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val rawName = nameInput.text?.toString()?.trim().orEmpty()
                val name = rawName.ifEmpty { "Custom ${(System.currentTimeMillis() % 1000)}" }
                val bgIndex = bgSpinner.selectedItemPosition
                val (_, bgSpec) = bgOptions[bgIndex]
                val (_, accent) = accentOptions[accentSpinner.selectedItemPosition]
                val treatment = iconTreatments[iconSpinner.selectedItemPosition]
                val isLight = bgSpec.second
                val wpPath = if (bgIndex == 1) selectedWallpaperPath else null

                val template = ThemeTemplate(
                    id = "custom_${System.currentTimeMillis()}",
                    displayName = name,
                    isWallpaperBacked = bgSpec.first,
                    isLightBackground = isLight,
                    backgroundColor = bgSpec.third,
                    textPrimary = if (isLight) 0xFF18181B.toInt() else 0xFFFFFFFF.toInt(),
                    textSecondary = if (isLight) 0xFF52525B.toInt() else 0xCCFFFFFF.toInt(),
                    textMuted = if (isLight) 0xFF71717A.toInt() else 0x80FFFFFF.toInt(),
                    accentColor = accent,
                    surfaceColor = if (isLight) 0xFFE4E4E0.toInt() else 0xE61C1C1E.toInt(),
                    iconTreatment = treatment,
                    wallpaperPath = wpPath,
                    isBuiltIn = false
                )
                ThemeStore.addCustomTheme(prefs, template)
                onCreated(template)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
