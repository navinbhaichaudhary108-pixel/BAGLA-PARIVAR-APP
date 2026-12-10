package com.example.domain

/**
 * Pure-Kotlin real-time Gujarati Unicode (U+0A80..U+0AFF) to readable Indian-English
 * phonetic transliterator (e.g., "નવીનભાઈ" -> "Navinbhai", "ગીતાબેન" -> "Gitaben").
 */
object GujaratiTransliterator {

    private val independentVowels = mapOf(
        'અ' to "a",
        'આ' to "aa",
        'ઇ' to "i",
        'ઈ' to "i",
        'ઉ' to "u",
        'ઊ' to "u",
        'ઋ' to "ru",
        'એ' to "e",
        'ઐ' to "ai",
        'ઓ' to "o",
        'ઔ' to "au",
        'ઍ' to "e",
        'ઑ' to "o"
    )

    private val consonants = mapOf(
        'ક' to "k",
        'ખ' to "kh",
        'ગ' to "g",
        'ઘ' to "gh",
        'ઙ' to "ng",
        'ચ' to "ch",
        'છ' to "chh",
        'જ' to "j",
        'ઝ' to "jh",
        'ઞ' to "ny",
        'ટ' to "t",
        'ઠ' to "th",
        'ડ' to "d",
        'ઢ' to "dh",
        'ણ' to "n",
        'ત' to "t",
        'થ' to "th",
        'દ' to "d",
        'ધ' to "dh",
        'ન' to "n",
        'પ' to "p",
        'ફ' to "f",
        'બ' to "b",
        'ભ' to "bh",
        'મ' to "m",
        'ય' to "y",
        'ર' to "r",
        'લ' to "l",
        'ળ' to "l",
        'વ' to "v",
        'શ' to "sh",
        'ષ' to "sh",
        'સ' to "s",
        'હ' to "h"
    )

    private val matras = mapOf(
        'ા' to "a",
        'િ' to "i",
        'ી' to "i",
        'ુ' to "u",
        'ૂ' to "u",
        'ૃ' to "ru",
        'ે' to "e",
        'ૈ' to "ai",
        'ો' to "o",
        'ૌ' to "au",
        'ૅ' to "e",
        'ૉ' to "o"
    )

    private val gujaratiDigits = mapOf(
        '૦' to '0', '૧' to '1', '૨' to '2', '૩' to '3', '૪' to '4',
        '૫' to '5', '૬' to '6', '૭' to '7', '૮' to '8', '૯' to '9'
    )

    private val labials = setOf('પ', 'ફ', 'બ', 'ભ', 'મ')

    private const val VIRAMA = '્'
    private const val ANUSVARA = 'ં'
    private const val VISARGA = 'ઃ'
    private const val NUKTA = '઼'

    fun transliterateToEnglish(input: String): String {
        if (input.isBlank()) return ""
        val tokens = Regex("(\\s+)").split(input)
        val result = StringBuilder()
        var idx = 0
        while (idx < input.length) {
            if (input[idx].isWhitespace()) {
                result.append(input[idx])
                idx++
            } else {
                val start = idx
                while (idx < input.length && !input[idx].isWhitespace()) {
                    idx++
                }
                val word = input.substring(start, idx)
                result.append(transliterateWord(word))
            }
        }
        return result.toString()
    }

