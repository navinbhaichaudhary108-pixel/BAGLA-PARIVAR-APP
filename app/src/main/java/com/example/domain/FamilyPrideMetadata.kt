package com.example.domain

import com.example.data.CommunityRecord
import com.example.data.PRIDE_DEPT_ENG_IT
import com.example.data.PRIDE_DEPT_FOREST
import com.example.data.PRIDE_DEPT_GOVT
import com.example.data.PRIDE_DEPT_LAW_CA
import com.example.data.PRIDE_DEPT_MEDICAL
import com.example.data.PRIDE_DEPT_OTHER
import com.example.data.PRIDE_DEPT_POLICE

enum class PrideDepartmentType(
    val canonicalCategory: String,
    val emoji: String,
    val guShortLabel: String,
    val enShortLabel: String
) {
    FOREST(PRIDE_DEPT_FOREST, "🌳", "ફોરેસ્ટ વિભાગ", "Forest Department"),
    POLICE(PRIDE_DEPT_POLICE, "👮", "પોલીસ વિભાગ", "Police Department"),
    GOVERNMENT(PRIDE_DEPT_GOVT, "🏛️", "સરકારી વિભાગ", "Government Department"),
    MEDICAL(PRIDE_DEPT_MEDICAL, "🩺", "મેડિકલ & હેલ્થકેર", "Medical & Healthcare"),
    LAW_CA(PRIDE_DEPT_LAW_CA, "⚖️", "કાયદો, CA & ફાઇનાન્સ", "Law, CA & Finance"),
    ENGINEERING_IT(PRIDE_DEPT_ENG_IT, "⚙️", "એન્જિનિયરિંગ & IT", "Engineering & IT"),
    OTHER(PRIDE_DEPT_OTHER, "✨", "અન્ય ક્ષેત્ર", "Other");

    companion object {
        fun fromCategory(rawCategory: String): PrideDepartmentType {
            val lower = rawCategory.trim().lowercase()
            return when {
                lower.contains("forest") || lower.contains("ફોરેસ્ટ") || lower.contains("વન") -> FOREST
                lower.contains("police") || lower.contains("પોલીસ") || lower.contains("psi") -> POLICE
                lower.contains("government") || lower.contains("સરકારી") || lower.contains("ias") || lower.contains("gpsc") -> GOVERNMENT
                lower.contains("medical") || lower.contains("doctor") || lower.contains("healthcare") || lower.contains("ડૉક્ટર") -> MEDICAL
                lower.contains("law") || lower.contains("ca") || lower.contains("chartered") || lower.contains("finance") || lower.contains("વકીલ") -> LAW_CA
                lower.contains("engineer") || lower.contains("it") || lower.contains("એન્જિનિયર") -> ENGINEERING_IT
                else -> OTHER
            }
        }
    }
}

data class PrideDetailEntry(
    val label: String,
    val value: String
)

