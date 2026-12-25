package com.example.domain.calc

import com.example.data.prefs.AngleUnit
import kotlin.math.*

data class MathToolResult(
    val title: String,
    val primaryResult: String,
    val steps: List<String>
)

data class Fraction(val num: Long, val den: Long) {
    init {
        require(den != 0L) { "Denominator cannot be zero" }
    }

    fun simplified(): Fraction {
        val sign = if (den < 0) -1L else 1L
        val g = gcd(abs(num), abs(den))
        return Fraction(sign * num / g, abs(den) / g)
    }

    operator fun plus(other: Fraction) = Fraction(num * other.den + other.num * den, den * other.den).simplified()
    operator fun minus(other: Fraction) = Fraction(num * other.den - other.num * den, den * other.den).simplified()
    operator fun times(other: Fraction) = Fraction(num * other.num, den * other.den).simplified()
    operator fun div(other: Fraction): Fraction {
        require(other.num != 0L) { "Cannot divide by zero fraction" }
        return Fraction(num * other.den, den * other.num).simplified()
    }

    fun toMixed(): String {
        val s = simplified()
        val whole = s.num / s.den
        val rem = abs(s.num % s.den)
        return when {
            rem == 0L -> "$whole"
            whole == 0L -> "${s.num}/${s.den}"
            else -> "$whole $rem/${s.den}"
        }
    }

    fun toDouble(): Double = num.toDouble() / den.toDouble()

    companion object {
        fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
    }
}

data class ComplexNum(val re: Double, val im: Double) {
    operator fun plus(o: ComplexNum) = ComplexNum(re + o.re, im + o.im)
    operator fun minus(o: ComplexNum) = ComplexNum(re - o.re, im - o.im)
    operator fun times(o: ComplexNum) = ComplexNum(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun div(o: ComplexNum): ComplexNum {
        val d = o.re * o.re + o.im * o.im
        require(d != 0.0) { "Cannot divide by zero complex number" }
        return ComplexNum((re * o.re + im * o.im) / d, (im * o.re - re * o.im) / d)
    }
    fun magnitude(): Double = hypot(re, im)
    fun angleDeg(): Double = Math.toDegrees(atan2(im, re))
    fun conjugate() = ComplexNum(re, -im)
    fun format(): String {
        val r = AdvancedMathEngine.roundClean(re)
        val i = AdvancedMathEngine.roundClean(im)
        return when {
            i == 0.0 -> AdvancedMathEngine.fmt(r)
            r == 0.0 -> "${AdvancedMathEngine.fmt(i)}i"
            i > 0 -> "${AdvancedMathEngine.fmt(r)} + ${AdvancedMathEngine.fmt(i)}i"
            else -> "${AdvancedMathEngine.fmt(r)} - ${AdvancedMathEngine.fmt(abs(i))}i"
        }
    }
}

object AdvancedMathEngine {

    fun computeFraction(a: Fraction, b: Fraction, op: String): MathToolResult {
        val r = when (op) {
            "+" -> a + b
            "-" -> a - b
            "×" -> a * b
            else -> a / b
        }
        return MathToolResult(
            title = "Fraction Result",
            primaryResult = "${r.num}/${r.den}",
            steps = listOf(
                "Input: (${a.num}/${a.den}) $op (${b.num}/${b.den})",
                "Simplified: ${r.num}/${r.den}",
                "Mixed Number: ${r.toMixed()}",
                "Decimal: ${fmt(r.toDouble())}"
            )
        )
    }

    fun computeComplex(a: ComplexNum, b: ComplexNum, op: String): MathToolResult {
        val r = when (op) {
            "+" -> a + b
            "-" -> a - b
            "×" -> a * b
            else -> a / b
        }
        return MathToolResult(
            title = "Complex Result",
            primaryResult = r.format(),
            steps = listOf(
                "A = ${a.format()}, B = ${b.format()}",
                "Result = ${r.format()}",
                "Magnitude |z| = ${fmt(r.magnitude())}",
                "Phase θ = ${fmt(r.angleDeg())}°",
                "Conjugate z̄ = ${r.conjugate().format()}"
            )
        )
    }

