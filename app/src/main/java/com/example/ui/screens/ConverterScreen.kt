package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.currency.RateRefreshStatus
import com.example.data.db.CurrencyRateEntity
import com.example.data.prefs.UserPreferences
import com.example.domain.calc.*
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConverterScreen(
    prefs: UserPreferences,
    cachedRates: List<CurrencyRateEntity>,
    rateStatus: RateRefreshStatus,
    commonCurrencies: List<Pair<String, String>>,
    onRefreshCurrency: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(ConverterCategory.LENGTH) }
    var inputStr by remember { mutableStateOf("1") }
    var fromIndex by remember(selectedCategory) { mutableIntStateOf(0) }
    var toIndex by remember(selectedCategory) { mutableIntStateOf(if (selectedCategory == ConverterCategory.CURRENCY) 1 else 1) }

    var fromCurrency by remember { mutableStateOf("USD") }
    var toCurrency by remember { mutableStateOf("EUR") }
    val clipboard = LocalClipboardManager.current

    val ratesMap = remember(cachedRates) {
        cachedRates.associate { it.code to it.rateFromUsd }
    }

    LaunchedEffect(selectedCategory) {
        if (selectedCategory == ConverterCategory.CURRENCY && cachedRates.isEmpty() && rateStatus is RateRefreshStatus.Idle) {
            onRefreshCurrency()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Unit Converter", style = MaterialTheme.typography.headlineMedium)
            if (selectedCategory == ConverterCategory.CURRENCY) {
                IconButton(
                    onClick = onRefreshCurrency,
                    modifier = Modifier.testTag("btn_refresh_currency")
                ) {
                    if (rateStatus is RateRefreshStatus.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh live exchange rates")
                    }
                }
            }
        }

        // Category horizontal selector (14 categories)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ConverterCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedCategory == ConverterCategory.CURRENCY) {
                // Honest Live / Cached status banner
                val isLive = rateStatus is RateRefreshStatus.LiveUpdated
                val lastTs = prefs.vaultLastCurrencyUpdateMs
                val formattedTime = if (lastTs > 0) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(lastTs))
                } else "Never"
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        GlassBadge(
                            text = when (rateStatus) {
                                is RateRefreshStatus.LiveUpdated -> "LIVE RATES"
                                is RateRefreshStatus.Loading -> "UPDATING..."
                                is RateRefreshStatus.OfflineError -> "CACHED / OFFLINE"
                                is RateRefreshStatus.Idle -> if (lastTs > 0) "CACHED" else "OFFLINE"
                            },
                            color = if (isLive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Updated: $formattedTime",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (rateStatus is RateRefreshStatus.OfflineError) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = rateStatus.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // From Currency Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("From", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    CurrencyDropdown(fromCurrency, commonCurrencies) { fromCurrency = it }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inputStr,
                        onValueChange = { inputStr = it },
                        label = { Text("Amount") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("converter_amount_input")
                    )
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FilledTonalIconButton(onClick = {
                        val tmp = fromCurrency
                        fromCurrency = toCurrency
                        toCurrency = tmp
                    }) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = "Swap currencies")
                    }
                }

                // To Currency Card
                val inputVal = inputStr.toDoubleOrNull() ?: 0.0
                val converted = if (ratesMap.isNotEmpty()) {
                    UnitConverterEngine.convertCurrency(inputVal, fromCurrency, toCurrency, ratesMap)
                } else Double.NaN
                val outText = if (converted.isFinite()) {
                    ExpressionEngine.formatNumber(BigDecimal.valueOf(converted), prefs.decimalPrecision.coerceAtMost(4), prefs.thousandsSeparator)
                } else "Refresh online to load rates"

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("To", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = {
                            if (converted.isFinite()) clipboard.setText(AnnotatedString(outText))
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy converted amount", modifier = Modifier.size(18.dp))
                        }
                    }
                    CurrencyDropdown(toCurrency, commonCurrencies) { toCurrency = it }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = outText,
                        fontFamily = JetBrainsMono,
                        fontSize = if (converted.isFinite()) 32.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                // Standard Unit Converter (13 offline physical categories)
                val units = selectedCategory.units
                val safeFrom = units.getOrElse(fromIndex) { units.first() }
                val safeTo = units.getOrElse(toIndex) { units.last() }
                val inputVal = inputStr.toDoubleOrNull() ?: 0.0
                val outVal = UnitConverterEngine.convert(selectedCategory, inputVal, safeFrom, safeTo)
                val outText = if (outVal.isFinite()) {
                    ExpressionEngine.formatNumber(BigDecimal.valueOf(outVal), prefs.decimalPrecision.coerceAtMost(8), prefs.thousandsSeparator)
                } else "—"

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("From", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    UnitDropdown(safeFrom, units) { chosen -> fromIndex = units.indexOf(chosen) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inputStr,
                        onValueChange = { inputStr = it },
                        label = { Text("Value (${safeFrom.symbol})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("converter_value_input")
                    )
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FilledTonalIconButton(onClick = {
                        val tmp = fromIndex
                        fromIndex = toIndex
                        toIndex = tmp
                    }) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = "Swap units")
                    }
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("To (${safeTo.name})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { clipboard.setText(AnnotatedString(outText)) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy converted value", modifier = Modifier.size(18.dp))
                        }
                    }
                    UnitDropdown(safeTo, units) { chosen -> toIndex = units.indexOf(chosen) }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$outText ${safeTo.symbol}",
                        fontFamily = JetBrainsMono,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("converter_result_text")
                    )
                }

                // Quick reference table against all units in category
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("All ${selectedCategory.label} equivalents", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    units.forEach { u ->
                        val v = UnitConverterEngine.convert(selectedCategory, inputVal, safeFrom, u)
                        val fmt = if (v.isFinite()) ExpressionEngine.formatNumber(BigDecimal.valueOf(v), 6, prefs.thousandsSeparator) else "—"
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(u.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$fmt ${u.symbol}", fontFamily = JetBrainsMono, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdown(
    selected: UnitDef,
    options: List<UnitDef>,
    onSelect: (UnitDef) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = "${selected.name} (${selected.symbol})",
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { u ->
                DropdownMenuItem(
                    text = { Text("${u.name} (${u.symbol})") },
                    onClick = { onSelect(u); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyDropdown(
    selectedCode: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val display = options.firstOrNull { it.first == selectedCode }?.let { "${it.first} — ${it.second}" } ?: selectedCode
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = display,
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text("$code — $name", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = { onSelect(code); expanded = false }
                )
            }
        }
    }
}
