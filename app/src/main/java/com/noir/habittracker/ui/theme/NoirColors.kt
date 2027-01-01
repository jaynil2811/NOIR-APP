package com.noir.habittracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.noir.habittracker.domain.model.AccentPalette
import com.noir.habittracker.domain.model.HeroThemePreset
import com.noir.habittracker.domain.model.NoirSurfaceTheme

@Immutable
data class NoirPalette(
    val background: Color,
    val backgroundSecondary: Color,
    val card: Color,
    val cardElevated: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassFallbackOpaque: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val borderSubtle: Color,
    val borderHighlight: Color,
    val borderTopLeft: Color,
    val borderBottomRight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val auroraSecondary: Color,
    val onAccent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val navBarBackground: Color,
    val scrim: Color,
    val divider: Color
)

object NoirDefaults {
    val Success = Color(0xFF39D353)
    val Warning = Color(0xFFF3C879)
    val Error = Color(0xFFFF7777)

    // Authentic GitHub dark-mode contribution greens
    val GithubEmpty = Color(0xFF161B22)
    val GithubLevel1 = Color(0xFF0E4429)
    val GithubLevel2 = Color(0xFF006D32)
    val GithubLevel3 = Color(0xFF26A641)
    val GithubLevel4 = Color(0xFF39D353)

    fun palette(
        surfaceTheme: NoirSurfaceTheme = NoirSurfaceTheme.AMOLED,
        accentPalette: AccentPalette = AccentPalette.MINT,
        heroPreset: HeroThemePreset? = null,
        isSporty: Boolean = false
    ): NoirPalette {
        if (isSporty) {
            // Simple pitch-black Strava-inspired sporty minimal theme (zero images, zero aurora glow)
            val sportyOrange = Color(0xFFFC4C02)
            return NoirPalette(
                background = Color(0xFF000000),
                backgroundSecondary = Color(0xFF0A0A0C),
                card = Color(0xFF111114),
                cardElevated = Color(0xFF19191E),
                glassFill = Color(0xFF141418),
                glassFillStrong = Color(0xFF1E1E24),
                glassFallbackOpaque = Color(0xF5111114),
                glassSurface = Color(0xFF121216),
                glassSurfaceStrong = Color(0xFF1D1D23),
                borderSubtle = Color(0x1EFFFFFF),
                borderHighlight = Color(0x36FFFFFF),
                borderTopLeft = Color(0x2EFFFFFF),
                borderBottomRight = Color(0x12FFFFFF),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xFFA7ABB4),
                textMuted = Color(0xFF6B707B),
                accent = sportyOrange,
                accentSoft = Color(0xFFFF7A3D),
                auroraSecondary = Color(0xFF000000),
                onAccent = Color(0xFFFFFFFF),
                success = Success,
                warning = Warning,
                error = Error,
                navBarBackground = Color(0xF208080A),
                scrim = Color(0xD4000000),
                divider = Color(0x1AFFFFFF)
            )
        }

        val isAmoled = surfaceTheme == NoirSurfaceTheme.AMOLED
        val bg = heroPreset?.let { Color(it.bgHex) }
            ?: if (isAmoled) Color(0xFF040506) else Color(0xFF0B0D11)
        val accent = heroPreset?.let { Color(it.accentHex) } ?: Color(accentPalette.primaryHex)
        val accentSoft = heroPreset?.let { Color(it.accentSoftHex) } ?: Color(accentPalette.softHex)
        val aurora = heroPreset?.let { Color(it.auroraHex) } ?: Color(0xFF5EA8FF)
        val onAccent = heroPreset?.let { Color(it.onAccentHex) } ?: Color(accentPalette.onAccentHex)

        return NoirPalette(
            background = bg,
            backgroundSecondary = if (isAmoled) Color(0xFF090B0E) else Color(0xFF12151B),
            card = if (isAmoled) Color(0x16FFFFFF) else Color(0x1BFFFFFF),
            cardElevated = if (isAmoled) Color(0x21FFFFFF) else Color(0x26FFFFFF),
            glassFill = Color(0x14FFFFFF),
            glassFillStrong = Color(0x20FFFFFF),
            glassFallbackOpaque = if (isAmoled) Color(0xEE101216) else Color(0xEE171A21),
            glassSurface = Color(0x12FFFFFF),
            glassSurfaceStrong = Color(0x20FFFFFF),
            borderSubtle = Color(0x1EFFFFFF),
            borderHighlight = Color(0x47FFFFFF),
            borderTopLeft = if (heroPreset != null) accent.copy(alpha = 0.36f) else Color(0x52FFFFFF),
            borderBottomRight = Color(0x12FFFFFF),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFB0B5BE),
            textMuted = Color(0xFF727883),
            accent = accent,
            accentSoft = accentSoft,
            auroraSecondary = aurora,
            onAccent = onAccent,
            success = Success,
            warning = Warning,
            error = Error,
            navBarBackground = if (isAmoled) Color(0xE80A0C10) else Color(0xE813161C),
            scrim = Color(0xC8000000),
            divider = Color(0x18FFFFFF)
        )
    }
}
