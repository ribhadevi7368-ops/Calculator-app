package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.CalculationEntry
import com.example.data.CalculatorPreferences
import com.example.math.AngleMode
import com.example.math.ConverterCategory
import com.example.math.ConversionUnit
import com.example.math.EvalErrorType
import com.example.math.EvalResult
import com.example.math.MathEvaluator
import com.example.math.UnitConverter
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ConverterUiState(
    val category: ConverterCategory = ConverterCategory.LENGTH,
    val fromUnit: ConversionUnit = UnitConverter.unitsByCategory.getValue(ConverterCategory.LENGTH)[1], // km
    val toUnit: ConversionUnit = UnitConverter.unitsByCategory.getValue(ConverterCategory.LENGTH)[4], // mi
    val inputText: String = "1",
    val outputText: String = UnitConverter.formatValue(
        UnitConverter.convert(
            1.0,
            UnitConverter.unitsByCategory.getValue(ConverterCategory.LENGTH)[1],
            UnitConverter.unitsByCategory.getValue(ConverterCategory.LENGTH)[4],
            ConverterCategory.LENGTH
        )
    )
)

data class CalculatorUiState(
    val expression: String = "",
    val lastExpression: String = "",
    val previewResult: String = "",
    val previewRaw: String = "",
    val errorType: EvalErrorType? = null,
    val justEvaluated: Boolean = false,
    val angleMode: AngleMode = AngleMode.DEG,
    val isScientificExpanded: Boolean = false,
    val isInverseMode: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val history: List<CalculationEntry> = emptyList(),
    val converter: ConverterUiState = ConverterUiState()
) {
    val displayExpression: String
        get() = MathEvaluator.formatExpressionForDisplay(expression)

    val displayLastExpression: String
        get() = MathEvaluator.formatExpressionForDisplay(lastExpression)

    val canCopyResult: Boolean
        get() = previewRaw.isNotEmpty() || (justEvaluated && expression.isNotEmpty() && errorType == null)

    val resultToCopy: String
        get() = if (justEvaluated && expression.isNotEmpty() && errorType == null) {
            expression.replace("−", "-")
        } else {
            previewRaw
        }
}

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = CalculatorPreferences(application)

    private val _uiState = MutableStateFlow(
        CalculatorUiState(
            angleMode = prefs.loadAngleMode(),
            hapticsEnabled = prefs.loadHapticsEnabled(),
            themePreference = prefs.loadThemePreference(),
            history = prefs.loadHistory()
        )
    )
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private val operators = setOf('+', '−', '×', '÷', '^')
    private val functionPrefixes = listOf("asin(", "acos(", "atan(", "sin(", "cos(", "tan(", "ln(", "log(", "√(")

    fun onDigit(digit: String) {
        updateExpression { state ->
            val base = if (state.justEvaluated) "" else state.expression
            // Prevent multiple leading zeros in the current numeric segment
            val segment = currentNumberSegment(base)
            if (segment == "0" && digit == "0") return@updateExpression base
            val nextBase = if (segment == "0") base.dropLast(1) else base
            nextBase + digit
        }
    }

    fun onDecimal() {
        updateExpression { state ->
            val base = if (state.justEvaluated) "" else state.expression
            val segment = currentNumberSegment(base)
            if (segment.contains('.')) return@updateExpression base
            val last = base.lastOrNull()
            if (base.isEmpty() || last in operators || last == '(') {
                "${base}0."
            } else {
                "$base."
            }
        }
    }

    fun onOperator(op: String) {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) {
                // Allow starting with unary minus only
                if (op == "−") {
                    return@update recalculate(state.copy(expression = "−", justEvaluated = false, errorType = null))
                }
                return@update state
            }
            val nextExpr = when {
                expr == "−" && op != "−" -> return@update state
                expr.lastOrNull() in operators -> {
                    // Replace trailing binary operator cleanly
                    expr.dropLast(1) + op
                }
                expr.lastOrNull() == '(' && op != "−" -> return@update state
                else -> expr + op
            }
            recalculate(state.copy(expression = nextExpr, justEvaluated = false, errorType = null))
        }
    }

    fun onParentheses() {
        updateExpression { state ->
            val base = if (state.justEvaluated) "" else state.expression
            val openCount = base.count { it == '(' }
            val closeCount = base.count { it == ')' }
            val last = base.lastOrNull()

            val shouldClose = openCount > closeCount &&
                last != null &&
                (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '%' || last == '!')

            base + if (shouldClose) ")" else "("
        }
    }

    fun onPercent() {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) return@update state
            val last = expr.last()
            if (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!') {
                recalculate(state.copy(expression = "$expr%", justEvaluated = false, errorType = null))
            } else {
                state
            }
        }
    }

    fun onToggleSign() {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) {
                return@update recalculate(state.copy(expression = "−", justEvaluated = false, errorType = null))
            }
            if (expr == "−") {
                return@update recalculate(state.copy(expression = "", justEvaluated = false, errorType = null))
            }
            // If just a single number (possibly negated), flip directly
            val simpleNumber = Regex("""^−?\d*\.?\d+$""")
            if (simpleNumber.matches(expr)) {
                val toggled = if (expr.startsWith("−")) expr.drop(1) else "−$expr"
                return@update recalculate(state.copy(expression = toggled, justEvaluated = false, errorType = null))
            }

            // Otherwise toggle sign of the trailing numeric segment using (−num)
            var idx = expr.length - 1
            while (idx >= 0 && (expr[idx].isDigit() || expr[idx] == '.')) idx--
            val number = expr.substring(idx + 1)
            val prefix = expr.substring(0, idx + 1)

            val toggled = when {
                number.isEmpty() -> {
                    if (expr.endsWith("(−")) expr.dropLast(2) else "$expr(−"
                }
                prefix.endsWith("(−") -> {
                    // Unwrap (−number
                    prefix.dropLast(2) + number
                }
                prefix.isEmpty() -> "−$number"
                else -> "$prefix(−$number"
            }
            recalculate(state.copy(expression = toggled, justEvaluated = false, errorType = null))
        }
    }

    fun onFunction(funcToken: String) {
        updateExpression { state ->
            val base = if (state.justEvaluated && state.errorType == null) {
                when (funcToken) {
                    "x²" -> "(${state.expression})^2"
                    "1/x" -> "1÷(${state.expression})"
                    "!" -> "${state.expression}!"
                    "e^" -> "e^(${state.expression})"
                    "10^" -> "10^(${state.expression})"
                    else -> "$funcToken${state.expression})"
                }
            } else {
                val expr = state.expression
                when (funcToken) {
                    "x²" -> if (expr.isEmpty() || expr.last() in operators || expr.last() == '(') expr else "$expr^2"
                    "1/x" -> "${expr}1÷("
                    "!" -> if (expr.isEmpty() || expr.last() in operators || expr.last() == '(') expr else "$expr!"
                    "e^" -> "${expr}e^("
                    "10^" -> "${expr}10^("
                    else -> expr + funcToken
                }
            }
            base
        }
    }

    fun onConstant(constant: String) {
        updateExpression { state ->
            val base = if (state.justEvaluated) "" else state.expression
            base + constant
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) return@update state
            if (state.errorType != null) {
                return@update state.copy(errorType = null, justEvaluated = false)
            }
            val matchedPrefix = functionPrefixes.firstOrNull { expr.endsWith(it) }
            val nextExpr = if (matchedPrefix != null) {
                expr.dropLast(matchedPrefix.length)
            } else {
                expr.dropLast(1)
            }
            recalculate(state.copy(expression = nextExpr, justEvaluated = false, errorType = null))
        }
    }

    fun onClear() {
        _uiState.update { state ->
            state.copy(
                expression = "",
                lastExpression = "",
                previewResult = "",
                previewRaw = "",
                errorType = null,
                justEvaluated = false
            )
        }
    }

    fun onEquals() {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) return@update state
            when (val result = MathEvaluator.evaluate(expr, state.angleMode)) {
                is EvalResult.Success -> {
                    val prettyResultExpr = result.rawValue.replace("-", "−")
                    val shouldSave = expr != prettyResultExpr && !state.justEvaluated
                    val updatedHistory = if (shouldSave) {
                        val entry = CalculationEntry(
                            id = System.nanoTime(),
                            expression = expr,
                            resultRaw = result.rawValue,
                            resultFormatted = result.formattedValue,
                            timestampMillis = System.currentTimeMillis()
                        )
                        (listOf(entry) + state.history).take(60).also { prefs.saveHistory(it) }
                    } else {
                        state.history
                    }
                    state.copy(
                        lastExpression = expr,
                        expression = prettyResultExpr,
                        previewResult = "",
                        previewRaw = result.rawValue,
                        errorType = null,
                        justEvaluated = true,
                        history = updatedHistory
                    )
                }
                is EvalResult.Error -> {
                    state.copy(errorType = result.type, previewResult = "", previewRaw = "")
                }
                EvalResult.Empty -> state
            }
        }
    }

    fun onToggleScientific() {
        _uiState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
    }

    fun onToggleInverse() {
        _uiState.update { it.copy(isInverseMode = !it.isInverseMode) }
    }

    fun onToggleAngleMode() {
        _uiState.update { state ->
            val next = if (state.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
            prefs.saveAngleMode(next)
            recalculate(state.copy(angleMode = next))
        }
    }

    fun onCycleTheme() {
        _uiState.update { state ->
            val next = when (state.themePreference) {
                ThemePreference.SYSTEM -> ThemePreference.LIGHT
                ThemePreference.LIGHT -> ThemePreference.DARK
                ThemePreference.DARK -> ThemePreference.SYSTEM
            }
            prefs.saveThemePreference(next)
            state.copy(themePreference = next)
        }
    }

    fun onToggleHaptics() {
        _uiState.update { state ->
            val next = !state.hapticsEnabled
            prefs.saveHapticsEnabled(next)
            state.copy(hapticsEnabled = next)
        }
    }

    fun onUseHistoryExpression(entry: CalculationEntry) {
        _uiState.update { state ->
            recalculate(
                state.copy(
                    expression = entry.expression,
                    lastExpression = "",
                    justEvaluated = false,
                    errorType = null
                )
            )
        }
    }

    fun onUseHistoryResult(entry: CalculationEntry) {
        _uiState.update { state ->
            val valStr = entry.resultRaw.replace("-", "−")
            val nextExpr = if (state.expression.isEmpty() || state.justEvaluated) {
                valStr
            } else {
                val last = state.expression.last()
                if (last in operators || last == '(') state.expression + valStr else valStr
            }
            recalculate(
                state.copy(
                    expression = nextExpr,
                    justEvaluated = false,
                    errorType = null
                )
            )
        }
    }

    fun onDeleteHistoryEntry(id: Long) {
        _uiState.update { state ->
            val updated = state.history.filterNot { it.id == id }
            prefs.saveHistory(updated)
            state.copy(history = updated)
        }
    }

    fun onClearHistory() {
        prefs.saveHistory(emptyList())
        _uiState.update { it.copy(history = emptyList()) }
    }

    // --- Unit Converter Actions ---
    fun onConverterCategory(category: ConverterCategory) {
        val units = UnitConverter.unitsByCategory.getValue(category)
        val from = units.first()
        val to = units.getOrElse(1) { units.first() }
        _uiState.update { state ->
            val currentInput = state.converter.inputText
            state.copy(
                converter = computeConversion(
                    state.converter.copy(category = category, fromUnit = from, toUnit = to, inputText = currentInput)
                )
            )
        }
    }

    fun onConverterFromUnit(unit: ConversionUnit) {
        _uiState.update { state ->
            state.copy(converter = computeConversion(state.converter.copy(fromUnit = unit)))
        }
    }

    fun onConverterToUnit(unit: ConversionUnit) {
        _uiState.update { state ->
            state.copy(converter = computeConversion(state.converter.copy(toUnit = unit)))
        }
    }

    fun onConverterSwapUnits() {
        _uiState.update { state ->
            val c = state.converter
            state.copy(converter = computeConversion(c.copy(fromUnit = c.toUnit, toUnit = c.fromUnit)))
        }
    }

    fun onConverterInputChange(text: String) {
        val filtered = text.filterIndexed { index, ch ->
            ch.isDigit() || ch == '.' || (ch == '-' && index == 0)
        }
        if (filtered.count { it == '.' } > 1) return
        _uiState.update { state ->
            state.copy(converter = computeConversion(state.converter.copy(inputText = filtered)))
        }
    }

    fun onSendConverterResultToCalc() {
        val conv = _uiState.value.converter
        val value = conv.inputText.toDoubleOrNull() ?: return
        val converted = UnitConverter.convert(value, conv.fromUnit, conv.toUnit, conv.category)
        val raw = if (converted == 0.0) "0" else {
            val formatted = UnitConverter.formatValue(converted).replace(",", "").replace("−", "-")
            formatted
        }
        _uiState.update { state ->
            recalculate(
                state.copy(
                    expression = raw.replace("-", "−"),
                    lastExpression = "${conv.inputText} ${conv.fromUnit.symbol} → ${conv.toUnit.symbol}",
                    justEvaluated = true,
                    errorType = null
                )
            )
        }
    }

    private fun computeConversion(conv: ConverterUiState): ConverterUiState {
        val num = conv.inputText.toDoubleOrNull()
        val output = if (num == null) {
            "—"
        } else {
            val res = UnitConverter.convert(num, conv.fromUnit, conv.toUnit, conv.category)
            UnitConverter.formatValue(res)
        }
        return conv.copy(outputText = output)
    }

    private fun updateExpression(transform: (CalculatorUiState) -> String) {
        _uiState.update { state ->
            val nextExpr = transform(state)
            recalculate(state.copy(expression = nextExpr, justEvaluated = false, errorType = null))
        }
    }

    private fun recalculate(state: CalculatorUiState): CalculatorUiState {
        val preview = MathEvaluator.evaluatePreview(state.expression, state.angleMode)
        return if (preview != null) {
            state.copy(previewResult = preview.formattedValue, previewRaw = preview.rawValue)
        } else {
            state.copy(previewResult = "", previewRaw = "")
        }
    }

    private fun currentNumberSegment(expr: String): String {
        var i = expr.length - 1
        while (i >= 0 && (expr[i].isDigit() || expr[i] == '.')) i--
        return expr.substring(i + 1)
    }
}
