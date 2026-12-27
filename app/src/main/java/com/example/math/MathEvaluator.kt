package com.example.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleMode {
    DEG, RAD
}

enum class EvalErrorType {
    DIVIDE_BY_ZERO,
    INVALID,
    DOMAIN,
    OVERFLOW
}

sealed interface EvalResult {
    data class Success(val rawValue: String, val formattedValue: String, val numericValue: Double) : EvalResult
    data class Error(val type: EvalErrorType) : EvalResult
    data object Empty : EvalResult
}

private class EvalException(val errorType: EvalErrorType) : RuntimeException()

private data class ParsedValue(
    val bd: BigDecimal?,
    val dbl: Double,
    val isPercentLiteral: Boolean = false
) {
    val asDouble: Double get() = dbl
    val isExact: Boolean get() = bd != null

    companion object {
        val MC: MathContext = MathContext(34, RoundingMode.HALF_UP)

        fun exact(value: BigDecimal, isPercentLiteral: Boolean = false): ParsedValue {
            val cleaned = value.stripTrailingZeros()
            val normalized = if (cleaned.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else cleaned
            return ParsedValue(normalized, normalized.toDouble(), isPercentLiteral)
        }

        fun approx(value: Double, isPercentLiteral: Boolean = false): ParsedValue {
            if (value.isNaN()) throw EvalException(EvalErrorType.DOMAIN)
            if (value.isInfinite()) throw EvalException(EvalErrorType.OVERFLOW)
            val snapped = if (abs(value) < 1e-12) 0.0 else value
            return ParsedValue(null, snapped, isPercentLiteral)
        }
    }
}

object MathEvaluator {

    private val MC = MathContext(34, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal("100")

    fun evaluate(expression: String, angleMode: AngleMode = AngleMode.DEG): EvalResult {
        val sanitized = sanitize(expression)
        if (sanitized.isEmpty()) return EvalResult.Empty

        return try {
            val tokens = tokenize(sanitized)
            if (tokens.isEmpty()) return EvalResult.Empty
            val parser = Parser(tokens, angleMode)
            val value = parser.parseExpression()
            if (parser.hasMore()) {
                return EvalResult.Error(EvalErrorType.INVALID)
            }
            val raw = formatRaw(value)
            val formatted = formatDisplay(raw)
            EvalResult.Success(rawValue = raw, formattedValue = formatted, numericValue = value.asDouble)
        } catch (e: EvalException) {
            EvalResult.Error(e.errorType)
        } catch (_: ArithmeticException) {
            EvalResult.Error(EvalErrorType.OVERFLOW)
        } catch (_: NumberFormatException) {
            EvalResult.Error(EvalErrorType.INVALID)
        }
    }

    /**
     * Evaluates an expression suitable for live preview while the user is typing.
     * Returns null when the expression is incomplete (e.g., trailing operator) or equals a single plain number.
     */
    fun evaluatePreview(expression: String, angleMode: AngleMode = AngleMode.DEG): EvalResult.Success? {
        val trimmed = sanitize(expression)
        if (trimmed.isEmpty()) return null

        // Skip preview if expression is just a plain number or negative number
        val plainNumberRegex = Regex("""^-?\d*\.?\d*$""")
        if (plainNumberRegex.matches(trimmed)) return null

        // Strip trailing binary operators for graceful preview while typing
        val stripped = trimmed.trimEnd { it in charArrayOf('+', '-', '*', '/', '^', '(') }
        if (stripped.isEmpty()) return null

        val result = evaluate(stripped, angleMode)
        return result as? EvalResult.Success
    }

    private fun sanitize(input: String): String {
        val normalized = input
            .replace(" ", "")
            .replace(",", "")
            .replace("\u2009", "") // thin space
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
        if (normalized.isEmpty()) return ""

        // Balance open parentheses automatically for evaluation
        var openCount = 0
        for (ch in normalized) {
            if (ch == '(') openCount++
            else if (ch == ')') if (openCount > 0) openCount--
        }
        return if (openCount > 0) {
            normalized + ")".repeat(openCount)
        } else {
            normalized
        }
    }

    private sealed interface Token {
        data class Number(val text: String) : Token
        data class Func(val name: String) : Token
        data class Constant(val symbol: Char) : Token
        data class Op(val symbol: Char) : Token
        data object LParen : Token
        data object RParen : Token
        data object Percent : Token
        data object Factorial : Token
    }

    private fun tokenize(input: String): List<Token> {
        val raw = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var dotSeen = ch == '.'
                    i++
                    while (i < input.length && (input[i].isDigit() || (input[i] == '.' && !dotSeen))) {
                        if (input[i] == '.') dotSeen = true
                        i++
                    }
                    // Handle scientific notation exponent like 1.5E-4 or 2E+6
                    if (i < input.length && (input[i] == 'E')) {
                        var j = i + 1
                        if (j < input.length && (input[j] == '+' || input[j] == '-')) j++
                        val expStart = j
                        while (j < input.length && input[j].isDigit()) j++
                        if (j > expStart) {
                            i = j
                        }
                    }
                    val numStr = input.substring(start, i)
                    if (numStr == ".") throw EvalException(EvalErrorType.INVALID)
                    raw.add(Token.Number(numStr))
                }
                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' -> {
                    raw.add(Token.Op(ch))
                    i++
                }
                ch == '(' -> {
                    raw.add(Token.LParen)
                    i++
                }
                ch == ')' -> {
                    raw.add(Token.RParen)
                    i++
                }
                ch == '%' -> {
                    raw.add(Token.Percent)
                    i++
                }
                ch == '!' -> {
                    raw.add(Token.Factorial)
                    i++
                }
                ch == 'π' -> {
                    raw.add(Token.Constant('π'))
                    i++
                }
                ch == 'e' -> {
                    // Check if followed by letters (not expected here, standalone Euler constant)
                    raw.add(Token.Constant('e'))
                    i++
                }
                ch == '√' -> {
                    raw.add(Token.Func("sqrt"))
                    i++
                }
                ch.isLetter() -> {
                    val start = i
                    while (i < input.length && input[i].isLetter()) i++
                    val name = input.substring(start, i).lowercase()
                    when (name) {
                        "sin", "cos", "tan", "asin", "acos", "atan", "ln", "log", "sqrt", "exp" -> {
                            raw.add(Token.Func(name))
                        }
                        "pi" -> raw.add(Token.Constant('π'))
                        else -> throw EvalException(EvalErrorType.INVALID)
                    }
                }
                else -> throw EvalException(EvalErrorType.INVALID)
            }
        }

        // Insert implicit multiplication tokens where natural (e.g., 2π, 2(3), )(, 5sin(30))
        val result = mutableListOf<Token>()
        for (idx in raw.indices) {
            val current = raw[idx]
            if (result.isNotEmpty()) {
                val prev = result.last()
                val prevEndsValue = prev is Token.Number || prev is Token.Constant ||
                    prev is Token.RParen || prev is Token.Percent || prev is Token.Factorial
                val currStartsValue = current is Token.Number || current is Token.Constant ||
                    current is Token.LParen || current is Token.Func
                if (prevEndsValue && currStartsValue) {
                    result.add(Token.Op('*'))
                }
            }
            result.add(current)
        }
        return result
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleMode: AngleMode
    ) {
        private var pos = 0

        fun hasMore(): Boolean = pos < tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun next(): Token = tokens[pos++]

        fun parseExpression(): ParsedValue {
            var left = parseTerm()
            while (true) {
                val op = peek()
                if (op is Token.Op && (op.symbol == '+' || op.symbol == '-')) {
                    next()
                    val right = parseTerm()
                    left = if (right.isPercentLiteral) {
                        // Calculator-style percentage: A + B% = A + (A * B%)
                        val delta = multiplyValues(left, right)
                        if (op.symbol == '+') addValues(left, delta) else subtractValues(left, delta)
                    } else {
                        if (op.symbol == '+') addValues(left, right) else subtractValues(left, right)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): ParsedValue {
            var left = parseUnary()
            while (true) {
                val op = peek()
                if (op is Token.Op && (op.symbol == '*' || op.symbol == '/')) {
                    next()
                    val right = parseUnary()
                    left = if (op.symbol == '*') multiplyValues(left, right) else divideValues(left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): ParsedValue {
            val op = peek()
            if (op is Token.Op && op.symbol == '+') {
                next()
                return parseUnary()
            }
            if (op is Token.Op && op.symbol == '-') {
                next()
                val operand = parseUnary()
                return if (operand.bd != null) {
                    ParsedValue.exact(operand.bd.negate())
                } else {
                    ParsedValue.approx(-operand.dbl)
                }
            }
            return parsePower()
        }

        private fun parsePower(): ParsedValue {
            val base = parsePostfix()
            val op = peek()
            return if (op is Token.Op && op.symbol == '^') {
                next()
                val exponent = parseUnary() // right-associative, supports 2^-3
                powValues(base, exponent)
            } else {
                base
            }
        }

        private fun parsePostfix(): ParsedValue {
            var value = parsePrimary()
            while (true) {
                when (peek()) {
                    is Token.Percent -> {
                        next()
                        value = if (value.bd != null) {
                            ParsedValue.exact(value.bd.divide(HUNDRED, MC), isPercentLiteral = true)
                        } else {
                            ParsedValue.approx(value.dbl / 100.0, isPercentLiteral = true)
                        }
                    }
                    is Token.Factorial -> {
                        next()
                        value = factorialValue(value)
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): ParsedValue {
            val token = peek() ?: throw EvalException(EvalErrorType.INVALID)
            return when (token) {
                is Token.Number -> {
                    next()
                    val bd = BigDecimal(token.text)
                    ParsedValue.exact(bd)
                }
                is Token.Constant -> {
                    next()
                    when (token.symbol) {
                        'π' -> ParsedValue.approx(Math.PI)
                        'e' -> ParsedValue.approx(Math.E)
                        else -> throw EvalException(EvalErrorType.INVALID)
                    }
                }
                is Token.LParen -> {
                    next()
                    val value = parseExpression()
                    val close = peek()
                    if (close is Token.RParen) {
                        next()
                    }
                    value.copy(isPercentLiteral = false)
                }
                is Token.Func -> {
                    next()
                    val arg = if (peek() is Token.LParen) {
                        next()
                        val inner = parseExpression()
                        if (peek() is Token.RParen) next()
                        inner
                    } else {
                        parseUnary()
                    }
                    applyFunction(token.name, arg)
                }
                else -> throw EvalException(EvalErrorType.INVALID)
            }
        }

        private fun applyFunction(name: String, arg: ParsedValue): ParsedValue {
            val x = arg.asDouble
            return when (name) {
                "sin" -> {
                    if (angleMode == AngleMode.DEG) {
                        val mod = ((x % 360.0) + 360.0) % 360.0
                        if (abs(mod - 0.0) < 1e-12 || abs(mod - 180.0) < 1e-12 || abs(mod - 360.0) < 1e-12) {
                            ParsedValue.exact(BigDecimal.ZERO)
                        } else if (abs(mod - 90.0) < 1e-12) {
                            ParsedValue.exact(BigDecimal.ONE)
                        } else if (abs(mod - 270.0) < 1e-12) {
                            ParsedValue.exact(BigDecimal.ONE.negate())
                        } else {
                            ParsedValue.approx(sin(Math.toRadians(x)))
                        }
                    } else {
                        ParsedValue.approx(sin(x))
                    }
                }
                "cos" -> {
                    if (angleMode == AngleMode.DEG) {
                        val mod = ((x % 360.0) + 360.0) % 360.0
                        if (abs(mod - 90.0) < 1e-12 || abs(mod - 270.0) < 1e-12) {
                            ParsedValue.exact(BigDecimal.ZERO)
                        } else if (abs(mod - 0.0) < 1e-12 || abs(mod - 360.0) < 1e-12) {
                            ParsedValue.exact(BigDecimal.ONE)
                        } else if (abs(mod - 180.0) < 1e-12) {
                            ParsedValue.exact(BigDecimal.ONE.negate())
                        } else {
                            ParsedValue.approx(cos(Math.toRadians(x)))
                        }
                    } else {
                        ParsedValue.approx(cos(x))
                    }
                }
                "tan" -> {
                    if (angleMode == AngleMode.DEG) {
                        val mod = ((x % 180.0) + 180.0) % 180.0
                        if (abs(mod - 90.0) < 1e-12) {
                            throw EvalException(EvalErrorType.DOMAIN)
                        }
                        if (abs(mod - 0.0) < 1e-12 || abs(mod - 180.0) < 1e-12) {
                            return ParsedValue.exact(BigDecimal.ZERO)
                        }
                        if (abs(mod - 45.0) < 1e-12) {
                            return ParsedValue.exact(BigDecimal.ONE)
                        }
                        if (abs(mod - 135.0) < 1e-12) {
                            return ParsedValue.exact(BigDecimal.ONE.negate())
                        }
                        ParsedValue.approx(tan(Math.toRadians(x)))
                    } else {
                        val c = cos(x)
                        if (abs(c) < 1e-12) throw EvalException(EvalErrorType.DOMAIN)
                        ParsedValue.approx(tan(x))
                    }
                }
                "asin" -> {
                    if (x < -1.0 || x > 1.0) throw EvalException(EvalErrorType.DOMAIN)
                    val rad = asin(x)
                    ParsedValue.approx(if (angleMode == AngleMode.DEG) Math.toDegrees(rad) else rad)
                }
                "acos" -> {
                    if (x < -1.0 || x > 1.0) throw EvalException(EvalErrorType.DOMAIN)
                    val rad = acos(x)
                    ParsedValue.approx(if (angleMode == AngleMode.DEG) Math.toDegrees(rad) else rad)
                }
                "atan" -> {
                    val rad = atan(x)
                    ParsedValue.approx(if (angleMode == AngleMode.DEG) Math.toDegrees(rad) else rad)
                }
                "ln" -> {
                    if (x <= 0.0) throw EvalException(EvalErrorType.DOMAIN)
                    ParsedValue.approx(ln(x))
                }
                "log" -> {
                    if (x <= 0.0) throw EvalException(EvalErrorType.DOMAIN)
                    ParsedValue.approx(log10(x))
                }
                "sqrt" -> {
                    if (x < 0.0) throw EvalException(EvalErrorType.DOMAIN)
                    val root = sqrt(x)
                    val check = root * root
                    if (arg.bd != null && abs(root - round(root)) < 1e-12 &&
                        abs(check - x) < 1e-12
                    ) {
                        ParsedValue.exact(BigDecimal.valueOf(round(root).toLong()))
                    } else {
                        ParsedValue.approx(root)
                    }
                }
                "exp" -> {
                    val res = exp(x)
                    if (res.isInfinite() || res.isNaN()) throw EvalException(EvalErrorType.OVERFLOW)
                    ParsedValue.approx(res)
                }
                else -> throw EvalException(EvalErrorType.INVALID)
            }
        }

        private fun addValues(a: ParsedValue, b: ParsedValue): ParsedValue {
            return if (a.bd != null && b.bd != null) {
                ParsedValue.exact(a.bd.add(b.bd, MC))
            } else {
                ParsedValue.approx(a.asDouble + b.asDouble)
            }
        }

        private fun subtractValues(a: ParsedValue, b: ParsedValue): ParsedValue {
            return if (a.bd != null && b.bd != null) {
                ParsedValue.exact(a.bd.subtract(b.bd, MC))
            } else {
                ParsedValue.approx(a.asDouble - b.asDouble)
            }
        }

        private fun multiplyValues(a: ParsedValue, b: ParsedValue): ParsedValue {
            return if (a.bd != null && b.bd != null) {
                ParsedValue.exact(a.bd.multiply(b.bd, MC))
            } else {
                ParsedValue.approx(a.asDouble * b.asDouble)
            }
        }

        private fun divideValues(a: ParsedValue, b: ParsedValue): ParsedValue {
            if (b.bd != null && b.bd.compareTo(BigDecimal.ZERO) == 0) {
                throw EvalException(EvalErrorType.DIVIDE_BY_ZERO)
            }
            if (b.asDouble == 0.0) {
                throw EvalException(EvalErrorType.DIVIDE_BY_ZERO)
            }
            return if (a.bd != null && b.bd != null) {
                ParsedValue.exact(a.bd.divide(b.bd, MC))
            } else {
                ParsedValue.approx(a.asDouble / b.asDouble)
            }
        }

        private fun powValues(base: ParsedValue, exponent: ParsedValue): ParsedValue {
            val expDbl = exponent.asDouble
            // Exact integer exponentiation when possible and within safe bounds
            if (base.bd != null && exponent.bd != null &&
                exponent.bd.stripTrailingZeros().scale() <= 0 &&
                abs(expDbl) <= 999
            ) {
                val intExp = exponent.bd.intValueExact()
                if (intExp == 0) return ParsedValue.exact(BigDecimal.ONE)
                if (intExp > 0) {
                    val result = base.bd.pow(intExp, MC)
                    return ParsedValue.exact(result)
                }
                if (base.bd.compareTo(BigDecimal.ZERO) == 0) {
                    throw EvalException(EvalErrorType.DIVIDE_BY_ZERO)
                }
                return ParsedValue.exact(base.bd.pow(intExp, MC))
            }
            if (base.asDouble < 0.0 && expDbl != kotlin.math.floor(expDbl)) {
                throw EvalException(EvalErrorType.DOMAIN)
            }
            if (base.asDouble == 0.0 && expDbl < 0.0) {
                throw EvalException(EvalErrorType.DIVIDE_BY_ZERO)
            }
            val res = base.asDouble.pow(expDbl)
            return ParsedValue.approx(res)
        }

        private fun factorialValue(arg: ParsedValue): ParsedValue {
            val d = arg.asDouble
            if (d < 0.0 || abs(d - round(d)) > 1e-12) {
                throw EvalException(EvalErrorType.DOMAIN)
            }
            val n = round(d).toInt()
            if (n > 170) throw EvalException(EvalErrorType.OVERFLOW)
            if (n <= 20) {
                var acc = 1L
                for (i in 2..n) acc *= i
                return ParsedValue.exact(BigDecimal.valueOf(acc))
            }
            var acc = BigDecimal.ONE
            for (i in 2..n) acc = acc.multiply(BigDecimal.valueOf(i.toLong()), MC)
            return ParsedValue.exact(acc)
        }
    }

    private fun formatRaw(value: ParsedValue): String {
        val bd = if (value.bd != null) {
            value.bd.round(MathContext(15, RoundingMode.HALF_UP)).stripTrailingZeros()
        } else {
            val d = value.dbl
            if (d == 0.0) BigDecimal.ZERO
            else BigDecimal.valueOf(d).round(MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros()
        }

        if (bd.compareTo(BigDecimal.ZERO) == 0) return "0"

        val absVal = bd.abs()
        val useScientific = absVal >= BigDecimal("1E12") ||
            (absVal < BigDecimal("1E-7") && absVal > BigDecimal.ZERO)

        return if (useScientific) {
            bd.round(MathContext(8, RoundingMode.HALF_UP))
                .stripTrailingZeros()
                .toString()
                .replace("E+", "E")
        } else {
            bd.toPlainString()
        }
    }

    fun formatDisplay(rawNumber: String): String {
        if (rawNumber.isEmpty()) return ""
        val eIdx = rawNumber.indexOf('E')
        val mantissa = if (eIdx >= 0) rawNumber.substring(0, eIdx) else rawNumber
        val exponent = if (eIdx >= 0) rawNumber.substring(eIdx) else ""

        val isNeg = mantissa.startsWith("-")
        val unsigned = if (isNeg) mantissa.substring(1) else mantissa
        val dotIdx = unsigned.indexOf('.')
        val intPart = if (dotIdx >= 0) unsigned.substring(0, dotIdx) else unsigned
        val decPart = if (dotIdx >= 0) unsigned.substring(dotIdx) else ""

        val groupedInt = groupDigits(intPart)
        val prefix = if (isNeg) "−" else ""
        return "$prefix$groupedInt$decPart$exponent"
    }

    /**
     * Adds thousand separators to numbers inside an active expression string
     * while preserving operators, functions, and cursor flow.
     */
    fun formatExpressionForDisplay(expression: String): String {
        if (expression.isEmpty()) return ""
        val sb = StringBuilder()
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            if (ch.isDigit() || ch == '.') {
                val start = i
                var dotSeen = ch == '.'
                i++
                while (i < expression.length && (expression[i].isDigit() || (expression[i] == '.' && !dotSeen))) {
                    if (expression[i] == '.') dotSeen = true
                    i++
                }
                val num = expression.substring(start, i)
                val dotIdx = num.indexOf('.')
                val intPart = if (dotIdx >= 0) num.substring(0, dotIdx) else num
                val decPart = if (dotIdx >= 0) num.substring(dotIdx) else ""
                sb.append(groupDigits(intPart))
                sb.append(decPart)
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun groupDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder()
        var count = 0
        for (i in digits.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(',')
            sb.append(digits[i])
            count++
        }
        return sb.reverse().toString()
    }
}
