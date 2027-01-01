package com.noir.habittracker.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.noir.habittracker.domain.model.AccentPalette
import com.noir.habittracker.domain.model.NoirSurfaceTheme
import com.noir.habittracker.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.noirDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "noir_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SURFACE_THEME = stringPreferencesKey("surface_theme")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val SOUNDS_ENABLED = booleanPreferencesKey("sounds_enabled")
        val REMINDERS_GLOBAL_ENABLED = booleanPreferencesKey("reminders_global_enabled")
        val SEEDED_INITIAL_DATA = booleanPreferencesKey("seeded_initial_data")
        val HOME_TITLE = stringPreferencesKey("home_title")
        val SEASON_EFFECT = stringPreferencesKey("season_effect")
        val PROGRESS_RING_STYLE = stringPreferencesKey("progress_ring_style")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val HOME_HEADER_MODE = stringPreferencesKey("home_header_mode")
        val DIGITAL_WATCH_STYLE = stringPreferencesKey("digital_watch_style")
        val HERO_CARD_THEME = stringPreferencesKey("hero_card_theme")
        val CLOCK_REGION = stringPreferencesKey("clock_region")
        val HERO_PRESET_MODE = stringPreferencesKey("hero_preset_mode")
        val HERO_THEME_PRESET = stringPreferencesKey("hero_theme_preset")
        val RUN_LAYOUT_MODE = stringPreferencesKey("run_layout_mode")
        val RUN_VISUAL_STYLE = stringPreferencesKey("run_visual_style")
        val RUN_UI_THEME = stringPreferencesKey("run_ui_theme")
        val RUN_TIMER_ON_STOP = stringPreferencesKey("run_timer_on_stop")
        val APP_ICON_KEY = stringPreferencesKey("app_icon_key")
        val RUNNER_NAME = stringPreferencesKey("runner_name")
        val RUNNER_AGE = intPreferencesKey("runner_age")
        val RUNNER_GENDER = stringPreferencesKey("runner_gender")
        val RUNNER_HEIGHT_CM = intPreferencesKey("runner_height_cm")
        val RUNNER_WEIGHT_KG = floatPreferencesKey("runner_weight_kg")
        val RUNNER_PROFILE_CONFIGURED = booleanPreferencesKey("runner_profile_configured")
        val CUSTOM_BACKUP_URI = stringPreferencesKey("custom_backup_folder_uri")
        val CUSTOM_BACKUP_LABEL = stringPreferencesKey("custom_backup_folder_label")
    }

    val preferences: Flow<UserPreferences> = context.noirDataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs ->
            UserPreferences(
                surfaceTheme = NoirSurfaceTheme.fromKey(prefs[Keys.SURFACE_THEME]),
                accentPalette = AccentPalette.fromKey(prefs[Keys.ACCENT_PALETTE]),
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
                soundsEnabled = prefs[Keys.SOUNDS_ENABLED] ?: true,
                remindersGlobalEnabled = prefs[Keys.REMINDERS_GLOBAL_ENABLED] ?: true,
                seededInitialData = prefs[Keys.SEEDED_INITIAL_DATA] ?: false,
                homeTitle = prefs[Keys.HOME_TITLE]?.takeIf { it.isNotBlank() } ?: "My Day",
                seasonEffect = prefs[Keys.SEASON_EFFECT]
                    ?.let { com.noir.habittracker.domain.model.SeasonEffect.fromKey(it) }
                    ?: com.noir.habittracker.domain.model.currentIndiaSeason(),
                progressRingStyle = com.noir.habittracker.domain.model.ProgressRingStyle.fromKey(prefs[Keys.PROGRESS_RING_STYLE]),
                fontStyle = com.noir.habittracker.domain.model.AppFontStyle.fromKey(prefs[Keys.FONT_STYLE]),
                homeHeaderMode = com.noir.habittracker.domain.model.HomeHeaderMode.fromKey(prefs[Keys.HOME_HEADER_MODE]),
                digitalWatchStyle = com.noir.habittracker.domain.model.DigitalWatchStyle.fromKey(prefs[Keys.DIGITAL_WATCH_STYLE]),
                heroCardTheme = com.noir.habittracker.domain.model.HeroCardTheme.fromKey(prefs[Keys.HERO_CARD_THEME]),
                clockRegion = com.noir.habittracker.domain.model.ClockRegion.fromKey(prefs[Keys.CLOCK_REGION]),
                heroPresetMode = com.noir.habittracker.domain.model.HeroPresetMode.fromKey(prefs[Keys.HERO_PRESET_MODE]),
                heroThemePreset = com.noir.habittracker.domain.model.HeroThemePreset.fromKey(prefs[Keys.HERO_THEME_PRESET]),
                runLayoutMode = com.noir.habittracker.domain.model.RunLayoutMode.fromKey(prefs[Keys.RUN_LAYOUT_MODE]),
                runVisualStyle = com.noir.habittracker.domain.model.RunVisualStyle.fromKey(prefs[Keys.RUN_VISUAL_STYLE]),
                runUiTheme = com.noir.habittracker.domain.model.RunUiTheme.fromKey(prefs[Keys.RUN_UI_THEME]),
                runTimerOnStop = com.noir.habittracker.domain.model.RunTimerOnStop.fromKey(prefs[Keys.RUN_TIMER_ON_STOP]),
                appIconKey = prefs[Keys.APP_ICON_KEY]?.takeIf { it.isNotBlank() } ?: "mountain_sun",
                runnerProfile = com.noir.habittracker.domain.model.RunnerProfile(
                    name = prefs[Keys.RUNNER_NAME].orEmpty(),
                    age = (prefs[Keys.RUNNER_AGE] ?: 25).coerceIn(10, 100),
                    gender = com.noir.habittracker.domain.model.RunnerGender.fromKey(prefs[Keys.RUNNER_GENDER]),
                    heightCm = (prefs[Keys.RUNNER_HEIGHT_CM] ?: 170).coerceIn(100, 230),
                    weightKg = (prefs[Keys.RUNNER_WEIGHT_KG] ?: 70f).coerceIn(25f, 220f),
                    isConfigured = prefs[Keys.RUNNER_PROFILE_CONFIGURED] ?: false
                ),
                customBackupFolderUri = prefs[Keys.CUSTOM_BACKUP_URI],
                customBackupFolderLabel = prefs[Keys.CUSTOM_BACKUP_LABEL]
            )
        }

    suspend fun setSurfaceTheme(theme: NoirSurfaceTheme) {
        context.noirDataStore.edit { it[Keys.SURFACE_THEME] = theme.key }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.noirDataStore.edit { it[Keys.ACCENT_PALETTE] = palette.key }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.noirDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setSoundsEnabled(enabled: Boolean) {
        context.noirDataStore.edit { it[Keys.SOUNDS_ENABLED] = enabled }
    }

    suspend fun setHomeTitle(title: String) {
        val cleaned = title.trim().ifEmpty { "My Day" }.take(24)
        context.noirDataStore.edit { it[Keys.HOME_TITLE] = cleaned }
    }

    suspend fun setSeasonEffect(season: com.noir.habittracker.domain.model.SeasonEffect) {
        context.noirDataStore.edit { it[Keys.SEASON_EFFECT] = season.key }
    }

    suspend fun setProgressRingStyle(style: com.noir.habittracker.domain.model.ProgressRingStyle) {
        context.noirDataStore.edit { it[Keys.PROGRESS_RING_STYLE] = style.key }
    }

    suspend fun setFontStyle(style: com.noir.habittracker.domain.model.AppFontStyle) {
        context.noirDataStore.edit { it[Keys.FONT_STYLE] = style.key }
    }

    suspend fun setHomeHeaderMode(mode: com.noir.habittracker.domain.model.HomeHeaderMode) {
        context.noirDataStore.edit { it[Keys.HOME_HEADER_MODE] = mode.key }
    }

    suspend fun setDigitalWatchStyle(style: com.noir.habittracker.domain.model.DigitalWatchStyle) {
        context.noirDataStore.edit { it[Keys.DIGITAL_WATCH_STYLE] = style.key }
    }

    suspend fun setHeroCardTheme(theme: com.noir.habittracker.domain.model.HeroCardTheme) {
        context.noirDataStore.edit { it[Keys.HERO_CARD_THEME] = theme.key }
    }

    suspend fun setClockRegion(region: com.noir.habittracker.domain.model.ClockRegion) {
        context.noirDataStore.edit { it[Keys.CLOCK_REGION] = region.key }
    }

    suspend fun setHeroPresetMode(mode: com.noir.habittracker.domain.model.HeroPresetMode) {
        context.noirDataStore.edit { it[Keys.HERO_PRESET_MODE] = mode.key }
    }

    suspend fun setHeroThemePreset(preset: com.noir.habittracker.domain.model.HeroThemePreset) {
        context.noirDataStore.edit { it[Keys.HERO_THEME_PRESET] = preset.key }
    }

    suspend fun setRunLayoutMode(mode: com.noir.habittracker.domain.model.RunLayoutMode) {
        context.noirDataStore.edit { it[Keys.RUN_LAYOUT_MODE] = mode.key }
    }

    suspend fun setRunVisualStyle(style: com.noir.habittracker.domain.model.RunVisualStyle) {
        context.noirDataStore.edit { it[Keys.RUN_VISUAL_STYLE] = style.key }
    }

    suspend fun setRunUiTheme(theme: com.noir.habittracker.domain.model.RunUiTheme) {
        context.noirDataStore.edit { it[Keys.RUN_UI_THEME] = theme.key }
    }

    suspend fun setRunTimerOnStop(mode: com.noir.habittracker.domain.model.RunTimerOnStop) {
        context.noirDataStore.edit { it[Keys.RUN_TIMER_ON_STOP] = mode.key }
    }

    suspend fun setAppIconKey(key: String) {
        context.noirDataStore.edit { it[Keys.APP_ICON_KEY] = key }
    }

    suspend fun setRunnerProfile(profile: com.noir.habittracker.domain.model.RunnerProfile) {
        context.noirDataStore.edit {
            it[Keys.RUNNER_NAME] = profile.name.trim().take(32)
            it[Keys.RUNNER_AGE] = profile.age.coerceIn(10, 100)
            it[Keys.RUNNER_GENDER] = profile.gender.key
            it[Keys.RUNNER_HEIGHT_CM] = profile.heightCm.coerceIn(100, 230)
            it[Keys.RUNNER_WEIGHT_KG] = profile.weightKg.coerceIn(25f, 220f)
            it[Keys.RUNNER_PROFILE_CONFIGURED] = true
        }
    }

    suspend fun setRemindersGlobalEnabled(enabled: Boolean) {
        context.noirDataStore.edit { it[Keys.REMINDERS_GLOBAL_ENABLED] = enabled }
    }

    suspend fun setCustomBackupFolder(uriString: String?, label: String?) {
        context.noirDataStore.edit {
            if (uriString.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_BACKUP_URI)
                it.remove(Keys.CUSTOM_BACKUP_LABEL)
            } else {
                it[Keys.CUSTOM_BACKUP_URI] = uriString
                it[Keys.CUSTOM_BACKUP_LABEL] = label.orEmpty()
            }
        }
    }

    suspend fun markSeeded() {
        context.noirDataStore.edit { it[Keys.SEEDED_INITIAL_DATA] = true }
    }

    suspend fun applyPreferences(prefs: UserPreferences) {
        context.noirDataStore.edit {
            it[Keys.SURFACE_THEME] = prefs.surfaceTheme.key
            it[Keys.ACCENT_PALETTE] = prefs.accentPalette.key
            it[Keys.HAPTIC_ENABLED] = prefs.hapticFeedbackEnabled
            it[Keys.SOUNDS_ENABLED] = prefs.soundsEnabled
            it[Keys.REMINDERS_GLOBAL_ENABLED] = prefs.remindersGlobalEnabled
        }
    }

    suspend fun resetPreferencesKeepSeeded() {
        context.noirDataStore.edit {
            it.clear()
            it[Keys.SEEDED_INITIAL_DATA] = true
        }
    }
}
