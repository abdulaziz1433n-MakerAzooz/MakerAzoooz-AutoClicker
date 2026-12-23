package com.makerazoooz.autoclicker.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.makerazoooz.autoclicker.data.model.AppSettings
import com.makerazoooz.autoclicker.data.model.ScriptStep
import com.makerazoooz.autoclicker.data.model.ThemeMode
import com.makerazoooz.autoclicker.data.model.TimerConfig
import com.makerazoooz.autoclicker.data.model.TimerMode
import com.makerazoooz.autoclicker.data.model.WidgetPosition
import com.makerazoooz.autoclicker.data.model.WidgetStyle
import com.makerazoooz.autoclicker.data.model.WidgetType
import com.makerazoooz.autoclicker.data.script.ScriptSerializer

/**
 * Lightweight, reliable local persistence layer backed by SharedPreferences.
 * Stores widget styles, saved (x, y) overlay positions, timer settings, scripts, and app preferences.
 */
class AppPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadWidgetStyle(type: WidgetType): WidgetStyle {
        val prefix = type.name.lowercase()
        val defaultStyle = if (type == WidgetType.CIRCLE) {
            WidgetStyle.defaultCircle
        } else {
            WidgetStyle.defaultSquare
        }

        return WidgetStyle(
            type = type,
            sizeDp = prefs.getFloat("${prefix}_size", defaultStyle.sizeDp).coerceIn(44f, 132f),
            fillColorHex = prefs.getLong("${prefix}_fill", defaultStyle.fillColorHex),
            borderColorHex = prefs.getLong("${prefix}_border", defaultStyle.borderColorHex),
            alpha = prefs.getFloat("${prefix}_alpha", defaultStyle.alpha).coerceIn(0.25f, 1f),
            borderWidthDp = prefs.getFloat("${prefix}_border_width", defaultStyle.borderWidthDp)
                .coerceIn(0f, 10f),
            cornerRadiusDp = prefs.getFloat("${prefix}_corner", defaultStyle.cornerRadiusDp)
                .coerceIn(0f, 100f),
            showCrosshair = prefs.getBoolean("${prefix}_crosshair", defaultStyle.showCrosshair),
            showGlow = prefs.getBoolean("${prefix}_glow", defaultStyle.showGlow),
            showLabel = prefs.getBoolean("${prefix}_show_label", defaultStyle.showLabel),
            labelText = prefs.getString("${prefix}_label", defaultStyle.labelText)
                ?: defaultStyle.labelText,
        )
    }

    fun saveWidgetStyle(style: WidgetStyle) {
        val prefix = style.type.name.lowercase()
        prefs.edit()
            .putFloat("${prefix}_size", style.sizeDp)
            .putLong("${prefix}_fill", style.fillColorHex)
            .putLong("${prefix}_border", style.borderColorHex)
            .putFloat("${prefix}_alpha", style.alpha)
            .putFloat("${prefix}_border_width", style.borderWidthDp)
            .putFloat("${prefix}_corner", style.cornerRadiusDp)
            .putBoolean("${prefix}_crosshair", style.showCrosshair)
            .putBoolean("${prefix}_glow", style.showGlow)
            .putBoolean("${prefix}_show_label", style.showLabel)
            .putString("${prefix}_label", style.labelText.take(4))
            .apply()
    }

    fun loadWidgetPosition(type: WidgetType): WidgetPosition {
        val prefix = type.name.lowercase()
        val defaultX = 64
        val defaultY = if (type == WidgetType.CIRCLE) 260 else 470
        return WidgetPosition(
            x = prefs.getInt("${prefix}_pos_x", defaultX),
            y = prefs.getInt("${prefix}_pos_y", defaultY),
        )
    }

    fun saveWidgetPosition(type: WidgetType, position: WidgetPosition) {
        val prefix = type.name.lowercase()
        prefs.edit()
            .putInt("${prefix}_pos_x", position.x)
            .putInt("${prefix}_pos_y", position.y)
            .apply()
    }

    fun resetPositions() {
        prefs.edit()
            .remove("circle_pos_x")
            .remove("circle_pos_y")
            .remove("square_pos_x")
            .remove("square_pos_y")
            .apply()
    }

    fun loadTimerConfig(): TimerConfig {
        val modeName = prefs.getString("timer_mode", TimerMode.COUNTDOWN.name)
        val mode = TimerMode.entries.firstOrNull { it.name == modeName } ?: TimerMode.COUNTDOWN
        return TimerConfig(
            hours = prefs.getInt("timer_hours", 0).coerceIn(0, 99),
            minutes = prefs.getInt("timer_minutes", 0).coerceIn(0, 59),
            seconds = prefs.getInt("timer_seconds", 10).coerceIn(0, 59),
            millis = prefs.getInt("timer_millis", 0).coerceIn(0, 999),
            mode = mode,
            showMilliseconds = prefs.getBoolean("timer_show_ms", true),
            repeatEnabled = prefs.getBoolean("timer_repeat", false),
        )
    }

    fun saveTimerConfig(config: TimerConfig) {
        prefs.edit()
            .putInt("timer_hours", config.hours.coerceIn(0, 99))
            .putInt("timer_minutes", config.minutes.coerceIn(0, 59))
            .putInt("timer_seconds", config.seconds.coerceIn(0, 59))
            .putInt("timer_millis", config.millis.coerceIn(0, 999))
            .putString("timer_mode", config.mode.name)
            .putBoolean("timer_show_ms", config.showMilliseconds)
            .putBoolean("timer_repeat", config.repeatEnabled)
            .apply()
    }

    fun loadSettings(): AppSettings {
        val themeName = prefs.getString("theme_mode", ThemeMode.DARK.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
        return AppSettings(
            themeMode = themeMode,
            snapToEdge = prefs.getBoolean("snap_to_edge", true),
            lockWidgetPositions = prefs.getBoolean("lock_positions", false),
            hapticFeedback = prefs.getBoolean("haptic_feedback", true),
            autoOpenPanelOnStart = prefs.getBoolean("auto_open_panel", false),
            powerSavingUpdates = prefs.getBoolean("power_saving_updates", true),
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("theme_mode", settings.themeMode.name)
            .putBoolean("snap_to_edge", settings.snapToEdge)
            .putBoolean("lock_positions", settings.lockWidgetPositions)
            .putBoolean("haptic_feedback", settings.hapticFeedback)
            .putBoolean("auto_open_panel", settings.autoOpenPanelOnStart)
            .putBoolean("power_saving_updates", settings.powerSavingUpdates)
            .apply()
    }

    fun loadScripts(): List<ScriptStep> {
        val hasSaved = prefs.contains("scripts_json")
        if (!hasSaved) {
            return ScriptSerializer.defaultSteps()
        }
        val raw = prefs.getString("scripts_json", "") ?: ""
        return ScriptSerializer.fromJson(raw).getOrElse { ScriptSerializer.defaultSteps() }
    }

    fun saveScripts(steps: List<ScriptStep>) {
        val json = ScriptSerializer.toJson(steps)
        prefs.edit().putString("scripts_json", json).apply()
    }

    fun resetAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val PREFS_NAME = "makerazoooz_prefs"
    }
}
