package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FestivalTheme(val guLabel: String, val enLabel: String) {
    CLASSIC("રામ થીમ", "Ram Theme"),
    DIWALI("કૃષ્ણ થીમ", "Krishna Theme"),
    NAVRATRI("શિવ થીમ", "Shiv Theme"),
    UTTARAYAN("પ્રકૃતિ થીમ", "Prakriti Theme");

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.GUJARATI) guLabel else enLabel

    companion object {
        fun fromRaw(raw: String?): FestivalTheme = when (raw?.trim()?.uppercase()) {
            "CLASSIC", "RAM" -> CLASSIC
            "DIWALI", "KRISHNA" -> DIWALI
            "NAVRATRI", "SHIV" -> NAVRATRI
            "UTTARAYAN", "PRAKRITI" -> UTTARAYAN
            else -> CLASSIC
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FamilyBusiness(
    @DocumentId val id: String = "",
    val businessName: String = "",
    val subtitle: String = "",
    val ownerName: String = "",
    val category: String = "કરિયાણા & જનરલ સ્ટોર (Grocery & General Store)",
    val description: String = "",
    val phone: String = "",
    val whatsappNumber: String = "",
    val address: String = "",
    val city: String = "",
    val mapsUrl: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val createdByUserId: String = "",
    val openingHours: String = "",
    val website: String = "",
    val familyDiscount: String = "",
    val logoUri: String = "",
    val verified: Boolean = false,
    val experienceYears: Int = 0,
    val recommendations: Long = 0L,
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    val ratingsByUser: Map<String, Long> = emptyMap(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveReviewCount(): Long {
        val mapCount = ratingsByUser.size.toLong()
        return maxOf(ratingCount, mapCount, recommendations).coerceAtLeast(0L)
    }

    fun effectiveAverageRating(): Double {
        val totalReviews = effectiveReviewCount()
        if (totalReviews <= 0L) return 0.0
        val explicitSum = when {
            ratingSum > 0L -> ratingSum
            ratingsByUser.isNotEmpty() -> ratingsByUser.values.sum()
            else -> totalReviews * 5L
        }
        return (explicitSum.toDouble() / totalReviews.toDouble()).coerceIn(0.0, 5.0)
    }

    fun userRating(userId: String): Int {
        if (userId.isBlank()) return 0
        return (ratingsByUser[userId] ?: 0L).toInt().coerceIn(0, 5)
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityRecord(
    @DocumentId val id: String = "",
    val moduleType: String = "HERITAGE_STORY",
    val category: String = "",
    val title: String = "",
    val gujaratiTitle: String = "",
    val subtitle: String = "",
    val details: String = "",
    val location: String = "",
    val eventDate: String = "",
    val publicContact: String = "",
    val whatsappNumber: String = "",
    val amountOrSeats: String = "",
    val upiId: String = "",
    val photoUri: String = "",
    val status: String = "ACTIVE",
    val verified: Boolean = false,
    val consentGiven: Boolean = false,
    val blessedBy: List<String> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayTitle(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> gujaratiTitle.ifBlank { title }
        AppLanguage.ENGLISH -> title.ifBlank { gujaratiTitle }
    }
}

@Keep
@IgnoreExtraProperties
data class HealthRecord(
    @DocumentId val id: String = "",
    val memberName: String = "",
    val recordType: String = "REPORT",
    val title: String = "",
    val doctorName: String = "",
    val doctorPhone: String = "",
    val bloodGroup: String = "UNKNOWN",
    val recordDate: String = "",
    val notes: String = "",
    val attachmentUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VyavaharEntry(
    @DocumentId val id: String = "",
    val eventName: String = "",
    val personName: String = "",
    val entryDate: String = "",
    val amount: Double = 0.0,
    val transactionType: String = "GIVEN",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartNote(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "PERSONAL",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val SMART_NOTE_CATEGORIES = listOf("PERSONAL", "FAMILY", "TRAVEL", "REMINDER", "WORK")

const val CUSTOM_BUSINESS_CATEGORY_OPTION = "➕ અન્ય (જાતે નવી શ્રેણી લખો)"

val BUSINESS_CATEGORIES = listOf(
    "ડોક્ટર (Doctors)",
    "હોસ્પિટલ (Hospitals)",
    "મેડિકલ સ્ટોર (Medical & Pharmacy)",
    "લેબોરેટરી (Pathology Lab)",
    "આયુર્વેદિક / હોમિયોપેથી (Ayurvedic & Homeopathy)",
    "ખેતી, બિયારણ & ખાતર (Agriculture & Fertilizers)",
    "પશુપાલન & ડેરી (Dairy & Livestock)",
    "ટ્રેક્ટર & ખેતી ઓજારો (Tractors & Farm Tools)",
    "કરિયાણા & જનરલ સ્ટોર (Grocery & General Store)",
    "કાપડ & રેડીમેડ (Garments & Fashion)",
    "સોની / જ્વેલર્સ (Jewellery)",
    "મોબાઈલ & ઇલેક્ટ્રોનિક્સ (Mobile & Electronics)",
    "હાર્ડવેર & સેનેટરી (Hardware & Paints)",
    "ફર્નિચર & ઇન્ટિરિયર (Furniture & Decor)",
    "બાંધકામ & કોન્ટ્રાક્ટર (Construction & Builders)",
    "જમીન-મકાન / પ્રોપર્ટી (Real Estate)",
    "ઇલેક્ટ્રિશિયન & પ્લમ્બર (Electrician & Plumber)",
    "સુથાર, કડિયા & ફેબ્રિકેશન (Carpenter & Fabrication)",
    "ગેરેજ & ઓટો પાર્ટ્સ (Auto Garage & Parts)",
    "ટ્રાન્સપોર્ટ & ટ્રાવેલ્સ (Transport & Travels)",
    "શિક્ષણ & ટ્યુશન (Education & Coaching)",
    "વીમા, ફાઇનાન્સ & LIC (Insurance & Finance)",
    "વકીલ, CA & ટેક્સ (Legal & CA Services)",
    "સરકારી / પ્રાઇવેટ નોકરી (Job / Service)",
    "કેટરર્સ & મંડપ ડેકોરેશન (Caterers & Events)",
    "હોટલ, રેસ્ટોરન્ટ & મીઠાઈ (Food & Restaurant)",
    "ફોટોગ્રાફી & વિડિયોગ્રાફી (Photography)",
    "બ્યુટી પાર્લર & સલૂન (Salon & Parlour)",
    "IT, કમ્પ્યુટર & ઓનલાઈન સેવા (IT & CSC Services)",
    CUSTOM_BUSINESS_CATEGORY_OPTION
)

val DEFAULT_SELECTABLE_BUSINESS_CATEGORIES =
    BUSINESS_CATEGORIES.filter { it != CUSTOM_BUSINESS_CATEGORY_OPTION }

const val PRIDE_DEPT_GOVT = "Government Department"
const val PRIDE_DEPT_POLICE = "Police Department"
const val PRIDE_DEPT_FOREST = "Forest Department"
const val PRIDE_DEPT_MEDICAL = "Medical & Healthcare"
const val PRIDE_DEPT_LAW_CA = "Law, CA & Finance"
const val PRIDE_DEPT_ENG_IT = "Engineering & IT"
const val PRIDE_DEPT_OTHER = "અન્ય (Other)"

val PRIDE_CATEGORIES = listOf(
    PRIDE_DEPT_GOVT,
    PRIDE_DEPT_POLICE,
    PRIDE_DEPT_FOREST,
    PRIDE_DEPT_MEDICAL,
    PRIDE_DEPT_LAW_CA,
    PRIDE_DEPT_ENG_IT,
    PRIDE_DEPT_OTHER
)

val JOB_CATEGORIES = listOf(
    "GPSC", "GSSSB", "Gujarat PSI", "Forest Guard", "Forester",
    "UPSC", "SSC", "Private Job", "Internship", "Scholarship", "Mentorship"
)

val SKILL_CATEGORIES = listOf(
    "Electrician", "Plumber", "Driver", "Mechanic",
    "Tractor Services", "Construction Worker", "Local Craftsman"
)

val SUPPORT_CATEGORIES = listOf(
    "Medical Assistance", "Accident Assistance", "Education Assistance", "Marriage Assistance"
)

val SEVA_CATEGORIES = listOf(
    "Old Books", "School Materials", "Furniture",
    "Household Equipment", "Agricultural Equipment", "Reusable Items"
)

val HEALTH_RECORD_TYPES = listOf(
    "REPORT", "PRESCRIPTION", "HISTORY", "DOCTOR_CONTACT", "EQUIPMENT_BANK"
)

val COMMUNITY_MODULE_TYPES = listOf(
    "PRIDE_VIP", "JOB_CAREER", "RIDE_SHARE", "FAMILY_SUPPORT",
    "LOCAL_SKILL", "HERITAGE_STORY", "BAL_GOKUL", "SEVA_EXCHANGE",
    "MATRIMONIAL", "SOS_ALERT", "FARMER_UPDATE"
)
