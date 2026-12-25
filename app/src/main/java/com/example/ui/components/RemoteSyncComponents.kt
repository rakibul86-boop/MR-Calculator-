package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatLastSyncTimestamp(tsMs: Long): String {
    if (tsMs <= 0L) return "Not synced yet"
    return SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(tsMs))
}

@Composable
fun RemoteSyncStatusCard(
    syncState: RemoteSyncState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when {
        syncState.isSyncing -> MaterialTheme.colorScheme.primary
        !syncState.isOnline -> MaterialTheme.colorScheme.error
        syncState.hasCachedRemoteConfig -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.secondary
    }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (syncState.isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    GlassBadge(
                        text = if (!syncState.isOnline) "OFFLINE" else if (syncState.isSyncing) "SYNCING" else "ONLINE",
                        color = badgeColor
                    )
                    if (syncState.configVersion > 0) {
                        GlassBadge("v${syncState.configVersion}", MaterialTheme.colorScheme.secondary)
                    }
                }
                Text(
                    text = syncState.statusLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Last synced: ${formatLastSyncTimestamp(syncState.lastSyncTimestampMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalIconButton(
                onClick = onRefresh,
                enabled = !syncState.isSyncing
            ) {
                if (syncState.isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Sync remote config")
                }
            }
        }
    }
}

@Composable
fun MaintenanceNoticeBanner(
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                Icons.Rounded.BuildCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title.ifBlank { "Scheduled Maintenance" },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                if (message.isNotBlank()) {
                    Text(
                        message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun AnnouncementBanner(
    prefs: UserPreferences,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val meta = prefs.appMeta
    val annKey = "${prefs.remoteConfigVersion}:${meta.announcementTitle}:${meta.updateAnnouncement.take(24)}"
    if (!meta.announcementActive || meta.updateAnnouncement.isBlank() || prefs.dismissedAnnouncementKey == annKey) {
        return
    }
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Rounded.Campaign,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                if (meta.announcementTitle.isNotBlank()) {
                    Text(
                        meta.announcementTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    meta.updateAnnouncement,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = { onDismiss(annKey) }) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss announcement", modifier = Modifier.size(18.dp))
            }
        }
    }
}
