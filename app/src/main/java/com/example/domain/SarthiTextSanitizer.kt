package com.example.domain

import com.example.data.AppLanguage

/**
 * Frontend & ViewModel output sanitizer for Sarthi AI.
 * Guarantees symbol-free, elder-friendly Gujarati typography in chat bubbles
 * and smooth, symbol-free sentences for Text-to-Speech playback.
 */
object SarthiTextSanitizer {

    private val fencedCodeRegex = Regex("```[a-zA-Z0-9_-]*\\s*")
    private val headingRegex = Regex("(?m)^\\s{0,3}#{1,6}\\s*(.+?)\\s*#*$")
    private val bulletDashRegex = Regex("(?m)^\\s*[-*+]\\s+")
    private val horizontalRuleRegex = Regex("(?m)^\\s*[-*_]{3,}\\s*$")
    private val boldItalicRegex = Regex("(\\*\\*\\*|\\*\\*|\\*|___|__|`)")
    private val italicUnderscoreRegex = Regex("(?<=\\s|^)_([^_]+)_(?=\\s|$|[.,!?;:])")
    private val multiBlankLinesRegex = Regex("\\n{3,}")

    private val tableSeparatorLineRegex = Regex("(?m)^\\s*\\|?(?:\\s*:?-{2,}:?\\s*\\|)+\\s*:?-{2,}:?\\s*\\|?\\s*$")

    /**
     * Normalizes structured Editorial Markdown for the Notion-style document renderer:
     * preserves ## / ### headings, **bold** spans, nested bullet indentation, Markdown pipe tables,
     * and --- horizontal rules while stripping accidental outer ```markdown fences.
     */
    fun normalizeEditorialMarkdown(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw.replace("\r\n", "\n").replace("\r", "\n")

        // Unwrap accidental ```markdown ... ``` wrappers if the model wraps the whole reply
        val trimmed = text.trim()
        if (trimmed.startsWith("```") && trimmed.endsWith("```")) {
            text = trimmed
                .removePrefix("```markdown")
                .removePrefix("```md")
                .removePrefix("```")
                .removeSuffix("```")
        }

        // Convert tabs to two spaces so nested bullet indentation is consistent
        text = text.replace("\t", "  ")

        // Trim trailing whitespace per line and collapse 3+ consecutive blank lines
        text = text.lines().joinToString("\n") { it.trimEnd() }
        text = multiBlankLinesRegex.replace(text, "\n\n")
        return text.trim()
    }

    /**
     * Strips all raw Markdown symbols (*, **, #, ###, _, `, leading -) so plain-text exports,
     * WhatsApp wishes, and legacy plain-text displays render clean, symbol-free Gujarati prose.
     */
    fun sanitizeForDisplay(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw.replace("\r\n", "\n").replace("\r", "\n")

        // Remove fenced code block markers
        text = fencedCodeRegex.replace(text, "")
        text = text.replace("```", "")

        // Remove Markdown table separator rows (| --- | --- |)
        text = tableSeparatorLineRegex.replace(text, "")

        // Remove horizontal rules (---, ***, ___)
        text = horizontalRuleRegex.replace(text, "")

        // Convert Markdown headings (### Title) to clean titles with colon
        text = headingRegex.replace(text) { match ->
            val title = match.groupValues[1].trim().trimEnd('*').trim()
            if (title.isEmpty()) ""
            else if (title.endsWith(":") || title.endsWith("?") || title.endsWith("!")) title
            else "$title:"
        }

        // Convert leading Markdown bullets (- item / * item) to clean round dot (• item)
        text = bulletDashRegex.replace(text, "• ")

        // Strip underscore emphasis wrappers (_word_) while preserving inner text
        text = italicUnderscoreRegex.replace(text) { it.groupValues[1] }

        // Strip all remaining *, #, `, and standalone underscores
        text = boldItalicRegex.replace(text, "")
        text = text.replace("#", "")
        text = text.replace("*", "")
        text = text.replace("`", "")
        text = text.replace(Regex("(?<=\\s|^)_+|_+(?=\\s|$)"), "")

        // Clean trailing spaces per line and collapse 3+ blank lines to a single blank line
        text = text.lines()
            .map { it.trimEnd() }
            .joinToString("\n")
        text = multiBlankLinesRegex.replace(text, "\n\n")

        return text.trim()
    }

