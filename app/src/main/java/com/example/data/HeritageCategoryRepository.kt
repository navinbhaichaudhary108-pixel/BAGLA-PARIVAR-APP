package com.example.data

import android.content.Context
import android.util.Log
import com.example.domain.HeritageCategorySpec
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore

/**
 * Hybrid repository for dynamic custom "પરિવાર વારસો" categories.
 *
 * Primary storage: Firestore top-level collection `heritage_categories`.
 * Guaranteed fallback: Device-local JSON via [LocalEcosystemStore] so creating,
 * editing, and deleting custom categories works instantaneously with zero
 * permission errors and persists across app restarts.
 */
class HeritageCategoryRepository(
    context: Context,
    private val localStore: LocalEcosystemStore = LocalEcosystemStore(context)
) {
    private val firestoreOrNull: FirebaseFirestore? by lazy {
        runCatching { Firebase.firestore }.getOrNull()
    }

    fun loadLocalCategories(): List<HeritageCategorySpec> =
        localStore.loadCustomHeritageCategories()

    fun observeCategories(onUpdated: (List<HeritageCategorySpec>) -> Unit): ListenerRegistration? {
        val db = firestoreOrNull ?: return null
        return runCatching {
            db.collection(COLLECTION_HERITAGE_CATEGORIES)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(
                            TAG,
                            "heritage_categories listener fallback to local store: ${error.message}"
                        )
                        onUpdated(localStore.loadCustomHeritageCategories())
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    val deletedIds = localStore.loadDeletedHeritageCategoryIds()
                    val remote = snapshot.documents.mapNotNull { doc ->
                        val id = doc.id.trim()
                        val code = doc.getString("code")?.trim().orEmpty().ifBlank { id }
                        val label = doc.getString("name")?.trim().orEmpty()
                            .ifBlank { doc.getString("guLabel")?.trim().orEmpty() }
                        val emoji = doc.getString("emoji")?.trim().orEmpty().ifBlank { "📌" }
                        if (id.isBlank() || code.isBlank() || label.isBlank() || id in deletedIds || code in deletedIds) {
                            null
                        } else {
                            HeritageCategorySpec(
                                id = id,
                                code = code,
                                emoji = emoji,
                                guLabel = label,
                                enLabel = doc.getString("enLabel")?.trim().orEmpty().ifBlank { label },
                                isCustom = true
                            )
                        }
                    }
                    val localCurrent = localStore.loadCustomHeritageCategories()
                    val merged = LinkedHashMap<String, HeritageCategorySpec>()
                    remote.forEach { merged[it.id] = it }
                    // Preserve any local-only or recently edited entries immediately
                    localCurrent.forEach { cat ->
                        if (cat.id !in deletedIds && cat.code !in deletedIds) {
                            merged[cat.id] = cat
                        }
                    }
                    val result = merged.values.toList()
                    localStore.saveCustomHeritageCategories(result)
                    onUpdated(result)
                }
        }.onFailure { err ->
            Log.w(TAG, "Unable to attach heritage_categories listener: ${err.message}")
        }.getOrNull()
    }

    fun saveCategory(category: HeritageCategorySpec, actorId: String = ""): List<HeritageCategorySpec> {
        val cleanId = category.id.trim().ifBlank {
            "custom_${System.currentTimeMillis()}"
        }
        val cleanCode = category.code.trim().ifBlank { cleanId }
        val cleanLabel = category.guLabel.trim().ifBlank { category.enLabel.trim() }
        val cleanEmoji = category.emoji.trim().ifBlank { "📌" }
        val normalized = HeritageCategorySpec(
            id = cleanId,
            code = cleanCode,
            emoji = cleanEmoji,
            guLabel = cleanLabel,
            enLabel = category.enLabel.trim().ifBlank { cleanLabel },
            isCustom = true
        )

        // 1. Persist locally first for instantaneous UI update & zero permission failures
        localStore.clearHeritageCategoryDeleted(cleanId)
        localStore.clearHeritageCategoryDeleted(cleanCode)
        val current = localStore.loadCustomHeritageCategories()
        val updated = current.filterNot { it.id == cleanId || it.code == cleanCode } + normalized
        localStore.saveCustomHeritageCategories(updated)

        // 2. Best-effort sync to Firestore (`heritage_categories`)
        firestoreOrNull?.let { db ->
            val payload = hashMapOf<String, Any>(
                "id" to normalized.id,
                "code" to normalized.code,
                "emoji" to normalized.emoji,
                "name" to normalized.guLabel,
                "guLabel" to normalized.guLabel,
                "enLabel" to normalized.enLabel,
                "isCustom" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (actorId.isNotBlank()) {
                payload["createdBy"] = actorId.trim()
            }
            runCatching {
                db.collection(COLLECTION_HERITAGE_CATEGORIES)
                    .document(normalized.id)
                    .set(payload, SetOptions.merge())
                    .addOnFailureListener { err ->
                        Log.w(TAG, "heritage_categories cloud save fell back locally: ${err.message}")
                    }
            }
        }
        return updated
    }

    fun deleteCategory(category: HeritageCategorySpec): List<HeritageCategorySpec> {
        val cleanId = category.id.trim().ifBlank { category.code.trim() }
        val cleanCode = category.code.trim().ifBlank { cleanId }

        // 1. Persist deletion locally first
        if (cleanId.isNotBlank()) localStore.markHeritageCategoryDeleted(cleanId)
        if (cleanCode.isNotBlank() && cleanCode != cleanId) {
            localStore.markHeritageCategoryDeleted(cleanCode)
        }
        val remaining = localStore.loadCustomHeritageCategories()
            .filterNot { it.id == cleanId || it.code == cleanCode }
        localStore.saveCustomHeritageCategories(remaining)

        // 2. Best-effort delete from Firestore (`heritage_categories`)
        firestoreOrNull?.let { db ->
            if (cleanId.isNotBlank()) {
                runCatching {
                    db.collection(COLLECTION_HERITAGE_CATEGORIES)
                        .document(cleanId)
                        .delete()
                        .addOnFailureListener { err ->
                            Log.w(TAG, "heritage_categories cloud delete fell back locally: ${err.message}")
                        }
                }
            }
        }
        return remaining
    }

    companion object {
        const val COLLECTION_HERITAGE_CATEGORIES = "heritage_categories"
        private const val TAG = "HeritageCategories"
    }
}
