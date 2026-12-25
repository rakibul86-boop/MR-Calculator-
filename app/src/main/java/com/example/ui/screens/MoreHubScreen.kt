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
import com.example.data.prefs.UserPreferences
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard

@Composable
fun MoreHubScreen(
    prefs: UserPreferences,
    historyCount: Int,
    vaultCount: Int,
    onOpenVault: () -> Unit,
    onOpenFileManager: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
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
        Text("Hub & Security", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Encrypted vault, privacy-first file manager, calculation history, and preferences",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Hero Liquid Glass quick toggle card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Liquid Glass UI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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

        HubActionCard(
            title = "Secure File Vault",
            subtitle = if (prefs.vaultConfigured) "$vaultCount encrypted file(s) • AES-256-GCM" else "Hide & encrypt photos, videos, PDFs & docs",
            badge = if (prefs.vaultConfigured) "LOCKED" else "NEW",
            icon = Icons.Rounded.EnhancedEncryption,
            tint = MaterialTheme.colorScheme.tertiary,
            testTag = "hub_vault_card",
            onClick = onOpenVault
        )

        HubActionCard(
            title = "File Manager",
            subtitle = "Browse Downloads & folders via Android SAF",
            badge = "SAF",
            icon = Icons.Rounded.FolderOpen,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "hub_files_card",
            onClick = onOpenFileManager
        )

        HubActionCard(
            title = "Calculation History",
            subtitle = "$historyCount saved calculation(s) • Search & favorites",
            badge = null,
            icon = Icons.Rounded.History,
            tint = MaterialTheme.colorScheme.secondary,
            testTag = "hub_history_card",
            onClick = onOpenHistory
        )

        HubActionCard(
            title = "Settings",
            subtitle = "Theme, precision, vibration, security & privacy",
            badge = null,
            icon = Icons.Rounded.Settings,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "hub_settings_card",
            onClick = onOpenSettings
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
                    .background(tint.copy(alpha = 0.15f))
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
