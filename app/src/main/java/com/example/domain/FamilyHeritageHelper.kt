package com.example.domain

import com.example.data.CommunityRecord

data class HeritageCategorySpec(
    val code: String,
    val emoji: String,
    val guLabel: String,
    val enLabel: String,
    val id: String = code,
    val isCustom: Boolean = false
)

data class KuldeviHeroData(
    val kuldeviName: String,
    val gotra: String,
    val ancestralVillage: String,
    val darshanTimings: String,
    val festivalDates: String,
    val templeNote: String,
    val mapsQueryOrUrl: String
)

data class KuldeviHeroOverride(
    val kuldeviName: String = "",
    val gotra: String = "",
    val ancestralVillage: String = "",
    val templeDetails: String = "",
    val mapsQueryOrUrl: String = ""
) {
    fun hasAnyContent(): Boolean =
        kuldeviName.isNotBlank() ||
            gotra.isNotBlank() ||
            ancestralVillage.isNotBlank() ||
            templeDetails.isNotBlank() ||
            mapsQueryOrUrl.isNotBlank()
}

/**
 * Pure JVM-testable domain logic for the "પરિવાર વારસો" (Family Heritage) archive:
 * - Normalized 4-category mapping (preserving legacy Cloud/Local categories)
 * - Card deduplication
 * - Kuldevi Hero card defaults + saved override extraction
 * - Gujarati/English TTS & WhatsApp/System share formatting
 */
object FamilyHeritageHelper {

    const val CAT_KULDEVI = "કુળદેવી & મંદિર"
    const val CAT_ELDERS = "વડીલોની જીવનગાથા"
    const val CAT_RITUALS = "રીત-રિવાજ & તિથિ"
    const val CAT_PHOTOS = "ઐતિહાસિક ફોટા"

    val CATEGORIES: List<HeritageCategorySpec> = listOf(
        HeritageCategorySpec(
            code = CAT_KULDEVI,
            emoji = "🛕",
            guLabel = "કુળદેવી & મંદિર",
            enLabel = "Kuldevi & Temple"
        ),
        HeritageCategorySpec(
            code = CAT_ELDERS,
            emoji = "👴",
            guLabel = "વડીલોની જીવનગાથા",
            enLabel = "Elders' Biography"
        ),
        HeritageCategorySpec(
            code = CAT_RITUALS,
            emoji = "📜",
            guLabel = "રીત-રિવાજ & તિથિ",
            enLabel = "Rituals & Tithi"
        ),
        HeritageCategorySpec(
            code = CAT_PHOTOS,
            emoji = "🖼️",
            guLabel = "ઐતિહાસિક ફોટા",
            enLabel = "Historic Photos"
        )
    )

    val CATEGORY_CODES: List<String> = CATEGORIES.map { it.code }

    fun mergeCategories(customCategories: List<HeritageCategorySpec>): List<HeritageCategorySpec> {
        val defaultCodes = CATEGORIES.mapTo(HashSet()) { it.code.lowercase() }
        val uniqueCustom = LinkedHashMap<String, HeritageCategorySpec>()
        for (cat in customCategories) {
            val cleanCode = cat.code.trim()
            val cleanLabel = cat.guLabel.trim().ifBlank { cat.enLabel.trim() }
            if (cleanCode.isBlank() || cleanLabel.isBlank()) continue
            if (cleanCode.lowercase() in defaultCodes) continue
            val normalized = cat.copy(
                id = cat.id.trim().ifBlank { cleanCode },
                code = cleanCode,
                emoji = cat.emoji.trim().ifBlank { "📌" },
                guLabel = cleanLabel,
                enLabel = cat.enLabel.trim().ifBlank { cleanLabel },
                isCustom = true
            )
            uniqueCustom[normalized.id] = normalized
        }
        return CATEGORIES + uniqueCustom.values
    }

