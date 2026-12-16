package com.example.domain

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class GmailMessageSummary(
    val id: String,
    val threadId: String,
    val from: String,
    val subject: String,
    val date: String,
    val snippet: String,
    val isUnread: Boolean
)

sealed class GmailAuthState {
    data class Authorized(val accessToken: String) : GmailAuthState()
    data class NeedsConsent(val pendingIntent: PendingIntent) : GmailAuthState()
    data class Error(val message: String) : GmailAuthState()
}

/**
 * Google OAuth Authorization + Gmail REST API v1 client for Bagla Parivar AI Agent.
 *
 * Uses Play Services `Identity.getAuthorizationClient` with `gmail.readonly` and `gmail.compose`
 * scopes, supporting immediate cached access tokens as well as interactive PendingIntent consent.
 */
object GmailAssistantClient {

    const val SCOPE_GMAIL_READONLY = "https://www.googleapis.com/auth/gmail.readonly"
    const val SCOPE_GMAIL_COMPOSE = "https://www.googleapis.com/auth/gmail.compose"
    private const val GMAIL_BASE = "https://gmail.googleapis.com/gmail/v1/users/me"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    suspend fun requestGmailAuthorization(context: Context): GmailAuthState = withContext(Dispatchers.Main) {
        try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(
                    listOf(
                        Scope(SCOPE_GMAIL_READONLY),
                        Scope(SCOPE_GMAIL_COMPOSE)
                    )
                )
                .build()
            val result = Identity.getAuthorizationClient(context).authorize(request).await()
            val token = result.accessToken
            val pending = result.pendingIntent
            when {
                !token.isNullOrBlank() -> GmailAuthState.Authorized(token)
                result.hasResolution() && pending != null -> GmailAuthState.NeedsConsent(pending)
                else -> GmailAuthState.Error("Gmail OAuth authorization did not return an access token.")
            }
        } catch (e: Exception) {
            GmailAuthState.Error(e.localizedMessage ?: "Unable to connect Gmail account.")
        }
    }

    fun extractTokenFromConsentResult(context: Context, resultData: Intent?): String? {
        if (resultData == null) return null
        return runCatching {
            Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(resultData)
                .accessToken
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    suspend fun fetchRecentEmails(
        accessToken: String,
        query: String = "in:inbox",
        maxResults: Int = 6
    ): Result<List<GmailMessageSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeQ = Uri.encode(query.trim().ifBlank { "in:inbox" })
            val listUrl = "$GMAIL_BASE/messages?maxResults=${maxResults.coerceIn(1, 12)}&q=$safeQ"
            val listReq = Request.Builder()
                .url(listUrl)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val listJson = httpClient.newCall(listReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Gmail list error (${resp.code}): ${raw.take(180)}")
                }
                JSONObject(raw)
            }

            val messagesArr = listJson.optJSONArray("messages") ?: return@runCatching emptyList()
            val out = mutableListOf<GmailMessageSummary>()
            for (i in 0 until messagesArr.length().coerceAtMost(maxResults)) {
                val id = messagesArr.optJSONObject(i)?.optString("id").orEmpty()
                if (id.isBlank()) continue
                val msgUrl = "$GMAIL_BASE/messages/$id?format=metadata&metadataHeaders=From&metadataHeaders=Subject&metadataHeaders=Date"
                val msgReq = Request.Builder()
                    .url(msgUrl)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                val detail = httpClient.newCall(msgReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) null else runCatching { JSONObject(raw) }.getOrNull()
                } ?: continue

                val headers = detail.optJSONObject("payload")?.optJSONArray("headers")
                var from = ""
                var subject = ""
                var date = ""
                if (headers != null) {
                    for (h in 0 until headers.length()) {
                        val obj = headers.optJSONObject(h) ?: continue
                        when (obj.optString("name")) {
                            "From" -> from = obj.optString("value")
                            "Subject" -> subject = obj.optString("value")
                            "Date" -> date = obj.optString("value")
                        }
                    }
                }
                val labelIds = detail.optJSONArray("labelIds")
                var unread = false
                if (labelIds != null) {
                    for (l in 0 until labelIds.length()) {
                        if (labelIds.optString(l) == "UNREAD") unread = true
                    }
                }
                out.add(
                    GmailMessageSummary(
                        id = id,
                        threadId = detail.optString("threadId"),
                        from = from.ifBlank { "Unknown Sender" },
                        subject = subject.ifBlank { "(No Subject)" },
                        date = date,
                        snippet = detail.optString("snippet"),
                        isUnread = unread
                    )
                )
            }
            out
        }
    }

    suspend fun sendEmail(
        accessToken: String,
        to: String,
        subject: String,
        body: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawMime = buildRfc2822Message(to = to, subject = subject, body = body)
            val encodedRaw = Base64.encodeToString(
                rawMime.toByteArray(StandardCharsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val payload = JSONObject().put("raw", encodedRaw)
            val req = Request.Builder()
                .url("$GMAIL_BASE/messages/send")
                .addHeader("Authorization", "Bearer $accessToken")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Gmail send error (${resp.code}): ${raw.take(180)}")
                }
                JSONObject(raw).optString("id", "sent")
            }
        }
    }

    internal fun buildRfc2822Message(to: String, subject: String, body: String): String =
        buildString {
            append("To: ").append(to.trim()).append("\r\n")
            append("Subject: ").append(subject.trim()).append("\r\n")
            append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
            append("\r\n")
            append(body)
        }

    fun openComposeFallbackEmailApp(context: Context, to: String, subject: String, body: String): Boolean {
        val mailUri = Uri.parse(
            "mailto:${Uri.encode(to.trim())}?subject=${Uri.encode(subject.trim())}&body=${Uri.encode(body)}"
        )
        val intent = Intent(Intent.ACTION_SENDTO, mailUri)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
