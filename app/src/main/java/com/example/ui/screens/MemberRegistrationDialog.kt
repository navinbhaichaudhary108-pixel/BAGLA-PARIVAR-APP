package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material3.Checkbox
import com.example.data.AppLanguage
import com.example.data.BLOOD_GROUPS
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.MARITAL_STATUSES
import com.example.data.MEMBER_GENDERS
import com.example.domain.BaglaIdSystem
import com.example.domain.ExtendedRelationshipsMeta
import com.example.domain.FamilyLineageEngine
import com.example.domain.GujaratiTransliterator
import com.example.domain.IndianPinCodeLookup
import com.example.domain.MemberRelationshipNotes
import com.example.domain.PinCodeLookupResult
import com.example.ui.components.CurrentLocationMapField
import com.example.ui.components.DualRelationshipField
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.MapPinIcon
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCardWhite
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.MutedSlateInk
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

/**
 * Full Family Member Registration & Edit Form.
 * Features real-time Gujarati->English name transliteration, dual-mode family relationship links
 * (Father, Mother, Spouse, Elder/Younger Brother & Sister), manual PIN Code without auto-fill,
 * merged Village/City + GPS/Map Current Location, and live Mobile->WhatsApp mirroring.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberRegistrationDialog(
    initial: FamilyMember?,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (FamilyMember) -> Unit,
    familyProfiles: List<FamilyProfile> = emptyList()
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val submissionRequestId = remember(initial?.id) { "mem_${java.util.UUID.randomUUID()}" }
    var isSubmitting by remember(initial?.id) { mutableStateOf(false) }

    val parsedInitialRel = remember(initial?.contributions) {
        MemberRelationshipNotes.parse(initial?.contributions.orEmpty())
    }
    val initialPlainContributions = parsedInitialRel.first
    val initialExtRel = parsedInitialRel.second

    // SECTION 1: Personal Info (Gujarati Full Name + Auto-Transliterated English Name)
    var gujaratiFullName by remember {
        mutableStateOf(
            initial?.gujaratiName?.ifBlank { initial.fullName }.orEmpty()
        )
    }
    val initialEnglish = remember(initial) {
        val rawFull = initial?.fullName.orEmpty().trim()
        val rawGu = initial?.gujaratiName.orEmpty().trim()
        when {
            rawFull.isNotBlank() && rawFull != rawGu -> rawFull
            rawGu.isNotBlank() -> GujaratiTransliterator.transliterateToEnglish(rawGu)
            else -> ""
        }
    }
    var englishFullName by remember { mutableStateOf(initialEnglish) }
    var englishManuallyEdited by remember {
        mutableStateOf(
            initial != null &&
                initial.fullName.isNotBlank() &&
                initial.fullName != initial.gujaratiName &&
                initial.fullName != GujaratiTransliterator.transliterateToEnglish(initial.gujaratiName)
        )
    }

    var gender by remember { mutableStateOf(initial?.gender ?: "MALE") }
    var birthDate by remember { mutableStateOf(initial?.birthDate.orEmpty()) }
    var deathDate by remember { mutableStateOf(initial?.deathDate.orEmpty()) }
    var bloodGroup by remember { mutableStateOf(initial?.bloodGroup ?: "UNKNOWN") }
    var maritalStatus by remember { mutableStateOf(initial?.maritalStatus ?: "SINGLE") }
    var anniversaryDate by remember { mutableStateOf(initial?.anniversaryDate.orEmpty()) }
    var education by remember { mutableStateOf(initial?.education.orEmpty()) }
    var profession by remember { mutableStateOf(initial?.profession.orEmpty()) }
    var businessName by remember { mutableStateOf(initial?.businessName.orEmpty()) }

    // SECTION 2: Family Relationships (Select from Tree + Manual Name Entry)
    var fatherId by remember { mutableStateOf(initial?.fatherId.orEmpty()) }
    var fatherManualName by remember { mutableStateOf(initial?.fatherName.orEmpty()) }
    var motherId by remember { mutableStateOf(initial?.motherId.orEmpty()) }
    var motherManualName by remember { mutableStateOf(initial?.motherName.orEmpty()) }
    var spouseId by remember { mutableStateOf(initial?.spouseId.orEmpty()) }
    var spouseManualName by remember { mutableStateOf(initialExtRel.spouseManualName) }

    var elderBrotherId by remember { mutableStateOf(initialExtRel.elderBrotherId) }
    var elderBrotherName by remember { mutableStateOf(initialExtRel.elderBrotherName) }
    var youngerBrotherId by remember { mutableStateOf(initialExtRel.youngerBrotherId) }
    var youngerBrotherName by remember { mutableStateOf(initialExtRel.youngerBrotherName) }
    var elderSisterId by remember { mutableStateOf(initialExtRel.elderSisterId) }
    var elderSisterName by remember { mutableStateOf(initialExtRel.elderSisterName) }
    var youngerSisterId by remember { mutableStateOf(initialExtRel.youngerSisterId) }
    var youngerSisterName by remember { mutableStateOf(initialExtRel.youngerSisterName) }

    val hasAnyInitialSibling = remember(initial?.id) {
        initialExtRel.elderBrotherId.isNotBlank() ||
            initialExtRel.elderBrotherName.isNotBlank() ||
            initialExtRel.youngerBrotherId.isNotBlank() ||
            initialExtRel.youngerBrotherName.isNotBlank() ||
            initialExtRel.elderSisterId.isNotBlank() ||
            initialExtRel.elderSisterName.isNotBlank() ||
            initialExtRel.youngerSisterId.isNotBlank() ||
            initialExtRel.youngerSisterName.isNotBlank()
    }
    var showSiblingsSection by remember(initial?.id) { mutableStateOf(hasAnyInitialSibling) }

    // SECTION 3: Address & Location (Editable free-text fields + optional 6-digit PIN & GPS auto-fill)
    var pinCode by remember { mutableStateOf(initial?.pinCode.orEmpty()) }
    var lastAutoFilledPin by remember(initial?.id) { mutableStateOf(initial?.pinCode.orEmpty()) }
    var villageOrCity by remember {
        mutableStateOf(
            listOf(initial?.village.orEmpty().trim(), initial?.city.orEmpty().trim())
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
                .joinToString(", ")
        )
    }
    var currentLocation by remember { mutableStateOf(initial?.currentLocation.orEmpty()) }
    var taluka by remember { mutableStateOf(initial?.taluka.orEmpty()) }
    var district by remember { mutableStateOf(initial?.district.orEmpty()) }
    var state by remember { mutableStateOf(initial?.state?.ifBlank { "Gujarat" } ?: "Gujarat") }
    var country by remember { mutableStateOf(initial?.country?.ifBlank { "India" } ?: "India") }

    // Auto-populate editable Taluka, District & State when user enters a valid 6-digit Indian PIN Code
    LaunchedEffect(pinCode) {
        if (IndianPinCodeLookup.isValidPinCode(pinCode) && pinCode != lastAutoFilledPin) {
            lastAutoFilledPin = pinCode
            when (val res = IndianPinCodeLookup.lookup(pinCode)) {
                is PinCodeLookupResult.Success -> {
                    if (res.taluka.isNotBlank()) taluka = res.taluka
                    if (res.district.isNotBlank()) district = res.district
                    if (res.state.isNotBlank()) state = res.state
                    if (res.country.isNotBlank()) country = res.country
                }
                else -> Unit
            }
        }
    }

    // SECTION 4: Contact Details (Auto-Sync Mobile -> WhatsApp with Manual Override)
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var whatsappNumber by remember { mutableStateOf(initial?.whatsappNumber.orEmpty()) }
    var whatsappManuallyEdited by remember {
        mutableStateOf(
            initial != null &&
                initial.whatsappNumber.isNotBlank() &&
                initial.whatsappNumber.trim() != initial.phone.trim()
        )
    }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }

    // SECTION 5: Social Media (Only Instagram & Other)
    var instagramId by remember { mutableStateOf(initial?.instagramId.orEmpty()) }
    var otherSocialLinks by remember { mutableStateOf(initial?.otherSocialLinks.orEmpty()) }
    var profilePhotoUri by remember { mutableStateOf(initial?.profilePhotoUri.orEmpty()) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var duplicateMatches by remember { mutableStateOf<List<FamilyMember>>(emptyList()) }
    var pendingSaveCandidate by remember { mutableStateOf<FamilyMember?>(null) }
    var selectedFamilyCode by remember { mutableStateOf(initial?.familyCode.orEmpty()) }
    var manualInitialsInput by remember { mutableStateOf("") }
    var manualInitialsEdited by remember { mutableStateOf(false) }
    var adminInitialsConfirmed by remember { mutableStateOf(false) }

    val isExistingAssignedMemberId = remember(initial?.memberCode) {
        BaglaIdSystem.isValidMemberId(initial?.memberCode)
    }

    val initialsResolution = remember(
        englishFullName, gujaratiFullName, fatherId, fatherManualName, allMembers
    ) {
        val linkedFather = fatherId.takeIf { it.isNotBlank() }?.let { fid ->
            allMembers.firstOrNull { it.id == fid }
        }
        val fatherEng = linkedFather?.fullName?.takeIf { it.isNotBlank() }
            ?: fatherManualName.takeIf { it.any { c -> c in 'A'..'Z' || c in 'a'..'z' } }
        val fatherGu = linkedFather?.gujaratiName?.takeIf { it.isNotBlank() }
            ?: fatherManualName.takeIf { it.isNotBlank() }
        BaglaIdSystem.resolveMemberAndFatherInitials(
            memberEnglishName = englishFullName,
            memberGujaratiName = gujaratiFullName,
            fatherEnglishName = fatherEng,
            fatherGujaratiName = fatherGu
        )
    }
    val effectiveInitials = remember(manualInitialsInput, manualInitialsEdited, initialsResolution) {
        val custom = manualInitialsInput.trim().uppercase()
        if (manualInitialsEdited && BaglaIdSystem.INITIALS_REGEX.matches(custom)) custom
        else initialsResolution.suggestedInitials
    }

    val otherMembers = remember(allMembers, initial?.id) {
        allMembers.filter { it.id != initial?.id }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            profilePhotoUri = uri.toString()
        }
    }

    // Live auto-calculated Branch & Generation preview
    val draftPreview = remember(initial?.id, fatherId, motherId, spouseId, gujaratiFullName, englishFullName, allMembers) {
        val cleanedGu = gujaratiFullName.trim()
        val cleanedEn = englishFullName.trim().ifBlank { cleanedGu }
        val candidate = FamilyMember(
            id = initial?.id.orEmpty(),
            fullName = cleanedEn,
            gujaratiName = cleanedGu,
            fatherId = fatherId,
            motherId = motherId,
            spouseId = spouseId
        )
        FamilyLineageEngine.previewForCandidate(candidate, allMembers)
    }

    fun buildCandidate(): FamilyMember {
        val cleanedGu = gujaratiFullName.trim()
        val cleanedEn = englishFullName.trim().ifBlank {
            GujaratiTransliterator.transliterateToEnglish(cleanedGu).ifBlank { cleanedGu }
        }
        val resolvedFatherName = if (fatherId.isNotBlank()) {
            otherMembers.firstOrNull { it.id == fatherId }?.displayName(language) ?: fatherManualName.trim()
        } else {
            fatherManualName.trim()
        }
        val resolvedMotherName = if (motherId.isNotBlank()) {
            otherMembers.firstOrNull { it.id == motherId }?.displayName(language) ?: motherManualName.trim()
        } else {
            motherManualName.trim()
        }

        val extMeta = ExtendedRelationshipsMeta(
            spouseManualName = if (spouseId.isBlank()) spouseManualName.trim() else "",
            elderBrotherId = elderBrotherId.trim(),
            elderBrotherName = if (elderBrotherId.isBlank()) elderBrotherName.trim() else "",
            youngerBrotherId = youngerBrotherId.trim(),
            youngerBrotherName = if (youngerBrotherId.isBlank()) youngerBrotherName.trim() else "",
            elderSisterId = elderSisterId.trim(),
            elderSisterName = if (elderSisterId.isBlank()) elderSisterName.trim() else "",
            youngerSisterId = youngerSisterId.trim(),
            youngerSisterName = if (youngerSisterId.isBlank()) youngerSisterName.trim() else ""
        )

        val cleanedVillageOrCity = villageOrCity.trim()

        return FamilyMember(
            id = initial?.id.orEmpty(),
            fullName = cleanedEn,
            gujaratiName = cleanedGu,
            nickname = initial?.nickname.orEmpty(),
            fatherName = resolvedFatherName,
            motherName = resolvedMotherName,
            branchName = draftPreview.second,
            generation = draftPreview.first,
            gender = gender,
            fatherId = fatherId,
            motherId = motherId,
            spouseId = spouseId,
            birthDate = birthDate.trim(),
            deathDate = deathDate.trim(),
            maritalStatus = maritalStatus,
            anniversaryDate = anniversaryDate.trim(),
            bloodGroup = bloodGroup,
            phone = phone.trim(),
            secondaryPhone = initial?.secondaryPhone.orEmpty(),
            whatsappNumber = whatsappNumber.trim(),
            email = email.trim(),
            village = cleanedVillageOrCity,
            city = "",
            taluka = taluka.trim(),
            district = district.trim(),
            state = state.trim(),
            country = country.trim(),
            pinCode = pinCode.trim(),
            currentLocation = currentLocation.trim(),
            address = initial?.address.orEmpty(),
            permanentAddress = initial?.permanentAddress.orEmpty(),
            currentAddress = initial?.currentAddress.orEmpty(),
            education = education.trim(),
            profession = profession.trim(),
            businessName = businessName.trim(),
            instagramId = instagramId.trim(),
            facebookUrl = initial?.facebookUrl.orEmpty(),
            youtubeUrl = initial?.youtubeUrl.orEmpty(),
            linkedinUrl = initial?.linkedinUrl.orEmpty(),
            twitterUrl = initial?.twitterUrl.orEmpty(),
            telegramUsername = initial?.telegramUsername.orEmpty(),
            otherSocialLinks = otherSocialLinks.trim(),
            profilePhotoUri = profilePhotoUri.trim(),
            galleryUris = initial?.galleryUris.orEmpty(),
            contributions = MemberRelationshipNotes.encode(initialPlainContributions, extMeta),
            healthNotes = initial?.healthNotes.orEmpty(),
            emergencyContact = initial?.emergencyContact.orEmpty(),
            memberRole = initial?.memberRole ?: "FAMILY_MEMBER",
            hideSensitiveDates = initial?.hideSensitiveDates ?: false,
            approvalStatus = initial?.approvalStatus ?: "APPROVED",
            memberCode = initial?.memberCode.orEmpty(),
            familyCode = selectedFamilyCode.trim()
        )
    }

    val isModalDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isModalDark) Color(0xFF151917) else HomeCreamBackground,
        title = {
            Column {
                Text(
                    text = if (initial?.id.isNullOrBlank()) {
                        if (isGu) "નવો પરિવાર સભ્ય નોંધણી" else "New Family Member Registration"
                    } else {
                        if (isGu) "સભ્ય પ્રોફાઇલ સુધારો" else "Edit Member Profile"
                    },
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isGu) "બધી વિગતો વૈકલ્પિક છે (માત્ર નામ જરૂરી)" else "Only name is required; all other fields are optional",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Profile Photo (DP) Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profilePhotoUri.isNotBlank()) {
                            AsyncImage(
                                model = profilePhotoUri,
                                contentDescription = "Member Profile Photo",
                                modifier = Modifier.size(64.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AddAPhoto,
                                contentDescription = "Add Photo",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("pick_member_dp_button")
                        ) {
                            Text(
                                if (profilePhotoUri.isBlank()) {
                                    if (isGu) "પ્રોફાઇલ ફોટો (DP) પસંદ કરો" else "Choose Profile Photo"
                                } else {
                                    if (isGu) "ફોટો બદલો" else "Change Photo"
                                }
                            )
                        }
                        if (profilePhotoUri.isNotBlank()) {
                            TextButton(onClick = { profilePhotoUri = "" }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isGu) "ફોટો દૂર કરો" else "Remove Photo")
                            }
                        }
                    }
                }

                // Auto-calculated Lineage Banner
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountTree,
                            contentDescription = "Auto Lineage",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isGu) "ઓટોમેટિક શાખા અને પેઢી ગણતરી" else "Automatic Branch & Generation",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isGu) {
                                    "શાખા: ${draftPreview.second} • પેઢી: ${draftPreview.first} (પિતા/માતા/જીવનસાથી સંબંધ પરથી આપમેળે નક્કી)"
                                } else {
                                    "Branch: ${draftPreview.second} • Gen: ${draftPreview.first} (Auto-calculated from relationships)"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Permanent Member ID & 3-Letter Code Verification Banner (BPM-YY-ABC-0001)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (!isExistingAssignedMemberId && initialsResolution.requiresAdminConfirmation) {
                            Color(0xFFFFF8E1)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        }
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isExistingAssignedMemberId) {
                            Text(
                                text = if (isGu) "🪪 કાયમી Member ID: ${initial?.memberCode}" else "🪪 Permanent Member ID: ${initial?.memberCode}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isGu) "આ ID કાયમી છે — નામ, પિતાનું નામ, અટક, ગામ, મૃત્યુ કે પરિવાર બદલાય તો પણ બદલાશે નહીં."
                                else "Permanent forever — unchanged on rename, father/surname edit, death, or family transfer.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val currentYear = BaglaIdSystem.currentYear()
                            val yy = String.format(java.util.Locale.US, "%02d", currentYear % 100)
                            Text(
                                text = if (isGu) "🪪 Member ID પૂર્વાવલોકન: BPM-$yy-$effectiveInitials-XXXX"
                                else "🪪 Member ID Preview: BPM-$yy-$effectiveInitials-XXXX",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isGu) "ક્રમ: ૧. સભ્યનું પ્રથમ નામ + ૨. પિતાનું પ્રથમ નામ + ૩. અટક (3 અંગ્રેજી અક્ષર)."
                                else "Order: 1. Member First Name + 2. Father First Name + 3. Surname (3 English letters).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (initialsResolution.requiresAdminConfirmation && gujaratiFullName.isNotBlank()) {
                                Text(
                                    text = if (isGu) "⚠️ ${initialsResolution.reasonGu}" else "⚠️ ${initialsResolution.reasonEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF9A3412)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = if (manualInitialsEdited) manualInitialsInput else initialsResolution.suggestedInitials,
                                        onValueChange = { raw ->
                                            val clean = raw.uppercase().filter { it in 'A'..'Z' }.take(3)
                                            manualInitialsInput = clean
                                            manualInitialsEdited = true
                                            validationError = null
                                        },
                                        label = { Text(if (isGu) "3 અક્ષર કોડ (ABC)" else "3-Letter Code (ABC)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("member_id_initials_confirm_input")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = adminInitialsConfirmed,
                                        onCheckedChange = {
                                            adminInitialsConfirmed = it
                                            validationError = null
                                        },
                                        modifier = Modifier.testTag("member_id_initials_confirm_checkbox")
                                    )
                                    Text(
                                        text = if (isGu) "હું કાયમી Member ID માટે 3 અક્ષરના કોડ ($effectiveInitials) ની ખાતરી કરું છું"
                                        else "I confirm 3-letter code ($effectiveInitials) for the permanent Member ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (familyProfiles.isNotEmpty()) {
                            val familyOptions = familyProfiles
                                .filter { BaglaIdSystem.isValidFamilyId(it.familyCode) }
                                .map { "${it.familyCode} • ${it.displayTitle(language)}" }
                            if (familyOptions.isNotEmpty()) {
                                QuickOptionDropdownField(
                                    label = if (isGu) "પરિવાર ID (Family ID — ટ્રાન્સફર માટે પણ ઉપયોગી)" else "Family ID (BF-XXXX)",
                                    value = selectedFamilyCode,
                                    options = familyOptions,
                                    onValueChange = { picked ->
                                        selectedFamilyCode = picked.substringBefore(" • ").trim()
                                    }
                                )
                            }
                        }
                    }
                }

                // SECTION 1: PERSONAL INFORMATION
                FormSectionHeader(if (isGu) "૧. વ્યક્તિગત માહિતી" else "1. Personal Information")
                OutlinedTextField(
                    value = gujaratiFullName,
                    onValueChange = { next ->
                        gujaratiFullName = next
                        validationError = null
                        if (!englishManuallyEdited) {
                            englishFullName = GujaratiTransliterator.transliterateToEnglish(next)
                        }
                    },
                    label = { Text(if (isGu) "પૂરું નામ (ગુજરાતીમાં) *" else "Full Name (in Gujarati) *") },
                    placeholder = { Text(if (isGu) "દા.ત. નવીનભાઈ કાનાભાઈ ચૌધરી" else "e.g. નવીનભાઈ કાનાભાઈ ચૌધરી") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_full_name_input")
                )
                OutlinedTextField(
                    value = englishFullName,
                    onValueChange = { next ->
                        englishFullName = next
                        englishManuallyEdited = true
                    },
                    label = { Text(if (isGu) "પૂરું નામ (English) / Name in English" else "Full Name (English)") },
                    placeholder = { Text("e.g. Navinbhai Kanabhai Chaudhary") },
                    supportingText = if (!englishManuallyEdited && gujaratiFullName.isNotBlank()) {
                        {
                            Text(
                                text = if (isGu) "ગુજરાતી પરથી આપમેળે અંગ્રેજી લખાય છે (તમે જાતે પણ સુધારી શકો છો)"
                                else "Auto-transliterated from Gujarati (tap to edit manually)"
                            )
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_english_name_input")
                )

                Text(if (isGu) "જાતિ (Gender)" else "Gender", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MEMBER_GENDERS.forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = {
                                Text(
                                    when (g) {
                                        "MALE" -> if (isGu) "પુરુષ" else "Male"
                                        "FEMALE" -> if (isGu) "સ્ત્રી" else "Female"
                                        else -> if (isGu) "અન્ય" else "Other"
                                    }
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text(if (isGu) "જન્મ તારીખ (YYYY-MM-DD)" else "Date of Birth (YYYY-MM-DD)") },
                    placeholder = { Text("1985-05-14") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deathDate,
                    onValueChange = { deathDate = it },
                    label = { Text(if (isGu) "મૃત્યુ તારીખ (ફક્ત સ્વર્ગસ્થ સભ્ય માટે)" else "Date of Death (Optional, if deceased)") },
                    placeholder = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_death_date_input")
                )

                Text(if (isGu) "બ્લડ ગ્રુપ" else "Blood Group", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BLOOD_GROUPS.forEach { bg ->
                        FilterChip(
                            selected = bloodGroup == bg,
                            onClick = { bloodGroup = bg },
                            label = { Text(bg) }
                        )
                    }
                }

                Text(if (isGu) "વૈવાહિક સ્થિતિ" else "Marital Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MARITAL_STATUSES.forEach { ms ->
                        FilterChip(
                            selected = maritalStatus == ms,
                            onClick = { maritalStatus = ms },
                            label = {
                                Text(
                                    when (ms) {
                                        "SINGLE" -> if (isGu) "અપરિણીત" else "Single"
                                        "MARRIED" -> if (isGu) "પરિણીત" else "Married"
                                        "WIDOWED" -> if (isGu) "વિધવા / વિધુર" else "Widowed"
                                        "DIVORCED" -> if (isGu) "છૂટાછેડા" else "Divorced"
                                        else -> if (isGu) "અન્ય" else "Other"
                                    }
                                )
                            }
                        )
                    }
                }

                if (maritalStatus == "MARRIED" || anniversaryDate.isNotBlank()) {
                    OutlinedTextField(
                        value = anniversaryDate,
                        onValueChange = { anniversaryDate = it },
                        label = { Text(if (isGu) "લગ્ન તારીખ (YYYY-MM-DD)" else "Marriage Date (YYYY-MM-DD)") },
                        placeholder = { Text("2010-02-18") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = education,
                    onValueChange = { education = it },
                    label = { Text(if (isGu) "શિક્ષણ (Education)" else "Education") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = profession,
                    onValueChange = { profession = it },
                    label = { Text(if (isGu) "વ્યવસાય / નોકરી (Occupation)" else "Occupation / Profession") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text(if (isGu) "બિઝનેસ / કંપનીની વિગત" else "Business / Company Details") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // SECTION 2: FAMILY RELATIONSHIPS (Compact 3 Primary + Collapsible Siblings)
                FormSectionHeader(if (isGu) "૨. પરિવારના સંબંધો (વંશવૃક્ષ લિંક)" else "2. Family Relationships (Tree Link)")

                DualRelationshipField(
                    label = if (isGu) "પિતા (Father)" else "Father",
                    selectedMemberId = fatherId,
                    manualName = fatherManualName,
                    members = otherMembers,
                    language = language,
                    testTagPrefix = "rel_father",
                    onSelectMember = { id, name ->
                        fatherId = id
                        fatherManualName = name
                    },
                    onManualNameChange = { fatherManualName = it }
                )

                DualRelationshipField(
                    label = if (isGu) "માતા (Mother)" else "Mother",
                    selectedMemberId = motherId,
                    manualName = motherManualName,
                    members = otherMembers,
                    language = language,
                    testTagPrefix = "rel_mother",
                    onSelectMember = { id, name ->
                        motherId = id
                        motherManualName = name
                    },
                    onManualNameChange = { motherManualName = it }
                )

                DualRelationshipField(
                    label = if (isGu) "જીવનસાથી (Spouse)" else "Spouse",
                    selectedMemberId = spouseId,
                    manualName = spouseManualName,
                    members = otherMembers,
                    language = language,
                    testTagPrefix = "rel_spouse",
                    onSelectMember = { id, name ->
                        spouseId = id
                        spouseManualName = name
                    },
                    onManualNameChange = { spouseManualName = it }
                )

                val isDialogDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
                val sageAccent = if (isDialogDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                val filledSiblingsCount = listOf(
                    elderBrotherId.isNotBlank() || elderBrotherName.isNotBlank(),
                    youngerBrotherId.isNotBlank() || youngerBrotherName.isNotBlank(),
                    elderSisterId.isNotBlank() || elderSisterName.isNotBlank(),
                    youngerSisterId.isNotBlank() || youngerSisterName.isNotBlank()
                ).count { it }

                Surface(
                    onClick = { showSiblingsSection = !showSiblingsSection },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("toggle_siblings_section_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDialogDark) HomeCardDarkSurface else HomeCardWhite,
                    border = BorderStroke(
                        1.dp,
                        if (showSiblingsSection) sageAccent.copy(alpha = 0.65f) else HomeCardBorder
                    ),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val toggleText = if (!showSiblingsSection) {
                            if (isGu) {
                                if (filledSiblingsCount > 0) "➕ ભાઈ / બહેન ઉમેરો ($filledSiblingsCount ઉમેરેલ)"
                                else "➕ ભાઈ / બહેન ઉમેરો (વૈકલ્પિક)"
                            } else {
                                if (filledSiblingsCount > 0) "➕ Add Brother / Sister ($filledSiblingsCount added)"
                                else "➕ Add Brother / Sister (Optional)"
                            }
                        } else {
                            if (isGu) "− ભાઈ / બહેન છુપાવો" else "− Hide Brothers / Sisters"
                        }
                        Text(
                            text = toggleText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = sageAccent
                        )
                    }
                }

                AnimatedVisibility(visible = showSiblingsSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DualRelationshipField(
                            label = if (isGu) "મોટો ભાઈ (Elder Brother)" else "Elder Brother",
                            selectedMemberId = elderBrotherId,
                            manualName = elderBrotherName,
                            members = otherMembers,
                            language = language,
                            testTagPrefix = "rel_elder_brother",
                            onSelectMember = { id, name ->
                                elderBrotherId = id
                                elderBrotherName = name
                            },
                            onManualNameChange = { elderBrotherName = it }
                        )

                        DualRelationshipField(
                            label = if (isGu) "નાનો ભાઈ (Younger Brother)" else "Younger Brother",
                            selectedMemberId = youngerBrotherId,
                            manualName = youngerBrotherName,
                            members = otherMembers,
                            language = language,
                            testTagPrefix = "rel_younger_brother",
                            onSelectMember = { id, name ->
                                youngerBrotherId = id
                                youngerBrotherName = name
                            },
                            onManualNameChange = { youngerBrotherName = it }
                        )

                        DualRelationshipField(
                            label = if (isGu) "મોટી બહેન (Elder Sister)" else "Elder Sister",
                            selectedMemberId = elderSisterId,
                            manualName = elderSisterName,
                            members = otherMembers,
                            language = language,
                            testTagPrefix = "rel_elder_sister",
                            onSelectMember = { id, name ->
                                elderSisterId = id
                                elderSisterName = name
                            },
                            onManualNameChange = { elderSisterName = it }
                        )

                        DualRelationshipField(
                            label = if (isGu) "નાની બહેન (Younger Sister)" else "Younger Sister",
                            selectedMemberId = youngerSisterId,
                            manualName = youngerSisterName,
                            members = otherMembers,
                            language = language,
                            testTagPrefix = "rel_younger_sister",
                            onSelectMember = { id, name ->
                                youngerSisterId = id
                                youngerSisterName = name
                            },
                            onManualNameChange = { youngerSisterName = it }
                        )
                    }
                }

                // SECTION 3: ADDRESS & LOCATION (Free-text District & State + 6-digit PIN & GPS Auto-Fill)
                FormSectionHeader(if (isGu) "૩. સરનામું અને સ્થાન" else "3. Address & Location")

                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { raw ->
                        pinCode = raw.filter { it.isDigit() }.take(6)
                    },
                    label = { Text(if (isGu) "પિન કોડ (PIN Code)" else "PIN Code") },
                    placeholder = { Text("385001") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("member_pincode_input")
                )

                OutlinedTextField(
                    value = villageOrCity,
                    onValueChange = { villageOrCity = it },
                    label = { Text(if (isGu) "ગામ / શહેર (Village / City)" else "Village / City") },
                    placeholder = { Text(if (isGu) "દા.ત. રાણેસરી અથવા પાલનપુર" else "e.g. Ranesari or Palanpur") },
                    leadingIcon = { MapPinIcon(tint = LocationPinAccentColor, size = 18.dp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_village_city_input")
                )

                CurrentLocationMapField(
                    value = currentLocation,
                    onValueChange = { currentLocation = it },
                    language = language,
                    testTagPrefix = "member_current_location",
                    onAddressResolved = { resolvedTaluka, resolvedDistrict, resolvedState, resolvedCountry, resolvedPin ->
                        if (resolvedTaluka.isNotBlank()) taluka = resolvedTaluka
                        if (resolvedDistrict.isNotBlank()) district = resolvedDistrict
                        if (resolvedState.isNotBlank()) state = resolvedState
                        if (resolvedCountry.isNotBlank()) country = resolvedCountry
                        if (resolvedPin.isNotBlank() && pinCode.isBlank()) {
                            lastAutoFilledPin = resolvedPin
                            pinCode = resolvedPin
                        }
                    }
                )

                OutlinedTextField(
                    value = taluka,
                    onValueChange = { taluka = it },
                    label = { Text(if (isGu) "તાલુકો (Taluka)" else "Taluka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_taluka_input")
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text(if (isGu) "જિલ્લો (District)" else "District") },
                    placeholder = { Text(if (isGu) "દા.ત. બનાસકાંઠા, વાવ-થરાદ" else "e.g. Banaskantha, Vav-Tharad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_district_input")
                )
                OutlinedTextField(
                    value = state,
                    onValueChange = { state = it },
                    label = { Text(if (isGu) "રાજ્ય (State)" else "State") },
                    placeholder = { Text(if (isGu) "દા.ત. ગુજરાત અથવા Gujarat" else "e.g. Gujarat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_state_input")
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text(if (isGu) "દેશ (Country)" else "Country") },
                    placeholder = { Text(if (isGu) "દા.ત. ભારત અથવા India" else "e.g. India") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_country_input")
                )

                // SECTION 4: CONTACT DETAILS (Auto-sync Mobile -> WhatsApp with Manual Override)
                FormSectionHeader(if (isGu) "૪. સંપર્ક વિગતો" else "4. Contact Details")
                OutlinedTextField(
                    value = phone,
                    onValueChange = { next ->
                        phone = next
                        if (!whatsappManuallyEdited) {
                            whatsappNumber = next
                        }
                    },
                    label = { Text(if (isGu) "મોબાઇલ નંબર" else "Mobile Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("member_mobile_input")
                )
                OutlinedTextField(
                    value = whatsappNumber,
                    onValueChange = { next ->
                        whatsappNumber = next
                        whatsappManuallyEdited = true
                    },
                    label = { Text(if (isGu) "WhatsApp નંબર" else "WhatsApp Number") },
                    supportingText = if (!whatsappManuallyEdited && phone.isNotBlank()) {
                        {
                            Text(
                                text = if (isGu) "મોબાઇલ નંબર આપમેળે અહીં ભરાયો છે (તમે અલગ નંબર પણ લખી શકો છો)"
                                else "Auto-synced from mobile number (tap to edit independently)"
                            )
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("member_whatsapp_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(if (isGu) "ઇમેઇલ એડ્રેસ" else "Email Address") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                // SECTION 5: SOCIAL MEDIA (Instagram & Other only)
                FormSectionHeader(if (isGu) "૫. સોશિયલ મીડિયા લિંક્સ" else "5. Social Media")
                OutlinedTextField(
                    value = instagramId,
                    onValueChange = { instagramId = it },
                    label = { Text(if (isGu) "ઇન્સ્ટાગ્રામ (Instagram)" else "Instagram") },
                    placeholder = { Text("@username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = otherSocialLinks,
                    onValueChange = { otherSocialLinks = it },
                    label = { Text(if (isGu) "અન્ય (Other)" else "Other") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (isSubmitting) return@Button
                    if (gujaratiFullName.isBlank()) {
                        validationError = if (isGu) {
                            "કૃપા કરીને પૂરું નામ (ગુજરાતીમાં) દાખલ કરો."
                        } else {
                            "Please enter full name."
                        }
                        return@Button
                    }
                    if (!isExistingAssignedMemberId && initialsResolution.requiresAdminConfirmation) {
                        if (!BaglaIdSystem.INITIALS_REGEX.matches(effectiveInitials)) {
                            validationError = if (isGu) {
                                "કૃપા કરીને Member ID માટે 3 અંગ્રેજી અક્ષર (ABC) દાખલ કરો."
                            } else {
                                "Please enter 3 uppercase English letters (ABC) for the Member ID."
                            }
                            return@Button
                        }
                        if (!adminInitialsConfirmed) {
                            validationError = if (isGu) {
                                "પિતાનું નામ/અક્ષરની ખાતરી બાકી છે — કૃપા કરીને ઉપર Initials ($effectiveInitials) કન્ફર્મ કરો."
                            } else {
                                "Please confirm the 2-letter Member ID initials ($effectiveInitials) above before saving."
                            }
                            return@Button
                        }
                    }
                    if (!isExistingAssignedMemberId) {
                        BaglaIdSystem.setPendingConfirmedInitials(effectiveInitials)
                    } else {
                        BaglaIdSystem.setPendingConfirmedInitials(null)
                    }
                    val candidate = buildCandidate()
                    val duplicates = FamilyLineageEngine.findPotentialDuplicates(candidate, allMembers)
                    if (duplicates.isNotEmpty() && initial == null) {
                        duplicateMatches = duplicates
                        pendingSaveCandidate = candidate
                    } else {
                        isSubmitting = true
                        BaglaIdSystem.setPendingSubmissionRequestId(submissionRequestId)
                        onSave(candidate)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_member_dialog_button")
            ) {
                Text(if (isGu) "સભ્ય સેવ કરો" else "Save Member", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            val isDismissDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isDismissDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else Color(0xFFCBD5E1)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (isDismissDark) MaterialTheme.colorScheme.onSurfaceVariant else MutedSlateInk
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_member_dialog_button")
            ) {
                Text(
                    text = if (isGu) "રદ કરો" else "Cancel",
                    fontWeight = FontWeight.Medium
                )
            }
        }
    )

    // Duplicate member warning dialog
    if (duplicateMatches.isNotEmpty() && pendingSaveCandidate != null) {
        AlertDialog(
            onDismissRequest = {
                duplicateMatches = emptyList()
                pendingSaveCandidate = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Duplicate Warning",
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    if (isGu) "સમાન સભ્ય પહેલેથી ઉપલબ્ધ છે!" else "Possible Duplicate Member Found",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (isGu) {
                            "નીચેના સભ્ય સાથે નામ અથવા મોબાઇલ નંબર મેળ ખાય છે. શું તમે ખરેખર નવો સભ્ય ઉમેરવા માંગો છો?"
                        } else {
                            "A member with a matching name or phone already exists. Do you still want to add this record?"
                        }
                    )
                    duplicateMatches.take(3).forEach { dup ->
                        Text(
                            text = "• ${dup.displayName(language)} (${dup.branchName}, ${dup.phone.ifBlank { dup.primaryLocation() }})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        if (isSubmitting) return@Button
                        isSubmitting = true
                        val toSave = pendingSaveCandidate!!
                        duplicateMatches = emptyList()
                        pendingSaveCandidate = null
                        BaglaIdSystem.setPendingSubmissionRequestId(submissionRequestId)
                        onSave(toSave)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "છતાં સેવ કરો" else "Save Anyway")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        duplicateMatches = emptyList()
                        pendingSaveCandidate = null
                    }
                ) {
                    Text(if (isGu) "પાછા જાઓ" else "Go Back")
                }
            }
        )
    }
}

@Composable
private fun FormSectionHeader(title: String) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.3f) else HomeCardBorder)
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
        )
    }
}

@Composable
private fun QuickOptionDropdownField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(value, options) {
        if (value.isBlank()) options else options.filter { it.contains(value, ignoreCase = true) }.ifEmpty { options }
    }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text(label) },
            singleLine = true,
            trailingIcon = {
                TextButton(onClick = { expanded = !expanded }) {
                    Text("▼")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            filtered.take(12).forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onValueChange(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun MemberSelectorDropdown(
    label: String,
    selectedId: String,
    members: List<FamilyMember>,
    language: AppLanguage,
    onSelect: (String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = members.firstOrNull { it.id == selectedId }?.displayName(language)
        ?: (if (isGu) "પસંદ નથી" else "None Selected")

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                TextButton(onClick = { expanded = !expanded }) {
                    Text("▼")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(if (isGu) "— કોઈ નહીં —" else "— None —") },
                onClick = {
                    onSelect("")
                    expanded = false
                }
            )
            members.forEach { m ->
                DropdownMenuItem(
                    text = {
                        Text("${m.displayName(language)} (${m.branchName}, ${if (isGu) "પેઢી" else "Gen"} ${m.generation})")
                    },
                    onClick = {
                        onSelect(m.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
