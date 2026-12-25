package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.OpenSourceLibrary
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono

@Composable
fun OpenSourceLicensesScreen(
    libraries: List<OpenSourceLibrary>,
    syncState: RemoteSyncState,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var query by remember { mutableStateOf("") }
    var expandedName by remember { mutableStateOf<String?>(null) }

    val filtered = remember(query, libraries) {
        if (query.isBlank()) libraries
        else libraries.filter {
            it.name.contains(query, true) || it.organization.contains(query, true) || it.licenseType.contains(query, true)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Open Source Licenses", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${libraries.size} verified libraries • ${syncState.statusLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            GlassBadge(
                if (syncState.isOnline) "ONLINE" else "OFFLINE",
                if (syncState.isOnline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search libraries or licenses...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(filtered, key = { it.name }) { lib ->
                val expanded = expandedName == lib.name
                GlassCard(
                    onClick = { expandedName = if (expanded) null else lib.name },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lib.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${lib.organization} • v${lib.version}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        GlassBadge(lib.licenseType.replace(" License", ""), MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(lib.copyrightNotice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    AnimatedVisibility(visible = expanded) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            Spacer(Modifier.height(8.dp))
                            Text(lib.licenseText, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
