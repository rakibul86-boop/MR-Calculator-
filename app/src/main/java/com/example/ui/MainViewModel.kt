package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppContainer
import com.example.data.currency.RateRefreshStatus
import com.example.data.db.AdminAuditLogEntity
import com.example.data.db.CalculationHistoryEntity
import com.example.data.db.CurrencyRateEntity
import com.example.data.db.VaultFileEntity
import com.example.data.prefs.AngleUnit
import com.example.data.prefs.AppMetadataConfig
import com.example.data.prefs.FeatureFlagsConfig
import com.example.data.prefs.LockTimeout
import com.example.data.prefs.PolicyConfig
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.remote.CloudActivityLogItem
import com.example.data.remote.CloudConfigHistoryItem
import com.example.data.remote.RemoteConfigParser
import com.example.data.remote.RemoteSyncState
import com.example.data.OpenSourceLibrary
import com.example.data.VERIFIED_OPEN_SOURCE_LIBRARIES
import com.example.domain.calc.CalcResult
import com.example.domain.calc.ExpressionEngine
import com.example.security.AdminAuthManager
import com.example.security.VaultCrypto
import com.example.security.VaultImportResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal

data class CalcUiState(
    val expression: String = "",
    val previewResult: String = "",
    val finalResult: String = "",
    val errorMessage: String? = null,
    val justEvaluated: Boolean = false
)

data class VaultSessionState(
    val isUnlocked: Boolean = false,
    val unlockedAtMs: Long = 0L,
    val lastBackgroundedMs: Long = 0L,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
    val generatedRecoveryCode: String? = null
)

