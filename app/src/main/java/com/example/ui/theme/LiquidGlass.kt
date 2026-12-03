package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Monochrome Liquid Glass surface with translucent gradient fill, specular rim highlight,
 * crisp hairline border, and spring-physics press response that respects reduced-motion settings.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalIkotGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && !reducedMotion) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glass_press_scale"
    )

    val fillColor = if (elevated) tokens.glassFillElevated else tokens.glassFill
    val glassBrush = Brush.verticalGradient(
        colors = listOf(
            tokens.glassHighlight.copy(alpha = if (tokens.isDark) 0.14f else 0.72f),
            fillColor,
            fillColor.copy(alpha = if (tokens.isDark) 0.94f else 0.92f)
        )
    )

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            role = Role.Button,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (elevated) 10.dp else 4.dp,
                shape = shape,
                ambientColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)
            )
            .clip(shape)
            .background(brush = glassBrush)
            .border(width = 0.85.dp, color = tokens.glassBorder, shape = shape)
            .then(clickableModifier)
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    elevated: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalIkotGlassTokens.current
    val fillColor = if (elevated) tokens.glassFillElevated else tokens.glassFill
    val glassBrush = Brush.verticalGradient(
        colors = listOf(
            tokens.glassHighlight.copy(alpha = if (tokens.isDark) 0.12f else 0.65f),
            fillColor
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush = glassBrush)
            .border(width = 0.85.dp, color = tokens.glassBorder, shape = shape),
        content = content
    )
}

@Composable
fun MonochromeBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    inverted: Boolean = false
) {
    val tokens = LocalIkotGlassTokens.current
    val container = if (inverted) tokens.badgeBg else MaterialTheme.colorScheme.surfaceVariant
    val contentColor = if (inverted) tokens.badgeFg else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = container,
        contentColor = contentColor,
        border = BorderStroke(0.75.dp, tokens.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MonochromeDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 0.75.dp
) {
    val tokens = LocalIkotGlassTokens.current
    Box(
        modifier = modifier
            .background(tokens.hairline)
            .size(height = thickness, width = Dp.Unspecified)
    )
}
