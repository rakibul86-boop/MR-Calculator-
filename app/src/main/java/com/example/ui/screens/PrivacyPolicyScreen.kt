package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.formatLastSyncTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrivacyPolicyScreen(
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    onAcceptPolicy: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val p = prefs.policy
    val acceptedCurrent = p.acceptedVersion == p.policyVersion
    var showTerms by remember { mutableStateOf(false) }

    if (showTerms) {
        AlertDialog(
            onDismissRequest = { showTerms = false },
            title = { Text("Terms & Conditions") },
            text = { Text(p.termsSummary, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ showTerms = false }) { Text("Close") } }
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
            Text("Privacy Policy", style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                GlassBadge("Policy v${p.policyVersion}", MaterialTheme.colorScheme.primary)
                GlassBadge(
                    if (syncState.isOnline) "ONLINE" else "OFFLINE CACHED",
                    if (syncState.isOnline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Updated: ${p.lastUpdatedDate} • Last synced: ${formatLastSyncTimestamp(syncState.lastSyncTimestampMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            PolicySection("1. Introduction", p.policyIntro)
            PolicySection("2. Information Collected & Not Collected", p.dataCollectedNote)
            PolicySection("3. Local Data Storage", "Calculation history, cached currency rates, preferences, and encrypted vault metadata remain strictly on your device in Room and DataStore. Android Auto Backup and device-to-device transfer are disabled for vault data.")
            PolicySection("4. Secure File Vault", "Imported files are encrypted locally with AES-256-GCM using a random 256-bit DEK wrapped via PBKDF2WithHmacSHA256 (120,000 iterations) and sealed with Android Keystore when available. Losing both your password and recovery code means encrypted files cannot be recovered.")
            PolicySection("5. File & Hardware Permissions", "The File Manager and File Vault rely on Android's Storage Access Framework (SAF) and Photo Picker—MR Calculator never requests broad storage scanning permissions. Vibration is used for optional keypad haptics, and optional biometrics use Android's system BiometricPrompt.")
            PolicySection("6. Internet Usage & Third Parties", "Internet access is used solely when you refresh currency exchange rates from open.er-api.com. No advertising SDKs or analytics trackers are included in this build.")
            PolicySection("7. Data Sharing & Deletion", "MR Calculator does not sell or share your personal data. Deleting vault files securely overwrites and deletes the encrypted copy. Clearing history or uninstalling removes local data.")
            PolicySection("8. Children's Privacy", "MR Calculator does not knowingly collect personal information from children or create user accounts.")
            PolicySection("9. Security & Policy Updates", "We may update this policy as new features are introduced. Changes are reflected in the version number and date above.")
            PolicySection("10. Contact", "Questions? Reach out at ${prefs.appMeta.contactEmail}.")
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            if (acceptedCurrent) {
                val dateStr = if (p.acceptedAtMs > 0) {
                    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(p.acceptedAtMs))
                } else ""
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("Accepted v${p.policyVersion} ${if (dateStr.isNotEmpty()) "on $dateStr" else ""}", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = onAcceptPolicy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Accept & Continue")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showTerms = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("View Terms & Conditions")
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(3.dp))
    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    Spacer(Modifier.height(10.dp))
}
