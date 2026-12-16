package jp.amulab.glasslauncher.data

import android.content.Context
import jp.amulab.glasslauncher.model.LauncherSettings

/** 見た目設定の保存 (SharedPreferences)。 */
class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("glass_settings", Context.MODE_PRIVATE)

    fun load(): LauncherSettings {
        val d = LauncherSettings()
        return LauncherSettings(
            glassOpacity = prefs.getFloat("glassOpacity", d.glassOpacity),
            cornerRadius = prefs.getInt("cornerRadius", d.cornerRadius),
            accent = prefs.getLong("accent", d.accent),
            monochromeIcons = prefs.getBoolean("monochromeIcons", d.monochromeIcons),
            showLabels = prefs.getBoolean("showLabels", d.showLabels),
            showGrid = prefs.getBoolean("showGrid", d.showGrid),
        )
    }

    fun save(settings: LauncherSettings) {
        prefs.edit()
            .putFloat("glassOpacity", settings.glassOpacity)
            .putInt("cornerRadius", settings.cornerRadius)
            .putLong("accent", settings.accent)
            .putBoolean("monochromeIcons", settings.monochromeIcons)
            .putBoolean("showLabels", settings.showLabels)
            .putBoolean("showGrid", settings.showGrid)
            .apply()
    }
}
