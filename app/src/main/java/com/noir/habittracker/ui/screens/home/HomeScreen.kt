package com.noir.habittracker.ui.screens.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.HabitTodayItem
import com.noir.habittracker.domain.model.HomeHeaderMode
import com.noir.habittracker.domain.model.SeasonEffect
import com.noir.habittracker.ui.components.GitHubContributionGrid
import com.noir.habittracker.ui.components.GlassCard
import com.noir.habittracker.ui.components.GlassSurface
import com.noir.habittracker.ui.components.HabitTodayCard
import com.noir.habittracker.ui.components.HeroAtmosphereOverlay
import com.noir.habittracker.ui.components.HeroEmblemMark
import com.noir.habittracker.ui.components.IndiaDigitalWatch
import com.noir.habittracker.ui.components.NoirLogoMark
import com.noir.habittracker.ui.components.NoirProgressRing
import com.noir.habittracker.ui.components.NoirSectionHeader
import com.noir.habittracker.ui.components.SeasonOverlay
import com.noir.habittracker.ui.components.SnowCapOverlay
import com.noir.habittracker.ui.components.StreakIcon
import com.noir.habittracker.ui.components.ThemedHeroCard
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirRadii
import com.noir.habittracker.ui.theme.NoirTheme
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggleHabit: (HabitTodayItem) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onAddHabit: () -> Unit,
    onOpenRun: () -> Unit,
    isRunActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val soundEngine = NoirTheme.soundEngine
    val soundsEnabled = NoirTheme.soundsEnabled
    val season = NoirTheme.seasonEffect
    val heroPreset = NoirTheme.activeHeroPreset
    val isWinter = season == SeasonEffect.WINTER

    Box(modifier = modifier.fillMaxSize()) {
        // Hero-specific animation replaces regular season weather when a Hero Preset is active
        if (heroPreset != null) {
            HeroAtmosphereOverlay(preset = heroPreset)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (heroPreset != null) {
                            HeroEmblemMark(preset = heroPreset, size = 30.dp)
                            Spacer(Modifier.width(9.dp))
                            Column {
                                Text(
                                    text = "NOIR",
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 5.sp
                                )
                                Text(
                                    text = heroPreset.displayName.uppercase(),
                                    color = palette.accent,
                                    fontFamily = NoirFont,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.6.sp
                                )
                            }
                        } else {
                            NoirLogoMark(size = 28.dp, accentColor = palette.accent)
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = "NOIR",
                                color = palette.textPrimary,
                                fontFamily = NoirFont,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 5.5.sp
                            )
                        }
                    }

                    // Nike-style Run Tracker button (replaces Settings gear on Home)
                    GlassSurface(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable {
                                soundEngine?.playTick(soundsEnabled)
                                onOpenRun()
                            },
                        shape = CircleShape,
                        fillColor = if (isRunActive) palette.accent.copy(alpha = 0.22f) else palette.glassFill,
                        topBorderColor = if (isRunActive) palette.accent else palette.borderTopLeft,
                        bottomBorderColor = if (isRunActive) palette.accent.copy(alpha = 0.35f) else palette.borderBottomRight,
                        shadowElevation = 4.dp
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.DirectionsRun,
                                contentDescription = "NOIR Run",
                                tint = if (isRunActive) palette.accent else palette.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                            if (isRunActive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(7.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "header") {
                if (state.homeHeaderMode == HomeHeaderMode.WATCH) {
                    Box(modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)) {
                        IndiaDigitalWatch(
                            style = state.digitalWatchStyle,
                            compact = false
                        )
                    }
                } else {
                    Column(modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)) {
                        Text(
                            text = state.dateLabel,
                            color = palette.textMuted,
                            fontFamily = NoirFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.6.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = state.homeTitle,
                            color = palette.textPrimary,
                            fontFamily = NoirFont,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.8).sp
                        )
                    }
                }
            }

            // Clean Today Hero Card (14 selectable Pinterest-inspired themes; DONE/WEEK/BEST removed)
            item(key = "progress_hero") {
                val allDone = state.totalCount > 0 && state.completedCount == state.totalCount
                val statusText = when {
                    state.totalCount == 0 -> "Add a habit to start"
                    allDone -> "All done for today"
                    else -> "${state.totalCount - state.completedCount} left today"
                }
                val streakText = if (state.bestActiveStreak == 1) "1 Day Streak" else "${state.bestActiveStreak} Days Streak"

                Box(modifier = Modifier.fillMaxWidth()) {
                    ThemedHeroCard(
                        theme = NoirTheme.heroCardTheme,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NoirRadii.CardLarge),
                        contentPadding = PaddingValues(20.dp),
                        accentHighlight = allDone
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "TODAY",
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.5.sp
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = "${state.completedCount}",
                                            color = palette.textPrimary,
                                            fontFamily = NoirFont,
                                            fontSize = 52.sp,
                                            fontWeight = FontWeight.Light,
                                            letterSpacing = (-2.2).sp
                                        )
                                        Text(
                                            text = " / ${state.totalCount}",
                                            color = palette.textSecondary,
                                            fontFamily = NoirFont,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Light,
                                            modifier = Modifier.padding(bottom = 9.dp)
                                        )
                                    }
                                    Text(
                                        text = statusText,
                                        color = if (allDone) palette.accent else palette.textSecondary,
                                        fontFamily = NoirFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )

                                    Spacer(Modifier.height(14.dp))

                                    GlassSurface(
                                        shape = RoundedCornerShape(NoirRadii.Pill),
                                        fillColor = if (allDone || state.bestActiveStreak > 0) {
                                            palette.accent.copy(alpha = 0.14f)
                                        } else {
                                            palette.glassFill
                                        },
                                        topBorderColor = if (state.bestActiveStreak > 0) palette.accent.copy(alpha = 0.45f) else palette.borderSubtle,
                                        bottomBorderColor = Color(0x0AFFFFFF),
                                        shadowElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            StreakIcon(tint = palette.accent, size = 12.dp)
                                            Text(
                                                text = if (state.bestActiveStreak > 0) streakText else "No Streak Yet",
                                                color = palette.accent,
                                                fontFamily = NoirFont,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.width(10.dp))

                                NoirProgressRing(
                                    progress = state.progress,
                                    size = 148.dp,
                                    strokeWidth = 10.dp,
                                    accentColor = palette.accent
                                )
                            }
                        }
                    }

                    if (isWinter) {
                        SnowCapOverlay(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(NoirRadii.CardLarge)),
                            heightRatio = 0.085f
                        )
                    }
                }
            }

            item(key = "habits_header") {
                NoirSectionHeader(
                    title = "Habits",
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    trailing = {
                        GlassSurface(
                            shape = RoundedCornerShape(NoirRadii.Pill),
                            fillColor = palette.glassFillStrong,
                            topBorderColor = palette.borderTopLeft,
                            bottomBorderColor = palette.borderBottomRight,
                            shadowElevation = 0.dp,
                            onClick = {
                                soundEngine?.playTick(soundsEnabled)
                                onAddHabit()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add habit",
                                    tint = palette.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Add Habit",
                                    color = palette.textPrimary,
                                    fontFamily = NoirFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                )
            }

            if (state.todayItems.isEmpty() && !state.isLoading) {
                item(key = "empty_home") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true,
                        contentPadding = PaddingValues(28.dp),
                        onClick = {
                            soundEngine?.playTick(soundsEnabled)
                            onAddHabit()
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No habits yet",
                                color = palette.textPrimary,
                                fontFamily = NoirFont,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap Add Habit above to get started.",
                                color = palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(
                    items = state.todayItems,
                    key = { it.habit.id }
                ) { item ->
                    HabitTodayCard(
                        item = item,
                        onToggleComplete = { onToggleHabit(item) },
                        onClick = { onOpenHabitDetail(item.habit.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            item(key = "activity_grid") {
                Spacer(Modifier.height(4.dp))
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    NoirSectionHeader(title = "Activity")
                    Spacer(Modifier.height(12.dp))
                    GitHubContributionGrid(
                        heatmapDays = state.heatmapDays,
                        weeks = 16
                    )
                }
            }
        }

        // Regular season weather runs ONLY when no Hero Preset and not in minimal Sporty Black mode
        if (heroPreset == null && !NoirTheme.isSportyTheme) {
            SeasonOverlay(season = season)
        }
    }
}