data class PrideStructuredInfo(
    val departmentType: PrideDepartmentType = PrideDepartmentType.GOVERNMENT,
    val displayDepartment: String = PRIDE_DEPT_GOVT,
    val customDepartmentName: String = "",
    val degreeOrDesignation: String = "",
    val nativeVillage: String = "",
    val postingLocation: String = "",
    // Medical
    val specialization: String = "",
    val hospitalName: String = "",
    // Forest
    val beat: String = "",
    val round: String = "",
    val range: String = "",
    val division: String = "",
    // Police
    val policeStation: String = "",
    val circle: String = "",
    // Shared / Govt / Police
    val district: String = "",
    val officeName: String = "",
    val taluka: String = "",
    // Law, Eng & IT, Other
    val institutionName: String = "",
    val workAreaCity: String = "",
    // Optional achievement note
    val achievementNote: String = ""
) {
    fun buildDepartmentBadgeText(): String {
        val emoji = FamilyPrideMetadata.departmentEmoji(displayDepartment)
        return buildString {
            append(emoji)
            append(" ")
            append(displayDepartment.ifBlank { departmentType.canonicalCategory })
            if (degreeOrDesignation.isNotBlank()) {
                append(" • ")
                append(degreeOrDesignation)
            }
        }
    }

    fun buildDutyDetailEntries(isGu: Boolean = true): List<PrideDetailEntry> {
        val entries = mutableListOf<PrideDetailEntry>()
        when (departmentType) {
            PrideDepartmentType.FOREST -> {
                if (beat.isNotBlank()) entries += PrideDetailEntry(if (isGu) "બીટ:" else "Beat:", beat)
                if (round.isNotBlank()) entries += PrideDetailEntry(if (isGu) "રાઉન્ડ:" else "Round:", round)
                if (range.isNotBlank()) entries += PrideDetailEntry(if (isGu) "રેન્જ:" else "Range:", range)
                if (division.isNotBlank()) entries += PrideDetailEntry(if (isGu) "ડિવિઝન:" else "Division:", division)
            }
            PrideDepartmentType.MEDICAL -> {
                if (specialization.isNotBlank()) entries += PrideDetailEntry(if (isGu) "વિશેષતા:" else "Specialty:", specialization)
                if (hospitalName.isNotBlank()) entries += PrideDetailEntry(if (isGu) "હોસ્પિટલ:" else "Hospital:", hospitalName)
            }
            PrideDepartmentType.POLICE -> {
                if (policeStation.isNotBlank()) entries += PrideDetailEntry(if (isGu) "સ્ટેશન:" else "Station:", policeStation)
                if (circle.isNotBlank()) entries += PrideDetailEntry(if (isGu) "સર્કલ:" else "Circle:", circle)
                if (district.isNotBlank()) entries += PrideDetailEntry(if (isGu) "જિલ્લો:" else "District:", district)
            }
            PrideDepartmentType.GOVERNMENT -> {
                if (officeName.isNotBlank()) entries += PrideDetailEntry(if (isGu) "કચેરી:" else "Office:", officeName)
                if (taluka.isNotBlank()) entries += PrideDetailEntry(if (isGu) "તાલુકો:" else "Taluka:", taluka)
                if (district.isNotBlank()) entries += PrideDetailEntry(if (isGu) "જિલ્લો:" else "District:", district)
            }
            PrideDepartmentType.LAW_CA, PrideDepartmentType.ENGINEERING_IT, PrideDepartmentType.OTHER -> {
                if (institutionName.isNotBlank()) entries += PrideDetailEntry(if (isGu) "સંસ્થા:" else "Firm / Org:", institutionName)
                if (workAreaCity.isNotBlank()) entries += PrideDetailEntry(if (isGu) "કાર્યક્ષેત્ર:" else "Work City:", workAreaCity)
            }
        }
        return entries
    }

    fun buildPostingSummaryLine(isGu: Boolean = true): String {
        val parts = mutableListOf<String>()
        when (departmentType) {
            PrideDepartmentType.FOREST -> {
                if (beat.isNotBlank()) parts += "${if (isGu) "બીટ" else "Beat"}: $beat"
                if (round.isNotBlank()) parts += "${if (isGu) "રાઉન્ડ" else "Round"}: $round"
                if (range.isNotBlank()) parts += "${if (isGu) "રેન્જ" else "Range"}: $range"
                if (division.isNotBlank()) parts += "${if (isGu) "ડિવિઝન" else "Division"}: $division"
            }
            PrideDepartmentType.MEDICAL -> {
                if (specialization.isNotBlank()) parts += specialization
                if (hospitalName.isNotBlank()) parts += hospitalName
            }
            PrideDepartmentType.POLICE -> {
                if (policeStation.isNotBlank()) parts += policeStation
                if (circle.isNotBlank()) parts += "${if (isGu) "સર્કલ" else "Circle"}: $circle"
                if (district.isNotBlank()) parts += "${if (isGu) "જિલ્લો" else "Dist."}: $district"
            }
            PrideDepartmentType.GOVERNMENT -> {
                if (officeName.isNotBlank()) parts += officeName
                if (taluka.isNotBlank()) parts += "${if (isGu) "તા." else "Tal."}: $taluka"
                if (district.isNotBlank()) parts += "${if (isGu) "જિ." else "Dist."}: $district"
            }
            PrideDepartmentType.LAW_CA, PrideDepartmentType.ENGINEERING_IT -> {
                if (institutionName.isNotBlank()) parts += institutionName
                if (workAreaCity.isNotBlank()) parts += workAreaCity
            }
            PrideDepartmentType.OTHER -> {
                if (institutionName.isNotBlank()) parts += institutionName
                if (workAreaCity.isNotBlank()) parts += workAreaCity
            }
        }
        return parts.joinToString(" • ")
    }
}

object FamilyPrideMetadata {

    const val CUSTOM_PILL_KEY = "__OTHER_CUSTOM__"

    val MEDICAL_PILLS = listOf(
        "MBBS",
        "BAMS",
        "BHMS",
        "BDS",
        "MD / MS",
        "B.Pharm / Pharmacist",
        "Nursing"
    )

