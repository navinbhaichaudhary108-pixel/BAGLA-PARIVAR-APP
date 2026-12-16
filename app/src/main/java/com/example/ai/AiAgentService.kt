package com.example.ai

import android.content.Context
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.SmartNote
import com.example.domain.BaglaIdSystem
import com.example.domain.BookingDeepLink
import com.example.domain.ContactAndExportHelpers
import com.example.domain.DeviceContactMatch
import com.example.domain.GmailAssistantClient
import com.example.domain.GmailMessageSummary
import com.example.domain.GujaratiTransliterator
import com.example.domain.MemberIdGenerator
import com.example.domain.PersonalAssistantHelpers
import com.example.domain.RelationshipFinder
import com.example.domain.RelationshipResult
import com.example.domain.WeatherForecastResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Interactive action cards emitted exclusively by the standalone BAGLA PARIVAR AI Agent.
 */
enum class AgentDraftStatus {
    PENDING,
    CONFIRMED,
    CANCELLED
}

sealed class AgentCardPayload {
    data class MemberSearchResults(
        val querySummary: String,
        val members: List<FamilyMember>
    ) : AgentCardPayload()

    data class RelationshipCard(
        val person1: FamilyMember,
        val person2: FamilyMember,
        val result: RelationshipResult
    ) : AgentCardPayload()

    data class PrepareAddMemberCard(
        val draftId: String = UUID.randomUUID().toString(),
        val fullName: String,
        val fatherOrHusbandName: String,
        val village: String,
        val mobile: String,
        val bloodGroup: String,
        val gender: String,
        val status: AgentDraftStatus = AgentDraftStatus.PENDING,
        val savedMemberCode: String = ""
    ) : AgentCardPayload()

    data class CreateEventCard(
        val draftId: String = UUID.randomUUID().toString(),
        val title: String,
        val eventType: String,
        val date: String,
        val village: String,
        val description: String,
        val status: AgentDraftStatus = AgentDraftStatus.PENDING
    ) : AgentCardPayload()

    data class MemberIdCardWidget(
        val member: FamilyMember,
        val memberCode: String,
        val familyCode: String,
        val spouseName: String
    ) : AgentCardPayload()

    data class WhatsAppDraftCard(
        val occasionType: String,
        val recipientName: String,
        val recipientPhone: String,
        val messageText: String
    ) : AgentCardPayload()

    data class BulkUpdateMembersCard(
        val draftId: String = UUID.randomUUID().toString(),
        val fieldKey: String,
        val fieldLabelGu: String,
        val fieldLabelEn: String,
        val newValue: String,
        val scopeFilter: String, // "EMPTY_ONLY" or "ALL"
        val targetMemberIds: List<String>,
        val previewMemberNames: List<String>,
        val status: AgentDraftStatus = AgentDraftStatus.PENDING,
        val updatedCount: Int = 0,
        val errorText: String = ""
    ) : AgentCardPayload()

    data class MapsNavigationCard(
        val draftId: String = UUID.randomUUID().toString(),
        val destinationOrQuery: String,
        val mode: String, // "NAVIGATE" or "SEARCH"
        val subtitle: String = "",
        val status: AgentDraftStatus = AgentDraftStatus.PENDING
    ) : AgentCardPayload()

    data class TravelBookingCard(
        val draftId: String = UUID.randomUUID().toString(),
        val origin: String,
        val destination: String,
        val date: String,
        val travelMode: String, // "TRAIN", "BUS", "FLIGHT", "HOTEL", "CAB", "ALL"
        val routeSummary: String,
        val bookingOptions: List<BookingDeepLink>,
        val status: AgentDraftStatus = AgentDraftStatus.PENDING
    ) : AgentCardPayload()

    data class EmailSummaryCard(
        val draftId: String = UUID.randomUUID().toString(),
        val query: String,
        val emails: List<GmailMessageSummary>,
        val needsGmailConnect: Boolean = false,
        val errorText: String = "",
        val status: AgentDraftStatus = AgentDraftStatus.PENDING
    ) : AgentCardPayload()

    data class ComposeEmailConfirmationCard(
        val draftId: String = UUID.randomUUID().toString(),
        val to: String,
        val subject: String,
        val body: String,
        val status: AgentDraftStatus = AgentDraftStatus.PENDING,
        val errorText: String = ""
    ) : AgentCardPayload()

    data class SmartNoteCard(
        val draftId: String = UUID.randomUUID().toString(),
        val noteId: String = "",
        val action: String, // "CREATE", "LIST", "EDIT"
        val title: String,
        val content: String,
        val category: String = "PERSONAL",
        val existingNotes: List<SmartNote> = emptyList(),
        val status: AgentDraftStatus = AgentDraftStatus.PENDING
    ) : AgentCardPayload()

    data class PhoneCallWhatsAppCard(
        val draftId: String = UUID.randomUUID().toString(),
        val actionType: String, // "CALL", "WHATSAPP", "BOTH"
        val queryName: String,
        val matches: List<DeviceContactMatch>,
        val customPhone: String = "",
        val messageText: String = "",
        val needsContactsPermission: Boolean = false,
        val status: AgentDraftStatus = AgentDraftStatus.PENDING
    ) : AgentCardPayload()

    data class CalendarAlarmCard(
        val draftId: String = UUID.randomUUID().toString(),
        val kind: String, // "ALARM", "TIMER", "CALENDAR"
        val title: String,
        val hour: Int = 7,
        val minute: Int = 0,
        val durationSeconds: Int = 300,
        val dateIso: String = "",
        val location: String = "",
        val description: String = "",
        val status: AgentDraftStatus = AgentDraftStatus.PENDING
    ) : AgentCardPayload()

    data class WeatherInfoCard(
        val query: String,
        val forecast: WeatherForecastResult? = null,
        val errorMessage: String = ""
    ) : AgentCardPayload()

    data class MediaLauncherCard(
        val draftId: String = UUID.randomUUID().toString(),
        val targetType: String, // "YOUTUBE", "GOOGLE_PAY", "PHONEPE", "UPI", "CAMERA", "CALCULATOR", "GOOGLE_KEEP"
        val title: String,
        val query: String = "",
        val status: AgentDraftStatus = AgentDraftStatus.PENDING
    ) : AgentCardPayload()

    data class DeviceControlCard(
        val draftId: String = UUID.randomUUID().toString(),
        val controlType: String, // "FLASHLIGHT", "RINGER", "VOLUME", "QUICK_SETTING"
        val actionValue: String,
        val summaryText: String,
        val status: AgentDraftStatus = AgentDraftStatus.PENDING,
        val resultFeedback: String = ""
    ) : AgentCardPayload()
}

data class AgentConversationTurn(
    val role: String, // "user" or "model"
    val text: String
)

data class AgentTurnResult(
    val replyText: String,
    val cards: List<AgentCardPayload>,
    val modelUsed: String,
    val toolCallsExecuted: List<String>
)

/**
 * Completely independent Agentic Brain for the BAGLA PARIVAR "AI Agent" module.
 *
 * - Runs 100% client-side on the Firebase Spark (Free) plan (zero Cloud Functions).
 * - Uses `gemini-3.5-flash-lite` as primary model with smart fallback chain:
 *   `gemini-3.5-flash-lite` -> `gemini-3-flash` -> `gemini-2.5-flash-lite`.
 * - Includes an instant offline/local fallback engine for family database queries
 *   (blood group, village, name, occupation, ID cards, relationships, WhatsApp drafts)
 *   so users immediately get interactive cards even if the Gemini API is unavailable.
 * - Registers native Gemini Function Calling tools exclusive to the AI Agent:
 *   1. `search_members`
 *   2. `find_relationship`
 *   3. `prepare_add_member`
 *   4. `create_family_event`
 *   5. `generate_member_id_card`
 *   6. `draft_whatsapp_message`
 */
