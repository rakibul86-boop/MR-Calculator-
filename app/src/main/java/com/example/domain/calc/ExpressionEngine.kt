package com.example.domain.calc

import com.example.data.prefs.AngleUnit
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.*

sealed class CalcResult {
    data class Success(val value: BigDecimal, val formatted: String) : CalcResult()
    data class Error(val message: String) : CalcResult()
}

/**
 * Safe, deterministic recursive-descent mathematical expression evaluator.
 * Uses BigDecimal (DECIMAL128) for exact intermediate arithmetic in standard
 * operations (+, -, *, /, integer ^, %) and high-precision Double fallback for
 * transcendental functions (trig, log, exp, fractional powers).
 * No dynamic code execution or scripting engines are used.
 */
object ExpressionEngine {

    private val MC = MathContext(34, RoundingMode.HALF_EVEN)
    private val PI_BD = BigDecimal("3.141592653589793238462643383279503")
    private val E_BD = BigDecimal("2.718281828459045235360287471352662")

    fun evaluate(
        rawExpression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        precision: Int = 10,
        useThousandsSeparator: Boolean = true,
        variableX: BigDecimal? = null
    ): CalcResult {
        val cleaned = normalize(rawExpression)
        if (cleaned.isBlank()) return CalcResult.Error("Empty expression")
        return try {
            val tokens = tokenize(cleaned)
            val parser = Parser(tokens, angleUnit, variableX)
            val result = parser.parseExpression()
            if (parser.hasMore()) {
                return CalcResult.Error("Unexpected token")
            }
            val cleanedBd = cleanupPrecision(result)
            val formatted = formatNumber(cleanedBd, precision, useThousandsSeparator)
            CalcResult.Success(cleanedBd, formatted)
        } catch (e: CalcException) {
            CalcResult.Error(e.message ?: "Invalid expression")
        } catch (e: ArithmeticException) {
            CalcResult.Error(e.message ?: "Math error")
        } catch (_: Exception) {
            CalcResult.Error("Invalid expression")
        }
    }

    /** Fast numeric evaluation for graph plotting and numerical calculus. */
    fun evaluateDouble(
        rawExpression: String,
        x: Double,
        angleUnit: AngleUnit = AngleUnit.RAD
    ): Double {
        if (!x.isFinite()) return Double.NaN
        return when (val r = evaluate(
            rawExpression = rawExpression,
            angleUnit = angleUnit,
            precision = 12,
            useThousandsSeparator = false,
            variableX = BigDecimal.valueOf(x)
        )) {
            is CalcResult.Success -> r.value.toDouble()
            is CalcResult.Error -> Double.NaN
        }
    }

    fun formatNumber(
        value: BigDecimal,
        precision: Int = 10,
        useThousandsSeparator: Boolean = true
    ): String {
        val cleaned = cleanupPrecision(value)
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absVal = cleaned.abs()
        val useSci = absVal >= BigDecimal("1E14") ||
            (absVal > BigDecimal.ZERO && absVal < BigDecimal("1E-7"))
        return if (useSci) {
            val pattern = buildString {
                append("0.")
                repeat(precision.coerceIn(2, 12)) { append('#') }
                append("E0")
            }
            DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(cleaned)
        } else {
            val rounded = cleaned.setScale(precision.coerceIn(0, 16), RoundingMode.HALF_UP)
                .stripTrailingZeros()
            val plain = rounded.toPlainString()
            if (!useThousandsSeparator) return plain
            val negative = plain.startsWith("-")
            val body = if (negative) plain.substring(1) else plain
            val dotIdx = body.indexOf('.')
            val intPart = if (dotIdx >= 0) body.substring(0, dotIdx) else body
            val fracPart = if (dotIdx >= 0) body.substring(dotIdx) else ""
            val grouped = intPart.reversed().chunked(3).joinToString(",").reversed()
            (if (negative) "-" else "") + grouped + fracPart
        }
    }

