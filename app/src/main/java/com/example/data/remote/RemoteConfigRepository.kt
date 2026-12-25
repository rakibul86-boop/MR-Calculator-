package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.R
import com.example.data.OpenSourceLibrary
import com.example.data.prefs.AppMetadataConfig
import com.example.data.prefs.FeatureFlagsConfig
import com.example.data.prefs.PolicyConfig
import com.example.data.prefs.PreferencesRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await

class RemoteConfigRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val prefsRepo: PreferencesRepository
) {
    constructor(context: Context, prefsRepo: PreferencesRepository) : this(
        context.applicationContext,
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        prefsRepo
    )

    private val auth get() = Firebase.auth
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _syncState = MutableStateFlow(RemoteSyncState(isOnline = _isOnline.value))
    val syncState: StateFlow<RemoteSyncState> = _syncState.asStateFlow()

    private var onReconnectCallback: (() -> Unit)? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    fun startNetworkMonitoring(onReconnected: () -> Unit) {
        onReconnectCallback = onReconnected
        if (networkCallback != null) return
        val cm = connectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val wasOffline = !_isOnline.value
                _isOnline.value = true
                _syncState.update { it.copy(isOnline = true) }
                if (wasOffline) onReconnectCallback?.invoke()
            }

            override fun onLost(network: Network) {
                val onlineNow = checkCurrentlyOnline()
                _isOnline.value = onlineNow
                _syncState.update {
                    it.copy(
                        isOnline = onlineNow,
                        statusLabel = if (onlineNow) it.statusLabel else "Offline (Cached)"
                    )
                }
            }
        }
        networkCallback = callback
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, callback)
        }
    }

    fun stopNetworkMonitoring() {
        val cb = networkCallback ?: return
        runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        networkCallback = null
        onReconnectCallback = null
    }

    fun checkCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun hydrateCacheState() {
        val prefs = prefsRepo.preferences.first()
        val hasCache = prefs.remoteLastSyncMs > 0L
        _syncState.update {
            it.copy(
                hasCachedRemoteConfig = hasCache,
                configVersion = prefs.remoteConfigVersion,
                lastSyncTimestampMs = prefs.remoteLastSyncMs,
                isOnline = checkCurrentlyOnline(),
                statusLabel = when {
                    !checkCurrentlyOnline() && hasCache -> "Offline (Cached)"
                    !checkCurrentlyOnline() -> "Offline (Defaults)"
                    hasCache -> "Synced (v${prefs.remoteConfigVersion})"
                    else -> "Ready to sync"
                }
            )
        }
    }

    /**
     * Fetches published public metadata from /app_config/current and /open_source_licenses.
     * Preserves cached values unconditionally if offline or on any network/rule error.
     */
    suspend fun syncFromCloud(): Result<RemoteSyncState> {
        val onlineNow = checkCurrentlyOnline()
        _isOnline.value = onlineNow
        val prefs = prefsRepo.preferences.first()

        if (!onlineNow) {
            val state = RemoteSyncState(
                isOnline = false,
                isSyncing = false,
                hasCachedRemoteConfig = prefs.remoteLastSyncMs > 0L,
                configVersion = prefs.remoteConfigVersion,
                lastSyncTimestampMs = prefs.remoteLastSyncMs,
                statusLabel = if (prefs.remoteLastSyncMs > 0L) "Offline (Cached)" else "Offline (Defaults)",
                lastError = null
            )
            _syncState.value = state
            return Result.success(state)
        }

        _syncState.update { it.copy(isOnline = true, isSyncing = true, lastError = null, statusLabel = "Syncing...") }

        return try {
            val docPath = "app_config/current"
            val snap = db.collection("app_config").document("current").get().await()
            val nowMs = System.currentTimeMillis()

            var appliedVersion = prefs.remoteConfigVersion
            if (snap.exists()) {
                val rawData = snap.data ?: emptyMap()
                val (payload, meta, polAndFlags) = RemoteConfigParser.parseFromMap(
                    data = rawData,
                    fallbackMeta = prefs.appMeta,
                    fallbackPolicy = prefs.policy,
                    fallbackFlags = prefs.features
                )
                appliedVersion = payload.configVersion
                prefsRepo.applyRemoteConfig(
                    meta = meta,
                    policy = polAndFlags.first,
                    flags = polAndFlags.second,
                    configVersion = appliedVersion,
                    syncedAtMs = nowMs
                )
            } else {
                // Document not published yet by admin — keep defaults/cache intact, record check time only if never synced
                if (prefs.remoteLastSyncMs == 0L) {
                    prefsRepo.updateRemoteSyncMeta(0, 0L)
                }
            }

            // Sync public open-source licenses list (non-fatal if empty)
            runCatching {
                val licSnap = db.collection("open_source_licenses")
                    .orderBy("sortOrder", Query.Direction.ASCENDING)
                    .get()
                    .await()
                if (!licSnap.isEmpty) {
                    val libs = licSnap.documents.mapNotNull { doc ->
                        val name = doc.getString("name")?.trim().orEmpty()
                        if (name.isEmpty()) return@mapNotNull null
                        OpenSourceLibrary(
                            name = name,
                            version = doc.getString("version").orEmpty(),
                            organization = doc.getString("organization").orEmpty(),
                            licenseType = doc.getString("licenseType").orEmpty(),
                            copyrightNotice = doc.getString("copyrightNotice").orEmpty(),
                            licenseText = doc.getString("licenseText").orEmpty()
                        )
                    }
                    if (libs.isNotEmpty()) {
                        prefsRepo.saveCachedLicensesJson(RemoteConfigParser.encodeLicensesJson(libs))
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "open_source_licenses")
            }

            val updatedPrefs = prefsRepo.preferences.first()
            val finalState = RemoteSyncState(
                isOnline = true,
                isSyncing = false,
                hasCachedRemoteConfig = updatedPrefs.remoteLastSyncMs > 0L,
                configVersion = appliedVersion,
                lastSyncTimestampMs = updatedPrefs.remoteLastSyncMs,
                statusLabel = if (snap.exists()) "Synced (v$appliedVersion)" else "Online (Local Defaults)",
                lastError = null
            )
            _syncState.value = finalState
            Result.success(finalState)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "app_config/current")
            val cached = prefsRepo.preferences.first()
            val fallbackState = RemoteSyncState(
                isOnline = checkCurrentlyOnline(),
                isSyncing = false,
                hasCachedRemoteConfig = cached.remoteLastSyncMs > 0L,
                configVersion = cached.remoteConfigVersion,
                lastSyncTimestampMs = cached.remoteLastSyncMs,
                statusLabel = if (cached.remoteLastSyncMs > 0L) "Offline (Cached)" else "Sync unavailable",
                lastError = e.localizedMessage ?: "Unable to reach remote config server"
            )
            _syncState.value = fallbackState
            Result.failure(e)
        }
    }

    /**
     * Publishes a new versioned configuration from an authenticated Android Admin Google session.
     * Rules enforce verified admin email or registered /admins/{uid} entry server-side.
     */
    suspend fun publishConfigAsAdmin(
        meta: AppMetadataConfig,
        policy: PolicyConfig,
        flags: FeatureFlagsConfig,
        changeSummary: String
    ): Result<Int> {
        val docPath = "app_config/current"
        return try {
            val user = auth.currentUser ?: error("Sign in with Google Admin account first.")
            val email = user.email ?: error("Signed-in account has no email.")
            val docRef = db.collection("app_config").document("current")
            val existingSnap = docRef.get().await()
            val existingVersion = if (existingSnap.exists()) {
                (existingSnap.getLong("configVersion") ?: 0L).toInt()
            } else 0
            val nextVersion = existingVersion + 1

            val safeWebsite = RemoteConfigParser.sanitizeHttpsUrl(meta.officialWebsite)
            val payload = mutableMapOf<String, Any>(
                "configVersion" to nextVersion,
                "displayAppName" to meta.displayAppName.trim().take(60).ifBlank { "MR Calculator" },
                "appDescription" to meta.appDescription.trim().take(1000),
                "developerName" to meta.developerName.trim().take(120).ifBlank { "MR Calculator Team" },
                "developerInfo" to meta.developerInfo.trim().take(500),
                "contactEmail" to meta.contactEmail.trim().take(160),
                "websiteUrl" to safeWebsite,
                "aboutContent" to meta.aboutContent.trim().take(2000),
                "supportInfo" to meta.supportInfo.trim().take(500),
                "copyrightText" to meta.copyrightText.trim().take(200),
                "brandingTagline" to meta.brandingTagline.trim().take(120),
                "latestVersionName" to meta.latestVersionName.trim().take(40).ifBlank { "2.0" },
                "latestVersionCode" to meta.latestVersionCode.coerceAtLeast(1),
                "minSupportedVersion" to meta.minSupportedVersion.trim().take(40),
                "releaseDate" to meta.releaseDate.trim().take(60),
                "releaseNotes" to meta.releaseNotes.trim().take(4000),
                "privacyPolicyVersion" to policy.policyVersion.trim().take(30).ifBlank { "2.0" },
                "privacyPolicyUpdated" to policy.lastUpdatedDate.trim().take(60),
                "privacyPolicyIntro" to policy.policyIntro.trim().take(1500),
                "privacyDataNote" to policy.dataCollectedNote.trim().take(2000),
                "termsSummary" to policy.termsSummary.trim().take(4000),
                "announcementTitle" to meta.announcementTitle.trim().take(120),
                "announcementMessage" to meta.updateAnnouncement.trim().take(1000),
                "announcementActive" to meta.announcementActive,
                "maintenanceMode" to meta.maintenanceMode,
                "maintenanceTitle" to meta.maintenanceTitle.trim().take(120).ifBlank { "Scheduled Maintenance" },
                "maintenanceMessage" to meta.maintenanceMessage.trim().take(1000),
                "defaultThemeMode" to "LIGHT",
                "scientificEnabled" to flags.scientificEnabled,
                "converterEnabled" to flags.converterEnabled,
                "toolsEnabled" to flags.toolsEnabled,
                "historyEnabled" to flags.historyEnabled,
                "vaultEnabled" to flags.vaultEnabled,
                "liquidGlassControlEnabled" to flags.liquidGlassControlEnabled,
                "themeOptionsEnabled" to flags.themeOptionsEnabled,
                "updatedBy" to email,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingSnap.exists()) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }

            // Immutable version snapshot
            val snapshotMap = payload.filterKeys { it != "createdAt" && it != "updatedAt" }
            db.collection("config_history")
                .document("v${nextVersion}_${System.currentTimeMillis()}")
                .set(
                    mapOf(
                        "versionNumber" to nextVersion,
                        "changeSummary" to changeSummary.trim().take(300).ifBlank { "Updated from Android Admin" },
                        "actorEmail" to email,
                        "snapshot" to snapshotMap,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            // Append-only audit log
            db.collection("admin_activity_logs")
                .document("log_${System.currentTimeMillis()}")
                .set(
                    mapOf(
                        "action" to "CONFIG_PUBLISHED",
                        "detail" to "Published v$nextVersion: ${changeSummary.trim().take(240)}",
                        "actorEmail" to email,
                        "actorUid" to user.uid,
                        "source" to "ANDROID_ADMIN",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            // Refresh local cache immediately
            syncFromCloud()
            Result.success(nextVersion)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchCloudActivityLogs(): Result<List<CloudActivityLogItem>> {
        return try {
            auth.currentUser ?: error("Admin authentication required.")
            val snap = db.collection("admin_activity_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .get()
                .await()
            val items = snap.toObjects(
                CloudActivityLogItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "admin_activity_logs")
            Result.failure(e)
        }
    }

    suspend fun fetchCloudConfigHistory(): Result<List<CloudConfigHistoryItem>> {
        return try {
            auth.currentUser ?: error("Admin authentication required.")
            val snap = db.collection("config_history")
                .orderBy("versionNumber", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
            val items = snap.toObjects(
                CloudConfigHistoryItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "config_history")
            Result.failure(e)
        }
    }
}
