package com.example.sync

import android.content.Context
import android.util.Log
import com.example.ai.GeminiApiKeyResolver
import com.example.ai.GeminiDirectClient
import com.example.data.LocalEcosystemStore
import com.example.firebase.FirestoreRestFallbackClient
import com.example.firebase.isOfflineOrUnavailable
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class AiCloudConfig(
    val geminiApiKey: String,
    val preferredModel: String
)

data class AiSettingsSaveResult(
    val localSaved: Boolean,
    val cloudSynced: Boolean,
    val cloudNote: String? = null
)

/**
 * Syncs `app_config/ai_settings` (fields: `geminiApiKey`, `preferredModel`) between
 * Cloud Firestore and device-local [LocalEcosystemStore] so that when an Admin enters
 * and verifies the Gemini API key once inside the app, every signed-in approved Bagla Parivar
 * member's standalone APK automatically receives it.
 */
object AiSettingsRepository {
    private const val TAG = "AiSettingsRepo"
    private const val COLLECTION_APP_CONFIG = "app_config"
    private const val DOC_AI_SETTINGS = "ai_settings"
    private const val PATH_AI_SETTINGS = "$COLLECTION_APP_CONFIG/$DOC_AI_SETTINGS"

    suspend fun syncFromCloudIntoLocal(
        context: Context,
        store: LocalEcosystemStore
    ): Result<AiCloudConfig?> {
        val appCtx = context.applicationContext
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            ?: return Result.success(null)

        return try {
            val data: Map<String, Any?>? = fetchCloudSettingsMap(appCtx)
            if (data == null) {
                return Result.success(null)
            }
            val cloudKey = (data["geminiApiKey"] as? String).orEmpty().trim()
            val cloudModel = (data["preferredModel"] as? String).orEmpty().trim()

            if (GeminiApiKeyResolver.isUsableKey(cloudKey)) {
                val localKey = store.loadGeminiApiKey().trim()
                val lastSyncedSig = store.loadLastSyncedCloudApiKey()
                val shouldAdoptCloudKey = localKey.isEmpty() ||
                    localKey == cloudKey ||
                    (lastSyncedSig.isNotEmpty() && lastSyncedSig == localKey.hashCode().toString())
                if (shouldAdoptCloudKey) {
                    if (localKey != cloudKey) {
                        store.saveGeminiApiKey(cloudKey)
                    }
                    store.saveLastSyncedCloudApiKey(cloudKey)
                }
            }

            if (cloudModel.isNotEmpty() && store.loadGeminiModel().isBlank()) {
                store.saveGeminiModel(cloudModel)
                GeminiDirectClient.setVerifiedActiveModel(cloudModel)
            } else {
                val savedLocalModel = store.loadGeminiModel()
                if (savedLocalModel.isNotBlank()) {
                    GeminiDirectClient.setVerifiedActiveModel(savedLocalModel)
                }
            }

            Result.success(
                AiCloudConfig(
                    geminiApiKey = cloudKey,
                    preferredModel = cloudModel
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Skipping cloud AI settings sync for uid=${user.uid}: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun saveKeyAndModel(
        context: Context,
        store: LocalEcosystemStore,
        apiKey: String,
        verifiedModel: String
    ): AiSettingsSaveResult {
        val appCtx = context.applicationContext
        val cleanedKey = apiKey.trim()
        val cleanedModel = verifiedModel.trim()

        // Always persist locally first so standalone APK works offline/without Admin rights too
        store.saveGeminiApiKey(cleanedKey)
        if (cleanedModel.isNotBlank()) {
            store.saveGeminiModel(cleanedModel)
            GeminiDirectClient.setVerifiedActiveModel(cleanedModel)
        }

        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            ?: return AiSettingsSaveResult(localSaved = true, cloudSynced = false)

        return try {
            val payload = buildMap<String, Any> {
                put("geminiApiKey", cleanedKey)
                if (cleanedModel.isNotBlank()) put("preferredModel", cleanedModel)
                put("updatedBy", currentUser.uid)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val db = GlobalBaglaSyncService.resolveConfiguredFirestore(appCtx)
            try {
                db.collection(COLLECTION_APP_CONFIG)
                    .document(DOC_AI_SETTINGS)
                    .set(payload, SetOptions.merge())
                    .await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                val rest = FirestoreRestFallbackClient(appCtx)
                val restFields = buildMap<String, Any?> {
                    put("geminiApiKey", cleanedKey)
                    if (cleanedModel.isNotBlank()) put("preferredModel", cleanedModel)
                    put("updatedBy", currentUser.uid)
                    put("updatedAt", com.google.firebase.Timestamp.now())
                }
                rest.patchDocument(PATH_AI_SETTINGS, restFields, mergeFields = true)
            }
            store.saveLastSyncedCloudApiKey(cleanedKey)
            AiSettingsSaveResult(localSaved = true, cloudSynced = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val isPermDenied = (e as? FirebaseFirestoreException)?.code ==
                FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                e.message.orEmpty().contains("PERMISSION_DENIED", ignoreCase = true)
            val note = if (isPermDenied) {
                "તમારા ફોનમાં સેવ થયું (ક્લાઉડમાં પરિવાર માટે સિંક ફક્ત Admin કરી શકે છે)"
            } else {
                "તમારા ફોનમાં સેવ થયું (ક્લાઉડ સિંક બાકી: ${e.message?.take(60).orEmpty()})"
            }
            Log.w(TAG, "Cloud AI settings save skipped: ${e.message}")
            AiSettingsSaveResult(localSaved = true, cloudSynced = false, cloudNote = note)
        }
    }

    private suspend fun fetchCloudSettingsMap(appCtx: Context): Map<String, Any?>? {
        val db = GlobalBaglaSyncService.resolveConfiguredFirestore(appCtx)
        return try {
            val snap = db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_AI_SETTINGS)
                .get()
                .await()
            if (snap.exists()) snap.data else null
        } catch (sdkErr: Exception) {
            if (sdkErr is CancellationException) throw sdkErr
            if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
            FirestoreRestFallbackClient(appCtx).getDocument(PATH_AI_SETTINGS)
        }
    }
}