    fun normalizeCategoryCode(
        rawCategory: String,
        availableCategories: List<HeritageCategorySpec> = CATEGORIES
    ): String {
        val c = rawCategory.trim()
        if (c.isEmpty()) return CAT_KULDEVI
        availableCategories.firstOrNull {
            it.isCustom && (
                it.code.equals(c, ignoreCase = true) ||
                    it.id.equals(c, ignoreCase = true) ||
                    it.guLabel.equals(c, ignoreCase = true) ||
                    it.enLabel.equals(c, ignoreCase = true)
                )
        }?.let { return it.code }
        return when {
            c.equals(CAT_KULDEVI, ignoreCase = true) ||
                c.equals("Kuldevi", ignoreCase = true) ||
                c.equals("TEMPLE", ignoreCase = true) ||
                c.equals("મૂળ ગામ & ગોત્ર", ignoreCase = true) ||
                c.equals("Ancestral Village", ignoreCase = true) ||
                c.contains("કુળદેવી", ignoreCase = true) ||
                c.contains("મંદિર", ignoreCase = true) -> CAT_KULDEVI

            c.equals(CAT_ELDERS, ignoreCase = true) ||
                c.equals("Grandparents Biography", ignoreCase = true) ||
                c.equals("Family History", ignoreCase = true) ||
                c.contains("વડીલ", ignoreCase = true) ||
                c.contains("જીવનગાથા", ignoreCase = true) -> CAT_ELDERS

            c.equals(CAT_RITUALS, ignoreCase = true) ||
                c.equals("રીત-રિવાજો & પરંપરા", ignoreCase = true) ||
                c.equals("Traditions", ignoreCase = true) ||
                c.equals("Family Rules", ignoreCase = true) ||
                c.contains("રીત", ignoreCase = true) ||
                c.contains("તિથિ", ignoreCase = true) -> CAT_RITUALS

            c.equals(CAT_PHOTOS, ignoreCase = true) ||
                c.equals("જૂની યાદો & ફોટા", ignoreCase = true) ||
                c.contains("ફોટા", ignoreCase = true) ||
                c.contains("Photo", ignoreCase = true) -> CAT_PHOTOS

            else -> availableCategories.firstOrNull { it.code.equals(c, ignoreCase = true) }?.code
                ?: if (c.startsWith("custom_", ignoreCase = true)) c else CAT_ELDERS
        }
    }

    fun categorySpecFor(
        rawCategory: String,
        availableCategories: List<HeritageCategorySpec> = CATEGORIES
    ): HeritageCategorySpec {
        val normalized = normalizeCategoryCode(rawCategory, availableCategories)
        return availableCategories.firstOrNull {
            it.code.equals(normalized, ignoreCase = true) ||
                it.id.equals(normalized, ignoreCase = true)
        } ?: CATEGORIES.first()
    }

    fun matchesCategory(
        recordCategory: String,
        selectedCode: String?,
        availableCategories: List<HeritageCategorySpec> = CATEGORIES
    ): Boolean {
        if (selectedCode == null) return true
        return normalizeCategoryCode(recordCategory, availableCategories)
            .equals(selectedCode, ignoreCase = true)
    }

    /**
     * Filters to non-memorial HERITAGE_STORY records and removes duplicate cards
     * sharing the same ID or identical normalized (category, title, details).
     */
    fun filterAndDeduplicateRecords(
        records: List<CommunityRecord>,
        availableCategories: List<HeritageCategorySpec> = CATEGORIES
    ): List<CommunityRecord> {
        val heritageOnly = records.filter {
            it.moduleType == "HERITAGE_STORY" &&
                !it.category.startsWith("DADA_MEMORIAL_", ignoreCase = true)
        }
        val seenIds = HashSet<String>()
        val seenFingerprints = HashSet<String>()
        val result = ArrayList<CommunityRecord>(heritageOnly.size)

        // Prioritize richer entries (with photoUri / location / details) if duplicate fingerprints exist
        val prioritized = heritageOnly.sortedWith(
            compareByDescending<CommunityRecord> { it.photoUri.isNotBlank() }
                .thenByDescending { it.location.isNotBlank() }
                .thenByDescending { it.details.length }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )

        for (rec in prioritized) {
            if (rec.id.isNotBlank() && !seenIds.add(rec.id)) continue
            val normCat = normalizeCategoryCode(rec.category, availableCategories)
            val normTitle = rec.gujaratiTitle.ifBlank { rec.title }.trim().lowercase()
            val normDetails = rec.details.trim().lowercase()
            val fp = "$normCat|$normTitle|$normDetails"
            if (normTitle.isNotBlank() && !seenFingerprints.add(fp)) continue
            result.add(rec)
        }
        return result
    }

