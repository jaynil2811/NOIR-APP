package com.noir.habittracker.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.noir.habittracker.ui.AppIconOption
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.BuildConfig
import com.noir.habittracker.domain.backup.ImportMode
import com.noir.habittracker.domain.model.AccentPalette
import com.noir.habittracker.domain.model.AppFontStyle
import com.noir.habittracker.domain.model.ClockRegion
import com.noir.habittracker.domain.model.DigitalWatchStyle
import com.noir.habittracker.domain.model.HeroCardTheme
import com.noir.habittracker.domain.model.HeroPresetMode
import com.noir.habittracker.domain.model.HeroThemePreset
import com.noir.habittracker.domain.model.HomeHeaderMode
import com.noir.habittracker.domain.model.NoirSurfaceTheme
import com.noir.habittracker.domain.model.ProgressRingStyle
import com.noir.habittracker.domain.model.SeasonEffect
import com.noir.habittracker.ui.components.GlassCard
import com.noir.habittracker.ui.components.GlassDialog
import com.noir.habittracker.ui.components.GlassSurface
import com.noir.habittracker.ui.components.HeroEmblemMark
import com.noir.habittracker.ui.components.IndiaDigitalWatch
import com.noir.habittracker.ui.components.NoirProgressRing
import com.noir.habittracker.ui.components.NoirSectionHeader
import com.noir.habittracker.ui.components.ThemedHeroCard
import com.noir.habittracker.ui.components.rememberIndiaTime
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirRadii
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.fontFamilyFor

private enum class SettingsPicker {
    THEME, ACCENT, RING_STYLE, SEASON, FONT, HEADER_MODE, WATCH_STYLE, CARD_THEME, CLOCK_REGION, HERO_PRESET
}

private fun seasonIcon(season: SeasonEffect): ImageVector = when (season) {
    SeasonEffect.OFF -> Icons.Outlined.Block
    SeasonEffect.WINTER -> Icons.Outlined.AcUnit
    SeasonEffect.SUMMER -> Icons.Outlined.WbSunny
    SeasonEffect.RAIN -> Icons.Outlined.WaterDrop
    SeasonEffect.AUTUMN -> Icons.Outlined.Eco
}

