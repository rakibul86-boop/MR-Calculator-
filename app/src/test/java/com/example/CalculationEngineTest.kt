package com.example

import com.example.data.prefs.AngleUnit
import com.example.domain.calc.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CalculationEngineTest {

    @Test
    fun exactDecimalArithmetic_avoidsFloatingPointError() {
        val r = ExpressionEngine.evaluate("0.1+0.2", useThousandsSeparator = false)
        assertTrue(r is CalcResult.Success)
        assertEquals("0.3", (r as CalcResult.Success).formatted)
    }

    @Test
    fun operatorPrecedenceAndImplicitMultiply() {
        val r1 = ExpressionEngine.evaluate("2+3×4") as CalcResult.Success
        assertEquals("14", r1.formatted)
        val r2 = ExpressionEngine.evaluate("2(3+4)") as CalcResult.Success
        assertEquals("14", r2.formatted)
        val r3 = ExpressionEngine.evaluate("(2+3)(4+5)") as CalcResult.Success
        assertEquals("45", r3.formatted)
    }

    @Test
    fun divisionByZero_returnsError() {
        val r = ExpressionEngine.evaluate("42÷0")
        assertTrue(r is CalcResult.Error)
    }

    @Test
    fun scientificTrigAndConstants() {
        val sin30 = ExpressionEngine.evaluate("sin(30)", AngleUnit.DEG) as CalcResult.Success
        assertEquals("0.5", sin30.formatted)
        val cosPi = ExpressionEngine.evaluate("cos(π)", AngleUnit.RAD) as CalcResult.Success
        assertEquals("-1", cosPi.formatted)
        val fact5 = ExpressionEngine.evaluate("5!") as CalcResult.Success
        assertEquals("120", fact5.formatted)
    }

    @Test
    fun advancedMathEngines_accuracy() {
        val frac = AdvancedMathEngine.computeFraction(Fraction(1, 2), Fraction(1, 3), "+")
        assertEquals("5/6", frac.primaryResult)

        val quad = AdvancedMathEngine.solveQuadratic(1.0, -5.0, 6.0)
        assertTrue(quad.primaryResult.contains("3") && quad.primaryResult.contains("2"))

        val mat = AdvancedMathEngine.matrix2x2(doubleArrayOf(4.0, 7.0, 2.0, 6.0), doubleArrayOf(0.0, 0.0, 0.0, 0.0), "det(A)")
        assertEquals("10", mat.primaryResult)

        val deriv = AdvancedMathEngine.differentiate("x^2", 3.0)
        assertTrue(deriv.primaryResult.contains("6"))

        val integral = AdvancedMathEngine.integrate("x^2", 0.0, 3.0)
        assertTrue(integral.primaryResult.contains("9"))

        val stats = AdvancedMathEngine.computeStats(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertEquals("Mean = 5", stats.primaryResult)
    }

    @Test
    fun unitAndSpecialTools_accuracy() {
        val cToF = UnitConverterEngine.convert(
            ConverterCategory.TEMPERATURE, 100.0,
            ConverterCategory.TEMPERATURE.units[0],
            ConverterCategory.TEMPERATURE.units[1]
        )
        assertTrue(abs(cToF - 212.0) < 1e-6)

        val kmToM = UnitConverterEngine.convert(
            ConverterCategory.LENGTH, 2.5,
            ConverterCategory.LENGTH.units[1],
            ConverterCategory.LENGTH.units[0]
        )
        assertTrue(abs(kmToM - 2500.0) < 1e-6)

        val bmi = SpecialToolsEngine.calculateBmi(70.0, 175.0)
        assertEquals("22.9", bmi.primaryResult)

        val num = SpecialToolsEngine.convertNumeralSystem("FF", 16)
        assertEquals("255", num["DEC (Base 10)"])
        assertEquals("11111111", num["BIN (Base 2)"])
    }
}