    val FOREST_PILLS = listOf(
        "વનરક્ષક (Beat Guard)",
        "વનપાલ (Forester)",
        "RFO",
        "ACF",
        "DCF"
    )

    val POLICE_PILLS = listOf(
        "પોલીસ કોન્સ્ટેબલ",
        "હેડ કોન્સ્ટેબલ",
        "ASI",
        "PSI",
        "PI",
        "DySP / IPS"
    )

    val GOVERNMENT_PILLS = listOf(
        "તલાટી કમ મંત્રી",
        "ક્લાર્ક / સિનિયર ક્લાર્ક",
        "શિક્ષક / આચાર્ય",
        "મામલતદાર / નાયબ મામલતદાર",
        "GPSC / IAS અધિકારી"
    )

    val LAW_CA_PILLS = listOf(
        "Advocate (LLB / LLM)",
        "Chartered Accountant (CA)",
        "CS",
        "Tax Consultant",
        "Bank Officer"
    )

    val ENGINEERING_IT_PILLS = listOf(
        "B.E. / B.Tech",
        "M.Tech",
        "Diploma Engineer",
        "Software / IT Engineer",
        "Civil / Mechanical / Electrical"
    )

    fun quickPillsFor(dept: PrideDepartmentType): List<String> = when (dept) {
        PrideDepartmentType.MEDICAL -> MEDICAL_PILLS
        PrideDepartmentType.FOREST -> FOREST_PILLS
        PrideDepartmentType.POLICE -> POLICE_PILLS
        PrideDepartmentType.GOVERNMENT -> GOVERNMENT_PILLS
        PrideDepartmentType.LAW_CA -> LAW_CA_PILLS
        PrideDepartmentType.ENGINEERING_IT -> ENGINEERING_IT_PILLS
        PrideDepartmentType.OTHER -> emptyList()
    }

    /**
     * Normalizes legacy category labels (removing "Officers") while preserving custom user categories.
     */
    fun normalizeCategoryDisplay(rawCategory: String): String {
        val trimmed = rawCategory.trim()
        if (trimmed.isBlank()) return ""
        val lower = trimmed.lowercase()
        return when {
            lower == "forest department officers" || lower == "forest officers" -> PRIDE_DEPT_FOREST
            lower == "police officers" -> PRIDE_DEPT_POLICE
            lower == "government officers" -> PRIDE_DEPT_GOVT
            lower == "doctors" -> PRIDE_DEPT_MEDICAL
            lower == "lawyers" || lower == "ca" -> PRIDE_DEPT_LAW_CA
            lower == "engineers" -> PRIDE_DEPT_ENG_IT
            else -> trimmed
        }
    }

    fun departmentEmoji(rawCategory: String): String {
        val lower = rawCategory.trim().lowercase()
        return when {
            lower.contains("forest") || lower.contains("ફોરેસ્ટ") || lower.contains("વન") -> "🌳"
            lower.contains("police") || lower.contains("પોલીસ") || lower.contains("psi") -> "👮"
            lower.contains("government") || lower.contains("સરકારી") || lower.contains("ias") || lower.contains("gpsc") -> "🏛️"
            lower.contains("medical") || lower.contains("doctor") || lower.contains("ડૉક્ટર") || lower.contains("healthcare") -> "🩺"
            lower.contains("law") || lower.contains("ca") || lower.contains("finance") || lower.contains("વકીલ") -> "⚖️"
            lower.contains("engineer") || lower.contains("it") || lower.contains("એન્જિનિયર") -> "⚙️"
            lower.contains("teacher") || lower.contains("શિક્ષક") || lower.contains("education") || lower.contains("શિક્ષણ") -> "📚"
            lower.contains("bank") || lower.contains("બેંક") -> "🏦"
            lower.contains("agri") || lower.contains("કૃષિ") || lower.contains("ખેતી") -> "🌾"
            lower.contains("sport") || lower.contains("રમત") -> "🏅"
            else -> "✨"
        }
    }

