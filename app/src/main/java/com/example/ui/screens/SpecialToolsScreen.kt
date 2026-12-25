package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calc.MathToolResult
import com.example.domain.calc.SpecialToolsEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillTabs
import com.example.ui.theme.JetBrainsMono
import java.util.Calendar

enum class SpecialToolType(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tintHex: Long
) {
    BMI("BMI", "Body mass & ideal range", Icons.Rounded.MonitorWeight, 0xFF10B981),
    AGE("Age", "Exact years, days & birthday", Icons.Rounded.Cake, 0xFF8B5CF6),
    DATE("Date Diff", "Days between two dates", Icons.Rounded.DateRange, 0xFF3B82F6),
    DISCOUNT("Discount", "Savings & final price", Icons.Rounded.LocalOffer, 0xFFF97316),
    GST("GST / Tax", "Inclusive & exclusive split", Icons.Rounded.ReceiptLong, 0xFF0EA5E9),
    PERCENT("Percentage", "Quick % solver modes", Icons.Rounded.Percent, 0xFFEC4899),
    LOAN("Loan", "Total interest & repayment", Icons.Rounded.AccountBalance, 0xFF14B8A6),
    EMI("EMI", "Monthly installment planner", Icons.Rounded.Payments, 0xFF6366F1),
    INVEST("Investment", "SIP & compound growth", Icons.Rounded.TrendingUp, 0xFF22C55E),
    SPLIT("Split Bill", "Tip & per-person share", Icons.Rounded.Groups, 0xFFEAB308),
    NUMERAL("Numeral", "DEC / BIN / OCT / HEX", Icons.Rounded.Code, 0xFF64748B)
}