    private fun transliterateWord(word: String): String {
        if (word.none { it in '\u0A80'..'\u0AFF' }) {
            return word
        }

        // Common Gujarati surname / honorific refinements for natural spelling
        val exactOverrides = mapOf(
            "ચૌધરી" to "Chaudhary",
            "પટેલ" to "Patel",
            "પ્રજાપતિ" to "Prajapati",
            "બગલા" to "Bagla",
            "પરિવાર" to "Parivar",
            "શ્રી" to "Shree",
            "ભાઈ" to "Bhai",
            "બેન" to "Ben",
            "બહેન" to "Bahen",
            "કુમાર" to "Kumar"
        )
        exactOverrides[word]?.let { return it }

        val sb = StringBuilder()
        var i = 0
        val len = word.length

        while (i < len) {
            val ch = word[i]

            // Handle common conjuncts ક્ષ (ksh) and જ્ઞ (gn)
            if (ch == 'ક' && i + 2 < len && word[i + 1] == VIRAMA && word[i + 2] == 'ષ') {
                sb.append("ksh")
                i += 3
                i = appendVowelAfterConsonant(word, i, sb)
                continue
            }
            if (ch == 'જ' && i + 2 < len && word[i + 1] == VIRAMA && word[i + 2] == 'ઞ') {
                sb.append("gn")
                i += 3
                i = appendVowelAfterConsonant(word, i, sb)
                continue
            }

            // Handle common suffixes ભાઈ / બેન inside compound names (e.g. નવીનભાઈ -> Navinbhai)
            if (ch == 'ભ' && i + 2 < len && word[i + 1] == 'ા' && (word[i + 2] == 'ઈ' || word[i + 2] == 'ઇ')) {
                sb.append("bhai")
                i += 3
                continue
            }
            if (ch == 'બ' && i + 2 < len && word[i + 1] == 'ે' && word[i + 2] == 'ન' && i + 3 == len) {
                sb.append("ben")
                i += 3
                continue
            }

            when {
                ch in gujaratiDigits -> {
                    sb.append(gujaratiDigits[ch])
                    i++
                }
                ch in independentVowels -> {
                    // Use single "a" for word-initial આ followed by consonant+matra? Keep natural "a" when mid-word
                    val v = if (ch == 'આ' && i > 0) "a" else independentVowels.getValue(ch)
                    sb.append(v)
                    i++
                }
                ch in consonants -> {
                    sb.append(consonants.getValue(ch))
                    i++
                    if (i < len && word[i] == NUKTA) i++
                    i = appendVowelAfterConsonant(word, i, sb)
                }
                ch == ANUSVARA -> {
                    val next = word.getOrNull(i + 1)
                    sb.append(if (next in labials) "m" else "n")
                    i++
                }
                ch == VISARGA -> {
                    sb.append("h")
                    i++
                }
                ch == VIRAMA || ch == NUKTA -> {
                    i++
                }
                else -> {
                    sb.append(ch)
                    i++
                }
            }
        }

        val raw = sb.toString()
        if (raw.isEmpty()) return ""
        return raw.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase() else c.toString() }
    }

    private fun appendVowelAfterConsonant(word: String, nextIndex: Int, sb: StringBuilder): Int {
        val len = word.length
        if (nextIndex >= len) {
            // End of word: drop inherent 'a' (natural Indian-English schwa deletion)
            return nextIndex
        }
        val next = word[nextIndex]
        return when {
            next == VIRAMA -> nextIndex + 1
            next in matras -> {
                sb.append(matras.getValue(next))
                nextIndex + 1
            }
            next == ANUSVARA -> {
                // Keep inherent 'a' before anusvara (e.g. પંકજ -> Pankaj)
                sb.append("a")
                val after = word.getOrNull(nextIndex + 1)
                sb.append(if (after in labials) "m" else "n")
                nextIndex + 1
            }
            else -> {
                // Schwa deletion before common suffixes like ભાઈ / બેન or when followed by another syllable with a matra
                val remaining = word.substring(nextIndex)
                val beforeSuffix = remaining == "ભાઈ" || remaining == "ભાઇ" || remaining == "બેન" || remaining == "બહેન"
                val isMedialSchwaBeforeVowelSyllable =
                    sb.length >= 2 &&
                        word.getOrNull(nextIndex) in consonants &&
                        word.getOrNull(nextIndex + 1) in matras &&
                        word.getOrNull(nextIndex - 2) in matras
                if (!beforeSuffix && !isMedialSchwaBeforeVowelSyllable) {
                    sb.append("a")
                }
                nextIndex
            }
        }
    }
}