    fun matrix2x2(
        a: DoubleArray,
        b: DoubleArray,
        op: String
    ): MathToolResult {
        val steps = mutableListOf<String>()
        val resultStr = when (op) {
            "A+B" -> {
                val r = DoubleArray(4) { a[it] + b[it] }
                steps.add("Add corresponding entries.")
                formatMat2(r)
            }
            "A-B" -> {
                val r = DoubleArray(4) { a[it] - b[it] }
                steps.add("Subtract corresponding entries.")
                formatMat2(r)
            }
            "A×B" -> {
                val r = doubleArrayOf(
                    a[0] * b[0] + a[1] * b[2], a[0] * b[1] + a[1] * b[3],
                    a[2] * b[0] + a[3] * b[2], a[2] * b[1] + a[3] * b[3]
                )
                steps.add("Row-by-column dot products computed.")
                formatMat2(r)
            }
            "det(A)" -> {
                val det = a[0] * a[3] - a[1] * a[2]
                steps.add("det(A) = (${fmt(a[0])} × ${fmt(a[3])}) - (${fmt(a[1])} × ${fmt(a[2])})")
                fmt(det)
            }
            "Aᵀ" -> {
                val r = doubleArrayOf(a[0], a[2], a[1], a[3])
                steps.add("Swapped rows and columns.")
                formatMat2(r)
            }
            "A⁻¹" -> {
                val det = a[0] * a[3] - a[1] * a[2]
                require(abs(det) > 1e-12) { "Matrix is singular (det = 0), inverse does not exist." }
                val r = doubleArrayOf(a[3] / det, -a[1] / det, -a[2] / det, a[0] / det)
                steps.add("det(A) = ${fmt(det)}")
                steps.add("A⁻¹ = (1/det) × [d, -b; -c, a]")
                formatMat2(r)
            }
            else -> ""
        }
        return MathToolResult("Matrix $op", resultStr, steps)
    }

