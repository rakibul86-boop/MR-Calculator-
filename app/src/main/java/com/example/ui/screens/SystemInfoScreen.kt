package com.example.ui.screens

import android.os.Build
import android.os.StatFs
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.GlassCard

@Composable
fun SystemInfoScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val freeStorage = remember {
        runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        }.getOrDefault(0L)
    }
    val totalStorage = remember {
        runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.totalBytes
        }.getOrDefault(0L)
    }

    val pkgInfo = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val verName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME
    val verCode = if (pkgInfo != null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode.toInt()
        else @Suppress("DEPRECATION") pkgInfo.versionCode
    } else BuildConfig.VERSION_CODE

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
            Text("System Information", style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Device Environment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            InfoRow("Android Version", "Android ${Build.VERSION.RELEASE}")
            InfoRow("SDK Level", "API ${Build.VERSION.SDK_INT}")
            InfoRow("Manufacturer", Build.MANUFACTURER.replaceFirstChar { it.uppercase() })
            InfoRow("Model", Build.MODEL)
            InfoRow("Resolution", "${dm.widthPixels} × ${dm.heightPixels} px")
            InfoRow("Screen Density", "${dm.densityDpi} dpi (${String.format("%.2f", dm.density)}×)")
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Application & Storage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            InfoRow("App Version", "$verName (Build $verCode)")
            InfoRow("Package Name", context.packageName)
            InfoRow("Available Storage", formatFileSize(freeStorage))
            InfoRow("Total Storage", formatFileSize(totalStorage))
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.VerifiedUser, null, tint = MaterialTheme.colorScheme.tertiary)
                Text(
                    "MR Calculator never accesses restricted hardware identifiers such as IMEI, serial numbers, or advertising IDs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
