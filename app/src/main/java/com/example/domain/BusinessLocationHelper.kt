package com.example.domain

import com.example.data.AppLanguage
import com.example.data.FamilyBusiness
import com.example.data.FamilyMember
import com.example.data.UserRole
import java.net.URLEncoder
import java.util.Locale

/**
 * Pure Kotlin helper for Business Directory shop location resolution, Google Maps coordinate
 * extraction, owner/Super-Admin permission gating, occupation badges, and Digital Visiting Card text.
 */
object BusinessLocationHelper {

    private val coordPairRegex = Regex("""(-?\d{1,2}\.\d{3,8})\s*,\s*(-?\d{1,3}\.\d{3,8})""")
    private val atCoordRegex = Regex("""@(-?\d{1,2}\.\d{3,8}),(-?\d{1,3}\.\d{3,8})""")
    private val queryCoordRegex = Regex("""(?:q|query|ll)=(-?\d{1,2}\.\d{3,8})(?:,|%2C)(-?\d{1,3}\.\d{3,8})""", RegexOption.IGNORE_CASE)

    fun isValidCoordinates(lat: Double?, lng: Double?): Boolean {
        if (lat == null || lng == null) return false
        if (lat.isNaN() || lng.isNaN()) return false
        if (lat == 0.0 && lng == 0.0) return false
        return lat in -90.0..90.0 && lng in -180.0..180.0
    }

    /**
     * Builds the canonical Google Maps link from exact coordinates (`lat`, `lng`).
     */
    fun buildGoogleMapsCoordinateUrl(lat: Double, lng: Double): String {
        val latStr = String.format(Locale.US, "%.6f", lat)
        val lngStr = String.format(Locale.US, "%.6f", lng)
        return "https://www.google.com/maps/search/?api=1&query=$latStr,$lngStr"
    }

