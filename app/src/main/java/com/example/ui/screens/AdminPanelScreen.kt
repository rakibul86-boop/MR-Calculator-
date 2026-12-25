package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.db.AdminAuditLogEntity
import com.example.data.prefs.UserPreferences
import com.example.ui.AdminSessionState
import com.example.ui.MainViewModel
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminPanelScreen(
    viewModel: MainViewModel,
    prefs: UserPreferences,
    session: AdminSessionState,
    logs: List<AdminAuditLogEntity>,
    historyCount: Int,
    vaultCount: Int,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        viewModel.checkAdminSessionExpiry()
    }

    when {
        !prefs.adminConfigured -> AdminClaimSetupView(
            session = session,
            onBack = onBack,
            onClaim = { email, pwd -> viewModel.claimLocalAdmin(email, pwd) }
        )
        !session.isAuthenticated -> AdminLoginView(
            prefs = prefs,
            session = session,
            onBack = onBack,
            onLogin = { email, pwd -> viewModel.loginAdmin(email, pwd) }
        )
        else -> AdminDashboardView(
            viewModel = viewModel,
            prefs = prefs,
            session = session,
            logs = logs,
            historyCount = historyCount,
            vaultCount = vaultCount,
            onBack = onBack
        )
    }
}

@Composable
private fun AdminClaimSetupView(
    session: AdminSessionState,
    onBack: () -> Unit,
    onClaim: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var pwd by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var localErr by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text("Admin Setup", style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.secondary)
                Text("Local Admin Mode Notice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "No remote backend server is connected in this build. Local Admin Mode stores a salted PBKDF2-SHA256 hash on this device only (zero hardcoded passwords or backdoors) and does NOT provide server-grade multi-device access control.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(email, { email = it }, label = { Text("Administrator Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(pwd, { pwd = it }, label = { Text("Create Password (min 8 chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(confirm, { confirm = it }, label = { Text("Confirm Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            (localErr ?: session.errorMessage)?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                enabled = !session.isBusy,
                onClick = {
                    if (pwd != confirm) localErr = "Passwords do not match"
                    else { localErr = null; onClaim(email, pwd) }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Claim Local Admin Account")
            }
        }
    }
}

@Composable
private fun AdminLoginView(
    prefs: UserPreferences,
    session: AdminSessionState,
    onBack: () -> Unit,
    onLogin: (String, String) -> Unit
) {
    var email by remember { mutableStateOf(prefs.adminEmail) }
    var pwd by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text("Admin Sign In", style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            GlassBadge("LOCAL ADMIN • PBKDF2-SHA256", MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(email, { email = it }, label = { Text("Admin Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(pwd, { pwd = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            session.statusMessage?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.primary)
            }
            session.errorMessage?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                enabled = !session.isBusy && pwd.isNotEmpty(),
                onClick = { onLogin(email, pwd) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Sign In to Admin Panel")
            }
        }
    }
}

@Composable
private fun AdminDashboardView(
    viewModel: MainViewModel,
    prefs: UserPreferences,
    session: AdminSessionState,
    logs: List<AdminAuditLogEntity>,
    historyCount: Int,
    vaultCount: Int,
    onBack: () -> Unit
) {
    val tabs = listOf("Dashboard", "App Info", "Updates", "Features", "Policy", "Logs & Auth")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Column {
                    Text("Admin Panel", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(session.actorEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = { viewModel.logoutAdmin() }) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Admin logout", tint = MaterialTheme.colorScheme.error)
            }
        }

        session.statusMessage?.let { GlassBadge(it, MaterialTheme.colorScheme.tertiary) }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(tabs) { idx, label ->
                FilterChip(selectedTab == idx, { selectedTab = idx }, { Text(label) }, Modifier.heightIn(min = 48.dp))
            }
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        InfoRow("Installed Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                        InfoRow("Package", BuildConfig.APPLICATION_ID)
                        InfoRow("History Entries", historyCount.toString())
                        InfoRow("Vault Files", vaultCount.toString())
                        InfoRow("Android API", "API ${Build.VERSION.SDK_INT}")
                        InfoRow("Active Policy", "v${prefs.policy.policyVersion}")
                        InfoRow("Auth Mode", "Local Admin (PBKDF2)")
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Feature Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        val f = prefs.features
                        InfoRow("Scientific", if (f.scientificEnabled) "ON" else "OFF")
                        InfoRow("Converter", if (f.converterEnabled) "ON" else "OFF")
                        InfoRow("Special Tools", if (f.toolsEnabled) "ON" else "OFF")
                        InfoRow("History", if (f.historyEnabled) "ON" else "OFF")
                        InfoRow("File Vault", if (f.vaultEnabled) "ON" else "OFF")
                    }
                }
                1 -> {
                    var devName by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.developerName) }
                    var devInfo by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.developerInfo) }
                    var desc by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.appDescription) }
                    var email by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.contactEmail) }
                    var site by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.officialWebsite) }
                    var copyright by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.copyrightText) }
                    var support by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.supportInfo) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(devName, { devName = it }, label = { Text("Developer Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(devInfo, { devInfo = it }, label = { Text("Developer Info") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(desc, { desc = it }, label = { Text("App Description") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(email, { email = it }, label = { Text("Contact Email") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(site, { site = it }, label = { Text("Official Website") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(copyright, { copyright = it }, label = { Text("Copyright Text") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(support, { support = it }, label = { Text("Support Info") }, modifier = Modifier.fillMaxWidth())
                            Button({
                                viewModel.updateAppMetadata(
                                    prefs.appMeta.copy(
                                        developerName = devName,
                                        developerInfo = devInfo,
                                        appDescription = desc,
                                        contactEmail = email,
                                        officialWebsite = site,
                                        copyrightText = copyright,
                                        supportInfo = support
                                    )
                                )
                            }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Save App Info") }
                        }
                    }
                }
                2 -> {
                    var latestName by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.latestVersionName) }
                    var latestCode by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.latestVersionCode.toString()) }
                    var minVer by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.minSupportedVersion) }
                    var notes by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.releaseNotes) }
                    var ann by remember(prefs.appMeta) { mutableStateOf(prefs.appMeta.updateAnnouncement) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Installed: v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelLarge)
                            OutlinedTextField(latestName, { latestName = it }, label = { Text("Latest Version Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(latestCode, { latestCode = it }, label = { Text("Latest Version Code") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(minVer, { minVer = it }, label = { Text("Minimum Supported Version") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(notes, { notes = it }, label = { Text("Release Notes") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(ann, { ann = it }, label = { Text("Update Announcement (optional)") }, modifier = Modifier.fillMaxWidth())
                            Button({
                                viewModel.updateAppMetadata(
                                    prefs.appMeta.copy(
                                        latestVersionName = latestName,
                                        latestVersionCode = latestCode.toIntOrNull() ?: BuildConfig.VERSION_CODE,
                                        minSupportedVersion = minVer,
                                        releaseNotes = notes,
                                        updateAnnouncement = ann
                                    )
                                )
                            }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Save Update Metadata") }
                        }
                    }
                }
                3 -> {
                    val f = prefs.features
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Disabling File Vault visibility never removes or weakens existing encrypted user files.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        AdminSwitchRow("Scientific Calculator", f.scientificEnabled) { viewModel.updateFeatureFlags(f.copy(scientificEnabled = it)) }
                        AdminSwitchRow("Unit & Currency Converter", f.converterEnabled) { viewModel.updateFeatureFlags(f.copy(converterEnabled = it)) }
                        AdminSwitchRow("Special Tools", f.toolsEnabled) { viewModel.updateFeatureFlags(f.copy(toolsEnabled = it)) }
                        AdminSwitchRow("Calculation History", f.historyEnabled) { viewModel.updateFeatureFlags(f.copy(historyEnabled = it)) }
                        AdminSwitchRow("File Vault Entry", f.vaultEnabled) { viewModel.updateFeatureFlags(f.copy(vaultEnabled = it)) }
                        AdminSwitchRow("Liquid Glass Toggle", f.liquidGlassControlEnabled) { viewModel.updateFeatureFlags(f.copy(liquidGlassControlEnabled = it)) }
                        AdminSwitchRow("Theme Options", f.themeOptionsEnabled) { viewModel.updateFeatureFlags(f.copy(themeOptionsEnabled = it)) }
                    }
                }
                4 -> {
                    var ver by remember(prefs.policy) { mutableStateOf(prefs.policy.policyVersion) }
                    var updated by remember(prefs.policy) { mutableStateOf(prefs.policy.lastUpdatedDate) }
                    var intro by remember(prefs.policy) { mutableStateOf(prefs.policy.policyIntro) }
                    var dataNote by remember(prefs.policy) { mutableStateOf(prefs.policy.dataCollectedNote) }
                    var terms by remember(prefs.policy) { mutableStateOf(prefs.policy.termsSummary) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(ver, { ver = it }, label = { Text("Policy Version") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(updated, { updated = it }, label = { Text("Last Updated Date") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(intro, { intro = it }, label = { Text("Introduction") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(dataNote, { dataNote = it }, label = { Text("Data Collection Disclosure") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(terms, { terms = it }, label = { Text("Terms Summary") }, modifier = Modifier.fillMaxWidth())
                            Button({
                                viewModel.publishPolicy(
                                    prefs.policy.copy(
                                        policyVersion = ver,
                                        lastUpdatedDate = updated,
                                        policyIntro = intro,
                                        dataCollectedNote = dataNote,
                                        termsSummary = terms
                                    )
                                )
                            }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Publish Policy Update") }
                        }
                    }
                }
                5 -> {
                    var curr by remember { mutableStateOf("") }
                    var next by remember { mutableStateOf("") }
                    var msg by remember { mutableStateOf<String?>(null) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Change Admin Credentials", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(curr, { curr = it }, label = { Text("Current Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(next, { next = it }, label = { Text("New Password (min 8 chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                        msg?.let { Spacer(Modifier.height(6.dp)); Text(it, color = MaterialTheme.colorScheme.primary) }
                        Spacer(Modifier.height(8.dp))
                        Button({
                            viewModel.changeAdminPassword(curr, next) { ok, res ->
                                msg = res
                                if (ok) { curr = ""; next = "" }
                            }
                        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Update Admin Password") }
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Activity Audit Log (${logs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        if (logs.isEmpty()) {
                            Text("No admin actions recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            logs.take(40).forEach { entry ->
                                val ts = SimpleDateFormat("MMM d HH:mm:ss", Locale.getDefault()).format(Date(entry.timestamp))
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("${entry.action} • $ts", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("${entry.detail} (${entry.actor})", style = MaterialTheme.typography.bodyMedium)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AdminSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
