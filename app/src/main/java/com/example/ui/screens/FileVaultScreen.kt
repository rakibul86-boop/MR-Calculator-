package com.example.ui.screens

import android.app.Activity
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.db.VaultFileEntity
import com.example.data.prefs.UserPreferences
import com.example.security.BiometricHelper
import com.example.security.VaultCrypto
import com.example.ui.MainViewModel
import com.example.ui.VaultSessionState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillTabs
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FileVaultScreen(
    viewModel: MainViewModel,
    prefs: UserPreferences,
    session: VaultSessionState,
    files: List<VaultFileEntity>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var showRecoveryScreen by remember { mutableStateOf(false) }

    when {
        !prefs.vaultConfigured -> VaultSetupScreen(
            isBusy = session.isBusy,
            errorMessage = session.errorMessage,
            onBack = onBack,
            onSetup = { pwd, isPin, q, a -> viewModel.setupVault(pwd, isPin, q, a) }
        )
        showRecoveryScreen -> VaultRecoveryScreen(
            prefs = prefs,
            onBack = { showRecoveryScreen = false },
            onRecover = { useRec, secret, newPwd, isPin, cb ->
                viewModel.recoverVaultPassword(useRec, secret, newPwd, isPin) { ok, msg ->
                    cb(ok, msg)
                    if (ok) showRecoveryScreen = false
                }
            }
        )
        !session.isUnlocked -> VaultLockScreen(
            prefs = prefs,
            session = session,
            onBack = onBack,
            onUnlock = { pwd -> viewModel.unlockVault(pwd) },
            onBiometricSuccess = { viewModel.unlockWithBiometricSuccess() },
            onForgotPassword = { showRecoveryScreen = true }
        )
        else -> VaultUnlockedContent(
            viewModel = viewModel,
            prefs = prefs,
            session = session,
            files = files,
            onBack = onBack
        )
    }
}