    /**
     * Prepares clean, smooth text for Android Text-to-Speech so the speaker never reads
     * punctuation symbols, bullet glyphs, table pipes, or emojis aloud.
     */
    fun sanitizeForTts(raw: String): String {
        val display = sanitizeForDisplay(raw)
        if (display.isBlank()) return ""
        return display
            .replace("•", ". ")
            .replace("○", ". ")
            .replace("━", " ")
            .replace("─", " ")
            .replace("|", ", ")
            .replace("—", ", ")
            .replace("–", ", ")
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), " ") // surrogate-pair emojis
            .replace(Regex("[\\u2600-\\u27BF]"), " ") // misc symbols & dingbats
            .replace(Regex("[*_#`~^<>\\[\\]{}]"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .replace(Regex("\\n+"), ". ")
            .replace(Regex("\\.\\s*\\."), ".")
            .trim()
    }

    /**
     * Detects whether Sarthi AI's response is a shareable drafted message (wedding invite,
     * birthday/anniversary wish, condolence/besnu, Tithi suvichar, biodata, or visiting card).
     */
    fun isDraftableMessage(userPrompt: String, replyText: String): Boolean {
        val combined = "${userPrompt.lowercase()} ${replyText.lowercase()}"
        val draftKeywords = listOf(
            "આમંત્રણ", "કંકોત્રી", "invitation", "invite",
            "શુભેચ્છા", "જન્મદિવસ", "birthday", "anniversary", "વર્ષગાંઠ", "wish",
            "શ્રદ્ધાંજલિ", "બેસણું", "શોક", "પુણ્યતિથિ", "condolence", "shradhanjali", "besnu", "tribute",
            "સુવિચાર", "suvichar", "શ્લોક", "shloka", "quote",
            "વિઝિટિંગ કાર્ડ", "visiting card", "બાયોડેટા", "biodata",
            "લખી આપો", "સંદેશ લખો", "draft", "write a"
        )
        return draftKeywords.any { it in combined }
    }

    /**
     * Generates 2–3 context-aware quick follow-up chips tailored to the current AI answer.
     */
    fun buildFollowUpChips(
        userPrompt: String,
        replyText: String,
        hasMembers: Boolean,
        hasBusinesses: Boolean,
        isDraft: Boolean,
        language: AppLanguage
    ): List<String> {
        val isGu = language == AppLanguage.GUJARATI
        val q = userPrompt.lowercase()
        val chips = mutableListOf<String>()

        if (isDraft) {
            chips += if (isGu) "સંદેશ ટૂંકો કરો" else "Make it shorter"
            chips += if (isGu) "વધુ લાગણીસભર બનાવો" else "Make it warmer"
            chips += if (isGu) "અંગ્રેજીમાં પણ લખી આપો" else "Write in English too"
            return chips.take(3)
        }

        if (hasMembers) {
            chips += if (isGu) "📞 કૉલ / WhatsApp બતાવો" else "📞 Show Call / WhatsApp"
            chips += if (isGu) "🌳 વંશવૃક્ષમાં જુઓ" else "🌳 View in Family Tree"
        }

        if (hasBusinesses) {
            chips += if (isGu) "વિઝિટિંગ કાર્ડ સંદેશ બનાવો" else "Draft visiting card"
        }

        when {
            listOf("બ્લડ", "blood", "દાતા", "donor").any { it in q } -> {
                chips += if (isGu) "તાત્કાલિક રક્તદાન સંદેશ લખો" else "Draft urgent blood appeal"
            }
            listOf("gpsc", "ફોરેસ્ટ", "forest", "cce", "exam", "પરીક્ષા", "કારકિર્દી").any { it in q } -> {
                chips += if (isGu) "અભ્યાસ ટાઈમટેબલ આપો" else "Give study timetable"
                chips += if (isGu) "મહત્વના પુસ્તકોની યાદી" else "Important books list"
            }
            listOf("ક્વિઝ", "quiz", "શ્લોક", "બાળ", "સંસ્કાર").any { it in q } -> {
                chips += if (isGu) "આગળનો ક્વિઝ પ્રશ્ન પૂછો" else "Next quiz question"
                chips += if (isGu) "આજનો ગુજરાતી શ્લોક આપો" else "Daily Gujarati Shloka"
            }
            listOf("દસ્તાવેજ", "આયુષ્માન", "યોજના", "scheme", "checklist", "ચેકલિસ્ટ").any { it in q } -> {
                chips += if (isGu) "અરજી ક્યાં અને કેવી રીતે કરવી?" else "How & where to apply?"
            }
            listOf("રાઈડ", "પ્રવાસ", "ગામડે", "carpool", "ride").any { it in q } -> {
                chips += if (isGu) "રાઈડ શેર WhatsApp સંદેશ લખો" else "Draft ride-share WhatsApp msg"
            }
            else -> {
                chips += if (isGu) "આજનો સુવિચાર અને તિથિ" else "Today's Tithi & Suvichar"
                chips += if (isGu) "આ મહિનાના જન્મદિવસ બતાવો" else "Show this month's birthdays"
            }
        }

        return chips.distinct().take(3)
    }
}
