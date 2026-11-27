package com.calmlauncher.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.calmlauncher.data.model.AnimationSpeed
import com.calmlauncher.data.model.FontSizeOption
import com.calmlauncher.data.model.GlassStyle
import com.calmlauncher.data.model.IconShape
import com.calmlauncher.data.model.IconSize
import com.calmlauncher.data.model.IconStyle
import com.calmlauncher.data.model.LauncherPreset
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.data.model.RowSpacing
import com.calmlauncher.data.model.ScrollerSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "calm_launcher_settings")

class SettingsDataStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val settingsKey = stringPreferencesKey("launcher_settings_json")

    val settingsFlow: Flow<LauncherSettings> = context.dataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs ->
            val raw = prefs[settingsKey]
            if (raw.isNullOrBlank()) {
                LauncherSettings()
            } else {
                runCatching { json.decodeFromString<LauncherSettings>(raw) }
                    .getOrDefault(LauncherSettings())
            }
        }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        context.dataStore.edit { prefs ->
            val current = prefs[settingsKey]?.let { raw ->
                runCatching { json.decodeFromString<LauncherSettings>(raw) }.getOrNull()
            } ?: LauncherSettings()
            val updated = transform(current)
            prefs[settingsKey] = json.encodeToString(updated)
        }
    }

    suspend fun applyPreset(preset: LauncherPreset) {
        update { current ->
            when (preset) {
                LauncherPreset.MINIMAL -> current.copy(
                    hideIcons = true,
                    showSectionLetters = false,
                    rowSpacing = RowSpacing.COMPACT,
                    fontSize = FontSizeOption.SMALL,
                    glassStyle = GlassStyle.CLEAR,
                    glassBlurRadius = 10,
                    showNotificationDots = false
                )
                LauncherPreset.CLASSIC -> current.copy(
                    hideIcons = false,
                    showSectionLetters = true,
                    rowSpacing = RowSpacing.NORMAL,
                    fontSize = FontSizeOption.SMALL,
                    iconStyle = IconStyle.TINTED,
                    iconShape = IconShape.ROUNDED_SQUARE,
                    iconSize = IconSize.SMALL,
                    glassStyle = GlassStyle.TINTED,
                    glassBlurRadius = 14,
                    glassTintPercent = 38,
                    showNotificationDots = true,
                    scrollerSize = ScrollerSize.MEDIUM,
                    scrollerAnimationSpeed = AnimationSpeed.NORMAL
                )
                LauncherPreset.FOCUS -> current.copy(
                    hideIcons = false,
                    showSectionLetters = true,
                    rowSpacing = RowSpacing.NORMAL,
                    iconStyle = IconStyle.MONO,
                    glassStyle = GlassStyle.SOLID,
                    showNotificationDots = false,
                    showScreenTime = true
                )
                LauncherPreset.POWER_USER -> current.copy(
                    hideIcons = false,
                    showSectionLetters = true,
                    rowSpacing = RowSpacing.ROOMY,
                    fontSize = FontSizeOption.MEDIUM,
                    iconSize = IconSize.MEDIUM,
                    glassStyle = GlassStyle.TINTED,
                    glassBlurRadius = 18,
                    glassTintPercent = 45,
                    showNotificationDots = true,
                    scrollerSize = ScrollerSize.LARGE,
                    scrollerAnimationSpeed = AnimationSpeed.SNAPPY,
                    advancedSettingsVisible = true
                )
            }
        }
    }

    suspend fun resetToDefaults(keepSetupCompleted: Boolean = true) {
        update { current ->
            LauncherSettings(setupCompleted = if (keepSetupCompleted) current.setupCompleted else false)
        }
    }

    fun exportJson(settings: LauncherSettings): String = json.encodeToString(settings)

    suspend fun importJson(rawJson: String): Result<LauncherSettings> = runCatching {
        val parsed = json.decodeFromString<LauncherSettings>(rawJson)
        update { parsed.copy(setupCompleted = true) }
        parsed
    }
}
