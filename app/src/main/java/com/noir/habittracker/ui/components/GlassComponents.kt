package com.noir.habittracker.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.noir.habittracker.ui.theme.NoirRadii
import com.noir.habittracker.ui.theme.NoirTheme
import com.noir.habittracker.ui.theme.NoirFont

/**
 * Subtle, static blurred aurora backdrop sitting behind the entire app on a deep #050505 base
 * so iOS 26 liquid-glass surfaces have soft green & blue light to refract.
 * Rendered once with no frame-by-frame animation for smooth 90/120 Hz performance.
 */
@Composable
fun NoirAuroraBackground(
    modifier: Modifier = Modifier
) {
    val palette = NoirTheme.palette
    val accent = palette.accent
    val blue = palette.auroraSecondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(radius = 52.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
        } else {
            Modifier
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            val w = size.width
            val h = size.height

            // Top-left luminous aurora glow for richer glass refraction
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.07f),
                    radius = w * 0.68f
                ),
                center = Offset(w * 0.14f, h * 0.07f),
                radius = w * 0.68f
            )

            // Upper-right cool sapphire refraction glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(blue.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(w * 0.90f, h * 0.24f),
                    radius = w * 0.60f
                ),
                center = Offset(w * 0.90f, h * 0.24f),
                radius = w * 0.60f
            )

            // Mid-left whisper of blue-teal
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(blue.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(w * 0.05f, h * 0.58f),
                    radius = w * 0.58f
                ),
                center = Offset(w * 0.05f, h * 0.58f),
                radius = w * 0.58f
            )

            // Bottom-right soft accent bloom behind the glass pill nav bar
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.80f, h * 0.90f),
                    radius = w * 0.62f
                ),
                center = Offset(w * 0.80f, h * 0.90f),
                radius = w * 0.62f
            )
        }
    }
}

