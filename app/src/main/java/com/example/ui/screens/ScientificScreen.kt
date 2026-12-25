package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.AngleUnit
import com.example.data.prefs.UserPreferences
import com.example.domain.calc.*
import com.example.ui.CalcUiState
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassStyle

@Composable
fun ScientificScreen(
    state: CalcUiState,
    prefs: UserPreferences,
    onToggleAngleUnit: () -> Unit,
    onKeyInput: (String) -> Unit,
    onSmartParen: () -> Unit,
    onClearAll: () -> Unit,
    onBackspace: () -> Unit,
    onEvaluate: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Scientific Lab",
                style = MaterialTheme.typography.headlineMedium
            )
            Surface(
                onClick = onToggleAngleUnit,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_angle_toggle")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                    Text(
                        text = prefs.angleUnit.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        GlassPillTabs(
            items = listOf("Keypad", "Math Lab", "Graph"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.fillMaxWidth()
        )

        when (selectedTab) {
            0 -> ScientificKeypadTab(
                state = state,
                prefs = prefs,
                onKeyInput = onKeyInput,
                onSmartParen = onSmartParen,
                onClearAll = onClearAll,
                onBackspace = onBackspace,
                onEvaluate = onEvaluate
            )
            1 -> AdvancedMathLabTab(prefs.angleUnit)
            2 -> GraphPlotterTab(prefs.angleUnit)
        }
    }
}

