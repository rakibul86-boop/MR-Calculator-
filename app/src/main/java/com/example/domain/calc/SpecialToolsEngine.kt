package com.example.domain.calc

import java.math.BigDecimal
import java.math.MathContext
import java.util.Calendar
import kotlin.math.*

object SpecialToolsEngine {

    fun calculateBmi(weightKg: Double, heightCm: Double): MathToolResult {
        require(weightKg > 0 && heightCm > 0) { "Weight and height must be positive" }
        val hM = heightCm / 100.0
        val bmi = weightKg / (hM * hM)
        val category = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal Weight"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        val minIdeal = 18.5 * hM * hM
        val maxIdeal = 24.9 * hM * hM
        return MathToolResult(
            title = "BMI — $category",
            primaryResult = String.format(java.util.Locale.US, "%.1f", bmi),
            steps = listOf(
                "Category: $category",
                "Formula: weight / height² = ${fmt2(weightKg)} / (${fmt2(hM)})²",
                "Healthy weight range: ${fmt2(minIdeal)} – ${fmt2(maxIdeal)} kg"
            )
        )
    }

    fun calculateAge(birthYear: Int, birthMonth1To12: Int, birthDay: Int): MathToolResult {
        val now = Calendar.getInstance()
        val birth = Calendar.getInstance().apply {
            set(birthYear, birthMonth1To12 - 1, birthDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        require(!birth.after(now)) { "Birth date cannot be in the future" }
        var years = now.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
        var months = now.get(Calendar.MONTH) - birth.get(Calendar.MONTH)
        var days = now.get(Calendar.DAY_OF_MONTH) - birth.get(Calendar.DAY_OF_MONTH)
        if (days < 0) {
            months -= 1
            val prevMonth = (now.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
            days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }
        val diffMs = now.timeInMillis - birth.timeInMillis
        val totalDays = diffMs / (1000L * 60 * 60 * 24)
        val totalWeeks = totalDays / 7
        val nextBday = Calendar.getInstance().apply {
            set(now.get(Calendar.YEAR), birthMonth1To12 - 1, birthDay, 0, 0, 0)
            if (before(now)) add(Calendar.YEAR, 1)
        }
        val daysToNext = ((nextBday.timeInMillis - now.timeInMillis) / (1000L * 60 * 60 * 24)).coerceAtLeast(0)
        return MathToolResult(
            title = "Age Summary",
            primaryResult = "$years yrs, $months mos, $days days",
            steps = listOf(
                "Total Months: ${years * 12 + months}",
                "Total Weeks: $totalWeeks",
                "Total Days: $totalDays",
                "Next Birthday in: $daysToNext days"
            )
        )
    }

    fun calculateDateDiff(
        y1: Int, m1: Int, d1: Int,
        y2: Int, m2: Int, d2: Int
    ): MathToolResult {
        val c1 = Calendar.getInstance().apply { set(y1, m1 - 1, d1, 12, 0, 0); set(Calendar.MILLISECOND, 0) }
        val c2 = Calendar.getInstance().apply { set(y2, m2 - 1, d2, 12, 0, 0); set(Calendar.MILLISECOND, 0) }
        val diffDays = abs((c2.timeInMillis - c1.timeInMillis) / (1000L * 60 * 60 * 24))
        val weeks = diffDays / 7
        val remDays = diffDays % 7
        return MathToolResult(
            title = "Date Difference",
            primaryResult = "$diffDays days",
            steps = listOf(
                "Weeks: $weeks weeks, $remDays days",
                "Approx. Months: ${fmt2(diffDays / 30.4375)}",
                "Approx. Years: ${fmt2(diffDays / 365.25)}",
                "Total Hours: ${diffDays * 24}"
            )
        )
    }

    fun calculateDiscount(originalPrice: Double, discountPercent: Double, extraTaxPercent: Double = 0.0): MathToolResult {
        require(originalPrice >= 0 && discountPercent in 0.0..100.0) { "Enter valid price and discount (0–100%)" }
        val saved = originalPrice * (discountPercent / 100.0)
        val afterDiscount = originalPrice - saved
        val tax = afterDiscount * (extraTaxPercent / 100.0)
        val finalPrice = afterDiscount + tax
        return MathToolResult(
            title = "Final Price",
            primaryResult = fmt2(finalPrice),
            steps = listOf(
                "Original Price: ${fmt2(originalPrice)}",
                "You Save ($discountPercent%): ${fmt2(saved)}",
                "Discounted Subtotal: ${fmt2(afterDiscount)}",
                if (extraTaxPercent > 0) "Tax ($extraTaxPercent%): ${fmt2(tax)}" else "No extra tax applied"
            )
        )
    }

    fun calculateGst(amount: Double, gstPercent: Double, isInclusive: Boolean): MathToolResult {
        require(amount >= 0 && gstPercent >= 0) { "Enter valid non-negative values" }
        val net: Double
        val gst: Double
        val gross: Double
        if (isInclusive) {
            gross = amount
            net = amount / (1.0 + gstPercent / 100.0)
            gst = gross - net
        } else {
            net = amount
            gst = amount * (gstPercent / 100.0)
            gross = net + gst
        }
        return MathToolResult(
            title = if (isInclusive) "GST Inclusive Breakdown" else "GST Exclusive Breakdown",
            primaryResult = fmt2(gross),
            steps = listOf(
                "Net Amount (Excl. GST): ${fmt2(net)}",
                "Total GST (${fmt2(gstPercent)}%): ${fmt2(gst)}",
                "CGST (${fmt2(gstPercent / 2)}%): ${fmt2(gst / 2.0)}",
                "SGST (${fmt2(gstPercent / 2)}%): ${fmt2(gst / 2.0)}",
                "Final Amount (Incl. GST): ${fmt2(gross)}"
            )
        )
    }

    fun calculatePercentage(value: Double, percent: Double, mode: String): MathToolResult {
        return when (mode) {
            "X% of Y" -> MathToolResult(
                "$percent% of $value",
                fmt2(value * percent / 100.0),
                listOf("${fmt2(value)} × ${fmt2(percent)} / 100 = ${fmt2(value * percent / 100.0)}")
            )
            "X is what % of Y" -> {
                require(value != 0.0) { "Base value cannot be 0" }
                val res = (percent / value) * 100.0
                MathToolResult("$percent of $value", "${fmt2(res)}%", listOf("(${fmt2(percent)} / ${fmt2(value)}) × 100 = ${fmt2(res)}%"))
            }
            "% Increase" -> {
                val res = value * (1.0 + percent / 100.0)
                MathToolResult("Increased by $percent%", fmt2(res), listOf("Added: ${fmt2(value * percent / 100.0)}", "Total: ${fmt2(res)}"))
            }
            else -> {
                val res = value * (1.0 - percent / 100.0)
                MathToolResult("Decreased by $percent%", fmt2(res), listOf("Removed: ${fmt2(value * percent / 100.0)}", "Total: ${fmt2(res)}"))
            }
        }
    }

    fun calculateLoanEmi(principal: Double, annualRatePercent: Double, tenureMonths: Int): MathToolResult {
        require(principal > 0 && annualRatePercent >= 0 && tenureMonths > 0) {
            "Enter positive loan amount, rate ≥ 0, and months > 0"
        }
        val monthlyRate = annualRatePercent / 12.0 / 100.0
        val emi = if (monthlyRate == 0.0) {
            principal / tenureMonths
        } else {
            val factor = (1.0 + monthlyRate).pow(tenureMonths)
            principal * monthlyRate * factor / (factor - 1.0)
        }
        val totalPayment = emi * tenureMonths
        val totalInterest = totalPayment - principal
        return MathToolResult(
            title = "Monthly EMI",
            primaryResult = fmt2(emi),
            steps = listOf(
                "Loan Principal: ${fmt2(principal)}",
                "Total Interest Payable: ${fmt2(totalInterest)}",
                "Total Amount Payable: ${fmt2(totalPayment)}",
                "Interest % of Total: ${fmt2(totalInterest / totalPayment * 100.0)}%"
            )
        )
    }

    fun calculateInvestment(principal: Double, monthlySip: Double, annualRatePercent: Double, years: Double): MathToolResult {
        require(years > 0 && annualRatePercent >= 0) { "Enter valid years > 0 and rate ≥ 0" }
        val r = annualRatePercent / 100.0
        val lumpSum = principal * (1.0 + r / 12.0).pow(years * 12.0)
        val n = (years * 12.0).toInt()
        val rm = r / 12.0
        val sipFuture = if (monthlySip <= 0) 0.0 else if (rm == 0.0) monthlySip * n else {
            monthlySip * (((1.0 + rm).pow(n) - 1.0) / rm) * (1.0 + rm)
        }
        val totalValue = lumpSum + sipFuture
        val totalInvested = principal + monthlySip * n
        val totalGain = totalValue - totalInvested
        return MathToolResult(
            title = "Projected Maturity Value",
            primaryResult = fmt2(totalValue),
            steps = listOf(
                "Total Invested: ${fmt2(totalInvested)}",
                "Estimated Returns: ${fmt2(totalGain)}",
                "Lump-sum Growth: ${fmt2(lumpSum)}",
                "Monthly SIP Growth: ${fmt2(sipFuture)}"
            )
        )
    }

    fun calculateSplitBill(totalBill: Double, peopleCount: Int, tipPercent: Double): MathToolResult {
        require(totalBill >= 0 && peopleCount >= 1 && tipPercent >= 0) { "Enter valid bill, people ≥ 1, tip ≥ 0" }
        val tip = totalBill * (tipPercent / 100.0)
        val grandTotal = totalBill + tip
        val perPerson = grandTotal / peopleCount
        return MathToolResult(
            title = "Amount Per Person",
            primaryResult = fmt2(perPerson),
            steps = listOf(
                "Subtotal: ${fmt2(totalBill)}",
                "Tip ($tipPercent%): ${fmt2(tip)}",
                "Grand Total: ${fmt2(grandTotal)}",
                "Split across $peopleCount people: ${fmt2(perPerson)} each"
            )
        )
    }

    fun convertNumeralSystem(input: String, fromBase: Int): Map<String, String> {
        val trimmed = input.trim().uppercase()
        if (trimmed.isEmpty()) return emptyMap()
        val number = trimmed.toLongOrNull(fromBase) ?: throw IllegalArgumentException("Invalid base-$fromBase number")
        return mapOf(
            "DEC (Base 10)" to number.toString(10),
            "BIN (Base 2)" to number.toString(2),
            "OCT (Base 8)" to number.toString(8),
            "HEX (Base 16)" to number.toString(16).uppercase()
        )
    }

    private fun fmt2(v: Double): String {
        val bd = BigDecimal.valueOf(v).round(MathContext.DECIMAL64)
        return ExpressionEngine.formatNumber(bd, precision = 2, useThousandsSeparator = true)
    }
}
