package com.noir.habittracker.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object NoirRadii {
    val CardSmall = 22.dp
    val Card = 24.dp
    val CardLarge = 28.dp
    val NavBar = 32.dp
    val Pill = 50.dp
    val Control = 16.dp
    val HeatmapCell = 6.dp
}

val NoirShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(NoirRadii.CardSmall),
    large = RoundedCornerShape(NoirRadii.Card),
    extraLarge = RoundedCornerShape(NoirRadii.CardLarge)
)