    fun vector3D(a: DoubleArray, b: DoubleArray): MathToolResult {
        val dot = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
        val cx = a[1] * b[2] - a[2] * b[1]
        val cy = a[2] * b[0] - a[0] * b[2]
        val cz = a[0] * b[1] - a[1] * b[0]
        val magA = sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2])
        val magB = sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2])
        val angle = if (magA > 0 && magB > 0) {
            Math.toDegrees(acos((dot / (magA * magB)).coerceIn(-1.0, 1.0)))
        } else 0.0
        return MathToolResult(
            title = "Vector Analysis",
            primaryResult = "A·B = ${fmt(dot)}",
            steps = listOf(
                "Cross A×B = (${fmt(cx)}, ${fmt(cy)}, ${fmt(cz)})",
                "|A| = ${fmt(magA)}, |B| = ${fmt(magB)}",
                "Angle between = ${fmt(angle)}°",
                if (magA > 0) "Unit Â = (${fmt(a[0] / magA)}, ${fmt(a[1] / magA)}, ${fmt(a[2] / magA)})" else "Unit Â = undefined"
            )
        )
    }

    fun computeStats(values: List<Double>): MathToolResult {
        require(values.isNotEmpty()) { "Enter at least one number" }
        val sorted = values.sorted()
        val n = values.size
        val sum = values.sum()
        val mean = sum / n
        val median = if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        val popVar = values.sumOf { (it - mean).pow(2) } / n
        val sampleVar = if (n > 1) values.sumOf { (it - mean).pow(2) } / (n - 1) else 0.0
        val modeGroups = values.groupingBy { it }.eachCount()
        val maxFreq = modeGroups.values.maxOrNull() ?: 1
        val modes = modeGroups.filterValues { it == maxFreq }.keys.sorted()
        return MathToolResult(
            title = "Statistics (n = $n)",
            primaryResult = "Mean = ${fmt(mean)}",
            steps = listOf(
                "Sum = ${fmt(sum)}",
                "Median = ${fmt(median)}",
                "Mode = ${if (maxFreq == 1) "None" else modes.joinToString { fmt(it) }}",
                "Min = ${fmt(sorted.first())}, Max = ${fmt(sorted.last())}, Range = ${fmt(sorted.last() - sorted.first())}",
                "Std Dev (σ pop) = ${fmt(sqrt(popVar))}",
                "Std Dev (s sample) = ${fmt(sqrt(sampleVar))}",
                "Variance (σ²) = ${fmt(popVar)}"
            )
        )
    }

    fun computeCombinatorics(n: Int, r: Int, p: Double? = null): MathToolResult {
        require(n in 0..170 && r in 0..n) { "Require 0 ≤ r ≤ n ≤ 170" }
        val nCr = when (val res = ExpressionEngine.evaluate("ncr($n,$r)", precision = 0, useThousandsSeparator = true)) {
            is CalcResult.Success -> res.formatted
            is CalcResult.Error -> "Error"
        }
        val nPr = when (val res = ExpressionEngine.evaluate("npr($n,$r)", precision = 0, useThousandsSeparator = true)) {
            is CalcResult.Success -> res.formatted
            is CalcResult.Error -> "Error"
        }
        val steps = mutableListOf(
            "Combinations C($n, $r) = $nCr",
            "Permutations P($n, $r) = $nPr"
        )
        if (p != null && p in 0.0..1.0) {
            val nCrVal = when (val res = ExpressionEngine.evaluate("ncr($n,$r)", precision = 0, useThousandsSeparator = false)) {
                is CalcResult.Success -> res.value.toDouble()
                else -> 0.0
            }
            val binom = nCrVal * p.pow(r) * (1.0 - p).pow(n - r)
            steps.add("Binomial P(X = $r) = ${fmt(binom)} (${fmt(binom * 100)}%)")
        }
        return MathToolResult("Combinatorics & Probability", "nCr = $nCr", steps)
    }

    fun solveLinear(a: Double, b: Double): MathToolResult {
        require(abs(a) > 1e-12) { "Coefficient 'a' cannot be 0" }
        val x = -b / a
        return MathToolResult(
            title = "Linear Equation",
            primaryResult = "x = ${fmt(x)}",
            steps = listOf(
                "Equation: ${fmt(a)}x + (${fmt(b)}) = 0",
                "Subtract b: ${fmt(a)}x = ${fmt(-b)}",
                "Divide by a: x = ${fmt(-b)} / ${fmt(a)} = ${fmt(x)}"
            )
        )
    }

    fun solveQuadratic(a: Double, b: Double, c: Double): MathToolResult {
        if (abs(a) < 1e-12) return solveLinear(b, c)
        val disc = b * b - 4.0 * a * c
        val steps = mutableListOf(
            "Equation: ${fmt(a)}x² + (${fmt(b)})x + (${fmt(c)}) = 0",
            "Discriminant Δ = b² - 4ac = ${fmt(disc)}"
        )
        val primary = when {
            disc > 1e-12 -> {
                val r1 = (-b + sqrt(disc)) / (2.0 * a)
                val r2 = (-b - sqrt(disc)) / (2.0 * a)
                steps.add("Two distinct real roots:")
                steps.add("x₁ = (-b + √Δ) / 2a = ${fmt(r1)}")
                steps.add("x₂ = (-b - √Δ) / 2a = ${fmt(r2)}")
                "x₁ = ${fmt(r1)}, x₂ = ${fmt(r2)}"
            }
            abs(disc) <= 1e-12 -> {
                val r = -b / (2.0 * a)
                steps.add("One repeated real root: x = -b / 2a = ${fmt(r)}")
                "x = ${fmt(r)}"
            }
            else -> {
                val re = -b / (2.0 * a)
                val im = sqrt(-disc) / (2.0 * a)
                val c1 = ComplexNum(re, im).format()
                val c2 = ComplexNum(re, -im).format()
                steps.add("Two complex conjugate roots:")
                steps.add("x₁ = $c1")
                steps.add("x₂ = $c2")
                "$c1, $c2"
            }
        }
        val vx = -b / (2.0 * a)
        val vy = a * vx * vx + b * vx + c
        steps.add("Vertex = (${fmt(vx)}, ${fmt(vy)})")
        return MathToolResult("Quadratic Equation", primary, steps)
    }

    /** Finds real roots of a cubic ax³ + bx² + cx + d = 0 using normalized trigonometric / Cardano formula. */
    fun solveCubic(a: Double, b: Double, c: Double, d: Double): MathToolResult {
        if (abs(a) < 1e-12) return solveQuadratic(b, c, d)
        val b1 = b / a
        val c1 = c / a
        val d1 = d / a
        val p = c1 - b1 * b1 / 3.0
        val q = 2.0 * b1 * b1 * b1 / 27.0 - b1 * c1 / 3.0 + d1
        val disc = (q * q / 4.0) + (p * p * p / 27.0)
        val shift = -b1 / 3.0
        val steps = mutableListOf(
            "Equation: ${fmt(a)}x³ + (${fmt(b)})x² + (${fmt(c)})x + (${fmt(d)}) = 0",
            "Depressed form: t³ + (${fmt(p)})t + (${fmt(q)}) = 0",
            "Δ = (q/2)² + (p/3)³ = ${fmt(disc)}"
        )
        val primary = when {
            disc > 1e-12 -> {
                val sqrtD = sqrt(disc)
                val u = cbrt(-q / 2.0 + sqrtD)
                val v = cbrt(-q / 2.0 - sqrtD)
                val x1 = u + v + shift
                steps.add("One real root: x₁ = ${fmt(x1)}")
                "x₁ = ${fmt(x1)}"
            }
            abs(p) < 1e-12 && abs(q) < 1e-12 -> {
                steps.add("Triple real root: x = ${fmt(shift)}")
                "x = ${fmt(shift)}"
            }
            else -> {
                val r = 2.0 * sqrt(-p / 3.0)
                val phi = acos((-q / (2.0 * sqrt((-p / 3.0).pow(3)))).coerceIn(-1.0, 1.0))
                val x1 = r * cos(phi / 3.0) + shift
                val x2 = r * cos((phi + 2.0 * PI) / 3.0) + shift
                val x3 = r * cos((phi + 4.0 * PI) / 3.0) + shift
                steps.add("Three real roots:")
                steps.add("x₁ = ${fmt(x1)}, x₂ = ${fmt(x2)}, x₃ = ${fmt(x3)}")
                "${fmt(x1)}, ${fmt(x2)}, ${fmt(x3)}"
            }
        }
        return MathToolResult("Cubic Polynomial", primary, steps)
    }

    /** Central finite-difference numerical derivative f'(x). */
    fun differentiate(expression: String, atX: Double, angleUnit: AngleUnit = AngleUnit.RAD): MathToolResult {
        val h = 1e-5
        val fPlus = ExpressionEngine.evaluateDouble(expression, atX + h, angleUnit)
        val fMinus = ExpressionEngine.evaluateDouble(expression, atX - h, angleUnit)
        require(fPlus.isFinite() && fMinus.isFinite()) { "Function undefined near x = $atX" }
        val deriv = (fPlus - fMinus) / (2.0 * h)
        return MathToolResult(
            title = "Numerical Derivative",
            primaryResult = "f'(${fmt(atX)}) ≈ ${fmt(deriv)}",
            steps = listOf(
                "f(x) = $expression",
                "Method: Central Difference (h = 1e-5)",
                "f(x + h) = ${fmt(fPlus)}",
                "f(x - h) = ${fmt(fMinus)}",
                "[f(x+h) - f(x-h)] / (2h) = ${fmt(deriv)}"
            )
        )
    }

    /** Composite Simpson's rule numerical integral ∫[a,b] f(x) dx. */
    fun integrate(expression: String, a: Double, b: Double, n: Int = 200, angleUnit: AngleUnit = AngleUnit.RAD): MathToolResult {
        val stepsCount = if (n % 2 == 0) n.coerceIn(10, 1000) else (n + 1).coerceIn(10, 1000)
        val h = (b - a) / stepsCount
        val fa = ExpressionEngine.evaluateDouble(expression, a, angleUnit)
        val fb = ExpressionEngine.evaluateDouble(expression, b, angleUnit)
        require(fa.isFinite() && fb.isFinite()) { "Function undefined at bounds" }
        var sum = fa + fb
        for (i in 1 until stepsCount) {
            val x = a + i * h
            val fx = ExpressionEngine.evaluateDouble(expression, x, angleUnit)
            require(fx.isFinite()) { "Function undefined at x = ${fmt(x)}" }
            sum += (if (i % 2 == 0) 2.0 else 4.0) * fx
        }
        val integral = sum * h / 3.0
        return MathToolResult(
            title = "Definite Integral",
            primaryResult = "∫ f(x)dx ≈ ${fmt(integral)}",
            steps = listOf(
                "f(x) = $expression",
                "Interval: [${fmt(a)}, ${fmt(b)}]",
                "Method: Composite Simpson's Rule ($stepsCount intervals)",
                "Result ≈ ${fmt(integral)}"
            )
        )
    }

    private fun formatMat2(m: DoubleArray): String =
        "[ ${fmt(m[0])}   ${fmt(m[1])} ]\n[ ${fmt(m[2])}   ${fmt(m[3])} ]"

    internal fun roundClean(v: Double): Double = if (abs(v) < 1e-11) 0.0 else v

    fun fmt(v: Double): String {
        if (!v.isFinite()) return "Undefined"
        val clean = if (abs(v) < 1e-11) 0.0 else v
        val bd = java.math.BigDecimal.valueOf(clean)
        return ExpressionEngine.formatNumber(bd, precision = 6, useThousandsSeparator = false)
    }
}
