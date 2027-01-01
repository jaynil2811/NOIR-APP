package com.noir.habittracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noir.habittracker.domain.model.ClockRegion
import com.noir.habittracker.domain.model.DigitalWatchStyle
import com.noir.habittracker.ui.theme.LoraFont
import com.noir.habittracker.ui.theme.NoirFont
import com.noir.habittracker.ui.theme.NoirRadii
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.SpaceGroteskFont
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FORMATTER_SHORT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val DATE_FORMATTER_FULL: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH)
private val DAY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
private val MONTH_DAY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

/**
 * Live ticking clock locked to the active [ClockRegion] (defaults strictly to India IST).
 * Updates strictly once per second only while composed.
 */
@Composable
fun rememberIndiaTime(region: ClockRegion = NoirTheme.clockRegion): ZonedDateTime {
    val zone = remember(region) { region.resolveZone() }
    var now by remember(zone) { mutableStateOf(ZonedDateTime.now(zone)) }
    LaunchedEffect(zone) {
        while (true) {
            now = ZonedDateTime.now(zone)
            val delayMs = (1_000L - (System.currentTimeMillis() % 1_000L)).coerceIn(80L, 1_000L)
            delay(delayMs)
        }
    }
    return now
}

/**
 * Renders 10 distinct Apple/luxury digital clock styles locked to the selected [ClockRegion] (default: India IST).
 */