    private const val LBL_NATIVE = "મૂળ ગામ:"
    private const val LBL_POSTING = "ફરજનું સ્થળ:"
    private const val LBL_SPECIALIZATION = "વિશેષતા:"
    private const val LBL_HOSPITAL = "હોસ્પિટલ / ક્લિનિક:"
    private const val LBL_BEAT = "બીટ:"
    private const val LBL_ROUND = "રાઉન્ડ:"
    private const val LBL_RANGE = "રેન્જ:"
    private const val LBL_DIVISION = "ડિવિઝન:"
    private const val LBL_STATION = "પોલીસ સ્ટેશન / ચોકી:"
    private const val LBL_CIRCLE = "સર્કલ / ડિવિઝન:"
    private const val LBL_DISTRICT = "જિલ્લો:"
    private const val LBL_OFFICE = "કચેરી / વિભાગ / શાળા:"
    private const val LBL_TALUKA = "તાલુકો:"
    private const val LBL_INSTITUTION = "સંસ્થા / ફર્મ / કંપની:"
    private const val LBL_WORK_CITY = "કાર્યક્ષેત્ર / શહેર:"
    private const val LBL_CUSTOM_DEPT = "વિભાગ / ક્ષેત્ર:"
    private const val LBL_NOTE = "નોંધ:"

    fun parse(record: CommunityRecord): PrideStructuredInfo {
        val normalizedDept = normalizeCategoryDisplay(record.category)
        val deptType = PrideDepartmentType.fromCategory(normalizedDept)
        val lines = record.details.lines().map { it.trim() }.filter { it.isNotBlank() }

        var nativeVillage = ""
        var postingLocation = ""
        var specialization = ""
        var hospitalName = ""
        var beat = ""
        var round = ""
        var range = ""
        var division = ""
        var policeStation = ""
        var circle = ""
        var district = ""
        var officeName = ""
        var taluka = ""
        var institutionName = ""
        var workAreaCity = ""
        var customDeptName = if (deptType == PrideDepartmentType.OTHER &&
            normalizedDept != PRIDE_DEPT_OTHER &&
            !normalizedDept.equals("અન્ય", ignoreCase = true)
        ) normalizedDept else ""

        val freeformNoteLines = mutableListOf<String>()

        for (line in lines) {
            when {
                line.startsWith(LBL_NATIVE) -> nativeVillage = line.removePrefix(LBL_NATIVE).trim()
                line.startsWith(LBL_POSTING) -> postingLocation = line.removePrefix(LBL_POSTING).trim()
                line.startsWith(LBL_SPECIALIZATION) -> specialization = line.removePrefix(LBL_SPECIALIZATION).trim()
                line.startsWith(LBL_HOSPITAL) -> hospitalName = line.removePrefix(LBL_HOSPITAL).trim()
                line.startsWith(LBL_BEAT) -> beat = line.removePrefix(LBL_BEAT).trim()
                line.startsWith(LBL_ROUND) -> round = line.removePrefix(LBL_ROUND).trim()
                line.startsWith(LBL_RANGE) -> range = line.removePrefix(LBL_RANGE).trim()
                line.startsWith(LBL_DIVISION) -> division = line.removePrefix(LBL_DIVISION).trim()
                line.startsWith(LBL_STATION) -> policeStation = line.removePrefix(LBL_STATION).trim()
                line.startsWith(LBL_CIRCLE) -> circle = line.removePrefix(LBL_CIRCLE).trim()
                line.startsWith(LBL_DISTRICT) -> district = line.removePrefix(LBL_DISTRICT).trim()
                line.startsWith(LBL_OFFICE) -> officeName = line.removePrefix(LBL_OFFICE).trim()
                line.startsWith(LBL_TALUKA) -> taluka = line.removePrefix(LBL_TALUKA).trim()
                line.startsWith(LBL_INSTITUTION) -> institutionName = line.removePrefix(LBL_INSTITUTION).trim()
                line.startsWith(LBL_WORK_CITY) -> workAreaCity = line.removePrefix(LBL_WORK_CITY).trim()
                line.startsWith(LBL_CUSTOM_DEPT) -> {
                    val v = line.removePrefix(LBL_CUSTOM_DEPT).trim()
                    if (v.isNotBlank()) customDeptName = v
                }
                line.startsWith(LBL_NOTE) -> freeformNoteLines += line.removePrefix(LBL_NOTE).trim()
                else -> freeformNoteLines += line
            }
        }

        // Fallback gracefully for legacy records that only stored text in record.location
        if (nativeVillage.isBlank() && postingLocation.isBlank() && record.location.isNotBlank()) {
            val parts = record.location.split("→").map { it.trim() }.filter { it.isNotBlank() }
            if (parts.size >= 2) {
                nativeVillage = parts[0]
                postingLocation = parts[1]
            } else {
                nativeVillage = record.location.trim()
            }
        }

        val resolvedDisplayDept = when {
            deptType == PrideDepartmentType.OTHER && customDeptName.isNotBlank() -> customDeptName
            normalizedDept.isNotBlank() -> normalizedDept
            else -> deptType.canonicalCategory
        }

        return PrideStructuredInfo(
            departmentType = deptType,
            displayDepartment = resolvedDisplayDept,
            customDepartmentName = customDeptName,
            degreeOrDesignation = record.subtitle.trim(),
            nativeVillage = nativeVillage,
            postingLocation = postingLocation,
            specialization = specialization,
            hospitalName = hospitalName,
            beat = beat,
            round = round,
            range = range,
            division = division,
            policeStation = policeStation,
            circle = circle,
            district = district,
            officeName = officeName,
            taluka = taluka,
            institutionName = institutionName,
            workAreaCity = workAreaCity,
            achievementNote = freeformNoteLines.joinToString("\n").trim()
        )
    }