/**
 * Reusable iOS 26-inspired Liquid Glass surface:
 * - Translucent white fill (6-10% alpha)
 * - 1dp gradient border (white 25% top-left fading to 5% bottom-right)
 * - Top-edge specular highlight sheen
 * - Soft shadow & 22-28dp rounded corners
 * - Optional moderate RenderEffect/Modifier.blur on background layer only (API 31+),
 *   with a semi-opaque fallback on older Android versions.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(NoirRadii.Card),
    fillColor: Color = NoirTheme.palette.glassFill,
    topBorderColor: Color = NoirTheme.palette.borderTopLeft,
    bottomBorderColor: Color = NoirTheme.palette.borderBottomRight,
    shadowElevation: Dp = 10.dp,
    useBlur: Boolean = false,
    blurRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = NoirTheme.palette
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "glassScale"
    )

    val gradientBorder = remember(topBorderColor, bottomBorderColor) {
        Brush.linearGradient(
            colors = listOf(
                topBorderColor,
                topBorderColor.copy(alpha = (topBorderColor.alpha * 0.45f)),
                bottomBorderColor
            )
        )
    }

    val topSheen = remember {
        Brush.verticalGradient(
            0f to Color(0x1CFFFFFF),
            0.35f to Color(0x06FFFFFF),
            1f to Color.Transparent
        )
    }

    val effectiveFill = if (useBlur && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        palette.glassFallbackOpaque
    } else {
        fillColor
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f)
                    )
                } else Modifier
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        // Background glass layer (blurred independently on API 31+ so content stays razor-sharp)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (useBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                    } else Modifier
                )
                .background(effectiveFill)
                .background(topSheen)
        )

        // Subtle crisp 1dp top-edge specular line + directional gradient border
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(BorderStroke(1.dp, gradientBorder), shape)
        )

        CompositionLocalProvider(LocalContentColor provides palette.textPrimary) {
            content()
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(NoirRadii.Card),
    fillColor: Color = NoirTheme.palette.glassFill,
    elevated: Boolean = false,
    accentBorder: Color? = null,
    useBlur: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = NoirTheme.palette
    val resolvedFill = if (elevated && fillColor == palette.glassFill) {
        palette.glassFillStrong
    } else {
        fillColor
    }
    val topBorder = accentBorder?.copy(alpha = 0.52f) ?: palette.borderTopLeft
    val bottomBorder = accentBorder?.copy(alpha = 0.14f) ?: palette.borderBottomRight

    GlassSurface(
        modifier = modifier,
        shape = shape,
        fillColor = resolvedFill,
        topBorderColor = topBorder,
        bottomBorderColor = bottomBorder,
        shadowElevation = if (elevated) 14.dp else 8.dp,
        useBlur = useBlur,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = NoirTheme.palette.accent,
    leading: (@Composable () -> Unit)? = null
) {
    val palette = NoirTheme.palette
    val fill = if (selected) accentColor.copy(alpha = 0.22f) else palette.glassFill
    val topBorder = if (selected) accentColor.copy(alpha = 0.72f) else palette.borderTopLeft
    val bottomBorder = if (selected) accentColor.copy(alpha = 0.22f) else palette.borderBottomRight
    val textColor = if (selected) accentColor else palette.textSecondary

    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(NoirRadii.Pill),
        fillColor = fill,
        topBorderColor = topBorder,
        bottomBorderColor = bottomBorder,
        shadowElevation = 0.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leading != null) leading()
            Text(
                text = label,
                color = textColor,
                fontFamily = NoirFont,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = NoirTheme.palette.accent,
    isPrimary: Boolean = true,
    isDestructive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
) {
    val palette = NoirTheme.palette
    val resolvedAccent = if (isDestructive) palette.error else accentColor
    val fill = when {
        !enabled -> palette.glassFill
        isPrimary -> resolvedAccent
        else -> palette.glassFillStrong
    }
    val topBorder = when {
        !enabled -> palette.borderSubtle
        isPrimary -> Color.White.copy(alpha = 0.35f)
        isDestructive -> palette.error.copy(alpha = 0.55f)
        else -> palette.borderTopLeft
    }
    val bottomBorder = when {
        isPrimary -> resolvedAccent.copy(alpha = 0.25f)
        else -> palette.borderBottomRight
    }
    val labelColor = when {
        !enabled -> palette.textMuted
        isPrimary -> palette.onAccent
        isDestructive -> palette.error
        else -> palette.textPrimary
    }

    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(NoirRadii.CardSmall),
        fillColor = fill,
        topBorderColor = topBorder,
        bottomBorderColor = bottomBorder,
        shadowElevation = if (isPrimary && enabled) 12.dp else 4.dp,
        onClick = if (enabled) onClick else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = labelColor,
                fontFamily = NoirFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    val palette = NoirTheme.palette
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(NoirRadii.CardLarge),
                fillColor = palette.glassFallbackOpaque,
                elevated = true,
                useBlur = true,
                contentPadding = PaddingValues(22.dp)
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontFamily = NoirFont,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                content()
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        }
    }
}

@Composable
fun NoirSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = NoirTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                color = palette.textSecondary,
                fontFamily = NoirFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = palette.textMuted,
                    fontFamily = NoirFont,
                    fontSize = 12.sp
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

// Keep thin compatibility wrappers so any legacy call site compiles seamlessly into GlassCard/GlassSurface.
@Composable
fun NoirGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(NoirRadii.Card),
    backgroundColor: Color = NoirTheme.palette.glassFill,
    borderColor: Color = NoirTheme.palette.borderTopLeft,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) = GlassCard(
    modifier = modifier,
    shape = shape,
    fillColor = backgroundColor,
    elevated = elevated,
    accentBorder = borderColor.takeIf { it != NoirTheme.palette.borderSubtle && it != NoirTheme.palette.borderTopLeft },
    contentPadding = contentPadding,
    onClick = onClick,
    content = content
)

@Composable
fun NoirGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(NoirRadii.CardSmall),
    backgroundColor: Color = NoirTheme.palette.glassFill,
    borderColor: Color = NoirTheme.palette.borderTopLeft,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) = GlassSurface(
    modifier = modifier,
    shape = shape,
    fillColor = backgroundColor,
    topBorderColor = borderColor,
    shadowElevation = 0.dp
) {
    Box(contentAlignment = contentAlignment, content = content)
}
