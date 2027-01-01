package com.noir.habittracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.noir.habittracker.audio.NoirSoundEngine
import com.noir.habittracker.domain.model.AccentPalette
import com.noir.habittracker.domain.model.AppFontStyle
import com.noir.habittracker.domain.model.ClockRegion
import com.noir.habittracker.domain.model.HeroCardTheme
import com.noir.habittracker.domain.model.HeroThemePreset
import com.noir.habittracker.domain.model.NoirSurfaceTheme
import com.noir.habittracker.domain.model.ProgressRingStyle
import com.noir.habittracker.domain.model.SeasonEffect
import com.noir.habittracker.domain.model.currentIndiaSeason

val LocalNoirPalette = staticCompositionLocalOf { NoirDefaults.palette() }
val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalSoundsEnabled = staticCompositionLocalOf { true }
val LocalNoirSoundEngine = staticCompositionLocalOf<NoirSoundEngine?> { null }
val LocalSeasonEffect = staticCompositionLocalOf { currentIndiaSeason() }
val LocalProgressRingStyle = staticCompositionLocalOf { ProgressRingStyle.HALO }
val LocalAppFontStyle = staticCompositionLocalOf { AppFontStyle.INTER }
val LocalHeroCardTheme = staticCompositionLocalOf { HeroCardTheme.GLASS }
val LocalClockRegion = staticCompositionLocalOf { ClockRegion.INDIA }
val LocalActiveHeroPreset = staticCompositionLocalOf<HeroThemePreset?> { null }
val LocalSportyTheme = staticCompositionLocalOf { false }

object NoirTheme {
    val palette: NoirPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalNoirPalette.current

    val hapticsEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalHapticsEnabled.current

    val soundsEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalSoundsEnabled.current

    val soundEngine: NoirSoundEngine?
        @Composable
        @ReadOnlyComposable
        get() = LocalNoirSoundEngine.current

    val seasonEffect: SeasonEffect
        @Composable
        @ReadOnlyComposable
        get() = LocalSeasonEffect.current

    val progressRingStyle: ProgressRingStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalProgressRingStyle.current

    val fontStyle: AppFontStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalAppFontStyle.current

    val heroCardTheme: HeroCardTheme
        @Composable
        @ReadOnlyComposable
        get() = LocalHeroCardTheme.current

    val clockRegion: ClockRegion
        @Composable
        @ReadOnlyComposable
        get() = LocalClockRegion.current

    val activeHeroPreset: HeroThemePreset?
        @Composable
        @ReadOnlyComposable
        get() = LocalActiveHeroPreset.current

    val isSportyTheme: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalSportyTheme.current
}

@Composable
fun NoirTheme(
    surfaceTheme: NoirSurfaceTheme = NoirSurfaceTheme.AMOLED,
    accentPalette: AccentPalette = AccentPalette.MINT,
    hapticsEnabled: Boolean = true,
    soundsEnabled: Boolean = true,
    soundEngine: NoirSoundEngine? = null,
    seasonEffect: SeasonEffect = currentIndiaSeason(),
    progressRingStyle: ProgressRingStyle = ProgressRingStyle.HALO,
    fontStyle: AppFontStyle = AppFontStyle.INTER,
    heroCardTheme: HeroCardTheme = HeroCardTheme.GLASS,
    clockRegion: ClockRegion = ClockRegion.INDIA,
    activeHeroPreset: HeroThemePreset? = null,
    isSportyTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val effectiveCardTheme = when {
        isSportyTheme -> HeroCardTheme.MATTE_INK
        activeHeroPreset != null -> activeHeroPreset.cardTheme
        else -> heroCardTheme
    }
    val effectiveRingStyle = activeHeroPreset?.ringStyle ?: progressRingStyle
    val palette = remember(surfaceTheme, accentPalette, activeHeroPreset, isSportyTheme) {
        NoirDefaults.palette(
            surfaceTheme = surfaceTheme,
            accentPalette = accentPalette,
            heroPreset = if (isSportyTheme) null else activeHeroPreset,
            isSporty = isSportyTheme
        )
    }
    val fontFamily = remember(fontStyle) { fontFamilyFor(fontStyle) }
    val typography = remember(fontFamily) { noirTypographyFor(fontFamily) }
    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accent.copy(alpha = 0.16f),
            onPrimaryContainer = palette.accent,
            secondary = palette.accentSoft,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            outlineVariant = palette.divider,
            error = palette.error,
            onError = palette.background
        )
    }

    CompositionLocalProvider(
        LocalNoirPalette provides palette,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalSoundsEnabled provides soundsEnabled,
        LocalNoirSoundEngine provides soundEngine,
        LocalSeasonEffect provides seasonEffect,
        LocalProgressRingStyle provides effectiveRingStyle,
        LocalAppFontStyle provides fontStyle,
        LocalNoirFont provides fontFamily,
        LocalHeroCardTheme provides effectiveCardTheme,
        LocalClockRegion provides clockRegion,
        LocalActiveHeroPreset provides if (isSportyTheme) null else activeHeroPreset,
        LocalSportyTheme provides isSportyTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = NoirShapes,
            content = content
        )
    }
}
