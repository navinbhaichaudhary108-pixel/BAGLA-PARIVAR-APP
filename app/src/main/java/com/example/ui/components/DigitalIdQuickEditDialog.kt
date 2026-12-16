package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.BaglaIdSystem
import com.example.domain.MemberIdGenerator
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.RoyalMaroon
import java.util.Locale

private val EmeraldAvatarBg = Color(0xFF047857)
private val AvatarInitialGoldWhite = Color(0xFFFFF8DC)
private val BLOOD_GROUP_OPTIONS = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")

/**
 * High-contrast Emerald circular avatar with White/Gold initials and optional camera edit badge.
 */
@Composable
fun DigitalIdEmeraldAvatar(
    member: FamilyMember,
    language: AppLanguage,
    size: Dp,
    showCameraBadge: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val initials = remember(member.fullName, member.gujaratiName, language) {
        member.displayName(language)
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1).uppercase(Locale.getDefault()) }
            .ifBlank { "BP" }
    }

    Box(
        modifier = modifier
            .size(size)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(EmeraldAvatarBg)
                .border(2.5.dp, HeritageGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (member.profilePhotoUri.isNotBlank()) {
                AsyncImage(
                    model = member.profilePhotoUri,
                    contentDescription = member.displayName(language),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = initials,
                    style = if (size >= 70.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                    color = AvatarInitialGoldWhite,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (showCameraBadge) {
            Surface(
                shape = CircleShape,
                color = RoyalMaroon,
                border = BorderStroke(1.8.dp, HeritageGold),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(28.dp)
                    .align(Alignment.BottomEnd)
                    .testTag("digital_id_camera_badge")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = if (language == AppLanguage.GUJARATI) "ફોટો અપડેટ કરો" else "Update Photo",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

/**
 * Searchable Member Selector Dialog for quickly finding any family member's Digital ID Card.
 */
@Composable
fun SearchableIdMemberPickerDialog(
    members: List<FamilyMember>,
    selectedId: String,
    language: AppLanguage,
    onSelect: (FamilyMember) -> Unit,
    onDismiss: () -> Unit,
    familyProfiles: List<FamilyProfile> = emptyList()
) {
    val isGu = language == AppLanguage.GUJARATI
    var query by remember { mutableStateOf("") }

    val filtered = remember(members, familyProfiles, query, language) {
        val q = query.trim().lowercase()
        val sorted = members.sortedWith(compareBy({ it.generation }, { it.displayName(language) }))
        if (q.isEmpty()) {
            sorted
        } else {
            sorted.filter { m ->
                val memberCode = MemberIdGenerator.resolveDisplayCode(m, members).lowercase()
                val familyCode = BaglaIdSystem.resolveFamilyCodeForMember(m, familyProfiles).lowercase()
                m.gujaratiName.lowercase().contains(q) ||
                    m.fullName.lowercase().contains(q) ||
                    m.branchName.lowercase().contains(q) ||
                    m.village.lowercase().contains(q) ||
                    m.city.lowercase().contains(q) ||
                    memberCode.contains(q) ||
                    familyCode.contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "સભ્ય અથવા ID શોધો" else "Search Member, Family ID or Member ID",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            if (isGu) "નામ, Family ID (BF-0001) અથવા Member ID શોધો..."
                            else "Search name, Family ID (BF-0001) or Member ID..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("digital_id_member_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = if (isGu) "કોઈ સભ્ય મળ્યો નથી." else "No matching family member found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { m ->
                            val isSelected = m.id == selectedId
                            val memberCode = MemberIdGenerator.resolveDisplayCode(m, members)
                            val famCode = BaglaIdSystem.resolveFamilyCodeForMember(m, familyProfiles)
                            Surface(
                                onClick = { onSelect(m) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DigitalIdEmeraldAvatar(
                                        member = m,
                                        language = language,
                                        size = 40.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.displayName(language),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Family: $famCode • Member: $memberCode",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${m.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${m.generation}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "બંધ કરો" else "Close")
            }
        }
    )
}

/**
 * Quick "વિગત પૂર્ણ કરો" (Complete ID Details) Modal triggered by tapping:
 * - "+ બ્લડ ગ્રુપ ઉમેરો"
 * - "પ્રોફાઈલ XX%" badge
 * - Empty Emergency Contact
 * - Back-side missing Address / DOB
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompleteIdDetailsModal(
    member: FamilyMember,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current

    // Parse existing emergencyContact into Name & Phone cleanly if formatted as "Name - Phone"
    val parsedEmergency = remember(member.emergencyContact) {
        val raw = member.emergencyContact.trim()
        when {
            raw.contains(" - ") -> raw.substringBefore(" - ").trim() to raw.substringAfter(" - ").trim()
            raw.any { it.isDigit() } && raw.none { it.isLetter() } -> "" to raw
            else -> raw to ""
        }
    }

    var photoUri by remember(member.id) { mutableStateOf(member.profilePhotoUri) }
    var phoneNumber by remember(member.id) { mutableStateOf(member.phone.ifBlank { member.whatsappNumber }) }
    var villageName by remember(member.id) { mutableStateOf(member.village) }
    var currentLocationText by remember(member.id) { mutableStateOf(member.currentLocation.ifBlank { member.city }) }
    var professionText by remember(member.id) {
        mutableStateOf(member.profession.ifBlank { member.businessName.ifBlank { member.designation } })
    }
    var permanentAddress by remember(member.id) {
        mutableStateOf(member.permanentAddress.ifBlank { member.address })
    }
    var currentAddress by remember(member.id) { mutableStateOf(member.currentAddress) }
    var pinCode by remember(member.id) { mutableStateOf(member.pinCode) }
    var bloodGroup by remember(member.id) {
        mutableStateOf(
            member.bloodGroup.takeIf { it.isNotBlank() && !it.equals("UNKNOWN", ignoreCase = true) }.orEmpty()
        )
    }
    var emergencyName by remember(member.id) { mutableStateOf(parsedEmergency.first) }
    var emergencyPhone by remember(member.id) { mutableStateOf(parsedEmergency.second) }
    var birthDate by remember(member.id) { mutableStateOf(member.birthDate) }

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
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (isGu) "વિગત પૂર્ણ કરો" else "Complete ID Details",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = member.displayName(language),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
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
                // 1. Photo upload row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DigitalIdEmeraldAvatar(
                        member = member.copy(profilePhotoUri = photoUri),
                        language = language,
                        size = 62.dp,
                        showCameraBadge = true,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("complete_id_pick_photo_btn")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "ફોટો બદલો / ઉમેરો" else "Upload Photo")
                    }
                }

                // 2. Front Card Core Fields: Village, Current Location, Profession & Mobile Number
                OutlinedTextField(
                    value = villageName,
                    onValueChange = { villageName = it },
                    label = { Text(if (isGu) "ગામ (મૂળ વતન)" else "Native Village") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_village")
                )
                OutlinedTextField(
                    value = currentLocationText,
                    onValueChange = { currentLocationText = it },
                    label = { Text(if (isGu) "હાલનું સ્થળ (શહેર)" else "Current Location / City") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_current_location")
                )
                OutlinedTextField(
                    value = professionText,
                    onValueChange = { professionText = it },
                    label = { Text(if (isGu) "નોકરી / વ્યવસાય" else "Job / Profession / Business") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_profession")
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text(if (isGu) "મોબાઈલ નંબર" else "Mobile Number") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_phone")
                )

                // 3. Back Card Address Fields: Permanent Address, Current Address, PIN Code
                OutlinedTextField(
                    value = permanentAddress,
                    onValueChange = { permanentAddress = it },
                    label = { Text(if (isGu) "કાયમી સરનામું" else "Permanent Address") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_permanent_address")
                )
                OutlinedTextField(
                    value = currentAddress,
                    onValueChange = { currentAddress = it },
                    label = { Text(if (isGu) "હાલનું સરનામું" else "Current Address") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_current_address")
                )
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text(if (isGu) "પિનકોડ નંબર (૬ અંક)" else "Postal PIN Code (6 digits)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_pincode")
                )

                // 4. Blood Group chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isGu) "બ્લડ ગ્રુપ પસંદ કરો" else "Select Blood Group",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BLOOD_GROUP_OPTIONS.forEach { bg ->
                            FilterChip(
                                selected = bloodGroup == bg,
                                onClick = { bloodGroup = if (bloodGroup == bg) "" else bg },
                                label = { Text("🩸 $bg", fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                }

                // 5. Emergency Contact & Date of Birth
                OutlinedTextField(
                    value = emergencyName,
                    onValueChange = { emergencyName = it },
                    label = { Text(if (isGu) "ઇમરજન્સી સંપર્ક વ્યક્તિનું નામ" else "Emergency Contact Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_emergency_name")
                )
                OutlinedTextField(
                    value = emergencyPhone,
                    onValueChange = { emergencyPhone = it },
                    label = { Text(if (isGu) "ઇમરજન્સી સંપર્ક મોબાઈલ નંબર" else "Emergency Contact Phone") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_emergency_phone")
                )
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text(if (isGu) "જન્મ તારીખ (ઉદા. 1992-08-15)" else "Date of Birth (e.g. 1992-08-15)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_id_dob")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combinedEmergency = listOf(emergencyName.trim(), emergencyPhone.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" - ")
                    val trimmedPermanent = permanentAddress.trim()
                    val trimmedCurrent = currentAddress.trim()
                    val trimmedCurrentLoc = currentLocationText.trim()
                    val updated = member.copy(
                        profilePhotoUri = photoUri.trim(),
                        phone = phoneNumber.trim(),
                        village = villageName.trim(),
                        currentLocation = trimmedCurrentLoc,
                        city = member.city.ifBlank { trimmedCurrentLoc },
                        profession = professionText.trim(),
                        permanentAddress = trimmedPermanent,
                        currentAddress = trimmedCurrent,
                        address = trimmedPermanent.ifBlank { trimmedCurrent },
                        pinCode = pinCode.trim(),
                        bloodGroup = bloodGroup.ifBlank { "UNKNOWN" },
                        emergencyContact = combinedEmergency,
                        birthDate = birthDate.trim()
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("complete_id_save_button")
            ) {
                Text(
                    text = if (isGu) "સેવ કરો" else "Save Details",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}