    fun resolveKuldeviHeroData(
        heritageRecords: List<CommunityRecord>,
        isGu: Boolean,
        heroOverride: KuldeviHeroOverride? = null
    ): KuldeviHeroData {
        val kuldeviRecord = heritageRecords.firstOrNull {
            val c = it.category.trim()
            c.equals(CAT_KULDEVI, ignoreCase = true) ||
                c.equals("Kuldevi", ignoreCase = true) ||
                c.contains("કુળદેવી", ignoreCase = true)
        }
        val villageRecord = heritageRecords.firstOrNull {
            val c = it.category.trim()
            c.equals("મૂળ ગામ & ગોત્ર", ignoreCase = true) ||
                c.equals("Ancestral Village", ignoreCase = true)
        }

        val defaultKuldevi = if (isGu) "ચામુંડા માઁ" else "Chamunda Maa"
        val defaultGotra = if (isGu) "ગોવદાભાઈ" else "Govdabhai"
        val defaultVillage = if (isGu) "રાણેસરી" else "Ranesari"

        val kuldeviName = heroOverride?.kuldeviName?.trim()?.takeIf { it.isNotBlank() }
            ?: kuldeviRecord?.let {
                if (isGu) it.gujaratiTitle.ifBlank { it.title } else it.title.ifBlank { it.gujaratiTitle }
            }?.trim()?.takeIf { it.isNotBlank() }
            ?: defaultKuldevi

        val gotra = heroOverride?.gotra?.trim()?.takeIf { it.isNotBlank() }
            ?: listOf(kuldeviRecord?.subtitle, villageRecord?.subtitle)
                .firstOrNull { !it.isNullOrBlank() }
                ?.trim()
            ?: defaultGotra

        val village = heroOverride?.ancestralVillage?.trim()?.takeIf { it.isNotBlank() }
            ?: listOf(
                villageRecord?.gujaratiTitle?.ifBlank { villageRecord.title },
                villageRecord?.location?.takeIf { !it.startsWith("http", ignoreCase = true) },
                kuldeviRecord?.location?.takeIf { !it.startsWith("http", ignoreCase = true) }
            ).firstOrNull { !it.isNullOrBlank() }?.trim()
            ?: defaultVillage

        val mapsQuery = heroOverride?.mapsQueryOrUrl?.trim()?.takeIf { it.isNotBlank() }
            ?: listOf(kuldeviRecord?.location, villageRecord?.location)
                .firstOrNull { !it.isNullOrBlank() }
                ?.trim()
            ?: "Chamunda Maa Temple, Ranesari, Gujarat"

        val darshanTimings = if (isGu) {
            "સવારે ૫:૩૦ થી ૧૨:૦૦ • સાંજે ૪:૦૦ થી રાત્રે ૮:૩૦"
        } else {
            "Morning 5:30 AM – 12:00 PM • Evening 4:00 PM – 8:30 PM"
        }
        val festivalDates = kuldeviRecord?.amountOrSeats?.trim()?.takeIf { it.isNotBlank() }
            ?: if (isGu) "ચૈત્ર & આસો નવરાત્રી (આઠમ હવન)" else "Chaitra & Aaso Navratri (Aatham Havan)"

        val templeNote = heroOverride?.templeDetails?.trim()?.takeIf { it.isNotBlank() }
            ?: kuldeviRecord?.details?.trim()?.takeIf { it.isNotBlank() }
            ?: if (isGu) {
                "બગલા પરિવારના કુળદેવી શ્રી ચામુંડા માતાજીનું પવિત્ર સ્થાનક."
            } else {
                "Sacred Kuldevi shrine of Bagla Parivar."
            }

        return KuldeviHeroData(
            kuldeviName = kuldeviName,
            gotra = gotra,
            ancestralVillage = village,
            darshanTimings = darshanTimings,
            festivalDates = festivalDates,
            templeNote = templeNote,
            mapsQueryOrUrl = mapsQuery
        )
    }

