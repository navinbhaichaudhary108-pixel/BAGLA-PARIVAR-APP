package com.example.ai

import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.BaglaIdSystem
import com.example.domain.ContactAndExportHelpers
import com.example.domain.GujaratiTransliterator
import com.example.domain.MemberIdGenerator
import com.example.domain.RelationshipFinder
import com.example.domain.RelationshipResult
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
        isAdmin: Boolean = false
    ): AgentTurnResult = withContext(Dispatchers.IO) {
        val isGu = language == AppLanguage.GUJARATI

        // If no API key is set, immediately attempt local family engine before failing
        if (apiKey.isBlank()) {
            tryRunLocalOfflineFallback(
                userMessage = userMessage,
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = isAdmin
            )?.let { return@withContext it }
            throw GeminiApiException(
                httpCode = 401,
                status = "API_KEY_MISSING",
                message = "Gemini API Key is missing."
            )
        }

        val systemInstruction = buildAgentSystemInstruction(members, familyProfiles, language, isAdmin)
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

                // Execute each requested tool locally against live Firestore-synced family data
                val responseParts = JSONArray()
                for ((toolName, args) in functionCalls) {
                    executedToolNames.add(toolName)
                    val toolOutput = executeLocalTool(
                        toolName = toolName,
                        args = args,
                        members = members,
                        familyProfiles = familyProfiles,
                        language = language,
                        isAdmin = isAdmin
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
            // Instant offline/local fallback for family database queries (blood group, village, name, ID card, relation, WhatsApp)
            tryRunLocalOfflineFallback(
                userMessage = userMessage,
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = isAdmin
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
        isAdmin: Boolean = false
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
            appendLine("You are the dedicated BAGLA PARIVAR AI Agent ('સ્માર્ટ પરિવાર સહાયક').")
            appendLine("You help members execute real family actions via your registered tools.")
            appendLine(langRule)
            appendLine("Current date: $today.")
            appendLine("Current user Admin status: ${if (isAdmin) "VERIFIED ADMIN (can prepare bulk updates)" else "REGULAR MEMBER (cannot perform bulk updates)"}.")
            appendLine("Live family database overview: ${members.size} members, ${familyProfiles.size} family profiles.")
            if (villages.isNotBlank()) appendLine("Known villages/cities: $villages.")
            if (bloodGroups.isNotBlank()) appendLine("Available blood groups: $bloodGroups.")
            appendLine("STRICT TOOL RULES:")
            appendLine("1. ALWAYS call `search_members` when the user looks for members by name, village, city, blood group, or occupation/business.")
            appendLine("2. ALWAYS call `find_relationship` when the user asks how two family members are related.")
            appendLine("3. ALWAYS call `prepare_add_member` once you have at least the new member's name (and ask politely for missing details if not even a name is provided). Never claim it is already saved; tell the user to tap 'સેવ કરો' on the confirmation card.")
            appendLine("4. ALWAYS call `create_family_event` when the user wants to announce/add a wedding, gathering, birthday, besna, or family event. Tell the user to tap 'પ્રકાશિત કરો' to publish.")
            appendLine("5. ALWAYS call `generate_member_id_card` when the user asks for a Digital ID Card for a specific member.")
            appendLine("6. ALWAYS call `draft_whatsapp_message` when the user asks to write a Gujarati WhatsApp invitation, birthday wish, festival greeting, blood request, or family notice.")
            appendLine("7. ALWAYS call `prepare_bulk_update_members` when the user asks to update a field (such as village, city, taluka, district, state, country, branchName, or currentLocation) across multiple or all family members or members with empty fields. Never claim the update is already written; tell the Admin to tap '✅ કન્ફર્મ અને અપડેટ કરો' on the confirmation card.")
            appendLine("Keep responses concise (2-4 lines) because interactive UI cards display the full structured details.")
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
        isAdmin: Boolean = false
    ): PureToolExecutionOutput {
        return when (toolName) {
            TOOL_SEARCH_MEMBERS -> execSearchMembers(args, members, language)
            TOOL_FIND_RELATIONSHIP -> execFindRelationship(args, members, language)
            TOOL_PREPARE_ADD_MEMBER -> execPrepareAddMember(args)
            TOOL_CREATE_FAMILY_EVENT -> execCreateFamilyEvent(args)
            TOOL_GENERATE_MEMBER_ID_CARD -> execGenerateMemberIdCard(args, members, familyProfiles, language)
            TOOL_DRAFT_WHATSAPP_MESSAGE -> execDraftWhatsAppMessage(args, members)
            TOOL_PREPARE_BULK_UPDATE_MEMBERS -> execPrepareBulkUpdateMembers(args, members, isAdmin, language)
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
            null -> if (isGu) {
                "જય શ્રી કૃષ્ણ! હું તમારી કેવી મદદ કરી શકું?"
            } else {
                "Jai Shri Krishna! How can I help your family today?"
            }
        }
    }

    /**
     * Instant offline/local fallback engine for direct family database queries.
     * Ensures blood group searches, village/name/occupation lookups, ID cards,
     * relationship calculations, WhatsApp drafts, and Admin bulk updates work
     * reliably with zero error even when the Gemini API is unavailable or rate-limited.
     */
    fun tryRunLocalOfflineFallback(
        userMessage: String,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false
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
