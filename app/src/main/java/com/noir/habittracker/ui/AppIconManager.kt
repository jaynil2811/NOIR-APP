package com.noir.habittracker.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.noir.habittracker.R

/**
 * 17 selectable NOIR launcher icons (#20 Mountain Sun is default!).
 * Every alias keeps android:label="@string/app_name" -> "NOIR".
 */
enum class AppIconOption(
    val key: String,
    val displayName: String,
    val aliasClassName: String,
    @param:DrawableRes val previewResId: Int
) {
    MOUNTAIN_SUN(
        key = "mountain_sun",
        displayName = "Sunrise",
        aliasClassName = "com.noir.habittracker.IconMountainSun",
        previewResId = R.drawable.app_icon_thumb_mountain_sun
    ),
    RUNNING_SHOE(
        key = "running_shoe",
        displayName = "Shoe",
        aliasClassName = "com.noir.habittracker.IconRunningShoe",
        previewResId = R.drawable.app_icon_thumb_running_shoe
    ),
    PRECISION_SLASH(
        key = "precision_slash",
        displayName = "Slash N",
        aliasClassName = "com.noir.habittracker.IconPrecisionSlash",
        previewResId = R.drawable.app_icon_thumb_precision_slash
    ),
    STREAK_FLAME(
        key = "streak_flame",
        displayName = "Flame",
        aliasClassName = "com.noir.habittracker.IconStreakFlame",
        previewResId = R.drawable.app_icon_thumb_streak_flame
    ),
    CHECK_STRIDE(
        key = "check_stride",
        displayName = "Stride",
        aliasClassName = "com.noir.habittracker.IconCheckStride",
        previewResId = R.drawable.app_icon_thumb_check_stride
    ),
    STREAK_MATRIX(
        key = "streak_matrix",
        displayName = "Grid Green",
        aliasClassName = "com.noir.habittracker.IconStreakMatrix",
        previewResId = R.drawable.app_icon_thumb_streak_matrix
    ),
    ROUTE_RIBBON(
        key = "route_ribbon",
        displayName = "Route N",
        aliasClassName = "com.noir.habittracker.IconRouteRibbon",
        previewResId = R.drawable.app_icon_thumb_route_ribbon
    ),
    TWIN_PEAK(
        key = "twin_peak",
        displayName = "Peaks",
        aliasClassName = "com.noir.habittracker.IconTwinPeak",
        previewResId = R.drawable.app_icon_thumb_twin_peak
    ),
    TEMPO_CROWN(
        key = "tempo_crown",
        displayName = "Crown",
        aliasClassName = "com.noir.habittracker.IconTempoCrown",
        previewResId = R.drawable.app_icon_thumb_tempo_crown
    ),
    RING_TRIO(
        key = "ring_trio",
        displayName = "Rings",
        aliasClassName = "com.noir.habittracker.IconRingTrio",
        previewResId = R.drawable.app_icon_thumb_ring_trio
    ),
    STRIDE_WING(
        key = "stride_wing",
        displayName = "Wing",
        aliasClassName = "com.noir.habittracker.IconStrideWing",
        previewResId = R.drawable.app_icon_thumb_stride_wing
    ),
    MATRIX_ORANGE(
        key = "matrix_orange",
        displayName = "Grid Orange",
        aliasClassName = "com.noir.habittracker.IconMatrixOrange",
        previewResId = R.drawable.app_icon_thumb_matrix_orange
    ),
    MATRIX_GREEN(
        key = "matrix_green",
        displayName = "Matrix 4×4",
        aliasClassName = "com.noir.habittracker.IconMatrixGreen",
        previewResId = R.drawable.app_icon_thumb_matrix_green
    ),
    MARATHON_ROUTE(
        key = "marathon_route",
        displayName = "S-Route",
        aliasClassName = "com.noir.habittracker.IconMarathonRoute",
        previewResId = R.drawable.app_icon_thumb_marathon_route
    ),
    TARGET_BULLSEYE(
        key = "target_bullseye",
        displayName = "Target",
        aliasClassName = "com.noir.habittracker.IconTargetBullseye",
        previewResId = R.drawable.app_icon_thumb_target_bullseye
    ),
    RISING_BARS(
        key = "rising_bars",
        displayName = "Bars",
        aliasClassName = "com.noir.habittracker.IconRisingBars",
        previewResId = R.drawable.app_icon_thumb_rising_bars
    ),
    MINIMAL_N_DOT(
        key = "minimal_n_dot",
        displayName = "N.",
        aliasClassName = "com.noir.habittracker.IconMinimalNDot",
        previewResId = R.drawable.app_icon_thumb_minimal_n_dot
    );

    companion object {
        val DEFAULT: AppIconOption = MOUNTAIN_SUN

        fun fromKey(key: String?): AppIconOption =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
    }
}

/**
 * Switches NOIR's live launcher icon safely via activity-alias toggling.
 * Always enables the selected alias FIRST before disabling others so the icon never disappears.
 */
object AppIconManager {

    fun applyIcon(context: Context, selected: AppIconOption) {
        val pm = context.packageManager
        val pkg = context.packageName
        // 1. Enable chosen alias first (zero missing-icon gap)
        pm.setComponentEnabledSetting(
            ComponentName(pkg, selected.aliasClassName),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        // 2. Disable all other aliases
        AppIconOption.entries
            .filter { it != selected }
            .forEach { option ->
                val state = pm.getComponentEnabledSetting(ComponentName(pkg, option.aliasClassName))
                if (state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, option.aliasClassName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
    }
}