@Composable
private fun ColumnScope.ScientificKeypadTab(
    state: CalcUiState,
    prefs: UserPreferences,
    onKeyInput: (String) -> Unit,
    onSmartParen: () -> Unit,
    onClearAll: () -> Unit,
    onBackspace: () -> Unit,
    onEvaluate: () -> Unit
) {
    var inverseMode by remember { mutableStateOf(false) }

    // Display Card
    GlassCard(
        modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassBadge(text = if (inverseMode) "2ND" else "SCI • ${prefs.angleUnit.name}")
            IconButton(onClick = onBackspace) {
                Icon(
                    Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
        Text(
            text = state.expression.ifEmpty { "0" },
            fontFamily = JetBrainsMono,
            fontSize = 26.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
        val sub = state.errorMessage
            ?: if (state.justEvaluated) "= ${state.finalResult}"
            else state.previewResult
        if (sub.isNotBlank()) {
            Text(
                text = sub,
                fontFamily = JetBrainsMono,
                fontSize = if (state.justEvaluated) 26.sp else 18.sp,
                fontWeight = if (state.justEvaluated) FontWeight.Bold else FontWeight.Medium,
                color = if (state.errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    val h = prefs.vibrationEnabled
    Column(
        modifier = Modifier.fillMaxWidth().weight(1f),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        val sciRows = listOf(
            listOf(
                if (inverseMode) "INV*" else "2nd",
                if (inverseMode) "asin(" else "sin(",
                if (inverseMode) "acos(" else "cos(",
                if (inverseMode) "atan(" else "tan(",
                "sinh("
            ),
            listOf("cosh(", "tanh(", "ln(", "log(", "exp("),
            listOf("√(", "∛(", "nroot(", "x²", "x³"),
            listOf("^", "!", "abs(", "1/x", " mod "),
            listOf("π", "e", "nPr(", "nCr(", "( )")
        )
        sciRows.forEach { row ->
            Row(Modifier.fillMaxWidth().weight(0.85f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    val label = when (key) {
                        "INV*" -> "2nd✓"
                        "sin(" -> "sin"; "cos(" -> "cos"; "tan(" -> "tan"
                        "asin(" -> "asin"; "acos(" -> "acos"; "atan(" -> "atan"
                        "sinh(" -> "sinh"; "cosh(" -> "cosh"; "tanh(" -> "tanh"
                        "ln(" -> "ln"; "log(" -> "log"; "exp(" -> "eˣ"
                        "√(" -> "√"; "∛(" -> "∛"; "nroot(" -> "ⁿ√"
                        "abs(" -> "|x|"; "nPr(" -> "nPr"; "nCr(" -> "nCr"
                        " mod " -> "mod"
                        else -> key
                    }
                    CalcKeyButton(
                        label = label,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        keyType = CalcKeyType.FUNCTION,
                        hapticEnabled = h,
                        fontSize = 13.sp
                    ) {
                        when (key) {
                            "2nd", "INV*" -> inverseMode = !inverseMode
                            "x²" -> onKeyInput("²")
                            "x³" -> onKeyInput("³")
                            "1/x" -> onKeyInput("⁻¹")
                            "( )" -> onSmartParen()
                            else -> onKeyInput(key)
                        }
                    }
                }
            }
        }
        // Main numeric rows compact
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKeyButton("7", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("7") }
            CalcKeyButton("8", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("8") }
            CalcKeyButton("9", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("9") }
            CalcKeyButton("÷", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.OPERATOR, h, 22.sp) { onKeyInput("÷") }
            CalcKeyButton("AC", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.CLEAR, h, 16.sp) { onClearAll() }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKeyButton("4", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("4") }
            CalcKeyButton("5", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("5") }
            CalcKeyButton("6", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("6") }
            CalcKeyButton("×", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.OPERATOR, h, 22.sp) { onKeyInput("×") }
            CalcKeyButton(",", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.FUNCTION, h, 20.sp) { onKeyInput(",") }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKeyButton("1", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("1") }
            CalcKeyButton("2", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("2") }
            CalcKeyButton("3", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("3") }
            CalcKeyButton("−", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.OPERATOR, h, 22.sp) { onKeyInput("−") }
            CalcKeyButton("%", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.FUNCTION, h, 18.sp) { onKeyInput("%") }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKeyButton("0", Modifier.weight(2f).fillMaxHeight(), CalcKeyType.NUMBER, h, 20.sp) { onKeyInput("0") }
            CalcKeyButton(".", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, h, 22.sp) { onKeyInput(".") }
            CalcKeyButton("+", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.OPERATOR, h, 22.sp) { onKeyInput("+") }
            CalcKeyButton("=", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.EQUALS, h, 24.sp) { onEvaluate() }
        }
    }
}

@Composable
private fun AdvancedMathLabTab(angleUnit: AngleUnit) {
    val modules = listOf("Equations", "Stats", "Fraction", "Complex", "Matrix", "Vector", "nCr / P", "Calculus")
    var selected by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<MathToolResult?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modules.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selected == idx,
                    onClick = { selected = idx; result = null; err = null },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            when (selected) {
                0 -> EquationSolverForm { res, e -> result = res; err = e }
                1 -> StatsForm { res, e -> result = res; err = e }
                2 -> FractionForm { res, e -> result = res; err = e }
                3 -> ComplexForm { res, e -> result = res; err = e }
                4 -> MatrixForm { res, e -> result = res; err = e }
                5 -> VectorForm { res, e -> result = res; err = e }
                6 -> CombinatoricsForm { res, e -> result = res; err = e }
                7 -> CalculusForm(angleUnit) { res, e -> result = res; err = e }
            }
        }

        if (err != null) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }

        result?.let { r ->
            StepByStepResultCard(r)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow(
    horizontalArrangement: Arrangement.Horizontal,
    verticalArrangement: Arrangement.Vertical,
    content: @Composable androidx.compose.foundation.layout.FlowRowScope.() -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = content
    )
}

@Composable
fun StepByStepResultCard(result: MathToolResult) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    ) {
        Text(
            text = result.title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = result.primaryResult,
            fontFamily = JetBrainsMono,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Spacer(Modifier.height(8.dp))
        Text("Step-by-step", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        result.steps.forEach { step ->
            Text(
                text = "• $step",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = JetBrainsMono,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun EquationSolverForm(onResult: (MathToolResult?, String?) -> Unit) {
    var mode by remember { mutableIntStateOf(1) } // 0 linear, 1 quad, 2 cubic
    var a by remember { mutableStateOf("1") }
    var b by remember { mutableStateOf("-5") }
    var c by remember { mutableStateOf("6") }
    var d by remember { mutableStateOf("0") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassPillTabs(listOf("Linear", "Quadratic", "Cubic"), mode, { mode = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("a", a, { a = it }, Modifier.weight(1f))
            NumField("b", b, { b = it }, Modifier.weight(1f))
            if (mode >= 1) NumField("c", c, { c = it }, Modifier.weight(1f))
            if (mode >= 2) NumField("d", d, { d = it }, Modifier.weight(1f))
        }
        Button(
            onClick = {
                try {
                    val res = when (mode) {
                        0 -> AdvancedMathEngine.solveLinear(a.toDouble(), b.toDouble())
                        1 -> AdvancedMathEngine.solveQuadratic(a.toDouble(), b.toDouble(), c.toDouble())
                        else -> AdvancedMathEngine.solveCubic(a.toDouble(), b.toDouble(), c.toDouble(), d.toDouble())
                    }
                    onResult(res, null)
                } catch (e: Exception) {
                    onResult(null, e.message ?: "Invalid coefficients")
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Solve Equation") }
    }
}

@Composable
private fun StatsForm(onResult: (MathToolResult?, String?) -> Unit) {
    var input by remember { mutableStateOf("12, 18, 22, 22, 28, 35, 40") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Numbers (comma or space separated)") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                try {
                    val vals = input.split(Regex("[,\\s]+")).filter { it.isNotBlank() }.map { it.toDouble() }
                    onResult(AdvancedMathEngine.computeStats(vals), null)
                } catch (e: Exception) {
                    onResult(null, e.message ?: "Enter valid numbers")
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Analyze Dataset") }
    }
}

@Composable
private fun FractionForm(onResult: (MathToolResult?, String?) -> Unit) {
    var n1 by remember { mutableStateOf("3") }; var d1 by remember { mutableStateOf("4") }
    var n2 by remember { mutableStateOf("5") }; var d2 by remember { mutableStateOf("6") }
    var op by remember { mutableStateOf("+") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Num A", n1, { n1 = it }, Modifier.weight(1f))
            NumField("Den A", d1, { d1 = it }, Modifier.weight(1f))
            NumField("Num B", n2, { n2 = it }, Modifier.weight(1f))
            NumField("Den B", d2, { d2 = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("+", "-", "×", "÷").forEach { symbol ->
                FilterChip(op == symbol, { op = symbol }, { Text(symbol) }, Modifier.heightIn(min = 48.dp))
            }
        }
        Button(
            onClick = {
                try {
                    val f1 = Fraction(n1.toLong(), d1.toLong())
                    val f2 = Fraction(n2.toLong(), d2.toLong())
                    onResult(AdvancedMathEngine.computeFraction(f1, f2, op), null)
                } catch (e: Exception) { onResult(null, e.message ?: "Invalid fraction") }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Compute Fraction") }
    }
}

@Composable
private fun ComplexForm(onResult: (MathToolResult?, String?) -> Unit) {
    var r1 by remember { mutableStateOf("3") }; var i1 by remember { mutableStateOf("4") }
    var r2 by remember { mutableStateOf("1") }; var i2 by remember { mutableStateOf("-2") }
    var op by remember { mutableStateOf("×") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Re(A)", r1, { r1 = it }, Modifier.weight(1f))
            NumField("Im(A)", i1, { i1 = it }, Modifier.weight(1f))
            NumField("Re(B)", r2, { r2 = it }, Modifier.weight(1f))
            NumField("Im(B)", i2, { i2 = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("+", "-", "×", "÷").forEach { symbol ->
                FilterChip(op == symbol, { op = symbol }, { Text(symbol) }, Modifier.heightIn(min = 48.dp))
            }
        }
        Button(
            onClick = {
                try {
                    val c1 = ComplexNum(r1.toDouble(), i1.toDouble())
                    val c2 = ComplexNum(r2.toDouble(), i2.toDouble())
                    onResult(AdvancedMathEngine.computeComplex(c1, c2, op), null)
                } catch (e: Exception) { onResult(null, e.message ?: "Invalid input") }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Compute Complex") }
    }
}

@Composable
private fun MatrixForm(onResult: (MathToolResult?, String?) -> Unit) {
    var a11 by remember { mutableStateOf("2") }; var a12 by remember { mutableStateOf("1") }
    var a21 by remember { mutableStateOf("5") }; var a22 by remember { mutableStateOf("3") }
    var b11 by remember { mutableStateOf("1") }; var b12 by remember { mutableStateOf("4") }
    var b21 by remember { mutableStateOf("2") }; var b22 by remember { mutableStateOf("0") }
    var op by remember { mutableStateOf("A×B") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Matrix A (2×2)", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("a₁₁", a11, { a11 = it }, Modifier.weight(1f))
            NumField("a₁₂", a12, { a12 = it }, Modifier.weight(1f))
            NumField("a₂₁", a21, { a21 = it }, Modifier.weight(1f))
            NumField("a₂₂", a22, { a22 = it }, Modifier.weight(1f))
        }
        Text("Matrix B (2×2)", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("b₁₁", b11, { b11 = it }, Modifier.weight(1f))
            NumField("b₁₂", b12, { b12 = it }, Modifier.weight(1f))
            NumField("b₂₁", b21, { b21 = it }, Modifier.weight(1f))
            NumField("b₂₂", b22, { b22 = it }, Modifier.weight(1f))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("A+B", "A-B", "A×B", "det(A)", "Aᵀ", "A⁻¹").forEach { m ->
                FilterChip(op == m, { op = m }, { Text(m) }, Modifier.heightIn(min = 48.dp))
            }
        }
        Button(
            onClick = {
                try {
                    val mA = doubleArrayOf(a11.toDouble(), a12.toDouble(), a21.toDouble(), a22.toDouble())
                    val mB = doubleArrayOf(b11.toDouble(), b12.toDouble(), b21.toDouble(), b22.toDouble())
                    onResult(AdvancedMathEngine.matrix2x2(mA, mB, op), null)
                } catch (e: Exception) { onResult(null, e.message ?: "Invalid matrix") }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Calculate Matrix") }
    }
}

@Composable
private fun VectorForm(onResult: (MathToolResult?, String?) -> Unit) {
    var ax by remember { mutableStateOf("1") }; var ay by remember { mutableStateOf("2") }; var az by remember { mutableStateOf("3") }
    var bx by remember { mutableStateOf("4") }; var by by remember { mutableStateOf("-5") }; var bz by remember { mutableStateOf("6") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Vector A (x, y, z)", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Ax", ax, { ax = it }, Modifier.weight(1f))
            NumField("Ay", ay, { ay = it }, Modifier.weight(1f))
            NumField("Az", az, { az = it }, Modifier.weight(1f))
        }
        Text("Vector B (x, y, z)", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Bx", bx, { bx = it }, Modifier.weight(1f))
            NumField("By", by, { by = it }, Modifier.weight(1f))
            NumField("Bz", bz, { bz = it }, Modifier.weight(1f))
        }
        Button(
            onClick = {
                try {
                    onResult(
                        AdvancedMathEngine.vector3D(
                            doubleArrayOf(ax.toDouble(), ay.toDouble(), az.toDouble()),
                            doubleArrayOf(bx.toDouble(), by.toDouble(), bz.toDouble())
                        ), null
                    )
                } catch (e: Exception) { onResult(null, e.message ?: "Invalid vector") }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Analyze Vectors") }
    }
}

@Composable
private fun CombinatoricsForm(onResult: (MathToolResult?, String?) -> Unit) {
    var n by remember { mutableStateOf("10") }
    var r by remember { mutableStateOf("3") }
    var p by remember { mutableStateOf("0.5") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("n", n, { n = it }, Modifier.weight(1f))
            NumField("r", r, { r = it }, Modifier.weight(1f))
            NumField("p (0–1)", p, { p = it }, Modifier.weight(1f))
        }
        Button(
            onClick = {
                try {
                    onResult(AdvancedMathEngine.computeCombinatorics(n.toInt(), r.toInt(), p.toDoubleOrNull()), null)
                } catch (e: Exception) { onResult(null, e.message ?: "Invalid values") }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Calculate nCr, nPr & P(X=r)") }
    }
}

@Composable
private fun CalculusForm(angleUnit: AngleUnit, onResult: (MathToolResult?, String?) -> Unit) {
    var expr by remember { mutableStateOf("x^2 + 3*x") }
    var xAt by remember { mutableStateOf("2") }
    var a by remember { mutableStateOf("0") }
    var b by remember { mutableStateOf("4") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(expr, { expr = it }, label = { Text("f(x)") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("x (for f')", xAt, { xAt = it }, Modifier.weight(1f))
            NumField("Lower a", a, { a = it }, Modifier.weight(1f))
            NumField("Upper b", b, { b = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    try { onResult(AdvancedMathEngine.differentiate(expr, xAt.toDouble(), angleUnit), null) }
                    catch (e: Exception) { onResult(null, e.message ?: "Error") }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Derivative f'(x)") }
            OutlinedButton(
                onClick = {
                    try { onResult(AdvancedMathEngine.integrate(expr, a.toDouble(), b.toDouble(), 200, angleUnit), null) }
                    catch (e: Exception) { onResult(null, e.message ?: "Error") }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Integral ∫") }
        }
    }
}

@Composable
private fun GraphPlotterTab(angleUnit: AngleUnit) {
    var expr by remember { mutableStateOf("sin(x)") }
    var xRange by remember { mutableFloatStateOf(10f) }
    val glass = LocalGlassStyle.current
    val curveColor = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = expr,
            onValueChange = { expr = it },
            label = { Text("Function y = f(x)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("sin(x)", "x^2 - 4", "cos(x)*x", "exp(-x^2)").forEach { sample ->
                FilterChip(
                    selected = expr == sample,
                    onClick = { expr = sample },
                    label = { Text(sample, fontSize = 11.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth().height(300.dp), contentPadding = PaddingValues(12.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (glass.isDark) Color(0xFF0A101D) else Color(0xFFF6F9FE))
            ) {
                val w = size.width
                val h = size.height
                val xMin = -xRange.toDouble()
                val xMax = xRange.toDouble()
                val yMin = -xRange.toDouble() * (h / w)
                val yMax = xRange.toDouble() * (h / w)

                // Grid lines
                val step = if (xRange <= 6) 1.0 else if (xRange <= 14) 2.0 else 5.0
                var gx = (kotlin.math.ceil(xMin / step) * step)
                while (gx <= xMax) {
                    val sx = ((gx - xMin) / (xMax - xMin) * w).toFloat()
                    drawLine(gridColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                    gx += step
                }
                var gy = (kotlin.math.ceil(yMin / step) * step)
                while (gy <= yMax) {
                    val sy = (h - (gy - yMin) / (yMax - yMin) * h).toFloat()
                    drawLine(gridColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                    gy += step
                }

                // Axes
                val originX = ((0.0 - xMin) / (xMax - xMin) * w).toFloat()
                val originY = (h - (0.0 - yMin) / (yMax - yMin) * h).toFloat()
                if (originY in 0f..h) drawLine(axisColor, Offset(0f, originY), Offset(w, originY), strokeWidth = 2.5f)
                if (originX in 0f..w) drawLine(axisColor, Offset(originX, 0f), Offset(originX, h), strokeWidth = 2.5f)

                // Plot curve
                val samples = 260
                val path = Path()
                var started = false
                for (i in 0..samples) {
                    val x = xMin + (xMax - xMin) * i / samples
                    val y = ExpressionEngine.evaluateDouble(expr, x, AngleUnit.RAD)
                    if (y.isFinite() && y in (yMin * 4)..(yMax * 4)) {
                        val sx = (i.toFloat() / samples) * w
                        val sy = (h - (y - yMin) / (yMax - yMin) * h).toFloat()
                        if (!started) {
                            path.moveTo(sx, sy)
                            started = true
                        } else {
                            path.lineTo(sx, sy)
                        }
                    } else {
                        started = false
                    }
                }
                drawPath(path, curveColor, style = Stroke(width = 4.5f))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Zoom (±${xRange.toInt()})", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = xRange,
                onValueChange = { xRange = it },
                valueRange = 2f..30f,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun NumField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}