    fun formatPlainExact(value: BigDecimal, precision: Int = 12): String {
        val cleaned = cleanupPrecision(value)
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0"
        return cleaned.setScale(precision, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    private fun cleanupPrecision(value: BigDecimal): BigDecimal {
        // Snap values within 1e-13 of an integer or clean decimal caused by trig/log float noise
        val rounded12 = value.round(MathContext(15, RoundingMode.HALF_UP))
        val diff = value.subtract(rounded12).abs()
        val threshold = BigDecimal("1E-12").multiply(value.abs().max(BigDecimal.ONE))
        val candidate = if (diff <= threshold) rounded12 else value
        return candidate.stripTrailingZeros().let {
            if (it.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else it
        }
    }

    private fun normalize(expr: String): String {
        return expr
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace('–', '-')
            .replace(" ", "")
            .replace(",", "")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")
            .replace("∛(", "cbrt(")
            .replace("∛", "cbrt")
            .replace("π", "pi")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("⁻¹", "^(-1)")
            .replace("ln(", "ln(")
    }

    private sealed class Token {
        data class Number(val value: BigDecimal) : Token()
        data class Ident(val name: String) : Token()
        data class Op(val symbol: String) : Token()
        data object LParen : Token()
        data object RParen : Token()
        data object Comma : Token()
    }

    private fun tokenize(input: String): List<Token> {
        val raw = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
                    var seenDot = false
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') {
                            if (seenDot) throw CalcException("Invalid number")
                            seenDot = true
                        }
                        i++
                    }
                    // Handle scientific notation like 1.5E-4 (only if followed by digits or +/-digits)
                    if (i < input.length && (input[i] == 'E' || input[i] == 'e')) {
                        val next = input.getOrNull(i + 1)
                        val next2 = input.getOrNull(i + 2)
                        val isExp = (next != null && next.isDigit()) ||
                            ((next == '+' || next == '-') && next2 != null && next2.isDigit())
                        if (isExp) {
                            i++
                            if (input[i] == '+' || input[i] == '-') i++
                            while (i < input.length && input[i].isDigit()) i++
                        }
                    }
                    val numStr = input.substring(start, i)
                    val bd = runCatching { BigDecimal(numStr, MC) }
                        .getOrElse { throw CalcException("Invalid number: $numStr") }
                    raw.add(Token.Number(bd))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < input.length && (input[i].isLetter() || input[i].isDigit())) i++
                    val word = input.substring(start, i).lowercase(Locale.US)
                    raw.add(Token.Ident(word))
                }
                c == '(' -> { raw.add(Token.LParen); i++ }
                c == ')' -> { raw.add(Token.RParen); i++ }
                c == ',' -> { raw.add(Token.Comma); i++ }
                c in charArrayOf('+', '-', '*', '/', '^', '%', '!') -> {
                    raw.add(Token.Op(c.toString())); i++
                }
                else -> throw CalcException("Unsupported symbol: $c")
            }
        }
        // Insert implicit multiplication: e.g. 2pi, 2(3+4), (2)(3), 3sin(30), 2x, 5!2
        val out = mutableListOf<Token>()
        for (idx in raw.indices) {
            val curr = raw[idx]
            if (out.isNotEmpty()) {
                val prev = out.last()
                val prevIsValue = prev is Token.Number || prev is Token.RParen ||
                    (prev is Token.Op && (prev.symbol == "!" || prev.symbol == "%")) ||
                    (prev is Token.Ident && isConstantOrVar(prev.name))
                val currStartsValue = curr is Token.LParen || curr is Token.Ident || curr is Token.Number
                if (prevIsValue && currStartsValue) {
                    // Don't insert * between function name and '(' (handled by prevIsValue being false for functions)
                    out.add(Token.Op("*"))
                }
            }
            out.add(curr)
        }
        return out
    }

    private fun isConstantOrVar(name: String): Boolean = name == "pi" || name == "e" || name == "x"

    private class CalcException(message: String) : RuntimeException(message)

    private class Parser(
        private val tokens: List<Token>,
        private val angleUnit: AngleUnit,
        private val variableX: BigDecimal?
    ) {
        private var pos = 0

        fun hasMore(): Boolean = pos < tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.symbol == "+" || t.symbol == "-")) {
                    consume()
                    val right = parseTerm()
                    left = if (t.symbol == "+") left.add(right, MC) else left.subtract(right, MC)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.symbol == "*" || t.symbol == "/")) {
                    consume()
                    val right = parseUnary()
                    if (t.symbol == "*") {
                        left = left.multiply(right, MC)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw CalcException("Cannot divide by zero")
                        }
                        left = left.divide(right, MC)
                    }
                } else if (t is Token.Ident && t.name == "mod") {
                    consume()
                    val right = parseUnary()
                    if (right.compareTo(BigDecimal.ZERO) == 0) {
                        throw CalcException("Cannot divide by zero")
                    }
                    left = left.remainder(right, MC)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): BigDecimal {
            val t = peek()
            if (t is Token.Op && (t.symbol == "+" || t.symbol == "-")) {
                consume()
                val v = parseUnary()
                return if (t.symbol == "-") v.negate() else v
            }
            return parsePower()
        }

        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            val t = peek()
            if (t is Token.Op && t.symbol == "^") {
                consume()
                val exp = parseUnary() // right-associative
                return pow(base, exp)
            }
            return base
        }

        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (true) {
                val t = peek()
                if (t is Token.Op && t.symbol == "%") {
                    consume()
                    value = value.divide(BigDecimal(100), MC)
                } else if (t is Token.Op && t.symbol == "!") {
                    consume()
                    value = factorial(value)
                } else {
                    break
                }
            }
            return value
        }

        private fun parsePrimary(): BigDecimal {
            val t = peek() ?: throw CalcException("Incomplete expression")
            return when (t) {
                is Token.Number -> {
                    consume()
                    t.value
                }
                is Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() !is Token.RParen) {
                        throw CalcException("Missing closing parenthesis")
                    }
                    consume()
                    inner
                }
                is Token.Ident -> {
                    consume()
                    when (t.name) {
                        "pi" -> PI_BD
                        "e" -> E_BD
                        "x" -> variableX ?: throw CalcException("Variable x is not defined")
                        else -> parseFunction(t.name)
                    }
                }
                else -> throw CalcException("Invalid expression")
            }
        }

        private fun parseFunction(name: String): BigDecimal {
            val args = if (peek() is Token.LParen) {
                consume()
                val list = mutableListOf<BigDecimal>()
                if (peek() !is Token.RParen) {
                    list.add(parseExpression())
                    while (peek() is Token.Comma) {
                        consume()
                        list.add(parseExpression())
                    }
                }
                if (peek() !is Token.RParen) throw CalcException("Missing closing parenthesis")
                consume()
                list
            } else {
                // Allow shorthand like sqrt9 or sin30
                listOf(parseUnary())
            }

            fun req1(): Double {
                if (args.size != 1) throw CalcException("$name requires 1 argument")
                return args[0].toDouble()
            }
            fun req1Bd(): BigDecimal {
                if (args.size != 1) throw CalcException("$name requires 1 argument")
                return args[0]
            }
            fun toRad(v: Double): Double = if (angleUnit == AngleUnit.DEG) Math.toRadians(v) else v
            fun fromRad(v: Double): Double = if (angleUnit == AngleUnit.DEG) Math.toDegrees(v) else v

            val resultDouble: Double = when (name) {
                "sin" -> sin(toRad(req1()))
                "cos" -> cos(toRad(req1()))
                "tan" -> {
                    val v = req1()
                    val rad = toRad(v)
                    if (abs(cos(rad)) < 1e-15) throw CalcException("Undefined tan value")
                    tan(rad)
                }
                "asin" -> {
                    val v = req1()
                    if (v < -1.0 || v > 1.0) throw CalcException("Domain error: [-1, 1]")
                    fromRad(asin(v))
                }
                "acos" -> {
                    val v = req1()
                    if (v < -1.0 || v > 1.0) throw CalcException("Domain error: [-1, 1]")
                    fromRad(acos(v))
                }
                "atan" -> fromRad(atan(req1()))
                "sinh" -> sinh(req1())
                "cosh" -> cosh(req1())
                "tanh" -> tanh(req1())
                "sqrt" -> {
                    val v = req1Bd()
                    if (v < BigDecimal.ZERO) throw CalcException("Negative square root")
                    return sqrtBd(v)
                }
                "cbrt" -> cbrt(req1())
                "nroot" -> {
                    if (args.size != 2) throw CalcException("nroot(n, x) requires 2 arguments")
                    val n = args[0].toDouble()
                    val x = args[1].toDouble()
                    if (n == 0.0) throw CalcException("Root order cannot be 0")
                    if (x < 0 && n % 2.0 == 0.0) throw CalcException("Even root of negative number")
                    if (x < 0) -(-x).pow(1.0 / n) else x.pow(1.0 / n)
                }
                "ln" -> {
                    val v = req1()
                    if (v <= 0.0) throw CalcException("Logarithm domain error")
                    ln(v)
                }
                "log", "log10" -> {
                    val v = req1()
                    if (v <= 0.0) throw CalcException("Logarithm domain error")
                    log10(v)
                }
                "exp" -> exp(req1())
                "abs" -> return req1Bd().abs()
                "inv" -> {
                    val v = req1Bd()
                    if (v.compareTo(BigDecimal.ZERO) == 0) throw CalcException("Cannot divide by zero")
                    return BigDecimal.ONE.divide(v, MC)
                }
                "fact" -> return factorial(req1Bd())
                "npr" -> {
                    if (args.size != 2) throw CalcException("nPr(n, r) requires 2 arguments")
                    return permutation(args[0].toInt(), args[1].toInt())
                }
                "ncr" -> {
                    if (args.size != 2) throw CalcException("nCr(n, r) requires 2 arguments")
                    return combination(args[0].toInt(), args[1].toInt())
                }
                "floor" -> floor(req1())
                "ceil" -> ceil(req1())
                "round" -> round(req1())
                else -> throw CalcException("Unknown function: $name")
            }

            if (!resultDouble.isFinite()) throw CalcException("Result out of range")
            return BigDecimal.valueOf(resultDouble)
        }

        private fun pow(base: BigDecimal, exp: BigDecimal): BigDecimal {
            val isInt = exp.stripTrailingZeros().scale() <= 0 &&
                exp.abs() <= BigDecimal(9999)
            return if (isInt) {
                val n = exp.intValueExact()
                if (base.compareTo(BigDecimal.ZERO) == 0 && n < 0) {
                    throw CalcException("Cannot divide by zero")
                }
                base.pow(n, MC)
            } else {
                val b = base.toDouble()
                val e = exp.toDouble()
                if (b < 0) throw CalcException("Negative base with fractional exponent")
                val r = b.pow(e)
                if (!r.isFinite()) throw CalcException("Result out of range")
                BigDecimal.valueOf(r)
            }
        }

        private fun sqrtBd(value: BigDecimal): BigDecimal {
            if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
            var x = BigDecimal.valueOf(sqrt(value.toDouble()))
            if (x.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
            val two = BigDecimal(2)
            repeat(5) {
                x = x.add(value.divide(x, MC), MC).divide(two, MC)
            }
            return x
        }

        private fun factorial(v: BigDecimal): BigDecimal {
            val isInt = v.stripTrailingZeros().scale() <= 0
            if (!isInt || v < BigDecimal.ZERO) {
                throw CalcException("Factorial requires non-negative integer")
            }
            val n = v.toInt()
            if (n > 170) throw CalcException("Factorial too large (max 170)")
            var acc = BigDecimal.ONE
            for (i in 2..n) {
                acc = acc.multiply(BigDecimal(i), MC)
            }
            return acc
        }

        private fun permutation(n: Int, r: Int): BigDecimal {
            if (n < 0 || r < 0 || r > n || n > 170) throw CalcException("Invalid nPr arguments")
            var acc = BigDecimal.ONE
            for (i in (n - r + 1)..n) acc = acc.multiply(BigDecimal(i), MC)
            return acc
        }

        private fun combination(n: Int, r: Int): BigDecimal {
            if (n < 0 || r < 0 || r > n || n > 170) throw CalcException("Invalid nCr arguments")
            val k = min(r, n - r)
            var acc = BigDecimal.ONE
            for (i in 1..k) {
                acc = acc.multiply(BigDecimal(n - k + i), MC).divide(BigDecimal(i), MC)
            }
            return acc
        }
    }
}
