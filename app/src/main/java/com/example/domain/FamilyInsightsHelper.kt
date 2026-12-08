package com.example.domain

import com.example.data.AppLanguage
import com.example.data.FamilyMember
import java.util.Calendar

data class UpcomingCelebration(
    val member: FamilyMember,
    val isBirthday: Boolean,
    val dateString: String,
    val daysRemaining: Int
)

object FamilyInsightsHelper {

    /**
     * Returns medically compatible donor blood groups for a recipient blood group.
     */
    fun compatibleDonorGroups(recipientGroup: String): List<String> = when (recipientGroup) {
        "O-" -> listOf("O-")
        "O+" -> listOf("O+", "O-")
        "A-" -> listOf("A-", "O-")
        "A+" -> listOf("A+", "A-", "O+", "O-")
        "B-" -> listOf("B-", "O-")
        "B+" -> listOf("B+", "B-", "O+", "O-")
        "AB-" -> listOf("AB-", "A-", "B-", "O-")
        "AB+" -> listOf("AB+", "AB-", "A+", "A-", "B+", "B-", "O+", "O-")
        else -> emptyList()
    }

    /**
     * Parses YYYY-MM-DD or MM-DD and calculates days remaining until the next annual occurrence.
     * Returns null if the date cannot be parsed.
     */
    fun daysUntilNextAnnualDate(dateStr: String): Int? {
        val parts = dateStr.trim().split("-", "/")
        val (month, day) = when {
            parts.size == 3 -> {
                val m = parts[1].toIntOrNull() ?: return null
                val d = parts[2].toIntOrNull() ?: return null
                m to d
            }
            parts.size == 2 -> {
                val m = parts[0].toIntOrNull() ?: return null
                val d = parts[1].toIntOrNull() ?: return null
                m to d
            }
            else -> return null
        }
        if (month !in 1..12 || day !in 1..31) return null

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val next = Calendar.getInstance().apply {
            set(Calendar.YEAR, today.get(Calendar.YEAR))
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (next.before(today)) {
            next.add(Calendar.YEAR, 1)
        }
        val diffMillis = next.timeInMillis - today.timeInMillis
        return (diffMillis / (1000L * 60L * 60L * 24L)).toInt()
    }

    fun upcomingCelebrations(members: List<FamilyMember>): List<UpcomingCelebration> {
        val list = mutableListOf<UpcomingCelebration>()
        members.forEach { member ->
            if (member.birthDate.isNotBlank()) {
                val days = daysUntilNextAnnualDate(member.birthDate)
                if (days != null) {
                    list.add(UpcomingCelebration(member, isBirthday = true, member.birthDate, days))
                }
            }
            if (member.anniversaryDate.isNotBlank()) {
                val days = daysUntilNextAnnualDate(member.anniversaryDate)
                if (days != null) {
                    list.add(UpcomingCelebration(member, isBirthday = false, member.anniversaryDate, days))
                }
            }
        }
        return list.sortedBy { it.daysRemaining }
    }

    fun buildDirectoryExportReport(members: List<FamilyMember>, language: AppLanguage): String {
        val isGu = language == AppLanguage.GUJARATI
        val sb = StringBuilder()
        sb.appendLine("========================================")
        sb.appendLine(if (isGu) "બગલા પરિવાર (BAGLA PARIVAR) – પરિવાર રિપોર્ટ" else "BAGLA PARIVAR – Family Directory Report")
        sb.appendLine(if (isGu) "કુલ સભ્યો: ${members.size}" else "Total Members: ${members.size}")
        sb.appendLine("========================================")
        val byBranch = members.groupBy { it.branchName.ifBlank { "મુખ્ય શાખા" } }.toSortedMap()
        byBranch.forEach { (branch, list) ->
            sb.appendLine()
            sb.appendLine("▸ $branch (${list.size})")
            list.forEachIndexed { idx, m ->
                val work = listOf(m.profession, m.businessName).filter { it.isNotBlank() }.joinToString(" - ")
                sb.appendLine(
                    "  ${idx + 1}. ${m.displayName(language)} | " +
                        "${if (isGu) "પેઢી" else "Gen"} ${m.generation} | " +
                        "Blood: ${m.bloodGroup}" +
                        (if (m.city.isNotBlank()) " | ${m.city}" else "") +
                        (if (m.phone.isNotBlank()) " | ${m.phone}" else "") +
                        (if (work.isNotBlank()) " | $work" else "")
                )
            }
        }
        return sb.toString()
    }
}
