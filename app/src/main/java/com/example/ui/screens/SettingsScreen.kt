package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.prefs.AngleUnit
import com.example.data.prefs.LockTimeout
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import com.example.ui.MainViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillTabs
import com.example.ui.components.RemoteSyncStatusCard

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    onRefreshSync: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSystemInfo: () -> Unit,
    onOpenAdmin: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var showChangePwd by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var noticeText by remember { mutableStateOf<String?>(null) }

    if (showChangePwd) {
        ChangePasswordDialog(
            onDismiss = { showChangePwd = false },
            onSubmit = { curr, next, cb ->
                viewModel.changeVaultPassword(curr, next, prefs.vaultUsePinMode, cb)
            }
        )
    }

    noticeText?.let { msg ->
        AlertDialog(
            onDismissRequest = { noticeText = null },
            title = { Text("MR Calculator") },
            text = { Text(msg) },
            confirmButton = { TextButton({ noticeText = null }) { Text("OK") } }
        )
    }

    if (showLanguage) {
        val langs = listOf("en" to "English", "bn" to "বাংলা (Bengali)", "hi" to "हिन्दी (Hindi)", "es" to "Español", "ar" to "العربية")
        AlertDialog(
            onDismissRequest = { showLanguage = false },
            title = { Text("Language Preference") },
            text = {
                Column {
                    langs.forEach { (code, name) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.setLanguage(code)
                                showLanguage = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = prefs.languageCode == code, onClick = {
                                viewModel.setLanguage(code)
                                showLanguage = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Text(name)
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showLanguage = false }) { Text("Close") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        // Appearance & White Liquid Glass
        if (prefs.features.themeOptionsEnabled || prefs.features.liquidGlassControlEnabled) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Appearance", Icons.Rounded.Palette)
                if (prefs.features.themeOptionsEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Text("Theme", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    GlassPillTabs(
                        items = listOf("System", "Light", "Dark"),
                        selectedIndex = prefs.themeMode.ordinal,
                        onSelect = { viewModel.setThemeMode(ThemeMode.entries[it]) }
                    )
                }
                if (prefs.features.liquidGlassControlEnabled) {
                    Spacer(Modifier.height(12.dp))
                    ToggleRow(
                        title = "Liquid Glass Mode",
                        subtitle = "Soft white frosted surfaces, reflections & blur",
                        checked = prefs.liquidGlassEnabled,
                        testTag = "toggle_liquid_glass",
                        onCheckedChange = { viewModel.setLiquidGlass(it) }
                    )
                }
            }
        }

        // Calculator & Precision
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Calculator", Icons.Rounded.Calculate)
            Spacer(Modifier.height(8.dp))
            ToggleRow("Vibration Feedback", "Haptic pulse on button press", prefs.vibrationEnabled) {
                viewModel.setVibration(it)
            }
            ToggleRow("Sound Effects", "Subtle click audio on keypad", prefs.soundEnabled) {
                viewModel.setSound(it)
            }
            ToggleRow("Thousands Separator", "Format 1000 as 1,000", prefs.thousandsSeparator) {
                viewModel.setThousandsSeparator(it)
            }
            Spacer(Modifier.height(8.dp))
            Text("Decimal Precision: ${prefs.decimalPrecision}", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = prefs.decimalPrecision.toFloat(),
                onValueChange = { viewModel.setDecimalPrecision(it.toInt()) },
                valueRange = 2f..16f,
                steps = 13
            )
            Spacer(Modifier.height(6.dp))
            Text("Angle Unit", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            GlassPillTabs(
                items = listOf("Degrees (DEG)", "Radians (RAD)"),
                selectedIndex = prefs.angleUnit.ordinal,
                onSelect = { viewModel.setAngleUnit(AngleUnit.entries[it]) }
            )
            if (prefs.features.historyEnabled) {
                Spacer(Modifier.height(8.dp))
                NavRow("Calculation History", "Search, favorite & clear saved items", Icons.Rounded.History, onOpenHistory)
            }
        }

        // Security & File Vault
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Vault & Security", Icons.Rounded.Shield)
            Spacer(Modifier.height(8.dp))
            if (prefs.features.vaultEnabled) {
                NavRow(
                    title = if (prefs.vaultConfigured) "Open File Vault" else "Set Up File Vault",
                    subtitle = "AES-256-GCM encrypted local storage",
                    icon = Icons.Rounded.Lock,
                    onClick = onOpenVault
                )
            }
            if (prefs.vaultConfigured) {
                NavRow("Change Vault Password", "Re-wraps encryption key safely", Icons.Rounded.Password) {
                    showChangePwd = true
                }
                ToggleRow("App Lock", "Require password when opening app", prefs.appLockEnabled) {
                    viewModel.setAppLock(it)
                }
                ToggleRow("Biometric Quick Unlock", "Optional fingerprint / face check", prefs.biometricEnabled) {
                    viewModel.setBiometric(it)
                }
                ToggleRow("Delete Original After Import", "Only after SHA-256 verification", prefs.vaultAutoDeleteAfterImport) {
                    viewModel.setVaultAutoDelete(it)
                }
                Spacer(Modifier.height(8.dp))
                Text("Auto-Lock Timeout", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LockTimeout.entries.forEach { timeout ->
                        FilterChip(
                            selected = prefs.lockTimeout == timeout,
                            onClick = { viewModel.setLockTimeout(timeout) },
                            label = { Text(timeout.label.take(6)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            NavRow("App Permissions", "Declared permissions & live status", Icons.Rounded.AdminPanelSettings, onOpenPermissions)
        }

        // Information, Legal & Support
        RemoteSyncStatusCard(syncState = syncState, onRefresh = onRefreshSync)

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("App Information & Legal", Icons.Rounded.Info)
            Spacer(Modifier.height(6.dp))
            NavRow("About App", "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Details & updates", Icons.Rounded.Info, onOpenAbout)
            NavRow("Open Source Licenses", "Verified libraries & full texts", Icons.Rounded.Gavel, onOpenLicenses)
            NavRow("Privacy Policy & Terms", "Policy v${prefs.policy.policyVersion} • Local-first", Icons.Rounded.PrivacyTip, onOpenPrivacy)
            NavRow("System Information", "Android version, display & storage", Icons.Rounded.PermDeviceInformation, onOpenSystemInfo)
            NavRow("Language", "Current: ${prefs.languageCode.uppercase()}", Icons.Rounded.Language) { showLanguage = true }
            NavRow("Admin Panel", "Cloud Admin (Google) & Local Admin", Icons.Rounded.Security, onOpenAdmin)
            NavRow("Rate App", "Leave a review on the store", Icons.Rounded.StarRate) {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")))
                }.onFailure { noticeText = "Store listing is not available on this device." }
            }
            NavRow("Send Feedback", "Share suggestions via email", Icons.Rounded.Feedback) {
                runCatching {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${prefs.appMeta.contactEmail}?subject=MR%20Calculator%20v${BuildConfig.VERSION_NAME}%20Feedback"))
                    context.startActivity(intent)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun NavRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, (Boolean, String) -> Unit) -> Unit
) {
    var curr by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Vault Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(curr, { curr = it }, label = { Text("Current Password / PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(next, { next = it }, label = { Text("New Password / PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(confirm, { confirm = it }, label = { Text("Confirm New") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                msg?.let { Text(it, color = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary) }
            }
        },
        confirmButton = {
            TextButton({
                if (next.length < 4) {
                    isErr = true; msg = "Min 4 characters"
                } else if (next != confirm) {
                    isErr = true; msg = "Passwords do not match"
                } else {
                    onSubmit(curr, next) { ok, res ->
                        isErr = !ok; msg = res
                        if (ok) onDismiss()
                    }
                }
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}
