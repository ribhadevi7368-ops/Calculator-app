package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.math.AngleMode
import com.example.ui.components.CalcKey
import com.example.ui.components.CalcKeyRole
import com.example.ui.components.ConverterBottomSheet
import com.example.ui.components.DisplayPanel
import com.example.ui.components.HistoryBottomSheet
import com.example.ui.components.HistoryPanelContent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showHistorySheet by remember { mutableStateOf(false) }
    var showConverterSheet by remember { mutableStateOf(false) }

    val copiedMsg = stringResource(R.string.copied_to_clipboard)
    val clearedMsg = stringResource(R.string.history_cleared)

    val copyResult: () -> Unit = {
        val text = state.resultToCopy
        if (text.isNotEmpty()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Calc Result", text))
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = "$copiedMsg: $text",
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpanded = maxWidth >= 600.dp

            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Left: Calculator Workstation
                    Column(
                        modifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight()
                    ) {
                        CalcTopBar(
                            angleMode = state.angleMode,
                            themePreference = state.themePreference,
                            hapticsEnabled = state.hapticsEnabled,
                            onToggleAngleMode = viewModel::onToggleAngleMode,
                            onCycleTheme = viewModel::onCycleTheme,
                            onToggleHaptics = viewModel::onToggleHaptics
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        DisplayPanel(
                            state = state,
                            showHistoryButton = false,
                            onHistoryClick = { showHistorySheet = true },
                            onConverterClick = { showConverterSheet = true },
                            onScientificToggle = viewModel::onToggleScientific,
                            onCopyClick = copyResult,
                            onBackspace = viewModel::onBackspace,
                            onClear = viewModel::onClear
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ScientificRibbon(
                            visible = state.isScientificExpanded,
                            isInverse = state.isInverseMode,
                            hapticsEnabled = state.hapticsEnabled,
                            onToggleInverse = viewModel::onToggleInverse,
                            onFunction = viewModel::onFunction,
                            onConstant = viewModel::onConstant,
                            onOperator = viewModel::onOperator
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StandardKeypad(
                            state = state,
                            keyGap = 10.dp,
                            viewModel = viewModel,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Right: Persistent History Tape Supporting Pane
                    Surface(
                        modifier = Modifier
                            .weight(0.85f)
                            .widthIn(min = 260.dp, max = 380.dp)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                        )
                    ) {
                        HistoryPanelContent(
                            history = state.history,
                            onUseExpression = viewModel::onUseHistoryExpression,
                            onUseResult = viewModel::onUseHistoryResult,
                            onDeleteEntry = viewModel::onDeleteHistoryEntry,
                            onClearAll = {
                                viewModel.onClearHistory()
                                scope.launch {
                                    snackbarHostState.showSnackbar(clearedMsg)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                // Compact Handheld Portrait Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp, bottom = 14.dp)
                ) {
                    CalcTopBar(
                        angleMode = state.angleMode,
                        themePreference = state.themePreference,
                        hapticsEnabled = state.hapticsEnabled,
                        onToggleAngleMode = viewModel::onToggleAngleMode,
                        onCycleTheme = viewModel::onCycleTheme,
                        onToggleHaptics = viewModel::onToggleHaptics
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DisplayPanel(
                        state = state,
                        showHistoryButton = true,
                        onHistoryClick = { showHistorySheet = true },
                        onConverterClick = { showConverterSheet = true },
                        onScientificToggle = viewModel::onToggleScientific,
                        onCopyClick = copyResult,
                        onBackspace = viewModel::onBackspace,
                        onClear = viewModel::onClear
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ScientificRibbon(
                        visible = state.isScientificExpanded,
                        isInverse = state.isInverseMode,
                        hapticsEnabled = state.hapticsEnabled,
                        onToggleInverse = viewModel::onToggleInverse,
                        onFunction = viewModel::onFunction,
                        onConstant = viewModel::onConstant,
                        onOperator = viewModel::onOperator
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StandardKeypad(
                        state = state,
                        keyGap = 10.dp,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showHistorySheet) {
        HistoryBottomSheet(
            history = state.history,
            onUseExpression = viewModel::onUseHistoryExpression,
            onUseResult = viewModel::onUseHistoryResult,
            onDeleteEntry = viewModel::onDeleteHistoryEntry,
            onClearAll = {
                viewModel.onClearHistory()
                scope.launch {
                    snackbarHostState.showSnackbar(clearedMsg)
                }
            },
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showConverterSheet) {
        ConverterBottomSheet(
            state = state.converter,
            onCategorySelected = viewModel::onConverterCategory,
            onFromUnitSelected = viewModel::onConverterFromUnit,
            onToUnitSelected = viewModel::onConverterToUnit,
            onSwapUnits = viewModel::onConverterSwapUnits,
            onInputChange = viewModel::onConverterInputChange,
            onUseInCalculator = viewModel::onSendConverterResultToCalc,
            onDismiss = { showConverterSheet = false }
        )
    }
}

@Composable
private fun CalcTopBar(
    angleMode: AngleMode,
    themePreference: ThemePreference,
    hapticsEnabled: Boolean,
    onToggleAngleMode: () -> Unit,
    onCycleTheme: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    val themeIcon = when (themePreference) {
        ThemePreference.SYSTEM -> Icons.Outlined.BrightnessAuto
        ThemePreference.LIGHT -> Icons.Outlined.LightMode
        ThemePreference.DARK -> Icons.Outlined.DarkMode
    }
    val themeDesc = when (themePreference) {
        ThemePreference.SYSTEM -> stringResource(R.string.theme_system)
        ThemePreference.LIGHT -> stringResource(R.string.theme_light)
        ThemePreference.DARK -> stringResource(R.string.theme_dark)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand Badge + Wordmark
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrandMark()
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = (-0.5).sp,
                color = colors.onBackground
            )
        }

        // Right Controls: DEG/RAD Pill + Theme Toggle + Menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.secondaryContainer.copy(alpha = 0.7f))
                    .clickable(onClick = onToggleAngleMode)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("angle_mode_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (angleMode == AngleMode.DEG) {
                        stringResource(R.string.mode_deg)
                    } else {
                        stringResource(R.string.mode_rad)
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = colors.onSecondaryContainer
                )
            }

            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier.testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = themeIcon,
                    contentDescription = themeDesc,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("more_options_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_haptics),
                                fontFamily = SpaceGroteskFamily
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            if (hapticsEnabled) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.primary
                                )
                            }
                        },
                        onClick = {
                            onToggleHaptics()
                            menuExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandMark() {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(colors.onBackground)
            )
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(colors.outline)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(colors.outline)
            )
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(colors.primary)
            )
        }
    }
}

@Composable
private fun ScientificRibbon(
    visible: Boolean,
    isInverse: Boolean,
    hapticsEnabled: Boolean,
    onToggleInverse: () -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onOperator: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalcKey(
                    label = "INV",
                    role = if (isInverse) CalcKeyRole.SCIENTIFIC_ACTIVE else CalcKeyRole.SCIENTIFIC,
                    onClick = onToggleInverse,
                    contentDescriptionText = stringResource(R.string.key_inverse),
                    testTag = "sci_inv",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                CalcKey(
                    label = if (isInverse) "asin" else "sin",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onFunction(if (isInverse) "asin(" else "sin(") },
                    testTag = "sci_sin",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                CalcKey(
                    label = if (isInverse) "acos" else "cos",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onFunction(if (isInverse) "acos(" else "cos(") },
                    testTag = "sci_cos",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                CalcKey(
                    label = if (isInverse) "atan" else "tan",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onFunction(if (isInverse) "atan(" else "tan(") },
                    testTag = "sci_tan",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                CalcKey(
                    label = if (isInverse) "eˣ" else "ln",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onFunction(if (isInverse) "e^" else "ln(") },
                    testTag = "sci_ln",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalcKey(
                    label = if (isInverse) "10ˣ" else "log",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onFunction(if (isInverse) "10^" else "log(") },
                    testTag = "sci_log",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                CalcKey(
                    label = if (isInverse) "x²" else "√",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onFunction(if (isInverse) "x²" else "√(") },
                    contentDescriptionText = stringResource(if (isInverse) R.string.key_square else R.string.key_sqrt),
                    testTag = "sci_sqrt",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                CalcKey(
                    label = "xʸ",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onOperator("^") },
                    contentDescriptionText = stringResource(R.string.key_power),
                    testTag = "sci_pow",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                CalcKey(
                    label = "x!",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onFunction("!") },
                    contentDescriptionText = stringResource(R.string.key_factorial),
                    testTag = "sci_fact",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                CalcKey(
                    label = if (isInverse) "e" else "π",
                    role = CalcKeyRole.SCIENTIFIC,
                    onClick = { onConstant(if (isInverse) "e" else "π") },
                    contentDescriptionText = stringResource(if (isInverse) R.string.key_euler else R.string.key_pi),
                    testTag = "sci_const",
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
            }
        }
    }
}

@Composable
private fun StandardKeypad(
    state: CalculatorUiState,
    keyGap: Dp,
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val haptics = state.hapticsEnabled

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(keyGap)
    ) {
        // Row 1: AC | ( ) | % | ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            CalcKey(
                label = "AC",
                role = CalcKeyRole.CLEAR,
                onClick = viewModel::onClear,
                contentDescriptionText = stringResource(R.string.key_clear),
                testTag = "key_ac",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CalcKey(
                label = "( )",
                role = CalcKeyRole.UTILITY,
                onClick = viewModel::onParentheses,
                contentDescriptionText = stringResource(R.string.key_parens),
                testTag = "key_parens",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CalcKey(
                label = "%",
                role = CalcKeyRole.UTILITY,
                onClick = viewModel::onPercent,
                contentDescriptionText = stringResource(R.string.key_percent),
                testTag = "key_percent",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CalcKey(
                label = "÷",
                role = CalcKeyRole.OPERATOR,
                onClick = { viewModel.onOperator("÷") },
                contentDescriptionText = stringResource(R.string.key_divide),
                testTag = "key_divide",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 2: 7 | 8 | 9 | ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            listOf("7", "8", "9").forEach { digit ->
                CalcKey(
                    label = digit,
                    role = CalcKeyRole.DIGIT,
                    onClick = { viewModel.onDigit(digit) },
                    testTag = "key_$digit",
                    hapticsEnabled = haptics,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            CalcKey(
                label = "×",
                role = CalcKeyRole.OPERATOR,
                onClick = { viewModel.onOperator("×") },
                contentDescriptionText = stringResource(R.string.key_multiply),
                testTag = "key_multiply",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 3: 4 | 5 | 6 | −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            listOf("4", "5", "6").forEach { digit ->
                CalcKey(
                    label = digit,
                    role = CalcKeyRole.DIGIT,
                    onClick = { viewModel.onDigit(digit) },
                    testTag = "key_$digit",
                    hapticsEnabled = haptics,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            CalcKey(
                label = "−",
                role = CalcKeyRole.OPERATOR,
                onClick = { viewModel.onOperator("−") },
                contentDescriptionText = stringResource(R.string.key_subtract),
                testTag = "key_subtract",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 4: 1 | 2 | 3 | +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            listOf("1", "2", "3").forEach { digit ->
                CalcKey(
                    label = digit,
                    role = CalcKeyRole.DIGIT,
                    onClick = { viewModel.onDigit(digit) },
                    testTag = "key_$digit",
                    hapticsEnabled = haptics,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            CalcKey(
                label = "+",
                role = CalcKeyRole.OPERATOR,
                onClick = { viewModel.onOperator("+") },
                contentDescriptionText = stringResource(R.string.key_add),
                testTag = "key_add",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 5: ± | 0 | . | =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            CalcKey(
                label = "±",
                role = CalcKeyRole.DIGIT,
                onClick = viewModel::onToggleSign,
                contentDescriptionText = stringResource(R.string.key_toggle_sign),
                testTag = "key_toggle_sign",
                hapticsEnabled = haptics,
                fontSize = 24.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CalcKey(
                label = "0",
                role = CalcKeyRole.DIGIT,
                onClick = { viewModel.onDigit("0") },
                testTag = "key_0",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CalcKey(
                label = ".",
                role = CalcKeyRole.DIGIT,
                onClick = viewModel::onDecimal,
                contentDescriptionText = stringResource(R.string.key_decimal),
                testTag = "key_decimal",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CalcKey(
                label = "=",
                role = CalcKeyRole.EQUALS,
                onClick = viewModel::onEquals,
                contentDescriptionText = stringResource(R.string.key_equals),
                testTag = "key_equals",
                hapticsEnabled = haptics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}