private fun seasonTint(season: SeasonEffect): Color = when (season) {
    SeasonEffect.OFF -> Color(0xFF727883)
    SeasonEffect.WINTER -> Color(0xFFE6F4FF)
    SeasonEffect.SUMMER -> Color(0xFFFFD479)
    SeasonEffect.RAIN -> Color(0xFF8CC5FF)
    SeasonEffect.AUTUMN -> Color(0xFFFF9A5A)
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSelectTheme: (NoirSurfaceTheme) -> Unit,
    onSelectAccent: (AccentPalette) -> Unit,
    onSelectAppIcon: (AppIconOption) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSounds: (Boolean) -> Unit,
    onHomeTitleChange: (String) -> Unit,
    onSelectSeason: (SeasonEffect) -> Unit,
    onSelectRingStyle: (ProgressRingStyle) -> Unit,
    onSelectFont: (AppFontStyle) -> Unit,
    onSelectHeaderMode: (HomeHeaderMode) -> Unit,
    onSelectWatchStyle: (DigitalWatchStyle) -> Unit,
    onSelectCardTheme: (HeroCardTheme) -> Unit,
    onSelectClockRegion: (ClockRegion) -> Unit,
    onSelectHeroPresetMode: (HeroPresetMode) -> Unit,
    onSelectHeroPreset: (HeroThemePreset) -> Unit,
    onToggleGlobalReminders: (Boolean) -> Unit,
    onSelectBackupFolder: (Uri) -> Unit,
    onResetBackupFolder: () -> Unit,
    onExportJson: () -> Unit,
    onExportExcel: () -> Unit,
    onImportUriSelected: (Uri) -> Unit,
    onConfirmImport: (ImportMode) -> Unit,
    onDismissImport: () -> Unit,
    onResetApp: () -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val soundEngine = NoirTheme.soundEngine
    val soundsEnabled = NoirTheme.soundsEnabled
    val context = LocalContext.current

    var activePicker by remember { mutableStateOf<SettingsPicker?>(null) }
    var showAppIconPicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showTitleDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportUriSelected(uri)
    }

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            onSelectBackupFolder(uri)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column {
                    Text(
                        text = "Settings",
                        color = palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.8).sp
                    )
                    Spacer(Modifier.height(3.dp))
                    val habitsWord = if (state.habitCount == 1) "habit" else "habits"
                    val notesWord = if (state.notesCount == 1) "note" else "notes"
                    val checkInsWord = if (state.completionCount == 1) "check-in" else "check-ins"
                    Text(
                        text = "${state.habitCount} $habitsWord · ${state.notesCount} $notesWord · ${state.completionCount} $checkInsWord",
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 13.sp
                    )
                }
            }

            state.statusMessage?.let { msg ->
                item(key = "status_banner") {
                    val color = if (state.isErrorStatus) palette.error else palette.accent
                    GlassCard(
                        fillColor = color.copy(alpha = 0.16f),
                        accentBorder = color,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        onClick = onClearStatus
                    ) {
                        Text(
                            text = msg,
                            color = color,
                            fontFamily = NoirFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Live Appearance Preview with actual Card Theme + Aura Meter + Watch/Title
            item(key = "appearance_preview") {
                ThemedHeroCard(
                    theme = when {
                        state.preferences.isSportyTheme -> HeroCardTheme.MATTE_INK
                        state.preferences.activeHeroPreset != null -> state.preferences.activeHeroPreset!!.cardTheme
                        else -> state.preferences.heroCardTheme
                    },
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PREVIEW",
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            if (state.preferences.homeHeaderMode == HomeHeaderMode.WATCH) {
                                IndiaDigitalWatch(
                                    style = state.preferences.digitalWatchStyle,
                                    compact = true
                                )
                            } else {
                                Text(
                                    text = state.preferences.homeTitle,
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.5).sp
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${state.preferences.surfaceTheme.displayName} · ${state.preferences.progressRingStyle.displayName} · ${state.preferences.fontStyle.displayName}",
                                color = palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 12.sp
                            )
                            if (state.preferences.seasonEffect != SeasonEffect.OFF) {
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = seasonIcon(state.preferences.seasonEffect),
                                        contentDescription = null,
                                        tint = seasonTint(state.preferences.seasonEffect),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = state.preferences.seasonEffect.displayName,
                                        color = palette.accent,
                                        fontFamily = NoirFont,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        NoirProgressRing(
                            progress = 0.75f,
                            size = 78.dp,
                            strokeWidth = 6.dp,
                            accentColor = palette.accent,
                            style = state.preferences.progressRingStyle
                        )
                    }
                }
            }

            // App Theme Preset: Off | Sporty (minimal pitch-black, no images) | Hero
            item(key = "hero_presets") {
                val activePreset = state.preferences.activeHeroPreset
                val isSporty = state.preferences.isSportyTheme
                GlassCard(contentPadding = PaddingValues(18.dp)) {
                    NoirSectionHeader(title = "Theme Mode")
                    Spacer(Modifier.height(10.dp))

                    // Clean 3-way segmented mode switch: Off | Sporty | Hero
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        fillColor = palette.glassFill,
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HeroPresetMode.entries.forEach { mode ->
                                val selected = state.preferences.heroPresetMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selected) palette.accent else Color.Transparent)
                                        .clickable {
                                            soundEngine?.playToggle(soundsEnabled)
                                            onSelectHeroPresetMode(mode)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.displayName,
                                        color = if (selected) palette.onAccent else palette.textSecondary,
                                        fontFamily = NoirFont,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (isSporty) {
                        Spacer(Modifier.height(12.dp))
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            fillColor = Color(0xFF0A0A0C),
                            topBorderColor = Color(0xFFFC4C02).copy(alpha = 0.55f),
                            bottomBorderColor = Color(0x18FFFFFF),
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFFFC4C02)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Contrast,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sporty Black",
                                        color = palette.textPrimary,
                                        fontFamily = NoirFont,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Pure black · No images",
                                        color = palette.textSecondary,
                                        fontFamily = NoirFont,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    } else if (activePreset != null) {
                        Spacer(Modifier.height(12.dp))
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            fillColor = Color(activePreset.accentHex).copy(alpha = 0.12f),
                            topBorderColor = Color(activePreset.accentHex).copy(alpha = 0.55f),
                            bottomBorderColor = Color(0x12FFFFFF),
                            shadowElevation = 0.dp,
                            onClick = {
                                soundEngine?.playTick(soundsEnabled)
                                activePicker = SettingsPicker.HERO_PRESET
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeroEmblemMark(preset = activePreset, size = 32.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${activePreset.displayName}  ·  ${activePreset.universe}",
                                        color = palette.textPrimary,
                                        fontFamily = NoirFont,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = activePreset.universe,
                                        color = palette.textSecondary,
                                        fontFamily = NoirFont,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }

            // Sleek Dropdown Rows for Theme, Accent Swatch, Font, Aura Meter, Card Theme, Season, Clock Face
            item(key = "appearance_dropdowns") {
                GlassCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)) {
                    NoirSectionHeader(
                        title = "Appearance",
                        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                    )

                    val currentIcon = AppIconOption.fromKey(state.preferences.appIconKey)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                soundEngine?.playTick(soundsEnabled)
                                showAppIconPicker = true
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(currentIcon.previewResId),
                            contentDescription = currentIcon.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "App Icon",
                            color = palette.textPrimary,
                            fontFamily = NoirFont,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = currentIcon.displayName,
                            color = palette.textSecondary,
                            fontFamily = NoirFont,
                            fontSize = 12.5.sp
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    SettingsDivider()

                    SettingsDropdownRow(
                        icon = Icons.Outlined.Contrast,
                        title = "Surface Theme",
                        valueLabel = state.preferences.surfaceTheme.displayName,
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            activePicker = SettingsPicker.THEME
                        }
                    )
                    SettingsDivider()

                    SettingsDropdownRow(
                        icon = Icons.Outlined.ColorLens,
                        title = "Accent Color",
                        valueLabel = null,
                        valueDotColor = Color(state.preferences.accentPalette.primaryHex),
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            activePicker = SettingsPicker.ACCENT
                        }
                    )
                    SettingsDivider()

                    SettingsDropdownRow(
                        icon = Icons.Outlined.TextFields,
                        title = "Font",
                        valueLabel = state.preferences.fontStyle.displayName,
                        valueFontFamily = fontFamilyFor(state.preferences.fontStyle),
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            activePicker = SettingsPicker.FONT
                        }
                    )
                    SettingsDivider()

                    SettingsDropdownRow(
                        icon = Icons.Outlined.DonutLarge,
                        title = "Aura Meter",
                        valueLabel = (state.preferences.activeHeroPreset?.ringStyle ?: state.preferences.progressRingStyle).displayName,
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            activePicker = SettingsPicker.RING_STYLE
                        }
                    )
                    SettingsDivider()

                    SettingsDropdownRow(
                        icon = Icons.Outlined.Style,
                        title = "Card Theme",
                        valueLabel = state.preferences.heroCardTheme.displayName,
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            activePicker = SettingsPicker.CARD_THEME
                        }
                    )
                    SettingsDivider()

                    SettingsDropdownRow(
                        icon = seasonIcon(state.preferences.seasonEffect),
                        iconTint = seasonTint(state.preferences.seasonEffect),
                        title = "Season",
                        valueLabel = state.preferences.seasonEffect.displayName,
                        valueIcon = seasonIcon(state.preferences.seasonEffect),
                        valueIconTint = seasonTint(state.preferences.seasonEffect),
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            activePicker = SettingsPicker.SEASON
                        }
                    )
                    SettingsDivider()

                    SettingsDropdownRow(
                        icon = Icons.Outlined.Schedule,
                        title = "Home Header",
                        valueLabel = state.preferences.homeHeaderMode.displayName,
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            activePicker = SettingsPicker.HEADER_MODE
                        }
                    )
                    SettingsDivider()

                    if (state.preferences.homeHeaderMode == HomeHeaderMode.WATCH) {
                        SettingsDropdownRow(
                            icon = Icons.Outlined.Schedule,
                            title = "Clock Face",
                            valueLabel = state.preferences.digitalWatchStyle.displayName,
                            onClick = {
                                soundEngine?.playTick(soundsEnabled)
                                activePicker = SettingsPicker.WATCH_STYLE
                            }
                        )
                    } else {
                        SettingsActionRow(
                            icon = Icons.Outlined.Edit,
                            title = "Home Title",
                            subtitle = state.preferences.homeTitle,
                            onClick = {
                                soundEngine?.playTick(soundsEnabled)
                                showTitleDialog = true
                            }
                        )
                    }
                }
            }

            // Feel & Reminders
            item(key = "experience") {
                GlassCard(contentPadding = PaddingValues(18.dp)) {
                    NoirSectionHeader(title = "Feel & Reminders")
                    Spacer(Modifier.height(6.dp))

                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        title = "App Sounds",
                        checked = state.preferences.soundsEnabled,
                        onCheckedChange = { enabled ->
                            onToggleSounds(enabled)
                            if (enabled) soundEngine?.playComplete(true)
                        }
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        title = "Haptics",
                        checked = state.preferences.hapticFeedbackEnabled,
                        onCheckedChange = onToggleHaptics
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Reminders",
                        checked = state.preferences.remindersGlobalEnabled,
                        onCheckedChange = onToggleGlobalReminders
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Notification Settings",
                        subtitle = "Android permission & sound",
                        onClick = {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    )
                }
            }

            // Storage & Backup
            item(key = "storage") {
                GlassCard(contentPadding = PaddingValues(18.dp)) {
                    NoirSectionHeader(title = "Local Storage & Backup")
                    Spacer(Modifier.height(8.dp))

                    SettingsActionRow(
                        icon = Icons.Outlined.FolderOpen,
                        title = "Backup Folder",
                        subtitle = state.preferences.displayBackupLocation,
                        onClick = { folderLauncher.launch(null) }
                    )

                    if (!state.preferences.customBackupFolderUri.isNullOrBlank()) {
                        TextButton(
                            onClick = onResetBackupFolder,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                "Use default (Download/NOIR/)",
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.TableChart,
                        title = "Export Excel Dashboard (.xlsx)",
                        subtitle = "Styled single-sheet report",
                        onClick = onExportExcel
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.Download,
                        title = "Export Backup (JSON)",
                        subtitle = "Habits, history & notes",
                        onClick = onExportJson
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Outlined.Upload,
                        title = "Import Backup",
                        subtitle = "Restore from a JSON file",
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    )
                }
            }

            // Privacy
            item(key = "privacy") {
                GlassCard(contentPadding = PaddingValues(18.dp)) {
                    NoirSectionHeader(title = "Privacy")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Stored locally on this device. No account, no internet, no ads.",
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    SettingsDivider()
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "NOIR ${BuildConfig.VERSION_NAME}",
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            item(key = "danger") {
                GlassCard(
                    accentBorder = palette.error.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    SettingsActionRow(
                        icon = Icons.Outlined.DeleteForever,
                        iconTint = palette.error,
                        title = "Reset App Data",
                        titleColor = palette.error,
                        subtitle = "Delete all local habits & notes",
                        onClick = { showResetConfirm = true }
                    )
                }
            }

            // Small subtle bottom button for international users to change time & date zone
            item(key = "region_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassSurface(
                        shape = RoundedCornerShape(NoirRadii.Pill),
                        fillColor = palette.glassFill,
                        topBorderColor = palette.borderSubtle,
                        bottomBorderColor = Color(0x0AFFFFFF),
                        shadowElevation = 0.dp,
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            activePicker = SettingsPicker.CLOCK_REGION
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = "Region & Time Zone",
                                tint = palette.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${state.preferences.clockRegion.displayName} (${state.preferences.clockRegion.shortBadge})",
                                color = palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }

    // Crisp Glass Selection Dialogs for each Dropdown Row
    when (activePicker) {
        SettingsPicker.THEME -> {
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Surface Theme",
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoirSurfaceTheme.entries.forEach { theme ->
                            PickerOptionRow(
                                label = theme.displayName,
                                subtitle = null,
                                selected = state.preferences.surfaceTheme == theme,
                                dotColor = if (theme == NoirSurfaceTheme.AMOLED) Color(0xFF040506) else Color(0xFF1A1E26),
                                onClick = {
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectTheme(theme)
                                    activePicker = null
                                }
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.ACCENT -> {
            val rows = remember { AccentPalette.entries.chunked(6) }
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Accent Color",
                content = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                row.forEach { accent ->
                                    val selected = state.preferences.accentPalette == accent
                                    val swatchColor = Color(accent.primaryHex)
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (selected) {
                                                    Modifier.border(2.2.dp, Color.White, CircleShape)
                                                } else {
                                                    Modifier.border(1.dp, Color(0x30FFFFFF), CircleShape)
                                                }
                                            )
                                            .padding(if (selected) 3.dp else 0.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .clickable {
                                                soundEngine?.playComplete(soundsEnabled)
                                                onSelectAccent(accent)
                                                activePicker = null
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = Color(accent.onAccentHex),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.FONT -> {
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "App Font",
                content = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFontStyle.entries.forEach { style ->
                            val selected = state.preferences.fontStyle == style
                            val sampleFamily = fontFamilyFor(style)
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                fillColor = if (selected) palette.accent.copy(alpha = 0.16f) else palette.glassFill,
                                topBorderColor = if (selected) palette.accent else palette.borderSubtle,
                                bottomBorderColor = if (selected) palette.accent.copy(alpha = 0.25f) else palette.borderBottomRight,
                                shadowElevation = 0.dp,
                                onClick = {
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectFont(style)
                                    activePicker = null
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0x16FFFFFF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Aa",
                                            color = if (selected) palette.accent else palette.textPrimary,
                                            fontFamily = sampleFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = style.displayName,
                                            color = if (selected) palette.accent else palette.textPrimary,
                                            fontFamily = sampleFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.RING_STYLE -> {
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Aura Meter",
                content = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProgressRingStyle.entries.forEach { style ->
                            val selected = state.preferences.progressRingStyle == style
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                fillColor = if (selected) palette.accent.copy(alpha = 0.16f) else palette.glassFill,
                                topBorderColor = if (selected) palette.accent else palette.borderSubtle,
                                bottomBorderColor = if (selected) palette.accent.copy(alpha = 0.25f) else palette.borderBottomRight,
                                shadowElevation = 0.dp,
                                onClick = {
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectRingStyle(style)
                                    activePicker = null
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NoirProgressRing(
                                        progress = 0.72f,
                                        size = 46.dp,
                                        strokeWidth = 4.dp,
                                        accentColor = palette.accent,
                                        style = style,
                                        centerContent = {}
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = style.displayName,
                                            color = if (selected) palette.accent else palette.textPrimary,
                                            fontFamily = NoirFont,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.SEASON -> {
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Season Effect",
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SeasonEffect.entries.forEach { season ->
                            val tint = seasonTint(season)
                            val icon = seasonIcon(season)
                            val selected = state.preferences.seasonEffect == season
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                fillColor = if (selected) palette.accent.copy(alpha = 0.16f) else palette.glassFill,
                                topBorderColor = if (selected) palette.accent else palette.borderSubtle,
                                bottomBorderColor = if (selected) palette.accent.copy(alpha = 0.25f) else palette.borderBottomRight,
                                shadowElevation = 0.dp,
                                onClick = {
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectSeason(season)
                                    activePicker = null
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = season.displayName,
                                            tint = tint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = season.displayName,
                                            color = if (selected) palette.accent else palette.textPrimary,
                                            fontFamily = NoirFont,
                                            fontSize = 14.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.HEADER_MODE -> {
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Home Header",
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeHeaderMode.entries.forEach { mode ->
                            PickerOptionRow(
                                label = mode.displayName,
                                subtitle = null,
                                selected = state.preferences.homeHeaderMode == mode,
                                dotColor = if (mode == HomeHeaderMode.WATCH) palette.accent else Color(0xFF8A919E),
                                onClick = {
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectHeaderMode(mode)
                                    activePicker = null
                                }
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.WATCH_STYLE -> {
            val istNow = rememberIndiaTime()
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Clock Face · ${state.preferences.clockRegion.shortBadge}",
                content = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DigitalWatchStyle.entries.forEach { style ->
                            val selected = state.preferences.digitalWatchStyle == style
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                fillColor = if (selected) palette.accent.copy(alpha = 0.16f) else palette.glassFill,
                                topBorderColor = if (selected) palette.accent else palette.borderSubtle,
                                bottomBorderColor = if (selected) palette.accent.copy(alpha = 0.25f) else palette.borderBottomRight,
                                shadowElevation = 0.dp,
                                onClick = {
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectWatchStyle(style)
                                    activePicker = null
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = style.displayName,
                                            color = if (selected) palette.accent else palette.textPrimary,
                                            fontFamily = NoirFont,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    IndiaDigitalWatch(
                                        style = style,
                                        time = istNow,
                                        compact = true
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.CARD_THEME -> {
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Card Theme",
                content = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroCardTheme.entries.forEach { theme ->
                            val selected = state.preferences.heroCardTheme == theme
                            ThemedHeroCard(
                                theme = theme,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        soundEngine?.playComplete(soundsEnabled)
                                        onSelectCardTheme(theme)
                                        activePicker = null
                                    },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
                                accentHighlight = selected
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = theme.displayName,
                                            color = if (selected) palette.accent else palette.textPrimary,
                                            fontFamily = NoirFont,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.CLOCK_REGION -> {
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Region & Time Zone",
                content = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClockRegion.entries.forEach { region ->
                            val selected = state.preferences.clockRegion == region
                            PickerOptionRow(
                                label = "${region.displayName}  ·  ${region.shortBadge}",
                                subtitle = if (region == ClockRegion.DEVICE) "Follows phone settings" else region.zoneId,
                                selected = selected,
                                dotColor = if (selected) palette.accent else Color(0xFF4F5663),
                                onClick = {
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectClockRegion(region)
                                    activePicker = null
                                }
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        SettingsPicker.HERO_PRESET -> {
            GlassDialog(
                onDismissRequest = { activePicker = null },
                title = "Hero Theme Presets",
                content = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroThemePreset.entries.forEach { preset ->
                            val selected = state.preferences.heroThemePreset == preset &&
                                state.preferences.heroPresetMode == HeroPresetMode.SPECIFIC
                            val pAccent = Color(preset.accentHex)
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(15.dp),
                                fillColor = if (selected) pAccent.copy(alpha = 0.16f) else palette.glassFill,
                                topBorderColor = if (selected) pAccent else Color(preset.auroraHex).copy(alpha = 0.45f),
                                bottomBorderColor = Color(0x10FFFFFF),
                                shadowElevation = 0.dp,
                                onClick = {
                                    soundEngine?.playComplete(soundsEnabled)
                                    onSelectHeroPreset(preset)
                                    onSelectHeroPresetMode(HeroPresetMode.SPECIFIC)
                                    activePicker = null
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Color(preset.bgHex))
                                            .border(1.dp, pAccent.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        HeroEmblemMark(preset = preset, size = 24.dp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.displayName,
                                            color = if (selected) pAccent else palette.textPrimary,
                                            fontFamily = NoirFont,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = preset.universe,
                                            color = palette.textMuted,
                                            fontFamily = NoirFont,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, "Selected", tint = pAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { activePicker = null }) {
                        Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                    }
                }
            )
        }

        null -> Unit
    }

    state.pendingImportPayload?.let { payload ->
        GlassDialog(
            onDismissRequest = onDismissImport,
            title = "Import Backup",
            content = {
                Text(
                    "${payload.habits.size} habits, ${payload.completions.size} check-ins, ${payload.notes.size} notes.",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 13.5.sp
                )
                Spacer(Modifier.height(10.dp))
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { onConfirmImport(ImportMode.MERGE_SKIP_DUPLICATES) }) {
                        Text("Merge (Keep Existing)", color = palette.accent, fontFamily = NoirFont, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { onConfirmImport(ImportMode.MERGE_UPDATE_DUPLICATES) }) {
                        Text("Merge & Update", color = palette.textPrimary, fontFamily = NoirFont)
                    }
                    TextButton(onClick = { onConfirmImport(ImportMode.REPLACE_ALL) }) {
                        Text("Replace All", color = palette.error, fontFamily = NoirFont)
                    }
                }
            },
            actions = {
                TextButton(onClick = onDismissImport) {
                    Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
                }
            }
        )
    }

    if (showAppIconPicker) {
        val selectedIcon = AppIconOption.fromKey(state.preferences.appIconKey)
        GlassDialog(
            onDismissRequest = { showAppIconPicker = false },
            title = "App Icon (${AppIconOption.entries.size})",
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconOption.entries.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { option ->
                                val isSelected = option == selectedIcon
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            soundEngine?.playComplete(soundsEnabled)
                                            onSelectAppIcon(option)
                                            showAppIconPicker = false
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(70.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) palette.accent else palette.borderSubtle,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                    ) {
                                        Image(
                                            painter = painterResource(option.previewResId),
                                            contentDescription = option.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = palette.onAccent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = option.displayName,
                                        color = if (isSelected) palette.accent else palette.textSecondary,
                                        fontFamily = NoirFont,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            actions = {
                TextButton(onClick = { showAppIconPicker = false }) {
                    Text("Close", color = palette.textSecondary, fontFamily = NoirFont)
                }
            }
        )
    }

    if (showTitleDialog) {
        var draft by remember(state.preferences.homeTitle) { mutableStateOf(state.preferences.homeTitle) }
        GlassDialog(
            onDismissRequest = { showTitleDialog = false },
            title = "Home Title",
            content = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 24) draft = it },
                    placeholder = { Text("e.g., My Day, Focus, Daily") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accent,
                        focusedContainerColor = palette.glassSurface,
                        unfocusedContainerColor = palette.glassSurface
                    )
                )
            },
            actions = {
                TextButton(onClick = { showTitleDialog = false }) {
                    Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
                }
                TextButton(
                    onClick = {
                        onHomeTitleChange(draft)
                        showTitleDialog = false
                    }
                ) {
                    Text("Save", color = palette.accent, fontFamily = NoirFont, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showResetConfirm) {
        GlassDialog(
            onDismissRequest = { showResetConfirm = false },
            title = "Reset all data?",
            content = {
                Text(
                    "This deletes every habit, check-in, and note stored on this phone.",
                    color = palette.textSecondary,
                    fontFamily = NoirFont,
                    fontSize = 13.5.sp
                )
            },
            actions = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = palette.textSecondary, fontFamily = NoirFont)
                }
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetApp()
                    }
                ) {
                    Text("Reset", color = palette.error, fontFamily = NoirFont, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun SettingsDropdownRow(
    icon: ImageVector,
    title: String,
    valueLabel: String?,
    onClick: () -> Unit,
    iconTint: Color? = null,
    valueDotColor: Color? = null,
    valueIcon: ImageVector? = null,
    valueIconTint: Color? = null,
    valueFontFamily: androidx.compose.ui.text.font.FontFamily? = null
) {
    val palette = NoirTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoirRadii.Control))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = iconTint ?: palette.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = palette.textPrimary,
            fontFamily = NoirFont,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        GlassSurface(
            shape = RoundedCornerShape(NoirRadii.Pill),
            fillColor = palette.glassFillStrong,
            topBorderColor = palette.borderTopLeft,
            bottomBorderColor = palette.borderBottomRight,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (valueDotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(if (valueLabel == null) 16.dp else 10.dp)
                            .clip(CircleShape)
                            .background(valueDotColor)
                            .border(0.9.dp, Color(0x50FFFFFF), CircleShape)
                    )
                }
                if (valueIcon != null) {
                    Icon(
                        imageVector = valueIcon,
                        contentDescription = null,
                        tint = valueIconTint ?: palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (valueLabel != null) {
                    Text(
                        text = valueLabel,
                        color = palette.textPrimary,
                        fontFamily = valueFontFamily ?: NoirFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun PickerOptionRow(
    label: String,
    subtitle: String?,
    selected: Boolean,
    dotColor: Color,
    onClick: () -> Unit
) {
    val palette = NoirTheme.palette
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        fillColor = if (selected) palette.accent.copy(alpha = 0.16f) else palette.glassFill,
        topBorderColor = if (selected) palette.accent else palette.borderSubtle,
        bottomBorderColor = if (selected) palette.accent.copy(alpha = 0.25f) else palette.borderBottomRight,
        shadowElevation = 0.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, Color(0x40FFFFFF), CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = if (selected) palette.accent else palette.textPrimary,
                    fontFamily = NoirFont,
                    fontSize = 14.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = palette.textMuted,
                        fontFamily = NoirFont,
                        fontSize = 11.5.sp
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = NoirTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = palette.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = palette.textPrimary,
            fontFamily = NoirFont,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.glassFillStrong
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    iconTint: Color = NoirTheme.palette.accent,
    titleColor: Color = NoirTheme.palette.textPrimary
) {
    val palette = NoirTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoirRadii.Control))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = titleColor, fontFamily = NoirFont, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = palette.textMuted, fontFamily = NoirFont, fontSize = 12.sp)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(NoirTheme.palette.divider)
    )
}
