package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.BLOOD_GROUPS
import com.example.data.FamilyMember
import com.example.data.GUJARAT_DISTRICTS
import com.example.data.INDIAN_STATES
import com.example.data.MARITAL_STATUSES
import com.example.data.MEMBER_GENDERS
import com.example.domain.FamilyLineageEngine

/**
 * Full Family Member Registration & Edit Form.
 * Strictly removes manual Branch & Generation inputs — both are calculated automatically
 * from verified Father/Mother/Spouse links via FamilyLineageEngine.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberRegistrationDialog(
    initial: FamilyMember?,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current

    // Personal Info
    var gujaratiName by remember { mutableStateOf(initial?.gujaratiName.orEmpty()) }
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var nickname by remember { mutableStateOf(initial?.nickname.orEmpty()) }
    var fatherName by remember { mutableStateOf(initial?.fatherName.orEmpty()) }
    var motherName by remember { mutableStateOf(initial?.motherName.orEmpty()) }
    var gender by remember { mutableStateOf(initial?.gender ?: "MALE") }
    var birthDate by remember { mutableStateOf(initial?.birthDate.orEmpty()) }
    var deathDate by remember { mutableStateOf(initial?.deathDate.orEmpty()) }
    var bloodGroup by remember { mutableStateOf(initial?.bloodGroup ?: "UNKNOWN") }
    var maritalStatus by remember { mutableStateOf(initial?.maritalStatus ?: "SINGLE") }
    var anniversaryDate by remember { mutableStateOf(initial?.anniversaryDate.orEmpty()) }
    var education by remember { mutableStateOf(initial?.education.orEmpty()) }
    var profession by remember { mutableStateOf(initial?.profession.orEmpty()) }
    var businessName by remember { mutableStateOf(initial?.businessName.orEmpty()) }
    var contributions by remember { mutableStateOf(initial?.contributions.orEmpty()) }
    var healthNotes by remember { mutableStateOf(initial?.healthNotes.orEmpty()) }
    var hideSensitiveDates by remember { mutableStateOf(initial?.hideSensitiveDates ?: false) }

    // Address & Location
    var village by remember { mutableStateOf(initial?.village.orEmpty()) }
    var city by remember { mutableStateOf(initial?.city.orEmpty()) }
    var taluka by remember { mutableStateOf(initial?.taluka.orEmpty()) }
    var district by remember { mutableStateOf(initial?.district.orEmpty()) }
    var state by remember { mutableStateOf(initial?.state?.ifBlank { "Gujarat" } ?: "Gujarat") }
    var country by remember { mutableStateOf(initial?.country?.ifBlank { "India" } ?: "India") }
    var pinCode by remember { mutableStateOf(initial?.pinCode.orEmpty()) }
    var currentLocation by remember { mutableStateOf(initial?.currentLocation.orEmpty()) }
    var permanentAddress by remember { mutableStateOf(initial?.permanentAddress?.ifBlank { initial.address }.orEmpty()) }
    var currentAddress by remember { mutableStateOf(initial?.currentAddress.orEmpty()) }

    // Contact Details
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var secondaryPhone by remember { mutableStateOf(initial?.secondaryPhone.orEmpty()) }
    var whatsappNumber by remember { mutableStateOf(initial?.whatsappNumber.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }

    // Social Media
    var instagramId by remember { mutableStateOf(initial?.instagramId.orEmpty()) }
    var facebookUrl by remember { mutableStateOf(initial?.facebookUrl.orEmpty()) }
    var youtubeUrl by remember { mutableStateOf(initial?.youtubeUrl.orEmpty()) }
    var linkedinUrl by remember { mutableStateOf(initial?.linkedinUrl.orEmpty()) }
    var twitterUrl by remember { mutableStateOf(initial?.twitterUrl.orEmpty()) }
    var telegramUsername by remember { mutableStateOf(initial?.telegramUsername.orEmpty()) }
    var otherSocialLinks by remember { mutableStateOf(initial?.otherSocialLinks.orEmpty()) }

    // Family Relationships
    var fatherId by remember { mutableStateOf(initial?.fatherId.orEmpty()) }
    var motherId by remember { mutableStateOf(initial?.motherId.orEmpty()) }
    var spouseId by remember { mutableStateOf(initial?.spouseId.orEmpty()) }
    var profilePhotoUri by remember { mutableStateOf(initial?.profilePhotoUri.orEmpty()) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var duplicateMatches by remember { mutableStateOf<List<FamilyMember>>(emptyList()) }
    var pendingSaveCandidate by remember { mutableStateOf<FamilyMember?>(null) }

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
    val draftPreview = remember(initial?.id, fatherId, motherId, spouseId, fullName, gujaratiName, allMembers) {
        val candidate = FamilyMember(
            id = initial?.id.orEmpty(),
            fullName = fullName.ifBlank { gujaratiName },
            gujaratiName = gujaratiName,
            fatherId = fatherId,
            motherId = motherId,
            spouseId = spouseId
        )
        FamilyLineageEngine.previewForCandidate(candidate, allMembers)
    }

    fun buildCandidate(): FamilyMember {
        val resolvedEn = fullName.trim().ifBlank { gujaratiName.trim() }
        return FamilyMember(
            id = initial?.id.orEmpty(),
            fullName = resolvedEn,
            gujaratiName = gujaratiName.trim(),
            nickname = nickname.trim(),
            fatherName = fatherName.trim(),
            motherName = motherName.trim(),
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
            secondaryPhone = secondaryPhone.trim(),
            whatsappNumber = whatsappNumber.trim(),
            email = email.trim(),
            village = village.trim(),
            city = city.trim(),
            taluka = taluka.trim(),
            district = district.trim(),
            state = state.trim(),
            country = country.trim(),
            pinCode = pinCode.trim(),
            currentLocation = currentLocation.trim(),
            address = permanentAddress.trim().ifBlank { currentAddress.trim() },
            permanentAddress = permanentAddress.trim(),
            currentAddress = currentAddress.trim(),
            education = education.trim(),
            profession = profession.trim(),
            businessName = businessName.trim(),
            instagramId = instagramId.trim(),
            facebookUrl = facebookUrl.trim(),
            youtubeUrl = youtubeUrl.trim(),
            linkedinUrl = linkedinUrl.trim(),
            twitterUrl = twitterUrl.trim(),
            telegramUsername = telegramUsername.trim(),
            otherSocialLinks = otherSocialLinks.trim(),
            profilePhotoUri = profilePhotoUri.trim(),
            galleryUris = initial?.galleryUris.orEmpty(),
            contributions = contributions.trim(),
            healthNotes = healthNotes.trim(),
            memberRole = initial?.memberRole ?: "FAMILY_MEMBER",
            hideSensitiveDates = hideSensitiveDates,
            approvalStatus = initial?.approvalStatus ?: "APPROVED"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (initial == null) {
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

                // Auto-calculated Lineage Banner (NO manual Branch or Generation input!)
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

                // SECTION 1: PERSONAL INFORMATION
                FormSectionHeader(if (isGu) "૧. વ્યક્તિગત માહિતી" else "1. Personal Information")
                OutlinedTextField(
                    value = gujaratiName,
                    onValueChange = { gujaratiName = it; validationError = null },
                    label = { Text(if (isGu) "ગુજરાતી પૂરું નામ *" else "Gujarati Full Name") },
                    placeholder = { Text("દા.ત. નવીનભાઈ કાનાભાઈ ચૌધરી") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_gujarati_name_input")
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text(if (isGu) "અંગ્રેજી પૂરું નામ *" else "English Full Name *") },
                    placeholder = { Text("NAVINBHAI KANABHAI CHAUDHARY") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_full_name_input")
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text(if (isGu) "હુલામણું નામ (Nickname)" else "Nickname") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fatherName,
                    onValueChange = { fatherName = it },
                    label = { Text(if (isGu) "પિતાનું નામ" else "Father's Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = motherName,
                    onValueChange = { motherName = it },
                    label = { Text(if (isGu) "માતાનું નામ" else "Mother's Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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

                // SECTION 2: FAMILY RELATIONSHIPS (DRIVES AUTO LINEAGE!)
                FormSectionHeader(if (isGu) "૨. પરિવારના સંબંધો (વંશવૃક્ષ લિંક)" else "2. Family Relationships (Auto Lineage)")
                MemberSelectorDropdown(
                    label = if (isGu) "પિતા પસંદ કરો (વંશવૃક્ષમાં)" else "Select Father (Tree Link)",
                    selectedId = fatherId,
                    members = otherMembers,
                    language = language,
                    onSelect = { selected ->
                        fatherId = selected
                        val match = otherMembers.firstOrNull { it.id == selected }
                        if (match != null && fatherName.isBlank()) {
                            fatherName = match.displayName(language)
                        }
                    }
                )
                MemberSelectorDropdown(
                    label = if (isGu) "માતા પસંદ કરો (વંશવૃક્ષમાં)" else "Select Mother (Tree Link)",
                    selectedId = motherId,
                    members = otherMembers,
                    language = language,
                    onSelect = { selected ->
                        motherId = selected
                        val match = otherMembers.firstOrNull { it.id == selected }
                        if (match != null && motherName.isBlank()) {
                            motherName = match.displayName(language)
                        }
                    }
                )
                MemberSelectorDropdown(
                    label = if (isGu) "જીવનસાથી પસંદ કરો (Spouse)" else "Select Spouse",
                    selectedId = spouseId,
                    members = otherMembers,
                    language = language,
                    onSelect = { spouseId = it }
                )

                // SECTION 3: ADDRESS & LOCATION
                FormSectionHeader(if (isGu) "૩. સરનામું અને સ્થાન" else "3. Address & Location")
                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text(if (isGu) "મૂળ ગામ (Village)" else "Native Village") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text(if (isGu) "શહેર (City)" else "City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = taluka,
                    onValueChange = { taluka = it },
                    label = { Text(if (isGu) "તાલુકો (Taluka)" else "Taluka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                QuickOptionDropdownField(
                    label = if (isGu) "જિલ્લો (District)" else "District",
                    value = district,
                    options = GUJARAT_DISTRICTS,
                    onValueChange = { district = it }
                )
                QuickOptionDropdownField(
                    label = if (isGu) "રાજ્ય (State)" else "State",
                    value = state,
                    options = INDIAN_STATES,
                    onValueChange = { state = it }
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text(if (isGu) "દેશ (Country)" else "Country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.filter { ch -> ch.isDigit() }.take(8) },
                    label = { Text(if (isGu) "પિન કોડ (PIN Code)" else "PIN Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = currentLocation,
                    onValueChange = { currentLocation = it },
                    label = { Text(if (isGu) "હાલનું રહેઠાણ સ્થળ" else "Current Residential Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = permanentAddress,
                    onValueChange = { permanentAddress = it },
                    label = { Text(if (isGu) "કાયમી સરનામું" else "Permanent Address") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = currentAddress,
                    onValueChange = { currentAddress = it },
                    label = { Text(if (isGu) "હાલનું સરનામું" else "Current Address") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // SECTION 4: CONTACT DETAILS
                FormSectionHeader(if (isGu) "૪. સંપર્ક વિગતો" else "4. Contact Details")
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isGu) "મુખ્ય મોબાઇલ નંબર" else "Primary Mobile Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = secondaryPhone,
                    onValueChange = { secondaryPhone = it },
                    label = { Text(if (isGu) "બીજો મોબાઇલ નંબર" else "Secondary Mobile Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whatsappNumber,
                    onValueChange = { whatsappNumber = it },
                    label = { Text(if (isGu) "WhatsApp નંબર" else "WhatsApp Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(if (isGu) "ઇમેઇલ એડ્રેસ" else "Email Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // SECTION 5: SOCIAL MEDIA
                FormSectionHeader(if (isGu) "૫. સોશિયલ મીડિયા લિંક્સ" else "5. Social Media Profiles")
                OutlinedTextField(
                    value = instagramId,
                    onValueChange = { instagramId = it },
                    label = { Text("Instagram ID") },
                    placeholder = { Text("@username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = facebookUrl,
                    onValueChange = { facebookUrl = it },
                    label = { Text("Facebook URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = youtubeUrl,
                    onValueChange = { youtubeUrl = it },
                    label = { Text("YouTube Channel URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = linkedinUrl,
                    onValueChange = { linkedinUrl = it },
                    label = { Text("LinkedIn URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = twitterUrl,
                    onValueChange = { twitterUrl = it },
                    label = { Text("X (Twitter) URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telegramUsername,
                    onValueChange = { telegramUsername = it },
                    label = { Text("Telegram Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = otherSocialLinks,
                    onValueChange = { otherSocialLinks = it },
                    label = { Text(if (isGu) "અન્ય સોશિયલ લિંક્સ" else "Other Social Links") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // SECTION 6: CONTRIBUTIONS & PRIVACY
                FormSectionHeader(if (isGu) "૬. પરિવાર યોગદાન અને ગોપનીયતા" else "6. Family Contributions & Privacy")
                OutlinedTextField(
                    value = contributions,
                    onValueChange = { contributions = it },
                    label = { Text(if (isGu) "પરિવાર / સમાજમાં યોગદાન" else "Family & Community Contributions") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = healthNotes,
                    onValueChange = { healthNotes = it },
                    label = { Text(if (isGu) "આરોગ્ય નોંધ (વૈકલ્પિક)" else "Health Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isGu) "જન્મ/લગ્ન તારીખ રિમાઇન્ડર છુપાવો" else "Hide birthday/anniversary reminders",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = hideSensitiveDates, onCheckedChange = { hideSensitiveDates = it })
                }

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
                onClick = {
                    if (fullName.isBlank() && gujaratiName.isBlank()) {
                        validationError = if (isGu) {
                            "કૃપા કરીને ગુજરાતી અથવા અંગ્રેજી નામ દાખલ કરો."
                        } else {
                            "Please enter Gujarati or English full name."
                        }
                        return@Button
                    }
                    val candidate = buildCandidate()
                    val duplicates = FamilyLineageEngine.findPotentialDuplicates(candidate, allMembers)
                    if (duplicates.isNotEmpty() && initial == null) {
                        duplicateMatches = duplicates
                        pendingSaveCandidate = candidate
                    } else {
                        onSave(candidate)
                    }
                },
                modifier = Modifier.testTag("save_member_dialog_button")
            ) {
                Text(if (isGu) "સભ્ય સેવ કરો" else "Save Member")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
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
                    onClick = {
                        val toSave = pendingSaveCandidate!!
                        duplicateMatches = emptyList()
                        pendingSaveCandidate = null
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
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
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
