package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.RemoteSyncStatusCard
import com.example.ui.theme.JetBrainsMono

@Composable
fun AboutAppScreen(
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    onRefreshSync: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSystemInfo: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val pkgInfo = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val versionName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME
    val versionCode = if (pkgInfo != null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode.toInt()
        else @Suppress("DEPRECATION") pkgInfo.versionCode
    } else BuildConfig.VERSION_CODE
    val packageName = context.packageName
    val meta = prefs.appMeta

    var updateDialogText by remember { mutableStateOf<String?>(null) }

    updateDialogText?.let { msg ->
        AlertDialog(
            onDismissRequest = { updateDialogText = null },
            title = { Text("Update Check") },
            text = { Text(msg) },
            confirmButton = { TextButton({ updateDialogText = null }) { Text("OK") } }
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
            Text("About App", style = MaterialTheme.typography.headlineMedium)
        }

        // Hero identity card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.mr_calculator_logo_clear),
                    contentDescription = "MR Calculator Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(22.dp))
                )
                Text(meta.displayAppName.ifBlank { "MR Calculator" }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                if (meta.brandingTagline.isNotBlank()) {
                    Text(meta.brandingTagline, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassBadge("v$versionName (Build $versionCode)", MaterialTheme.colorScheme.primary)
                    GlassBadge("V2 PREMIUM", MaterialTheme.colorScheme.secondary)
                }
                Text(
                    meta.appDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        RemoteSyncStatusCard(syncState = syncState, onRefresh = onRefreshSync)

        if (meta.updateAnnouncement.isNotBlank()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Text(meta.announcementTitle.ifBlank { "Announcement" }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(4.dp))
                Text(meta.updateAnnouncement, style = MaterialTheme.typography.bodyMedium)
            }
        }

        // Actions
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onRefreshSync()
                        updateDialogText = if (meta.latestVersionCode > versionCode) {
                            "A newer version (v${meta.latestVersionName}, build ${meta.latestVersionCode}) is published in Remote Config.\n\nNotes: ${meta.releaseNotes}\n\nPlease install signed updates from your app store or GitHub releases."
                        } else {
                            "You are running v$versionName (build $versionCode).\n\nRemote Config status: ${syncState.statusLabel}."
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Check Updates")
                }
                FilledTonalButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Check out MR Calculator v$versionName — advanced calculator, math lab, converter & encrypted file vault.")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share MR Calculator"))
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share App")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
                        }.onFailure {
                            updateDialogText = "Store listing is not available on this device."
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.StarRate, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rate App")
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${meta.contactEmail}?subject=MR%20Calculator%20v$versionName%20Feedback"))
                            context.startActivity(i)
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Feedback, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Feedback")
                }
            }
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = {
                    runCatching {
                        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${meta.contactEmail}?subject=Problem%20Report%20-%20MR%20Calculator%20v$versionName"))
                        context.startActivity(i)
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.BugReport, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Report a Problem")
            }
        }

        // Metadata table
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Application Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            InfoRow("App Name", "MR Calculator")
            InfoRow("Version Name", versionName)
            InfoRow("Version Code", versionCode.toString())
            InfoRow("Package Name", packageName)
            InfoRow("Release Date", meta.releaseDate)
            InfoRow("Last Updated", prefs.policy.lastUpdatedDate)
            InfoRow("Min Android", "Android 7.0 (API 24+)")
            InfoRow("Compatibility", "Android 7.0 – 16+")
            InfoRow("Build Type", if (BuildConfig.DEBUG) "Debug" else "Release")
            InfoRow("Developer", meta.developerName)
            InfoRow("Contact", meta.contactEmail)
            if (meta.officialWebsite.isNotBlank()) {
                InfoRow("Website", meta.officialWebsite)
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Release Notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(meta.releaseNotes, style = MaterialTheme.typography.bodyMedium)
            if (meta.aboutContent.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(meta.aboutContent, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(meta.developerInfo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(meta.copyrightText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Shortcuts to Legal / System screens
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            AboutNavLink("Open Source Licenses", "Verified libraries & full license texts", Icons.Rounded.Gavel, onOpenLicenses)
            AboutNavLink("Privacy Policy & Terms", "Accurate local-first data disclosures", Icons.Rounded.PrivacyTip, onOpenPrivacy)
            AboutNavLink("App Permissions", "Declared permissions & live status", Icons.Rounded.AdminPanelSettings, onOpenPermissions)
            AboutNavLink("System Information", "Android version, screen & storage", Icons.Rounded.PermDeviceInformation, onOpenSystemInfo)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.42f))
        Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.58f))
    }
}

@Composable
private fun AboutNavLink(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
