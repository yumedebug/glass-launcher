package jp.amulab.glasslauncher.data

import android.content.Context
import jp.amulab.glasslauncher.model.LauncherSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    val current: LauncherSettings get() = _settings.value

    var seeded: Boolean
        get() = prefs.getBoolean(KEY_SEEDED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SEEDED, value).apply()
        }

    fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putFloat(KEY_CORNER, next.cornerRadius)
            .putInt(KEY_BLUR, next.blurRadius)
            .putFloat(KEY_OPACITY, next.opacity)
            .putInt(KEY_ACCENT, next.accentColor)
            .putBoolean(KEY_GRID, next.showGridInEdit)
            .putBoolean(KEY_MONO, next.monochromeIcons)
            .apply()
        _settings.value = next
    }

    private fun readSettings(): LauncherSettings = LauncherSettings(
        cornerRadius = prefs.getFloat(KEY_CORNER, 26f),
        blurRadius = prefs.getInt(KEY_BLUR, 24),
        opacity = prefs.getFloat(KEY_OPACITY, 0.58f),
        accentColor = prefs.getInt(KEY_ACCENT, 0xFFD6B45E.toInt()),
        showGridInEdit = prefs.getBoolean(KEY_GRID, true),
        monochromeIcons = prefs.getBoolean(KEY_MONO, false)
    )

    companion object {
        private const val PREFS = "glass_launcher_settings"
        private const val KEY_CORNER = "corner_radius"
        private const val KEY_BLUR = "blur_radius"
        private const val KEY_OPACITY = "opacity"
        private const val KEY_ACCENT = "accent"
        private const val KEY_GRID = "show_grid"
        private const val KEY_MONO = "monochrome"
        private const val KEY_SEEDED = "seeded_v1"
    }
}