    /**
     * Attempts to extract `(lat, lng)` from a pasted Google Maps URL or raw "lat, lng" string.
     */
    fun parseCoordinatesFromInput(raw: String): Pair<Double, Double>? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val match = queryCoordRegex.find(trimmed)
            ?: atCoordRegex.find(trimmed)
            ?: coordPairRegex.find(trimmed)
            ?: return null
        val lat = match.groupValues[1].toDoubleOrNull() ?: return null
        val lng = match.groupValues[2].toDoubleOrNull() ?: return null
        return if (isValidCoordinates(lat, lng)) lat to lng else null
    }

    /**
     * Resolves the best navigation URL when the user taps "📍 મેપ" on a business card:
     * 1. Exact saved shop coordinates (`lat`, `lng`) -> `https://www.google.com/maps/search/?api=1&query={lat},{lng}`
     * 2. Saved sanitized Google Maps URL (`mapsUrl`)
     * 3. Fallback search query using full shop name, address, and city
     */
    fun resolveShopMapUrl(business: FamilyBusiness): String {
        if (isValidCoordinates(business.lat, business.lng)) {
            return buildGoogleMapsCoordinateUrl(business.lat!!, business.lng!!)
        }
        val parsedFromUrl = parseCoordinatesFromInput(business.mapsUrl)
        if (parsedFromUrl != null) {
            return buildGoogleMapsCoordinateUrl(parsedFromUrl.first, parsedFromUrl.second)
        }
        val cleanUrl = ContactAndExportHelpers.sanitizeExternalWebUrl(business.mapsUrl)
        if (cleanUrl != null) {
            return cleanUrl
        }
        val fallbackQuery = listOf(business.businessName, business.address, business.city)
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("India", ignoreCase = true) }
            .distinct()
            .joinToString(", ")
            .ifBlank { business.businessName.ifBlank { "Gujarat, India" } }
        val encoded = URLEncoder.encode(fallbackQuery, "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    /**
     * Formats a clean village/city/area string for Business cards, avoiding generic standalone "India".
     */
    fun formatCleanShopLocation(business: FamilyBusiness): String {
        val cityClean = business.city.trim().takeUnless { isGenericCountryOnly(it) }.orEmpty()
        val addrParts = business.address
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() && !isGenericCountryOnly(it) }

        return when {
            cityClean.isNotBlank() && addrParts.isNotEmpty() -> {
                val firstArea = addrParts.firstOrNull { !it.equals(cityClean, ignoreCase = true) }
                if (!firstArea.isNullOrBlank()) "$firstArea, $cityClean" else cityClean
            }
            cityClean.isNotBlank() -> cityClean
            addrParts.isNotEmpty() -> addrParts.take(2).joinToString(", ")
            isValidCoordinates(business.lat, business.lng) -> String.format(
                Locale.US,
                "%.4f, %.4f",
                business.lat,
                business.lng
            )
            else -> ""
        }
    }

    private fun isGenericCountryOnly(raw: String): Boolean {
        val lower = raw.trim().lowercase()
        return lower == "india" || lower == "ભારત" || lower == "bharat"
    }

    private const val OWNER_UID_PREFIX = "bagla_uid:"

    fun encodeOwnerUidInWebsite(existingWebsite: String, ownerUid: String): String {
        val cleanUid = ownerUid.trim()
        val cleanSite = existingWebsite.trim()
        if (cleanUid.isBlank()) return cleanSite
        if (cleanSite.isBlank() || cleanSite.startsWith(OWNER_UID_PREFIX)) {
            return "$OWNER_UID_PREFIX$cleanUid"
        }
        val baseSite = cleanSite.substringBefore("|$OWNER_UID_PREFIX").trim()
        return "$baseSite|$OWNER_UID_PREFIX$cleanUid"
    }

    fun extractOwnerUidFromWebsite(website: String): String {
        val clean = website.trim()
        val idx = clean.indexOf(OWNER_UID_PREFIX)
        if (idx < 0) return ""
        return clean.substring(idx + OWNER_UID_PREFIX.length).trim().take(128)
    }

    /**
     * Edit & Delete icons are visible ONLY to:
     * - Super Admin (`UserRole.SUPER_ADMIN` or bootstrapped `isAdmin`)
     * - The business owner who created the listing (`createdByUserId == currentUserId`,
     *   or legacy fallback matching ownerName when `createdByUserId` is blank)
     */
    fun canManageBusiness(
        business: FamilyBusiness,
        currentUserId: String,
        currentUserName: String,
        currentUserRole: UserRole,
        isSuperAdmin: Boolean
    ): Boolean {
        if (isSuperAdmin || currentUserRole == UserRole.SUPER_ADMIN) return true
        val effectiveOwnerUid = business.createdByUserId.ifBlank {
            extractOwnerUidFromWebsite(business.website)
        }
        if (currentUserId.isNotBlank() && effectiveOwnerUid.isNotBlank()) {
            return effectiveOwnerUid == currentUserId
        }
        // Legacy records created before createdByUserId existed: match exact owner name
        if (effectiveOwnerUid.isBlank() && currentUserName.isNotBlank() && business.ownerName.isNotBlank()) {
            val ownerLower = business.ownerName.trim().lowercase()
            val userLower = currentUserName.trim().lowercase()
            if (ownerLower == userLower) return true
            val transliteratedOwner = GujaratiTransliterator.transliterateToEnglish(business.ownerName).lowercase()
            if (transliteratedOwner == userLower) return true
        }
        return false
    }

    /**
     * Maps a business category or member occupation to a crisp visual emoji icon.
     */
    fun categoryEmoji(categoryOrProfession: String): String {
        val lower = categoryOrProfession.lowercase()
        return when {
            listOf("વનરક્ષક", "ફોરેસ્ટ", "forest", "vanrakshak").any { it in lower } -> "🌲"
            listOf("ડૉક્ટર", "ડોક્ટર", "હોસ્પિટલ", "મેડિકલ", "doctor", "medical", "hospital", "clinic", "pharma").any { it in lower } -> "🩺"
            listOf("ખેતી", "એગ્રો", "બિયારણ", "ડેરી", "પશુ", "agri", "farm", "dairy").any { it in lower } -> "🌾"
            listOf("કરિયાણા", "સ્ટોર", "દુકાન", "grocery", "mart", "shop").any { it in lower } -> "🛒"
            listOf("કાપડ", "રેડીમેડ", "textile", "garment", "cloth").any { it in lower } -> "👕"
            listOf("સોના", "ચાંદી", "જ્વેલર્સ", "હીરા", "gold", "jewel", "diamond").any { it in lower } -> "💎"
            listOf("કન્સ્ટ્રક્શન", "બિલ્ડર", "હાર્ડવેર", "સિમેન્ટ", "construction", "builder", "hardware", "real estate", "પ્રોપર્ટી").any { it in lower } -> "🏗️"
            listOf("શિક્ષણ", "ટ્યુશન", "સ્કૂલ", "શિક્ષક", "teacher", "education", "school", "college").any { it in lower } -> "📚"
            listOf("આઇટી", "સોફ્ટવેર", "કોમ્પ્યુટર", "મોબાઈલ", "software", "engineer", "it ", "computer", "mobile").any { it in lower } -> "💻"
            listOf("ટ્રાન્સપોર્ટ", "ટ્રાવેલ્સ", "ઓટો", "ગેરેજ", "transport", "travel", "auto", "car").any { it in lower } -> "🚗"
            listOf("હોટેલ", "રેસ્ટોરન્ટ", "કેટરિંગ", "મીઠાઈ", "hotel", "restaurant", "catering", "food", "sweet").any { it in lower } -> "🍽️"
            listOf("બેંક", "ફાઇનાન્સ", "વીમા", "સીએ", "વકીલ", "bank", "ca", "advocate", "lawyer", "insurance", "finance").any { it in lower } -> "⚖️"
            listOf("સરકારી", "પોલીસ", "government", "govt", "police", "officer").any { it in lower } -> "🏛️"
            listOf("ઇલેક્ટ્રિક", "પ્લમ્બર", "એસી", "electric", "plumb", "solar").any { it in lower } -> "⚡"
            listOf("બ્યુટી", "સલૂન", "ફોટો", "beauty", "salon", "photo", "event", "મંડપ").any { it in lower } -> "✨"
            else -> "🏢"
        }
    }

    /**
     * Builds the clean, non-redundant subtitle pill for Directory Professional cards,
     * e.g., "🌲 વનરક્ષક • જૂનાગઢ".
     */
    fun buildDirectoryOccupationPill(member: FamilyMember): String {
        val primaryRole = member.profession.trim()
            .ifBlank { member.businessName.trim() }
            .ifBlank { member.designation.trim() }
        val secondaryBiz = member.businessName.trim()
            .takeIf { it.isNotBlank() && !it.equals(primaryRole, ignoreCase = true) }
        val loc = member.primaryLocation().takeUnless { isGenericCountryOnly(it) }.orEmpty()
        val emoji = categoryEmoji("$primaryRole ${secondaryBiz.orEmpty()}")
        val parts = listOfNotNull(
            primaryRole.takeIf { it.isNotBlank() },
            secondaryBiz,
            loc.takeIf { it.isNotBlank() }
        ).distinct()
        return if (parts.isEmpty()) "" else "$emoji ${parts.joinToString(" • ")}"
    }

    /**
     * Formats the Digital Visiting Card text for WhatsApp sharing or Clipboard copying.
     */
    fun buildVisitingCardShareText(business: FamilyBusiness, language: AppLanguage): String {
        val isGu = language == AppLanguage.GUJARATI
        val mapLink = resolveShopMapUrl(business)
        val locationLabel = formatCleanShopLocation(business).ifBlank { business.address.trim() }
        return buildString {
            appendLine(if (isGu) "બગલા પરિવાર — ડિજિટલ વિઝિટિંગ કાર્ડ" else "BAGLA PARIVAR — DIGITAL VISITING CARD")
            appendLine()
            appendLine("${if (isGu) "વ્યવસાય" else "Business"}: ${business.businessName}")
            if (business.category.isNotBlank()) {
                appendLine("${if (isGu) "શ્રેણી" else "Category"}: ${business.category}")
            }
            if (business.ownerName.isNotBlank()) {
                appendLine("${if (isGu) "માલિક" else "Owner"}: ${business.ownerName}")
            }
            val contact = business.phone.ifBlank { business.whatsappNumber }.trim()
            if (contact.isNotBlank()) {
                appendLine("${if (isGu) "ફોન" else "Phone"}: $contact")
            }
            if (locationLabel.isNotBlank()) {
                appendLine("${if (isGu) "સ્થળ" else "Location"}: $locationLabel")
            }
            if (business.familyDiscount.isNotBlank()) {
                appendLine("${if (isGu) "પરિવાર વિશેષ ઓફર" else "Family Offer"}: ${business.familyDiscount}")
            }
            if (business.openingHours.isNotBlank()) {
                appendLine("${if (isGu) "સમય" else "Hours"}: ${business.openingHours}")
            }
            appendLine("${if (isGu) "Google Maps લોકેશન" else "Google Maps Location"}: $mapLink")
        }.trim()
    }
}