    /**
     * Encodes structured form inputs back into clean, readable CommunityRecord fields
     * (`category`, `subtitle`, `location`, `details`) for seamless Firestore sync & search.
     */
    fun applyToRecord(
        base: CommunityRecord,
        info: PrideStructuredInfo
    ): CommunityRecord {
        val categoryToSave = if (info.departmentType == PrideDepartmentType.OTHER) {
            info.customDepartmentName.trim().ifBlank { PRIDE_DEPT_OTHER }
        } else {
            info.departmentType.canonicalCategory
        }

        val cleanNative = info.nativeVillage.trim()
        val cleanPosting = info.postingLocation.trim()
        val combinedLocation = listOf(cleanNative, cleanPosting)
            .filter { it.isNotBlank() }
            .joinToString(" → ")

        val encodedDetails = buildList {
            if (cleanNative.isNotBlank()) add("$LBL_NATIVE $cleanNative")
            if (cleanPosting.isNotBlank()) add("$LBL_POSTING $cleanPosting")
            when (info.departmentType) {
                PrideDepartmentType.MEDICAL -> {
                    if (info.specialization.isNotBlank()) add("$LBL_SPECIALIZATION ${info.specialization.trim()}")
                    if (info.hospitalName.isNotBlank()) add("$LBL_HOSPITAL ${info.hospitalName.trim()}")
                }
                PrideDepartmentType.FOREST -> {
                    if (info.beat.isNotBlank()) add("$LBL_BEAT ${info.beat.trim()}")
                    if (info.round.isNotBlank()) add("$LBL_ROUND ${info.round.trim()}")
                    if (info.range.isNotBlank()) add("$LBL_RANGE ${info.range.trim()}")
                    if (info.division.isNotBlank()) add("$LBL_DIVISION ${info.division.trim()}")
                }
                PrideDepartmentType.POLICE -> {
                    if (info.policeStation.isNotBlank()) add("$LBL_STATION ${info.policeStation.trim()}")
                    if (info.circle.isNotBlank()) add("$LBL_CIRCLE ${info.circle.trim()}")
                    if (info.district.isNotBlank()) add("$LBL_DISTRICT ${info.district.trim()}")
                }
                PrideDepartmentType.GOVERNMENT -> {
                    if (info.officeName.isNotBlank()) add("$LBL_OFFICE ${info.officeName.trim()}")
                    if (info.taluka.isNotBlank()) add("$LBL_TALUKA ${info.taluka.trim()}")
                    if (info.district.isNotBlank()) add("$LBL_DISTRICT ${info.district.trim()}")
                }
                PrideDepartmentType.LAW_CA, PrideDepartmentType.ENGINEERING_IT -> {
                    if (info.institutionName.isNotBlank()) add("$LBL_INSTITUTION ${info.institutionName.trim()}")
                    if (info.workAreaCity.isNotBlank()) add("$LBL_WORK_CITY ${info.workAreaCity.trim()}")
                }
                PrideDepartmentType.OTHER -> {
                    if (info.customDepartmentName.isNotBlank()) add("$LBL_CUSTOM_DEPT ${info.customDepartmentName.trim()}")
                    if (info.institutionName.isNotBlank()) add("$LBL_INSTITUTION ${info.institutionName.trim()}")
                    if (info.workAreaCity.isNotBlank()) add("$LBL_WORK_CITY ${info.workAreaCity.trim()}")
                }
            }
            if (info.achievementNote.isNotBlank()) {
                add("$LBL_NOTE ${info.achievementNote.trim()}")
            }
        }.joinToString("\n")

        return base.copy(
            moduleType = "PRIDE_VIP",
            category = categoryToSave,
            subtitle = info.degreeOrDesignation.trim(),
            location = combinedLocation,
            details = encodedDetails
        )
    }
}
