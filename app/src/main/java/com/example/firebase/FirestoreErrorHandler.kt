package com.example.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

/**
 * Extracts a concise, user-visible Firebase error string with exact Firestore error code
 * (e.g., `[PERMISSION_DENIED] Missing or insufficient permissions.`) so sync failures
 * are surfaced immediately instead of spinning silently.
 */
fun formatFirestoreError(exception: Throwable): String {
    val causes = generateSequence(exception) { it.cause }
    val firestoreErr = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreErr != null) {
        val code = firestoreErr.code.name
        val msg = firestoreErr.message?.trim().orEmpty().ifBlank { code }
        return "[$code] $msg"
    }
    val root = causes.firstOrNull { it !is CancellationException } ?: exception
    return root.message?.trim().orEmpty().ifBlank { root.javaClass.simpleName }
}

/**
 * Detects Firestore SDK offline / unavailable / transport timeout errors so repositories
 * and GlobalBaglaSyncService can seamlessly fall back to the Cloud Firestore REST API.
 */
fun isOfflineOrUnavailable(exception: Throwable): Boolean {
    val causes = generateSequence(exception) { it.cause }.toList()
    val firestoreErr = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreErr != null) {
        when (firestoreErr.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.UNKNOWN -> return true
            else -> Unit
        }
    }
    val combinedMsg = causes.mapNotNull { it.message }.joinToString(" ").lowercase()
    return combinedMsg.contains("client is offline") ||
        combinedMsg.contains("unavailable") ||
        combinedMsg.contains("failed to get document") ||
        combinedMsg.contains("unable to resolve host") ||
        combinedMsg.contains("channel shutdown") ||
        combinedMsg.contains("timed out") ||
        combinedMsg.contains("deadline")
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("code", (rootError as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN")
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
