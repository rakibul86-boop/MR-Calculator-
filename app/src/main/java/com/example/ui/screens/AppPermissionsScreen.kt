package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.security.BiometricHelper
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard

@Composable
fun AppPermissionsScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current

    fun check(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    val permissions = listOf(
        Triple(
            "Internet & Network State",
            "Used only when refreshing live currency exchange rates from open.er-api.com.",
            if (check(Manifest.permission.INTERNET)) "Granted (Install-time)" else "Denied"
        ),
        Triple(
            "Vibration",
            "Provides optional tactile feedback when pressing calculator buttons.",
            if (check(Manifest.permission.VIBRATE)) "Granted (Install-time)" else "Denied"
        ),
        Triple(
            "Biometric Authentication",
            "Enables optional fingerprint/face verification for the File Vault and App Lock.",
            if (BiometricHelper.isBiometricAvailable(context)) "Available on device" else "Unavailable / Not enrolled"
        ),
        Triple(
            "File & Media Access (Zero-Permission SAF)",
            "No broad storage permission is requested. MR Calculator uses Android's Photo Picker and Storage Access Framework (SAF) only for files or folders you explicitly select.",
            "User-selected only"
        )
    )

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
            Text("App Permissions", style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                "MR Calculator requests only the minimum permissions needed for its active features. Camera, Microphone, Location, and broad Storage permissions are NOT requested.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        permissions.forEach { (title, purpose, status) ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    GlassBadge(
                        status,
                        if (status.contains("Denied") || status.contains("Unavailable")) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(purpose, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Button(
            onClick = {
                runCatching {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.Settings, null)
            Spacer(Modifier.width(8.dp))
            Text("Open Android App Settings")
        }
        Spacer(Modifier.height(24.dp))
    }
}
