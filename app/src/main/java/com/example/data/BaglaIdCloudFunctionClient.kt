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
}
