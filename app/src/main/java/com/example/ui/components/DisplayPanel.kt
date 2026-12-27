package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.math.EvalErrorType
import com.example.ui.CalculatorUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun DisplayPanel(
    state: CalculatorUiState,
    showHistoryButton: Boolean,
    onHistoryClick: () -> Unit,
    onConverterClick: () -> Unit,
    onScientificToggle: () -> Unit,
    onCopyClick: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val exprScroll = rememberScrollState()
    val prevScroll = rememberScrollState()
    var dragAccum by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.displayExpression) {
        exprScroll.animateScrollTo(exprScroll.maxValue)
    }

    val errorMessage = when (state.errorType) {
        EvalErrorType.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
        EvalErrorType.INVALID -> stringResource(R.string.error_invalid)
        EvalErrorType.DOMAIN -> stringResource(R.string.error_domain)
        EvalErrorType.OVERFLOW -> stringResource(R.string.error_overflow)
        null -> null
    }

    val rawDisplay = state.displayExpression.ifEmpty { stringResource(R.string.expression_placeholder) }
    val targetFontSize = when {
        rawDisplay.length <= 9 -> 56.sp
        rawDisplay.length <= 13 -> 44.sp
        rawDisplay.length <= 18 -> 36.sp
        else -> 30.sp
    }

    val operatorTint = colors.primary
    val funcTint = colors.secondary
    val baseInk = if (state.expression.isEmpty()) {
        colors.onSurfaceVariant.copy(alpha = 0.45f)
    } else if (state.errorType != null) {
        colors.error
    } else {
        colors.onSurface
    }

    val styledExpression = remember(rawDisplay, operatorTint, funcTint, baseInk) {
        styleExpression(rawDisplay, baseInk, operatorTint, funcTint)
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccum += dragAmount
                            if (dragAccum < -48f) {
                                dragAccum = 0f
                                onBackspace()
                            }
                        }
                    )
                },
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Previous expression pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.displayLastExpression.isNotEmpty(),
                        enter = fadeIn() + slideInVertically { -it / 2 },
                        exit = fadeOut() + slideOutVertically { -it / 2 }
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(prevScroll),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.displayLastExpression,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 14.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Main Expression
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(exprScroll),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = styledExpression,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = if (state.justEvaluated) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = targetFontSize,
                            lineHeight = targetFontSize * 1.15f,
                            letterSpacing = (-1).sp,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.testTag("display_expression")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Live preview OR Error feedback
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    AnimatedContent(
                        targetState = errorMessage ?: state.previewResult,
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 3 }) togetherWith fadeOut()
                        },
                        label = "preview_transition"
                    ) { text ->
                        when {
                            errorMessage != null -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.errorContainer
                                ) {
                                    Text(
                                        text = errorMessage,
                                        color = colors.onErrorContainer,
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .testTag("display_error")
                                    )
                                }
                            }
                            text.isNotEmpty() -> {
                                Text(
                                    text = "= $text",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 22.sp,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("display_preview")
                                )
                            }
                            else -> {
                                Spacer(modifier = Modifier.height(1.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick Utility Action Bar under Display
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (showHistoryButton) {
                    IconButton(
                        onClick = onHistoryClick,
                        modifier = Modifier.testTag("action_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(R.string.action_history),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onConverterClick,
                    modifier = Modifier.testTag("action_converter_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Straighten,
                        contentDescription = stringResource(R.string.action_converter),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onScientificToggle,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (state.isScientificExpanded) {
                            colors.secondaryContainer
                        } else {
                            colors.surface.copy(alpha = 0f)
                        },
                        contentColor = if (state.isScientificExpanded) {
                            colors.onSecondaryContainer
                        } else {
                            colors.onSurfaceVariant
                        }
                    ),
                    modifier = Modifier.testTag("action_scientific_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Functions,
                        contentDescription = stringResource(R.string.action_scientific),
                        modifier = Modifier.size(22.dp)
                    )
                }

                AnimatedVisibility(visible = state.canCopyResult) {
                    IconButton(
                        onClick = onCopyClick,
                        modifier = Modifier.testTag("action_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Right-side Backspace button (long press via onClear accessible from AC key too)
            IconButton(
                onClick = onBackspace,
                enabled = state.expression.isNotEmpty() || state.errorType != null,
                modifier = Modifier.testTag("action_backspace_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = stringResource(R.string.action_backspace),
                    tint = if (state.expression.isNotEmpty() || state.errorType != null) {
                        colors.primary
                    } else {
                        colors.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun styleExpression(
    text: String,
    baseColor: androidx.compose.ui.graphics.Color,
    operatorColor: androidx.compose.ui.graphics.Color,
    funcColor: androidx.compose.ui.graphics.Color
): AnnotatedString = buildAnnotatedString {
    append(text)
    addStyle(SpanStyle(color = baseColor), 0, text.length)
    val opChars = setOf('+', '−', '×', '÷', '^', '%')
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        when {
            ch in opChars -> {
                addStyle(SpanStyle(color = operatorColor, fontWeight = FontWeight.SemiBold), i, i + 1)
                i++
            }
            ch == '√' || ch == 'π' || ch == '!' -> {
                addStyle(SpanStyle(color = funcColor, fontWeight = FontWeight.Medium), i, i + 1)
                i++
            }
            ch.isLetter() -> {
                val start = i
                while (i < text.length && text[i].isLetter()) i++
                addStyle(SpanStyle(color = funcColor, fontWeight = FontWeight.Medium), start, i)
            }
            else -> i++
        }
    }
}