data class AdminSessionState(
    val isAuthenticated: Boolean = false,
    val authenticatedAtMs: Long = 0L,
    val actorEmail: String = "",
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer(application)
    private val prefsRepo = container.preferencesRepository
    private val historyRepo = container.historyRepository
    private val currencyRepo = container.currencyRepository
    val vaultRepo = container.vaultFileRepository
    private val auditDao = container.adminAuditLogDao
    private val remoteConfigRepo = container.remoteConfigRepository

    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    // In-memory DEK only while vault is unlocked — zeroed immediately on lock!
    private var activeDek: ByteArray? = null

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    val history: StateFlow<List<CalculationHistoryEntity>> = historyRepo.allHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val vaultFiles: StateFlow<List<VaultFileEntity>> = vaultRepo.allFiles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cachedRates: StateFlow<List<CurrencyRateEntity>> = currencyRepo.cachedRates.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _calcState = MutableStateFlow(CalcUiState())
    val calcState: StateFlow<CalcUiState> = _calcState.asStateFlow()

    private val _sciState = MutableStateFlow(CalcUiState())
    val sciState: StateFlow<CalcUiState> = _sciState.asStateFlow()

    private val _rateStatus = MutableStateFlow<RateRefreshStatus>(RateRefreshStatus.Idle)
    val rateStatus: StateFlow<RateRefreshStatus> = _rateStatus.asStateFlow()

    private val _vaultSession = MutableStateFlow(VaultSessionState())
    val vaultSession: StateFlow<VaultSessionState> = _vaultSession.asStateFlow()

    private val _adminSession = MutableStateFlow(AdminSessionState())
    val adminSession: StateFlow<AdminSessionState> = _adminSession.asStateFlow()

    val adminLogs: StateFlow<List<AdminAuditLogEntity>> = auditDao.getRecentLogs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val remoteSyncState: StateFlow<RemoteSyncState> = remoteConfigRepo.syncState

    val openSourceLibraries: StateFlow<List<OpenSourceLibrary>> = preferences
        .map { p ->
            val cached = RemoteConfigParser.decodeLicensesJson(p.cachedLicensesJson)
            cached.ifEmpty { VERIFIED_OPEN_SOURCE_LIBRARIES }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = VERIFIED_OPEN_SOURCE_LIBRARIES
        )

    private val _cloudLogs = MutableStateFlow<List<CloudActivityLogItem>>(emptyList())
    val cloudLogs: StateFlow<List<CloudActivityLogItem>> = _cloudLogs.asStateFlow()

    private val _cloudHistory = MutableStateFlow<List<CloudConfigHistoryItem>>(emptyList())
    val cloudHistory: StateFlow<List<CloudConfigHistoryItem>> = _cloudHistory.asStateFlow()

    private val _cloudAdminStatus = MutableStateFlow<String?>(null)
    val cloudAdminStatus: StateFlow<String?> = _cloudAdminStatus.asStateFlow()

    private val _appUnlocked = MutableStateFlow(true)
    val appUnlocked: StateFlow<Boolean> = _appUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            val initial = prefsRepo.preferences.first()
            if (initial.appLockEnabled && initial.vaultConfigured) {
                _appUnlocked.value = false
            }
            remoteConfigRepo.hydrateCacheState()
            remoteConfigRepo.startNetworkMonitoring {
                viewModelScope.launch { remoteConfigRepo.syncFromCloud() }
            }
            remoteConfigRepo.syncFromCloud()
        }
    }

    fun syncRemoteConfigNow() {
        viewModelScope.launch {
            remoteConfigRepo.syncFromCloud()
        }
    }

    fun dismissAnnouncement(key: String) {
        viewModelScope.launch {
            prefsRepo.dismissAnnouncement(key)
        }
    }

    fun refreshCloudAdminData() {
        viewModelScope.launch {
            val logsRes = remoteConfigRepo.fetchCloudActivityLogs()
            logsRes.onSuccess { _cloudLogs.value = it }
                .onFailure { _cloudAdminStatus.value = "Cloud logs: ${it.localizedMessage ?: "Permission denied or offline"}" }
            val histRes = remoteConfigRepo.fetchCloudConfigHistory()
            histRes.onSuccess { _cloudHistory.value = it }
        }
    }

    fun publishToCloudAsAdmin(
        meta: AppMetadataConfig,
        policy: PolicyConfig,
        flags: FeatureFlagsConfig,
        summary: String
    ) {
        viewModelScope.launch {
            _cloudAdminStatus.value = "Publishing to cloud..."
            val res = remoteConfigRepo.publishConfigAsAdmin(meta, policy, flags, summary)
            res.onSuccess { ver ->
                _cloudAdminStatus.value = "Published remote configuration v$ver."
                refreshCloudAdminData()
            }.onFailure { err ->
                _cloudAdminStatus.value = "Publish failed: ${err.localizedMessage ?: "Verify admin access"}"
            }
        }
    }

    fun clearCloudAdminStatus() {
        _cloudAdminStatus.value = null
    }

    fun isCurrentUserSignedInToCloud(): Boolean = Firebase.auth.currentUser != null

    fun playKeySoundIfEnabled() {
        if (preferences.value.soundEnabled) {
            audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
        }
    }

    // ---- Basic & Scientific Calculator Logic ----

    fun onKeyInput(token: String, isScientific: Boolean = false) {
        playKeySoundIfEnabled()
        val stateFlow = if (isScientific) _sciState else _calcState
        stateFlow.update { st ->
            val startOver = st.justEvaluated && token.firstOrNull()?.let { it.isDigit() || it == '.' } == true
            val base = when {
                startOver -> ""
                st.justEvaluated && st.finalResult.isNotEmpty() && token in listOf("+", "−", "×", "÷", "^", "%") -> {
                    st.finalResult.replace(",", "")
                }
                else -> st.expression
            }
            val nextExpr = base + token
            computeLivePreview(nextExpr, st.copy(expression = nextExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onExpressionEdited(newExpr: String, isScientific: Boolean = false) {
        val stateFlow = if (isScientific) _sciState else _calcState
        stateFlow.update { st ->
            computeLivePreview(newExpr, st.copy(expression = newExpr, justEvaluated = false, errorMessage = null))
        }
    }

    fun onToggleSign(isScientific: Boolean = false) {
        playKeySoundIfEnabled()
        val stateFlow = if (isScientific) _sciState else _calcState
        stateFlow.update { st ->
            val expr = st.expression.trim()
            val updated = when {
                expr.isEmpty() -> "-"
                expr.startsWith("(-") && expr.endsWith(")") -> expr.substring(2, expr.length - 1)
                expr.startsWith("-") -> expr.substring(1)
                else -> "(-$expr)"
            }
            computeLivePreview(updated, st.copy(expression = updated, justEvaluated = false, errorMessage = null))
        }
    }

    fun onSmartParenthesis(isScientific: Boolean = false) {
        playKeySoundIfEnabled()
        val stateFlow = if (isScientific) _sciState else _calcState
        stateFlow.update { st ->
            val expr = st.expression
            val openCount = expr.count { it == '(' }
            val closeCount = expr.count { it == ')' }
            val last = expr.lastOrNull()
            val append = if (openCount > closeCount && last != null && (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!' || last == '%')) {
                ")"
            } else {
                "("
            }
            val next = expr + append
            computeLivePreview(next, st.copy(expression = next, justEvaluated = false, errorMessage = null))
        }
    }

    fun onClearAll(isScientific: Boolean = false) {
        playKeySoundIfEnabled()
        val stateFlow = if (isScientific) _sciState else _calcState
        stateFlow.value = CalcUiState()
    }

    fun onBackspace(isScientific: Boolean = false) {
        playKeySoundIfEnabled()
        val stateFlow = if (isScientific) _sciState else _calcState
        stateFlow.update { st ->
            if (st.expression.isEmpty()) return@update st
            val next = st.expression.dropLast(1)
            computeLivePreview(next, st.copy(expression = next, justEvaluated = false, errorMessage = null))
        }
    }

    fun onEvaluate(isScientific: Boolean = false) {
        playKeySoundIfEnabled()
        val stateFlow = if (isScientific) _sciState else _calcState
        val expr = stateFlow.value.expression
        if (expr.isBlank()) return
        val prefs = preferences.value
        val result = ExpressionEngine.evaluate(
            rawExpression = expr,
            angleUnit = prefs.angleUnit,
            precision = prefs.decimalPrecision,
            useThousandsSeparator = prefs.thousandsSeparator
        )
        when (result) {
            is CalcResult.Success -> {
                stateFlow.value = CalcUiState(
                    expression = expr,
                    previewResult = "",
                    finalResult = result.formatted,
                    errorMessage = null,
                    justEvaluated = true
                )
                viewModelScope.launch {
                    historyRepo.save(
                        expression = expr,
                        result = result.formatted,
                        mode = if (isScientific) "SCIENTIFIC" else "BASIC"
                    )
                }
            }
            is CalcResult.Error -> {
                stateFlow.update { it.copy(errorMessage = result.message, justEvaluated = false) }
            }
        }
    }

    fun reuseHistoryEntry(entry: CalculationHistoryEntity) {
        _calcState.value = computeLivePreview(
            entry.expression,
            CalcUiState(expression = entry.expression, finalResult = entry.result, justEvaluated = false)
        )
    }

    private fun computeLivePreview(expr: String, base: CalcUiState): CalcUiState {
        if (expr.isBlank()) return base.copy(previewResult = "", finalResult = "")
        val prefs = preferences.value
        return when (val r = ExpressionEngine.evaluate(
            rawExpression = expr,
            angleUnit = prefs.angleUnit,
            precision = prefs.decimalPrecision,
            useThousandsSeparator = prefs.thousandsSeparator
        )) {
            is CalcResult.Success -> base.copy(previewResult = r.formatted, errorMessage = null)
            is CalcResult.Error -> base.copy(previewResult = "")
        }
    }

    // ---- Memory Functions ----

    fun memoryClear() {
        viewModelScope.launch { prefsRepo.setMemoryValue("0") }
    }

    fun memoryRecall(isScientific: Boolean = false) {
        val mem = preferences.value.memoryValue
        if (mem.isNotBlank()) onKeyInput(mem, isScientific)
    }

    fun memoryAdd(isScientific: Boolean = false) {
        val current = currentNumericValue(isScientific) ?: return
        val mem = preferences.value.memoryValue.toBigDecimalOrNull() ?: BigDecimal.ZERO
        viewModelScope.launch {
            prefsRepo.setMemoryValue(ExpressionEngine.formatPlainExact(mem.add(current)))
        }
    }

    fun memorySubtract(isScientific: Boolean = false) {
        val current = currentNumericValue(isScientific) ?: return
        val mem = preferences.value.memoryValue.toBigDecimalOrNull() ?: BigDecimal.ZERO
        viewModelScope.launch {
            prefsRepo.setMemoryValue(ExpressionEngine.formatPlainExact(mem.subtract(current)))
        }
    }

    private fun currentNumericValue(isScientific: Boolean): BigDecimal? {
        val st = if (isScientific) _sciState.value else _calcState.value
        val candidate = st.finalResult.ifBlank { st.previewResult }.ifBlank { st.expression }
        val prefs = preferences.value
        return when (val r = ExpressionEngine.evaluate(candidate, prefs.angleUnit, prefs.decimalPrecision, false)) {
            is CalcResult.Success -> r.value
            is CalcResult.Error -> null
        }
    }

    // ---- History ----

    fun toggleFavorite(entry: CalculationHistoryEntity) {
        viewModelScope.launch { historyRepo.setFavorite(entry.id, !entry.isFavorite) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { historyRepo.deleteById(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { historyRepo.clearAll() }
    }

    // ---- Currency ----

    fun refreshCurrencyRates() {
        viewModelScope.launch {
            _rateStatus.value = RateRefreshStatus.Loading
            _rateStatus.value = currencyRepo.refreshLiveRates()
        }
    }

    // ---- Settings ----

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setLiquidGlass(enabled: Boolean) = viewModelScope.launch { prefsRepo.setLiquidGlass(enabled) }
    fun setVibration(enabled: Boolean) = viewModelScope.launch { prefsRepo.setVibration(enabled) }
    fun setSound(enabled: Boolean) = viewModelScope.launch { prefsRepo.setSound(enabled) }
    fun setDecimalPrecision(p: Int) = viewModelScope.launch { prefsRepo.setDecimalPrecision(p) }
    fun setThousandsSeparator(enabled: Boolean) = viewModelScope.launch { prefsRepo.setThousandsSeparator(enabled) }
    fun setAngleUnit(unit: AngleUnit) = viewModelScope.launch { prefsRepo.setAngleUnit(unit) }
    fun setAppLock(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAppLock(enabled)
        if (!enabled) _appUnlocked.value = true
    }
    fun setBiometric(enabled: Boolean) = viewModelScope.launch { prefsRepo.setBiometric(enabled) }
    fun setLockTimeout(timeout: LockTimeout) = viewModelScope.launch { prefsRepo.setLockTimeout(timeout) }
    fun setLanguage(code: String) = viewModelScope.launch { prefsRepo.setLanguage(code) }
    fun setVaultAutoDelete(enabled: Boolean) = viewModelScope.launch { prefsRepo.setVaultAutoDelete(enabled) }

    // ---- App Lifecycle & Auto-Lock ----

    fun onAppBackgrounded() {
        if (_vaultSession.value.isUnlocked) {
            _vaultSession.update { it.copy(lastBackgroundedMs = System.currentTimeMillis()) }
            if (preferences.value.lockTimeout == LockTimeout.IMMEDIATE) {
                lockVault()
            }
        }
        if (preferences.value.appLockEnabled && preferences.value.vaultConfigured &&
            preferences.value.lockTimeout == LockTimeout.IMMEDIATE
        ) {
            _appUnlocked.value = false
        }
    }

    fun onAppResumed() {
        val lastBg = _vaultSession.value.lastBackgroundedMs
        val timeoutMs = preferences.value.lockTimeout.seconds * 1000L
        if (lastBg > 0L && (System.currentTimeMillis() - lastBg) >= timeoutMs) {
            if (_vaultSession.value.isUnlocked) lockVault()
            if (preferences.value.appLockEnabled && preferences.value.vaultConfigured) {
                _appUnlocked.value = false
            }
        }
    }

    // ---- Secure Vault Authentication, Recovery & Encryption ----

    fun setupVault(
        password: String,
        usePinMode: Boolean,
        securityQuestion: String,
        securityAnswer: String
    ) {
        viewModelScope.launch {
            _vaultSession.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            try {
                val (recoveryCode, sealedPwd, sealedRec, sealedSq) = withContext(Dispatchers.Default) {
                    val dek = VaultCrypto.generateDek()
                    val recCode = VaultCrypto.generateRecoveryCode()
                    val normRec = VaultCrypto.normalizeRecoveryInput(recCode)
                    val wrappedPwd = VaultCrypto.wrapDekWithSecret(dek, password)
                    val wrappedRec = VaultCrypto.wrapDekWithSecret(dek, normRec)
                    val wrappedSq = if (securityQuestion.isNotBlank() && securityAnswer.isNotBlank()) {
                        VaultCrypto.wrapDekWithSecret(dek, VaultCrypto.normalizeSecurityAnswer(securityAnswer))
                    } else ""
                    activeDek?.fill(0)
                    activeDek = dek
                    listOf(
                        recCode,
                        VaultCrypto.sealWithKeystoreIfAvailable(wrappedPwd),
                        VaultCrypto.sealWithKeystoreIfAvailable(wrappedRec),
                        if (wrappedSq.isNotEmpty()) VaultCrypto.sealWithKeystoreIfAvailable(wrappedSq) else ""
                    )
                }
                prefsRepo.saveVaultSetup(
                    usePinMode = usePinMode,
                    wrappedDekPassword = sealedPwd,
                    wrappedDekRecovery = sealedRec,
                    wrappedDekSecurityQ = sealedSq,
                    securityQuestion = securityQuestion.trim()
                )
                _vaultSession.value = VaultSessionState(
                    isUnlocked = true,
                    unlockedAtMs = System.currentTimeMillis(),
                    generatedRecoveryCode = recoveryCode,
                    statusMessage = "Vault created with AES-256-GCM encryption"
                )
                _appUnlocked.value = true
            } catch (e: Exception) {
                _vaultSession.update { it.copy(isBusy = false, errorMessage = e.message ?: "Setup failed") }
            }
        }
    }

    fun dismissRecoveryCodeBanner() {
        _vaultSession.update { it.copy(generatedRecoveryCode = null) }
    }

    fun unlockVault(password: String, isForAppLock: Boolean = false) {
        val prefs = preferences.value
        val now = System.currentTimeMillis()
        if (prefs.vaultLockoutUntilMs > now) {
            val secsLeft = ((prefs.vaultLockoutUntilMs - now) / 1000L).coerceAtLeast(1)
            _vaultSession.update { it.copy(errorMessage = "Too many attempts. Try again in ${secsLeft}s.") }
            return
        }

        viewModelScope.launch {
            _vaultSession.update { it.copy(isBusy = true, errorMessage = null) }
            val dek = withContext(Dispatchers.Default) {
                val rawEnv = VaultCrypto.unsealWithKeystoreIfNeeded(prefs.vaultWrappedDekPassword)
                VaultCrypto.unwrapDekWithSecret(rawEnv, password)
            }
            if (dek != null) {
                activeDek?.fill(0)
                activeDek = dek
                prefsRepo.updateFailedAttempts(0, 0L)
                _appUnlocked.value = true
                _vaultSession.value = VaultSessionState(
                    isUnlocked = !isForAppLock || _vaultSession.value.isUnlocked,
                    unlockedAtMs = System.currentTimeMillis()
                )
            } else {
                val newAttempts = prefs.vaultFailedAttempts + 1
                val lockoutMs = if (newAttempts >= 5) {
                    val penaltySec = (30L * (1L shl (newAttempts - 5).coerceAtMost(4)))
                    System.currentTimeMillis() + penaltySec * 1000L
                } else 0L
                prefsRepo.updateFailedAttempts(newAttempts, lockoutMs)
                val msg = if (lockoutMs > 0L) {
                    "Too many failed attempts. Locked for ${(lockoutMs - System.currentTimeMillis()) / 1000}s."
                } else {
                    "Incorrect password (${5 - newAttempts} attempts before cooldown)"
                }
                _vaultSession.update { it.copy(isBusy = false, errorMessage = msg) }
            }
        }
    }

    fun unlockWithBiometricSuccess() {
        // Biometric confirmation unlocks the app lock UI when vault DEK password isn't required for UI gate;
        // for full decryption security, users still use their password/PIN on cold start if DEK is absent.
        _appUnlocked.value = true
        if (activeDek != null) {
            _vaultSession.update { it.copy(isUnlocked = true, errorMessage = null) }
        }
    }

    fun lockVault() {
        activeDek?.fill(0)
        activeDek = null
        viewModelScope.launch { vaultRepo.wipeAllTempFiles() }
        _vaultSession.value = VaultSessionState(isUnlocked = false)
    }

    fun changeVaultPassword(currentPassword: String, newPassword: String, usePinMode: Boolean, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val prefs = preferences.value
            val result = withContext(Dispatchers.Default) {
                val rawEnv = VaultCrypto.unsealWithKeystoreIfNeeded(prefs.vaultWrappedDekPassword)
                val dek = VaultCrypto.unwrapDekWithSecret(rawEnv, currentPassword) ?: return@withContext null
                val newWrapped = VaultCrypto.wrapDekWithSecret(dek, newPassword)
                val sealed = VaultCrypto.sealWithKeystoreIfAvailable(newWrapped)
                dek to sealed
            }
            if (result == null) {
                onDone(false, "Current password is incorrect")
            } else {
                activeDek?.fill(0)
                activeDek = result.first
                prefsRepo.updatePasswordEnvelope(result.second, usePinMode)
                onDone(true, "Password updated. All encrypted files remain intact.")
            }
        }
    }

    /**
     * Genuine cryptographic recovery: verifies the Recovery Code or Security Answer,
     * unwraps the real DEK, and re-wraps it under [newPassword].
     */
    fun recoverVaultPassword(
        useRecoveryCode: Boolean,
        secretInput: String,
        newPassword: String,
        usePinMode: Boolean,
        onDone: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = preferences.value
            val result = withContext(Dispatchers.Default) {
                val envelopeRaw = if (useRecoveryCode) {
                    VaultCrypto.unsealWithKeystoreIfNeeded(prefs.vaultWrappedDekRecovery)
                } else {
                    VaultCrypto.unsealWithKeystoreIfNeeded(prefs.vaultWrappedDekSecurityQ)
                }
                val normalized = if (useRecoveryCode) {
                    VaultCrypto.normalizeRecoveryInput(secretInput)
                } else {
                    VaultCrypto.normalizeSecurityAnswer(secretInput)
                }
                val dek = VaultCrypto.unwrapDekWithSecret(envelopeRaw, normalized) ?: return@withContext null
                val newWrapped = VaultCrypto.wrapDekWithSecret(dek, newPassword)
                val sealed = VaultCrypto.sealWithKeystoreIfAvailable(newWrapped)
                dek to sealed
            }
            if (result == null) {
                onDone(
                    false,
                    if (useRecoveryCode) "Invalid recovery code" else "Incorrect security answer"
                )
            } else {
                activeDek?.fill(0)
                activeDek = result.first
                prefsRepo.updatePasswordEnvelope(result.second, usePinMode)
                _appUnlocked.value = true
                _vaultSession.value = VaultSessionState(
                    isUnlocked = true,
                    unlockedAtMs = System.currentTimeMillis(),
                    statusMessage = "Password reset verified. All files preserved."
                )
                onDone(true, "Password reset successfully!")
            }
        }
    }

    fun importFilesToVault(uris: List<Uri>) {
        val dek = activeDek ?: run {
            _vaultSession.update { it.copy(errorMessage = "Vault is locked") }
            return
        }
        val autoDelete = preferences.value.vaultAutoDeleteAfterImport
        viewModelScope.launch {
            _vaultSession.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            var successCount = 0
            var failCount = 0
            var deletedCount = 0
            uris.forEach { uri ->
                when (val r = vaultRepo.importFile(uri, dek, autoDelete)) {
                    is VaultImportResult.Success -> {
                        successCount++
                        if (r.originalDeleted) deletedCount++
                    }
                    is VaultImportResult.Failure -> failCount++
                }
            }
            val msg = buildString {
                append("Encrypted & verified $successCount file(s)")
                if (deletedCount > 0) append(", removed $deletedCount original(s)")
                if (failCount > 0) append(" ($failCount failed)")
            }
            _vaultSession.update { it.copy(isBusy = false, statusMessage = msg) }
        }
    }

    suspend fun decryptVaultFileBytes(file: VaultFileEntity): ByteArray? {
        val dek = activeDek ?: return null
        return vaultRepo.decryptToBytes(file, dek)
    }

    suspend fun decryptVaultFileTemp(file: VaultFileEntity): File? {
        val dek = activeDek ?: return null
        return vaultRepo.decryptToTempFile(file, dek)
    }

    fun exportVaultFile(file: VaultFileEntity, destUri: Uri, onDone: (Boolean) -> Unit) {
        val dek = activeDek ?: run { onDone(false); return }
        viewModelScope.launch {
            val ok = vaultRepo.exportFileToUri(file, dek, destUri)
            _vaultSession.update {
                it.copy(
                    statusMessage = if (ok) "Exported ${file.originalName}" else null,
                    errorMessage = if (!ok) "Failed to export file" else null
                )
            }
            onDone(ok)
        }
    }

    fun renameVaultFile(file: VaultFileEntity, newName: String) {
        viewModelScope.launch { vaultRepo.renameFile(file, newName) }
    }

    fun deleteVaultFiles(files: List<VaultFileEntity>) {
        viewModelScope.launch {
            vaultRepo.deleteFiles(files)
            _vaultSession.update { it.copy(statusMessage = "Securely wiped ${files.size} file(s)") }
        }
    }

    fun clearVaultMessages() {
        _vaultSession.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    // ---- V2 Privacy Policy & Local Admin Management ----

    fun acceptPrivacyPolicy() {
        viewModelScope.launch {
            prefsRepo.acceptPrivacyPolicy(preferences.value.policy.policyVersion)
        }
    }

    fun claimLocalAdmin(email: String, password: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _adminSession.update { it.copy(errorMessage = "Enter a valid administrator email address.") }
            return
        }
        if (password.length < 8) {
            _adminSession.update { it.copy(errorMessage = "Password must be at least 8 characters.") }
            return
        }
        viewModelScope.launch {
            _adminSession.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val hash = withContext(Dispatchers.Default) { AdminAuthManager.hashPassword(password) }
            prefsRepo.saveAdminSetup(cleanEmail, hash)
            logAdminEvent("ADMIN_SETUP", "Local administrator account claimed", cleanEmail)
            _adminSession.value = AdminSessionState(
                isAuthenticated = true,
                authenticatedAtMs = System.currentTimeMillis(),
                actorEmail = cleanEmail,
                statusMessage = "Local admin account created and signed in."
            )
        }
    }

    fun loginAdmin(email: String, password: String) {
        val prefs = preferences.value
        val now = System.currentTimeMillis()
        if (prefs.adminLockoutUntilMs > now) {
            val secs = ((prefs.adminLockoutUntilMs - now) / 1000L).coerceAtLeast(1)
            _adminSession.update { it.copy(errorMessage = "Rate limit active. Try again in ${secs}s.") }
            return
        }
        viewModelScope.launch {
            _adminSession.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val emailMatch = email.trim().equals(prefs.adminEmail, ignoreCase = true)
            val ok = withContext(Dispatchers.Default) {
                emailMatch && AdminAuthManager.verifyPassword(password, prefs.adminPasswordHash)
            }
            if (ok) {
                prefsRepo.updateAdminFailedAttempts(0, 0L)
                logAdminEvent("LOGIN_SUCCESS", "Admin session started", prefs.adminEmail)
                _adminSession.value = AdminSessionState(
                    isAuthenticated = true,
                    authenticatedAtMs = System.currentTimeMillis(),
                    actorEmail = prefs.adminEmail,
                    statusMessage = "Authenticated."
                )
            } else {
                val failed = prefs.adminFailedAttempts + 1
                val lockSecs = AdminAuthManager.computeLockoutSeconds(failed)
                val lockUntil = if (lockSecs > 0L) System.currentTimeMillis() + lockSecs * 1000L else 0L
                prefsRepo.updateAdminFailedAttempts(failed, lockUntil)
                logAdminEvent("LOGIN_FAILED", "Failed attempt #$failed", email.trim().ifBlank { "unknown" })
                val msg = if (lockSecs > 0L) {
                    "Too many failed attempts. Locked for ${lockSecs}s."
                } else {
                    "Invalid credentials (${AdminAuthManager.MAX_FREE_ATTEMPTS - failed} attempts before cooldown)."
                }
                _adminSession.update { it.copy(isBusy = false, errorMessage = msg) }
            }
        }
    }

    fun logoutAdmin() {
        val actor = _adminSession.value.actorEmail.ifBlank { preferences.value.adminEmail }
        viewModelScope.launch { logAdminEvent("LOGOUT", "Admin session ended", actor) }
        _adminSession.value = AdminSessionState()
    }

    fun checkAdminSessionExpiry() {
        val st = _adminSession.value
        if (st.isAuthenticated && (System.currentTimeMillis() - st.authenticatedAtMs) > AdminAuthManager.SESSION_TIMEOUT_MS) {
            _adminSession.value = AdminSessionState(statusMessage = "Admin session expired for security.")
        }
    }

    fun changeAdminPassword(currentPassword: String, newPassword: String, onDone: (Boolean, String) -> Unit) {
        if (!_adminSession.value.isAuthenticated) {
            onDone(false, "Admin authentication required")
            return
        }
        if (newPassword.length < 8) {
            onDone(false, "New password must be at least 8 characters")
            return
        }
        viewModelScope.launch {
            val prefs = preferences.value
            val newHash = withContext(Dispatchers.Default) {
                if (!AdminAuthManager.verifyPassword(currentPassword, prefs.adminPasswordHash)) null
                else AdminAuthManager.hashPassword(newPassword)
            }
            if (newHash == null) {
                onDone(false, "Current admin password is incorrect")
            } else {
                prefsRepo.updateAdminPasswordHash(newHash)
                logAdminEvent("PASSWORD_CHANGED", "Admin password rotated", prefs.adminEmail)
                onDone(true, "Admin password updated.")
            }
        }
    }

    fun updateAppMetadata(meta: AppMetadataConfig) {
        if (!_adminSession.value.isAuthenticated) return
        viewModelScope.launch {
            prefsRepo.saveAppMeta(meta)
            logAdminEvent("APP_INFO_UPDATED", "Updated app info / release metadata", _adminSession.value.actorEmail)
            _adminSession.update { it.copy(statusMessage = "Saved App Information.") }
        }
    }

    fun updateFeatureFlags(flags: FeatureFlagsConfig) {
        if (!_adminSession.value.isAuthenticated) return
        viewModelScope.launch {
            prefsRepo.saveFeatureFlags(flags)
            logAdminEvent("FEATURES_UPDATED", "Updated configurable feature flags", _adminSession.value.actorEmail)
            _adminSession.update { it.copy(statusMessage = "Feature availability updated.") }
        }
    }

    fun publishPolicy(policy: PolicyConfig) {
        if (!_adminSession.value.isAuthenticated) return
        viewModelScope.launch {
            prefsRepo.savePolicyConfig(policy)
            logAdminEvent("POLICY_PUBLISHED", "Published Privacy Policy v${policy.policyVersion}", _adminSession.value.actorEmail)
            _adminSession.update { it.copy(statusMessage = "Published Privacy Policy v${policy.policyVersion}.") }
        }
    }

    private suspend fun logAdminEvent(action: String, detail: String, actor: String) {
        auditDao.insert(AdminAuditLogEntity(action = action, detail = detail, actor = actor))
    }

    override fun onCleared() {
        super.onCleared()
        remoteConfigRepo.stopNetworkMonitoring()
        activeDek?.fill(0)
        activeDek = null
    }
}
