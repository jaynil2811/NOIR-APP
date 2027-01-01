package com.noir.habittracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.ui.theme.NoirRadii
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.NoirFont

enum class NoirTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    HABITS("Habits", Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    INSIGHTS("Insights", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Rounded.Tune, Icons.Outlined.Tune)
}

@Composable
fun FloatingBottomBar(
    currentTab: NoirTab,
    onSelectTab: (NoirTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = NoirTheme.hapticsEnabled
    val soundsEnabled = NoirTheme.soundsEnabled
    val soundEngine = NoirTheme.soundEngine
    val tabs = NoirTab.entries
    val activeIndex = tabs.indexOf(currentTab).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(NoirRadii.NavBar),
            fillColor = palette.navBarBackground,
            topBorderColor = Color(0x4DFFFFFF),
            bottomBorderColor = Color(0x14FFFFFF),
            shadowElevation = 20.dp,
            useBlur = false
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
            ) {
                val segmentWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = segmentWidth * activeIndex,
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "tabIndicator"
                )

                // Sliding liquid-glass selection pill with hairline specular border
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.accent.copy(alpha = 0.24f),
                                    palette.accent.copy(alpha = 0.11f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    palette.accent.copy(alpha = 0.48f),
                                    Color(0x0DFFFFFF)
                                )
                            ),
                            shape = RoundedCornerShape(26.dp)
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab == currentTab
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) palette.accent else palette.textSecondary,
                            animationSpec = tween(220),
                            label = "tabColor"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 0.94f,
                            animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
                            label = "tabIconScale"
                        )
                        val labelAlpha by animateFloatAsState(
                            targetValue = if (selected) 1f else 0.72f,
                            animationSpec = tween(220),
                            label = "tabLabelAlpha"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        if (!selected) {
                                            if (hapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            soundEngine?.playTabSelect(soundsEnabled)
                                        }
                                        onSelectTab(tab)
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tab.label,
                                color = contentColor,
                                fontFamily = NoirFont,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.2.sp,
                                maxLines = 1,
                                modifier = Modifier.graphicsLayer { alpha = labelAlpha }
                            )
                        }
                    }
                }
            }
        }
    }
}
