package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

enum class CalcKeyRole {
    DIGIT,
    OPERATOR,
    UTILITY,
    CLEAR,
    EQUALS,
    SCIENTIFIC,
    SCIENTIFIC_ACTIVE
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalcKey(
    label: String,
    role: CalcKeyRole,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescriptionText: String = label,
    testTag: String = "key_${label.lowercase()}",
    hapticsEnabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    fontSize: TextUnit? = null
) {
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "key_scale"
    )

    val containerColor: Color
    val contentColor: Color
    val borderStroke: BorderStroke?
    val resolvedFontSize: TextUnit
    val resolvedFontWeight: FontWeight
    val resolvedFontFamily = when (role) {
        CalcKeyRole.SCIENTIFIC, CalcKeyRole.SCIENTIFIC_ACTIVE -> JetBrainsMonoFamily
        else -> SpaceGroteskFamily
    }
    val shape = when (role) {
        CalcKeyRole.SCIENTIFIC, CalcKeyRole.SCIENTIFIC_ACTIVE -> RoundedCornerShape(14.dp)
        CalcKeyRole.EQUALS -> RoundedCornerShape(26.dp)
        else -> RoundedCornerShape(22.dp)
    }

    when (role) {
        CalcKeyRole.DIGIT -> {
            containerColor = colors.surfaceContainerLowest
            contentColor = colors.onSurface
            borderStroke = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f))
            resolvedFontSize = fontSize ?: 28.sp
            resolvedFontWeight = FontWeight.Medium
        }
        CalcKeyRole.OPERATOR -> {
            containerColor = colors.primaryContainer
            contentColor = colors.onPrimaryContainer
            borderStroke = BorderStroke(1.dp, colors.primary.copy(alpha = 0.14f))
            resolvedFontSize = fontSize ?: 30.sp
            resolvedFontWeight = FontWeight.SemiBold
        }
        CalcKeyRole.UTILITY -> {
            containerColor = colors.surfaceContainer
            contentColor = colors.onSurface
            borderStroke = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
            resolvedFontSize = fontSize ?: 22.sp
            resolvedFontWeight = FontWeight.Medium
        }
        CalcKeyRole.CLEAR -> {
            containerColor = colors.secondaryContainer
            contentColor = colors.onSecondaryContainer
            borderStroke = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.2f))
            resolvedFontSize = fontSize ?: 20.sp
            resolvedFontWeight = FontWeight.Bold
        }
        CalcKeyRole.EQUALS -> {
            containerColor = colors.primary
            contentColor = colors.onPrimary
            borderStroke = null
            resolvedFontSize = fontSize ?: 32.sp
            resolvedFontWeight = FontWeight.SemiBold
        }
        CalcKeyRole.SCIENTIFIC -> {
            containerColor = colors.surfaceContainerLow
            contentColor = colors.onSurfaceVariant
            borderStroke = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
            resolvedFontSize = fontSize ?: 14.sp
            resolvedFontWeight = FontWeight.Medium
        }
        CalcKeyRole.SCIENTIFIC_ACTIVE -> {
            containerColor = colors.secondary
            contentColor = colors.onSecondary
            borderStroke = null
            resolvedFontSize = fontSize ?: 14.sp
            resolvedFontWeight = FontWeight.SemiBold
        }
    }

    val shadowElevation = when {
        role == CalcKeyRole.EQUALS -> 4.dp
        role == CalcKeyRole.DIGIT -> 1.dp
        else -> 0.dp
    }

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    if (hapticsEnabled) {
                        val feedback = if (role == CalcKeyRole.EQUALS) {
                            HapticFeedbackType.LongPress
                        } else {
                            HapticFeedbackType.TextHandleMove
                        }
                        haptic.performHapticFeedback(feedback)
                    }
                    onClick()
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        if (hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        longAction()
                    }
                }
            )
            .semantics { contentDescription = contentDescriptionText }
            .testTag(testTag),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = borderStroke,
        shadowElevation = shadowElevation,
        tonalElevation = if (role == CalcKeyRole.DIGIT) 1.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = resolvedFontFamily,
                fontSize = resolvedFontSize,
                fontWeight = resolvedFontWeight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
