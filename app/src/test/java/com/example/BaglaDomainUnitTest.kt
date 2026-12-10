package com.example

import com.example.data.AppLanguage
import com.example.data.AppRelease
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.ReleaseRepository
import com.example.domain.FamilyInsightsHelper
import com.example.domain.FamilyLineageEngine
import com.example.domain.RelationshipFinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BaglaDomainUnitTest {

    private fun buildSampleFamily(): List<FamilyMember> = listOf(
        FamilyMember(
            id = "gf_p",
            fullName = "Karsanbhai Chaudhary",
            gujaratiName = "કરસનભાઈ ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 1,
            gender = "MALE",
            spouseId = "gm_p",
            birthDate = "1940-05-10",
            deathDate = "2018-11-20"
        ),
        FamilyMember(
            id = "gm_p",
            fullName = "Shantaben Chaudhary",
            gujaratiName = "શાંતાબેન ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 1,
            gender = "FEMALE",
            spouseId = "gf_p"
        ),
        FamilyMember(
            id = "father",
            fullName = "Kanabhai Chaudhary",
            gujaratiName = "કાનાભાઈ ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 2,
            gender = "MALE",
            fatherId = "gf_p",
            motherId = "gm_p",
            spouseId = "mother"
        ),
        FamilyMember(
            id = "mother",
            fullName = "Gitaben Chaudhary",
            gujaratiName = "ગીતાબેન ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 2,
            gender = "FEMALE",
            fatherId = "gf_m",
            motherId = "gm_m",
            spouseId = "father"
        ),
        FamilyMember(
            id = "gf_m",
            fullName = "Kishorbhai",
            gujaratiName = "કિશોરભાઈ",
            branchName = "મામા પક્ષ",
            generation = 1,
            gender = "MALE",
            spouseId = "gm_m"
        ),
        FamilyMember(
            id = "gm_m",
            fullName = "Kavitaben",
            gujaratiName = "કવિતાબેન",
            branchName = "મામા પક્ષ",
            generation = 1,
            gender = "FEMALE",
            spouseId = "gf_m"
        ),
        FamilyMember(
            id = "uncle_p",
            fullName = "Sureshbhai Chaudhary",
            gujaratiName = "સુરેશભાઈ ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 2,
            gender = "MALE",
            motherId = "gm_p" // Only linked via grandmother to verify MOTHER edge path
        ),
        FamilyMember(
            id = "aunt_m",
            fullName = "Meenaben",
            gujaratiName = "મીનાબેન",
            branchName = "મામા પક્ષ",
            generation = 2,
            gender = "FEMALE",
            motherId = "gm_m" // Only linked via maternal grandmother
        ),
        FamilyMember(
            id = "me",
            fullName = "NAVINBHAI KANABHAI CHAUDHARY",
            gujaratiName = "નવીનભાઈ કાનાભાઈ ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 3,
            gender = "MALE",
            fatherId = "father",
            motherId = "mother",
            spouseId = "wife",
            bloodGroup = "B+",
            birthDate = "1995-08-15",
            anniversaryDate = "2020-12-01",
            city = "Palanpur",
            phone = "9876543210"
        ),
        FamilyMember(
            id = "sister",
            fullName = "Priyaben Chaudhary",
            gujaratiName = "પ્રિયાબેન ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 3,
            gender = "FEMALE",
            fatherId = "father",
            motherId = "mother"
        ),
        FamilyMember(
            id = "niece",
            fullName = "Diya",
            gujaratiName = "દિયા",
            branchName = "મુખ્ય શાખા",
            generation = 4,
            gender = "FEMALE",
            motherId = "sister"
        ),
        FamilyMember(
            id = "wife",
            fullName = "Kajalben Chaudhary",
            gujaratiName = "કાજલબેન ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 3,
            gender = "FEMALE",
            fatherId = "fil",
            spouseId = "me"
        ),
        FamilyMember(
            id = "fil",
            fullName = "Prakashbhai",
            gujaratiName = "પ્રકાશભાઈ",
            branchName = "સાસરી પક્ષ",
            generation = 2,
            gender = "MALE"
        ),
        FamilyMember(
            id = "bil",
            fullName = "Jayeshbhai",
            gujaratiName = "જયેશભાઈ",
            branchName = "સાસરી પક્ષ",
            generation = 3,
            gender = "MALE",
            fatherId = "fil"
        ),
        FamilyMember(
            id = "cousin",
            fullName = "Aarav Chaudhary",
            gujaratiName = "આરવ ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 3,
            gender = "MALE",
            fatherId = "uncle_p"
        ),
        FamilyMember(
            id = "unlinked_same_branch",
            fullName = "Harishbhai Chaudhary",
            gujaratiName = "હરીશભાઈ ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 2,
            gender = "MALE"
        ),
        FamilyMember(
            id = "unlinked_other",
            fullName = "Other Member",
            gujaratiName = "અન્ય સભ્ય",
            branchName = "અન્ય શાખા",
            generation = 2,
            gender = "MALE"
        )
    )

    @Test
    fun relationshipFinder_directExtendedAndStrictNoGuessing() {
        val family = buildSampleFamily()

        assertEquals(
            "Same Person",
            RelationshipFinder.findRelationship(family, "me", "me", AppLanguage.ENGLISH).englishTitle
        )
        assertEquals(
            "Wife",
            RelationshipFinder.findRelationship(family, "me", "wife", AppLanguage.ENGLISH).englishTitle
        )
        assertEquals(
            "Father",
            RelationshipFinder.findRelationship(family, "me", "father", AppLanguage.ENGLISH).englishTitle
        )
        assertEquals(
            "Sister",
            RelationshipFinder.findRelationship(family, "me", "sister", AppLanguage.ENGLISH).englishTitle
        )
        val gfRel = RelationshipFinder.findRelationship(family, "me", "gf_p", AppLanguage.ENGLISH)
        assertEquals("Paternal Grandfather", gfRel.englishTitle)
        assertEquals(2, gfRel.generationDifference)
        assertTrue(gfRel.connected)

        assertEquals(
            "Paternal Uncle",
            RelationshipFinder.findRelationship(family, "me", "uncle_p", AppLanguage.ENGLISH).englishTitle
        )
        assertEquals(
            "Maternal Aunt (Masi)",
            RelationshipFinder.findRelationship(family, "me", "aunt_m", AppLanguage.ENGLISH).englishTitle
        )
        assertEquals(
            "Niece",
            RelationshipFinder.findRelationship(family, "me", "niece", AppLanguage.ENGLISH).englishTitle
        )
        assertEquals(
            "Father-in-law",
            RelationshipFinder.findRelationship(family, "me", "fil", AppLanguage.ENGLISH).englishTitle
        )
        val bilRel = RelationshipFinder.findRelationship(family, "me", "bil", AppLanguage.ENGLISH)
        assertTrue(
            "Expected in-law brother title, got ${bilRel.englishTitle}",
            bilRel.englishTitle.contains("Brother")
        )
        val cousinRel = RelationshipFinder.findRelationship(family, "me", "cousin", AppLanguage.GUJARATI)
        assertTrue(
            "Expected Cousin title, got ${cousinRel.englishTitle}",
            cousinRel.englishTitle.startsWith("Cousin")
        )
        assertTrue(cousinRel.connected)
        assertTrue(!cousinRel.commonAncestorGu.isNullOrBlank())

        // Strict non-guessing: even same branch must NOT fabricate a kinship link
        val unlinkedSame = RelationshipFinder.findRelationship(family, "me", "unlinked_same_branch", AppLanguage.GUJARATI)
        assertFalse(unlinkedSame.connected)
        assertEquals(RelationshipFinder.NOT_AVAILABLE_GU, unlinkedSame.gujaratiTitle)

        val unlinkedOther = RelationshipFinder.findRelationship(family, "me", "unlinked_other", AppLanguage.GUJARATI)
        assertFalse(unlinkedOther.connected)
        assertEquals(RelationshipFinder.NOT_AVAILABLE_GU, unlinkedOther.gujaratiTitle)
    }

    @Test
    fun familyLineageEngine_autoCalculatesGenerationBranchAndDuplicates() {
        val raw = listOf(
            FamilyMember(id = "root", fullName = "Karsanbhai", gujaratiName = "કરસનભાઈ", branchName = "", generation = 1, gender = "MALE"),
            FamilyMember(id = "son", fullName = "Kanabhai", gujaratiName = "કાનાભાઈ", branchName = "", generation = 1, gender = "MALE", fatherId = "root", spouseId = "dil"),
            FamilyMember(id = "dil", fullName = "Gitaben", gujaratiName = "ગીતાબેન", branchName = "", generation = 1, gender = "FEMALE", spouseId = "son"),
            FamilyMember(id = "grandson", fullName = "Navinbhai", gujaratiName = "નવીનભાઈ", branchName = "", generation = 1, gender = "MALE", fatherId = "son", motherId = "dil", phone = "9876543210")
        )

        val computed = FamilyLineageEngine.recalculateAll(raw).associateBy { it.id }
        assertEquals(1, computed.getValue("root").generation)
        assertEquals(2, computed.getValue("son").generation)
        assertEquals(2, computed.getValue("dil").generation)
        assertEquals(3, computed.getValue("grandson").generation)
        assertTrue(computed.getValue("grandson").branchName.contains("કરસનભાઈ"))

        val (previewGen, previewBranch) = FamilyLineageEngine.previewForCandidate(
            candidate = FamilyMember(
                fullName = "New Member",
                gujaratiName = "નવો સભ્ય",
                fatherId = "grandson"
            ),
            existingMembers = computed.values.toList()
        )
        assertEquals(4L, previewGen)
        assertTrue(previewBranch.contains("કરસનભાઈ"))

        val duplicates = FamilyLineageEngine.findPotentialDuplicates(
            candidate = FamilyMember(
                fullName = "Navinbhai",
                gujaratiName = "નવીનભાઈ",
                phone = "9876543210"
            ),
            existingMembers = computed.values.toList()
        )
        assertEquals(1, duplicates.size)
        assertEquals("grandson", duplicates.first().id)
    }

    @Test
    fun familyInsights_bloodCompatibilityAgesAndDeathAnniversaries() {
        assertEquals(listOf("O-"), FamilyInsightsHelper.compatibleDonorGroups("O-"))
        assertEquals(8, FamilyInsightsHelper.compatibleDonorGroups("AB+").size)
        assertEquals(listOf("B+", "B-", "O+", "O-"), FamilyInsightsHelper.compatibleDonorGroups("B+"))
        assertTrue(FamilyInsightsHelper.compatibleDonorGroups("UNKNOWN").isEmpty())

        assertNotNull(FamilyInsightsHelper.daysUntilNextAnnualDate("1995-08-15"))
        assertNotNull(FamilyInsightsHelper.daysUntilNextAnnualDate("12-25"))
        assertNull(FamilyInsightsHelper.daysUntilNextAnnualDate("invalid-date"))
        assertNull(FamilyInsightsHelper.daysUntilNextAnnualDate("2020-13-40"))

        // Age at death calculation
        assertEquals(78, FamilyInsightsHelper.calculateAge("1940-05-10", "2018-11-20"))
        assertNull(FamilyInsightsHelper.calculateAge("invalid", ""))

        val family = buildSampleFamily()
        // Deceased member birthday is skipped; only living member's birthday + anniversary remain
        val celebrations = FamilyInsightsHelper.upcomingCelebrations(family)
        assertEquals(2, celebrations.size)
        assertTrue(celebrations.none { it.member.id == "gf_p" })
        assertTrue(celebrations[0].daysRemaining <= celebrations[1].daysRemaining)

        // Death anniversary reminder includes deceased member with valid deathDate
        val deathAnniversaries = FamilyInsightsHelper.upcomingDeathAnniversaries(family)
        assertEquals(1, deathAnniversaries.size)
        assertEquals("gf_p", deathAnniversaries.first().member.id)

        val reportGu = FamilyInsightsHelper.buildDirectoryExportReport(family, AppLanguage.GUJARATI)
        assertTrue(reportGu.contains("બગલા પરિવાર"))
        assertTrue(reportGu.contains("નવીનભાઈ કાનાભાઈ ચૌધરી"))
    }

    @Test
    fun releaseRepository_evaluateUpdateRules() {
        val draftV3 = AppRelease(
            id = "r3",
            versionName = "1.2.0",
            versionCode = 3L,
            releaseStatus = "DRAFT",
            latestRelease = true,
            minimumSupportedVersionCode = 3L
        )
        val publishedV2 = AppRelease(
            id = "r2",
            versionName = "1.0.1",
            versionCode = 2L,
            releaseStatus = "PUBLISHED",
            latestRelease = true,
            minimumSupportedVersionCode = 1L
        )
        val mandatoryV4 = AppRelease(
            id = "r4",
            versionName = "2.0.0",
            versionCode = 4L,
            releaseStatus = "PUBLISHED",
            latestRelease = true,
            minimumSupportedVersionCode = 3L
        )

        val optionalCheck = ReleaseRepository.evaluateUpdate("1.0.0", 1L, listOf(draftV3, publishedV2))
        assertTrue(optionalCheck.updateAvailable)
        assertFalse(optionalCheck.mandatoryUpdate)
        assertEquals("1.0.1", optionalCheck.latestRelease?.versionName)

        val upToDateCheck = ReleaseRepository.evaluateUpdate("1.0.1", 2L, listOf(draftV3, publishedV2))
        assertFalse(upToDateCheck.updateAvailable)
        assertFalse(upToDateCheck.mandatoryUpdate)

        val mandatoryCheck = ReleaseRepository.evaluateUpdate("1.0.1", 2L, listOf(publishedV2, mandatoryV4))
        assertTrue(mandatoryCheck.updateAvailable)
        assertTrue(mandatoryCheck.mandatoryUpdate)
        assertEquals("2.0.0", mandatoryCheck.latestRelease?.versionName)
    }

    @Test
    fun models_languageFallbacksWork() {
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))

        val member = FamilyMember(fullName = "Test Name", gujaratiName = "")
        assertEquals("Test Name", member.displayName(AppLanguage.GUJARATI))
        assertEquals("Test Name", member.displayName(AppLanguage.ENGLISH))

        val event = FamilyEvent(title = "", gujaratiTitle = "સ્નેહમિલન")
        assertEquals("સ્નેહમિલન", event.displayTitle(AppLanguage.ENGLISH))
        assertEquals("સ્નેહમિલન", event.displayTitle(AppLanguage.GUJARATI))
    }

    @Test
    fun contactAndExportHelpers_privacySafeQrAndCompletionAndCsv() {
        val member = FamilyMember(
            id = "m_qr_1",
            fullName = "Navinbhai Chaudhary",
            gujaratiName = "નવીનભાઈ ચૌધરી",
            branchName = "મુખ્ય શાખા",
            generation = 3,
            gender = "MALE",
            bloodGroup = "B+",
            birthDate = "1995-08-15",
            village = "Ranesari",
            city = "Palanpur",
            profession = "Engineer",
            phone = "9876543210",
            emergencyContact = "9999988888",
            address = "SECRET HOME ADDRESS 42 PRIVATE LANE",
            healthNotes = "PRIVATE HEALTH NOTE: DIABETES"
        )

        val completion = com.example.domain.ContactAndExportHelpers.profileCompletionPercent(member)
        assertTrue("Expected high completion for filled profile, got $completion", completion in 70..100)

        val qrPayload = com.example.domain.ContactAndExportHelpers.buildSafeEmergencyQrPayload(member)
        assertTrue(qrPayload.contains("BAGLA PARIVAR"))
        assertTrue(qrPayload.contains("B+"))
        assertTrue(qrPayload.contains("9999988888"))
        assertFalse("QR must NEVER expose private home address", qrPayload.contains("SECRET HOME ADDRESS"))
        assertFalse("QR must NEVER expose private bio/health note", qrPayload.contains("DIABETES"))

        val (todayGu, todayEn) = com.example.domain.ContactAndExportHelpers.formatTodayGujaratiAndEnglish()
        assertTrue(todayGu.isNotBlank())
        assertTrue(todayEn.isNotBlank())

        val csv = com.example.domain.ContactAndExportHelpers.buildFamilyDirectoryCsv(listOf(member))
        assertTrue(csv.contains("Navinbhai Chaudhary"))
        assertTrue(csv.contains("B+"))
        assertTrue(csv.contains("Ranesari"))
    }

    @Test
    fun gujaratiPanchangAndPinCodeAndCloudPhotoValidation() {
        val dec10 = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 10, 9, 0, 0)
        }
        val (guDate, enDate) = com.example.domain.ContactAndExportHelpers.formatTodayGujaratiAndEnglish(dec10)
        assertTrue("Expected Gujarati date in $guDate", guDate.contains("ગુરુવાર, ૧૦ ડિસેમ્બર ૨૦૨૬"))
        assertTrue("Expected Vikram Samvat 2083 in $guDate", guDate.contains("વિ.સં. ૨૦૮૩"))
        assertTrue("Expected Magshar Sud Ekam in $guDate", guDate.contains("માગશર સુદ એકમ"))
        assertTrue("Expected V.S. 2083 in $enDate", enDate.contains("V.S. 2083"))

        assertTrue(com.example.domain.IndianPinCodeLookup.isValidPinCode("382225"))
        assertFalse(com.example.domain.IndianPinCodeLookup.isValidPinCode("38222"))
        assertFalse(com.example.domain.IndianPinCodeLookup.isValidPinCode("38222A"))

        assertTrue(com.example.domain.CloudPhotoEncoder.isCloudSafePhotoUri("data:image/jpeg;base64,/9j/4AAQ"))
        assertTrue(com.example.domain.CloudPhotoEncoder.isCloudSafePhotoUri("https://example.com/photo.jpg"))
        assertFalse(com.example.domain.CloudPhotoEncoder.isCloudSafePhotoUri("content://media/picker/0/1"))

        // External URL scheme sanitization tests
        assertEquals(
            "https://maps.google.com/?q=Ranesari",
            com.example.domain.ContactAndExportHelpers.sanitizeExternalWebUrl("https://maps.google.com/?q=Ranesari")
        )
        assertEquals(
            "https://instagram.com/baglaparivar",
            com.example.domain.ContactAndExportHelpers.sanitizeExternalWebUrl("instagram.com/baglaparivar", allowBareDomain = true)
        )
        assertNull(com.example.domain.ContactAndExportHelpers.sanitizeExternalWebUrl("intent://scan/#Intent;scheme=zxing;end"))
        assertNull(com.example.domain.ContactAndExportHelpers.sanitizeExternalWebUrl("javascript:alert(1)", allowBareDomain = true))
        assertNull(com.example.domain.ContactAndExportHelpers.sanitizeExternalWebUrl("file:///data/data/com.baglaparivar.app/shared_prefs/a.xml"))
        assertNull(com.example.domain.ContactAndExportHelpers.sanitizeExternalWebUrl("content://com.baglaparivar.app.fileprovider/exports/a.pdf"))
        assertNull(com.example.domain.ContactAndExportHelpers.sanitizeExternalWebUrl("tel:*21*9999999999#", allowBareDomain = true))

        // GitHub Releases APK parser & trusted download domain tests
        assertEquals("navin/bagla-parivar", com.example.domain.GitHubReleaseFetcher.parseOwnerRepo("navin/bagla-parivar"))
        assertEquals("navin/bagla-parivar", com.example.domain.GitHubReleaseFetcher.parseOwnerRepo("https://github.com/navin/bagla-parivar/releases/latest"))
        assertEquals("navin/bagla-parivar", com.example.domain.GitHubReleaseFetcher.parseOwnerRepo("https://github.com/navin/bagla-parivar.git"))
        assertNull(com.example.domain.GitHubReleaseFetcher.parseOwnerRepo("https://evil.example.com/navin/bagla-parivar"))
        assertNull(com.example.domain.GitHubReleaseFetcher.parseOwnerRepo("invalid-repo"))
        assertTrue(com.example.domain.GitHubReleaseFetcher.isTrustedGitHubDownloadUrl("https://github.com/navin/bagla-parivar/releases/download/v1.3.0/BaglaParivar-v1.3.0.apk"))
        assertTrue(com.example.domain.GitHubReleaseFetcher.isTrustedGitHubDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/app.apk"))
        assertFalse(com.example.domain.GitHubReleaseFetcher.isTrustedGitHubDownloadUrl("http://github.com/navin/bagla/app.apk"))
        assertFalse(com.example.domain.GitHubReleaseFetcher.isTrustedGitHubDownloadUrl("https://evil.com/fake.apk"))
    }
}