@Composable
fun SpecialToolsScreen() {
    var activeTool by remember { mutableStateOf<SpecialToolType?>(null) }

    if (activeTool != null) {
        BackHandler { activeTool = null }
        SpecialToolDetailScreen(tool = activeTool!!, onBack = { activeTool = null })
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Special Calculators", style = MaterialTheme.typography.headlineMedium)
            Text(
                "MIUI-inspired everyday finance, health, date, and developer tools",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(SpecialToolType.entries) { tool ->
                    val tint = Color(tool.tintHex)
                    GlassCard(
                        onClick = { activeTool = tool },
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tint.copy(alpha = 0.16f))
                        ) {
                            Icon(tool.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(tool.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tool.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecialToolDetailScreen(tool: SpecialToolType, onBack: () -> Unit) {
    var result by remember { mutableStateOf<MathToolResult?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to tools")
            }
            Text("${tool.title} Calculator", style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            when (tool) {
                SpecialToolType.BMI -> BmiForm { r, e -> result = r; err = e }
                SpecialToolType.AGE -> AgeForm { r, e -> result = r; err = e }
                SpecialToolType.DATE -> DateDiffForm { r, e -> result = r; err = e }
                SpecialToolType.DISCOUNT -> DiscountForm { r, e -> result = r; err = e }
                SpecialToolType.GST -> GstForm { r, e -> result = r; err = e }
                SpecialToolType.PERCENT -> PercentForm { r, e -> result = r; err = e }
                SpecialToolType.LOAN, SpecialToolType.EMI -> LoanEmiForm { r, e -> result = r; err = e }
                SpecialToolType.INVEST -> InvestForm { r, e -> result = r; err = e }
                SpecialToolType.SPLIT -> SplitBillForm { r, e -> result = r; err = e }
                SpecialToolType.NUMERAL -> NumeralForm()
            }
        }

        if (err != null) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(err!!, color = MaterialTheme.colorScheme.error)
            }
        }
        result?.let { StepByStepResultCard(it) }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BmiForm(onResult: (MathToolResult?, String?) -> Unit) {
    var weight by remember { mutableStateOf("70") }
    var height by remember { mutableStateOf("175") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Weight (kg)", weight, { weight = it }, Modifier.weight(1f))
            NumField("Height (cm)", height, { height = it }, Modifier.weight(1f))
        }
        Button({
            runCatching { SpecialToolsEngine.calculateBmi(weight.toDouble(), height.toDouble()) }
                .onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Calculate BMI") }
    }
}

@Composable
private fun AgeForm(onResult: (MathToolResult?, String?) -> Unit) {
    var year by remember { mutableStateOf("2000") }
    var month by remember { mutableStateOf("1") }
    var day by remember { mutableStateOf("15") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Year", year, { year = it }, Modifier.weight(1.2f))
            NumField("Month", month, { month = it }, Modifier.weight(1f))
            NumField("Day", day, { day = it }, Modifier.weight(1f))
        }
        Button({
            runCatching { SpecialToolsEngine.calculateAge(year.toInt(), month.toInt(), day.toInt()) }
                .onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Calculate Age") }
    }
}

@Composable
private fun DateDiffForm(onResult: (MathToolResult?, String?) -> Unit) {
    val now = remember { Calendar.getInstance() }
    var y1 by remember { mutableStateOf(now.get(Calendar.YEAR).toString()) }
    var m1 by remember { mutableStateOf((now.get(Calendar.MONTH) + 1).toString()) }
    var d1 by remember { mutableStateOf(now.get(Calendar.DAY_OF_MONTH).toString()) }
    var y2 by remember { mutableStateOf((now.get(Calendar.YEAR) + 1).toString()) }
    var m2 by remember { mutableStateOf("1") }
    var d2 by remember { mutableStateOf("1") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Start Date", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Year", y1, { y1 = it }, Modifier.weight(1.2f))
            NumField("Month", m1, { m1 = it }, Modifier.weight(1f))
            NumField("Day", d1, { d1 = it }, Modifier.weight(1f))
        }
        Text("End Date", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Year", y2, { y2 = it }, Modifier.weight(1.2f))
            NumField("Month", m2, { m2 = it }, Modifier.weight(1f))
            NumField("Day", d2, { d2 = it }, Modifier.weight(1f))
        }
        Button({
            runCatching {
                SpecialToolsEngine.calculateDateDiff(y1.toInt(), m1.toInt(), d1.toInt(), y2.toInt(), m2.toInt(), d2.toInt())
            }.onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Compute Difference") }
    }
}

@Composable
private fun DiscountForm(onResult: (MathToolResult?, String?) -> Unit) {
    var price by remember { mutableStateOf("1200") }
    var disc by remember { mutableStateOf("20") }
    var tax by remember { mutableStateOf("0") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NumField("Original Price", price, { price = it }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Discount %", disc, { disc = it }, Modifier.weight(1f))
            NumField("Extra Tax %", tax, { tax = it }, Modifier.weight(1f))
        }
        Button({
            runCatching { SpecialToolsEngine.calculateDiscount(price.toDouble(), disc.toDouble(), tax.toDoubleOrNull() ?: 0.0) }
                .onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Calculate Final Price") }
    }
}

@Composable
private fun GstForm(onResult: (MathToolResult?, String?) -> Unit) {
    var amount by remember { mutableStateOf("1000") }
    var rate by remember { mutableStateOf("18") }
    var mode by remember { mutableIntStateOf(0) } // 0 exclusive, 1 inclusive
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassPillTabs(listOf("Add GST (Excl.)", "Remove GST (Incl.)"), mode, { mode = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Amount", amount, { amount = it }, Modifier.weight(1.2f))
            NumField("GST %", rate, { rate = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("5", "12", "18", "28").forEach { preset ->
                FilterChip(rate == preset, { rate = preset }, { Text("$preset%") }, Modifier.heightIn(min = 48.dp))
            }
        }
        Button({
            runCatching { SpecialToolsEngine.calculateGst(amount.toDouble(), rate.toDouble(), mode == 1) }
                .onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Calculate GST") }
    }
}

@Composable
private fun PercentForm(onResult: (MathToolResult?, String?) -> Unit) {
    var valStr by remember { mutableStateOf("500") }
    var pctStr by remember { mutableStateOf("15") }
    val modes = listOf("X% of Y", "X is what % of Y", "% Increase", "% Decrease")
    var modeIdx by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        modes.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { label ->
                    val idx = modes.indexOf(label)
                    FilterChip(modeIdx == idx, { modeIdx = idx }, { Text(label) }, Modifier.weight(1f).heightIn(min = 48.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Base (Y)", valStr, { valStr = it }, Modifier.weight(1f))
            NumField("Value / % (X)", pctStr, { pctStr = it }, Modifier.weight(1f))
        }
        Button({
            runCatching { SpecialToolsEngine.calculatePercentage(valStr.toDouble(), pctStr.toDouble(), modes[modeIdx]) }
                .onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Calculate") }
    }
}

@Composable
private fun LoanEmiForm(onResult: (MathToolResult?, String?) -> Unit) {
    var principal by remember { mutableStateOf("500000") }
    var rate by remember { mutableStateOf("9.5") }
    var months by remember { mutableStateOf("60") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NumField("Loan Principal", principal, { principal = it }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Annual Rate %", rate, { rate = it }, Modifier.weight(1f))
            NumField("Tenure (Months)", months, { months = it }, Modifier.weight(1f))
        }
        Button({
            runCatching { SpecialToolsEngine.calculateLoanEmi(principal.toDouble(), rate.toDouble(), months.toInt()) }
                .onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Calculate EMI & Interest") }
    }
}

@Composable
private fun InvestForm(onResult: (MathToolResult?, String?) -> Unit) {
    var lump by remember { mutableStateOf("50000") }
    var sip by remember { mutableStateOf("5000") }
    var rate by remember { mutableStateOf("12") }
    var years by remember { mutableStateOf("10") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Initial Lump Sum", lump, { lump = it }, Modifier.weight(1f))
            NumField("Monthly SIP", sip, { sip = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Return % / yr", rate, { rate = it }, Modifier.weight(1f))
            NumField("Duration (Years)", years, { years = it }, Modifier.weight(1f))
        }
        Button({
            runCatching {
                SpecialToolsEngine.calculateInvestment(lump.toDouble(), sip.toDouble(), rate.toDouble(), years.toDouble())
            }.onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Project Growth") }
    }
}

@Composable
private fun SplitBillForm(onResult: (MathToolResult?, String?) -> Unit) {
    var bill by remember { mutableStateOf("180") }
    var people by remember { mutableStateOf("4") }
    var tip by remember { mutableStateOf("15") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NumField("Total Bill", bill, { bill = it }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("People", people, { people = it }, Modifier.weight(1f))
            NumField("Tip %", tip, { tip = it }, Modifier.weight(1f))
        }
        Button({
            runCatching { SpecialToolsEngine.calculateSplitBill(bill.toDouble(), people.toInt(), tip.toDouble()) }
                .onSuccess { onResult(it, null) }.onFailure { onResult(null, it.message) }
        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Split Bill") }
    }
}

@Composable
private fun NumeralForm() {
    var input by remember { mutableStateOf("255") }
    var baseIdx by remember { mutableIntStateOf(0) }
    val bases = listOf(10, 2, 8, 16)
    val labels = listOf("DEC", "BIN", "OCT", "HEX")
    val map = remember(input, baseIdx) {
        runCatching { SpecialToolsEngine.convertNumeralSystem(input, bases[baseIdx]) }.getOrNull()
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassPillTabs(labels, baseIdx, { baseIdx = it })
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Enter ${labels[baseIdx]} value") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (map == null) {
            Text("Invalid ${labels[baseIdx]} input", color = MaterialTheme.colorScheme.error)
        } else {
            map.forEach { (k, v) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(v, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
