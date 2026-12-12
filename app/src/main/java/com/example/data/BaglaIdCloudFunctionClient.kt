package com.example.data

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Lightweight HTTPS Callable client for BAGLA PARIVAR server-authoritative Firebase Cloud Functions:
 * - `allocateFamilyId` (`BF-0001` atomic global counter + permanent registry + idempotency)
 * - `allocateMemberId` (`BF-YYYY-NK-0001` atomic per-year global counter + permanent registry + idempotency)
 * - `markIdRecordDeleted` (marks deleted IDs permanently reserved so they are never reused)
 * - `validateIdRegistry` (Admin-only live registry statistics & duplicate audit)
 *
 * Uses Firebase Auth ID token (`Authorization: Bearer <idToken>`) so only authenticated
 * authorized users/admins can invoke backend functions, and fails gracefully to null/failure
 * when Cloud Functions are not yet deployed in a local/preview environment.
 */
class BaglaIdCloudFunctionClient(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val region: String = "us-central1"
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .build()

    private fun projectId(): String? = runCatching {
        FirebaseApp.getInstance().options.projectId?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private suspend fun invokeCallable(
        functionName: String,
        payload: JSONObject
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val pid = projectId() ?: error("Firebase project ID unavailable")
            val user = auth.currentUser ?: error("User not authenticated")
            val idToken = user.getIdToken(false).await().token
                ?: error("Firebase Auth ID token unavailable")

            val url = "https://$region-$pid.cloudfunctions.net/$functionName"
            val envelope = JSONObject().put("data", payload)
            val body = envelope.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(url)
                .post(body)
                .header("Authorization", "Bearer $idToken")
                .header("Content-Type", "application/json")
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Cloud Function $functionName HTTP ${response.code}: ${raw.take(200)}")
                }
                val parsed = JSONObject(raw)
                if (parsed.has("error")) {
                    error("Cloud Function $functionName error: ${parsed.optJSONObject("error")?.optString("message")}")
                }
                parsed.optJSONObject("result") ?: parsed.optJSONObject("data") ?: JSONObject()
            }
        }
    }

    suspend fun allocateFamilyIdRemote(
        requestId: String,
        familyDocId: String,
        familyName: String,
        existingFamilyCode: String = "",
        scopePath: String = "families/bagla_parivar_global"
    ): Result<String> {
        val payload = JSONObject().apply {
            put("requestId", requestId)
            put("familyDocId", familyDocId)
            put("familyName", familyName)
            put("existingFamilyCode", existingFamilyCode)
            put("scopePath", scopePath)
        }
        return invokeCallable("allocateFamilyId", payload).mapCatching { json ->
            val code = json.optString("familyCode").trim()
            require(code.isNotEmpty()) { "Empty familyCode from Cloud Function" }
            code
        }
    }

    suspend fun allocateMemberIdRemote(
        requestId: String,
        memberDocId: String,
        familyCode: String,
        fullName: String,
        gujaratiName: String,
        fatherName: String,
        confirmedInitials: String? = null,
        existingMemberCode: String = "",
        registrationYear: Int? = null,
        scopePath: String = "families/bagla_parivar_global"
    ): Result<String> {
        val payload = JSONObject().apply {
            put("requestId", requestId)
            put("memberDocId", memberDocId)
            put("familyCode", familyCode)
            put("fullName", fullName)
            put("gujaratiName", gujaratiName)
            put("fatherName", fatherName)
            if (!confirmedInitials.isNullOrBlank()) put("confirmedInitials", confirmedInitials)
            put("existingMemberCode", existingMemberCode)
            if (registrationYear != null) put("registrationYear", registrationYear)
            put("scopePath", scopePath)
        }
        return invokeCallable("allocateMemberId", payload).mapCatching { json ->
            val code = json.optString("memberCode").trim()
            require(code.isNotEmpty()) { "Empty memberCode from Cloud Function" }
            code
        }
    }

    suspend fun markIdRecordDeletedRemote(
        recordType: String,
        allocatedId: String
    ): Result<Unit> {
        val payload = JSONObject().apply {
            put("recordType", recordType)
            put("allocatedId", allocatedId)
        }
        return invokeCallable("markIdRecordDeleted", payload).map { Unit }
    }

    suspend fun validateIdRegistryRemote(): Result<RemoteIdRegistryAudit> {
        return invokeCallable("validateIdRegistry", JSONObject()).mapCatching { json ->
            val dupFams = mutableListOf<String>()
            val famArr = json.optJSONArray("duplicateFamilyIds")
            if (famArr != null) {
                for (i in 0 until famArr.length()) {
                    famArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { dupFams.add(it) }
                }
            }
            val dupMems = mutableListOf<String>()
            val memArr = json.optJSONArray("duplicateMemberIds")
            if (memArr != null) {
                for (i in 0 until memArr.length()) {
                    memArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { dupMems.add(it) }
                }
            }
            val historyEntries = mutableListOf<com.example.domain.IdGenerationHistoryEntry>()
            val histArr = json.optJSONArray("history")
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val obj = histArr.optJSONObject(i) ?: continue
                    val type = if (obj.optString("type").equals("FAMILY", ignoreCase = true)) {
                        com.example.domain.IdRecordType.FAMILY
                    } else {
                        com.example.domain.IdRecordType.MEMBER
                    }
                    val allocatedId = obj.optString("allocatedId").trim()
                    if (allocatedId.isNotEmpty()) {
                        historyEntries.add(
                            com.example.domain.IdGenerationHistoryEntry(
                                id = obj.optString("id").ifBlank { "${type.name}_$allocatedId" },
                                type = type,
                                allocatedId = allocatedId,
                                targetDocId = obj.optString("targetDocId"),
                                displayName = obj.optString("displayName"),
                                actorUid = obj.optString("actorUid"),
                                actorName = obj.optString("actorName"),
                                createdAtMillis = obj.optLong("createdAtMillis", 0L)
                            )
                        )
                    }
                }
            }
            RemoteIdRegistryAudit(
                currentYear = json.optInt("currentYear", com.example.domain.BaglaIdSystem.currentYear()),
                totalFamiliesRegistered = json.optInt("totalFamiliesRegistered", 0),
                totalMembersRegistered = json.optInt("totalMembersRegistered", 0),
                currentYearMembersRegistered = json.optInt("currentYearMembersRegistered", 0),
                lastGeneratedFamilyId = json.optString("lastGeneratedFamilyId").trim(),
                lastGeneratedMemberId = json.optString("lastGeneratedMemberId").trim(),
                deletedFamiliesReserved = json.optInt("deletedFamiliesReserved", 0),
                deletedMembersReserved = json.optInt("deletedMembersReserved", 0),
                duplicateFamilyIds = dupFams,
                duplicateMemberIds = dupMems,
                isHealthy = json.optBoolean("isHealthy", dupFams.isEmpty() && dupMems.isEmpty()),
                history = historyEntries
            )
        }
    }
}

data class RemoteIdRegistryAudit(
    val currentYear: Int,
    val totalFamiliesRegistered: Int,
    val totalMembersRegistered: Int,
    val currentYearMembersRegistered: Int,
    val lastGeneratedFamilyId: String,
    val lastGeneratedMemberId: String,
    val deletedFamiliesReserved: Int,
    val deletedMembersReserved: Int,
    val duplicateFamilyIds: List<String>,
    val duplicateMemberIds: List<String>,
    val isHealthy: Boolean,
    val history: List<com.example.domain.IdGenerationHistoryEntry>
)
