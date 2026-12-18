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
        assertTrue("QR must include secure profile URI", qrPayload.contains("baglaparivar://member/m_qr_1"))
        assertTrue("QR must include Family ID", qrPayload.contains("Family ID: BF-0001"))
        assertTrue("QR must include Member ID", qrPayload.contains("Member ID: "))
        assertFalse("QR must NEVER expose private phone", qrPayload.contains("9876543210"))
        assertFalse("QR must NEVER expose emergency phone directly", qrPayload.contains("9999988888"))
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

        // Gujarati -> English live transliteration tests
        assertEquals("Navinbhai", com.example.domain.GujaratiTransliterator.transliterateToEnglish("નવીનભાઈ"))
        assertEquals("Kanabhai Chaudhary", com.example.domain.GujaratiTransliterator.transliterateToEnglish("કાનાભાઈ ચૌધરી"))
        assertEquals("Gitaben", com.example.domain.GujaratiTransliterator.transliterateToEnglish("ગીતાબેન"))
        assertEquals("Rameshbhai Patel", com.example.domain.GujaratiTransliterator.transliterateToEnglish("રમેશભાઈ પટેલ"))

        // Extended relationships metadata round-trip codec
        val meta = com.example.domain.ExtendedRelationshipsMeta(
            spouseManualName = "ગીતાબેન",
            elderBrotherId = "m_eb_1",
            youngerBrotherName = "રાજુભાઈ",
            elderSisterName = "કવિતાબેન",
            youngerSisterId = "m_ys_2"
        )
        val encoded = com.example.domain.MemberRelationshipNotes.encode("સમાજ સેવા", meta)
        val (plain, decoded) = com.example.domain.MemberRelationshipNotes.parse(encoded)
        assertEquals("સમાજ સેવા", plain)
        assertEquals("ગીતાબેન", decoded.spouseManualName)
        assertEquals("m_eb_1", decoded.elderBrotherId)
        assertEquals("રાજુભાઈ", decoded.youngerBrotherName)
        assertEquals("કવિતાબેન", decoded.elderSisterName)
        assertEquals("m_ys_2", decoded.youngerSisterId)
    }

    @Test
    fun sarthiTextSanitizer_stripsMarkdownAndPreparesTtsAndFollowUps() {
        val rawMarkdown = """
            ### **પરિવારના બ્લડ દાતા**
            ---
            - **નવીનભાઈ** (`O+`) _પાલનપુર_
            * **કાનાભાઈ** - `B+`
            ```text
            જય શ્રી કૃષ્ણ
            ```
        """.trimIndent()

        val display = com.example.domain.SarthiTextSanitizer.sanitizeForDisplay(rawMarkdown)
        assertFalse("Display must not contain *", display.contains("*"))
        assertFalse("Display must not contain #", display.contains("#"))
        assertFalse("Display must not contain `", display.contains("`"))
        assertFalse("Display must not contain _", display.contains("_"))
        assertTrue("Headings should end with colon", display.contains("પરિવારના બ્લડ દાતા:"))
        assertTrue("Dash/star bullets should become round dots", display.contains("• નવીનભાઈ (O+) પાલનપુર"))
        assertTrue("Clean Gujarati text preserved", display.contains("જય શ્રી કૃષ્ણ"))

        val tts = com.example.domain.SarthiTextSanitizer.sanitizeForTts("જય શ્રી કૃષ્ણ! 🌳 • નવીનભાઈ — પાલનપુર")
        assertFalse("TTS must not contain bullet dot", tts.contains("•"))
        assertFalse("TTS must not contain emoji", tts.contains("🌳"))
        assertFalse("TTS must not contain em-dash", tts.contains("—"))
        assertTrue("TTS keeps Gujarati prose", tts.contains("જય શ્રી કૃષ્ણ"))

        assertTrue(
            com.example.domain.SarthiTextSanitizer.isDraftableMessage(
                "લગ્ન આમંત્રણ સંદેશ લખી આપો",
                "જય શ્રી કૃષ્ણ..."
            )
        )
        assertFalse(
            com.example.domain.SarthiTextSanitizer.isDraftableMessage(
                "O+ બ્લડ ગ્રુપ દાતા શોધો",
                "પરિવારના O+ દાતા નીચે મુજબ છે."
            )
        )

        val memberChips = com.example.domain.SarthiTextSanitizer.buildFollowUpChips(
            userPrompt = "O+ બ્લડ ગ્રુપ દાતા શોધો",
            replyText = "દાતા મળી ગયા",
            hasMembers = true,
            hasBusinesses = false,
            isDraft = false,
            language = AppLanguage.GUJARATI
        )
        assertEquals(3, memberChips.size)
        assertTrue(memberChips.any { it.contains("વંશવૃક્ષમાં જુઓ") })

        val draftChips = com.example.domain.SarthiTextSanitizer.buildFollowUpChips(
            userPrompt = "લગ્ન આમંત્રણ સંદેશ",
            replyText = "જય શ્રી કૃષ્ણ",
            hasMembers = false,
            hasBusinesses = false,
            isDraft = true,
            language = AppLanguage.GUJARATI
        )
        assertEquals(3, draftChips.size)
        assertTrue(draftChips.contains("સંદેશ ટૂંકો કરો"))
    }

    @Test
    fun familyTree_deceasedPrefixAndLoggedInUserMatch() {
        val deceased = FamilyMember(
            id = "d1",
            fullName = "Jagshibhai Govdabhai Patel",
            gujaratiName = "જગશીભાઈ ગોવદાભાઈ પટેલ",
            deathDate = "2019-04-12"
        )
        assertEquals(
            "સ્વ. જગશીભાઈ ગોવદાભાઈ પટેલ",
            deceased.respectfulDisplayName(AppLanguage.GUJARATI)
        )
        assertEquals(
            "સ્વ. Jagshibhai Govdabhai Patel",
            deceased.respectfulDisplayName(AppLanguage.ENGLISH)
        )

        val alreadyPrefixed = deceased.copy(gujaratiName = "સ્વ. જગશીભાઈ ગોવદાભાઈ પટેલ")
        assertEquals(
            "સ્વ. જગશીભાઈ ગોવદાભાઈ પટેલ",
            alreadyPrefixed.respectfulDisplayName(AppLanguage.GUJARATI)
        )

        val living = FamilyMember(
            id = "l1",
            fullName = "Navinbhai Kanabhai Chaudhary",
            gujaratiName = "નવીનભાઈ કાનાભાઈ ચૌધરી",
            email = "navin@example.com"
        )
        assertEquals("નવીનભાઈ કાનાભાઈ ચૌધરી", living.respectfulDisplayName(AppLanguage.GUJARATI))

        val family = listOf(deceased, living)
        assertEquals(
            "l1",
            com.example.domain.FamilyTreeGraphBuilder.findLoggedInUserMember(
                members = family,
                currentUserEmail = "NAVIN@example.com",
                currentUserName = ""
            )?.id
        )
        assertEquals(
            "l1",
            com.example.domain.FamilyTreeGraphBuilder.findLoggedInUserMember(
                members = family,
                currentUserEmail = "",
                currentUserName = "Navin Chaudhary"
            )?.id
        )
        assertNull(
            com.example.domain.FamilyTreeGraphBuilder.findLoggedInUserMember(
                members = family,
                currentUserEmail = "stranger@example.com",
                currentUserName = "Unknown Person"
            )
        )
    }

    @Test
    fun businessLocationHelper_mapUrlsOwnerPermissionsAndDirectoryPills() {
        val parsedAt = com.example.domain.BusinessLocationHelper.parseCoordinatesFromInput(
            "https://www.google.com/maps/place/Test/@23.022505,72.571362,17z"
        )
        assertNotNull(parsedAt)
        assertEquals(23.022505, parsedAt!!.first, 0.0001)
        assertEquals(72.571362, parsedAt.second, 0.0001)

        val bizWithCoords = com.example.data.FamilyBusiness(
            id = "b1",
            businessName = "બગલા એગ્રો સેન્ટર",
            ownerName = "નવીનભાઈ ચૌધરી",
            category = "ખેતી અને એગ્રો",
            city = "India",
            address = "રાણેસરી રોડ, પાલનપુર, India",
            lat = 24.1724,
            lng = 72.4346,
            createdByUserId = "uid_owner_1"
        )

        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=24.172400,72.434600",
            com.example.domain.BusinessLocationHelper.resolveShopMapUrl(bizWithCoords)
        )

        val cleanLoc = com.example.domain.BusinessLocationHelper.formatCleanShopLocation(bizWithCoords)
        assertFalse("Clean location should never show bare India", cleanLoc.equals("India", ignoreCase = true))
        assertTrue(cleanLoc.contains("પાલનપુર"))

        // Owner & Super Admin permissions
        assertTrue(
            com.example.domain.BusinessLocationHelper.canManageBusiness(
                business = bizWithCoords,
                currentUserId = "uid_owner_1",
                currentUserName = "Navin",
                currentUserRole = com.example.data.UserRole.FAMILY_MEMBER,
                isSuperAdmin = false
            )
        )
        assertTrue(
            com.example.domain.BusinessLocationHelper.canManageBusiness(
                business = bizWithCoords,
                currentUserId = "uid_admin",
                currentUserName = "Admin",
                currentUserRole = com.example.data.UserRole.SUPER_ADMIN,
                isSuperAdmin = true
            )
        )
        assertFalse(
            com.example.domain.BusinessLocationHelper.canManageBusiness(
                business = bizWithCoords,
                currentUserId = "uid_viewer_2",
                currentUserName = "Other Viewer",
                currentUserRole = com.example.data.UserRole.FAMILY_MEMBER,
                isSuperAdmin = false
            )
        )

        // Owner UID encode/extract round-trip
        val encoded = com.example.domain.BusinessLocationHelper.encodeOwnerUidInWebsite("", "uid_owner_1")
        assertEquals("uid_owner_1", com.example.domain.BusinessLocationHelper.extractOwnerUidFromWebsite(encoded))

        // Clean Directory Professional occupation pill (no duplicate occupation)
        val forestGuard = FamilyMember(
            id = "m_fg",
            fullName = "Navinbhai Kanabhai Chaudhary",
            gujaratiName = "નવીનભાઈ કાનાભાઈ ચૌધરી",
            profession = "વનરક્ષક",
            businessName = "વનરક્ષક",
            city = "જૂનાગઢ"
        )
        val pill = com.example.domain.BusinessLocationHelper.buildDirectoryOccupationPill(forestGuard)
        assertEquals("🌲 વનરક્ષક • જૂનાગઢ", pill)

        val visitingText = com.example.domain.BusinessLocationHelper.buildVisitingCardShareText(
            bizWithCoords,
            AppLanguage.GUJARATI
        )
        assertTrue(visitingText.contains("24.172400,72.434600"))
        assertTrue(visitingText.contains("બગલા એગ્રો સેન્ટર"))
    }

    @Test
    fun memberIdGenerator_exactFormatPermanenceAndAutoMigration() {
        val father = FamilyMember(
            id = "m_father",
            fullName = "Kanabhai Patel",
            gujaratiName = "કાનાભાઈ પટેલ",
            birthDate = ""
        )
        val navin = FamilyMember(
            id = "m_navin",
            fullName = "Navin Chaudhary",
            gujaratiName = "નવીન ચૌધરી",
            fatherId = "m_father",
            birthDate = "1995-08-15"
        )
        val gita = FamilyMember(
            id = "m_gita",
            fullName = "Gita",
            gujaratiName = "ગીતાબેન",
            fatherName = "Lalji",
            birthDate = ""
        )
        val solo = FamilyMember(
            id = "m_solo",
            fullName = "",
            gujaratiName = "નવીનભાઈ",
            birthDate = "15/08/1995"
        )

        // Exact final BPM-YYYY-ABC-0001 format checks (Member + Father + Surname initials)
        val navinPatel = navin.copy(fullName = "Navin Kana Patel", gujaratiName = "નવીન કાના પટેલ")
        val gitaPatel = gita.copy(gujaratiName = "ગીતાબેન લાલજી પટેલ", fatherName = "લાલજીભાઈ પટેલ")
        assertEquals(
            "BPM-2026-NKP-0001",
            com.example.domain.MemberIdGenerator.generateMemberCode(navinPatel, listOf(father, navinPatel), 1, registrationYear = 2026)
        )
        assertEquals(
            "BPM-2026-GLP-0002",
            com.example.domain.MemberIdGenerator.generateMemberCode(gitaPatel, listOf(gitaPatel), 2, registrationYear = 2026)
        )
        assertEquals(
            "BPM-2026-NXX-0003",
            com.example.domain.MemberIdGenerator.generateMemberCode(solo, listOf(solo), 3, registrationYear = 2026)
        )

        // Legacy 2-digit BPM-26-GLP-0006 dynamically normalizes to full 4-digit BPM-2026-GLP-0006
        assertEquals("BPM-2026-GLP-0006", com.example.domain.BaglaIdSystem.normalizeMemberId("BPM-26-GLP-0006"))
        assertEquals(
            "BPM-2026-GLP-0006",
            com.example.domain.MemberIdGenerator.resolveDisplayCode(gitaPatel.copy(memberCode = "BPM-26-GLP-0006"))
        )

        // Auto-migration assigns unique sequential BPM-YYYY-ABC-0001 IDs and preserves legacy B-DDMM-XX-NNN untouched
        val legacyWithId = navinPatel.copy(memberCode = "B-1508-NK-001", familyCode = "BF-0001")
        val (migratedAll, newlyMigrated) = com.example.domain.MemberIdGenerator.migrateMissingMemberCodes(
            members = listOf(legacyWithId, gitaPatel, solo),
            registrationYear = 2026
        )
        assertEquals(2, newlyMigrated.size)
        val byId = migratedAll.associateBy { it.id }
        assertEquals("B-1508-NK-001", byId.getValue("m_navin").memberCode)
        assertEquals("BPM-2026-GLP-0001", byId.getValue("m_gita").memberCode)
        assertEquals("BPM-2026-NXX-0002", byId.getValue("m_solo").memberCode)

        // Permanence on edits: editing DOB/name does NOT regenerate an existing permanent ID
        val editedNavin = legacyWithId.copy(phone = "9876500000", birthDate = "1995-09-20", memberCode = "")
        val preserved = com.example.domain.MemberIdGenerator.assignPermanentCodeIfMissing(
            member = editedNavin,
            existingMembers = migratedAll,
            registrationYear = 2026
        )
        assertEquals("B-1508-NK-001", preserved.memberCode)

        // New member gets next global yearly sequential serial (0003)
        val newChild = FamilyMember(id = "", fullName = "Aarav Patel", fatherId = "m_navin", birthDate = "2020-01-05")
        val assignedNew = com.example.domain.MemberIdGenerator.assignPermanentCodeIfMissing(
            member = newChild,
            existingMembers = migratedAll,
            registrationYear = 2026
        )
        assertEquals("BPM-2026-ANP-0003", assignedNew.memberCode)

        // [MID] tag codec round-trip keeps plain contributions and [REL] metadata completely clean
        val relEncoded = com.example.domain.MemberRelationshipNotes.encode(
            "Family volunteer",
            com.example.domain.ExtendedRelationshipsMeta(elderBrotherName = "Rameshbhai")
        )
        val withMid = com.example.domain.MemberRelationshipNotes.embedMemberCode(relEncoded, "BPM-2026-NKP-0001")
        assertEquals("BPM-2026-NKP-0001", com.example.domain.MemberRelationshipNotes.extractMemberCode(withMid))
        val (plainAfter, metaAfter) = com.example.domain.MemberRelationshipNotes.parse(withMid)
        assertEquals("Family volunteer", plainAfter)
        assertEquals("Rameshbhai", metaAfter.elderBrotherName)

        // Safe QR payload includes BOTH Family ID and Member ID without exposing private address or phone
        val qr = com.example.domain.ContactAndExportHelpers.buildSafeEmergencyQrPayload(legacyWithId)
        assertTrue("QR must include Family ID: $qr", qr.contains("Family ID: BF-0001"))
        assertTrue("QR must include Member ID: $qr", qr.contains("Member ID: B-1508-NK-001"))
        assertTrue("QR must open secure member profile URI: $qr", qr.contains("baglaparivar://member/m_navin"))
    }

    @Test
    fun baglaIdSystem_allTwelveTestCasesAndInitialsValidation() {
        val engine = com.example.domain.BaglaIdRegistryEngine()

        // Gujarati -> English 3-letter code: 1. Member First Name, 2. Father First Name, 3. Surname (અટક)
        val navinGu = FamilyMember(id = "m1", gujaratiName = "નવીન કાના પટેલ", fatherName = "કાનાભાઈ પટેલ")
        val rameshGu = FamilyMember(id = "m2", gujaratiName = "રમેશ મહેશ ચૌધરી", fatherName = "મહેશભાઈ ચૌધરી")
        val kiranGu = FamilyMember(id = "m3", gujaratiName = "કિરણ નાથા પરમાર", fatherName = "નાથાભાઈ પરમાર")
        val hiteshGu = FamilyMember(id = "m4", gujaratiName = "હિતેશ ભીખા ચૌધરી", fatherName = "ભીખાભાઈ ચૌધરી")
        val sameCodeGu = FamilyMember(id = "m5", gujaratiName = "નરેશ કાળુ પટેલ", fatherName = "કાળુભાઈ પટેલ")

        assertEquals("NKP", com.example.domain.BaglaIdSystem.resolveMemberAndFatherInitials(navinGu, emptyList()).suggestedInitials)
        assertEquals("RMC", com.example.domain.BaglaIdSystem.resolveMemberAndFatherInitials(rameshGu, emptyList()).suggestedInitials)
        assertEquals("KNP", com.example.domain.BaglaIdSystem.resolveMemberAndFatherInitials(kiranGu, emptyList()).suggestedInitials)
        assertEquals("HBC", com.example.domain.BaglaIdSystem.resolveMemberAndFatherInitials(hiteshGu, emptyList()).suggestedInitials)
        assertEquals("NKP", com.example.domain.BaglaIdSystem.resolveMemberAndFatherInitials(sameCodeGu, emptyList()).suggestedInitials)

        // IST (Asia/Kolkata) New Year boundary check:
        // 2026-12-31 18:29:59 UTC == 2026-12-31 23:59:59 IST -> 2026
        // 2026-12-31 18:30:01 UTC == 2027-01-01 00:00:01 IST -> 2027
        val utcCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        utcCal.set(2026, java.util.Calendar.DECEMBER, 31, 18, 29, 59)
        assertEquals(2026, com.example.domain.BaglaIdSystem.yearForEpochMillis(utcCal.timeInMillis))
        utcCal.set(2026, java.util.Calendar.DECEMBER, 31, 18, 30, 1)
        assertEquals(2027, com.example.domain.BaglaIdSystem.yearForEpochMillis(utcCal.timeInMillis))

        // Missing father name OR missing surname flags Admin confirmation & blocks unconfirmed auto-generation
        val missingFather = FamilyMember(id = "m_nofather", gujaratiName = "નવીન ચૌધરી")
        val missingFatherRes = com.example.domain.BaglaIdSystem.resolveMemberAndFatherInitials(missingFather, emptyList())
        assertTrue(missingFatherRes.isFatherNameMissing)
        assertTrue(missingFatherRes.requiresAdminConfirmation)

        val missingSurname = FamilyMember(id = "m_nosurname", gujaratiName = "કિરણ નાથા", fatherName = "નાથાભાઈ")
        val missingSurnameRes = com.example.domain.BaglaIdSystem.resolveMemberAndFatherInitials(missingSurname, emptyList())
        assertTrue(missingSurnameRes.isSurnameMissing)
        assertTrue(missingSurnameRes.requiresAdminConfirmation)

        var blockedWithoutAdminConfirm = false
        try {
            engine.allocateMemberId(
                member = missingSurname,
                allMembers = emptyList(),
                registrationYear = 2026,
                enforceAdminConfirmation = true
            )
        } catch (_: IllegalStateException) {
            blockedWithoutAdminConfirm = true
        }
        assertTrue("Missing surname must require Admin confirmation when enforced", blockedWithoutAdminConfirm)

        // TEST CASE 1: First family registered -> BF-0001
        val fam1 = engine.allocateFamilyId(familyDocId = "doc_fam_1", familyName = "ગોવદાભાઈ પરિવાર", requestId = "req_fam_1")
        assertEquals("BF-0001", fam1)

        // TEST CASE 2: Second family registered -> BF-0002
        val fam2 = engine.allocateFamilyId(familyDocId = "doc_fam_2", familyName = "કાનાભાઈ પરિવાર", requestId = "req_fam_2")
        assertEquals("BF-0002", fam2)

        // TEST CASE 4 & 5: 2026 members with different 3-letter codes share ONE global yearly serial counter
        val m1Id = engine.allocateMemberId(navinGu.copy(familyCode = fam1), emptyList(), registrationYear = 2026, requestId = "req_m1")
        val m2Id = engine.allocateMemberId(rameshGu.copy(familyCode = fam1), emptyList(), registrationYear = 2026, requestId = "req_m2")
        val m3Id = engine.allocateMemberId(kiranGu.copy(familyCode = fam2), emptyList(), registrationYear = 2026, requestId = "req_m3")
        assertEquals("BPM-2026-NKP-0001", m1Id)
        assertEquals("BPM-2026-RMC-0002", m2Id)
        assertEquals("BPM-2026-KNP-0003", m3Id)

        // TEST CASE 6: Same 3-letter code (NKP) in same year gets distinct next global serial (0004)
        val m5Id = engine.allocateMemberId(sameCodeGu.copy(familyCode = fam1), emptyList(), registrationYear = 2026, requestId = "req_m5")
        assertEquals("BPM-2026-NKP-0004", m5Id)

        // TEST CASE 3 & 5: New Year 2027 -> Family ID NEVER resets (BF-0003), Member ID resets to 0001 (BPM-2027-HBC-0001)
        val fam3NextYear = engine.allocateFamilyId(familyDocId = "doc_fam_3", familyName = "નવો પરિવાર ૨૦૨૭", requestId = "req_fam_3")
        assertEquals("BF-0003", fam3NextYear)
        val m4NextYearId = engine.allocateMemberId(hiteshGu.copy(familyCode = fam3NextYear), emptyList(), registrationYear = 2027, requestId = "req_m4")
        assertEquals("BPM-2027-HBC-0001", m4NextYearId)

        // TEST CASE 7: Member rename / father rename / surname / village edit -> Member ID NEVER changes
        val storedM1 = navinGu.copy(memberCode = m1Id, familyCode = fam1)
        val renamedM1 = engine.preserveMemberIdOnUpdate(
            existingMember = storedM1,
            updatedMember = storedM1.copy(
                fullName = "Prakashbhai Desai",
                gujaratiName = "પ્રકાશભાઈ દેસાઈ",
                fatherName = "ધનજીભાઈ દેસાઈ",
                village = "પાલનપુર",
                memberCode = ""
            )
        )
        assertEquals("BPM-2026-NKP-0001", renamedM1.memberCode)

        // TEST CASE 8: Member death -> Member ID NEVER changes
        val deceasedM1 = engine.preserveMemberIdOnUpdate(
            existingMember = storedM1,
            updatedMember = storedM1.copy(deathDate = "2026-11-15")
        )
        assertEquals("BPM-2026-NKP-0001", deceasedM1.memberCode)

        // TEST CASE 9: Member transferred to another family (BF-0001 -> BF-0002) -> Member ID NEVER changes
        val transferredM1 = engine.preserveMemberIdOnUpdate(
            existingMember = storedM1,
            updatedMember = storedM1.copy(familyCode = fam2)
        )
        assertEquals("BPM-2026-NKP-0001", transferredM1.memberCode)
        assertEquals("BF-0002", transferredM1.familyCode)

        // TEST CASE 10: Deleted Family ID & Deleted Member ID are NEVER reused
        engine.markFamilyDeleted(fam3NextYear) // BF-0003 deleted
        val fam4AfterDelete = engine.allocateFamilyId(familyDocId = "doc_fam_4", familyName = "ચોથો પરિવાર", requestId = "req_fam_4")
        assertEquals("BF-0004", fam4AfterDelete)

        engine.markMemberDeleted(m4NextYearId) // BPM-2027-HBC-0001 deleted
        val mNextAfterDelete = engine.allocateMemberId(
            member = FamilyMember(id = "m_2027_2", gujaratiName = "હિતેશ ભીખા ચૌધરી", fatherName = "ભીખાભાઈ ચૌધરી"),
            allMembers = emptyList(),
            registrationYear = 2027,
            requestId = "req_m_2027_2"
        )
        assertEquals("BPM-2027-HBC-0002", mNextAfterDelete)

        // TEST CASE 11: Concurrent multi-threaded registrations produce ZERO duplicates + idempotent retry returns identical ID
        val retrySame = engine.allocateMemberId(navinGu, emptyList(), registrationYear = 2026, requestId = "req_m1")
        assertEquals("BPM-2026-NKP-0001", retrySame)

        val concurrentCount = 20
        val executor = java.util.concurrent.Executors.newFixedThreadPool(8)
        val startLatch = java.util.concurrent.CountDownLatch(1)
        val futures = (1..concurrentCount).map { idx ->
            executor.submit(java.util.concurrent.Callable {
                startLatch.await()
                engine.allocateMemberId(
                    member = FamilyMember(id = "conc_$idx", fullName = "User$idx Patel", fatherName = "Father$idx Patel"),
                    allMembers = emptyList(),
                    registrationYear = 2026,
                    requestId = "conc_req_$idx"
                )
            })
        }
        startLatch.countDown()
        val concurrentIds = futures.map { it.get() }
        executor.shutdown()
        assertEquals(concurrentCount, concurrentIds.toSet().size)

        // TEST CASE 12: Existing legacy IDs (B-DDMM-XX-NNN and BF-YYYY-XX-NNNN) & existing Family IDs are 100% preserved untouched
        val engine2 = com.example.domain.BaglaIdRegistryEngine()
        val legacyBMember = FamilyMember(id = "legacy_1", fullName = "Old Member Patel", memberCode = "B-1508-NK-001", familyCode = "BF-0001")
        val legacyBfMember = FamilyMember(id = "existing_bf", fullName = "Existing BF Patel", memberCode = "BF-2026-RM-0010", familyCode = "BF-0005")
        val existingFam = com.example.data.FamilyProfile(id = "fam_existing", familyName = "Existing Family", familyCode = "BF-0005")
        engine2.seedFromExisting(listOf(existingFam), listOf(legacyBMember, legacyBfMember))

        assertEquals("B-1508-NK-001", engine2.allocateMemberId(legacyBMember, listOf(legacyBMember, legacyBfMember), registrationYear = 2026))
        assertEquals("BF-2026-RM-0010", engine2.allocateMemberId(legacyBfMember, listOf(legacyBMember, legacyBfMember), registrationYear = 2026))
        assertEquals("BF-0005", engine2.allocateFamilyId("fam_existing", "Existing Family", existingFamilyCode = "BF-0005"))
        // Next new family starts strictly after highest existing (BF-0006), next 2026 member starts strictly after 0010 (BPM-2026-NKP-0011)
        assertEquals("BF-0006", engine2.allocateFamilyId("fam_new", "New Family"))
        assertEquals(
            "BPM-2026-NKP-0011",
            engine2.allocateMemberId(
                FamilyMember(id = "new_after_seed", fullName = "Navin Patel", fatherName = "Kana Patel"),
                listOf(legacyBMember, legacyBfMember),
                registrationYear = 2026
            )
        )

        // Admin Validation Report verifies 0 duplicates, accurate counts, last IDs, and Year-wise ID Generation Records
        val report = com.example.domain.BaglaIdSystem.buildValidationReport(
            families = listOf(
                com.example.data.FamilyProfile(id = "f1", familyName = "F1", familyCode = "BF-0001"),
                com.example.data.FamilyProfile(id = "f2", familyName = "F2", familyCode = "BF-0002")
            ),
            members = listOf(
                storedM1,
                rameshGu.copy(memberCode = m2Id, familyCode = fam1),
                hiteshGu.copy(memberCode = m4NextYearId, familyCode = fam2)
            ),
            history = engine.getHistory(),
            year = 2026
        )
        assertTrue(report.isHealthy)
        assertEquals(2, report.totalFamiliesRegistered)
        assertEquals(3, report.totalMembersRegistered)
        assertEquals(2, report.currentYearMembersRegistered)
        assertEquals("BF-0002", report.lastGeneratedFamilyId)
        assertEquals("BPM-2027-HBC-0001", report.lastGeneratedMemberId)
        assertTrue(report.history.isNotEmpty())
        assertEquals(2, report.yearWiseRecords.size)
        assertEquals(2027, report.yearWiseRecords[0].year)
        assertEquals(1, report.yearWiseRecords[0].memberCount)
        assertEquals(2026, report.yearWiseRecords[1].year)
        assertEquals(2, report.yearWiseRecords[1].memberCount)

        // Concurrent Family ID allocation across 8 threads produces 0 duplicates + idempotent retry returns exact same Family ID
        val famEngine = com.example.domain.BaglaIdRegistryEngine()
        val famExec = java.util.concurrent.Executors.newFixedThreadPool(8)
        val famLatch = java.util.concurrent.CountDownLatch(1)
        val famFutures = (1..20).map { idx ->
            famExec.submit(java.util.concurrent.Callable {
                famLatch.await()
                famEngine.allocateFamilyId(
                    familyDocId = "cfam_$idx",
                    familyName = "Family $idx",
                    requestId = "cfam_req_$idx"
                )
            })
        }
        famLatch.countDown()
        val concurrentFamIds = famFutures.map { it.get() }
        famExec.shutdown()
        assertEquals(20, concurrentFamIds.toSet().size)
        assertEquals(concurrentFamIds.first(), famEngine.allocateFamilyId("cfam_1", "Family 1", requestId = "cfam_req_1"))

        // Pending submission requestId consumes once cleanly
        com.example.domain.BaglaIdSystem.setPendingSubmissionRequestId("mem_idempotent_key_1")
        assertEquals("mem_idempotent_key_1", com.example.domain.BaglaIdSystem.consumePendingSubmissionRequestId())
        assertEquals(null, com.example.domain.BaglaIdSystem.consumePendingSubmissionRequestId())
    }

    @Test
    fun renamedThemesAndGitHubReleaseHelpers_workCorrectly() {
        assertEquals("રામ થીમ", com.example.data.FestivalTheme.CLASSIC.label(AppLanguage.GUJARATI))
        assertEquals("કૃષ્ણ થીમ", com.example.data.FestivalTheme.DIWALI.label(AppLanguage.GUJARATI))
        assertEquals("શિવ થીમ", com.example.data.FestivalTheme.NAVRATRI.label(AppLanguage.GUJARATI))
        assertEquals("પ્રકૃતિ થીમ", com.example.data.FestivalTheme.UTTARAYAN.label(AppLanguage.GUJARATI))

        assertEquals(com.example.data.FestivalTheme.CLASSIC, com.example.data.FestivalTheme.fromRaw("RAM"))
        assertEquals(com.example.data.FestivalTheme.DIWALI, com.example.data.FestivalTheme.fromRaw("DIWALI"))
        assertEquals(com.example.data.FestivalTheme.NAVRATRI, com.example.data.FestivalTheme.fromRaw("SHIV"))
        assertEquals(com.example.data.FestivalTheme.UTTARAYAN, com.example.data.FestivalTheme.fromRaw("PRAKRITI"))

        assertTrue(com.example.domain.GitHubReleaseFetcher.isNewerReleaseTag("v1.4.0-build-9", "1.3.0"))
        assertFalse(com.example.domain.GitHubReleaseFetcher.isNewerReleaseTag("v1.3.0-build-5", "1.3.0"))
        assertFalse(com.example.domain.GitHubReleaseFetcher.isNewerReleaseTag("v1.2.9", "1.3.0"))

        val cleanedNotes = com.example.domain.GitHubReleaseFetcher.formatReleaseNotesForDisplay(
            "## **બગલા પરિવાર v1.4.0**\n- **નવું ફીચર:** `GitHub APK`\n- Signing SHA-1: ABC123"
        )
        assertFalse(cleanedNotes.contains("**"))
        assertFalse(cleanedNotes.contains("`"))
        assertFalse(cleanedNotes.contains("Signing SHA-1"))
        assertTrue(cleanedNotes.contains("• નવું ફીચર: GitHub APK"))

        val noApkInfo = com.example.domain.GitHubApkReleaseInfo(
            repoSlug = "baglaparivar/android",
            tagName = "v1.4.0",
            releaseName = "v1.4.0",
            apkFileName = "",
            apkDownloadUrl = "",
            apkSizeMb = 0.0,
            releaseNotes = "",
            publishedAt = "2026-12-10",
            htmlUrl = "https://github.com/baglaparivar/android/releases/tag/v1.4.0"
        )
        assertFalse(noApkInfo.hasDirectApk)
    }

    @Test
    fun digitalIdCardFourThemesAndShortName_workCorrectly() {
        val themes = com.example.domain.ContactAndExportHelpers.DigitalIdCardTheme.entries
        assertEquals(4, themes.size)
        assertEquals("શાહી ક્રીમ અને મરૂન", themes[0].nameGu)
        assertEquals("રોયલ મરૂન ગોલ્ડ એડિશન", themes[1].nameGu)
        assertEquals("ક્લાસિક સિલ્વર-વ્હાઇટ", themes[2].nameGu)
        assertEquals("પ્રકૃતિ પ્રેમી", themes[3].nameGu)

        val member = FamilyMember(
            id = "m_govda",
            fullName = "Govdabhai Kalubhai Patel",
            gujaratiName = "સ્વ. ગોવદાભાઈ કાળુભાઈ પટેલ",
            branchName = "ગોવદાભાઈ શાખા",
            generation = 1L,
            village = "રાણેસરી",
            phone = "9876543210",
            permanentAddress = "રાણેસરી, તા. વડગામ",
            currentAddress = "પાલનપુર",
            pinCode = "385410"
        )
        assertEquals(
            "ગોવદાભાઈ પટેલ",
            com.example.domain.ContactAndExportHelpers.resolveIdCardShortName(member, AppLanguage.GUJARATI)
        )
    }

    @Test
    fun aiAgentService_allSixFunctionCallingToolsExecuteAccurately() {
        val father = FamilyMember(
            id = "m_kana",
            fullName = "Kanabhai Bagla",
            gujaratiName = "કાનાભાઈ બગલા",
            village = "Tharad",
            bloodGroup = "O+",
            profession = "Farming",
            phone = "9825011111",
            memberCode = "BPM-26-KGB-0001",
            familyCode = "BF-0001",
            generation = 1L,
            gender = "MALE"
        )
        val son = FamilyMember(
            id = "m_navin",
            fullName = "Navinbhai Kanabhai Chaudhary",
            gujaratiName = "નવીનભાઈ કાનાભાઈ ચૌધરી",
            fatherId = "m_kana",
            fatherName = "Kanabhai Bagla",
            village = "Tharad",
            bloodGroup = "O+",
            profession = "LIC Advisor",
            phone = "9825022222",
            memberCode = "BPM-26-NKC-0002",
            familyCode = "BF-0001",
            generation = 2L,
            gender = "MALE"
        )
        val members = listOf(father, son)
        val service = com.example.ai.AiAgentService()

        // 1. search_members (Gujarati village + O+ blood group) via tool executor
        val searchOut = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_SEARCH_MEMBERS,
            args = mapOf("village" to "થરાદ", "bloodGroup" to "O+"),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val searchCard = searchOut.card as? com.example.ai.AgentCardPayload.MemberSearchResults
        assertNotNull(searchCard)
        assertEquals(2, searchCard!!.members.size)

        val licMatches = com.example.ai.AiAgentService.searchMembersLocally(
            members = members,
            occupation = "LIC"
        )
        assertEquals(1, licMatches.size)
        assertEquals("m_navin", licMatches.first().id)

        // 2. find_relationship
        val relOut = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_FIND_RELATIONSHIP,
            args = mapOf("person1Name" to "નવીનભાઈ", "person2Name" to "કાનાભાઈ"),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val relCard = relOut.card as? com.example.ai.AgentCardPayload.RelationshipCard
        assertNotNull(relCard)
        assertTrue(relCard!!.result.connected)
        assertEquals("પિતા", relCard.result.gujaratiTitle)

        // 3. prepare_add_member (pending confirmation, never auto-saved)
        val addOut = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_PREPARE_ADD_MEMBER,
            args = mapOf(
                "fullName" to "Rameshbhai Patel",
                "fatherOrHusbandName" to "Kanabhai",
                "village" to "Palanpur",
                "mobile" to "9898012345",
                "bloodGroup" to "B+",
                "gender" to "MALE"
            ),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val addCard = addOut.card as? com.example.ai.AgentCardPayload.PrepareAddMemberCard
        assertNotNull(addCard)
        assertEquals(com.example.ai.AgentDraftStatus.PENDING, addCard!!.status)
        assertEquals("B+", addCard.bloodGroup)

        // 4. create_family_event (pending confirmation)
        val evOut = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_CREATE_FAMILY_EVENT,
            args = mapOf(
                "title" to "બગલા પરિવાર સ્નેહ મિલન",
                "eventType" to "GATHERING",
                "date" to "2026-12-25",
                "village" to "રાણેસરી"
            ),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val evCard = evOut.card as? com.example.ai.AgentCardPayload.CreateEventCard
        assertNotNull(evCard)
        assertEquals(com.example.ai.AgentDraftStatus.PENDING, evCard!!.status)
        assertEquals("GATHERING", evCard.eventType)

        // 5. generate_member_id_card
        val idOut = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_GENERATE_MEMBER_ID_CARD,
            args = mapOf("memberName" to "નવીનભાઈ"),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val idCard = idOut.card as? com.example.ai.AgentCardPayload.MemberIdCardWidget
        assertNotNull(idCard)
        assertEquals("BPM-2026-NKC-0002", idCard!!.memberCode)
        assertEquals("BF-0001", idCard.familyCode)

        // 6. draft_whatsapp_message
        val waOut = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_DRAFT_WHATSAPP_MESSAGE,
            args = mapOf(
                "occasionType" to "SNEH_MILAN",
                "recipientName" to "નવીનભાઈ",
                "draftedGujaratiText" to "જય શ્રી કૃષ્ણ 🙏 સ્નેહ મિલનમાં પધારવા આમંત્રણ છે."
            ),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val waCard = waOut.card as? com.example.ai.AgentCardPayload.WhatsAppDraftCard
        assertNotNull(waCard)
        assertEquals("9825022222", waCard!!.recipientPhone)
        assertTrue(waCard.messageText.contains("જય શ્રી કૃષ્ણ"))
    }

    @Test
    fun aiAgentService_modelChainAndInstantOfflineFallbackWorkWithoutApi() {
        assertEquals("gemini-3-flash-preview", com.example.ai.AiAgentService.PRIMARY_MODEL)
        assertEquals(
            listOf("gemini-3-flash-preview", "gemini-2.5-flash", "gemini-2.0-flash"),
            com.example.ai.AiAgentService.MODEL_FALLBACK_CHAIN
        )

        val service = com.example.ai.AiAgentService()
        val deprecatedErr = com.example.ai.GeminiApiException(
            httpCode = 404,
            status = "NOT_FOUND",
            message = "This model models/gemini-2.5-flash-lite is no longer available to new users"
        )
        assertTrue(service.isModelUnsupportedOrDeprecated(deprecatedErr))
        assertTrue(com.example.ai.GeminiDirectClient.isModelUnsupportedOrDeprecated(deprecatedErr))
        assertTrue(com.example.ai.GeminiDirectClient.shouldCascadeToNextModel(deprecatedErr))
        assertTrue(com.example.ai.GeminiDirectClient.shouldFallbackToPro(deprecatedErr))
        assertFalse(service.isAuthFailure(deprecatedErr))

        val father = FamilyMember(
            id = "m_kana",
            fullName = "Kanabhai Bagla",
            gujaratiName = "કાનાભાઈ બગલા",
            village = "Tharad",
            bloodGroup = "O+",
            profession = "Farming",
            phone = "9825011111",
            memberCode = "BPM-26-KGB-0001",
            familyCode = "BF-0001",
            generation = 1L,
            gender = "MALE"
        )
        val son = FamilyMember(
            id = "m_navin",
            fullName = "Navinbhai Kanabhai Chaudhary",
            gujaratiName = "નવીનભાઈ કાનાભાઈ ચૌધરી",
            fatherId = "m_kana",
            fatherName = "Kanabhai Bagla",
            village = "Tharad",
            bloodGroup = "B+",
            profession = "LIC Advisor",
            phone = "9825022222",
            memberCode = "BPM-26-NKC-0002",
            familyCode = "BF-0001",
            generation = 2L,
            gender = "MALE"
        )
        val members = listOf(father, son)

        // 1. Gujarati blood group query (exact prompt example)
        val bgRes = service.tryRunLocalOfflineFallback(
            userMessage = "O+ બ્લડ ગ્રુપ વાળા બધા સભ્યો બતાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        assertNotNull(bgRes)
        assertEquals(com.example.ai.AiAgentService.LOCAL_OFFLINE_MODEL, bgRes!!.modelUsed)
        val bgCard = bgRes.cards.firstOrNull() as? com.example.ai.AgentCardPayload.MemberSearchResults
        assertNotNull(bgCard)
        assertEquals(1, bgCard!!.members.size)
        assertEquals("m_kana", bgCard.members.first().id)

        // 2. Gujarati village query
        val villageRes = service.tryRunLocalOfflineFallback(
            userMessage = "થરાદ ગામના સભ્યો બતાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        assertNotNull(villageRes)
        val villageCard = villageRes!!.cards.firstOrNull() as? com.example.ai.AgentCardPayload.MemberSearchResults
        assertNotNull(villageCard)
        assertEquals(2, villageCard!!.members.size)

        // 3. Digital ID Card query
        val idRes = service.tryRunLocalOfflineFallback(
            userMessage = "નવીનભાઈ નું ID કાર્ડ બનાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        assertNotNull(idRes)
        val idCard = idRes!!.cards.firstOrNull() as? com.example.ai.AgentCardPayload.MemberIdCardWidget
        assertNotNull(idCard)
        assertEquals("BPM-2026-NKC-0002", idCard!!.memberCode)

        // 4. Relationship query
        val relRes = service.tryRunLocalOfflineFallback(
            userMessage = "નવીનભાઈ અને કાનાભાઈ વચ્ચે શું સંબંધ છે?",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        assertNotNull(relRes)
        val relCard = relRes!!.cards.firstOrNull() as? com.example.ai.AgentCardPayload.RelationshipCard
        assertNotNull(relCard)
        assertTrue(relCard!!.result.connected)

        // 5. WhatsApp draft query
        val waRes = service.tryRunLocalOfflineFallback(
            userMessage = "સ્નેહ મિલન માટે WhatsApp મેસેજ લખો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        assertNotNull(waRes)
        assertTrue(waRes!!.cards.firstOrNull() is com.example.ai.AgentCardPayload.WhatsAppDraftCard)
    }

    @Test
    fun navinAiImagePipeline_modelsPromptTranslationAndDiagnosticsAreAccurate() {
        assertEquals("gemini-3-flash-preview", com.example.ai.GeminiDirectClient.PRIMARY_MODEL)
        assertEquals("gemini-2.5-flash", com.example.ai.GeminiDirectClient.SECONDARY_FALLBACK_MODEL)
        assertEquals("gemini-2.0-flash", com.example.ai.GeminiDirectClient.FALLBACK_MODEL)
        assertEquals("gemini-3-flash-preview", com.example.ai.GeminiDirectClient.PROMPT_TRANSLATOR_MODEL)
        assertEquals(
            listOf(
                "gemini-2.5-flash-image",
                "gemini-3.1-flash-image-preview"
            ),
            com.example.ai.GeminiDirectClient.IMAGE_GENERATION_MODELS
        )
        assertEquals(
            listOf(
                "gemini-2.5-flash-image",
                "gemini-3.1-flash-image-preview"
            ),
            com.example.ai.GeminiDirectClient.IMAGE_EDIT_MODELS
        )
        assertTrue(com.example.ai.GeminiDirectClient.isNanoBananaModel("gemini-2.5-flash-image"))
        assertTrue(com.example.ai.GeminiDirectClient.isNanoBananaModel("gemini-3.1-flash-image-preview"))
        assertFalse(com.example.ai.GeminiDirectClient.isNanoBananaModel("pollinations-free-ai"))

        // Verify Nano Banana vs Free Studio badge labels
        assertEquals(
            "✨ Nano Banana",
            com.example.ai.GeminiDirectClient.resolveStudioBadgeLabel("gemini-2.5-flash-image")
        )
        assertEquals(
            "✨ Nano Banana 2",
            com.example.ai.GeminiDirectClient.resolveStudioBadgeLabel("gemini-3.1-flash-image-preview")
        )
        assertEquals(
            "🎨 Free Studio",
            com.example.ai.GeminiDirectClient.resolveStudioBadgeLabel("pollinations-free-ai")
        )

        // Verify Nano Banana responseModalities configuration uses ["TEXT", "IMAGE"]
        assertEquals(
            listOf("TEXT", "IMAGE"),
            com.example.ai.GeminiDirectClient.NANO_BANANA_RESPONSE_MODALITIES
        )

        // Gujarati prompt triggers silent English translation/enhancement via gemini-2.5-flash
        assertTrue(com.example.ai.GeminiDirectClient.needsEnglishPromptEnhancement("રામ"))
        assertTrue(com.example.ai.GeminiDirectClient.needsEnglishPromptEnhancement("સિંહ બનાવી આપ"))
        assertTrue(com.example.ai.GeminiDirectClient.needsEnglishPromptEnhancement("પાઘડી પહેરાવી આપ"))
        assertFalse(
            com.example.ai.GeminiDirectClient.needsEnglishPromptEnhancement(
                "A majestic realistic Indian Asiatic lion standing proudly in Gir forest at golden hour, high detail"
            )
        )

        // Built-in culturally respectful English prompt fallback for key Gujarati requests
        val ramPrompt = com.example.ai.GeminiDirectClient.fallbackLocalEnglishPrompt("રામ")
        assertTrue(ramPrompt.contains("Lord Shri Ram"))
        assertTrue(ramPrompt.contains("golden"))
        val lionPrompt = com.example.ai.GeminiDirectClient.fallbackLocalEnglishPrompt("સિંહ બનાવી આપ")
        assertTrue(lionPrompt.contains("Asiatic lion"))

        // Keyless Pollinations AI URL builder uses %20 path encoding, 1024x1024, nologo=true, and seed
        val pollinationsUrl = com.example.ai.GeminiDirectClient.buildPollinationsImageUrl(
            englishPrompt = "Divine artistic portrait of Lord Shri Ram",
            seed = 123456
        )
        assertTrue(pollinationsUrl.startsWith("https://image.pollinations.ai/prompt/Divine%20artistic%20portrait%20of%20Lord%20Shri%20Ram"))
        assertTrue(pollinationsUrl.endsWith("?width=1024&height=1024&nologo=true&seed=123456"))
        assertFalse(pollinationsUrl.contains("+"))

        // Image magic byte validation rejects HTML error payloads and detects JPEG/PNG properly
        assertEquals(
            "image/jpeg",
            com.example.ai.GeminiDirectClient.detectImageMimeType(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()), null)
        )
        assertEquals(
            "image/png",
            com.example.ai.GeminiDirectClient.detectImageMimeType(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
                null
            )
        )
        assertEquals(
            null,
            com.example.ai.GeminiDirectClient.detectImageMimeType("<html><body>Error</body></html>".toByteArray(), "text/html")
        )

        // Verify HTTP 429 / Free-Tier billing error wall is completely removed from image generation
        val vm = com.example.viewmodel.SarthiAiViewModel()
        val billingQuotaErr = com.example.ai.GeminiApiException(
            httpCode = 429,
            status = "RESOURCE_EXHAUSTED",
            message = "Quota exceeded for metric: generativelanguage.googleapis.com/generate_content_free_tier_requests, limit: 0"
        )
        val friendlyMsg = vm.formatImageGenerationError(billingQuotaErr, AppLanguage.GUJARATI)
        assertFalse(friendlyMsg.contains("429"))
        assertFalse(friendlyMsg.contains("Free Tier"))
        assertFalse(friendlyMsg.contains("બિલિંગ"))
        assertTrue(friendlyMsg.contains("ફરી પ્રયાસ કરો"))
    }

    @Test
    fun gujaratiPanchangTithi_formatsFullIstDateWithVikramSamvatAndTithi() {
        val istZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
        val dec14 = java.util.Calendar.getInstance(istZone).apply {
            set(2026, java.util.Calendar.DECEMBER, 14, 9, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val (gu, en) = com.example.domain.ContactAndExportHelpers.formatTodayGujaratiAndEnglish(dec14)
        assertEquals("સોમવાર, ૧૪ ડિસેમ્બર ૨૦૨૬ • વિ.સં. ૨૦૮૩ • માગશર સુદ પાંચમ", gu)
        assertTrue(en.contains("Mon, 14 Dec 2026"))
        assertTrue(en.contains("V.S. 2083"))
        assertTrue(en.contains("Magshar Sud Pancham"))

        // Verify Maha (મહા) month name in late January 2027
        val lateJan = java.util.Calendar.getInstance(istZone).apply {
            set(2027, java.util.Calendar.FEBRUARY, 12, 9, 0, 0)
        }
        val (guMaha, _) = com.example.domain.ContactAndExportHelpers.formatTodayGujaratiAndEnglish(lateJan)
        assertTrue(guMaha.contains("વિ.સં. ૨૦૮૩"))
        assertTrue(guMaha.contains("મહા"))

        // Default IST call always produces non-blank date + Vikram Samvat + Paksha + Tithi
        val (todayGu, todayEn) = com.example.domain.ContactAndExportHelpers.formatTodayGujaratiAndEnglish()
        assertTrue(todayGu.contains("• વિ.સં. "))
        assertTrue(todayGu.contains(" સુદ ") || todayGu.contains(" વદ "))
        assertTrue(todayEn.contains("• V.S. "))
    }

    @Test
    fun memberIdCounterReset_restartsFreshFrom0001AndPreventsDuplicates() {
        val engine = com.example.domain.BaglaIdRegistryEngine()

        // 1. Allocate 3 initial members and 1 family
        val f1 = engine.allocateFamilyId(
            familyDocId = "fp_1",
            familyName = "Bagla Main",
            requestId = "fam_req_1"
        )
        assertEquals("BF-0001", f1)

        val m1 = FamilyMember(id = "m1", fullName = "Navin Kana Patel")
        val m2 = FamilyMember(id = "m2", fullName = "Ramesh Kana Chaudhary")
        val m3 = FamilyMember(id = "m3", fullName = "Mahesh Bhai Solanki")

        val a1 = engine.allocateMemberId(m1, emptyList(), registrationYear = 2026, requestId = "r1")
        val a2 = engine.allocateMemberId(m2, listOf(m1.copy(memberCode = a1)), registrationYear = 2026, requestId = "r2")
        val a3 = engine.allocateMemberId(m3, listOf(m1.copy(memberCode = a1), m2.copy(memberCode = a2)), registrationYear = 2026, requestId = "r3")
        assertEquals("BPM-2026-NKP-0001", a1)
        assertEquals("BPM-2026-RKC-0002", a2)
        assertEquals("BPM-2026-MBS-0003", a3)
        assertEquals(3, engine.getYearlyMemberCounter(2026))

        // 2. Admin resets Member ID counter to 0 (epoch 0 -> 1)
        val newEpoch = engine.resetMemberCounter(2026)
        assertEquals(1, newEpoch)
        assertEquals(0, engine.getYearlyMemberCounter(2026))
        assertEquals(1, engine.getMemberResetEpoch(2026))

        // 3. Re-seeding with existing pre-reset members MUST NOT bump counter back up to 3
        val existingAfterReset = listOf(
            m1.copy(memberCode = a1),
            m2.copy(memberCode = a2),
            m3.copy(memberCode = a3)
        )
        engine.seedFromExisting(families = emptyList(), members = existingAfterReset)
        assertEquals(0, engine.getYearlyMemberCounter(2026))

        // 4. Newly added member with different initials starts fresh at 0001 -> 0002 -> 0003
        val fresh1 = FamilyMember(id = "fresh_1", fullName = "Kiran Dev Chaudhary")
        val fresh1Id = engine.allocateMemberId(fresh1, existingAfterReset, registrationYear = 2026, requestId = "fresh_r1")
        assertEquals("BPM-2026-KDC-0001", fresh1Id)
        assertEquals(1, engine.getYearlyMemberCounter(2026))

        // 5. If exact active Member ID collides (RKC-0002 already exists on active m2), skip collision automatically -> 0003!
        val collidingMember = FamilyMember(id = "fresh_2", fullName = "Rajesh Kumar Chaudhary")
        val allWithFresh1 = existingAfterReset + fresh1.copy(memberCode = fresh1Id)
        val fresh2Id = engine.allocateMemberId(collidingMember, allWithFresh1, registrationYear = 2026, requestId = "fresh_r2")
        assertEquals("BPM-2026-RKC-0003", fresh2Id)
        assertEquals(3, engine.getYearlyMemberCounter(2026))

        // 6. Remote Firestore counter sync aligns another device/session to the same epoch and counter
        val syncedEngine = com.example.domain.BaglaIdRegistryEngine()
        syncedEngine.seedFromExisting(families = emptyList(), members = existingAfterReset)
        assertEquals(3, syncedEngine.getYearlyMemberCounter(2026))
        syncedEngine.syncRemoteMemberCounter(year = 2026, lastSerial = 0, resetEpoch = 1)
        assertEquals(1, syncedEngine.getMemberResetEpoch(2026))
        assertEquals(0, syncedEngine.getYearlyMemberCounter(2026))
        val syncedFresh = syncedEngine.allocateMemberId(
            FamilyMember(id = "synced_1", fullName = "Devendra Patel"),
            existingAfterReset,
            registrationYear = 2026,
            requestId = "synced_r1"
        )
        assertTrue(syncedFresh.endsWith("-0001"))
        assertEquals(1, syncedEngine.getYearlyMemberCounter(2026))

        // 7. Family ID sequence remains strictly unaffected by Member ID counter reset
        val f2 = engine.allocateFamilyId(
            familyDocId = "fp_2",
            familyName = "Bagla Sub Branch",
            requestId = "fam_req_2"
        )
        assertEquals("BF-0002", f2)
    }

    @Test
    fun allFourThemes_haveDistinctLightAndDarkColorPalettes() {
        val lightSchemes = com.example.data.FestivalTheme.entries.map { theme ->
            com.example.ui.theme.baglaColorSchemeFor(festivalTheme = theme, darkTheme = false)
        }
        val darkSchemes = com.example.data.FestivalTheme.entries.map { theme ->
            com.example.ui.theme.baglaColorSchemeFor(festivalTheme = theme, darkTheme = true)
        }

        // Every theme must yield a unique primary color in both Light and Dark modes
        assertEquals(4, lightSchemes.map { it.primary }.toSet().size)
        assertEquals(4, darkSchemes.map { it.primary }.toSet().size)
        assertEquals(4, lightSchemes.map { it.background }.toSet().size)
        assertEquals(4, darkSchemes.map { it.background }.toSet().size)
    }

    @Test
    fun githubReleaseFetcher_neverReturnsBrokenUrlWhenUnconfiguredOrInvalid() {
        // Unconfigured empty repo returns NOT_CONFIGURED with empty fallback URL (no 404 link)
        val emptyResult = kotlinx.coroutines.runBlocking {
            com.example.domain.GitHubReleaseFetcher.fetchLatestApkRelease("")
        }
        assertTrue(emptyResult is com.example.domain.GitHubReleaseLookupResult.Error)
        val emptyErr = emptyResult as com.example.domain.GitHubReleaseLookupResult.Error
        assertEquals(com.example.domain.GitHubLookupErrorReason.NOT_CONFIGURED, emptyErr.reason)
        assertEquals("", emptyErr.fallbackReleasesUrl)
        assertFalse(emptyErr.repoExistsOnGitHub)

        // Invalid repo format returns INVALID_REPO_FORMAT with empty fallback URL
        val invalidResult = kotlinx.coroutines.runBlocking {
            com.example.domain.GitHubReleaseFetcher.fetchLatestApkRelease("https://example.com/not-github")
        }
        assertTrue(invalidResult is com.example.domain.GitHubReleaseLookupResult.Error)
        val invalidErr = invalidResult as com.example.domain.GitHubReleaseLookupResult.Error
        assertEquals(com.example.domain.GitHubLookupErrorReason.INVALID_REPO_FORMAT, invalidErr.reason)
        assertEquals("", invalidErr.fallbackReleasesUrl)
        assertFalse(invalidErr.repoExistsOnGitHub)

        // Built-in default public GitHub repository is pre-configured and valid
        assertEquals(
            "navinbhaichaudhary108-pixel/BAGLA-PARIVAR-APP",
            com.example.data.LocalEcosystemStore.DEFAULT_GITHUB_REPO
        )
        assertEquals(
            "navinbhaichaudhary108-pixel/BAGLA-PARIVAR-APP",
            com.example.domain.GitHubReleaseFetcher.parseOwnerRepo(
                com.example.data.LocalEcosystemStore.DEFAULT_GITHUB_REPO
            )
        )
    }

    @Test
    fun vamshvrukshTreeLayoutEngine_guaranteesZeroOverlapAndExactConnectorAlignment() {
        val m = { id: String, name: String, gender: String, gen: Long, father: String, mother: String, spouse: String ->
            FamilyMember(
                id = id,
                fullName = name,
                gujaratiName = name,
                gender = gender,
                generation = gen,
                fatherId = father,
                motherId = mother,
                spouseId = spouse
            )
        }
        val members = listOf(
            // Root 1: Couple + 3 children (couples + single) + grandchildren
            m("r1_h", "જગશીભાઈ ગોવદાભાઈ પટેલ", "MALE", 1L, "", "", "r1_w"),
            m("r1_w", "ગંગાબેન જગશીભાઈ પટેલ", "FEMALE", 1L, "", "", "r1_h"),
            m("c1_h", "જેઠાભાઈ જગશીભાઈ પટેલ", "MALE", 2L, "r1_h", "r1_w", "c1_w"),
            m("c1_w", "સવિતાબેન જેઠાભાઈ પટેલ", "FEMALE", 2L, "", "", "c1_h"),
            m("c2_h", "કાનાભાઈ જગશીભાઈ પટેલ", "MALE", 2L, "r1_h", "r1_w", "c2_w"),
            m("c2_w", "શારદાબેન કાનાભાઈ પટેલ", "FEMALE", 2L, "", "", "c2_h"),
            m("c3_s", "રમેશભાઈ જગશીભાઈ પટેલ", "MALE", 2L, "r1_h", "r1_w", ""),
            m("g1", "નવીનભાઈ કાનાભાઈ ચૌધરી", "MALE", 3L, "c2_h", "c2_w", ""),
            m("g2", "પ્રકાશભાઈ કાનાભાઈ ચૌધરી", "MALE", 3L, "c2_h", "c2_w", ""),
            // Root 2: Second independent branch to verify multi-root horizontal separation
            m("r2_h", "ભગવાનભાઈ પટેલ", "MALE", 1L, "", "", "r2_w"),
            m("r2_w", "લક્ષ્મીબેન ભગવાનભાઈ પટેલ", "FEMALE", 1L, "", "", "r2_h")
        )

        val graph = com.example.domain.FamilyTreeGraphBuilder.build(members)
        assertEquals(2, graph.roots.size)

        val plan = com.example.domain.VamshvrukshTreeLayoutEngine.computeTopDownLayout(
            roots = graph.roots,
            highlightedLineageIds = setOf("r1_h", "r1_w", "c2_h", "c2_w", "g1")
        )

        assertEquals(members.size, plan.memberCards.size)
        assertTrue(plan.connectorSegments.isNotEmpty())

        // 1. Fixed card width inside 130dp..150dp & all coordinates within unified container bounds
        for (card in plan.memberCards) {
            assertTrue("Card width must be in 130..150dp", card.widthDp in 130f..150f)
            assertTrue("Card x must be >= 0", card.xDp >= 0f)
            assertTrue("Card right must be <= totalWidthDp", card.rightDp <= plan.totalWidthDp)
            assertTrue("Card y must be >= 0", card.yDp >= 0f)
            assertTrue("Card bottom must be <= totalHeightDp", card.bottomDp <= plan.totalHeightDp)
        }

        // 2. Pairwise zero-overlap AND strict minimum separation (>= 24dp horizontal, >= 48dp vertical)
        for (i in plan.memberCards.indices) {
            for (j in i + 1 until plan.memberCards.size) {
                val a = plan.memberCards[i]
                val b = plan.memberCards[j]
                val overlapX = minOf(a.rightDp, b.rightDp) - maxOf(a.xDp, b.xDp)
                val overlapY = minOf(a.bottomDp, b.bottomDp) - maxOf(a.yDp, b.yDp)
                assertFalse(
                    "Cards ${a.member.id} and ${b.member.id} must NEVER overlap",
                    overlapX > 0f && overlapY > 0f
                )
                // Same generation row -> horizontal gap must be at least 24dp
                if (kotlin.math.abs(a.yDp - b.yDp) < 0.5f) {
                    val horizontalGap = maxOf(a.xDp - b.rightDp, b.xDp - a.rightDp)
                    assertTrue(
                        "Horizontal gap between ${a.member.id} and ${b.member.id} was $horizontalGap dp (< 24dp)",
                        horizontalGap >= 24f - 0.01f
                    )
                } else {
                    // Different generation rows -> vertical gap must be at least 48dp
                    val verticalGap = maxOf(a.yDp - b.bottomDp, b.yDp - a.bottomDp)
                    assertTrue(
                        "Vertical gap between ${a.member.id} and ${b.member.id} was $verticalGap dp (< 48dp)",
                        verticalGap >= 48f - 0.01f
                    )
                }
            }
        }

        // 3. Every connector segment stays strictly inside the unified container bounds
        for (seg in plan.connectorSegments) {
            assertTrue(seg.startXDp in 0f..plan.totalWidthDp)
            assertTrue(seg.endXDp in 0f..plan.totalWidthDp)
            assertTrue(seg.startYDp in 0f..plan.totalHeightDp)
            assertTrue(seg.endYDp in 0f..plan.totalHeightDp)
        }
    }

    @Test
    fun digitalFamilyIdCard_qrDeepLinkAndMetadataHelpersWorkReliably() {
        val head = FamilyMember(
            id = "mem_head_01",
            memberCode = "BPM-26-0001",
            familyCode = "BF-0001",
            fullName = "Kanabhai Patel",
            gujaratiName = "કાનાભાઈ પટેલ",
            gender = "MALE",
            generation = 1L,
            village = "બાગલા",
            bloodGroup = "B+",
            phone = "9876543210"
        )
        val son = FamilyMember(
            id = "mem_son_02",
            memberCode = "BPM-26-0002",
            familyCode = "BF-0001",
            fullName = "Navinbhai Patel",
            gujaratiName = "નવીનભાઈ પટેલ",
            gender = "MALE",
            generation = 2L,
            fatherId = "mem_head_01",
            village = "બાગલા",
            bloodGroup = "O+",
            phone = "9898989898"
        )
        val allMembers = listOf(head, son)

        // 1. Safe QR payload encodes deep link and round-trips to exact member ID
        val payload = com.example.domain.ContactAndExportHelpers.buildSafeEmergencyQrPayload(
            son,
            "BPM-26-0002",
            "BF-0001"
        )
        assertTrue(payload.contains("baglaparivar://member/mem_son_02"))
        assertEquals(
            "mem_son_02",
            com.example.domain.ContactAndExportHelpers.extractMemberRefFromQrPayload(payload)
        )
        assertEquals(
            "mem_head_01",
            com.example.domain.ContactAndExportHelpers.extractMemberRefFromQrPayload("baglaparivar://member/mem_head_01?familyId=BF-0001&memberId=BPM-26-0001")
        )
        assertEquals(
            "BPM-26-0002",
            com.example.domain.ContactAndExportHelpers.extractMemberRefFromQrPayload("Member ID: BPM-26-0002")
        )

        // 2. ZXing encodes the payload into a valid square BitMatrix with quiet zone
        val matrix = com.google.zxing.qrcode.QRCodeWriter().encode(
            payload,
            com.google.zxing.BarcodeFormat.QR_CODE,
            256,
            256
        )
        assertEquals(256, matrix.width)
        assertEquals(256, matrix.height)

        // 3. Relation and Joining Year helpers
        assertEquals(
            "મુખ્ય વડીલ • પેઢી ૧",
            com.example.domain.ContactAndExportHelpers.resolveMemberRelationLabel(head, allMembers, AppLanguage.GUJARATI)
        )
        assertEquals(
            "પુત્ર • પેઢી ૨",
            com.example.domain.ContactAndExportHelpers.resolveMemberRelationLabel(son, allMembers, AppLanguage.GUJARATI)
        )
        assertEquals(
            "૨૦૨૬",
            com.example.domain.ContactAndExportHelpers.resolveJoiningYearDisplay(son, "BPM-26-0002", AppLanguage.GUJARATI)
        )
        assertEquals(
            "2026",
            com.example.domain.ContactAndExportHelpers.resolveJoiningYearDisplay(son, "BPM-2026-0002", AppLanguage.ENGLISH)
        )

        // 4. Current location, occupation, and dual permanent/current address helpers
        val detailed = son.copy(
            village = "રાણેસરી",
            currentLocation = "અમદાવાદ",
            profession = "સોફ્ટવેર એન્જિનિયર",
            permanentAddress = "રાણેસરી, તા. વડગામ, બનાસકાંઠા",
            currentAddress = "બોપલ, અમદાવાદ",
            pinCode = "385410"
        )
        assertEquals(
            "અમદાવાદ",
            com.example.domain.ContactAndExportHelpers.resolveIdCardCurrentLocation(detailed, AppLanguage.GUJARATI)
        )
        assertEquals(
            "સોફ્ટવેર એન્જિનિયર",
            com.example.domain.ContactAndExportHelpers.resolveIdCardOccupation(detailed, AppLanguage.GUJARATI)
        )
        val (permAddr, currAddr) = com.example.domain.ContactAndExportHelpers.resolveIdCardAddresses(detailed, AppLanguage.GUJARATI)
        assertEquals("રાણેસરી, તા. વડગામ, બનાસકાંઠા - 385410", permAddr)
        assertEquals("બોપલ, અમદાવાદ", currAddr)
    }

    @Test
    fun aiAgentBulkUpdateTool_enforcesAdminAndParsesGujaratiCommands() {
        val service = com.example.ai.AiAgentService()
        val members = listOf(
            FamilyMember(id = "m1", fullName = "Navinbhai Patel", gujaratiName = "નવીનભાઈ પટેલ", village = ""),
            FamilyMember(id = "m2", fullName = "Jethabhai Patel", gujaratiName = "જેઠાભાઈ પટેલ", village = ""),
            FamilyMember(id = "m3", fullName = "Rameshbhai Patel", gujaratiName = "રમેશભાઈ પટેલ", village = "થરાદ"),
            FamilyMember(id = "m4", fullName = "Kishorbhai Patel", gujaratiName = "કિશોરભાઈ પટેલ", village = "રાણેસરી")
        )

        // 1. Non-admin is blocked from preparing bulk updates
        val denied = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_PREPARE_BULK_UPDATE_MEMBERS,
            args = mapOf("fieldKey" to "village", "newValue" to "રાણેસરી", "scope" to "ALL"),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI,
            isAdmin = false
        )
        assertEquals(false, denied.fields["authorized"])
        assertEquals(null, denied.card)

        // 2. Admin EMPTY_ONLY targets only blank-village records (m1, m2)
        val emptyOnly = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_PREPARE_BULK_UPDATE_MEMBERS,
            args = mapOf("fieldKey" to "village", "newValue" to "રાણેસરી", "scope" to "EMPTY_ONLY"),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI,
            isAdmin = true
        )
        val emptyCard = emptyOnly.card as? com.example.ai.AgentCardPayload.BulkUpdateMembersCard
        assertTrue(emptyCard != null)
        assertEquals(listOf("m1", "m2"), emptyCard!!.targetMemberIds)
        assertEquals("ગામ", emptyCard.fieldLabelGu)
        assertEquals("રાણેસરી", emptyCard.newValue)
        assertEquals("EMPTY_ONLY", emptyCard.scopeFilter)

        // 3. Admin ALL targets everyone whose village != રાણેસરી (m1, m2, m3)
        val allDiff = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_PREPARE_BULK_UPDATE_MEMBERS,
            args = mapOf("fieldKey" to "village", "newValue" to "રાણેસરી", "scope" to "ALL"),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI,
            isAdmin = true
        )
        val allCard = allDiff.card as? com.example.ai.AgentCardPayload.BulkUpdateMembersCard
        assertTrue(allCard != null)
        assertEquals(listOf("m1", "m2", "m3"), allCard!!.targetMemberIds)

        // 4. Local natural-language Gujarati bulk update parsing works offline/without API key
        val guAllRes = service.tryRunLocalOfflineFallback(
            userMessage = "બધા સભ્યોમાં ગામ રાણેસરી ઉમેરો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI,
            isAdmin = true
        )
        assertTrue(guAllRes != null)
        val parsedCard1 = guAllRes!!.cards.firstOrNull() as? com.example.ai.AgentCardPayload.BulkUpdateMembersCard
        assertTrue(parsedCard1 != null)
        assertEquals("village", parsedCard1!!.fieldKey)
        assertEquals("રાણેસરી", parsedCard1.newValue)
        assertEquals("ALL", parsedCard1.scopeFilter)
        assertEquals(3, parsedCard1.targetMemberIds.size)

        val guEmptyRes = service.tryRunLocalOfflineFallback(
            userMessage = "ખાલી ગામ વાળા સભ્યોમાં 'રાણેસરી' ઉમેરો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI,
            isAdmin = true
        )
        val parsedCard2 = guEmptyRes?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.BulkUpdateMembersCard
        assertTrue(parsedCard2 != null)
        assertEquals("EMPTY_ONLY", parsedCard2!!.scopeFilter)
        assertEquals(2, parsedCard2.targetMemberIds.size)

        // 5. Non-admin Gujarati bulk command via local fallback returns permission refusal without card
        val nonAdminFallback = service.tryRunLocalOfflineFallback(
            userMessage = "બધા સભ્યોમાં ગામ રાણેસરી ઉમેરો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI,
            isAdmin = false
        )
        assertTrue(nonAdminFallback != null)
        assertTrue(nonAdminFallback!!.cards.isEmpty())
        assertTrue(nonAdminFallback.replyText.contains("એડમિન"))
    }

    @Test
    fun aiAgentSuperAssistant_allTenToolsAndGujaratiIntentsWorkReliably() {
        val service = com.example.ai.AiAgentService()
        val members = listOf(
            FamilyMember(
                id = "m_karan",
                fullName = "Karanbhai Patel",
                gujaratiName = "કરણભાઈ પટેલ",
                village = "રાણેસરી",
                city = "પાલનપુર",
                phone = "9876501234",
                email = "karan.bagla@example.com"
            ),
            FamilyMember(
                id = "m_navin",
                fullName = "Navinbhai Patel",
                gujaratiName = "નવીનભાઈ પટેલ",
                village = "રાણેસરી",
                city = "અમદાવાદ",
                phone = "9898981111"
            )
        )
        val notes = listOf(
            com.example.data.SmartNote(
                id = "note_1",
                title = "અંબાજી પ્રવાસ",
                content = "સવારે ૬ વાગ્યે નીકળવું અને પ્રસાદ લાવવો",
                category = "TRAVEL"
            )
        )

        // 1. Maps & Navigation tool + Gujarati fallback
        val mapsRes = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_MAPS_NAVIGATION,
            args = mapOf("destinationOrQuery" to "નજીકની હોસ્પિટલ", "mode" to "SEARCH"),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val mapsCard = mapsRes.card as? com.example.ai.AgentCardPayload.MapsNavigationCard
        assertNotNull(mapsCard)
        assertEquals("SEARCH", mapsCard!!.mode)
        assertTrue(
            com.example.domain.PersonalAssistantHelpers.buildMapsWebFallbackUrl("Ambaji Temple", true)
                .contains("destination=Ambaji+Temple")
        )

        val mapsFallback = service.tryRunLocalOfflineFallback(
            userMessage = "અંબાજી મંદિર જવાનો રસ્તો Google Maps પર બતાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        assertEquals(listOf(com.example.ai.AiAgentService.TOOL_MAPS_NAVIGATION), mapsFallback?.toolCallsExecuted)

        // 2. Travel & Booking tool + provider filtering
        val bookingOptions = com.example.domain.PersonalAssistantHelpers.buildBookingOptions(
            origin = "Ahmedabad",
            destination = "Ambaji",
            date = "2026-12-20",
            travelMode = "TRAIN"
        )
        assertTrue(bookingOptions.any { it.providerId == "IRCTC" })
        assertTrue(bookingOptions.none { it.providerId == "REDBUS" })

        val travelFallback = service.tryRunLocalOfflineFallback(
            userMessage = "અમદાવાદ થી અંબાજી ટ્રેન ટિકિટ બુકિંગ બતાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val travelCard = travelFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.TravelBookingCard
        assertNotNull(travelCard)
        assertEquals("TRAIN", travelCard!!.travelMode)
        assertTrue(travelCard.bookingOptions.any { it.providerId == "IRCTC" })

        // 3. Gmail Summarize & Compose + RFC2822 MIME formatting
        val summarizeFallback = service.tryRunLocalOfflineFallback(
            userMessage = "મારા તાજેતરના Gmail ઈમેલ્સ બતાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val summaryCard = summarizeFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.EmailSummaryCard
        assertNotNull(summaryCard)
        assertTrue(summaryCard!!.needsGmailConnect)

        val composeFallback = service.tryRunLocalOfflineFallback(
            userMessage = "કરણ ને ઈમેલ મોકલો કે કાલે મિટિંગ છે",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val composeCard = composeFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.ComposeEmailConfirmationCard
        assertNotNull(composeCard)
        assertEquals("karan.bagla@example.com", composeCard!!.to)

        val mime = com.example.domain.GmailAssistantClient.buildRfc2822Message(
            to = "karan.bagla@example.com",
            subject = "Bagla Parivar Invite",
            body = "Jai Shri Krishna"
        )
        assertTrue(mime.contains("To: karan.bagla@example.com\r\n"))
        assertTrue(mime.contains("Subject: Bagla Parivar Invite\r\n"))
        assertTrue(mime.endsWith("\r\n\r\nJai Shri Krishna"))

        // 4. Smart Notes (LIST & CREATE)
        val listNotesFallback = service.tryRunLocalOfflineFallback(
            userMessage = "મારી સાચવેલી નોંધો બતાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI,
            smartNotes = notes
        )
        val listNoteCard = listNotesFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.SmartNoteCard
        assertNotNull(listNoteCard)
        assertEquals("LIST", listNoteCard!!.action)
        assertEquals(1, listNoteCard.existingNotes.size)

        val createNoteRes = service.executeLocalToolFromMap(
            toolName = com.example.ai.AiAgentService.TOOL_MANAGE_NOTES,
            args = mapOf("action" to "CREATE", "title" to "લગ્ન ખર્ચ", "content" to "માંડવો અને ભોજન"),
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI,
            smartNotes = notes
        )
        val createNoteCard = createNoteRes.card as? com.example.ai.AgentCardPayload.SmartNoteCard
        assertNotNull(createNoteCard)
        assertEquals("CREATE", createNoteCard!!.action)
        assertEquals("લગ્ન ખર્ચ", createNoteCard.title)

        // 5. Call or WhatsApp unified family member match
        val callFallback = service.tryRunLocalOfflineFallback(
            userMessage = "કરણભાઈ ને કૉલ કરો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val callCard = callFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.PhoneCallWhatsAppCard
        assertNotNull(callCard)
        assertEquals("CALL", callCard!!.actionType)
        assertTrue(callCard.matches.any { it.phone == "9876501234" && it.source == "FAMILY" })

        // 6. Calendar & Native Alarm / Timer
        val alarmFallback = service.tryRunLocalOfflineFallback(
            userMessage = "સવારે 6:30 નો એલાર્મ સેટ કરો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val alarmCard = alarmFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.CalendarAlarmCard
        assertNotNull(alarmCard)
        assertEquals("ALARM", alarmCard!!.kind)
        assertEquals(6, alarmCard.hour)
        assertEquals(30, alarmCard.minute)

        val timerFallback = service.tryRunLocalOfflineFallback(
            userMessage = "10 મિનિટ નો ટાઇમર સેટ કરો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val timerCard = timerFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.CalendarAlarmCard
        assertEquals("TIMER", timerCard?.kind)
        assertEquals(600, timerCard?.durationSeconds)

        // 7. Weather fallback & WMO weather code descriptions
        val weatherFallback = service.tryRunLocalOfflineFallback(
            userMessage = "પાલનપુર નું આજનું હવામાન બતાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val weatherCard = weatherFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.WeatherInfoCard
        assertNotNull(weatherCard)
        assertTrue(weatherCard!!.query.contains("પાલનપુર"))
        assertEquals("☀️", com.example.domain.PersonalAssistantHelpers.describeWmoCode(0).first)
        assertEquals("⛈️", com.example.domain.PersonalAssistantHelpers.describeWmoCode(95).first)

        // 8. Media & Utility App Launcher
        val ytFallback = service.tryRunLocalOfflineFallback(
            userMessage = "YouTube પર શ્રી કૃષ્ણ ભજન ચલાવો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val ytCard = ytFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.MediaLauncherCard
        assertNotNull(ytCard)
        assertEquals("YOUTUBE", ytCard!!.targetType)

        // 9. Device Control (Torch ON / Phone Silent)
        val torchFallback = service.tryRunLocalOfflineFallback(
            userMessage = "ફોનની ટોર્ચ ચાલુ કરો",
            members = members,
            familyProfiles = emptyList(),
            language = AppLanguage.GUJARATI
        )
        val torchCard = torchFallback?.cards?.firstOrNull() as? com.example.ai.AgentCardPayload.DeviceControlCard
        assertNotNull(torchCard)
        assertEquals("FLASHLIGHT", torchCard!!.controlType)
        assertEquals("ON", torchCard.actionValue)
    }

    @Test
    fun relationshipFinder_richGujaratiKinshipVevaiGreatGrandchildAndCircle() {
        val m = { id: String, gu: String, gender: String, father: String, mother: String, spouse: String, dob: String ->
            FamilyMember(
                id = id,
                fullName = gu,
                gujaratiName = gu,
                gender = gender,
                fatherId = father,
                motherId = mother,
                spouseId = spouse,
                birthDate = dob
            )
        }
        val members = listOf(
            m("ggf", "ગોવદાભાઈ", "MALE", "", "", "ggm", "1920-01-01"),
            m("ggm", "જમનાબેન", "FEMALE", "", "", "ggf", "1924-01-01"),
            m("gf", "જગશીભાઈ", "MALE", "ggf", "ggm", "gm", "1945-05-05"),
            m("gm", "ગંગાબેન", "FEMALE", "", "", "gf", "1948-06-06"),
            m("mota", "જેઠાભાઈ", "MALE", "gf", "gm", "motiba", "1968-01-01"),
            m("motiba", "સવિતાબેન", "FEMALE", "", "", "mota", "1970-01-01"),
            m("father", "કાનાભાઈ", "MALE", "gf", "gm", "mother", "1972-03-10"),
            m("kaka", "રમેશભાઈ", "MALE", "gf", "gm", "kaki", "1976-08-12"),
            m("kaki", "રેખાબેન", "FEMALE", "", "", "kaka", "1978-09-12"),
            m("foi", "કમળાબેન", "FEMALE", "gf", "gm", "fua", "1974-04-04"),
            m("fua", "દિનેશભાઈ", "MALE", "", "", "foi", "1972-02-02"),
            // Maternal side
            m("nana", "રામજીભાઈ", "MALE", "", "", "nani", "1946-01-01"),
            m("nani", "શાંતાબેન", "FEMALE", "", "", "nana", "1949-01-01"),
            m("mother", "ગીતાબેન", "FEMALE", "nana", "nani", "father", "1975-05-05"),
            m("mama", "ભરતભાઈ", "MALE", "nana", "nani", "mami", "1977-01-01"),
            m("mami", "મીનાબેન", "FEMALE", "", "", "mama", "1979-01-01"),
            m("masi", "સીતાબેન", "FEMALE", "nana", "nani", "masa", "1980-01-01"),
            m("masa", "મહેશભાઈ", "MALE", "", "", "masi", "1978-01-01"),
            // Self, younger brother, sister, wife, in-laws, son, daughter-in-law, grandchild
            m("me", "નવીનભાઈ", "MALE", "father", "mother", "wife", "1995-08-15"),
            m("ybro", "કિરણભાઈ", "MALE", "father", "mother", "", "1998-01-01"),
            m("sis", "દિવ્યાબેન", "FEMALE", "father", "mother", "banevi", "1993-02-02"),
            m("banevi", "હરેશભાઈ", "MALE", "", "", "sis", "1991-01-01"),
            m("fil", "પ્રકાશભાઈ", "MALE", "", "", "mil", "1970-01-01"),
            m("mil", "લક્ષ્મીબેન", "FEMALE", "", "", "fil", "1973-01-01"),
            m("wife", "કાજલબેન", "FEMALE", "fil", "mil", "me", "1996-06-06"),
            m("salo", "જયેશભાઈ", "MALE", "fil", "mil", "", "1999-01-01"),
            m("son", "આરવ", "MALE", "me", "wife", "dil", "2020-01-01"),
            m("dil", "માનસી", "FEMALE", "vevai", "vevan", "son", "2021-01-01"),
            m("vevai", "અરવિંદભાઈ", "MALE", "", "", "vevan", "1992-01-01"),
            m("vevan", "ઉષાબેન", "FEMALE", "", "", "vevai", "1994-01-01")
        )

        // 1. Bidirectional Great-Grandparent <-> Great-Grandchild (પરદાદા <-> પરપૌત્ર)
        val pardada = RelationshipFinder.findRelationship(members, "me", "ggf", AppLanguage.GUJARATI)
        assertEquals("પરદાદા", pardada.gujaratiTitle)
        assertEquals(3, pardada.generationDifference)
        assertEquals("ગોવદાભાઈ", pardada.commonAncestorGu)

        val parpautra = RelationshipFinder.findRelationship(members, "ggf", "me", AppLanguage.GUJARATI)
        assertEquals("પરપૌત્ર", parpautra.gujaratiTitle)
        assertEquals(3, parpautra.generationDifference)

        // 2. Paternal elder/younger uncles & aunts (મોટા બાપા, મોટી બા, કાકા, કાકી, ફોઈ, ફુઆ)
        assertEquals("મોટા બાપા", RelationshipFinder.findRelationship(members, "me", "mota", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("મોટી બા", RelationshipFinder.findRelationship(members, "me", "motiba", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("કાકા", RelationshipFinder.findRelationship(members, "me", "kaka", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("કાકી", RelationshipFinder.findRelationship(members, "me", "kaki", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("ફોઈ", RelationshipFinder.findRelationship(members, "me", "foi", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("ફુઆ", RelationshipFinder.findRelationship(members, "me", "fua", AppLanguage.GUJARATI).gujaratiTitle)

        // 3. Maternal uncles & aunts (મામા, મામી, માસી, માસા)
        assertEquals("મામા", RelationshipFinder.findRelationship(members, "me", "mama", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("મામી", RelationshipFinder.findRelationship(members, "me", "mami", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("માસી", RelationshipFinder.findRelationship(members, "me", "masi", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("માસા", RelationshipFinder.findRelationship(members, "me", "masa", AppLanguage.GUJARATI).gujaratiTitle)

        // 4. Marital & in-law Gujarati kinship (પત્ની, સાસુ, સસરા, સાળો, બનેવી, દિયર, નણંદ, પુત્રવધૂ, વેવાઈ, વેવાણ)
        assertEquals("પત્ની", RelationshipFinder.findRelationship(members, "me", "wife", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("સસરા", RelationshipFinder.findRelationship(members, "me", "fil", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("સાસુ", RelationshipFinder.findRelationship(members, "me", "mil", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("સાળો", RelationshipFinder.findRelationship(members, "me", "salo", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("બનેવી", RelationshipFinder.findRelationship(members, "me", "banevi", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("દિયર", RelationshipFinder.findRelationship(members, "wife", "ybro", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("નણંદ", RelationshipFinder.findRelationship(members, "wife", "sis", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("પુત્રવધૂ", RelationshipFinder.findRelationship(members, "me", "dil", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("જમાઈ", RelationshipFinder.findRelationship(members, "vevai", "son", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("વેવાઈ", RelationshipFinder.findRelationship(members, "me", "vevai", AppLanguage.GUJARATI).gujaratiTitle)
        assertEquals("વેવાણ", RelationshipFinder.findRelationship(members, "me", "vevan", AppLanguage.GUJARATI).gujaratiTitle)

        // 5. Immediate family circle for "me" includes parents, wife, siblings, and son
        val circle = RelationshipFinder.findImmediateFamilyCircle(members, "me", AppLanguage.GUJARATI)
        val circleIds = circle.map { it.member.id }.toSet()
        assertTrue(circleIds.containsAll(setOf("father", "mother", "wife", "ybro", "sis", "son")))
        assertEquals(6, circle.size)
    }

    @Test
    fun familyPrideMetadata_departmentsStructuredFieldsAndLegacyNormalization() {
        // 1. PRIDE_CATEGORIES must NOT contain the word "Officers"
        assertTrue(com.example.data.PRIDE_CATEGORIES.none { it.contains("Officers", ignoreCase = true) })
        assertTrue(com.example.data.PRIDE_CATEGORIES.contains("Forest Department"))
        assertTrue(com.example.data.PRIDE_CATEGORIES.contains("Police Department"))
        assertTrue(com.example.data.PRIDE_CATEGORIES.contains("Government Department"))
        assertTrue(com.example.data.PRIDE_CATEGORIES.contains("Medical & Healthcare"))
        assertTrue(com.example.data.PRIDE_CATEGORIES.contains("Law, CA & Finance"))
        assertTrue(com.example.data.PRIDE_CATEGORIES.contains("Engineering & IT"))
        assertTrue(com.example.data.PRIDE_CATEGORIES.any { it.contains("અન્ય") })

        // 2. Legacy category labels normalize cleanly without "Officers"
        assertEquals("Forest Department", com.example.domain.FamilyPrideMetadata.normalizeCategoryDisplay("Forest Department Officers"))
        assertEquals("Police Department", com.example.domain.FamilyPrideMetadata.normalizeCategoryDisplay("Police Officers"))
        assertEquals("Government Department", com.example.domain.FamilyPrideMetadata.normalizeCategoryDisplay("Government Officers"))

        // 3. Forest Department structured round-trip (Beat, Round, Range, Division + Native + Posting)
        val forestInfo = com.example.domain.PrideStructuredInfo(
            departmentType = com.example.domain.PrideDepartmentType.FOREST,
            degreeOrDesignation = "વનરક્ષક (Beat Guard)",
            nativeVillage = "રાણેસરી",
            postingLocation = "ગીર સોમનાથ",
            beat = "જસાધાર",
            round = "બોડીદર",
            range = "જસાધાર",
            division = "ગીર પૂર્વ",
            achievementNote = "વન્યજીવ સંરક્ષણ એવોર્ડ"
        )
        val forestRecord = com.example.domain.FamilyPrideMetadata.applyToRecord(
            com.example.data.CommunityRecord(id = "fp_1", title = "Navinbhai", gujaratiTitle = "નવીનભાઈ"),
            forestInfo
        )
        assertEquals("Forest Department", forestRecord.category)
        assertEquals("વનરક્ષક (Beat Guard)", forestRecord.subtitle)
        assertEquals("રાણેસરી → ગીર સોમનાથ", forestRecord.location)

        val parsedForest = com.example.domain.FamilyPrideMetadata.parse(forestRecord)
        assertEquals(com.example.domain.PrideDepartmentType.FOREST, parsedForest.departmentType)
        assertEquals("વનરક્ષક (Beat Guard)", parsedForest.degreeOrDesignation)
        assertEquals("રાણેસરી", parsedForest.nativeVillage)
        assertEquals("ગીર સોમનાથ", parsedForest.postingLocation)
        assertEquals("જસાધાર", parsedForest.beat)
        assertEquals("બોડીદર", parsedForest.round)
        assertEquals("જસાધાર", parsedForest.range)
        assertEquals("ગીર પૂર્વ", parsedForest.division)
        assertEquals("વન્યજીવ સંરક્ષણ એવોર્ડ", parsedForest.achievementNote)
        assertTrue(parsedForest.buildDepartmentBadgeText().contains("🌳 Forest Department • વનરક્ષક (Beat Guard)"))
        assertEquals(
            "બીટ: જસાધાર • રાઉન્ડ: બોડીદર • રેન્જ: જસાધાર • ડિવિઝન: ગીર પૂર્વ",
            parsedForest.buildPostingSummaryLine(isGu = true)
        )

        // 4. Medical & Healthcare quick pills + workplace summary
        assertTrue(com.example.domain.FamilyPrideMetadata.MEDICAL_PILLS.containsAll(listOf("MBBS", "BAMS", "BHMS", "BDS", "MD / MS", "Nursing")))
        val medInfo = com.example.domain.PrideStructuredInfo(
            departmentType = com.example.domain.PrideDepartmentType.MEDICAL,
            degreeOrDesignation = "BAMS",
            nativeVillage = "પાલનપુર",
            postingLocation = "અમદાવાદ",
            specialization = "આયુર્વેદ ચિકિત્સક",
            hospitalName = "ધન્વંતરી આયુર્વેદ ક્લિનિક"
        )
        val medParsed = com.example.domain.FamilyPrideMetadata.parse(
            com.example.domain.FamilyPrideMetadata.applyToRecord(com.example.data.CommunityRecord(id = "fp_2"), medInfo)
        )
        assertEquals("Medical & Healthcare", medParsed.displayDepartment)
        assertEquals("🩺 Medical & Healthcare • BAMS", medParsed.buildDepartmentBadgeText())
        assertEquals("આયુર્વેદ ચિકિત્સક • ધન્વંતરી આયુર્વેદ ક્લિનિક", medParsed.buildPostingSummaryLine(isGu = true))

        // 5. Custom "અન્ય" writable department preserves custom category & institution
        val customInfo = com.example.domain.PrideStructuredInfo(
            departmentType = com.example.domain.PrideDepartmentType.OTHER,
            customDepartmentName = "બેંકિંગ સેવા",
            degreeOrDesignation = "Branch Manager",
            nativeVillage = "ડીસા",
            postingLocation = "રાજકોટ",
            institutionName = "State Bank of India"
        )
        val customRecord = com.example.domain.FamilyPrideMetadata.applyToRecord(
            com.example.data.CommunityRecord(id = "fp_3"),
            customInfo
        )
        assertEquals("બેંકિંગ સેવા", customRecord.category)
        val customParsed = com.example.domain.FamilyPrideMetadata.parse(customRecord)
        assertEquals(com.example.domain.PrideDepartmentType.OTHER, customParsed.departmentType)
        assertEquals("બેંકિંગ સેવા", customParsed.displayDepartment)
        assertEquals("State Bank of India", customParsed.institutionName)
        assertEquals("🏦 બેંકિંગ સેવા • Branch Manager", customParsed.buildDepartmentBadgeText())
    }

    @Test
    fun bulletinNotificationEvaluationAndPinnedRules() {
        val oldNotice = com.example.data.CommunityRecord(
            id = "n_old",
            moduleType = "FAMILY_SUPPORT",
            category = "BULLETIN_POST:IMPORTANT",
            title = "જૂની પરિવાર બેઠક",
            gujaratiTitle = "જૂની પરિવાર બેઠક",
            subtitle = "કિશોરભાઈ",
            details = "રવિવારે સવારે 9 વાગ્યે બેઠક",
            verified = true,
            createdBy = "user_other",
            createdAt = com.google.firebase.Timestamp(1_700_000_000L, 0)
        )
        val selfPost = com.example.data.CommunityRecord(
            id = "n_self",
            moduleType = "FAMILY_SUPPORT",
            category = "BULLETIN_POST:CONGRATS",
            title = "મારી પોસ્ટ",
            gujaratiTitle = "મારી પોસ્ટ",
            subtitle = "નવીનભાઈ",
            details = "અભિનંદન",
            verified = false,
            createdBy = "user_me",
            createdAt = com.google.firebase.Timestamp(1_700_000_500L, 0)
        )
        val freshUrgentNotice = com.example.data.CommunityRecord(
            id = "n_urgent",
            moduleType = "FAMILY_SUPPORT",
            category = "BULLETIN_POST:URGENT_HELP",
            title = "તાત્કાલિક O+ રક્ત જરૂર",
            gujaratiTitle = "તાત્કાલિક O+ રક્ત જરૂર",
            subtitle = "રમેશભાઈ",
            details = "સિવિલ હોસ્પિટલ અમદાવાદ",
            verified = true,
            createdBy = "user_other_2",
            createdAt = com.google.firebase.Timestamp(1_700_000_900L, 0)
        )

        // 1. Fresh install / first load (lastSeen = 0) establishes baseline and does NOT spam old notices
        val initialEval = com.example.domain.BulletinNotificationHelper.evaluateBulletinFeedState(
            records = listOf(oldNotice),
            currentUserId = "user_me",
            lastSeenTimestampMillis = 0L,
            alreadyNotifiedIds = emptySet(),
            dismissedPinnedIds = emptySet(),
            hasInitializedBaseline = false,
            nowMillis = 1_700_000_100_000L
        )
        assertEquals(0, initialEval.unreadCount)
        assertTrue(initialEval.newlyArrivedNotices.isEmpty())
        assertEquals("n_old", initialEval.topPinnedNotice?.id)
        assertNotNull(initialEval.baselineTimestampToPersist)

        val baseline = initialEval.baselineTimestampToPersist!!

        // 2. Subsequent real-time snapshot with self-post + someone else's urgent post
        //    excludes selfPost and surfaces freshUrgentNotice + unreadCount = 1
        val liveEval = com.example.domain.BulletinNotificationHelper.evaluateBulletinFeedState(
            records = listOf(oldNotice, selfPost, freshUrgentNotice),
            currentUserId = "user_me",
            lastSeenTimestampMillis = baseline,
            alreadyNotifiedIds = emptySet(),
            dismissedPinnedIds = emptySet(),
            hasInitializedBaseline = true,
            nowMillis = 1_700_000_950_000L
        )
        assertEquals(1, liveEval.unreadCount)
        assertEquals(listOf("n_urgent"), liveEval.newlyArrivedNotices.map { it.id })
        assertEquals("n_urgent", liveEval.topPinnedNotice?.id)
        assertTrue(com.example.domain.BulletinNotificationHelper.isUrgentNotice(freshUrgentNotice))
        assertFalse(com.example.domain.BulletinNotificationHelper.isUrgentNotice(oldNotice))

        // 3. Dismissing top pinned notice falls back to next pinned notice
        val dismissedEval = com.example.domain.BulletinNotificationHelper.evaluateBulletinFeedState(
            records = listOf(oldNotice, selfPost, freshUrgentNotice),
            currentUserId = "user_me",
            lastSeenTimestampMillis = baseline,
            alreadyNotifiedIds = setOf("n_urgent"),
            dismissedPinnedIds = setOf("n_urgent"),
            hasInitializedBaseline = true,
            nowMillis = 1_700_000_960_000L
        )
        assertTrue(dismissedEval.newlyArrivedNotices.isEmpty())
        assertEquals(1, dismissedEval.unreadCount)
        assertEquals("n_old", dismissedEval.topPinnedNotice?.id)

        // 4. Opening bulletin marks lastSeen >= freshUrgentNotice -> unread count drops to 0
        val afterReadEval = com.example.domain.BulletinNotificationHelper.evaluateBulletinFeedState(
            records = listOf(oldNotice, selfPost, freshUrgentNotice),
            currentUserId = "user_me",
            lastSeenTimestampMillis = 1_700_000_900_000L,
            alreadyNotifiedIds = setOf("n_urgent"),
            dismissedPinnedIds = emptySet(),
            hasInitializedBaseline = true,
            nowMillis = 1_700_000_970_000L
        )
        assertEquals(0, afterReadEval.unreadCount)
        assertEquals("", com.example.domain.BulletinNotificationHelper.formatBadgeCount(0))
        assertEquals("3", com.example.domain.BulletinNotificationHelper.formatBadgeCount(3))
        assertEquals("9+", com.example.domain.BulletinNotificationHelper.formatBadgeCount(12))

        // 5. Category metadata checks
        val urgentMeta = com.example.domain.BulletinNotificationHelper.categoryDisplayInfo(freshUrgentNotice, isGu = true)
        assertEquals("🩸", urgentMeta.emoji)
        assertEquals("તાત્કાલિક મદદ / રક્તદાન", urgentMeta.label)
        assertTrue(urgentMeta.isUrgent)
    }

    @Test
    fun familyHeritageArchive_normalizationDeduplicationAndHeroDefaults() {
        // 1. Legacy & current category normalization into the 4 Heritage archive categories
        assertEquals(
            com.example.domain.FamilyHeritageHelper.CAT_KULDEVI,
            com.example.domain.FamilyHeritageHelper.normalizeCategoryCode("Kuldevi")
        )
        assertEquals(
            com.example.domain.FamilyHeritageHelper.CAT_KULDEVI,
            com.example.domain.FamilyHeritageHelper.normalizeCategoryCode("મૂળ ગામ & ગોત્ર")
        )
        assertEquals(
            com.example.domain.FamilyHeritageHelper.CAT_ELDERS,
            com.example.domain.FamilyHeritageHelper.normalizeCategoryCode("Grandparents Biography")
        )
        assertEquals(
            com.example.domain.FamilyHeritageHelper.CAT_RITUALS,
            com.example.domain.FamilyHeritageHelper.normalizeCategoryCode("રીત-રિવાજો & પરંપરા")
        )
        assertEquals(
            com.example.domain.FamilyHeritageHelper.CAT_PHOTOS,
            com.example.domain.FamilyHeritageHelper.normalizeCategoryCode("જૂની યાદો & ફોટા")
        )
        assertTrue(
            com.example.domain.FamilyHeritageHelper.matchesCategory(
                "Traditions",
                com.example.domain.FamilyHeritageHelper.CAT_RITUALS
            )
        )
        assertTrue(
            com.example.domain.FamilyHeritageHelper.matchesCategory("Any", null)
        )

        // 2. Deduplication excludes DADA_MEMORIAL_* and merges duplicate fingerprints keeping richer card
        val bareStory = com.example.data.CommunityRecord(
            id = "h_bare",
            moduleType = "HERITAGE_STORY",
            category = "Grandparents Biography",
            title = "દાદાજીની જીવનગાથા",
            gujaratiTitle = "દાદાજીની જીવનગાથા",
            details = "રાણેસરી ગામમાં પરિવારનો પાયો નાખ્યો."
        )
        val richDuplicate = bareStory.copy(
            id = "h_rich",
            category = com.example.domain.FamilyHeritageHelper.CAT_ELDERS,
            location = "રાણેસરી",
            photoUri = "https://example.com/dada.jpg"
        )
        val dadaMemorial = com.example.data.CommunityRecord(
            id = "dm_1",
            moduleType = "HERITAGE_STORY",
            category = "DADA_MEMORIAL_PHOTO",
            title = "સ્મૃતિ ફોટો"
        )
        val balGokul = com.example.data.CommunityRecord(
            id = "bg_1",
            moduleType = "BAL_GOKUL",
            category = "ચિત્રકળા / Drawing",
            title = "કાવ્યાનું ચિત્ર"
        )

        val deduped = com.example.domain.FamilyHeritageHelper.filterAndDeduplicateRecords(
            listOf(bareStory, richDuplicate, dadaMemorial, balGokul)
        )
        assertEquals(1, deduped.size)
        assertEquals("h_rich", deduped.first().id)

        // 3. Hero defaults always show ચામુંડા માઁ, ગોવદાભાઈ, રાણેસરી when empty
        val defaultHero = com.example.domain.FamilyHeritageHelper.resolveKuldeviHeroData(emptyList(), isGu = true)
        assertEquals("ચામુંડા માઁ", defaultHero.kuldeviName)
        assertEquals("ગોવદાભાઈ", defaultHero.gotra)
        assertEquals("રાણેસરી", defaultHero.ancestralVillage)
        assertTrue(defaultHero.darshanTimings.isNotBlank())
        assertTrue(defaultHero.festivalDates.isNotBlank())

        // 4. Year/Tithi tag, TTS narration & Share formatting
        val ritual = com.example.data.CommunityRecord(
            id = "h_ritual",
            moduleType = "HERITAGE_STORY",
            category = com.example.domain.FamilyHeritageHelper.CAT_RITUALS,
            title = "કુળદેવી આઠમ હવન",
            gujaratiTitle = "કુળદેવી આઠમ હવન",
            subtitle = "ગોવદાભાઈ શાખા",
            location = "રાણેસરી",
            amountOrSeats = "ચૈત્ર સુદ આઠમ",
            details = "દર વર્ષે સમગ્ર પરિવાર હવનમાં જોડાય છે."
        )
        assertEquals("ચૈત્ર સુદ આઠમ", com.example.domain.FamilyHeritageHelper.extractYearOrTithiTag(ritual))
        val tts = com.example.domain.FamilyHeritageHelper.buildTtsNarrationText(ritual, isGu = true)
        assertTrue(tts.contains("કુળદેવી આઠમ હવન"))
        assertTrue(tts.contains("ચૈત્ર સુદ આઠમ"))
        val share = com.example.domain.FamilyHeritageHelper.buildShareHeritageText(ritual, isGu = true)
        assertTrue(share.contains("🙏 બગલા પરિવાર વારસો — કુળદેવી આઠમ હવન"))
        assertTrue(share.contains("🗓️ ચૈત્ર સુદ આઠમ"))
        assertTrue(share.contains("📍 રાણેસરી"))
    }

    @Test
    fun balGopalHelper_oneBlessingRuleCategoriesStarKidAndShareText() {
        // 1. Category normalization across legacy and current Bal Gopal categories
        assertEquals(
            com.example.domain.BalGokulHelper.CAT_ART,
            com.example.domain.BalGokulHelper.normalizeCategoryCode("ચિત્રકળા / Drawing")
        )
        assertEquals(
            com.example.domain.BalGokulHelper.CAT_SHLOKA,
            com.example.domain.BalGokulHelper.normalizeCategoryCode("શ્લોક & ભજન")
        )
        assertEquals(
            com.example.domain.BalGokulHelper.CAT_STUDY,
            com.example.domain.BalGokulHelper.normalizeCategoryCode("અભ્યાસ સિદ્ધિ")
        )
        assertEquals(
            com.example.domain.BalGokulHelper.CAT_SPORTS,
            com.example.domain.BalGokulHelper.normalizeCategoryCode("Sports")
        )
        assertEquals(
            com.example.domain.BalGokulHelper.CAT_OTHER,
            com.example.domain.BalGokulHelper.normalizeCategoryCode("અન્ય કલા")
        )
        assertTrue(
            com.example.domain.BalGokulHelper.matchesCategory(
                "Academic Excellence",
                com.example.domain.BalGokulHelper.CAT_STUDY
            )
        )
        assertTrue(com.example.domain.BalGokulHelper.matchesCategory("Anything", null))

        // 2. Strict one-blessing-per-user rule (blessedBy + local fallback guard)
        val initialPost = com.example.data.CommunityRecord(
            id = "bg_post_1",
            moduleType = "BAL_GOKUL",
            category = com.example.domain.BalGokulHelper.CAT_ART,
            title = "કાવ્યાનું મોર ચિત્ર",
            gujaratiTitle = "કાવ્યાનું મોર ચિત્ર",
            subtitle = "કાવ્યા ચૌધરી (૯ વર્ષ)",
            location = "ધોરણ ૪ • રાણેસરી",
            amountOrSeats = "4",
            blessedBy = listOf("elder_1", "elder_2", "elder_3", "elder_4"),
            upiId = "દાદાજી|બા"
        )
        assertFalse(
            com.example.domain.BalGokulHelper.hasUserBlessed(
                record = initialPost,
                currentUserId = "user_navin",
                localBlessedIds = emptySet()
            )
        )

        val firstBless = com.example.domain.BalGokulHelper.applySingleBlessing(
            record = initialPost,
            currentUserId = "user_navin",
            currentUserName = "નવીનભાઈ ચૌધરી",
            wishMessage = "ખૂબ આગળ વધો બેટા! 🙏",
            localBlessedIds = emptySet()
        )
        assertFalse(firstBless.alreadyBlessed)
        assertEquals("5", firstBless.updatedRecord.amountOrSeats)
        assertTrue("user_navin" in firstBless.updatedRecord.blessedBy)
        assertTrue("bg_post_1" in firstBless.updatedLocalBlessedIds)
        assertTrue(firstBless.updatedRecord.upiId.startsWith("નવીનભાઈ ચૌધરી"))
        assertEquals("ખૂબ આગળ વધો બેટા! 🙏", firstBless.updatedRecord.publicContact)

        // Second attempt by the same user MUST be blocked without incrementing count
        val secondBless = com.example.domain.BalGokulHelper.applySingleBlessing(
            record = firstBless.updatedRecord,
            currentUserId = "user_navin",
            currentUserName = "નવીનભાઈ ચૌધરી",
            localBlessedIds = firstBless.updatedLocalBlessedIds
        )
        assertTrue(secondBless.alreadyBlessed)
        assertEquals("5", secondBless.updatedRecord.amountOrSeats)
        assertEquals(5, com.example.domain.BalGokulHelper.effectiveBlessingCount(secondBless.updatedRecord))

        // Local guard also blocks repeat blessing even if remote blessedBy was stale
        assertTrue(
            com.example.domain.BalGokulHelper.hasUserBlessed(
                record = initialPost,
                currentUserId = "user_navin",
                localBlessedIds = setOf("bg_post_1")
            )
        )

        // 3. Blessers summary line formatting with Gujarati digits
        val summaryGu = com.example.domain.BalGokulHelper.buildBlessersSummaryLine(
            record = firstBless.updatedRecord,
            isGu = true
        )
        assertEquals("નવીનભાઈ ચૌધરી અને અન્ય ૪ વડીલોએ આશીર્વાદ આપ્યા છે", summaryGu)

        // 4. Star Kid selection chooses highest blessing count
        val lowerPost = initialPost.copy(id = "bg_post_2", amountOrSeats = "2", blessedBy = listOf("a", "b"))
        val star = com.example.domain.BalGokulHelper.selectStarKid(listOf(lowerPost, firstBless.updatedRecord))
        assertEquals("bg_post_1", star?.id)

        // 5. Share text uses official "બાળ ગોપાલ" title and child metadata
        val shareText = com.example.domain.BalGokulHelper.buildShareTalentText(firstBless.updatedRecord, isGu = true)
        assertTrue(shareText.contains("બાળ ગોપાલ"))
        assertFalse(shareText.contains("બાળ ગોકુળ"))
        assertTrue(shareText.contains("કાવ્યાનું મોર ચિત્ર"))
        assertTrue(shareText.contains("ધોરણ ૪ • રાણેસરી"))
        assertTrue(shareText.contains("૫"))
    }

    @Test
    fun smartNotebookHelper_filteringCitationsAndAllNineStudioParsers() {
        val src1 = com.example.data.NotebookSource(
            id = "s1",
            title = "ગુજરાત વનરક્ષક માર્ગદર્શિકા",
            type = com.example.data.NotebookSourceType.PDF,
            contentText = "ગીર રાષ્ટ્રીય ઉદ્યાન એશિયાઈ સિંહોનું અંતિમ નિવાસસ્થાન છે.",
            selected = true
        )
        val src2 = com.example.data.NotebookSource(
            id = "s2",
            title = "પર્યાવરણ કાયદા",
            type = com.example.data.NotebookSourceType.WEB_LINK,
            contentText = "વન્યજીવ સંરક્ષણ અધિનિયમ ૧૯૭૨ મહત્વપૂર્ણ છે.",
            selected = false
        )
        val nb1 = com.example.data.SmartNotebook(
            id = "nb1",
            title = "ફોરેસ્ટ ગાર્ડ નોટ્સ",
            sources = listOf(src1, src2),
            isShared = false,
            isDownloaded = true,
            updatedAtMillis = 2000L
        )
        val nb2 = com.example.data.SmartNotebook(
            id = "nb2",
            title = "પરિવાર બેઠક મિનિટ્સ",
            sources = listOf(src1),
            isShared = true,
            isDownloaded = false,
            updatedAtMillis = 1000L
        )

        // 1. Filtering tabs (All, My Notebooks, Shared, Downloaded) + Search
        assertEquals(2, com.example.domain.SmartNotebookHelper.filterNotebooks(listOf(nb1, nb2), com.example.data.NotebookFilterTab.ALL, "").size)
        assertEquals(listOf("nb1"), com.example.domain.SmartNotebookHelper.filterNotebooks(listOf(nb1, nb2), com.example.data.NotebookFilterTab.MY_NOTEBOOKS, "").map { it.id })
        assertEquals(listOf("nb2"), com.example.domain.SmartNotebookHelper.filterNotebooks(listOf(nb1, nb2), com.example.data.NotebookFilterTab.SHARED, "").map { it.id })
        assertEquals(listOf("nb1"), com.example.domain.SmartNotebookHelper.filterNotebooks(listOf(nb1, nb2), com.example.data.NotebookFilterTab.DOWNLOADED, "").map { it.id })
        assertEquals(listOf("nb1"), com.example.domain.SmartNotebookHelper.filterNotebooks(listOf(nb1, nb2), com.example.data.NotebookFilterTab.ALL, "ફોરેસ્ટ").map { it.id })

        // 2. Grounded context includes only selected sources & inline citation extraction works
        val ctx = com.example.domain.SmartNotebookHelper.buildGroundedSourceContext(listOf(src1, src2))
        assertTrue(ctx.contains("ગુજરાત વનરક્ષક માર્ગદર્શિકા"))
        assertFalse(ctx.contains("પર્યાવરણ કાયદા"))

        val citations = com.example.domain.SmartNotebookHelper.extractCitedSourceTitles(
            "ગીર એશિયાઈ સિંહો માટે પ્રખ્યાત છે [સ્ત્રોત 1].",
            listOf(src1, src2)
        )
        assertEquals(listOf("ગુજરાત વનરક્ષક માર્ગદર્શિકા"), citations)

        // 2b. Grounded context strictly caps combined source output to 25,000 chars
        val hugeSources = (1..5).map { idx ->
            com.example.data.NotebookSource(
                id = "huge_$idx",
                title = "મોટો દસ્તાવેજ $idx",
                type = com.example.data.NotebookSourceType.PDF,
                contentText = "અ".repeat(12_000),
                selected = true
            )
        }
        val cappedCtx = com.example.domain.SmartNotebookHelper.buildGroundedSourceContext(hugeSources)
        assertTrue(cappedCtx.length <= 25_000)

        // 3. YouTube detection & safe regex JSON extraction (objects + arrays inside prose/fences)
        assertTrue(com.example.domain.SmartNotebookHelper.isYouTubeUrl("https://youtu.be/abc123"))
        assertFalse(com.example.domain.SmartNotebookHelper.isYouTubeUrl("https://gujarat.gov.in/forest"))
        assertEquals("""{"a":1}""", com.example.domain.SmartNotebookHelper.stripJsonCodeFence("Here is the JSON:\n```json\n{\"a\":1}\n```\nHope this helps!"))
        assertEquals("""{"title":"abc","cards":[{"q":"1"}]}""", com.example.domain.SmartNotebookHelper.extractJsonSafely("આ રહ્યું [સ્ત્રોત 1] પરથી:\n{\"title\":\"abc\",\"cards\":[{\"q\":\"1\"}]}"))
        assertEquals("""[{"q":"1"}]""", com.example.domain.SmartNotebookHelper.extractJsonSafely("Output:\n```json\n[{\"q\":\"1\"}]\n```"))

        // 4. Share text includes notebook title and sources
        val share = com.example.domain.SmartNotebookHelper.buildNotebookShareText(nb1, isGu = true)
        assertTrue(share.contains("ફોરેસ્ટ ગાર્ડ નોટ્સ"))
        assertTrue(share.contains("ગુજરાત વનરક્ષક માર્ગદર્શિકા"))
    }

    @Test
    fun geminiDirectClient_callGeminiWithFallbackCascadesThreeModelsAndFailsFastOnAuth() {
        val client = com.example.ai.GeminiDirectClient()
        val attemptedModels = mutableListOf<String>()

        // 1. 404/unavailable cascades across gemini-3-flash-preview -> gemini-2.5-flash -> gemini-2.0-flash
        val resCascade = kotlinx.coroutines.runBlocking {
            client.callGeminiWithFallback { model ->
                attemptedModels.add(model)
                when (model) {
                    "gemini-3-flash-preview" ->
                        throw com.example.ai.GeminiApiException(404, "NOT_FOUND", "Model not found")
                    "gemini-2.5-flash" ->
                        throw com.example.ai.GeminiApiException(503, "UNAVAILABLE", "Temporarily overloaded")
                    else -> "ok-from-$model"
                }
            }
        }
        assertEquals("ok-from-gemini-2.0-flash", resCascade)
        assertEquals(
            listOf("gemini-3-flash-preview", "gemini-2.5-flash", "gemini-2.0-flash"),
            attemptedModels
        )

        // 2. When all 3 cascade models fail, exception preserves full per-model diagnostic chain
        var combinedDiagnostic = ""
        try {
            kotlinx.coroutines.runBlocking {
                client.callGeminiWithFallback { model ->
                    throw com.example.ai.GeminiApiException(404, "NOT_FOUND", "No access for $model")
                }
            }
        } catch (e: com.example.ai.GeminiApiException) {
            combinedDiagnostic = e.message
        }
        assertTrue(combinedDiagnostic.contains("gemini-3-flash-preview(HTTP 404)"))
        assertTrue(combinedDiagnostic.contains("gemini-2.5-flash(HTTP 404)"))
        assertTrue(combinedDiagnostic.contains("gemini-2.0-flash(HTTP 404)"))

        // 3. 401 unauthorized fails fast without unnecessary fallback retries
        com.example.ai.GeminiDirectClient.setVerifiedActiveModel("")
        val authAttempts = mutableListOf<String>()
        var authThrown = false
        try {
            kotlinx.coroutines.runBlocking {
                client.callGeminiWithFallback { model ->
                    authAttempts.add(model)
                    throw com.example.ai.GeminiApiException(401, "UNAUTHENTICATED", "Invalid API key")
                }
            }
        } catch (_: com.example.ai.GeminiApiException) {
            authThrown = true
        }
        assertTrue(authThrown)
        assertEquals(listOf("gemini-3-flash-preview"), authAttempts)

        // 4. When all hardcoded models return 404, callGeminiWithFallback auto-discovers verified flash model
        com.example.ai.GeminiDirectClient.setVerifiedActiveModel("")
        val discoveryAttempts = mutableListOf<String>()
        val discoveredResult = kotlinx.coroutines.runBlocking {
            client.callGeminiWithFallback(
                apiKey = "test-key",
                modelDiscoveryOverride = { _, tried ->
                    listOf("gemini-2.5-flash-002").filterNot { it in tried }
                }
            ) { model ->
                discoveryAttempts.add(model)
                if (model != "gemini-2.5-flash-002") {
                    throw com.example.ai.GeminiApiException(404, "NOT_FOUND", "Model $model not available")
                }
                "auto-discovered-ok"
            }
        }
        com.example.ai.GeminiDirectClient.setVerifiedActiveModel("")
        assertEquals("auto-discovered-ok", discoveredResult)
        assertEquals(
            listOf("gemini-3-flash-preview", "gemini-2.5-flash", "gemini-2.0-flash", "gemini-2.5-flash-002"),
            discoveryAttempts
        )
    }

    @Test
    fun geminiDirectClient_verifiedModelFirstAuthClassificationAndRegexJsonWork() {
        // Reset any previous verified model after test
        val client = com.example.ai.GeminiDirectClient()
        try {
            com.example.ai.GeminiDirectClient.setVerifiedActiveModel("gemini-2.5-flash")
            val attempted = mutableListOf<String>()
            val out = kotlinx.coroutines.runBlocking {
                client.callGeminiWithFallback { model ->
                    attempted.add(model)
                    "verified-first-$model"
                }
            }
            assertEquals("verified-first-gemini-2.5-flash", out)
            assertEquals(listOf("gemini-2.5-flash"), attempted)
        } finally {
            com.example.ai.GeminiDirectClient.setVerifiedActiveModel("")
        }

        // Auth vs deprecation vs quota classification
        assertTrue(
            com.example.ai.GeminiDirectClient.isAuthFailure(
                com.example.ai.GeminiApiException(403, "PERMISSION_DENIED", "API key not valid. Please pass a valid API key.")
            )
        )
        assertFalse(
            com.example.ai.GeminiDirectClient.isAuthFailure(
                com.example.ai.GeminiApiException(429, "RESOURCE_EXHAUSTED", "Quota exceeded")
            )
        )
        assertTrue(
            com.example.ai.GeminiDirectClient.isModelUnsupportedOrDeprecated(
                com.example.ai.GeminiApiException(404, "NOT_FOUND", "This model models/gemini-2.5-flash-lite is no longer available to new users")
            )
        )

        // Safe regex JSON extraction handles prose + fences + arrays
        assertEquals(
            """{"slides":[{"title":"ગીર"}]}""",
            com.example.ai.GeminiDirectClient.extractJsonWithRegex(
                "Here is the slide deck:\n```json\n{\"slides\":[{\"title\":\"ગીર\"}]}\n```\nEnjoy!"
            )
        )
        assertEquals(
            """[{"q":"પ્રશ્ન ૧","a":"જવાબ ૧"}]""",
            com.example.ai.GeminiDirectClient.extractJsonWithRegex(
                "Output:\n[{\"q\":\"પ્રશ્ન ૧\",\"a\":\"જવાબ ૧\"}]"
            )
        )
    }

    @Test
    fun firestorePermissionErrorHandler_detectsMissingPermissionsAndFormatsGujarati() {
        val codeErr = IllegalStateException("[PERMISSION_DENIED] Missing or insufficient permissions.")
        val wrappedPerm = IllegalStateException("Write failed", IllegalStateException("Missing or insufficient permissions."))
        val restPerm = IllegalStateException("HTTP 403 Forbidden")
        val networkErr = IllegalStateException("UNAVAILABLE: client is offline")

        assertTrue(com.example.firebase.isPermissionDeniedError(codeErr))
        assertTrue(com.example.firebase.isPermissionDeniedError(wrappedPerm))
        assertTrue(com.example.firebase.isPermissionDeniedError(restPerm))
        assertFalse(com.example.firebase.isPermissionDeniedError(networkErr))

        val guMsg = com.example.firebase.friendlyFirestorePermissionMessage(isGujarati = true)
        assertTrue(guMsg.contains("પરવાનગી નથી"))
        val pendingGu = com.example.firebase.friendlyFirestorePermissionMessage(
            isGujarati = true,
            isPendingApproval = true
        )
        assertTrue(pendingGu.contains("એડમિન મંજૂરી"))

        val withPath = com.example.firebase.friendlyFirestorePermissionMessage(
            isGujarati = true,
            debugPath = "families/bagla_parivar_global/bulletins/<auto-doc-id>"
        )
        assertTrue(withPath.contains("[Firestore Path: families/bagla_parivar_global/bulletins/<auto-doc-id>]"))
    }

    @Test
    fun languageSwitcher_translationsSevaRolesAndAiPromptFollowActiveLanguage() {
        // 1. AppLanguage code parsing and toggle defaults
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromCode("gu"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.GUJARATI.toggled())
        assertEquals(AppLanguage.GUJARATI, AppLanguage.ENGLISH.toggled())

        // 2. Centralized translations dictionary & t(language, gu, en) helper
        assertEquals("હોમ", com.example.ui.i18n.AppTranslations.get(com.example.ui.i18n.AppStringKey.NAV_HOME, AppLanguage.GUJARATI))
        assertEquals("Home", com.example.ui.i18n.AppTranslations.get(com.example.ui.i18n.AppStringKey.NAV_HOME, AppLanguage.ENGLISH))
        assertEquals("સ્માર્ટ નોટબુક", com.example.ui.i18n.AppTranslations.get(com.example.ui.i18n.AppStringKey.SERVICE_SMART_NOTEBOOK, AppLanguage.GUJARATI))
        assertEquals("Smart Notebook", com.example.ui.i18n.AppTranslations.get(com.example.ui.i18n.AppStringKey.SERVICE_SMART_NOTEBOOK, AppLanguage.ENGLISH))
        assertEquals("સેવ કરો", com.example.ui.i18n.AppTranslations.get(com.example.ui.i18n.AppStringKey.ACTION_SAVE, AppLanguage.GUJARATI))
        assertEquals("Save", com.example.ui.i18n.AppTranslations.get(com.example.ui.i18n.AppStringKey.ACTION_SAVE, AppLanguage.ENGLISH))
        assertEquals("જય શ્રી કૃષ્ણ", com.example.ui.i18n.t(AppLanguage.GUJARATI, "જય શ્રી કૃષ્ણ", "Jay Shree Krishna"))
        assertEquals("Jay Shree Krishna", com.example.ui.i18n.t(AppLanguage.ENGLISH, "જય શ્રી કૃષ્ણ", "Jay Shree Krishna"))

        // 3. Default event seva roles switch cleanly between Gujarati and English
        val guRoles = com.example.ui.components.defaultSevaRoles(AppLanguage.GUJARATI)
        val enRoles = com.example.ui.components.defaultSevaRoles(AppLanguage.ENGLISH)
        assertEquals(guRoles.size, enRoles.size)
        assertTrue(guRoles.contains("ભોજન વ્યવસ્થા"))
        assertTrue(enRoles.contains("Food & Dining"))

        // 4. Navin AI system prompt enforces active app language
        val guPrompt = com.example.viewmodel.SarthiAiViewModel.buildSystemPrompt(AppLanguage.GUJARATI)
        val enPrompt = com.example.viewmodel.SarthiAiViewModel.buildSystemPrompt(AppLanguage.ENGLISH)
        assertTrue(guPrompt.contains("always reply in clear Gujarati"))
        assertTrue(enPrompt.contains("always reply in clear English"))
    }

    @Test
    fun familyTreeSenioritySorting_birthDatesMarriedDaughtersAndRelativeSiblingOrderLeftToRight() {
        // 1. Birth date sorting across mixed formats & married sister whose husband sits on `primary`
        val father = FamilyMember(id = "p_f", fullName = "Kanabhai", gujaratiName = "કાનાભાઈ", generation = 1, gender = "MALE", spouseId = "p_m")
        val mother = FamilyMember(id = "p_m", fullName = "Gangaben", gujaratiName = "ગંગાબેન", generation = 1, gender = "FEMALE", spouseId = "p_f")

        // Married eldest daughter born 1978, married to younger-looking husband born 1988
        // Seniority MUST sort by daughter's DOB (1978), NOT husband's DOB (1988)!
        val elderSister = FamilyMember(
            id = "c_es", fullName = "Jaya", gujaratiName = "જયાબેન",
            generation = 2, gender = "FEMALE", fatherId = "p_f", motherId = "p_m",
            spouseId = "h_es", birthDate = "15/06/1978"
        )
        val elderSisterHusband = FamilyMember(
            id = "h_es", fullName = "Ramesh", gujaratiName = "રમેશભાઈ",
            generation = 2, gender = "MALE", spouseId = "c_es", birthDate = "1988-01-01"
        )
        val elderBrother = FamilyMember(
            id = "c_eb", fullName = "Mohan", gujaratiName = "મોહનભાઈ",
            generation = 2, gender = "MALE", fatherId = "p_f", motherId = "p_m", birthDate = "1981-03-10"
        )
        val middleSelf = FamilyMember(
            id = "c_self", fullName = "Navin", gujaratiName = "નવીનભાઈ",
            generation = 2, gender = "MALE", fatherId = "p_f", motherId = "p_m", birthDate = "૧૯૮૫"
        )
        val youngerBrother = FamilyMember(
            id = "c_yb", fullName = "Raju", gujaratiName = "રાજુભાઈ",
            generation = 2, gender = "MALE", fatherId = "p_f", motherId = "p_m", birthDate = "1990-12-01"
        )

        // Feed in intentionally scrambled order
        val scrambled = listOf(youngerBrother, mother, middleSelf, elderSisterHusband, father, elderBrother, elderSister)
        val graph = com.example.domain.FamilyTreeGraphBuilder.build(scrambled)

        val root = graph.roots.single()
        val orderedChildIds = root.children.map { unit ->
            if (unit.spouse?.id == "c_es") "c_es" else unit.primary.id
        }
        assertEquals(listOf("c_es", "c_eb", "c_self", "c_yb"), orderedChildIds)

        // Classic top-down layout xDp strictly increases Left -> Right by seniority
        val layout = com.example.domain.VamshvrukshTreeLayoutEngine.computeTopDownLayout(graph.roots)
        val xByMemberId = layout.memberCards.associate { it.member.id to it.xDp }
        assertTrue(xByMemberId.getValue("c_es") < xByMemberId.getValue("c_eb"))
        assertTrue(xByMemberId.getValue("c_eb") < xByMemberId.getValue("c_self"))
        assertTrue(xByMemberId.getValue("c_self") < xByMemberId.getValue("c_yb"))

        // Vertical generationGroups ("ઊભું") preserve exact same seniority order
        val gen2Ids = graph.generationGroups.first { it.first == 2 }.second.map {
            if (it.spouse?.id == "c_es") "c_es" else it.primary.id
        }
        assertEquals(listOf("c_es", "c_eb", "c_self", "c_yb"), gen2Ids)

        // 2. Relative sibling declarations WITHOUT birth dates -> must still order Eldest -> Youngest
        val noDobFather = FamilyMember(id = "pf2", fullName = "Devabhai", generation = 1, gender = "MALE")
        val nbSelf = FamilyMember(
            id = "s_mid", fullName = "Kiran", gujaratiName = "કિરણ",
            generation = 2, gender = "MALE", fatherId = "pf2",
            siblings = listOf(
                com.example.data.SiblingEntry(relation = com.example.data.SiblingEntry.RELATION_ELDER_BROTHER, mode = "tree", memberId = "s_eb1", name = "A", orderIndex = 0),
                com.example.data.SiblingEntry(relation = com.example.data.SiblingEntry.RELATION_ELDER_SISTER, mode = "tree", memberId = "s_es1", name = "B", orderIndex = 1),
                com.example.data.SiblingEntry(relation = com.example.data.SiblingEntry.RELATION_YOUNGER_BROTHER, mode = "tree", memberId = "s_yb1", name = "C", orderIndex = 2),
                com.example.data.SiblingEntry(relation = com.example.data.SiblingEntry.RELATION_YOUNGER_SISTER, mode = "tree", memberId = "s_ys1", name = "D", orderIndex = 3)
            )
        )
        val nbEb1 = FamilyMember(id = "s_eb1", fullName = "Zaver", gujaratiName = "ઝવેર", generation = 2, gender = "MALE", fatherId = "pf2")
        val nbEs1 = FamilyMember(id = "s_es1", fullName = "Alpa", gujaratiName = "અલ્પા", generation = 2, gender = "FEMALE", fatherId = "pf2")
        val nbYb1 = FamilyMember(id = "s_yb1", fullName = "Bhavesh", gujaratiName = "ભાવેશ", generation = 2, gender = "MALE", fatherId = "pf2")
        val nbYs1 = FamilyMember(id = "s_ys1", fullName = "Darshna", gujaratiName = "દર્શના", generation = 2, gender = "FEMALE", fatherId = "pf2")

        val noDobScrambled = listOf(nbYs1, nbYb1, nbSelf, nbEs1, noDobFather, nbEb1)
        val noDobGraph = com.example.domain.FamilyTreeGraphBuilder.build(noDobScrambled)
        val noDobChildrenIds = noDobGraph.roots.single().children.map { it.primary.id }
        assertEquals(listOf("s_eb1", "s_es1", "s_mid", "s_yb1", "s_ys1"), noDobChildrenIds)

        // FamilyLineageEngine & sortMembersBySeniority match exact order
        val lineageChildren = FamilyLineageEngine.getChildren(noDobFather, noDobScrambled).map { it.id }
        assertEquals(listOf("s_eb1", "s_es1", "s_mid", "s_yb1", "s_ys1"), lineageChildren)
    }

    @Test
    fun memberRelationshipNotes_resolvesDynamicSiblingsAndLegacyMigration() {
        val legacyMember = FamilyMember(
            id = "m_leg",
            contributions = com.example.domain.MemberRelationshipNotes.encode(
                "Notes",
                com.example.domain.ExtendedRelationshipsMeta(
                    elderBrotherId = "eb_1",
                    youngerSisterName = "Komalben"
                )
            )
        )
        val migrated = com.example.domain.MemberRelationshipNotes.resolveSiblings(legacyMember)
        assertEquals(2, migrated.size)
        assertEquals(com.example.data.SiblingEntry.RELATION_ELDER_BROTHER, migrated[0].relation)
        assertEquals("tree", migrated[0].mode)
        assertEquals("eb_1", migrated[0].memberId)
        assertEquals(com.example.data.SiblingEntry.RELATION_YOUNGER_SISTER, migrated[1].relation)
        assertEquals("manual", migrated[1].mode)
        assertEquals("Komalben", migrated[1].name)

        // Explicit dynamic list takes precedence & supports multiple brothers/sisters
        val multiSibMember = legacyMember.copy(
            siblings = listOf(
                com.example.data.SiblingEntry(relation = "elder_brother", mode = "manual", name = "First Elder", orderIndex = 0),
                com.example.data.SiblingEntry(relation = "elder_brother", mode = "manual", name = "Second Elder", orderIndex = 1),
                com.example.data.SiblingEntry(relation = "elder_brother", mode = "tree", memberId = "eb_3", name = "Third Elder", orderIndex = 2)
            )
        )
        val resolvedMulti = com.example.domain.MemberRelationshipNotes.resolveSiblings(multiSibMember)
        assertEquals(3, resolvedMulti.size)
        assertEquals("Second Elder", resolvedMulti[1].name)
        assertEquals("eb_3", resolvedMulti[2].memberId)
    }
}