@Composable
fun IndiaDigitalWatch(
    style: DigitalWatchStyle,
    modifier: Modifier = Modifier,
    region: ClockRegion = NoirTheme.clockRegion,
    time: ZonedDateTime = rememberIndiaTime(region),
    compact: Boolean = false
) {
    val palette = NoirTheme.palette
    val zoneBadge = region.shortBadge
    val regionLabel = region.displayName.uppercase(Locale.ENGLISH)
    val hour24 = time.hour
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hh = "%02d".format(hour12)
    val mm = "%02d".format(time.minute)
    val ss = "%02d".format(time.second)
    val secFrac = time.second / 60f
    val shortDate = time.format(DATE_FORMATTER_SHORT).uppercase(Locale.ENGLISH)
    val fullDate = time.format(DATE_FORMATTER_FULL).uppercase(Locale.ENGLISH)
    val dayName = time.format(DAY_FORMATTER).uppercase(Locale.ENGLISH)
    val monthDay = time.format(MONTH_DAY_FORMATTER).uppercase(Locale.ENGLISH)

    when (style) {
        DigitalWatchStyle.MINIMAL -> {
            Column(modifier = modifier) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$hh:$mm",
                        color = palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 22.sp else 46.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = if (compact) (-0.8).sp else (-2.0).sp
                    )
                    Spacer(Modifier.width(if (compact) 4.dp else 7.dp))
                    Column(modifier = Modifier.padding(bottom = if (compact) 2.dp else 7.dp)) {
                        Text(
                            text = ss,
                            color = palette.accent,
                            fontFamily = NoirFont,
                            fontSize = if (compact) 11.sp else 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (!compact) {
                            Text(
                                text = "$amPm · $zoneBadge",
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
                if (!compact) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = fullDate,
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }

        DigitalWatchStyle.FLIP -> {
            Column(modifier = modifier) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
                ) {
                    FlipCardDigit(hh, compact = compact)
                    Text(
                        text = ":",
                        color = palette.accent,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 17.sp else 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlipCardDigit(mm, compact = compact)
                    if (!compact) {
                        Column(
                            modifier = Modifier.padding(start = 3.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = ss,
                                    color = palette.accent,
                                    fontFamily = SpaceGroteskFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "$amPm $zoneBadge",
                                color = palette.textMuted,
                                fontFamily = NoirFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
                if (!compact) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = fullDate,
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }

        DigitalWatchStyle.STACKED -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = hh,
                        color = palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 19.sp else 38.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = if (compact) 18.sp else 36.sp,
                        letterSpacing = (-1.5).sp
                    )
                    Text(
                        text = mm,
                        color = palette.accent,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 19.sp else 38.sp,
                        fontWeight = FontWeight.Light,
                        lineHeight = if (compact) 18.sp else 36.sp,
                        letterSpacing = (-1.5).sp
                    )
                }
                if (!compact) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(52.dp)
                            .background(palette.divider)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = dayName,
                            color = palette.textPrimary,
                            fontFamily = NoirFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "$monthDay · $amPm",
                            color = palette.textSecondary,
                            fontFamily = NoirFont,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "$regionLabel · :$ss",
                            color = palette.accent,
                            fontFamily = NoirFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }
        }

        DigitalWatchStyle.NEON -> {
            Column(modifier = modifier) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$hh:$mm",
                            color = palette.accent.copy(alpha = 0.28f),
                            fontFamily = SpaceGroteskFont,
                            fontSize = if (compact) 23.sp else 47.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (compact) (-0.5).sp else (-1.2).sp
                        )
                        Text(
                            text = "$hh:$mm",
                            color = palette.accent,
                            fontFamily = SpaceGroteskFont,
                            fontSize = if (compact) 22.sp else 45.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = if (compact) (-0.5).sp else (-1.2).sp
                        )
                    }
                    if (!compact) {
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text(
                                text = ":$ss",
                                color = palette.textPrimary,
                                fontFamily = SpaceGroteskFont,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "$amPm $zoneBadge",
                                color = palette.accent.copy(alpha = 0.78f),
                                fontFamily = SpaceGroteskFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }
                }
                if (!compact) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = fullDate,
                        color = palette.textSecondary,
                        fontFamily = SpaceGroteskFont,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.6.sp
                    )
                }
            }
        }

        DigitalWatchStyle.MONO_LED -> {
            GlassSurface(
                modifier = modifier,
                shape = RoundedCornerShape(if (compact) 10.dp else 18.dp),
                fillColor = Color(0x16FFFFFF),
                topBorderColor = palette.accent.copy(alpha = 0.35f),
                bottomBorderColor = Color(0x10FFFFFF),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 8.dp else 16.dp,
                        vertical = if (compact) 5.dp else 11.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 12.dp)
                ) {
                    Text(
                        text = "$hh:$mm:$ss",
                        color = palette.accent,
                        fontFamily = SpaceGroteskFont,
                        fontSize = if (compact) 14.sp else 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = if (compact) 0.5.sp else 1.8.sp
                    )
                    if (!compact) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$amPm · $zoneBadge",
                                color = palette.textPrimary,
                                fontFamily = SpaceGroteskFont,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = shortDate,
                                color = palette.textMuted,
                                fontFamily = SpaceGroteskFont,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }
        }

        DigitalWatchStyle.CAPSULE -> {
            Column(modifier = modifier) {
                GlassSurface(
                    shape = RoundedCornerShape(NoirRadii.Pill),
                    fillColor = palette.glassFillStrong,
                    topBorderColor = palette.borderTopLeft,
                    bottomBorderColor = palette.borderBottomRight,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 9.dp else 16.dp,
                            vertical = if (compact) 4.dp else 9.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (compact) 6.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (time.second % 2 == 0) palette.accent else palette.accent.copy(alpha = 0.35f))
                        )
                        Text(
                            text = "$hh:$mm",
                            color = palette.textPrimary,
                            fontFamily = NoirFont,
                            fontSize = if (compact) 16.sp else 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.5).sp
                        )
                        if (!compact) {
                            Text(
                                text = ":$ss $amPm",
                                color = palette.textSecondary,
                                fontFamily = NoirFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(NoirRadii.Pill))
                                    .background(palette.accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = zoneBadge,
                                    color = palette.accent,
                                    fontFamily = NoirFont,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
                if (!compact) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$regionLabel  ·  $fullDate",
                        color = palette.textMuted,
                        fontFamily = NoirFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }

        DigitalWatchStyle.WIDE_LUX -> {
            Column(modifier = modifier) {
                Text(
                    text = "$hh  :  $mm",
                    color = palette.textPrimary,
                    fontFamily = NoirFont,
                    fontSize = if (compact) 17.sp else 36.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = if (compact) 0.8.sp else 3.sp
                )
                if (!compact) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(1.5.dp)
                                .background(palette.accent)
                        )
                        Text(
                            text = "$amPm $zoneBadge  ·  $shortDate  ·  $ss",
                            color = palette.textSecondary,
                            fontFamily = NoirFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.6.sp
                        )
                    }
                }
            }
        }

        DigitalWatchStyle.SECONDS_RING -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
            ) {
                val ringSize = if (compact) 30.dp else 54.dp
                Box(
                    modifier = Modifier.size(ringSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(ringSize)) {
                        val s = (if (compact) 2.5.dp else 3.5.dp).toPx()
                        val pad = s / 2f
                        val sz = Size(size.width - s, size.height - s)
                        drawArc(Color(0x20FFFFFF), 0f, 360f, false, Offset(pad, pad), sz, style = Stroke(s))
                        drawArc(
                            color = palette.accent,
                            startAngle = -90f,
                            sweepAngle = 360f * secFrac,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = sz,
                            style = Stroke(s, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = ss,
                        color = palette.accent,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 10.sp else 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column {
                    Text(
                        text = "$hh:$mm",
                        color = palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 18.sp else 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-1.0).sp
                    )
                    if (!compact) {
                        Text(
                            text = "$amPm $zoneBadge  ·  $shortDate",
                            color = palette.textSecondary,
                            fontFamily = NoirFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }
        }

        DigitalWatchStyle.EDITORIAL -> {
            Column(modifier = modifier) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$hh:$mm",
                        color = palette.textPrimary,
                        fontFamily = LoraFont,
                        fontSize = if (compact) 22.sp else 46.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1.0).sp
                    )
                    if (!compact) {
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = amPm,
                            color = palette.accent,
                            fontFamily = LoraFont,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
                if (!compact) {
                    Text(
                        text = "$regionLabel · $fullDate · $ss",
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.7.sp
                    )
                }
            }
        }

        DigitalWatchStyle.DUAL_TONE -> {
            Column(modifier = modifier) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = hh,
                        color = palette.textPrimary,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 22.sp else 48.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2.0).sp
                    )
                    Text(
                        text = ":",
                        color = palette.textMuted,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 20.sp else 40.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = if (compact) 0.dp else 2.dp)
                    )
                    Text(
                        text = mm,
                        color = palette.accent,
                        fontFamily = NoirFont,
                        fontSize = if (compact) 22.sp else 48.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-2.0).sp
                    )
                    if (!compact) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .padding(bottom = 9.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.glassFillStrong)
                                .border(0.8.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "$ss · $zoneBadge",
                                color = palette.textPrimary,
                                fontFamily = NoirFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
                if (!compact) {
                    Text(
                        text = "$amPm  ·  $fullDate",
                        color = palette.textSecondary,
                        fontFamily = NoirFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FlipCardDigit(digits: String, compact: Boolean) {
    val palette = NoirTheme.palette
    val shape = RoundedCornerShape(if (compact) 7.dp else 13.dp)
    val cardW = if (compact) 36.dp else 64.dp
    val cardH = if (compact) 30.dp else 54.dp
    Box(
        modifier = Modifier
            .size(width = cardW, height = cardH)
            .shadow(if (compact) 2.dp else 6.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Color(0x22FFFFFF))
            .border(1.dp, Color(0x30FFFFFF), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digits,
            color = palette.textPrimary,
            fontFamily = SpaceGroteskFont,
            fontSize = if (compact) 16.sp else 32.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.5).sp
        )
        Box(
            modifier = Modifier
                .width(cardW)
                .height(1.dp)
                .background(Color(0x55000000))
                .align(Alignment.Center)
        )
    }
}