    fun buildShareTempleInfoText(heroData: KuldeviHeroData, isGu: Boolean): String {
        val mapsLink = if (heroData.mapsQueryOrUrl.startsWith("http", ignoreCase = true)) {
            heroData.mapsQueryOrUrl
        } else {
            "https://www.google.com/maps/search/?api=1&query=${java.net.URLEncoder.encode(heroData.mapsQueryOrUrl, "UTF-8")}"
        }
        return buildString {
            if (isGu) {
                appendLine("🛕 *${heroData.kuldeviName}* — બગલા પરિવાર કુળદેવી સ્થાનક")
                appendLine("🌿 ગોત્ર / કુળ: ${heroData.gotra}")
                appendLine("🏡 ગામ: ${heroData.ancestralVillage}")
                appendLine("⏰ દર્શન સમય: ${heroData.darshanTimings}")
                appendLine("🗓️ ઉત્સવ & હવન: ${heroData.festivalDates}")
                appendLine("📍 Google Maps: $mapsLink")
            } else {
                appendLine("🛕 *${heroData.kuldeviName}* — Bagla Parivar Kuldevi Temple")
                appendLine("🌿 Gotra / Clan: ${heroData.gotra}")
                appendLine("🏡 Village: ${heroData.ancestralVillage}")
                appendLine("⏰ Darshan Timings: ${heroData.darshanTimings}")
                appendLine("🗓️ Festivals & Havan: ${heroData.festivalDates}")
                appendLine("📍 Google Maps: $mapsLink")
            }
        }.trim()
    }

    fun extractYearOrTithiTag(record: CommunityRecord): String {
        return record.amountOrSeats.trim()
    }

    fun buildTtsNarrationText(record: CommunityRecord, isGu: Boolean): String {
        val title = if (isGu) {
            record.gujaratiTitle.ifBlank { record.title }
        } else {
            record.title.ifBlank { record.gujaratiTitle }
        }
        return buildString {
            append(title)
            val yearOrTithi = extractYearOrTithiTag(record)
            if (yearOrTithi.isNotBlank()) {
                append(". ")
                append(yearOrTithi)
            }
            if (record.subtitle.isNotBlank()) {
                append(". ")
                append(record.subtitle.trim())
            }
            if (record.location.isNotBlank() && !record.location.startsWith("http", ignoreCase = true)) {
                append(". ")
                append(record.location.trim())
            }
            if (record.details.isNotBlank()) {
                append(". ")
                append(record.details.trim())
            }
        }
    }

    fun buildShareHeritageText(record: CommunityRecord, isGu: Boolean): String {
        val spec = categorySpecFor(record.category)
        val title = if (isGu) {
            record.gujaratiTitle.ifBlank { record.title }
        } else {
            record.title.ifBlank { record.gujaratiTitle }
        }
        val yearOrTithi = extractYearOrTithiTag(record)
        return buildString {
            appendLine("🙏 બગલા પરિવાર વારસો — $title")
            appendLine("${spec.emoji} ${if (isGu) spec.guLabel else spec.enLabel}")
            if (yearOrTithi.isNotBlank()) appendLine("🗓️ $yearOrTithi")
            if (record.subtitle.isNotBlank()) appendLine("👤 ${record.subtitle.trim()}")
            if (record.location.isNotBlank()) appendLine("📍 ${record.location.trim()}")
            if (record.details.isNotBlank()) {
                appendLine()
                appendLine(record.details.trim())
            }
            appendLine()
            append("— BAGLA PARIVAR Digital Heritage Archive")
        }.trim()
    }
}