class AiAgentService(
    private val httpClient: OkHttpClient = defaultHttpClient
) {

    suspend fun runAgentTurn(
        apiKey: String,
        userMessage: String,
        history: List<AgentConversationTurn>,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false,
        appContext: Context? = null,
        smartNotes: List<SmartNote> = emptyList(),
        gmailAccessToken: String? = null
    ): AgentTurnResult = withContext(Dispatchers.IO) {
        val isGu = language == AppLanguage.GUJARATI

        // If no API key is set, immediately attempt local super-assistant engine before failing
        if (apiKey.isBlank()) {
            tryRunLocalOfflineFallbackAsync(
                userMessage = userMessage,
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = isAdmin,
                appContext = appContext,
                smartNotes = smartNotes,
                gmailAccessToken = gmailAccessToken
            )?.let { return@withContext it }
            throw GeminiApiException(
                httpCode = 401,
                status = "API_KEY_MISSING",
                message = "Gemini API Key is missing."
            )
        }

        val systemInstruction = buildAgentSystemInstruction(members, familyProfiles, language, isAdmin, smartNotes.size, !gmailAccessToken.isNullOrBlank())
        val toolsJson = buildToolDeclarations()

        // Construct multi-turn Gemini contents array (compact history window of last 8 turns)
        val contents = JSONArray()
        history.takeLast(8).forEach { turn ->
            if (turn.text.isNotBlank()) {
                contents.put(
                    JSONObject().apply {
                        put("role", if (turn.role == "model") "model" else "user")
                        put("parts", JSONArray().put(JSONObject().put("text", turn.text.take(900))))
                    }
                )
            }
        }
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
            }
        )

        val collectedCards = mutableListOf<AgentCardPayload>()
        val executedToolNames = mutableListOf<String>()
        var modelUsed = PRIMARY_MODEL
        var finalText = ""

        try {
            // Up to 2 tool-calling rounds per user message
            for (round in 0 until 2) {
                val (responseJson, usedModel) = callGenerateContentWithFallback(
                    apiKey = apiKey,
                    systemInstruction = systemInstruction,
                    contents = contents,
                    tools = toolsJson
                )
                modelUsed = usedModel

                val candidate = responseJson.optJSONArray("candidates")?.optJSONObject(0)
                val modelContent = candidate?.optJSONObject("content")
                val parts = modelContent?.optJSONArray("parts") ?: JSONArray()

                val roundText = StringBuilder()
                val functionCalls = mutableListOf<Pair<String, JSONObject>>()

                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    val txt = part.optString("text", "")
                    if (txt.isNotBlank()) {
                        if (roundText.isNotEmpty()) roundText.append("\n")
                        roundText.append(txt.trim())
                    }
                    val fc = part.optJSONObject("functionCall")
                    if (fc != null) {
                        val fnName = fc.optString("name", "").trim()
                        val fnArgs = fc.optJSONObject("args") ?: JSONObject()
                        if (fnName.isNotEmpty()) {
                            functionCalls.add(fnName to fnArgs)
                        }
                    }
                }

                if (functionCalls.isEmpty()) {
                    finalText = roundText.toString().trim()
                    break
                }

                // Append model's functionCall turn verbatim (preserves Gemini 3 thoughtSignature)
                if (modelContent != null) {
                    contents.put(modelContent)
                }

                // Execute each requested tool locally/async against Firestore data & Android capabilities
                val responseParts = JSONArray()
                for ((toolName, args) in functionCalls) {
                    executedToolNames.add(toolName)
                    val toolOutput = executeTool(
                        toolName = toolName,
                        args = args,
                        members = members,
                        familyProfiles = familyProfiles,
                        language = language,
                        isAdmin = isAdmin,
                        appContext = appContext,
                        smartNotes = smartNotes,
                        gmailAccessToken = gmailAccessToken
                    )
                    toolOutput.card?.let { collectedCards.add(it) }

                    responseParts.put(
                        JSONObject().put(
                            "functionResponse",
                            JSONObject().apply {
                                put("name", toolName)
                                put("response", toolOutput.jsonPayload)
                            }
                        )
                    )
                }

                // Send tool results back to Gemini for a clean, respectful Gujarati/English wrap-up
                contents.put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", responseParts)
                    }
                )
                if (roundText.isNotBlank()) {
                    finalText = roundText.toString().trim()
                }
            }
        } catch (apiOrNetworkErr: Exception) {
            // If tools already produced cards in round 1, return them cleanly instead of failing
            if (collectedCards.isNotEmpty()) {
                return@withContext AgentTurnResult(
                    replyText = buildFallbackSummaryForCards(collectedCards, isGu),
                    cards = collectedCards,
                    modelUsed = modelUsed,
                    toolCallsExecuted = executedToolNames
                )
            }
            // Instant offline/local fallback for family database & device super-assistant queries
            tryRunLocalOfflineFallbackAsync(
                userMessage = userMessage,
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = isAdmin,
                appContext = appContext,
                smartNotes = smartNotes,
                gmailAccessToken = gmailAccessToken
            )?.let { return@withContext it }

            throw apiOrNetworkErr
        }

        if (finalText.isBlank()) {
            finalText = buildFallbackSummaryForCards(collectedCards, isGu)
        }

        AgentTurnResult(
            replyText = finalText,
            cards = collectedCards,
            modelUsed = modelUsed,
            toolCallsExecuted = executedToolNames
        )
    }

    private suspend fun callGenerateContentWithFallback(
        apiKey: String,
        systemInstruction: String,
        contents: JSONArray,
        tools: JSONArray
    ): Pair<JSONObject, String> {
        val requestBody = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put("contents", contents)
            put("tools", tools)
            put(
                "toolConfig",
                JSONObject().put(
                    "functionCallingConfig",
                    JSONObject().put("mode", "AUTO")
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.35)
                    put("maxOutputTokens", 1400)
                }
            )
        }

        var lastError: Exception? = null

        for ((index, modelName) in MODEL_FALLBACK_CHAIN.withIndex()) {
            // Brief retry on transient rate-limit (429/503) for the primary model before stepping down the chain
            val retryDelaysMs = if (index == 0) longArrayOf(1_200L) else longArrayOf()
            var moveToNextModel = false

            for (attempt in 0..retryDelaysMs.size) {
                try {
                    val res = executeSingleCall(apiKey, modelName, requestBody)
                    return res to modelName
                } catch (e: GeminiApiException) {
                    lastError = e
                    if (isAuthFailure(e)) {
                        throw e
                    }
                    if (isModelUnsupportedOrDeprecated(e)) {
                        moveToNextModel = true
                        break
                    }
                    if (isRetryableStatus(e)) {
                        if (attempt < retryDelaysMs.size) {
                            delay(retryDelaysMs[attempt])
                            continue
                        }
                        moveToNextModel = true
                        break
                    }
                    // Any other model-level error: try remaining fallback models before surfacing error
                    moveToNextModel = true
                    break
                }
            }
            if (!moveToNextModel) break
        }

        throw lastError ?: GeminiApiException(
            httpCode = 503,
            status = "UNAVAILABLE",
            message = "All Gemini models in fallback chain failed."
        )
    }

    private fun executeSingleCall(
        apiKey: String,
        modelName: String,
        bodyJson: JSONObject
    ): JSONObject {
        val url = "$BASE_URL/models/$modelName:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsed = runCatching {
                    val err = JSONObject(rawBody).optJSONObject("error")
                    Pair(
                        err?.optString("status").orEmpty().ifBlank { null },
                        err?.optString("message").orEmpty().ifBlank { rawBody.take(240) }
                    )
                }.getOrNull()
                throw GeminiApiException(
                    httpCode = response.code,
                    status = parsed?.first,
                    message = parsed?.second?.ifBlank { "HTTP ${response.code}" } ?: "HTTP ${response.code}"
                )
            }
            return JSONObject(rawBody)
        }
    }

    internal fun isRetryableStatus(err: GeminiApiException): Boolean =
        err.httpCode == 429 || err.httpCode == 503 || err.httpCode == 504 ||
            err.status.equals("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            err.status.equals("UNAVAILABLE", ignoreCase = true)

    internal fun isModelUnsupportedOrDeprecated(err: GeminiApiException): Boolean {
        if (err.httpCode == 404 || err.httpCode == 410) return true
        val msg = err.message.lowercase(Locale.ROOT)
        return msg.contains("no longer available") ||
            msg.contains("deprecated") ||
            msg.contains("not found") ||
            msg.contains("not supported") ||
            msg.contains("is not available") ||
            err.status.equals("NOT_FOUND", ignoreCase = true)
    }

    internal fun isAuthFailure(err: GeminiApiException): Boolean {
        if (err.httpCode == 401) return true
        val msg = err.message.lowercase(Locale.ROOT)
        return err.httpCode == 403 && (
            msg.contains("api key") ||
                msg.contains("permission denied") ||
                err.status.equals("UNAUTHENTICATED", ignoreCase = true)
            )
    }

    private fun buildAgentSystemInstruction(
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false,
        notesCount: Int = 0,
        gmailConnected: Boolean = false
    ): String {
        val villages = members.mapNotNull { it.village.trim().ifBlank { it.city.trim() }.takeIf { v -> v.isNotBlank() } }
            .distinct()
            .take(15)
            .joinToString(", ")
        val bloodGroups = members.map { it.bloodGroup.trim() }
            .filter { it.isNotBlank() && !it.equals("UNKNOWN", ignoreCase = true) }
            .groupingBy { it }
            .eachCount()
            .entries
            .joinToString(", ") { "${it.key}:${it.value}" }
        val today = ContactAndExportHelpers.todayIsoDate()
        val langRule = if (language == AppLanguage.GUJARATI) {
            "Respond warmly and respectfully in natural Gujarati (ગુજરાતી). Use respectful terms like 'જય શ્રી કૃષ્ણ', 'ભાઈ', 'બેન', 'જી'."
        } else {
            "Respond warmly and respectfully in clear English (or Gujarati if the user writes in Gujarati)."
        }

        return buildString {
            appendLine("You are the BAGLA PARIVAR Super-Assistant AI Agent ('સ્માર્ટ પરિવાર સહાયક').")
            appendLine("You manage both Bagla Parivar family data AND real personal Android assistant tasks via your registered tools.")
            appendLine(langRule)
            appendLine("Current date: $today.")
            appendLine("Admin status: ${if (isAdmin) "VERIFIED ADMIN (can prepare bulk updates)" else "REGULAR MEMBER"}. Saved notes: $notesCount. Gmail connected: $gmailConnected.")
            appendLine("Live family database overview: ${members.size} members, ${familyProfiles.size} family profiles.")
            if (villages.isNotBlank()) appendLine("Known villages/cities: $villages.")
            if (bloodGroups.isNotBlank()) appendLine("Available blood groups: $bloodGroups.")
            appendLine("STRICT TOOL RULES:")
            appendLine("1. Family DB: Use `search_members`, `find_relationship`, `prepare_add_member`, `create_family_event`, `generate_member_id_card`, `draft_whatsapp_message`, `prepare_bulk_update_members` as appropriate.")
            appendLine("2. Maps & Navigation: ALWAYS call `maps_and_navigation` for directions, nearby places (hospitals, petrol pumps, ATMs, temples, hotels), or navigating to a member's village/business.")
            appendLine("3. Travel & Bookings: ALWAYS call `travel_and_booking` for trip itineraries, trains (IRCTC), buses (GSRTC/RedBus), flights, hotels, or cabs (Uber/Ola). Include a helpful Gujarati route tip in `routeSummary`.")
            appendLine("4. Gmail: ALWAYS call `summarize_emails` to check/summarize inbox emails, or `compose_email` to prepare an email draft confirmation card (never claim sent until user taps send).")
            appendLine("5. Smart Notes: ALWAYS call `manage_notes` to create, list, or edit personal/family notes.")
            appendLine("6. Call / WhatsApp: ALWAYS call `call_or_whatsapp` when the user asks to call or send a direct WhatsApp message to any family member or phone contact.")
            appendLine("7. Alarms & Calendar: ALWAYS call `calendar_and_alarms` to set alarms, countdown timers, or Google Calendar events.")
            appendLine("8. Live Weather: ALWAYS call `weather_and_info` when asked for weather, temperature, rain, or forecast in any city/village.")
            appendLine("9. Media & Apps: ALWAYS call `media_launcher` to search YouTube/bhajans or open Google Pay, PhonePe, UPI, Camera, Calculator, or Google Keep.")
            appendLine("10. Device Controls: ALWAYS call `control_device` for Flashlight torch, Ringer Silent/Vibrate/Normal, Volume, or Quick Settings (Wi-Fi, Bluetooth, Brightness, Location).")
            appendLine("Keep replies concise (2-4 lines) because interactive UI confirmation cards display the full details and action buttons.")
        }
    }

    private fun buildToolDeclarations(): JSONArray {
        val declarations = JSONArray()

        // 1. search_members
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_SEARCH_MEMBERS)
                put("description", "Search the Bagla Parivar family database by name, village/city, blood group, or occupation/business.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("query", stringProp("Member name, nickname, branch, or general search text"))
                                put("village", stringProp("Village, taluka, or city name (e.g., Tharad, Ranesari, Palanpur, થરાદ, રાણેસરી)"))
                                put("bloodGroup", stringProp("Blood group filter (e.g., O+, B+, A+, AB+, O-, A-, B-, AB-)"))
                                put("occupation", stringProp("Profession, business, or education keyword (e.g., Doctor, Farming, Business, LIC)"))
                            }
                        )
                    }
                )
            }
        )

        // 2. find_relationship
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_FIND_RELATIONSHIP)
                put("description", "Calculate and explain the exact Gujarati family tree relationship between two Bagla Parivar members.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("person1Name", stringProp("First family member's name (Gujarati or English)"))
                                put("person2Name", stringProp("Second family member's name (Gujarati or English)"))
                            }
                        )
                        put("required", JSONArray().put("person1Name").put("person2Name"))
                    }
                )
            }
        )

        // 3. prepare_add_member
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_PREPARE_ADD_MEMBER)
                put("description", "Prepare a structured confirmation card to add a new family member to Firestore. Does NOT save until user taps Confirm.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("fullName", stringProp("Full name of the new member"))
                                put("fatherOrHusbandName", stringProp("Father's or husband's name"))
                                put("village", stringProp("Village or city name"))
                                put("mobile", stringProp("10-digit mobile phone number"))
                                put("bloodGroup", stringProp("Blood group (A+, A-, B+, B-, AB+, AB-, O+, O-, UNKNOWN)"))
                                put("gender", stringProp("Gender: MALE, FEMALE, or OTHER"))
                            }
                        )
                        put("required", JSONArray().put("fullName"))
                    }
                )
            }
        )

        // 4. create_family_event
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_CREATE_FAMILY_EVENT)
                put("description", "Prepare a family event or announcement card for user confirmation before publishing to the Events list.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("title", stringProp("Title of the family event or announcement"))
                                put("eventType", stringProp("One of: EVENT, WEDDING, ENGAGEMENT, GATHERING, RELIGIOUS, BIRTHDAY, ANNIVERSARY, BESNA, SHRADHANJALI, ANNOUNCEMENT"))
                                put("date", stringProp("Event date in YYYY-MM-DD format"))
                                put("village", stringProp("Village, hall, or city location"))
                                put("description", stringProp("Short respectful event details"))
                            }
                        )
                        put("required", JSONArray().put("title"))
                    }
                )
            }
        )

        // 5. generate_member_id_card
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_GENERATE_MEMBER_ID_CARD)
                put("description", "Look up a member and render their downloadable Bagla Parivar Digital ID Card inside the AI Agent workspace.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("memberName", stringProp("Name or Member ID of the family member"))
                            }
                        )
                        put("required", JSONArray().put("memberName"))
                    }
                )
            }
        )

        // 6. draft_whatsapp_message
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_DRAFT_WHATSAPP_MESSAGE)
                put("description", "Draft a respectful Gujarati WhatsApp invitation, greeting, or family announcement with one-tap copy and send buttons.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("occasionType", stringProp("Occasion type: WEDDING, BIRTHDAY, SNEH_MILAN, FESTIVAL, BLOOD_REQUEST, BESNA, INVITATION, GENERAL"))
                                put("recipientName", stringProp("Recipient person or group name (optional)"))
                                put("eventDetails", stringProp("Key details like date, time, venue, or custom message"))
                                put("draftedGujaratiText", stringProp("Complete respectful Gujarati WhatsApp message ready to share, starting with 'જય શ્રી કૃષ્ણ 🙏'"))
                            }
                        )
                        put("required", JSONArray().put("occasionType").put("draftedGujaratiText"))
                    }
                )
            }
        )

        // 7. prepare_bulk_update_members (Admin-only batch WriteBatch confirmation)
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_PREPARE_BULK_UPDATE_MEMBERS)
                put("description", "Prepare an Admin Batch Confirmation Card to atomically update a single allowlisted field across multiple or all family members via Firestore WriteBatch. Does NOT write until the Admin taps Confirm.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("fieldKey", stringProp("One of: village, city, taluka, district, state, country, branchName, currentLocation"))
                                put("newValue", stringProp("New value to set for the field (e.g., રાણેસરી, થરાદ, બનાસકાંઠા, ગુજરાત)"))
                                put("scope", stringProp("EMPTY_ONLY to update only members with a blank value, or ALL to update all members whose current value differs"))
                            }
                        )
                        put("required", JSONArray().put("fieldKey").put("newValue"))
                    }
                )
            }
        )

        // 8. maps_and_navigation
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_MAPS_NAVIGATION)
                put("description", "Open Google Maps turn-by-turn navigation, search nearby places (hospitals, petrol pumps, ATMs, temples, hotels), or navigate to a family member's village/business address.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("destinationOrQuery", stringProp("Place name, address, member name/village, or nearby query like 'Hospital near Palanpur'"))
                                put("mode", stringProp("NAVIGATE for turn-by-turn directions, or SEARCH for nearby places"))
                            }
                        )
                        put("required", JSONArray().put("destinationOrQuery"))
                    }
                )
            }
        )

        // 9. travel_and_booking
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_TRAVEL_BOOKING)
                put("description", "Plan trips (route tips, distance, itinerary) and generate one-tap booking deep-links for IRCTC trains, GSRTC/RedBus buses, Google Flights, Google Hotels, MakeMyTrip, Uber, and Ola.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("origin", stringProp("Starting city or village (optional)"))
                                put("destination", stringProp("Destination city, pilgrimage spot, or address"))
                                put("date", stringProp("Travel date in YYYY-MM-DD format (optional)"))
                                put("travelMode", stringProp("One of: ALL, TRAIN, BUS, FLIGHT, HOTEL, CAB"))
                                put("routeSummary", stringProp("Concise Gujarati/English route guidance, distance, or itinerary tips"))
                            }
                        )
                        put("required", JSONArray().put("destination"))
                    }
                )
            }
        )

        // 10. summarize_emails
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_SUMMARIZE_EMAILS)
                put("description", "Read and summarize the user's recent or unread Gmail inbox messages.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("query", stringProp("Gmail search query, e.g., 'in:inbox', 'is:unread', or sender keyword"))
                            }
                        )
                    }
                )
            }
        )

        // 11. compose_email
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_COMPOSE_EMAIL)
                put("description", "Prepare an editable email confirmation card before sending via Gmail. Never sends automatically until user taps Send.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("to", stringProp("Recipient email address (or member name to look up email)"))
                                put("subject", stringProp("Email subject line"))
                                put("body", stringProp("Respectful email body text"))
                            }
                        )
                        put("required", JSONArray().put("subject").put("body"))
                    }
                )
            }
        )

        // 12. manage_notes
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_MANAGE_NOTES)
                put("description", "Create, list, or edit personal/family Smart Notes stored in cloud & local storage.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("action", stringProp("CREATE, LIST, or EDIT"))
                                put("title", stringProp("Note title"))
                                put("content", stringProp("Note content or text to append"))
                                put("category", stringProp("One of: PERSONAL, FAMILY, TRAVEL, REMINDER, WORK"))
                            }
                        )
                        put("required", JSONArray().put("action"))
                    }
                )
            }
        )

        // 13. call_or_whatsapp
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_CALL_OR_WHATSAPP)
                put("description", "Search both Bagla Parivar Directory and Android Phone Contacts to place a direct phone call or send a WhatsApp message.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("actionType", stringProp("CALL, WHATSAPP, or BOTH"))
                                put("contactQuery", stringProp("Person name or phone number"))
                                put("messageText", stringProp("Optional WhatsApp message text"))
                            }
                        )
                        put("required", JSONArray().put("actionType").put("contactQuery"))
                    }
                )
            }
        )

        // 14. calendar_and_alarms
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_CALENDAR_ALARMS)
                put("description", "Create a native Android alarm, countdown timer, or Google Calendar event.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("kind", stringProp("ALARM, TIMER, or CALENDAR"))
                                put("title", stringProp("Alarm label, timer label, or calendar event title"))
                                put("hour", stringProp("24-hour value 0-23 for ALARM or CALENDAR"))
                                put("minute", stringProp("Minute 0-59 for ALARM or CALENDAR"))
                                put("durationSeconds", stringProp("Duration in seconds for TIMER (e.g., 600 for 10 minutes)"))
                                put("dateIso", stringProp("Date YYYY-MM-DD for CALENDAR events"))
                                put("location", stringProp("Optional venue/location for CALENDAR"))
                                put("description", stringProp("Optional notes/description"))
                            }
                        )
                        put("required", JSONArray().put("kind").put("title"))
                    }
                )
            }
        )

        // 15. weather_and_info
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_WEATHER_INFO)
                put("description", "Fetch real-time live weather temperature, humidity, wind, and rain forecast for any village or city.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("locationQuery", stringProp("City, town, or village name (e.g., Palanpur, Tharad, Ahmedabad)"))
                            }
                        )
                        put("required", JSONArray().put("locationQuery"))
                    }
                )
            }
        )

        // 16. media_launcher
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_MEDIA_LAUNCHER)
                put("description", "Open YouTube video/bhajan search, Google Pay, PhonePe, UPI payment, Camera, Calculator, or Google Keep.")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("targetType", stringProp("YOUTUBE, GOOGLE_PAY, PHONEPE, UPI, CAMERA, CALCULATOR, or GOOGLE_KEEP"))
                                put("query", stringProp("Search query if YOUTUBE (e.g., 'શ્રી કૃષ્ણ ભજન')"))
                                put("title", stringProp("Friendly Gujarati/English display title"))
                            }
                        )
                        put("required", JSONArray().put("targetType"))
                    }
                )
            }
        )

        // 17. control_device
        declarations.put(
            JSONObject().apply {
                put("name", TOOL_CONTROL_DEVICE)
                put("description", "Control phone hardware or open Quick Settings: Flashlight torch (ON/OFF), Ringer mode (SILENT/VIBRATE/NORMAL), Media Volume (UP/DOWN/MAX/MUTE), or Quick Settings (WIFI/BLUETOOTH/BRIGHTNESS/LOCATION/VOLUME).")
                put(
                    "parameters",
                    JSONObject().apply {
                        put("type", "OBJECT")
                        put(
                            "properties",
                            JSONObject().apply {
                                put("controlType", stringProp("FLASHLIGHT, RINGER, VOLUME, or QUICK_SETTING"))
                                put("actionValue", stringProp("ON/OFF for FLASHLIGHT; SILENT/VIBRATE/NORMAL for RINGER; UP/DOWN/MAX/MUTE for VOLUME; WIFI/BLUETOOTH/BRIGHTNESS/LOCATION/VOLUME for QUICK_SETTING"))
                            }
                        )
                        put("required", JSONArray().put("controlType").put("actionValue"))
                    }
                )
            }
        )

        return JSONArray().put(JSONObject().put("functionDeclarations", declarations))
    }

    private fun stringProp(description: String): JSONObject = JSONObject().apply {
        put("type", "STRING")
        put("description", description)
    }

    internal data class ToolExecutionOutput(
        val jsonPayload: JSONObject,
        val card: AgentCardPayload? = null
    )

    internal data class PureToolExecutionOutput(
        val fields: Map<String, Any?>,
        val card: AgentCardPayload? = null
    )

    internal suspend fun executeTool(
        toolName: String,
        args: JSONObject,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false,
        appContext: Context? = null,
        smartNotes: List<SmartNote> = emptyList(),
        gmailAccessToken: String? = null
    ): ToolExecutionOutput {
        val argMap = jsonObjectToStringMap(args)
        if (toolName == TOOL_WEATHER_INFO) {
            val out = execWeatherInfoAsync(argMap, language)
            return ToolExecutionOutput(jsonPayload = mapToJsonObject(out.fields), card = out.card)
        }
        if (toolName == TOOL_SUMMARIZE_EMAILS) {
            val out = execSummarizeEmailsAsync(argMap, gmailAccessToken, language)
            return ToolExecutionOutput(jsonPayload = mapToJsonObject(out.fields), card = out.card)
        }
        val pure = executeLocalToolFromMap(
            toolName = toolName,
            args = argMap,
            members = members,
            familyProfiles = familyProfiles,
            language = language,
            isAdmin = isAdmin,
            appContext = appContext,
            smartNotes = smartNotes
        )
        return ToolExecutionOutput(
            jsonPayload = mapToJsonObject(pure.fields),
            card = pure.card
        )
    }

    internal fun executeLocalTool(
        toolName: String,
        args: JSONObject,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false
    ): ToolExecutionOutput {
        val argMap = jsonObjectToStringMap(args)
        val pure = executeLocalToolFromMap(
            toolName = toolName,
            args = argMap,
            members = members,
            familyProfiles = familyProfiles,
            language = language,
            isAdmin = isAdmin
        )
        return ToolExecutionOutput(
            jsonPayload = mapToJsonObject(pure.fields),
            card = pure.card
        )
    }

    internal fun executeLocalToolFromMap(
        toolName: String,
        args: Map<String, String>,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false,
        appContext: Context? = null,
        smartNotes: List<SmartNote> = emptyList()
    ): PureToolExecutionOutput {
        return when (toolName) {
            TOOL_SEARCH_MEMBERS -> execSearchMembers(args, members, language)
            TOOL_FIND_RELATIONSHIP -> execFindRelationship(args, members, language)
            TOOL_PREPARE_ADD_MEMBER -> execPrepareAddMember(args)
            TOOL_CREATE_FAMILY_EVENT -> execCreateFamilyEvent(args)
            TOOL_GENERATE_MEMBER_ID_CARD -> execGenerateMemberIdCard(args, members, familyProfiles, language)
            TOOL_DRAFT_WHATSAPP_MESSAGE -> execDraftWhatsAppMessage(args, members)
            TOOL_PREPARE_BULK_UPDATE_MEMBERS -> execPrepareBulkUpdateMembers(args, members, isAdmin, language)
            TOOL_MAPS_NAVIGATION -> execMapsNavigation(args, members, language)
            TOOL_TRAVEL_BOOKING -> execTravelBooking(args, language)
            TOOL_SUMMARIZE_EMAILS -> PureToolExecutionOutput(
                fields = mapOf("needsGmailConnect" to true, "query" to args["query"].orEmpty().ifBlank { "in:inbox" }),
                card = AgentCardPayload.EmailSummaryCard(
                    query = args["query"].orEmpty().ifBlank { "in:inbox" },
                    emails = emptyList(),
                    needsGmailConnect = true
                )
            )
            TOOL_COMPOSE_EMAIL -> execComposeEmail(args, members)
            TOOL_MANAGE_NOTES -> execManageNotes(args, smartNotes, language)
            TOOL_CALL_OR_WHATSAPP -> execCallOrWhatsApp(args, members, language, appContext)
            TOOL_CALENDAR_ALARMS -> execCalendarAlarms(args, language)
            TOOL_WEATHER_INFO -> {
                val q = args["locationQuery"].orEmpty().ifBlank { "Palanpur" }
                PureToolExecutionOutput(
                    fields = mapOf("locationQuery" to q, "ready" to true),
                    card = AgentCardPayload.WeatherInfoCard(query = q, forecast = null)
                )
            }
            TOOL_MEDIA_LAUNCHER -> execMediaLauncher(args, language)
            TOOL_CONTROL_DEVICE -> execControlDevice(args, language)
            else -> PureToolExecutionOutput(
                fields = mapOf("error" to "Unknown tool: $toolName")
            )
        }
    }

    private fun jsonObjectToStringMap(obj: JSONObject): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.opt(key)
            if (value != null && value != JSONObject.NULL) {
                result[key] = value.toString()
            }
        }
        return result
    }

    private fun mapToJsonObject(map: Map<String, Any?>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            when (v) {
                null -> obj.put(k, JSONObject.NULL)
                is Map<*, *> -> {
                    @Suppress("UNCHECKED_CAST")
                    obj.put(k, mapToJsonObject(v as Map<String, Any?>))
                }
                is List<*> -> {
                    val arr = JSONArray()
                    v.forEach { item ->
                        when (item) {
                            null -> arr.put(JSONObject.NULL)
                            is Map<*, *> -> {
                                @Suppress("UNCHECKED_CAST")
                                arr.put(mapToJsonObject(item as Map<String, Any?>))
                            }
                            else -> arr.put(item)
                        }
                    }
                    obj.put(k, arr)
                }
                else -> obj.put(k, v)
            }
        }
        return obj
    }

    private fun execSearchMembers(
        args: Map<String, String>,
        members: List<FamilyMember>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val query = args["query"].orEmpty().trim()
        val village = args["village"].orEmpty().trim()
        val bloodGroup = normalizeBloodGroup(args["bloodGroup"].orEmpty())
        val occupation = args["occupation"].orEmpty().trim()

        val matches = searchMembersLocally(
            members = members,
            query = query,
            village = village,
            bloodGroup = bloodGroup,
            occupation = occupation
        )

        val summaryParts = listOfNotNull(
            query.takeIf { it.isNotBlank() },
            village.takeIf { it.isNotBlank() }?.let { "ગામ: $it" },
            bloodGroup.takeIf { it.isNotBlank() && it != "UNKNOWN" }?.let { "બ્લડ: $it" },
            occupation.takeIf { it.isNotBlank() }?.let { "વ્યવસાય: $it" }
        )
        val summary = summaryParts.joinToString(" • ").ifBlank {
            if (language == AppLanguage.GUJARATI) "પરિવાર સભ્ય શોધ" else "Family Member Search"
        }

        val items = matches.take(10).map { m ->
            mapOf(
                "name" to m.displayName(language),
                "englishName" to m.fullName,
                "village" to m.primaryLocation(),
                "bloodGroup" to m.bloodGroup,
                "profession" to m.profession.ifBlank { m.businessName },
                "phone" to m.phone.ifBlank { m.whatsappNumber },
                "memberCode" to MemberIdGenerator.resolveDisplayCode(m)
            )
        }

        return PureToolExecutionOutput(
            fields = mapOf(
                "count" to matches.size,
                "querySummary" to summary,
                "results" to items
            ),
            card = if (matches.isNotEmpty()) {
                AgentCardPayload.MemberSearchResults(
                    querySummary = summary,
                    members = matches.take(12)
                )
            } else null
        )
    }

    private fun execFindRelationship(
        args: Map<String, String>,
        members: List<FamilyMember>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val name1 = args["person1Name"].orEmpty().trim()
        val name2 = args["person2Name"].orEmpty().trim()
        val p1 = findBestMemberMatch(members, name1)
        val p2 = findBestMemberMatch(members, name2)

        if (p1 == null || p2 == null) {
            return PureToolExecutionOutput(
                fields = mapOf(
                    "found" to false,
                    "missingPerson1" to (p1 == null),
                    "missingPerson2" to (p2 == null),
                    "message" to "One or both members were not found in the family directory."
                )
            )
        }

        val result = RelationshipFinder.findRelationship(
            members = members,
            fromId = p1.id,
            toId = p2.id,
            language = language
        )

        return PureToolExecutionOutput(
            fields = mapOf(
                "found" to true,
                "connected" to result.connected,
                "person1" to p1.displayName(language),
                "person2" to p2.displayName(language),
                "gujaratiTitle" to result.gujaratiTitle,
                "englishTitle" to result.englishTitle,
                "gujaratiSentence" to result.gujaratiSentence,
                "englishSentence" to result.englishSentence,
                "path" to result.gujaratiPath,
                "commonAncestor" to result.commonAncestorGu.orEmpty(),
                "etiquette" to result.etiquetteGu
            ),
            card = AgentCardPayload.RelationshipCard(
                person1 = p1,
                person2 = p2,
                result = result
            )
        )
    }

    private fun execPrepareAddMember(args: Map<String, String>): PureToolExecutionOutput {
        val fullName = args["fullName"].orEmpty().trim()
        val fatherOrHusband = args["fatherOrHusbandName"].orEmpty().trim()
        val village = args["village"].orEmpty().trim()
        val mobile = args["mobile"].orEmpty().trim()
        val bloodGroup = normalizeBloodGroup(args["bloodGroup"].orEmpty()).ifBlank { "UNKNOWN" }
        val rawGender = args["gender"].orEmpty().trim().uppercase(Locale.US)
        val gender = when {
            rawGender.startsWith("F") || rawGender.contains("સ્ત્રી") || rawGender.contains("બેન") -> "FEMALE"
            rawGender.startsWith("O") -> "OTHER"
            else -> "MALE"
        }

        val card = AgentCardPayload.PrepareAddMemberCard(
            fullName = fullName,
            fatherOrHusbandName = fatherOrHusband,
            village = village,
            mobile = mobile,
            bloodGroup = bloodGroup,
            gender = gender
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "readyForConfirmation" to true,
                "savedYet" to false,
                "fullName" to fullName,
                "fatherOrHusbandName" to fatherOrHusband,
                "village" to village,
                "mobile" to mobile,
                "bloodGroup" to bloodGroup,
                "gender" to gender
            ),
            card = card
        )
    }

    private fun execCreateFamilyEvent(args: Map<String, String>): PureToolExecutionOutput {
        val title = args["title"].orEmpty().trim()
        val rawType = args["eventType"].orEmpty().ifBlank { "EVENT" }.trim().uppercase(Locale.US)
        val allowedTypes = setOf(
            "EVENT", "BIRTHDAY", "ANNIVERSARY", "WEDDING", "ENGAGEMENT",
            "RELIGIOUS", "GATHERING", "DEATH_ANNIVERSARY", "SHRADHANJALI", "BESNA", "ANNOUNCEMENT"
        )
        val normalizedType = if (rawType in allowedTypes) rawType else "EVENT"
        val date = args["date"].orEmpty().trim().ifBlank { ContactAndExportHelpers.todayIsoDate() }
        val village = args["village"].orEmpty().trim()
        val description = args["description"].orEmpty().trim()

        val card = AgentCardPayload.CreateEventCard(
            title = title,
            eventType = normalizedType,
            date = date,
            village = village,
            description = description
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "readyForConfirmation" to true,
                "publishedYet" to false,
                "title" to title,
                "eventType" to normalizedType,
                "date" to date,
                "village" to village
            ),
            card = card
        )
    }

    private fun execGenerateMemberIdCard(
        args: Map<String, String>,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val targetName = args["memberName"].orEmpty().trim()
        val match = findBestMemberMatch(members, targetName)
            ?: return PureToolExecutionOutput(
                fields = mapOf(
                    "found" to false,
                    "message" to "No family member matched '$targetName'."
                )
            )

        val resolvedMemberCode = MemberIdGenerator.resolveDisplayCode(match)
        val resolvedFamilyCode = BaglaIdSystem.resolveFamilyCodeForMember(match, familyProfiles)
        val spouse = match.spouseId.takeIf { it.isNotBlank() }?.let { sid ->
            members.firstOrNull { it.id == sid }
        } ?: members.firstOrNull { it.spouseId == match.id }

        val card = AgentCardPayload.MemberIdCardWidget(
            member = match,
            memberCode = resolvedMemberCode,
            familyCode = resolvedFamilyCode,
            spouseName = spouse?.displayName(language).orEmpty()
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "found" to true,
                "memberName" to match.displayName(language),
                "memberCode" to resolvedMemberCode,
                "familyCode" to resolvedFamilyCode,
                "village" to match.primaryLocation(),
                "branchName" to match.branchName
            ),
            card = card
        )
    }

    private fun execDraftWhatsAppMessage(
        args: Map<String, String>,
        members: List<FamilyMember>
    ): PureToolExecutionOutput {
        val occasion = args["occasionType"].orEmpty().ifBlank { "GENERAL" }.trim()
        val recipient = args["recipientName"].orEmpty().trim()
        val details = args["eventDetails"].orEmpty().trim()
        val drafted = args["draftedGujaratiText"].orEmpty().trim().ifBlank {
            buildDefaultGujaratiWhatsAppMessage(occasion, recipient, details)
        }
        val matchedRecipient = recipient.takeIf { it.isNotBlank() }?.let { findBestMemberMatch(members, it) }
        val phone = matchedRecipient?.whatsappNumber?.ifBlank { matchedRecipient.phone }.orEmpty()

        val card = AgentCardPayload.WhatsAppDraftCard(
            occasionType = occasion,
            recipientName = recipient,
            recipientPhone = phone,
            messageText = drafted
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "drafted" to true,
                "occasionType" to occasion,
                "recipientName" to recipient,
                "hasPhone" to phone.isNotBlank()
            ),
            card = card
        )
    }

    private fun execPrepareBulkUpdateMembers(
        args: Map<String, String>,
        members: List<FamilyMember>,
        isAdmin: Boolean,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val isGu = language == AppLanguage.GUJARATI
        if (!isAdmin) {
            return PureToolExecutionOutput(
                fields = mapOf(
                    "authorized" to false,
                    "readyForConfirmation" to false,
                    "message" to if (isGu) {
                        "બલ્ક અપડેટ કરવાની પરવાનગી માત્ર અધિકૃત એડમિન માટે છે."
                    } else {
                        "Bulk member updates are restricted to verified family Admins."
                    }
                )
            )
        }

        val normalizedField = normalizeBulkFieldKey(args["fieldKey"].orEmpty())
            ?: return PureToolExecutionOutput(
                fields = mapOf(
                    "authorized" to true,
                    "readyForConfirmation" to false,
                    "message" to "Unsupported field. Allowed fields: village, city, taluka, district, state, country, branchName, currentLocation."
                )
            )
        val maxLen = if (normalizedField == "currentLocation") 140 else 80
        val newValue = args["newValue"].orEmpty().trim().take(maxLen)
        if (newValue.isBlank()) {
            return PureToolExecutionOutput(
                fields = mapOf(
                    "authorized" to true,
                    "readyForConfirmation" to false,
                    "message" to "New value cannot be blank."
                )
            )
        }

        val rawScope = args["scope"].orEmpty().trim().uppercase(Locale.US)
        val scopeFilter = if (rawScope == "EMPTY_ONLY" || rawScope == "EMPTY" || rawScope == "BLANK" || rawScope == "MISSING") {
            "EMPTY_ONLY"
        } else {
            "ALL"
        }

        val targets = members.filter { m ->
            if (m.id.isBlank()) return@filter false
            val currentVal = readBulkFieldValue(m, normalizedField).trim()
            if (scopeFilter == "EMPTY_ONLY") {
                currentVal.isEmpty()
            } else {
                !currentVal.equals(newValue, ignoreCase = true)
            }
        }

        val (labelGu, labelEn) = bulkFieldLabels(normalizedField)
        if (targets.isEmpty()) {
            return PureToolExecutionOutput(
                fields = mapOf(
                    "authorized" to true,
                    "readyForConfirmation" to false,
                    "targetCount" to 0,
                    "fieldKey" to normalizedField,
                    "newValue" to newValue,
                    "message" to if (isGu) {
                        "હાલ કોઈ સભ્યમાં $labelGu '$newValue' અપડેટ કરવાની જરૂર નથી (બધા સભ્યો પહેલેથી અપડેટેડ છે)."
                    } else {
                        "No members need '$labelEn' updated to '$newValue' right now."
                    }
                )
            )
        }

        val card = AgentCardPayload.BulkUpdateMembersCard(
            fieldKey = normalizedField,
            fieldLabelGu = labelGu,
            fieldLabelEn = labelEn,
            newValue = newValue,
            scopeFilter = scopeFilter,
            targetMemberIds = targets.map { it.id },
            previewMemberNames = targets.take(5).map { it.displayName(language) }
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "authorized" to true,
                "readyForConfirmation" to true,
                "updatedYet" to false,
                "fieldKey" to normalizedField,
                "fieldLabelGu" to labelGu,
                "fieldLabelEn" to labelEn,
                "newValue" to newValue,
                "scope" to scopeFilter,
                "targetCount" to targets.size
            ),
            card = card
        )
    }

    private fun normalizeBulkFieldKey(raw: String): String? {
        val cleaned = raw.trim().lowercase(Locale.ROOT)
        return when {
            cleaned == "village" || cleaned.contains("ગામ") || cleaned.contains("gam") -> "village"
            cleaned == "city" || cleaned.contains("શહેર") || cleaned.contains("shaher") -> "city"
            cleaned == "taluka" || cleaned.contains("તાલુક") -> "taluka"
            cleaned == "district" || cleaned.contains("જિલ્લ") || cleaned.contains("jill") -> "district"
            cleaned == "state" || cleaned.contains("રાજ્ય") -> "state"
            cleaned == "country" || cleaned.contains("દેશ") -> "country"
            cleaned == "branchname" || cleaned == "branch" || cleaned.contains("શાખા") -> "branchName"
            cleaned == "currentlocation" || cleaned == "location" || cleaned.contains("સ્થળ") || cleaned.contains("લોકેશન") -> "currentLocation"
            else -> null
        }
    }

    private fun readBulkFieldValue(member: FamilyMember, fieldKey: String): String = when (fieldKey) {
        "village" -> member.village
        "city" -> member.city
        "taluka" -> member.taluka
        "district" -> member.district
        "state" -> member.state
        "country" -> member.country
        "branchName" -> member.branchName
        "currentLocation" -> member.currentLocation
        else -> ""
    }

    private fun bulkFieldLabels(fieldKey: String): Pair<String, String> = when (fieldKey) {
        "village" -> "ગામ" to "Village"
        "city" -> "શહેર" to "City"
        "taluka" -> "તાલુકો" to "Taluka"
        "district" -> "જિલ્લો" to "District"
        "state" -> "રાજ્ય" to "State"
        "country" -> "દેશ" to "Country"
        "branchName" -> "શાખા" to "Branch"
        "currentLocation" -> "હાલનું સ્થળ" to "Current Location"
        else -> fieldKey to fieldKey
    }

    private fun buildDefaultGujaratiWhatsAppMessage(
        occasion: String,
        recipient: String,
        details: String
    ): String = buildString {
        appendLine("જય શ્રી કૃષ્ણ 🙏")
        if (recipient.isNotBlank()) {
            appendLine("આદરણીય $recipient જી,")
        } else {
            appendLine("સમસ્ત બગલા પરિવારના વડીલો અને સ્નેહીજનો,")
        }
        appendLine()
        if (details.isNotBlank()) {
            appendLine(details)
        } else {
            appendLine("બગલા પરિવારના પ્રસંગ ($occasion) નિમિત્તે આપ સૌને હાર્દિક આમંત્રણ / શુભેચ્છાઓ પાઠવીએ છીએ.")
        }
        appendLine()
        append("— બગલા પરિવાર 🌳")
    }

    private fun execMapsNavigation(
        args: Map<String, String>,
        members: List<FamilyMember>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val rawQuery = args["destinationOrQuery"].orEmpty().trim()
        val rawMode = args["mode"].orEmpty().trim().uppercase(Locale.US)
        val mode = if (rawMode == "SEARCH" || rawMode == "NEARBY") "SEARCH" else "NAVIGATE"

        // If query references a Bagla Parivar member without explicit street address, enrich with saved village/business location
        val matchedMember = findBestMemberMatch(members, rawQuery)
        val resolvedDestination = if (matchedMember != null && matchedMember.primaryLocation().isNotBlank()) {
            val loc = matchedMember.address.ifBlank { matchedMember.primaryLocation() }
            if (rawQuery.contains(loc, ignoreCase = true)) rawQuery else "$loc (${matchedMember.displayName(language)})"
        } else {
            rawQuery.ifBlank { "Ranesari, Gujarat" }
        }
        val uriPreview = if (mode == "SEARCH") {
            PersonalAssistantHelpers.buildMapsSearchUri(resolvedDestination)
        } else {
            PersonalAssistantHelpers.buildMapsNavigationUri(resolvedDestination)
        }
        val subtitle = if (matchedMember != null) {
            matchedMember.respectfulDisplayName(language) + " • " + matchedMember.primaryLocation()
        } else {
            if (mode == "SEARCH") {
                if (language == AppLanguage.GUJARATI) "Google Maps પર નજીકના સ્થળોની શોધ" else "Google Maps Nearby Search"
            } else {
                if (language == AppLanguage.GUJARATI) "Google Maps ટર્ન-બાય-ટર્ન નેવિગેશન" else "Google Maps Turn-by-Turn Navigation"
            }
        }
        val card = AgentCardPayload.MapsNavigationCard(
            destinationOrQuery = resolvedDestination,
            mode = mode,
            subtitle = subtitle
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "ready" to true,
                "destinationOrQuery" to resolvedDestination,
                "mode" to mode,
                "mapsUri" to uriPreview
            ),
            card = card
        )
    }

    private fun execTravelBooking(
        args: Map<String, String>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val isGu = language == AppLanguage.GUJARATI
        val origin = args["origin"].orEmpty().trim()
        val destination = args["destination"].orEmpty().trim().ifBlank { "Ambaji" }
        val date = args["date"].orEmpty().trim()
        val travelMode = args["travelMode"].orEmpty().trim().uppercase(Locale.US).ifBlank { "ALL" }
        val routeSummary = args["routeSummary"].orEmpty().trim().ifBlank {
            if (isGu) {
                val route = listOf(origin, destination).filter { it.isNotBlank() }.joinToString(" ➔ ")
                "$route માટે ટ્રેન (IRCTC), બસ (GSRTC / RedBus), ફ્લાઇટ, હોટેલ અને કેબ બુકિંગ વિકલ્પો તૈયાર છે."
            } else {
                val route = listOf(origin, destination).filter { it.isNotBlank() }.joinToString(" -> ")
                "Booking links ready for $route across IRCTC, GSRTC, RedBus, Flights, Hotels, and Cabs."
            }
        }
        val options = PersonalAssistantHelpers.buildBookingOptions(
            origin = origin,
            destination = destination,
            date = date,
            travelMode = travelMode
        )
        val card = AgentCardPayload.TravelBookingCard(
            origin = origin,
            destination = destination,
            date = date,
            travelMode = travelMode,
            routeSummary = routeSummary,
            bookingOptions = options
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "ready" to true,
                "origin" to origin,
                "destination" to destination,
                "date" to date,
                "travelMode" to travelMode,
                "optionCount" to options.size
            ),
            card = card
        )
    }

    private suspend fun execSummarizeEmailsAsync(
        args: Map<String, String>,
        gmailAccessToken: String?,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val isGu = language == AppLanguage.GUJARATI
        val query = args["query"].orEmpty().trim().ifBlank { "in:inbox" }
        if (gmailAccessToken.isNullOrBlank()) {
            return PureToolExecutionOutput(
                fields = mapOf(
                    "needsGmailConnect" to true,
                    "query" to query,
                    "message" to if (isGu) {
                        "Gmail ઈમેલ્સ વાંચવા માટે કૃપા કરીને કાર્ડ પર 'Gmail કનેક્ટ કરો' ટેપ કરો."
                    } else {
                        "Tap 'Connect Gmail' on the card to authorize Gmail access."
                    }
                ),
                card = AgentCardPayload.EmailSummaryCard(
                    query = query,
                    emails = emptyList(),
                    needsGmailConnect = true
                )
            )
        }
        val res = GmailAssistantClient.fetchRecentEmails(accessToken = gmailAccessToken, query = query, maxResults = 6)
        return res.fold(
            onSuccess = { list ->
                PureToolExecutionOutput(
                    fields = mapOf(
                        "needsGmailConnect" to false,
                        "count" to list.size,
                        "emails" to list.map {
                            mapOf("from" to it.from, "subject" to it.subject, "snippet" to it.snippet, "unread" to it.isUnread)
                        }
                    ),
                    card = AgentCardPayload.EmailSummaryCard(
                        query = query,
                        emails = list,
                        needsGmailConnect = false
                    )
                )
            },
            onFailure = { err ->
                val isAuthErr = err.message.orEmpty().contains("401") || err.message.orEmpty().contains("403")
                PureToolExecutionOutput(
                    fields = mapOf(
                        "needsGmailConnect" to isAuthErr,
                        "error" to (err.localizedMessage ?: "Gmail fetch failed")
                    ),
                    card = AgentCardPayload.EmailSummaryCard(
                        query = query,
                        emails = emptyList(),
                        needsGmailConnect = isAuthErr,
                        errorText = err.localizedMessage ?: "Gmail error"
                    )
                )
            }
        )
    }

    private fun execComposeEmail(
        args: Map<String, String>,
        members: List<FamilyMember>
    ): PureToolExecutionOutput {
        val rawTo = args["to"].orEmpty().trim()
        val resolvedTo = if (rawTo.contains("@")) {
            rawTo
        } else {
            findBestMemberMatch(members, rawTo)?.email?.takeIf { it.isNotBlank() } ?: rawTo
        }
        val subject = args["subject"].orEmpty().trim().ifBlank { "બગલા પરિવાર સંદેશ" }
        val body = args["body"].orEmpty().trim().ifBlank { "જય શ્રી કૃષ્ણ 🙏\n\n" }
        val card = AgentCardPayload.ComposeEmailConfirmationCard(
            to = resolvedTo,
            subject = subject,
            body = body
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "readyForConfirmation" to true,
                "sentYet" to false,
                "to" to resolvedTo,
                "subject" to subject
            ),
            card = card
        )
    }

    private fun execManageNotes(
        args: Map<String, String>,
        smartNotes: List<SmartNote>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val rawAction = args["action"].orEmpty().trim().uppercase(Locale.US)
        val action = when {
            rawAction == "LIST" || rawAction == "READ" || rawAction == "SHOW" -> "LIST"
            rawAction == "EDIT" || rawAction == "APPEND" || rawAction == "UPDATE" -> "EDIT"
            else -> "CREATE"
        }
        val title = args["title"].orEmpty().trim()
        val content = args["content"].orEmpty().trim()
        val rawCat = args["category"].orEmpty().trim().uppercase(Locale.US)
        val category = if (rawCat in setOf("PERSONAL", "FAMILY", "TRAVEL", "REMINDER", "WORK")) rawCat else "PERSONAL"

        val matchedExisting = if (action == "EDIT" && title.isNotBlank()) {
            smartNotes.firstOrNull {
                it.title.equals(title, ignoreCase = true) || it.title.contains(title, ignoreCase = true)
            }
        } else null

        val mergedContent = if (matchedExisting != null && content.isNotBlank()) {
            if (matchedExisting.content.isBlank()) content else "${matchedExisting.content.trim()}\n$content"
        } else {
            content
        }

        val card = AgentCardPayload.SmartNoteCard(
            noteId = matchedExisting?.id.orEmpty(),
            action = action,
            title = matchedExisting?.title ?: title.ifBlank {
                if (language == AppLanguage.GUJARATI) "નવી નોંધ" else "New Note"
            },
            content = mergedContent,
            category = matchedExisting?.category ?: category,
            existingNotes = smartNotes.take(8)
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "action" to action,
                "savedCount" to smartNotes.size,
                "title" to card.title
            ),
            card = card
        )
    }

    private fun execCallOrWhatsApp(
        args: Map<String, String>,
        members: List<FamilyMember>,
        language: AppLanguage,
        appContext: Context?
    ): PureToolExecutionOutput {
        val rawAction = args["actionType"].orEmpty().trim().uppercase(Locale.US)
        val actionType = when (rawAction) {
            "WHATSAPP", "WA" -> "WHATSAPP"
            "BOTH" -> "BOTH"
            else -> "CALL"
        }
        val queryName = args["contactQuery"].orEmpty().trim()
        val messageText = args["messageText"].orEmpty().trim().ifBlank {
            if (language == AppLanguage.GUJARATI) "જય શ્રી કૃષ્ણ 🙏" else "Jai Shri Krishna 🙏"
        }
        val digitsOnly = queryName.filter { it.isDigit() }
        val customPhone = if (digitsOnly.length >= 7) queryName else ""
        val hasPerm = appContext?.let { PersonalAssistantHelpers.hasContactsPermission(it) } ?: false

        val matches = if (customPhone.isNotBlank()) {
            listOf(DeviceContactMatch(name = queryName, phone = customPhone, source = "FAMILY"))
        } else {
            PersonalAssistantHelpers.resolveContactsCombined(
                context = appContext,
                query = queryName,
                familyMembers = members,
                language = language
            )
        }
        val card = AgentCardPayload.PhoneCallWhatsAppCard(
            actionType = actionType,
            queryName = queryName,
            matches = matches,
            customPhone = customPhone,
            messageText = messageText,
            needsContactsPermission = !hasPerm && customPhone.isBlank()
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "actionType" to actionType,
                "queryName" to queryName,
                "matchCount" to matches.size,
                "needsContactsPermission" to card.needsContactsPermission
            ),
            card = card
        )
    }

    private fun execCalendarAlarms(
        args: Map<String, String>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val rawKind = args["kind"].orEmpty().trim().uppercase(Locale.US)
        val kind = when (rawKind) {
            "TIMER", "COUNTDOWN" -> "TIMER"
            "CALENDAR", "EVENT", "REMINDER" -> "CALENDAR"
            else -> "ALARM"
        }
        val title = args["title"].orEmpty().trim().ifBlank {
            when (kind) {
                "TIMER" -> if (language == AppLanguage.GUJARATI) "ટાઇમર" else "Timer"
                "CALENDAR" -> if (language == AppLanguage.GUJARATI) "કેલેન્ડર રિમાઇન્ડર" else "Calendar Reminder"
                else -> if (language == AppLanguage.GUJARATI) "સવારનું એલાર્મ" else "Alarm"
            }
        }
        val hour = args["hour"]?.toIntOrNull()?.coerceIn(0, 23) ?: 7
        val minute = args["minute"]?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val durationSeconds = args["durationSeconds"]?.toIntOrNull()?.coerceAtLeast(5) ?: 300
        val dateIso = args["dateIso"].orEmpty().trim().ifBlank { ContactAndExportHelpers.todayIsoDate() }
        val location = args["location"].orEmpty().trim()
        val description = args["description"].orEmpty().trim()

        val card = AgentCardPayload.CalendarAlarmCard(
            kind = kind,
            title = title,
            hour = hour,
            minute = minute,
            durationSeconds = durationSeconds,
            dateIso = dateIso,
            location = location,
            description = description
        )
        return PureToolExecutionOutput(
            fields = mapOf(
                "kind" to kind,
                "title" to title,
                "hour" to hour,
                "minute" to minute,
                "durationSeconds" to durationSeconds,
                "dateIso" to dateIso
            ),
            card = card
        )
    }

    private suspend fun execWeatherInfoAsync(
        args: Map<String, String>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val isGu = language == AppLanguage.GUJARATI
        val query = args["locationQuery"].orEmpty().trim().ifBlank { "Palanpur" }
        val res = PersonalAssistantHelpers.fetchLiveWeather(query)
        return res.fold(
            onSuccess = { forecast ->
                PureToolExecutionOutput(
                    fields = mapOf(
                        "found" to true,
                        "location" to forecast.locationDisplay,
                        "temperatureC" to forecast.temperatureC,
                        "feelsLikeC" to forecast.feelsLikeC,
                        "humidityPercent" to forecast.humidityPercent,
                        "windKmh" to forecast.windKmh,
                        "conditionEn" to forecast.conditionEn,
                        "conditionGu" to forecast.conditionGu,
                        "rainChancePercent" to (forecast.rainChancePercent ?: 0)
                    ),
                    card = AgentCardPayload.WeatherInfoCard(
                        query = query,
                        forecast = forecast
                    )
                )
            },
            onFailure = { err ->
                PureToolExecutionOutput(
                    fields = mapOf(
                        "found" to false,
                        "locationQuery" to query,
                        "error" to (err.localizedMessage ?: "Weather lookup failed")
                    ),
                    card = AgentCardPayload.WeatherInfoCard(
                        query = query,
                        forecast = null,
                        errorMessage = if (isGu) {
                            "'$query' નું હવામાન મેળવી શકાયું નહીં. કૃપા કરીને શહેરનું નામ તપાસો."
                        } else {
                            "Could not fetch live weather for '$query'. Please check the city name."
                        }
                    )
                )
            }
        )
    }

    private fun execMediaLauncher(
        args: Map<String, String>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val isGu = language == AppLanguage.GUJARATI
        val rawTarget = args["targetType"].orEmpty().trim().uppercase(Locale.US)
        val targetType = when (rawTarget) {
            "GOOGLE_PAY", "GPAY" -> "GOOGLE_PAY"
            "PHONEPE" -> "PHONEPE"
            "UPI" -> "UPI"
            "CAMERA" -> "CAMERA"
            "CALCULATOR" -> "CALCULATOR"
            "GOOGLE_KEEP", "KEEP" -> "GOOGLE_KEEP"
            else -> "YOUTUBE"
        }
        val query = args["query"].orEmpty().trim()
        val defaultTitle = when (targetType) {
            "YOUTUBE" -> if (isGu) "YouTube પર જુઓ: ${query.ifBlank { "શ્રી કૃષ્ણ ભજન" }}" else "Watch on YouTube: ${query.ifBlank { "Krishna Bhajan" }}"
            "GOOGLE_PAY" -> if (isGu) "Google Pay ખોલો" else "Open Google Pay"
            "PHONEPE" -> if (isGu) "PhonePe ખોલો" else "Open PhonePe"
            "UPI" -> if (isGu) "UPI પેમેન્ટ એપ ખોલો" else "Open UPI Payment"
            "CAMERA" -> if (isGu) "કેમેરા ખોલો" else "Open Camera"
            "CALCULATOR" -> if (isGu) "કેલ્ક્યુલેટર ખોલો" else "Open Calculator"
            "GOOGLE_KEEP" -> if (isGu) "Google Keep નોટ્સ ખોલો" else "Open Google Keep"
            else -> targetType
        }
        val title = args["title"].orEmpty().trim().ifBlank { defaultTitle }
        val card = AgentCardPayload.MediaLauncherCard(
            targetType = targetType,
            title = title,
            query = query
        )
        return PureToolExecutionOutput(
            fields = mapOf("targetType" to targetType, "title" to title, "query" to query),
            card = card
        )
    }

    private fun execControlDevice(
        args: Map<String, String>,
        language: AppLanguage
    ): PureToolExecutionOutput {
        val isGu = language == AppLanguage.GUJARATI
        val controlType = args["controlType"].orEmpty().trim().uppercase(Locale.US).ifBlank { "QUICK_SETTING" }
        val actionValue = args["actionValue"].orEmpty().trim().uppercase(Locale.US).ifBlank { "WIFI" }
        val summaryText = when (controlType) {
            "FLASHLIGHT" -> if (actionValue == "OFF") {
                if (isGu) "ફોનની ટોર્ચ (ફ્લેશલાઇટ) બંધ કરો" else "Turn OFF phone Flashlight"
            } else {
                if (isGu) "ફોનની ટોર્ચ (ફ્લેશલાઇટ) ચાલુ કરો" else "Turn ON phone Flashlight"
            }
            "RINGER" -> when (actionValue) {
                "SILENT", "MUTE" -> if (isGu) "ફોન સાયલન્ટ મોડ પર મૂકો" else "Set phone to Silent mode"
                "VIBRATE" -> if (isGu) "ફોન વાઇબ્રેટ મોડ પર મૂકો" else "Set phone to Vibrate mode"
                else -> if (isGu) "ફોન રિંગર (Normal) મોડ ચાલુ કરો" else "Set phone ringer to Normal"
            }
            "VOLUME" -> when (actionValue) {
                "UP", "LOUDER" -> if (isGu) "મીડિયા વોલ્યુમ વધારો" else "Increase media volume"
                "DOWN", "LOWER" -> if (isGu) "મીડિયા વોલ્યુમ ઘટાડો" else "Decrease media volume"
                "MAX", "FULL" -> if (isGu) "મીડિયા વોલ્યુમ ફૂલ (100%) કરો" else "Set volume to Max"
                else -> if (isGu) "વોલ્યુમ નિયંત્રણ" else "Adjust media volume"
            }
            else -> when (actionValue) {
                "WIFI" -> if (isGu) "Wi-Fi ક્વિક સેટિંગ્સ ખોલો" else "Open Wi-Fi Settings"
                "BLUETOOTH" -> if (isGu) "Bluetooth સેટિંગ્સ ખોલો" else "Open Bluetooth Settings"
                "BRIGHTNESS" -> if (isGu) "ડિસ્પ્લે અને બ્રાઇટનેસ સેટિંગ્સ ખોલો" else "Open Brightness Settings"
                "LOCATION" -> if (isGu) "લોકેશન (GPS) સેટિંગ્સ ખોલો" else "Open Location Settings"
                else -> if (isGu) "વોલ્યુમ અને સાઉન્ડ પેનલ ખોલો" else "Open Sound & Volume Panel"
            }
        }
        val card = AgentCardPayload.DeviceControlCard(
            controlType = controlType,
            actionValue = actionValue,
            summaryText = summaryText
        )
        return PureToolExecutionOutput(
            fields = mapOf("controlType" to controlType, "actionValue" to actionValue, "summaryText" to summaryText),
            card = card
        )
    }

    private fun buildFallbackSummaryForCards(cards: List<AgentCardPayload>, isGu: Boolean): String {
        val first = cards.firstOrNull()
        return when (first) {
            is AgentCardPayload.MemberSearchResults -> if (isGu) {
                "તમારી શોધ મુજબ કુલ ${first.members.size} સભ્ય(ઓ) મળ્યા છે. નીચેથી સીધો કૉલ અથવા WhatsApp કરી શકો છો."
            } else {
                "Found ${first.members.size} matching family member(s) below with direct Call and WhatsApp actions."
            }
            is AgentCardPayload.RelationshipCard -> if (isGu) {
                first.result.gujaratiSentence.ifBlank { first.result.gujaratiTitle }
            } else {
                first.result.englishSentence.ifBlank { first.result.englishTitle }
            }
            is AgentCardPayload.PrepareAddMemberCard -> if (isGu) {
                "નવા સભ્યની વિગતો તૈયાર છે. કૃપા કરીને ચકાસીને નીચે 'સેવ કરો' બટન દબાવો."
            } else {
                "Member details are ready for review. Please verify and tap 'Save' below."
            }
            is AgentCardPayload.CreateEventCard -> if (isGu) {
                "પ્રસંગની જાહેરાત તૈયાર છે. પ્રસંગોની યાદીમાં ઉમેરવા માટે 'પ્રકાશિત કરો' દબાવો."
            } else {
                "Event announcement is ready. Tap 'Publish' below to add it to Family Events."
            }
            is AgentCardPayload.MemberIdCardWidget -> if (isGu) {
                "${first.member.displayName(AppLanguage.GUJARATI)} નું ડિજિટલ બગલા પરિવાર ID કાર્ડ તૈયાર છે."
            } else {
                "Digital Bagla Parivar ID Card for ${first.member.displayName(AppLanguage.ENGLISH)} is ready."
            }
            is AgentCardPayload.WhatsAppDraftCard -> if (isGu) {
                "તમારો આદરપૂર્વકનો ગુજરાતી WhatsApp મેસેજ તૈયાર છે. એક જ ટૅપમાં કોપી અથવા મોકલી શકો છો."
            } else {
                "Your respectful Gujarati WhatsApp message is ready to copy or send."
            }
            is AgentCardPayload.BulkUpdateMembersCard -> if (isGu) {
                "${first.targetMemberIds.size} સભ્યોમાં ${first.fieldLabelGu} '${first.newValue}' અપડેટ કરવાનું કાર્ડ તૈયાર છે. કૃપા કરીને નીચે કન્ફર્મ કરો."
            } else {
                "Ready to update ${first.fieldLabelEn} to '${first.newValue}' for ${first.targetMemberIds.size} member(s). Tap Confirm below to proceed."
            }
            is AgentCardPayload.MapsNavigationCard -> if (isGu) {
                "'${first.destinationOrQuery}' માટે Google Maps તૈયાર છે. નીચેના બટન પર ટેપ કરો."
            } else {
                "Google Maps is ready for '${first.destinationOrQuery}'. Tap below to launch."
            }
            is AgentCardPayload.TravelBookingCard -> first.routeSummary
            is AgentCardPayload.EmailSummaryCard -> when {
                first.needsGmailConnect -> if (isGu) {
                    "તમારા Gmail ઈમેલ્સ જોવા માટે નીચે 'Gmail કનેક્ટ કરો' ટેપ કરો."
                } else {
                    "Tap 'Connect Gmail' below to view and summarize your recent emails."
                }
                first.emails.isEmpty() -> if (isGu) {
                    "તમારા Gmail ઇનબોક્સમાં હાલ કોઈ મેચિંગ ઈમેલ મળ્યા નથી."
                } else {
                    "No matching emails found in your Gmail inbox."
                }
                else -> if (isGu) {
                    "તમારા તાજેતરના ${first.emails.size} Gmail ઈમેલ્સનો સારાંશ નીચે મુજબ છે:"
                } else {
                    "Here is a summary of your ${first.emails.size} recent Gmail message(s):"
                }
            }
            is AgentCardPayload.ComposeEmailConfirmationCard -> if (isGu) {
                "તમારો ઈમેલ ડ્રાફ્ટ તૈયાર છે. વિગતો ચકાસીને '✅ ઈમેલ મોકલો' ટેપ કરો."
            } else {
                "Your email draft is ready. Review and tap 'Send Email' below."
            }
            is AgentCardPayload.SmartNoteCard -> if (isGu) {
                if (first.action == "LIST") {
                    "તમારી સાચવેલી નોંધો (${first.existingNotes.size}) નીચે મુજબ છે."
                } else {
                    "તમારી નોંધ '${first.title}' તૈયાર છે — સેવ કરવા '✅ નોંધ સેવ કરો' ટેપ કરો."
                }
            } else {
                if (first.action == "LIST") {
                    "Here are your ${first.existingNotes.size} saved Smart Note(s)."
                } else {
                    "Note '${first.title}' is ready — tap 'Save Note' below."
                }
            }
            is AgentCardPayload.PhoneCallWhatsAppCard -> if (isGu) {
                "'${first.queryName}' માટે સંપર્ક કાર્ડ તૈયાર છે. નીચેથી સીધો કૉલ અથવા WhatsApp કરો."
            } else {
                "Contact action card for '${first.queryName}' is ready below."
            }
            is AgentCardPayload.CalendarAlarmCard -> if (isGu) {
                "'${first.title}' સેટ કરવા માટે નીચે '✅ કન્ફર્મ / આગળ વધો' ટેપ કરો."
            } else {
                "Tap confirm below to set '${first.title}'."
            }
            is AgentCardPayload.WeatherInfoCard -> {
                val f = first.forecast
                if (f != null) {
                    if (isGu) {
                        "🌤️ ${f.locationDisplay}: હાલ ${f.temperatureC}°C (${f.conditionGu}), ભેજ ${f.humidityPercent}%."
                    } else {
                        "🌤️ ${f.locationDisplay}: ${f.temperatureC}°C (${f.conditionEn}), Humidity ${f.humidityPercent}%."
                    }
                } else {
                    first.errorMessage.ifBlank {
                        if (isGu) "'${first.query}' નું હવામાન ચકાસો." else "Weather for '${first.query}'."
                    }
                }
            }
            is AgentCardPayload.MediaLauncherCard -> if (isGu) {
                "'${first.title}' ખોલવા માટે નીચેના બટન પર ટેપ કરો."
            } else {
                "Tap below to launch '${first.title}'."
            }
            is AgentCardPayload.DeviceControlCard -> first.summaryText
            null -> if (isGu) {
                "જય શ્રી કૃષ્ણ! હું તમારી કેવી મદદ કરી શકું?"
            } else {
                "Jai Shri Krishna! How can I help your family today?"
            }
        }
    }

    /**
     * Async super-assistant fallback that resolves live Weather (Open-Meteo) & Gmail Inbox queries
     * in addition to all pure offline family & device commands.
     */
    suspend fun tryRunLocalOfflineFallbackAsync(
        userMessage: String,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false,
        appContext: Context? = null,
        smartNotes: List<SmartNote> = emptyList(),
        gmailAccessToken: String? = null
    ): AgentTurnResult? {
        val base = tryRunLocalOfflineFallback(
            userMessage = userMessage,
            members = members,
            familyProfiles = familyProfiles,
            language = language,
            isAdmin = isAdmin,
            appContext = appContext,
            smartNotes = smartNotes
        ) ?: return null

        val isGu = language == AppLanguage.GUJARATI
        val upgradedCards = base.cards.map { card ->
            when (card) {
                is AgentCardPayload.WeatherInfoCard -> {
                    if (card.forecast == null) {
                        execWeatherInfoAsync(mapOf("locationQuery" to card.query), language).card ?: card
                    } else card
                }
                is AgentCardPayload.EmailSummaryCard -> {
                    execSummarizeEmailsAsync(mapOf("query" to card.query), gmailAccessToken, language).card ?: card
                }
                else -> card
            }
        }
        return base.copy(
            cards = upgradedCards,
            replyText = if (upgradedCards != base.cards) buildFallbackSummaryForCards(upgradedCards, isGu) else base.replyText
        )
    }

    /**
     * Instant offline/local fallback engine for direct family database queries & personal assistant intents.
     * Ensures blood group searches, village/name/occupation lookups, ID cards,
     * relationship calculations, WhatsApp drafts, Admin bulk updates, Maps, Travel,
     * Notes, Contacts, Alarms, Weather, Media, and Device Controls work reliably even offline.
     */
    fun tryRunLocalOfflineFallback(
        userMessage: String,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false,
        appContext: Context? = null,
        smartNotes: List<SmartNote> = emptyList()
    ): AgentTurnResult? {
        val raw = userMessage.trim()
        if (raw.isEmpty()) return null
        val lower = raw.lowercase(Locale.ROOT)
        val latLower = GujaratiTransliterator.transliterateToEnglish(raw).lowercase(Locale.ROOT)
        val isGu = language == AppLanguage.GUJARATI

        // 0. Bulk member field update request (Admin-gated Batch Confirmation Card)
        parseLocalBulkUpdateIntent(raw)?.let { (fieldKey, newValue, scopeFilter) ->
            if (!isAdmin) {
                return AgentTurnResult(
                    replyText = if (isGu) {
                        "બલ્ક અપડેટ કરવાની પરવાનગી માત્ર અધિકૃત એડમિન માટે છે."
                    } else {
                        "Bulk member updates are restricted to verified family Admins."
                    },
                    cards = emptyList(),
                    modelUsed = LOCAL_OFFLINE_MODEL,
                    toolCallsExecuted = listOf(TOOL_PREPARE_BULK_UPDATE_MEMBERS)
                )
            }
            val out = executeLocalToolFromMap(
                toolName = TOOL_PREPARE_BULK_UPDATE_MEMBERS,
                args = mapOf(
                    "fieldKey" to fieldKey,
                    "newValue" to newValue,
                    "scope" to scopeFilter
                ),
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = true
            )
            val cards = listOfNotNull(out.card)
            val reply = if (cards.isNotEmpty()) {
                buildFallbackSummaryForCards(cards, isGu)
            } else {
                out.fields["message"]?.toString().orEmpty().ifBlank {
                    if (isGu) "કોઈ સભ્ય અપડેટ માટે બાકી નથી." else "No members require this update."
                }
            }
            return AgentTurnResult(
                replyText = reply,
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_PREPARE_BULK_UPDATE_MEMBERS)
            )
        }

        // 1. Relationship lookup (when query asks about relation & mentions 2 distinct members)
        val asksRelation = lower.contains("સંબંધ") || lower.contains("relation") ||
            lower.contains("rishta") || lower.contains("સગાઈ") || lower.contains("શું થાય") ||
            latLower.contains("sambandh")
        if (asksRelation && members.size >= 2) {
            val matched = findMentionedMembersInText(raw, members)
            if (matched.size >= 2) {
                val out = executeLocalToolFromMap(
                    toolName = TOOL_FIND_RELATIONSHIP,
                    args = mapOf(
                        "person1Name" to matched[0].fullName.ifBlank { matched[0].gujaratiName },
                        "person2Name" to matched[1].fullName.ifBlank { matched[1].gujaratiName }
                    ),
                    members = members,
                    familyProfiles = familyProfiles,
                    language = language
                )
                val cards = listOfNotNull(out.card)
                if (cards.isNotEmpty()) {
                    return AgentTurnResult(
                        replyText = buildFallbackSummaryForCards(cards, isGu),
                        cards = cards,
                        modelUsed = LOCAL_OFFLINE_MODEL,
                        toolCallsExecuted = listOf(TOOL_FIND_RELATIONSHIP)
                    )
                }
            }
        }

        // 2. Digital Member ID Card request
        val asksIdCard = lower.contains("id card") || lower.contains("id કાર્ડ") ||
            lower.contains("આઈડી") || lower.contains("આઇડી") ||
            lower.contains("ઓળખપત્ર") || lower.contains("bpm-")
        if (asksIdCard) {
            val matched = findMentionedMembersInText(raw, members).firstOrNull()
            if (matched != null) {
                val out = executeLocalToolFromMap(
                    toolName = TOOL_GENERATE_MEMBER_ID_CARD,
                    args = mapOf("memberName" to matched.fullName.ifBlank { matched.gujaratiName }),
                    members = members,
                    familyProfiles = familyProfiles,
                    language = language
                )
                val cards = listOfNotNull(out.card)
                if (cards.isNotEmpty()) {
                    return AgentTurnResult(
                        replyText = buildFallbackSummaryForCards(cards, isGu),
                        cards = cards,
                        modelUsed = LOCAL_OFFLINE_MODEL,
                        toolCallsExecuted = listOf(TOOL_GENERATE_MEMBER_ID_CARD)
                    )
                }
            }
        }

        // 2b. Device hardware & quick settings control (Torch, Silent/Vibrate, Volume, Wi-Fi/Bluetooth/Brightness/Location)
        detectLocalDeviceControlIntent(lower)?.let { (controlType, actionValue) ->
            val out = executeLocalToolFromMap(
                toolName = TOOL_CONTROL_DEVICE,
                args = mapOf("controlType" to controlType, "actionValue" to actionValue),
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = isAdmin,
                appContext = appContext,
                smartNotes = smartNotes
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_CONTROL_DEVICE)
            )
        }

        // 2c. Alarm, Timer, or Google Calendar event
        detectLocalCalendarAlarmIntent(raw, lower)?.let { args ->
            val out = executeLocalToolFromMap(
                toolName = TOOL_CALENDAR_ALARMS,
                args = args,
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = isAdmin,
                appContext = appContext,
                smartNotes = smartNotes
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_CALENDAR_ALARMS)
            )
        }

        // 2d. Gmail Summarize / Compose
        val asksEmail = lower.contains("gmail") || lower.contains("email") ||
            lower.contains("e-mail") || lower.contains("ઈમેલ") || lower.contains("ઇમેઇલ") ||
            lower.contains("મેઈલ") || lower.contains("ઇનબોક્સ") || lower.contains("inbox")
        if (asksEmail) {
            val isCompose = lower.contains("લખ") || lower.contains("મોકલ") ||
                lower.contains("compose") || lower.contains("send") || lower.contains("write") ||
                Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").containsMatchIn(raw)
            if (isCompose) {
                val emailAddr = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").find(raw)?.value.orEmpty()
                val recipientMember = if (emailAddr.isBlank()) findMentionedMembersInText(raw, members).firstOrNull() else null
                val toVal = emailAddr.ifBlank { recipientMember?.email.orEmpty() }
                val out = executeLocalToolFromMap(
                    toolName = TOOL_COMPOSE_EMAIL,
                    args = mapOf(
                        "to" to toVal,
                        "subject" to if (isGu) "બગલા પરિવાર સંદેશ" else "Bagla Parivar Message",
                        "body" to if (isGu) "જય શ્રી કૃષ્ણ 🙏\n\n$raw\n\n— બગલા પરિવાર" else "Jai Shri Krishna 🙏\n\n$raw"
                    ),
                    members = members,
                    familyProfiles = familyProfiles,
                    language = language,
                    isAdmin = isAdmin
                )
                val cards = listOfNotNull(out.card)
                return AgentTurnResult(
                    replyText = buildFallbackSummaryForCards(cards, isGu),
                    cards = cards,
                    modelUsed = LOCAL_OFFLINE_MODEL,
                    toolCallsExecuted = listOf(TOOL_COMPOSE_EMAIL)
                )
            } else {
                val query = if (lower.contains("unread") || lower.contains("વંચાયા") || lower.contains("નવા")) "is:unread" else "in:inbox"
                val out = executeLocalToolFromMap(
                    toolName = TOOL_SUMMARIZE_EMAILS,
                    args = mapOf("query" to query),
                    members = members,
                    familyProfiles = familyProfiles,
                    language = language,
                    isAdmin = isAdmin
                )
                val cards = listOfNotNull(out.card)
                return AgentTurnResult(
                    replyText = buildFallbackSummaryForCards(cards, isGu),
                    cards = cards,
                    modelUsed = LOCAL_OFFLINE_MODEL,
                    toolCallsExecuted = listOf(TOOL_SUMMARIZE_EMAILS)
                )
            }
        }

        // 2e. Smart Notes (Create / List / Edit)
        val asksNotes = lower.contains("નોંધ") || lower.contains("નોટ્સ") || lower.contains("નોટ ") ||
            lower.contains("યાદ રાખ") || lower.contains("note") || lower.contains("keep")
        if (asksNotes && !lower.contains("આમંત્રણ")) {
            val isList = lower.contains("બતાવ") || lower.contains("યાદી") || lower.contains("જુઓ") ||
                lower.contains("list") || lower.contains("show") || lower.contains("my notes") ||
                lower.contains("મારી નોંધ")
            val out = executeLocalToolFromMap(
                toolName = TOOL_MANAGE_NOTES,
                args = mapOf(
                    "action" to if (isList) "LIST" else "CREATE",
                    "title" to if (isList) "" else raw.take(40),
                    "content" to if (isList) "" else raw,
                    "category" to if (lower.contains("પ્રવાસ") || lower.contains("travel")) "TRAVEL" else "PERSONAL"
                ),
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = isAdmin,
                smartNotes = smartNotes
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_MANAGE_NOTES)
            )
        }

        // 2f. Google Maps & Nearby Navigation
        val asksMaps = lower.contains("maps") || lower.contains("મેપ્સ") || lower.contains("નકશ") ||
            lower.contains("રસ્ત") || lower.contains("નેવિગેશન") || lower.contains("navigation") ||
            lower.contains("directions") || lower.contains("navigate") || lower.contains("નજીક") ||
            lower.contains("nearby") || lower.contains("હોસ્પિટલ") || lower.contains("પેટ્રોલ") ||
            lower.contains("hospital") || lower.contains("petrol") || lower.contains("atm") ||
            lower.contains("મંદિર")
        if (asksMaps) {
            val isNearby = lower.contains("નજીક") || lower.contains("nearby") ||
                lower.contains("હોસ્પિટલ") || lower.contains("પેટ્રોલ") ||
                lower.contains("hospital") || lower.contains("petrol") || lower.contains("atm")
            val dest = cleanPlaceQueryFromPrompt(raw)
            val out = executeLocalToolFromMap(
                toolName = TOOL_MAPS_NAVIGATION,
                args = mapOf(
                    "destinationOrQuery" to dest.ifBlank { raw },
                    "mode" to if (isNearby) "SEARCH" else "NAVIGATE"
                ),
                members = members,
                familyProfiles = familyProfiles,
                language = language
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_MAPS_NAVIGATION)
            )
        }

        // 2g. Travel & Bookings (IRCTC, GSRTC, RedBus, Flights, Hotels, Uber, Ola)
        val asksTravel = lower.contains("ટ્રેન") || lower.contains("train") || lower.contains("irctc") ||
            lower.contains("બસ") || lower.contains("bus") || lower.contains("gsrtc") || lower.contains("redbus") ||
            lower.contains("ફ્લાઇટ") || lower.contains("flight") || lower.contains("હોટેલ") || lower.contains("hotel") ||
            lower.contains("કેબ") || lower.contains("uber") || lower.contains("ola") || lower.contains("ટિકિટ") ||
            lower.contains("ticket") || lower.contains("પ્રવાસ") || lower.contains("ટ્રિપ") || lower.contains("trip") ||
            lower.contains("બુકિંગ") || lower.contains("booking")
        if (asksTravel) {
            val mode = when {
                lower.contains("ટ્રેન") || lower.contains("train") || lower.contains("irctc") -> "TRAIN"
                lower.contains("બસ") || lower.contains("bus") || lower.contains("gsrtc") || lower.contains("redbus") -> "BUS"
                lower.contains("ફ્લાઇટ") || lower.contains("flight") -> "FLIGHT"
                lower.contains("હોટેલ") || lower.contains("hotel") -> "HOTEL"
                lower.contains("કેબ") || lower.contains("uber") || lower.contains("ola") -> "CAB"
                else -> "ALL"
            }
            val (origin, dest) = parseTravelRouteFromPrompt(raw)
            val out = executeLocalToolFromMap(
                toolName = TOOL_TRAVEL_BOOKING,
                args = mapOf(
                    "origin" to origin,
                    "destination" to dest,
                    "travelMode" to mode
                ),
                members = members,
                familyProfiles = familyProfiles,
                language = language
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_TRAVEL_BOOKING)
            )
        }

        // 2h. Weather Forecast
        val asksWeather = lower.contains("હવામાન") || lower.contains("weather") || lower.contains("તાપમાન") ||
            lower.contains("temperature") || lower.contains("વરસાદ") || lower.contains("rain") ||
            lower.contains("ગરમી") || lower.contains("ઠંડી")
        if (asksWeather) {
            val city = extractWeatherCityFromPrompt(raw, members)
            val out = executeLocalToolFromMap(
                toolName = TOOL_WEATHER_INFO,
                args = mapOf("locationQuery" to city),
                members = members,
                familyProfiles = familyProfiles,
                language = language
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_WEATHER_INFO)
            )
        }

        // 2i. Media & Utility App Launcher
        detectLocalMediaLauncherIntent(raw, lower)?.let { (targetType, query) ->
            val out = executeLocalToolFromMap(
                toolName = TOOL_MEDIA_LAUNCHER,
                args = mapOf("targetType" to targetType, "query" to query),
                members = members,
                familyProfiles = familyProfiles,
                language = language
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_MEDIA_LAUNCHER)
            )
        }

        // 2j. Direct Call or Direct WhatsApp to a Contact / Family Member
        val asksCall = lower.contains("કૉલ") || lower.contains("કોલ") || lower.contains("ફોન કર") ||
            lower.contains("call ") || lower.startsWith("call") || lower.contains("dial ")
        val asksDirectWaToPerson = (lower.contains("whatsapp") || lower.contains("વોટ્સએપ")) &&
            (lower.contains("ને ") || lower.contains("to ")) &&
            !lower.contains("લખ") && !lower.contains("આમંત્રણ") && !lower.contains("draft")
        if (asksCall || asksDirectWaToPerson) {
            val mentioned = findMentionedMembersInText(raw, members).firstOrNull()
            val cleanedName = mentioned?.displayName(language) ?: extractContactQueryFromPrompt(raw)
            val actionType = when {
                asksCall && (lower.contains("whatsapp") || lower.contains("વોટ્સએપ")) -> "BOTH"
                asksDirectWaToPerson -> "WHATSAPP"
                else -> "CALL"
            }
            val out = executeLocalToolFromMap(
                toolName = TOOL_CALL_OR_WHATSAPP,
                args = mapOf(
                    "actionType" to actionType,
                    "contactQuery" to cleanedName.ifBlank { raw }
                ),
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                appContext = appContext
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_CALL_OR_WHATSAPP)
            )
        }

        // 3. WhatsApp draft request
        val asksWhatsApp = lower.contains("whatsapp") || lower.contains("વોટ્સએપ") ||
            (lower.contains("મેસેજ") && (lower.contains("લખ") || lower.contains("બનાવ") || lower.contains("આમંત્રણ") || lower.contains("શુભેચ્છા")))
        if (asksWhatsApp) {
            val occasion = when {
                lower.contains("લગ્ન") || lower.contains("wedding") -> "WEDDING"
                lower.contains("જન્મદિવસ") || lower.contains("birthday") -> "BIRTHDAY"
                lower.contains("સ્નેહ") || lower.contains("મિલન") || lower.contains("gathering") -> "SNEH_MILAN"
                lower.contains("બેસણું") || lower.contains("besna") -> "BESNA"
                lower.contains("બ્લડ") || lower.contains("blood") -> "BLOOD_REQUEST"
                else -> "INVITATION"
            }
            val recipient = findMentionedMembersInText(raw, members).firstOrNull()?.displayName(language).orEmpty()
            val out = executeLocalToolFromMap(
                toolName = TOOL_DRAFT_WHATSAPP_MESSAGE,
                args = mapOf(
                    "occasionType" to occasion,
                    "recipientName" to recipient,
                    "eventDetails" to raw
                ),
                members = members,
                familyProfiles = familyProfiles,
                language = language
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_DRAFT_WHATSAPP_MESSAGE)
            )
        }

        // 4. Direct local family database search (blood group, village, occupation, member name, or list all)
        val detectedBloodGroup = extractBloodGroupFromQuery(raw)
        val detectedVillage = extractKnownVillageFromQuery(raw, members)
        val detectedOccupation = extractKnownOccupationFromQuery(raw, members)
        val asksAllMembers = lower.contains("બધા સભ્યો") || lower.contains("તમામ સભ્યો") ||
            lower.contains("all members") || lower.contains("કુલ સભ્યો") ||
            lower.contains("સભ્યોની યાદી") || lower.contains("member list")

        if (detectedBloodGroup.isNotEmpty() || detectedVillage.isNotEmpty() || detectedOccupation.isNotEmpty()) {
            val out = executeLocalToolFromMap(
                toolName = TOOL_SEARCH_MEMBERS,
                args = mapOf(
                    "bloodGroup" to detectedBloodGroup,
                    "village" to detectedVillage,
                    "occupation" to detectedOccupation
                ),
                members = members,
                familyProfiles = familyProfiles,
                language = language
            )
            val cards = listOfNotNull(out.card)
            val reply = if (cards.isNotEmpty()) {
                buildFallbackSummaryForCards(cards, isGu)
            } else {
                val filterLabel = listOfNotNull(
                    detectedBloodGroup.takeIf { it.isNotBlank() },
                    detectedVillage.takeIf { it.isNotBlank() },
                    detectedOccupation.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (isGu) {
                    "માફ કરશો, '$filterLabel' મુજબ હાલ પરિવાર ડેટાબેઝમાં કોઈ સભ્ય મળ્યા નથી."
                } else {
                    "No family members matched '$filterLabel' in the database right now."
                }
            }
            return AgentTurnResult(
                replyText = reply,
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_SEARCH_MEMBERS)
            )
        }

        if (asksAllMembers && members.isNotEmpty()) {
            val out = executeLocalToolFromMap(
                toolName = TOOL_SEARCH_MEMBERS,
                args = emptyMap(),
                members = members,
                familyProfiles = familyProfiles,
                language = language
            )
            val cards = listOfNotNull(out.card)
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(cards, isGu),
                cards = cards,
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_SEARCH_MEMBERS)
            )
        }

        // 5. Fallback member name / member code lookup when user mentions specific family member(s)
        val mentionedMembers = findMentionedMembersInText(raw, members)
        if (mentionedMembers.isNotEmpty()) {
            val summary = if (isGu) "પરિવાર સભ્ય શોધ: ${raw.take(40)}" else "Member Search: ${raw.take(40)}"
            val card = AgentCardPayload.MemberSearchResults(
                querySummary = summary,
                members = mentionedMembers.take(12)
            )
            return AgentTurnResult(
                replyText = buildFallbackSummaryForCards(listOf(card), isGu),
                cards = listOf(card),
                modelUsed = LOCAL_OFFLINE_MODEL,
                toolCallsExecuted = listOf(TOOL_SEARCH_MEMBERS)
            )
        }

        return null
    }

    private fun extractBloodGroupFromQuery(raw: String): String {
        val upper = raw.uppercase(Locale.US)
        // Explicit symbol patterns like O+, AB-, B+, A-
        val regex = Regex("(?<![A-Z])(AB|A|B|O)\\s*([+-]|POSITIVE|NEGATIVE|POS|NEG)(?![A-Z])")
        regex.find(upper)?.let { match ->
            val group = match.groupValues[1]
            val signRaw = match.groupValues[2]
            val sign = if (signRaw == "-" || signRaw.startsWith("NEG")) "-" else "+"
            return "$group$sign"
        }
        // Gujarati spoken forms like "ઓ પોઝિટિવ", "બી નેગેટિવ", "એબી પોઝિટિવ"
        val lower = raw.lowercase(Locale.ROOT)
        val isPos = lower.contains("પોઝિટિવ") || lower.contains("પોઝીટીવ") || lower.contains("positive")
        val isNeg = lower.contains("નેગેટિવ") || lower.contains("નેગેટીવ") || lower.contains("negative")
        if (isPos || isNeg) {
            val sign = if (isNeg) "-" else "+"
            return when {
                lower.contains("એબી") || lower.contains("ab") -> "AB$sign"
                lower.contains("ઓ") || Regex("(?<![a-z])o(?![a-z])").containsMatchIn(lower) -> "O$sign"
                lower.contains("બી") || Regex("(?<![a-z])b(?![a-z])").containsMatchIn(lower) -> "B$sign"
                lower.contains("એ") || Regex("(?<![a-z])a(?![a-z])").containsMatchIn(lower) -> "A$sign"
                else -> ""
            }
        }
        return ""
    }

    private fun extractKnownVillageFromQuery(raw: String, members: List<FamilyMember>): String {
        val lower = raw.lowercase(Locale.ROOT)
        val latLower = GujaratiTransliterator.transliterateToEnglish(raw).lowercase(Locale.ROOT)
        val knownLocations = members
            .flatMap { listOf(it.village, it.city, it.taluka) }
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
            .sortedByDescending { it.length }

        for (loc in knownLocations) {
            val locLower = loc.lowercase(Locale.ROOT)
            val locLat = GujaratiTransliterator.transliterateToEnglish(loc).lowercase(Locale.ROOT)
            if (lower.contains(locLower) || (locLat.length >= 3 && latLower.contains(locLat))) {
                return loc
            }
        }
        return ""
    }

    private fun extractKnownOccupationFromQuery(raw: String, members: List<FamilyMember>): String {
        val lower = raw.lowercase(Locale.ROOT)
        val latLower = GujaratiTransliterator.transliterateToEnglish(raw).lowercase(Locale.ROOT)
        val knownOccs = members
            .flatMap { listOf(it.profession, it.businessName, it.designation) }
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
            .sortedByDescending { it.length }

        for (occ in knownOccs) {
            val occLower = occ.lowercase(Locale.ROOT)
            val occLat = GujaratiTransliterator.transliterateToEnglish(occ).lowercase(Locale.ROOT)
            if (lower.contains(occLower) || (occLat.length >= 3 && latLower.contains(occLat))) {
                return occ
            }
            // Also check distinct words inside profession (e.g., "LIC" inside "LIC Advisor")
            val words = occLower.split(Regex("[\\s,/\\-]+")).filter { it.length >= 3 }
            for (w in words) {
                if (lower.contains(w) || latLower.contains(w)) return w
            }
        }
        return ""
    }

    private fun findMentionedMembersInText(raw: String, members: List<FamilyMember>): List<FamilyMember> {
        val lower = raw.lowercase(Locale.ROOT)
        val latLower = GujaratiTransliterator.transliterateToEnglish(raw).lowercase(Locale.ROOT)
        val stopWords = setOf(
            "bagla", "parivar", "patel", "chaudhary", "bhai", "ben", "show", "find", "search",
            "member", "members", "blood", "group", "village", "phone", "number", "card", "relation",
            "બગલા", "પરિવાર", "પટેલ", "ચૌધરી", "ભાઈ", "બેન", "સભ્ય", "સભ્યો", "બતાવો", "શોધો",
            "બ્લડ", "ગ્રુપ", "ગામ", "ગામના", "વાળા", "બધા", "અને", "વચ્ચે", "સંબંધ", "કાર્ડ", "બનાવો"
        )

        val scored = mutableListOf<Pair<FamilyMember, Int>>()
        for (m in members) {
            var score = 0
            val code = m.memberCode.trim().lowercase(Locale.ROOT)
            if (code.length >= 5 && lower.contains(code)) score += 20

            val guFull = m.gujaratiName.trim().lowercase(Locale.ROOT)
            val enFull = m.fullName.trim().lowercase(Locale.ROOT)
            if (guFull.length >= 3 && lower.contains(guFull)) score += 15
            if (enFull.length >= 3 && (lower.contains(enFull) || latLower.contains(enFull))) score += 15

            val nameTokens = (guFull.split(Regex("[\\s,]+")) + enFull.split(Regex("[\\s,]+")) +
                m.nickname.trim().lowercase(Locale.ROOT).split(Regex("[\\s,]+")))
                .map { it.trim() }
                .filter { it.length >= 3 && it !in stopWords }
                .distinct()

            for (tok in nameTokens) {
                val tokLat = GujaratiTransliterator.transliterateToEnglish(tok).lowercase(Locale.ROOT)
                // Strip common honorific suffix for root-name matching (e.g., નવીનભાઈ -> નવીન / navin)
                val tokRoot = tok.removeSuffix("ભાઈ").removeSuffix("બેન").removeSuffix("bhai").removeSuffix("ben")
                val tokLatRoot = tokLat.removeSuffix("bhai").removeSuffix("ben")

                if (lower.contains(tok)) score += 8
                else if (tokRoot.length >= 3 && lower.contains(tokRoot)) score += 6
                else if (tokLat.length >= 3 && latLower.contains(tokLat)) score += 6
                else if (tokLatRoot.length >= 3 && latLower.contains(tokLatRoot)) score += 5
            }

            if (score >= 5) {
                scored.add(m to score)
            }
        }
        return scored.sortedByDescending { it.second }.map { it.first }.distinctBy { it.id }
    }

    /**
     * Parses natural-language Gujarati/English Admin bulk-update commands such as:
     * - "બધા સભ્યોમાં ગામ રાણેસરી ઉમેરો"
     * - "ખાલી ગામ વાળા સભ્યોમાં રાણેસરી અપડેટ કરો"
     * - "Set village Ranesari for all members"
     * - "Update empty village to રાણેસરી"
     */
    internal fun parseLocalBulkUpdateIntent(raw: String): Triple<String, String, String>? {
        val lower = raw.lowercase(Locale.ROOT)
        val hasBulkAction = lower.contains("ઉમેર") || lower.contains("અપડેટ") ||
            lower.contains("બદલ") || lower.contains("સેટ") || lower.contains("ભર") ||
            lower.contains("રાખ") || lower.contains("update") || lower.contains("set ") ||
            lower.contains("fill ") || lower.contains("assign ") || lower.contains("bulk") ||
            (lower.contains("add ") && lower.contains("member"))
        if (!hasBulkAction) return null

        val hasBulkScope = lower.contains("બધા") || lower.contains("તમામ") ||
            lower.contains("ખાલી") || lower.contains("સભ્યો") || lower.contains("all") ||
            lower.contains("empty") || lower.contains("blank") || lower.contains("missing") ||
            lower.contains("members") || lower.contains("bulk") ||
            Regex("\\d+\\s*(સભ્ય|member)").containsMatchIn(lower)
        if (!hasBulkScope) return null

        val fieldKey = when {
            lower.contains("ગામ") || lower.contains("village") -> "village"
            lower.contains("તાલુક") || lower.contains("taluka") -> "taluka"
            lower.contains("જિલ્લ") || lower.contains("district") -> "district"
            lower.contains("શહેર") || lower.contains("city") -> "city"
            lower.contains("રાજ્ય") || lower.contains("state") -> "state"
            lower.contains("દેશ") || lower.contains("country") -> "country"
            lower.contains("શાખા") || lower.contains("branch") -> "branchName"
            lower.contains("લોકેશન") || lower.contains("સ્થળ") || lower.contains("location") -> "currentLocation"
            else -> return null
        }

        val scopeFilter = if (
            lower.contains("ખાલી") || lower.contains("નથી") ||
            lower.contains("empty") || lower.contains("blank") || lower.contains("missing")
        ) "EMPTY_ONLY" else "ALL"

        val extractedValue = extractBulkNewValue(raw, fieldKey)
        if (extractedValue.isBlank()) return null
        return Triple(fieldKey, extractedValue, scopeFilter)
    }

    private fun extractBulkNewValue(raw: String, fieldKey: String): String {
        // 1. Explicit quoted value: 'રાણેસરી' or "રાણેસરી"
        Regex("['\"‘’“”]([^'\"‘’“”]{2,80})['\"‘’“”]").find(raw)?.let { m ->
            val v = m.groupValues[1].trim()
            if (v.isNotBlank()) return v
        }

        // 2. Key = value or Key : value (e.g., village = રાણેસરી, ગામ: રાણેસરી)
        Regex("(?:ગામ|શહેર|તાલુકો|જિલ્લો|રાજ્ય|દેશ|શાખા|સ્થળ|લોકેશન|village|city|taluka|district|state|country|branch|location)\\s*[=:]\\s*([^,\\.\\n]+)", RegexOption.IGNORE_CASE)
            .find(raw)?.let { m ->
                val cleaned = cleanExtractedBulkValue(m.groupValues[1])
                if (cleaned.isNotBlank()) return cleaned
            }

        // 3. Value immediately following field keyword (e.g., "ગામ રાણેસરી ઉમેરો", "village to Ranesari")
        val fieldPattern = when (fieldKey) {
            "village" -> "(?:ગામનું\\s*નામ|ગામ|village)"
            "city" -> "(?:શહેર|city)"
            "taluka" -> "(?:તાલુકો|તાલુકા|taluka)"
            "district" -> "(?:જિલ્લો|જિલ્લા|district)"
            "state" -> "(?:રાજ્ય|state)"
            "country" -> "(?:દેશ|country)"
            "branchName" -> "(?:શાખા|branch)"
            else -> "(?:હાલનું\\s*સ્થળ|સ્થળ|લોકેશન|location)"
        }
        Regex("$fieldPattern\\s+(?:to|as|=|:)?\\s*([^,\\.\\n]+)", RegexOption.IGNORE_CASE)
            .find(raw)?.let { m ->
                val cleaned = cleanExtractedBulkValue(m.groupValues[1])
                if (cleaned.isNotBlank()) return cleaned
            }

        // 4. Gujarati pattern where value follows "સભ્યોમાં" (e.g., "ખાલી ગામ વાળા સભ્યોમાં રાણેસરી ઉમેરો")
        Regex("(?:સભ્યોમાં|સભ્યોને|members\\s+to)\\s+([^,\\.\\n]+)", RegexOption.IGNORE_CASE)
            .find(raw)?.let { m ->
                val cleaned = cleanExtractedBulkValue(m.groupValues[1])
                if (cleaned.isNotBlank()) return cleaned
            }

        return ""
    }

    private fun cleanExtractedBulkValue(segment: String): String {
        val stopMarkers = listOf(
            "ઉમેરો", "ઉમેરવું", "ઉમેરી", "અપડેટ", "કરો", "કરી", "બદલો", "બદલી",
            "સેટ", "રાખો", "ભરો", "વાળા", "સભ્યો", "માટે", "છે", "દેવું", "દો",
            "for ", "across ", "in all", "to all", "for all", "for empty", "update", "members"
        )
        var s = segment.trim()
        for (marker in stopMarkers) {
            val idx = s.lowercase(Locale.ROOT).indexOf(marker)
            if (idx >= 0) {
                s = s.substring(0, idx).trim()
            }
        }
        return s.trim(' ', '\'', '"', '‘', '’', '“', '”', '?', '!', '.', ',', ':', '=')
    }

    private fun detectLocalDeviceControlIntent(lower: String): Pair<String, String>? = when {
        lower.contains("ટોર્ચ") || lower.contains("ફ્લેશ") || lower.contains("flashlight") || lower.contains("torch") -> {
            val turnOff = lower.contains("બંધ") || lower.contains("off") || lower.contains("disable")
            "FLASHLIGHT" to if (turnOff) "OFF" else "ON"
        }
        lower.contains("સાયલન્ટ") || lower.contains("silent") || lower.contains("વાઇબ્રેટ") || lower.contains("vibrate") || lower.contains("ringer") -> {
            val mode = when {
                lower.contains("વાઇબ્રેટ") || lower.contains("vibrate") -> "VIBRATE"
                lower.contains("નોર્મલ") || lower.contains("normal") || lower.contains("રિંગ") -> "NORMAL"
                else -> "SILENT"
            }
            "RINGER" to mode
        }
        lower.contains("વોલ્યુમ") || lower.contains("volume") || lower.contains("અવાજ") -> {
            val action = when {
                lower.contains("ફૂલ") || lower.contains("max") || lower.contains("full") -> "MAX"
                lower.contains("ઘટાડ") || lower.contains("ઓછ") || lower.contains("down") || lower.contains("low") -> "DOWN"
                lower.contains("મ્યૂટ") || lower.contains("mute") -> "MUTE"
                else -> "UP"
            }
            "VOLUME" to action
        }
        lower.contains("wifi") || lower.contains("wi-fi") || lower.contains("વાયફાઇ") -> "QUICK_SETTING" to "WIFI"
        lower.contains("bluetooth") || lower.contains("બ્લુટુથ") -> "QUICK_SETTING" to "BLUETOOTH"
        lower.contains("brightness") || lower.contains("બ્રાઇટનેસ") -> "QUICK_SETTING" to "BRIGHTNESS"
        (lower.contains("location") || lower.contains("gps") || lower.contains("લોકેશન")) &&
            (lower.contains("સેટિંગ") || lower.contains("settings") || lower.contains("ચાલુ") || lower.contains("on")) -> "QUICK_SETTING" to "LOCATION"
        else -> null
    }

    private fun detectLocalCalendarAlarmIntent(raw: String, lower: String): Map<String, String>? {
        val isAlarm = lower.contains("એલાર્મ") || lower.contains("alarm")
        val isTimer = lower.contains("ટાઇમર") || lower.contains("timer")
        val isCalendar = lower.contains("કેલેન્ડર") || lower.contains("calendar") ||
            lower.contains("રિમાઇન્ડર") || lower.contains("reminder")
        if (!isAlarm && !isTimer && !isCalendar) return null

        val kind = when {
            isTimer -> "TIMER"
            isCalendar -> "CALENDAR"
            else -> "ALARM"
        }
        val numMatch = Regex("(\\d{1,2})(?::(\\d{2}))?").find(raw)
        var hour = numMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 7
        val minute = numMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
        if (isAlarm && (lower.contains("સાંજ") || lower.contains("રાત") || lower.contains("pm")) && hour in 1..11) {
            hour += 12
        }
        val minsForTimer = Regex("(\\d+)\\s*(?:મિનિટ|min|minute)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val secsForTimer = if (minsForTimer != null) minsForTimer * 60 else 300
        return mapOf(
            "kind" to kind,
            "title" to raw.take(60),
            "hour" to hour.toString(),
            "minute" to minute.toString(),
            "durationSeconds" to secsForTimer.toString(),
            "dateIso" to ContactAndExportHelpers.todayIsoDate()
        )
    }

    private fun detectLocalMediaLauncherIntent(raw: String, lower: String): Pair<String, String>? = when {
        lower.contains("youtube") || lower.contains("યુટ્યુબ") || lower.contains("ભજન") || lower.contains("bhajan") -> {
            val cleaned = raw.replace(Regex("youtube|યુટ્યુબ|ખોલો|ચલાવો|બતાવો|open|play", RegexOption.IGNORE_CASE), "").trim()
            "YOUTUBE" to cleaned.ifBlank { "શ્રી કૃષ્ણ ભજન" }
        }
        lower.contains("google pay") || lower.contains("gpay") || lower.contains("ગૂગલ પે") -> "GOOGLE_PAY" to ""
        lower.contains("phonepe") || lower.contains("ફોનપે") -> "PHONEPE" to ""
        lower.contains("upi") || lower.contains("પેમેન્ટ") -> "UPI" to ""
        lower.contains("કેમેરા") || lower.contains("camera") -> "CAMERA" to ""
        lower.contains("કેલ્ક્યુલેટર") || lower.contains("calculator") -> "CALCULATOR" to ""
        else -> null
    }

    private fun cleanPlaceQueryFromPrompt(raw: String): String {
        val stop = Regex("(google\\s*maps|maps|મેપ્સ|નકશો|રસ્તો|બતાવો|ખોલો|નેવિગેશન|navigation|directions\\s*to|navigate\\s*to|નો|ની|નું|માં|જવાનો|બતાવ)", RegexOption.IGNORE_CASE)
        return raw.replace(stop, " ").replace(Regex("\\s+"), " ").trim()
    }

    private fun parseTravelRouteFromPrompt(raw: String): Pair<String, String> {
        val toPattern = Regex("([A-Za-z\\u0A80-\\u0AFF ]{2,25})\\s+(?:to|થી)\\s+([A-Za-z\\u0A80-\\u0AFF ]{2,25})", RegexOption.IGNORE_CASE)
        toPattern.find(raw)?.let { m ->
            val from = m.groupValues[1].trim()
            val to = m.groupValues[2].replace(Regex("(ટ્રેન|બસ|ફ્લાઇટ|હોટેલ|ટિકિટ|બુકિંગ|train|bus|flight|hotel|ticket|booking).*", RegexOption.IGNORE_CASE), "").trim()
            if (to.isNotBlank()) return from to to
        }
        val destClean = raw.replace(Regex("(ટ્રેન|બસ|ફ્લાઇટ|હોટેલ|કેબ|ટિકિટ|બુકિંગ|પ્રવાસ|ટ્રિપ|બતાવો|ખોલો|માટે|ની|ના|train|bus|flight|hotel|cab|uber|ola|irctc|gsrtc|redbus|ticket|booking|trip|plan)", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return "" to destClean.ifBlank { "Ambaji" }
    }

    private fun extractWeatherCityFromPrompt(raw: String, members: List<FamilyMember>): String {
        val villageHit = extractKnownVillageFromQuery(raw, members)
        if (villageHit.isNotBlank()) return villageHit
        val cleaned = raw.replace(Regex("(હવામાન|તાપમાન|વરસાદ|ગરમી|ઠંડી|આજે|કેવું|છે|બતાવો|weather|temperature|forecast|today|in|for|નો|નું|ના)", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.ifBlank { "Palanpur" }
    }

    private fun extractContactQueryFromPrompt(raw: String): String {
        return raw.replace(Regex("(કૉલ|કોલ|ફોન|કરો|કરી|આપો|ને|પર|whatsapp|વોટ્સએપ|મેસેજ|મોકલો|call|dial|send|message|to)", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    companion object {
        const val PRIMARY_MODEL = "gemini-3.5-flash-lite"
        const val SECONDARY_FALLBACK_MODEL = "gemini-3-flash"
        const val FALLBACK_MODEL = "gemini-2.5-flash-lite"
        const val LOCAL_OFFLINE_MODEL = "local-family-engine"

        val MODEL_FALLBACK_CHAIN: List<String> = listOf(
            PRIMARY_MODEL,
            SECONDARY_FALLBACK_MODEL,
            FALLBACK_MODEL
        )

        const val TOOL_SEARCH_MEMBERS = "search_members"
        const val TOOL_FIND_RELATIONSHIP = "find_relationship"
        const val TOOL_PREPARE_ADD_MEMBER = "prepare_add_member"
        const val TOOL_CREATE_FAMILY_EVENT = "create_family_event"
        const val TOOL_GENERATE_MEMBER_ID_CARD = "generate_member_id_card"
        const val TOOL_DRAFT_WHATSAPP_MESSAGE = "draft_whatsapp_message"
        const val TOOL_PREPARE_BULK_UPDATE_MEMBERS = "prepare_bulk_update_members"
        const val TOOL_MAPS_NAVIGATION = "maps_and_navigation"
        const val TOOL_TRAVEL_BOOKING = "travel_and_booking"
        const val TOOL_SUMMARIZE_EMAILS = "summarize_emails"
        const val TOOL_COMPOSE_EMAIL = "compose_email"
        const val TOOL_MANAGE_NOTES = "manage_notes"
        const val TOOL_CALL_OR_WHATSAPP = "call_or_whatsapp"
        const val TOOL_CALENDAR_ALARMS = "calendar_and_alarms"
        const val TOOL_WEATHER_INFO = "weather_and_info"
        const val TOOL_MEDIA_LAUNCHER = "media_launcher"
        const val TOOL_CONTROL_DEVICE = "control_device"

        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val defaultHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(45, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()
        }

        fun normalizeBloodGroup(raw: String): String {
            val cleaned = raw.trim().uppercase(Locale.US)
                .replace("POSITIVE", "+")
                .replace("NEGATIVE", "-")
                .replace("POS", "+")
                .replace("NEG", "-")
                .replace("પોઝિટિવ", "+")
                .replace("નેગેટિવ", "-")
                .replace(" ", "")
            val valid = setOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
            return if (cleaned in valid) cleaned else ""
        }

        /**
         * Bilingual (Gujarati + English + Transliterated) family member search helper.
         */
        fun searchMembersLocally(
            members: List<FamilyMember>,
            query: String = "",
            village: String = "",
            bloodGroup: String = "",
            occupation: String = ""
        ): List<FamilyMember> {
            val normBg = normalizeBloodGroup(bloodGroup)
            val queryVariants = buildSearchVariants(query)
            val villageVariants = buildSearchVariants(village)
            val occVariants = buildSearchVariants(occupation)

            return members.filter { m ->
                val bgMatch = normBg.isEmpty() || m.bloodGroup.trim().equals(normBg, ignoreCase = true)
                if (!bgMatch) return@filter false

                val villageHaystack = listOf(m.village, m.city, m.taluka, m.district, m.currentLocation, m.address)
                    .joinToString(" ")
                    .lowercase(Locale.ROOT)
                val villageHaystackLat = GujaratiTransliterator.transliterateToEnglish(villageHaystack).lowercase(Locale.ROOT)
                val villageMatch = villageVariants.isEmpty() || villageVariants.any { v ->
                    villageHaystack.contains(v) || villageHaystackLat.contains(v)
                }
                if (!villageMatch) return@filter false

                val occHaystack = listOf(m.profession, m.businessName, m.designation, m.education)
                    .joinToString(" ")
                    .lowercase(Locale.ROOT)
                val occHaystackLat = GujaratiTransliterator.transliterateToEnglish(occHaystack).lowercase(Locale.ROOT)
                val occMatch = occVariants.isEmpty() || occVariants.any { o ->
                    occHaystack.contains(o) || occHaystackLat.contains(o)
                }
                if (!occMatch) return@filter false

                val nameHaystack = listOf(
                    m.fullName, m.gujaratiName, m.nickname, m.fatherName, m.branchName,
                    m.memberCode, m.familyCode, m.village, m.city, m.profession, m.businessName
                ).joinToString(" ").lowercase(Locale.ROOT)
                val nameHaystackLat = GujaratiTransliterator.transliterateToEnglish(nameHaystack).lowercase(Locale.ROOT)
                val queryMatch = queryVariants.isEmpty() || queryVariants.any { q ->
                    nameHaystack.contains(q) || nameHaystackLat.contains(q)
                }
                queryMatch
            }
        }

        fun findBestMemberMatch(members: List<FamilyMember>, rawName: String): FamilyMember? {
            val cleaned = rawName.trim()
            if (cleaned.isEmpty()) return null
            val lower = cleaned.lowercase(Locale.ROOT)
            val latLower = GujaratiTransliterator.transliterateToEnglish(cleaned).lowercase(Locale.ROOT)

            // 1. Exact ID or exact full/Gujarati name match
            members.firstOrNull { m ->
                m.memberCode.equals(cleaned, ignoreCase = true) ||
                    m.fullName.equals(cleaned, ignoreCase = true) ||
                    m.gujaratiName.equals(cleaned, ignoreCase = true)
            }?.let { return it }

            // 2. Substring match on Gujarati, English, or transliterated Latin
            val tokens = lower.split(Regex("[\\s,]+")).filter { it.length >= 2 }
            val latTokens = latLower.split(Regex("[\\s,]+")).filter { it.length >= 2 }

            var best: FamilyMember? = null
            var bestScore = 0
            for (m in members) {
                val gu = m.gujaratiName.lowercase(Locale.ROOT)
                val en = m.fullName.lowercase(Locale.ROOT)
                val nick = m.nickname.lowercase(Locale.ROOT)
                val combinedLat = GujaratiTransliterator.transliterateToEnglish("$gu $en $nick").lowercase(Locale.ROOT)
                var score = 0
                if (gu.contains(lower) || en.contains(lower)) score += 10
                if (latLower.isNotBlank() && combinedLat.contains(latLower)) score += 8
                tokens.forEach { t ->
                    if (gu.contains(t) || en.contains(t) || nick.contains(t)) score += 4
                }
                latTokens.forEach { lt ->
                    if (combinedLat.contains(lt)) score += 3
                }
                if (score > bestScore) {
                    bestScore = score
                    best = m
                }
            }
            return if (bestScore > 0) best else null
        }

        private fun buildSearchVariants(raw: String): List<String> {
            val cleaned = raw.trim().lowercase(Locale.ROOT)
            if (cleaned.isEmpty()) return emptyList()
            val lat = GujaratiTransliterator.transliterateToEnglish(cleaned).lowercase(Locale.ROOT).trim()
            return listOf(cleaned, lat).filter { it.isNotBlank() }.distinct()
        }
    }
}