@Composable
private fun VaultSetupScreen(
    isBusy: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSetup: (String, Boolean, String, String) -> Unit
) {
    var modeIdx by remember { mutableIntStateOf(0) } // 0 Password, 1 PIN
    var pwd by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("What city were you born in?") }
    var answer by remember { mutableStateOf("") }
    var acceptedNotice by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Set Up Secure Vault", style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Encryption & Recovery Notice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Files are encrypted locally with AES-256-GCM and a random key protected by PBKDF2-SHA256 & Android Keystore. Neither your password nor files ever leave your device.\n\nIf you lose BOTH your password and recovery code (plus security answer), encrypted files cannot be recovered by anyone.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { acceptedNotice = !acceptedNotice }) {
                Checkbox(checked = acceptedNotice, onCheckedChange = { acceptedNotice = it })
                Text("I understand how recovery works", style = MaterialTheme.typography.labelLarge)
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            GlassPillTabs(listOf("Password", "PIN (4-8 digits)"), modeIdx, { modeIdx = it; pwd = ""; confirm = "" })
            Spacer(Modifier.height(12.dp))
            val kb = if (modeIdx == 1) KeyboardType.NumberPassword else KeyboardType.Password
            OutlinedTextField(
                value = pwd,
                onValueChange = { if (modeIdx == 0 || it.all(Char::isDigit)) pwd = it },
                label = { Text(if (modeIdx == 1) "Enter PIN" else "Create Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = kb),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("vault_setup_password")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = confirm,
                onValueChange = { if (modeIdx == 0 || it.all(Char::isDigit)) confirm = it },
                label = { Text(if (modeIdx == 1) "Confirm PIN" else "Confirm Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = kb),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("vault_setup_confirm")
            )
            Spacer(Modifier.height(12.dp))
            Text("Optional Security Question (extra recovery envelope)", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Security Question") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                label = { Text("Answer (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            (localError ?: errorMessage)?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(14.dp))
            Button(
                enabled = !isBusy,
                onClick = {
                    val minLen = if (modeIdx == 1) 4 else 6
                    when {
                        !acceptedNotice -> localError = "Please acknowledge the recovery notice above."
                        pwd.length < minLen -> localError = "Minimum length is $minLen characters."
                        pwd != confirm -> localError = "Entries do not match."
                        else -> {
                            localError = null
                            onSetup(pwd, modeIdx == 1, if (answer.isNotBlank()) question else "", answer)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_create_vault")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                else Text("Create Encrypted Vault")
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun VaultLockScreen(
    prefs: UserPreferences,
    session: VaultSessionState,
    onBack: () -> Unit,
    onUnlock: (String) -> Unit,
    onBiometricSuccess: () -> Unit,
    onForgotPassword: () -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("File Vault", style = MaterialTheme.typography.titleLarge)
        }

        Spacer(Modifier.height(12.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f))
        ) {
            Icon(
                Icons.Rounded.Lock,
                contentDescription = "Locked",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(40.dp)
            )
        }

        Text("Vault Locked", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "AES-256-GCM encrypted local storage",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = input,
                onValueChange = { if (!prefs.vaultUsePinMode || it.all(Char::isDigit)) input = it },
                label = { Text(if (prefs.vaultUsePinMode) "Vault PIN" else "Vault Password") },
                singleLine = true,
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (prefs.vaultUsePinMode) KeyboardType.NumberPassword else KeyboardType.Password
                ),
                trailingIcon = {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle visibility")
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("vault_unlock_input")
            )

            session.errorMessage?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(14.dp))
            Button(
                enabled = !session.isBusy && input.isNotEmpty(),
                onClick = { onUnlock(input) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_unlock_vault")
            ) {
                if (session.isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                else Text("Unlock Vault")
            }

            if (prefs.biometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val act = context as? Activity
                        if (act != null) {
                            BiometricHelper.authenticate(
                                activity = act,
                                onSuccess = onBiometricSuccess,
                                onError = {}
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Quick Biometric Check")
                }
            }

            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onForgotPassword,
                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)
            ) {
                Text("Forgot Password?")
            }
        }
    }
}

@Composable
private fun VaultRecoveryScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onRecover: (Boolean, String, String, Boolean, (Boolean, String) -> Unit) -> Unit
) {
    val hasSq = prefs.vaultWrappedDekSecurityQ.isNotBlank() && prefs.vaultSecurityQuestion.isNotBlank()
    var tab by remember { mutableIntStateOf(0) } // 0 Recovery Code, 1 Security Q
    var secret by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Password Recovery", style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                "Verified cryptographic recovery: your recovery secret decrypts your vault key (DEK) and re-wraps it under your new password. Your encrypted files stay intact.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            if (hasSq) {
                GlassPillTabs(listOf("Recovery Code", "Security Question"), tab, { tab = it; secret = ""; msg = null })
                Spacer(Modifier.height(12.dp))
            }
            if (tab == 1 && hasSq) {
                Text(prefs.vaultSecurityQuestion, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
            }
            OutlinedTextField(
                value = secret,
                onValueChange = { secret = it },
                label = { Text(if (tab == 0) "24-char Recovery Code" else "Security Answer") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newPwd,
                onValueChange = { newPwd = it },
                label = { Text("New Vault Password / PIN") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text("Confirm New Password / PIN") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            msg?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    if (newPwd.length < 4) {
                        isErr = true; msg = "Enter a valid new password (min 4 chars)"
                    } else if (newPwd != confirm) {
                        isErr = true; msg = "Passwords do not match"
                    } else {
                        onRecover(tab == 0, secret, newPwd, prefs.vaultUsePinMode) { ok, res ->
                            isErr = !ok; msg = res
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Verify & Reset Password")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultUnlockedContent(
    viewModel: MainViewModel,
    prefs: UserPreferences,
    session: VaultSessionState,
    files: List<VaultFileEntity>,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var viewingFile by remember { mutableStateOf<VaultFileEntity?>(null) }
    var renameTarget by remember { mutableStateOf<VaultFileEntity?>(null) }
    var pendingExportFile by remember { mutableStateOf<VaultFileEntity?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris -> if (uris.isNotEmpty()) viewModel.importFilesToVault(uris) }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) viewModel.importFilesToVault(uris) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val target = pendingExportFile
        if (uri != null && target != null) {
            viewModel.exportVaultFile(target, uri) {}
        }
        pendingExportFile = null
    }

    val filtered = remember(files, query, categoryFilter) {
        files.filter { f ->
            (categoryFilter == "ALL" || f.category == categoryFilter) &&
                (query.isBlank() || f.originalName.contains(query, ignoreCase = true))
        }
    }

    val totalBytes = remember(files) { viewModel.vaultRepo.getStorageUsedBytes(files) }

    viewingFile?.let { file ->
        VaultFileViewerDialog(
            file = file,
            viewModel = viewModel,
            onDismiss = {
                viewingFile = null
                scope.launch { viewModel.vaultRepo.wipeAllTempFiles() }
            },
            onExport = {
                pendingExportFile = file
                exportLauncher.launch(file.originalName)
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember { mutableStateOf(target.originalName) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Vault File") },
            text = { OutlinedTextField(newName, { newName = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton({ viewModel.renameVaultFile(target, newName); renameTarget = null }) { Text("Save") }
            },
            dismissButton = { TextButton({ renameTarget = null }) { Text("Cancel") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Secure Vault", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${files.size} files • ${formatFileSize(totalBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row {
                if (selectedIds.isNotEmpty()) {
                    IconButton(onClick = {
                        viewModel.deleteVaultFiles(files.filter { it.id in selectedIds })
                        selectedIds = emptySet()
                    }) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error)
                    }
                }
                IconButton(onClick = { viewModel.lockVault() }, modifier = Modifier.testTag("btn_lock_vault")) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Lock vault", tint = MaterialTheme.colorScheme.tertiary)
                }
            }
        }

        // One-time Recovery Code Banner right after vault creation
        session.generatedRecoveryCode?.let { code ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
            ) {
                Text("Save Your Recovery Code!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Store this code offline in a safe place. It is the only way to recover your vault if you forget your password.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text(code, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ clipboard.setText(AnnotatedString(code)) }, Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    Button({ viewModel.dismissRecoveryCodeBanner() }, Modifier.heightIn(min = 48.dp)) {
                        Text("I Saved It")
                    }
                }
            }
        }

        // Import buttons (Zero-permission Photo Picker + SAF Documents)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                enabled = !session.isBusy
            ) {
                Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hide Media")
            }
            FilledTonalButton(
                onClick = { docPicker.launch(arrayOf("*/*")) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                enabled = !session.isBusy
            ) {
                Icon(Icons.Rounded.AttachFile, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hide Files")
            }
        }

        // Status / Progress feedback
        if (session.isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        session.statusMessage?.let {
            GlassBadge(text = it, color = MaterialTheme.colorScheme.tertiary)
        }
        session.errorMessage?.let {
            GlassBadge(text = it, color = MaterialTheme.colorScheme.error)
        }

        // Search & Filter chips
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search encrypted files...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("ALL", "IMAGE", "VIDEO", "PDF", "DOCUMENT", "AUDIO", "OTHER")) { cat ->
                FilterChip(categoryFilter == cat, { categoryFilter = cat }, { Text(cat) }, Modifier.heightIn(min = 48.dp))
            }
        }

        // Encrypted File List
        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.EnhancedEncryption, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Text("Your vault is empty", style = MaterialTheme.typography.titleMedium)
                    Text("Import photos, videos, PDFs, or docs to encrypt them locally.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { file ->
                    val isSelected = file.id in selectedIds
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (selectedIds.isNotEmpty()) {
                                        selectedIds = if (isSelected) selectedIds - file.id else selectedIds + file.id
                                    } else {
                                        viewingFile = file
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isSelected) selectedIds - file.id else selectedIds + file.id
                                }
                            ),
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else null,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f))
                            ) {
                                Icon(categoryIcon(file.category), null, tint = MaterialTheme.colorScheme.tertiary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.originalName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(file.importedAt))
                                Text("${file.category} • ${formatFileSize(file.sizeBytes)} • $dateStr", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { renameTarget = file }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename")
                            }
                            IconButton(onClick = {
                                pendingExportFile = file
                                exportLauncher.launch(file.originalName)
                            }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export")
                            }
                            IconButton(onClick = { viewModel.deleteVaultFiles(listOf(file)) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultFileViewerDialog(
    file: VaultFileEntity,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onExport: () -> Unit
) {
    var loading by remember { mutableStateOf(true) }
    var imageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var textContent by remember { mutableStateOf<String?>(null) }
    var tempFile by remember { mutableStateOf<File?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(file.id) {
        when (file.category) {
            "IMAGE" -> {
                imageBytes = viewModel.decryptVaultFileBytes(file)
                if (imageBytes == null) err = "Failed to decrypt image"
            }
            "DOCUMENT" -> {
                val bytes = viewModel.decryptVaultFileBytes(file)
                if (bytes != null && bytes.size <= 256_000) textContent = String(bytes, Charsets.UTF_8)
                else if (bytes == null) err = "Failed to decrypt document"
                else textContent = "Document is too large for inline text preview. Tap Export to save & open."
            }
            "VIDEO", "AUDIO", "PDF" -> {
                tempFile = viewModel.decryptVaultFileTemp(file)
                if (tempFile == null) err = "Failed to decrypt file"
            }
            else -> err = "Preview not available for this format. Tap Export to decrypt safely."
        }
        loading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            tempFile?.let { VaultCrypto.secureWipe(it) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(file.originalName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 420.dp), contentAlignment = Alignment.Center) {
                when {
                    loading -> CircularProgressIndicator()
                    err != null -> Text(err!!, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    file.category == "IMAGE" && imageBytes != null -> {
                        val bmp = remember(imageBytes) { BitmapFactory.decodeByteArray(imageBytes!!, 0, imageBytes!!.size) }
                        if (bmp != null) {
                            Image(bmp.asImageBitmap(), file.originalName, Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                        } else Text("Unable to decode image format")
                    }
                    file.category == "DOCUMENT" && textContent != null -> {
                        Text(textContent!!, fontFamily = JetBrainsMono, modifier = Modifier.verticalScroll(rememberScrollState()))
                    }
                    file.category == "VIDEO" && tempFile != null -> {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                                    setVideoPath(tempFile!!.absolutePath)
                                    start()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(260.dp)
                        )
                    }
                    file.category == "AUDIO" && tempFile != null -> {
                        AudioPreviewWidget(tempFile!!)
                    }
                    file.category == "PDF" && tempFile != null -> {
                        PdfPreviewWidget(tempFile!!)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onExport) { Text("Export") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun AudioPreviewWidget(file: File) {
    var playing by remember { mutableStateOf(false) }
    val player = remember(file) {
        MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
            setOnCompletionListener { playing = false }
        }
    }
    DisposableEffect(player) {
        onDispose { runCatching { player.release() } }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Rounded.AudioFile, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Button(onClick = {
            if (playing) { player.pause(); playing = false }
            else { player.start(); playing = true }
        }) {
            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
            Spacer(Modifier.width(6.dp))
            Text(if (playing) "Pause" else "Play Audio")
        }
    }
}

@Composable
private fun PdfPreviewWidget(file: File) {
    var pageIdx by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    val renderer = remember(file) {
        runCatching {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            PdfRenderer(pfd).also { pageCount = it.pageCount }
        }.getOrNull()
    }
    DisposableEffect(renderer) { onDispose { runCatching { renderer?.close() } } }

    if (renderer == null || pageCount == 0) {
        Text("Cannot render PDF preview. Use Export to open externally.")
    } else {
        val bitmap = remember(pageIdx, renderer) {
            renderer.openPage(pageIdx).use { page ->
                val bmp = android.graphics.Bitmap.createBitmap(page.width, page.height, android.graphics.Bitmap.Config.ARGB_8888)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(bitmap.asImageBitmap(), "PDF page ${pageIdx + 1}", Modifier.fillMaxWidth().height(280.dp), contentScale = ContentScale.Fit)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(onClick = { if (pageIdx > 0) pageIdx-- }, enabled = pageIdx > 0) {
                    Icon(Icons.Rounded.ChevronLeft, "Previous page")
                }
                Text("${pageIdx + 1} / $pageCount", style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = { if (pageIdx < pageCount - 1) pageIdx++ }, enabled = pageIdx < pageCount - 1) {
                    Icon(Icons.Rounded.ChevronRight, "Next page")
                }
            }
        }
    }
}

fun categoryIcon(category: String) = when (category) {
    "IMAGE" -> Icons.Rounded.Image
    "VIDEO" -> Icons.Rounded.VideoFile
    "AUDIO" -> Icons.Rounded.AudioFile
    "PDF" -> Icons.Rounded.PictureAsPdf
    "DOCUMENT" -> Icons.Rounded.Description
    else -> Icons.Rounded.InsertDriveFile
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}
