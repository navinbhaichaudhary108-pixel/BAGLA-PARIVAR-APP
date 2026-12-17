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

/**
 * Detects Firestore SDK / REST permission-denied errors so UI & ViewModels can show
 * a friendly Gujarati permission message instead of raw English stack/code text.
 */
fun isPermissionDeniedError(exception: Throwable): Boolean {
    val causes = generateSequence(exception) { it.cause }.toList()
    val hasFirestorePermCode = causes.any { cause ->
        cause.javaClass.name == "com.google.firebase.firestore.FirebaseFirestoreException" &&
            runCatching {
                (cause as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            }.getOrDefault(false)
    }
    if (hasFirestorePermCode) {
        return true
    }
    val combined = causes.mapNotNull { it.message }.joinToString(" ").lowercase()
    return combined.contains("permission_denied") ||
        combined.contains("missing or insufficient permissions") ||
        combined.contains("insufficient permissions") ||
        combined.contains("http 403")
}

fun friendlyFirestorePermissionMessage(
    isGujarati: Boolean,
    isDelete: Boolean = false,
    isPendingApproval: Boolean = false,
    debugPath: String? = null
): String {
    val base = when {
        isDelete -> if (isGujarati) {
            "ડિલીટ કરવાની પરવાનગી નથી — ફક્ત એડમિન અથવા આ રેકોર્ડ બનાવનાર જ ડિલીટ કરી શકે છે."
        } else {
            "Delete restricted — only a verified Admin or the original creator can delete this record."
        }
        isPendingApproval -> if (isGujarati) {
            "તમારું એકાઉન્ટ હજુ એડમિન મંજૂરીની રાહ જોઈ રહ્યું છે. મંજૂરી બાદ આ સુવિધા ખુલશે."
        } else {
            "Your account is awaiting Admin approval before accessing this feature."
        }
        else -> if (isGujarati) {
            "માફ કરશો, આ માહિતી સેવ કરવાની પરવાનગી નથી. કૃપા કરીને ખાતરી કરો કે તમારું એકાઉન્ટ મંજૂર છે અથવા એડમિનનો સંપર્ક કરો."
        } else {
            "Sorry, permission is missing to save this record. Please ensure your account is approved or contact an admin."
        }
    }
    return if (!debugPath.isNullOrBlank()) {
        "$base\n[Firestore Path: $debugPath]"
    } else {
        base
    }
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
