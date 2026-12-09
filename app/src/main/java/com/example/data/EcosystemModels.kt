package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FestivalTheme(val guLabel: String, val enLabel: String) {
    CLASSIC("રોયલ મરૂન (ક્લાસિક)", "Royal Maroon (Classic)"),
    DIWALI("દિવાળી ઉત્સવ (સુવર્ણ)", "Diwali Festival (Gold)"),
    NAVRATRI("નવરાત્રી ઉત્સવ (કેસરી)", "Navratri Festival (Saffron)"),
    UTTARAYAN("ઉત્તરાયણ (આકાશી)", "Uttarayan (Heritage Teal)");

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.GUJARATI) guLabel else enLabel

    companion object {
        fun fromRaw(raw: String?): FestivalTheme =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

@Keep
@IgnoreExtraProperties
data class FamilyBusiness(
    @DocumentId val id: String = "",
    val businessName: String = "",
    val ownerName: String = "",
    val category: String = "Shops",
    val description: String = "",
    val phone: String = "",
    val whatsappNumber: String = "",
    val address: String = "",
    val city: String = "",
    val mapsUrl: String = "",
    val openingHours: String = "",
    val website: String = "",
    val familyDiscount: String = "",
    val logoUri: String = "",
    val verified: Boolean = false,
    val recommendations: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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

val BUSINESS_CATEGORIES = listOf(
    "Hospitals", "Doctors", "Education", "Coaching", "Agriculture",
    "Shops", "Construction", "Finance", "Legal Services", "IT",
    "Women Entrepreneurs", "Home Businesses", "Plumbers",
    "Electricians", "Drivers", "Mechanics", "Local Craftsmen"
)

val PRIDE_CATEGORIES = listOf(
    "Government Officers", "Police Officers", "Forest Department Officers",
    "Doctors", "Engineers", "Teachers", "Lawyers", "CA",
    "Entrepreneurs", "Social Workers", "Sports Achievers", "Academic Achievers"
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
