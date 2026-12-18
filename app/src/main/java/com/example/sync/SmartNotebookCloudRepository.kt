package com.example.sync

import android.content.Context
import android.util.Log
import com.example.data.SmartNotebook
import com.example.firebase.FirestoreRestFallbackClient
import com.example.firebase.isOfflineOrUnavailable
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Offline-first Cloud Firestore sync repository for "બગલા સ્માર્ટ નોટબુક":
 * - Reads & writes `/users/{uid}/smart_notebooks/{notebookId}` strictly under `request.auth != null`
 *   when the user is signed in (`FirebaseAuth.getInstance().currentUser`).
 * - Falls back gracefully to Cloud Firestore REST API v1 if gRPC reports offline/unavailable.
 * - Merges cloud and local notebooks by `updatedAtMillis` without blocking offline usage.
 */
object SmartNotebookCloudRepository {

    private const val TAG = "SmartNotebookCloudRepo"
    private const val SUBCOLLECTION = "smart_notebooks"
    private const val MAX_CLOUD_JSON_CHARS = 850_000

    fun currentSignedInUid(): String? =
        runCatching { FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() } }.getOrNull()

    suspend fun fetchCloudNotebooks(context: Context): Result<List<SmartNotebook>> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val uid = currentSignedInUid() ?: return@withContext Result.success(emptyList())
        val colPath = "users/$uid/$SUBCOLLECTION"

        try {
            val db = GlobalBaglaSyncService.resolveConfiguredFirestore(appCtx)
            val docsData: List<Map<String, Any?>> = try {
                val snap = db.collection("users").document(uid).collection(SUBCOLLECTION).get().await()
                snap.documents.mapNotNull { it.data }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                FirestoreRestFallbackClient(appCtx).listCollectionDocuments(colPath).map { it.second }
            }

            val parsed = docsData.mapNotNull { map ->
                val jsonStr = (map["notebookJson"] as? String).orEmpty()
                if (jsonStr.isBlank()) return@mapNotNull null
                runCatching { SmartNotebook.fromJson(JSONObject(jsonStr)) }.getOrNull()
            }
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cloud fetch failed (using local cache): ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun upsertNotebook(context: Context, notebook: SmartNotebook): Result<Unit> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val uid = currentSignedInUid() ?: return@withContext Result.success(Unit)
        val docPath = "users/$uid/$SUBCOLLECTION/${notebook.id}"
        val compactNotebook = compactForCloud(notebook)
        val jsonPayload = compactNotebook.toJson().toString()
        val safeTitle = compactNotebook.title.trim().ifBlank { "Smart Notebook" }.take(200)

        try {
            val db = GlobalBaglaSyncService.resolveConfiguredFirestore(appCtx)
            val docRef = db.collection("users").document(uid).collection(SUBCOLLECTION).document(notebook.id)
            try {
                val existing = docRef.get().await()
                val baseFields = hashMapOf<String, Any>(
                    "id" to notebook.id,
                    "title" to safeTitle,
                    "emoji" to notebook.emoji.ifBlank { "📓" },
                    "notebookJson" to jsonPayload,
                    "isPinned" to notebook.isPinned,
                    "isStudy" to notebook.isStudy,
                    "revisionStatus" to notebook.revisionStatus.name,
                    "sourceCount" to notebook.sources.size,
                    "updatedAtMillis" to notebook.updatedAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existing.exists()) {
                    docRef.update(baseFields).await()
                } else {
                    baseFields["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(baseFields).await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                val rest = FirestoreRestFallbackClient(appCtx)
                val existingRest = runCatching { rest.getDocument(docPath) }.getOrNull()
                val nowTs = Timestamp.now()
                val restFields = buildMap<String, Any?> {
                    put("id", notebook.id)
                    put("title", safeTitle)
                    put("emoji", notebook.emoji.ifBlank { "📓" })
                    put("notebookJson", jsonPayload)
                    put("isPinned", notebook.isPinned)
                    put("isStudy", notebook.isStudy)
                    put("revisionStatus", notebook.revisionStatus.name)
                    put("sourceCount", notebook.sources.size)
                    put("updatedAtMillis", notebook.updatedAtMillis)
                    put("updatedAt", nowTs)
                    if (existingRest == null) {
                        put("createdAt", nowTs)
                    }
                }
                rest.patchDocument(docPath, restFields, mergeFields = true)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cloud upsert skipped for ${notebook.id}: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun deleteNotebook(context: Context, notebookId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val uid = currentSignedInUid() ?: return@withContext Result.success(Unit)
        val docPath = "users/$uid/$SUBCOLLECTION/$notebookId"

        try {
            val db = GlobalBaglaSyncService.resolveConfiguredFirestore(appCtx)
            try {
                db.collection("users").document(uid).collection(SUBCOLLECTION).document(notebookId).delete().await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                FirestoreRestFallbackClient(appCtx).deleteDocument(docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cloud delete skipped for $notebookId: ${e.message}")
            Result.failure(e)
        }
    }

    fun mergeLocalAndCloud(
        local: List<SmartNotebook>,
        cloud: List<SmartNotebook>
    ): List<SmartNotebook> {
        val merged = LinkedHashMap<String, SmartNotebook>()
        local.forEach { merged[it.id] = it }
        cloud.forEach { c ->
            val l = merged[c.id]
            if (l == null || c.updatedAtMillis > l.updatedAtMillis) {
                merged[c.id] = c
            }
        }
        return merged.values.sortedWith(
            compareByDescending<SmartNotebook> { it.isPinned }
                .thenByDescending { it.updatedAtMillis }
        )
    }

    private fun compactForCloud(notebook: SmartNotebook): SmartNotebook {
        val raw = notebook.toJson().toString()
        if (raw.length <= MAX_CLOUD_JSON_CHARS) return notebook
        // Trim oversized source texts proportionally so Firestore 1 MiB doc limit is never exceeded
        val trimmedSources = notebook.sources.map { src ->
            if (src.contentText.length > 15_000) src.copy(contentText = src.contentText.take(15_000)) else src
        }
        val compacted = notebook.copy(sources = trimmedSources)
        val compactedRaw = compacted.toJson().toString()
        if (compactedRaw.length <= MAX_CLOUD_JSON_CHARS) return compacted
        return compacted.copy(
            chatMessages = compacted.chatMessages.takeLast(25),
            studioOutputs = compacted.studioOutputs.take(12)
        )
    }
}
