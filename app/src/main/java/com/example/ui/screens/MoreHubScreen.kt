package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.MaintenanceNoticeBanner
import com.example.ui.components.RemoteSyncStatusCard

@Composable
fun MoreHubScreen(
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    onRefreshSync: () -> Unit,
    historyCount: Int,
    vaultCount: Int,
    onOpenVault: () -> Unit,
    onOpenFileManager: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSystemInfo: () -> Unit,
    onOpenAdmin: () -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hub & Security", style = MaterialTheme.typography.headlineMedium)
            GlassBadge("V${BuildConfig.VERSION_NAME}", MaterialTheme.colorScheme.secondary)
        }
        Text(
            "Encrypted vault, file manager, history, app info, legal disclosures, and admin controls",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (prefs.appMeta.maintenanceMode) {
            MaintenanceNoticeBanner(
                title = prefs.appMeta.maintenanceTitle,
                message = prefs.appMeta.maintenanceMessage
            )
        }

        RemoteSyncStatusCard(syncState = syncState, onRefresh = onRefreshSync)

        // Hero Liquid Glass quick toggle card
        if (prefs.features.liquidGlassControlEnabled) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("White Liquid Glass UI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (prefs.liquidGlassEnabled) "Translucent glass, reflections & blur active"
                            else "Solid Material mode active (battery saver)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.liquidGlassEnabled,
                        onCheckedChange = onToggleLiquidGlass,
                        modifier = Modifier.testTag("hub_glass_toggle")
                    )
                }
            }
        }

        if (prefs.features.vaultEnabled) {
            HubActionCard(
                title = "Secure File Vault",
                subtitle = if (prefs.vaultConfigured) "$vaultCount encrypted file(s) • AES-256-GCM" else "Hide & encrypt photos, videos, PDFs & docs",
                badge = if (prefs.vaultConfigured) "LOCKED" else "ENCRYPT",
                icon = Icons.Rounded.EnhancedEncryption,
                tint = MaterialTheme.colorScheme.tertiary,
                testTag = "hub_vault_card",
                onClick = onOpenVault
            )
        }

        HubActionCard(
            title = "File Manager",
            subtitle = "Browse Downloads & folders via Android SAF",
            badge = "SAF",
            icon = Icons.Rounded.FolderOpen,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "hub_files_card",
            onClick = onOpenFileManager
        )

        if (prefs.features.historyEnabled) {
            HubActionCard(
                title = "Calculation History",
                subtitle = "$historyCount saved calculation(s) • Search & favorites",
                badge = null,
                icon = Icons.Rounded.History,
                tint = MaterialTheme.colorScheme.secondary,
                testTag = "hub_history_card",
                onClick = onOpenHistory
            )
        }

        HubActionCard(
            title = "Settings",
            subtitle = "Theme, precision, vibration, security & privacy",
            badge = null,
            icon = Icons.Rounded.Settings,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "hub_settings_card",
            onClick = onOpenSettings
        )

        HubActionCard(
            title = "About App",
            subtitle = "MR Calculator v${BuildConfig.VERSION_NAME} • Updates, share & feedback",
            badge = null,
            icon = Icons.Rounded.Info,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "hub_about_card",
            onClick = onOpenAbout
        )

        HubActionCard(
            title = "Open Source Licenses",
            subtitle = "Verified project libraries & license notices",
            badge = null,
            icon = Icons.Rounded.Gavel,
            tint = MaterialTheme.colorScheme.secondary,
            testTag = "hub_licenses_card",
            onClick = onOpenLicenses
        )

        HubActionCard(
            title = "Privacy Policy & Terms",
            subtitle = "Policy v${prefs.policy.policyVersion} • Transparent disclosures",
            badge = null,
            icon = Icons.Rounded.PrivacyTip,
            tint = MaterialTheme.colorScheme.tertiary,
            testTag = "hub_privacy_card",
            onClick = onOpenPrivacy
        )

        HubActionCard(
            title = "App Permissions",
            subtitle = "Declared permissions & live status",
            badge = null,
            icon = Icons.Rounded.AdminPanelSettings,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "hub_permissions_card",
            onClick = onOpenPermissions
        )

        HubActionCard(
            title = "System Information",
            subtitle = "Android version, display & storage metrics",
            badge = null,
            icon = Icons.Rounded.PermDeviceInformation,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "hub_sysinfo_card",
            onClick = onOpenSystemInfo
        )

        HubActionCard(
            title = "Admin Panel",
            subtitle = if (prefs.adminConfigured) "Authenticated local administrator only" else "Set up local administrator account",
            badge = "ADMIN",
            icon = Icons.Rounded.Security,
            tint = MaterialTheme.colorScheme.secondary,
            testTag = "hub_admin_card",
            onClick = onOpenAdmin
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HubActionCard(
    title: String,
    subtitle: String,
    badge: String?,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    GlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tint.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (badge != null) GlassBadge(badge, tint)
                }
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
