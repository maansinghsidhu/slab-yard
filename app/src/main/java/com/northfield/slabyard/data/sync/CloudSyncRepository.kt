package com.northfield.slabyard.data.sync

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.northfield.slabyard.BuildConfig
import com.northfield.slabyard.data.export.PourExportCodec
import com.northfield.slabyard.data.export.SlabYardBackupEnvelope
import com.northfield.slabyard.data.local.SlabYardRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudSyncState(
    val isFirebaseConfigured: Boolean = false,
    val signedInEmail: String? = null,
    val signedInUid: String? = null,
    val isBusy: Boolean = false,
    val lastSyncedAtEpochMs: Long? = null,
    val statusMessage: String? = null,
)

interface CloudSyncRepository {
    val state: StateFlow<CloudSyncState>

    fun refreshSession()

    suspend fun signInWithGoogle(activity: Activity)

    suspend fun signOut()

    suspend fun syncBackupToCloud()

    suspend fun restoreBackupFromCloud(): Result<SlabYardBackupEnvelope>
}

class FirebaseCloudSyncRepository(
    private val context: Context,
    private val repository: SlabYardRepository,
) : CloudSyncRepository {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(CloudSyncState())
    override val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    init {
        refreshSession()
    }

    private fun getTenantAuthOrNull(): FirebaseAuth? {
        if (FirebaseApp.getApps(appContext).isEmpty()) return null
        return runCatching {
            FirebaseAuth.getInstance().apply {
                setTenantId(BuildConfig.FIREBASE_TENANT_ID)
            }
        }.getOrNull()
    }

    private fun getNamedFirestoreOrNull(): FirebaseFirestore? {
        if (FirebaseApp.getApps(appContext).isEmpty()) return null
        return runCatching {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)
        }.getOrNull()
    }

    override fun refreshSession() {
        val auth = getTenantAuthOrNull()
        val user = auth?.currentUser
        _state.update {
            it.copy(
                isFirebaseConfigured = auth != null,
                signedInEmail = user?.email,
                signedInUid = user?.uid,
            )
        }
    }

    override suspend fun signInWithGoogle(activity: Activity) {
        val auth = getTenantAuthOrNull()
        if (auth == null) {
            _state.update {
                it.copy(statusMessage = "Firebase is not configured in this build; running in local-only mode.")
            }
            return
        }
        val webClientIdRes =
            appContext.resources.getIdentifier("default_web_client_id", "string", appContext.packageName)
        val webClientId = if (webClientIdRes != 0) appContext.getString(webClientIdRes) else ""
        if (webClientId.isBlank()) {
            _state.update {
                it.copy(statusMessage = "Google OAuth web client ID not provisioned in google-services.json yet.")
            }
            return
        }

        _state.update { it.copy(isBusy = true, statusMessage = null) }
        runCatching {
            val credentialManager = CredentialManager.create(activity)
            val option =
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val result = credentialManager.getCredential(activity, request)
            val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            auth.signInWithCredential(firebaseCred).await()
        }.onSuccess { authResult ->
            val user = authResult.user
            _state.update {
                it.copy(
                    isBusy = false,
                    signedInEmail = user?.email,
                    signedInUid = user?.uid,
                    statusMessage = "Signed in as ${user?.email ?: user?.uid ?: "Contractor"}.",
                )
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isBusy = false,
                    statusMessage = "Sign-in unavailable: ${err.localizedMessage ?: "canceled"}",
                )
            }
        }
    }

    override suspend fun signOut() {
        getTenantAuthOrNull()?.signOut()
        _state.update {
            it.copy(
                signedInEmail = null,
                signedInUid = null,
                statusMessage = "Signed out. Local job data stays on device.",
            )
        }
    }

    override suspend fun syncBackupToCloud() {
        val auth = getTenantAuthOrNull()
        val db = getNamedFirestoreOrNull()
        val uid = auth?.currentUser?.uid
        if (auth == null || db == null || uid == null) {
            _state.update {
                it.copy(statusMessage = "Sign in with Google in Sync & Pro to push backup to cloud.")
            }
            return
        }

        _state.update { it.copy(isBusy = true, statusMessage = null) }
        withContext(Dispatchers.IO) {
            runCatching {
                val projects = repository.getAllProjectsSnapshot()
                val entries = repository.getAllEntriesSnapshot()
                val presets = repository.getAllPresetsSnapshot()
                val now = System.currentTimeMillis()
                val envelope =
                    SlabYardBackupEnvelope(
                        exportedAtEpochMs = now,
                        projects = projects,
                        entries = entries,
                        presets = presets,
                    )
                val payloadJson = PourExportCodec.encodeBackupJson(envelope)

                db.collection("users").document(uid)
                    .collection("backups").document("latest")
                    .set(
                        mapOf(
                            "updatedAtEpochMs" to now,
                            "projectCount" to projects.size,
                            "entryCount" to entries.size,
                            "payloadJson" to payloadJson,
                        ),
                    ).await()

                projects.take(PourExportCodec.MAX_PROJECTS).forEach { project ->
                    db.collection("users").document(uid)
                        .collection("concrete_projects").document(project.id)
                        .set(
                            mapOf(
                                "name" to project.name,
                                "clientName" to project.clientName,
                                "siteAddress" to project.siteAddress,
                                "updatedAtEpochMs" to project.updatedAtEpochMs,
                            ),
                        ).await()
                }
                now
            }.onSuccess { syncedAt ->
                _state.update {
                    it.copy(
                        isBusy = false,
                        lastSyncedAtEpochMs = syncedAt,
                        statusMessage = "Synced job ledger to Firestore (${BuildConfig.FIRESTORE_DATABASE_ID}).",
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Cloud sync paused offline: ${err.localizedMessage ?: "error"}",
                    )
                }
            }
        }
    }

    override suspend fun restoreBackupFromCloud(): Result<SlabYardBackupEnvelope> =
        withContext(Dispatchers.IO) {
            val auth = getTenantAuthOrNull()
            val db = getNamedFirestoreOrNull()
            val uid = auth?.currentUser?.uid
            if (auth == null || db == null || uid == null) {
                return@withContext Result.failure(IllegalStateException("Sign in first to restore cloud backup."))
            }
            _state.update { it.copy(isBusy = true, statusMessage = null) }
            try {
                val result =
                    runCatching {
                        val snap =
                            db.collection("users").document(uid)
                                .collection("backups").document("latest")
                                .get().await()
                        val payloadJson =
                            snap.getString("payloadJson")
                                ?: error("No cloud backup snapshot found for this account.")
                        PourExportCodec.decodeBackupJson(payloadJson).getOrThrow()
                    }
                result.onSuccess { envelope ->
                    val projectIds = envelope.projects.map { it.id }.toMutableSet()
                    envelope.projects.forEach { repository.upsertProject(it) }
                    envelope.entries.forEach { entry ->
                        if (projectIds.add(entry.projectId)) {
                            repository.upsertProject(
                                com.northfield.slabyard.domain.model.PourProject(
                                    id = entry.projectId,
                                    name = "Restored Job",
                                    updatedAtEpochMs = entry.updatedAtEpochMs,
                                ),
                            )
                        }
                        repository.saveLedgerEntry(entry.projectId, entry.input, entry.result, entry.id)
                    }
                    envelope.presets.forEach { repository.upsertSupplierPreset(it) }
                    _state.update {
                        it.copy(
                            isBusy = false,
                            statusMessage =
                                "Restored ${envelope.projects.size} projects and " +
                                    "${envelope.entries.size} pours.",
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(isBusy = false, statusMessage = err.localizedMessage ?: "Restore failed.")
                    }
                }
                result
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
}
