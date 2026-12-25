package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.UserPreferences
import com.example.ui.CalcUiState
import com.example.ui.components.CalcKeyButton
import com.example.ui.components.CalcKeyType
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassStyle

@Composable
fun CalculatorScreen(
    state: CalcUiState,
    prefs: UserPreferences,
    onKeyInput: (String) -> Unit,
    onExpressionEdited: (String) -> Unit,
    onSmartParen: () -> Unit,
    onToggleSign: () -> Unit,
    onClearAll: () -> Unit,
    onBackspace: () -> Unit,
    onEvaluate: () -> Unit,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
    onOpenScientific: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissAnnouncement: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var copiedHint by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (prefs.appMeta.maintenanceMode) {
            com.example.ui.components.MaintenanceNoticeBanner(
                title = prefs.appMeta.maintenanceTitle,
                message = prefs.appMeta.maintenanceMessage
            )
        }
        com.example.ui.components.AnnouncementBanner(
            prefs = prefs,
            onDismiss = onDismissAnnouncement
        )

        // Top header bar with brand and quick icon shortcuts
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.mr_calculator_logo_clear),
                    contentDescription = "MR Calculator Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column {
                    Text(
                        text = prefs.appMeta.displayAppName.ifBlank { "MR Calculator" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (prefs.memoryValue != "0" && prefs.memoryValue.isNotBlank()) {
                        Text(
                            text = "M = ${prefs.memoryValue}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("shortcut_history")
                ) {
                    Icon(Icons.Outlined.History, contentDescription = "Calculation History")
                }
                IconButton(
                    onClick = onOpenVault,
                    modifier = Modifier.testTag("shortcut_vault")
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = "Secure File Vault",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("shortcut_settings")
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                }
            }
        }

        // Quick mode shortcut strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickShortcutChip("Scientific", Icons.Rounded.Functions, onOpenScientific)
            QuickShortcutChip("Converter", Icons.Rounded.SwapHoriz, onOpenConverter)
            QuickShortcutChip("Special", Icons.Rounded.GridView, onOpenTools)
            QuickShortcutChip("Vault", Icons.Rounded.Shield, onOpenVault, MaterialTheme.colorScheme.tertiary)
        }

        // Glass calculation display card
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.32f)
                .defaultMinSize(minHeight = 148.dp),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassBadge(
                    text = if (prefs.liquidGlassEnabled) "GLASS" else "SOLID",
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        clipboard.getText()?.text?.let { pasted ->
                            if (pasted.isNotBlank()) onExpressionEdited(pasted)
                        }
                    }) {
                        Icon(
                            Icons.Outlined.ContentPaste,
                            contentDescription = "Paste expression",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        val toCopy = state.finalResult.ifBlank { state.previewResult }.ifBlank { state.expression }
                        if (toCopy.isNotBlank()) {
                            clipboard.setText(AnnotatedString(toCopy))
                            copiedHint = true
                        }
                    }) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = "Copy result",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onBackspace,
                        modifier = Modifier.testTag("btn_backspace")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Editable Expression line (supports hardware/software keyboard & cursor editing)
            val exprColor = if (state.justEvaluated) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val exprFontSize = when {
                state.justEvaluated -> 22.sp
                state.expression.length > 18 -> 24.sp
                state.expression.length > 12 -> 30.sp
                else -> 38.sp
            }
            BasicTextField(
                value = state.expression,
                onValueChange = onExpressionEdited,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMono,
                    fontSize = exprFontSize,
                    fontWeight = if (state.justEvaluated) FontWeight.Normal else FontWeight.Medium,
                    color = exprColor,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onEvaluate() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calc_expression_input"),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        if (state.expression.isEmpty()) {
                            Text(
                                text = "0",
                                fontFamily = JetBrainsMono,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                        inner()
                    }
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Result / Preview / Error line
            val resultText = state.errorMessage
                ?: if (state.justEvaluated) "= ${state.finalResult}"
                else if (state.previewResult.isNotBlank()) state.previewResult
                else ""

            AnimatedVisibility(visible = resultText.isNotEmpty() || copiedHint) {
                LaunchedEffect(copiedHint) {
                    if (copiedHint) {
                        kotlinx.coroutines.delay(1400)
                        copiedHint = false
                    }
                }
                Text(
                    text = if (copiedHint) "Copied to clipboard" else resultText,
                    fontFamily = JetBrainsMono,
                    fontSize = if (state.justEvaluated) 38.sp else 24.sp,
                    fontWeight = if (state.justEvaluated) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        copiedHint -> MaterialTheme.colorScheme.tertiary
                        state.errorMessage != null -> MaterialTheme.colorScheme.error
                        state.justEvaluated -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_result_text")
                )
            }
        }

        // Memory bar: MC, MR, M+, M-
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "MC" to onMemoryClear,
                "MR" to onMemoryRecall,
                "M+" to onMemoryAdd,
                "M-" to onMemorySubtract
            ).forEach { (label, action) ->
                val glass = LocalGlassStyle.current
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.keyFill.copy(alpha = 0.65f))
                        .clickable(onClick = action)
                        .testTag("btn_mem_${label.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Keypad grid (5 rows × 4 columns)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.68f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val haptics = prefs.vibrationEnabled
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKeyButton("AC", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.CLEAR, haptics, testTag = "btn_ac") { onClearAll() }
                CalcKeyButton("( )", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.FUNCTION, haptics, testTag = "btn_paren") { onSmartParen() }
                CalcKeyButton("%", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.FUNCTION, haptics, testTag = "btn_percent") { onKeyInput("%") }
                CalcKeyButton("÷", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.OPERATOR, haptics, fontSize = 28.sp, testTag = "btn_div") { onKeyInput("÷") }
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKeyButton("7", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_7") { onKeyInput("7") }
                CalcKeyButton("8", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_8") { onKeyInput("8") }
                CalcKeyButton("9", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_9") { onKeyInput("9") }
                CalcKeyButton("×", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.OPERATOR, haptics, fontSize = 28.sp, testTag = "btn_mul") { onKeyInput("×") }
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKeyButton("4", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_4") { onKeyInput("4") }
                CalcKeyButton("5", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_5") { onKeyInput("5") }
                CalcKeyButton("6", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_6") { onKeyInput("6") }
                CalcKeyButton("−", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.OPERATOR, haptics, fontSize = 28.sp, testTag = "btn_sub") { onKeyInput("−") }
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKeyButton("1", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_1") { onKeyInput("1") }
                CalcKeyButton("2", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_2") { onKeyInput("2") }
                CalcKeyButton("3", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_3") { onKeyInput("3") }
                CalcKeyButton("+", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.OPERATOR, haptics, fontSize = 28.sp, testTag = "btn_add") { onKeyInput("+") }
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcKeyButton("±", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_sign") { onToggleSign() }
                CalcKeyButton("0", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_0") { onKeyInput("0") }
                CalcKeyButton(".", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.NUMBER, haptics, testTag = "btn_dot") { onKeyInput(".") }
                CalcKeyButton("=", Modifier.weight(1f).fillMaxHeight(), CalcKeyType.EQUALS, haptics, fontSize = 30.sp, testTag = "btn_equals") { onEvaluate() }
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val glass = LocalGlassStyle.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = glass.cardFill,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = tint)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
