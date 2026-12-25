package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalGlassStyle

/**
 * Full-screen adaptive backdrop.
 * When Liquid Glass is ON: draws soft ambient radial gradient glow orbs with optional
 * GPU blur on Android 12+ behind translucent frosted cards.
 * When Liquid Glass is OFF: renders a clean flat Material 3 background for maximum battery efficiency.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassStyle.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (glass.liquidGlassEnabled) {
                    Brush.verticalGradient(listOf(glass.bgTop, glass.bgBottom))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                }
            )
    ) {
        if (glass.liquidGlassEnabled) {
            val orbModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.fillMaxSize().blur(48.dp)
            } else {
                Modifier.fillMaxSize()
            }
            Canvas(modifier = orbModifier) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.orbPrimary, Color.Transparent),
                        center = Offset(w * 0.15f, h * 0.12f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.15f, h * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.orbSecondary, Color.Transparent),
                        center = Offset(w * 0.9f, h * 0.36f),
                        radius = w * 0.58f
                    ),
                    radius = w * 0.58f,
                    center = Offset(w * 0.9f, h * 0.36f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.orbTertiary, Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.85f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.25f, h * 0.85f)
                )
            }
        }
        content()
    }
}

/**
 * Reusable frosted glass card with subtle top-edge specular reflection rim.
 * Gracefully turns into a solid Material 3 card when Liquid Glass Mode is OFF.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color? = null,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassStyle.current
    val fill = containerColor ?: glass.cardFill
    val borderBrush = if (glass.liquidGlassEnabled) {
        Brush.verticalGradient(
            colors = listOf(glass.borderHighlightTop, glass.borderColor.copy(alpha = 0.45f))
        )
    } else {
        Brush.verticalGradient(listOf(glass.borderColor, glass.borderColor))
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    val shadowMod = if (glass.liquidGlassEnabled && !glass.isDark) {
        Modifier.shadow(
            elevation = 6.dp,
            shape = shape,
            ambientColor = glass.shadowColor,
            spotColor = glass.shadowColor
        )
    } else if (!glass.isDark) {
        Modifier.shadow(elevation = 2.dp, shape = shape, ambientColor = glass.shadowColor, spotColor = glass.shadowColor)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(
                if (glass.liquidGlassEnabled) {
                    Brush.verticalGradient(
                        listOf(
                            fill.copy(alpha = (fill.alpha + 0.10f).coerceAtMost(0.96f)),
                            fill
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(fill, fill))
                }
            )
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

enum class CalcKeyType { NUMBER, OPERATOR, FUNCTION, EQUALS, CLEAR }

/**
 * Responsive calculator keypad button with spring press scale, optional haptics,
 * ripple indication, and White Liquid Glass reflection styling.
 */
@Composable
fun CalcKeyButton(
    label: String,
    modifier: Modifier = Modifier,
    keyType: CalcKeyType = CalcKeyType.NUMBER,
    hapticEnabled: Boolean = true,
    fontSize: TextUnit = 24.sp,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val glass = LocalGlassStyle.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && glass.liquidGlassEnabled) 0.93f else if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "keyScale"
    )

    val shape = RoundedCornerShape(if (glass.liquidGlassEnabled) 24.dp else 18.dp)

    val bgBrush = when (keyType) {
        CalcKeyType.EQUALS -> Brush.linearGradient(
            colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
        )
        CalcKeyType.OPERATOR -> Brush.verticalGradient(
            listOf(glass.keyOperatorFill, glass.keyOperatorFill)
        )
        CalcKeyType.FUNCTION -> Brush.verticalGradient(
            listOf(glass.keyFunctionFill, glass.keyFunctionFill)
        )
        CalcKeyType.CLEAR -> Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.error.copy(alpha = if (glass.liquidGlassEnabled) 0.14f else 0.12f),
                MaterialTheme.colorScheme.error.copy(alpha = if (glass.liquidGlassEnabled) 0.10f else 0.09f)
            )
        )
        CalcKeyType.NUMBER -> Brush.verticalGradient(
            listOf(
                glass.keyFill.copy(alpha = (glass.keyFill.alpha + 0.06f).coerceAtMost(1f)),
                glass.keyFill
            )
        )
    }

    val textColor = when (keyType) {
        CalcKeyType.EQUALS -> Color.White
        CalcKeyType.OPERATOR -> MaterialTheme.colorScheme.secondary
        CalcKeyType.FUNCTION -> MaterialTheme.colorScheme.primary
        CalcKeyType.CLEAR -> MaterialTheme.colorScheme.error
        CalcKeyType.NUMBER -> MaterialTheme.colorScheme.onSurface
    }

    val borderBrush = if (keyType == CalcKeyType.EQUALS) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.Transparent))
    } else if (glass.liquidGlassEnabled) {
        Brush.verticalGradient(listOf(glass.borderHighlightTop, glass.borderColor.copy(alpha = 0.2f)))
    } else {
        Brush.verticalGradient(listOf(glass.borderColor.copy(alpha = 0.5f), glass.borderColor.copy(alpha = 0.5f)))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .scale(scale)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true)
            ) {
                if (hapticEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
    ) {
        Text(
            text = label,
            fontSize = fontSize,
            fontWeight = if (keyType == CalcKeyType.NUMBER) FontWeight.Medium else FontWeight.SemiBold,
            fontFamily = if (keyType == CalcKeyType.NUMBER) {
                com.example.ui.theme.JetBrainsMono
            } else {
                com.example.ui.theme.PlusJakartaSans
            },
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun GlassPillTabs(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassStyle.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(glass.keyFill)
            .border(1.dp, glass.borderColor, RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                label = "pillBg"
            )
            val fg by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "pillFg"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(38.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassBadge(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}
