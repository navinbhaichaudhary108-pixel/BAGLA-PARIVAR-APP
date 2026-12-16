package com.example.domain

import com.example.data.CommunityRecord
import java.util.Locale

data class NoticeCategoryDisplay(
    val code: String,
    val emoji: String,
    val label: String,
    val accentColorHex: Long,
    val isUrgent: Boolean
)

data class BulletinFeedEvaluation(
    val unreadCount: Int,
    val newlyArrivedNotices: List<CommunityRecord>,
    val topPinnedNotice: CommunityRecord?,
    val latestNoticeMillis: Long,
    val baselineTimestampToPersist: Long?
)

/**
 * Pure JVM-testable logic for tracking unseen family bulletins, filtering self-authored
 * posts, suppressing initial-load historical spam, identifying urgent/pinned items,
 * and formatting bilingual category metadata.
 */
object BulletinNotificationHelper {

    const val BULLETIN_CATEGORY_PREFIX = "BULLETIN_POST:"
    const val AUTO_DISMISS_MILLIS = 8_000L

    fun isBulletinOrAlertNotice(record: CommunityRecord): Boolean {
        if (record.category.startsWith(BULLETIN_CATEGORY_PREFIX, ignoreCase = true)) return true
        return record.moduleType.equals("SOS_ALERT", ignoreCase = true) &&
            record.status.equals("ACTIVE", ignoreCase = true)
    }

    fun extractCreatedAtMillis(record: CommunityRecord): Long {
        val ts = record.createdAt ?: return 0L
        return ts.seconds * 1000L + (ts.nanoseconds / 1_000_000L)
    }

    fun isUrgentNotice(record: CommunityRecord): Boolean {
        if (record.moduleType.equals("SOS_ALERT", ignoreCase = true) &&
            record.status.equals("ACTIVE", ignoreCase = true)
        ) {
            return true
        }
        val code = record.category
            .removePrefix(BULLETIN_CATEGORY_PREFIX)
            .uppercase(Locale.US)
        return code == "URGENT_HELP"
    }

    fun isPinnedNotice(record: CommunityRecord): Boolean {
        return record.category.startsWith(BULLETIN_CATEGORY_PREFIX, ignoreCase = true) && record.verified
    }

    fun isAuthoredByCurrentUser(record: CommunityRecord, currentUserId: String): Boolean {
        val uid = currentUserId.trim()
        val authorId = record.createdBy.trim()
        return uid.isNotBlank() && authorId.isNotBlank() && authorId.equals(uid, ignoreCase = true)
    }

    fun categoryDisplayInfo(record: CommunityRecord, isGu: Boolean): NoticeCategoryDisplay {
        if (record.moduleType.equals("SOS_ALERT", ignoreCase = true)) {
            return NoticeCategoryDisplay(
                code = "SOS_ALERT",
                emoji = "🚨",
                label = if (isGu) "તાત્કાલિક SOS મદદ" else "Emergency SOS Alert",
                accentColorHex = 0xFFDC2626L,
                isUrgent = true
            )
        }
        val code = record.category
            .removePrefix(BULLETIN_CATEGORY_PREFIX)
            .uppercase(Locale.US)
        return when (code) {
            "URGENT_HELP" -> NoticeCategoryDisplay(
                code = "URGENT_HELP",
                emoji = "🩸",
                label = if (isGu) "તાત્કાલિક મદદ / રક્તદાન" else "Urgent Help / Blood Need",
                accentColorHex = 0xFFDC2626L,
                isUrgent = true
            )
            "CONDOLENCE" -> NoticeCategoryDisplay(
                code = "CONDOLENCE",
                emoji = "🙏",
                label = if (isGu) "શોક સમાચાર / બેસણું" else "Condolence / Besnu",
                accentColorHex = 0xFF475569L,
                isUrgent = false
            )
            "CONGRATS" -> NoticeCategoryDisplay(
                code = "CONGRATS",
                emoji = "🏆",
                label = if (isGu) "અભિનંદન & સિદ્ધિ" else "Congratulations & Achievement",
                accentColorHex = 0xFFB45309L,
                isUrgent = false
            )
            "WEDDING" -> NoticeCategoryDisplay(
                code = "WEDDING",
                emoji = "💍",
                label = if (isGu) "સગાઈ & લગ્ન સમાચાર" else "Wedding & Engagement",
                accentColorHex = 0xFF9D174DL,
                isUrgent = false
            )
            else -> NoticeCategoryDisplay(
                code = "IMPORTANT",
                emoji = "📢",
                label = if (isGu) "મહત્વની સૂચના" else "Important Notice",
                accentColorHex = 0xFF1E4635L,
                isUrgent = false
            )
        }
    }

    fun formatBadgeCount(unreadCount: Int): String = when {
        unreadCount <= 0 -> ""
        unreadCount > 9 -> "9+"
        else -> unreadCount.toString()
    }

    fun evaluateBulletinFeedState(
        records: List<CommunityRecord>,
        currentUserId: String,
        lastSeenTimestampMillis: Long,
        alreadyNotifiedIds: Set<String>,
        dismissedPinnedIds: Set<String>,
        hasInitializedBaseline: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): BulletinFeedEvaluation {
        val relevant = records
            .filter(::isBulletinOrAlertNotice)
            .sortedByDescending(::extractCreatedAtMillis)

        val maxCreatedAtMillis = relevant.maxOfOrNull(::extractCreatedAtMillis) ?: 0L

        val topPinnedNotice = relevant
            .firstOrNull { rec ->
                isPinnedNotice(rec) &&
                    rec.id.isNotBlank() &&
                    rec.id !in dismissedPinnedIds
            }

        // First install / fresh session with no saved timestamp: establish baseline without
        // spamming historical bulletins as live alerts.
        if (!hasInitializedBaseline && lastSeenTimestampMillis <= 0L) {
            val baseline = maxOf(maxCreatedAtMillis, nowMillis).coerceAtLeast(1L)
            return BulletinFeedEvaluation(
                unreadCount = 0,
                newlyArrivedNotices = emptyList(),
                topPinnedNotice = topPinnedNotice,
                latestNoticeMillis = maxCreatedAtMillis,
                baselineTimestampToPersist = baseline
            )
        }

        val effectiveLastSeen = lastSeenTimestampMillis.coerceAtLeast(0L)
        val unseenNotices = relevant.filter { rec ->
            val createdMs = extractCreatedAtMillis(rec)
            createdMs > effectiveLastSeen && !isAuthoredByCurrentUser(rec, currentUserId)
        }

        val newlyArrived = unseenNotices.filter { rec ->
            rec.id.isNotBlank() && rec.id !in alreadyNotifiedIds
        }

        return BulletinFeedEvaluation(
            unreadCount = unseenNotices.size,
            newlyArrivedNotices = newlyArrived,
            topPinnedNotice = topPinnedNotice,
            latestNoticeMillis = maxCreatedAtMillis,
            baselineTimestampToPersist = null
        )
    }
}
