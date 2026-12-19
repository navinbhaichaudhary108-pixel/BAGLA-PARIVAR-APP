package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.domain.FamilyLineageEngine
import com.example.domain.MemberIdGenerator
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.LocationPinOnDarkAccent
import com.example.ui.components.MapPinIcon
import com.example.ui.components.formatDeduplicatedVillageLocation

/**
 * Full Dedicated Individual Member Profile Screen.
 * Supports DP management, 10 structured sections, clickable relative links,
 * Digital ID Card shortcut, Profile Completion %, WhatsApp & Call, and multi-photo gallery.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberProfileScreen(
    member: FamilyMember,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenMember: (String) -> Unit,
    onEdit: (FamilyMember) -> Unit,
    onSaveMember: (FamilyMember) -> Unit,
    onDelete: (String) -> Unit,
    onOpenDigitalIdCard: (FamilyMember) -> Unit = {}
) {
    BackHandler { onBack() }

    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val lineage = remember(member, allMembers) {
        FamilyLineageEngine.getLineageDetails(member, allMembers)
    }
    val byId = remember(allMembers) { allMembers.associateBy { it.id } }
    val father = byId[member.fatherId]
    val mother = byId[member.motherId]
    val spouse = lineage.spouse
    val age = remember(member.birthDate, member.deathDate) {
        FamilyInsightsHelper.calculateAge(member.birthDate, member.deathDate)
    }
    val resolvedMemberCode = remember(member, allMembers) {
        MemberIdGenerator.resolveDisplayCode(member, allMembers)
    }
    var confirmDelete by remember { mutableStateOf(false) }

    val dpPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSaveMember(member.copy(profilePhotoUri = uri.toString()))
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val next = (member.galleryUris + uri.toString()).distinct().take(30)
            onSaveMember(member.copy(galleryUris = next))
        }
    }

    fun openExternalUrl(raw: String) {
        ContactAndExportHelpers.openExternalWebUrl(context, raw, allowBareDomain = true)
    }

    val naText = com.example.domain.MISSING_VALUE_PLACEHOLDER

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Hero Profile Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("member_profile_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onEdit(member) },
                                modifier = Modifier.testTag("member_profile_edit_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit Profile", tint = Color.White)
                            }
                            IconButton(
                                onClick = { confirmDelete = true },
                                modifier = Modifier.testTag("member_profile_delete_button")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Member", tint = Color.White)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(3.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                                .clickable {
                                    dpPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (member.profilePhotoUri.isNotBlank()) {
                                AsyncImage(
                                    model = member.profilePhotoUri,
                                    contentDescription = member.displayName(language),
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = member.displayName(language).take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val titlePrefix = if (member.isDeceased) (if (isGu) "સ્વ. " else "Late ") else ""
                            Text(
                                text = "$titlePrefix${member.displayName(AppLanguage.GUJARATI)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            if (member.fullName.isNotBlank()) {
                                Text(
                                    text = member.fullName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            if (member.nickname.isNotBlank()) {
                                Text(
                                    text = "(${member.nickname})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                )
                            }
                            val heroLocation = formatDeduplicatedVillageLocation(
                                mainVillage = member.village,
                                currentLocation = member.currentLocation.ifBlank { member.city },
                                isGu = isGu
                            )
                            if (heroLocation.isNotBlank()) {
                                Row(
                                    modifier = Modifier.padding(top = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MapPinIcon(size = 14.dp, tint = LocationPinOnDarkAccent)
                                    Text(
                                        text = heroLocation,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.95f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HeaderPill("ID: $resolvedMemberCode")
                                HeaderPill(member.branchName.ifBlank { "મુખ્ય શાખા" })
                                HeaderPill(if (isGu) "પેઢી ${lineage.calculatedGeneration}" else "Gen ${lineage.calculatedGeneration}")
                                if (member.bloodGroup != "UNKNOWN") {
                                    HeaderPill("🩸 ${member.bloodGroup}")
                                }
                                if (age != null) {
                                    HeaderPill(
                                        if (member.isDeceased) {
                                            if (isGu) "વય (મૃત્યુ સમયે): $age વર્ષ" else "Age at death: $age yrs"
                                        } else {
                                            if (isGu) "ઉંમર: $age વર્ષ" else "Age: $age yrs"
                                        }
                                    )
                                }
                                HeaderPill(if (isGu) "પ્રોફાઇલ ${ContactAndExportHelpers.profileCompletionPercent(member)}%" else "Profile ${ContactAndExportHelpers.profileCompletionPercent(member)}%")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                dpPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "DP બદલો" else "Update DP")
                        }
                        FilledTonalButton(
                            onClick = { onOpenDigitalIdCard(member) },
                            modifier = Modifier.testTag("member_open_id_card_button")
                        ) {
                            Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "ડિજિટલ ID કાર્ડ" else "Digital ID")
                        }
                        if (member.profilePhotoUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onSaveMember(member.copy(profilePhotoUri = "")) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text(if (isGu) "DP દૂર કરો" else "Remove DP")
                            }
                        }
                    }
                }
            }
        }

        // Quick Contact Strip
        if (member.phone.isNotBlank() || member.whatsappNumber.isNotBlank() || member.email.isNotBlank()) {
            item {
                val actionPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (member.phone.isNotBlank()) {
                        Button(
                            onClick = { ContactAndExportHelpers.dialPhone(context, member.phone) },
                            contentPadding = actionPadding,
                            modifier = Modifier
                                .weight(0.86f)
                                .heightIn(min = 48.dp)
                                .testTag("member_profile_call_button")
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isGu) "કોલ" else "Call",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    val wa = member.whatsappNumber.ifBlank { member.phone }
                    if (wa.isNotBlank()) {
                        Button(
                            onClick = {
                                ContactAndExportHelpers.openWhatsApp(
                                    context,
                                    wa,
                                    if (isGu) "જય શ્રી કૃષ્ણ! બગલા પરિવાર એપમાંથી સંપર્ક." else "Namaste from Bagla Parivar app."
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B8A4B), contentColor = Color.White),
                            contentPadding = actionPadding,
                            modifier = Modifier
                                .weight(1.28f)
                                .heightIn(min = 48.dp)
                                .testTag("member_profile_whatsapp_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "WhatsApp",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (member.email.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${member.email}")))
                                }
                            },
                            contentPadding = actionPadding,
                            modifier = Modifier
                                .weight(0.94f)
                                .heightIn(min = 48.dp)
                                .testTag("member_profile_email_button")
                        ) {
                            Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Email",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 1. Personal Information
        item {
            ProfileSectionCard(
                title = if (isGu) "૧. વ્યક્તિગત માહિતી" else "1. Personal Information",
                icon = Icons.Outlined.Person
            ) {
                ProfileRow(
                    if (isGu) "પરિવાર ઓળખ ID" else "Member ID",
                    resolvedMemberCode,
                    highlightColor = MaterialTheme.colorScheme.primary
                )
                ProfileRow(if (isGu) "જાતિ" else "Gender", com.example.domain.displayOrDash(member.gender))
                ProfileRow(if (isGu) "જન્મ તારીખ" else "Date of Birth", com.example.domain.displayOrDash(member.birthDate))
                if (member.isDeceased) {
                    ProfileRow(
                        if (isGu) "મૃત્યુ તારીખ" else "Date of Death",
                        com.example.domain.displayOrDash(member.deathDate),
                        highlightColor = MaterialTheme.colorScheme.error
                    )
                }
                ProfileRow(
                    if (isGu) "ઉંમર" else "Age",
                    when {
                        age == null -> naText
                        member.isDeceased -> if (isGu) "$age વર્ષ (મૃત્યુ સમયે)" else "$age years (at death)"
                        else -> if (isGu) "$age વર્ષ" else "$age years"
                    }
                )
                ProfileRow(if (isGu) "બ્લડ ગ્રુપ" else "Blood Group", com.example.domain.displayOrDash(member.bloodGroup))
                ProfileRow(if (isGu) "વૈવાહિક સ્થિતિ" else "Marital Status", com.example.domain.displayOrDash(member.maritalStatus))
                if (member.anniversaryDate.isNotBlank()) {
                    ProfileRow(if (isGu) "લગ્ન તારીખ" else "Marriage Date", com.example.domain.displayOrDash(member.anniversaryDate))
                }
                ProfileRow(if (isGu) "પિતાનું નામ" else "Father's Name", com.example.domain.displayOrDash(father?.displayName(language) ?: member.fatherName))
                ProfileRow(if (isGu) "માતાનું નામ" else "Mother's Name", com.example.domain.displayOrDash(mother?.displayName(language) ?: member.motherName))
            }
        }

        // 2. Family Relationships (Clickable to open relative profile!)
        item {
            ProfileSectionCard(
                title = if (isGu) "૨. પરિવારના સંબંધો અને વંશાવળી" else "2. Family Relationships & Lineage",
                icon = Icons.Outlined.AccountTree
            ) {
                ProfileRow(if (isGu) "ઓટોમેટિક શાખા" else "Auto Branch", lineage.calculatedBranch)
                ProfileRow(if (isGu) "ઓટોમેટિક પેઢી" else "Auto Generation", "${lineage.calculatedGeneration}")
                Spacer(Modifier.height(6.dp))
                val parsedRel = remember(member.contributions) {
                    com.example.domain.MemberRelationshipNotes.parse(member.contributions)
                }
                val extRel = parsedRel.second
                val byId = remember(allMembers) { allMembers.associateBy { it.id } }
                val resolvedSiblings = remember(member.siblings, member.contributions) {
                    com.example.domain.MemberRelationshipNotes.resolveSiblings(member)
                }

                fun siblingRoleLabel(relation: String): String = when (relation) {
                    com.example.data.SiblingEntry.RELATION_ELDER_BROTHER -> if (isGu) "મોટો ભાઈ" else "Elder Brother"
                    com.example.data.SiblingEntry.RELATION_YOUNGER_BROTHER -> if (isGu) "નાનો ભાઈ" else "Younger Brother"
                    com.example.data.SiblingEntry.RELATION_ELDER_SISTER -> if (isGu) "મોટી બહેન" else "Elder Sister"
                    com.example.data.SiblingEntry.RELATION_YOUNGER_SISTER -> if (isGu) "નાની બહેન" else "Younger Sister"
                    else -> if (isGu) "ભાઈ / બહેન" else "Sibling"
                }

                val linkedSiblings = remember(resolvedSiblings, byId) {
                    resolvedSiblings.mapNotNull { entry ->
                        val linked = entry.memberId.takeIf { it.isNotBlank() }?.let { byId[it] }
                        linked?.let { entry to it }
                    }
                }
                val manualSiblings = remember(resolvedSiblings, byId) {
                    resolvedSiblings.filter { entry ->
                        val linked = entry.memberId.takeIf { it.isNotBlank() }?.let { byId[it] }
                        linked == null && entry.name.isNotBlank()
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    father?.let {
                        RelativeChip(
                            label = "${if (isGu) "પિતા" else "Father"}: ${it.displayName(language)}",
                            onClick = { onOpenMember(it.id) }
                        )
                    }
                    mother?.let {
                        RelativeChip(
                            label = "${if (isGu) "માતા" else "Mother"}: ${it.displayName(language)}",
                            onClick = { onOpenMember(it.id) }
                        )
                    }
                    spouse?.let {
                        RelativeChip(
                            label = "${if (isGu) "જીવનસાથી" else "Spouse"}: ${it.displayName(language)}",
                            onClick = { onOpenMember(it.id) }
                        )
                    }
                    linkedSiblings.forEach { (entry, sibMember) ->
                        RelativeChip(
                            label = "${siblingRoleLabel(entry.relation)}: ${sibMember.displayName(language)}",
                            onClick = { onOpenMember(sibMember.id) }
                        )
                    }
                    val explicitSiblingIds = linkedSiblings.map { it.second.id }.toSet()
                    lineage.siblings.filter { it.id !in explicitSiblingIds }.forEach { sib ->
                        val role = if (sib.gender == "FEMALE") (if (isGu) "બહેન" else "Sister") else (if (isGu) "ભાઈ" else "Brother")
                        RelativeChip(
                            label = "$role: ${sib.displayName(language)}",
                            onClick = { onOpenMember(sib.id) }
                        )
                    }
                    lineage.children.forEach { child ->
                        val role = if (child.gender == "FEMALE") (if (isGu) "પુત્રી" else "Daughter") else (if (isGu) "પુત્ર" else "Son")
                        RelativeChip(
                            label = "$role: ${child.displayName(language)}",
                            onClick = { onOpenMember(child.id) }
                        )
                    }
                }
                if (spouse == null && extRel.spouseManualName.isNotBlank()) {
                    ProfileRow(if (isGu) "જીવનસાથી" else "Spouse", extRel.spouseManualName)
                }
                manualSiblings.forEach { entry ->
                    ProfileRow(siblingRoleLabel(entry.relation), entry.name)
                }
                val hasAnyRel = father != null || mother != null || spouse != null ||
                    lineage.siblings.isNotEmpty() || lineage.children.isNotEmpty() ||
                    resolvedSiblings.isNotEmpty() || extRel.spouseManualName.isNotBlank() ||
                    member.fatherName.isNotBlank() || member.motherName.isNotBlank()
                if (!hasAnyRel) {
                    Text(
                        text = if (isGu) "હજી કોઈ સંબંધ લિંક નથી. Edit પ્રોફાઇલમાંથી પિતા/માતા/જીવનસાથી/ભાઈ-બેન પસંદ કરો." else "No linked relatives yet. Edit profile to link father/mother/spouse/siblings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Address & Location
        item {
            ProfileSectionCard(
                title = if (isGu) "૩. સરનામું અને સ્થાન" else "3. Address & Location",
                icon = Icons.Outlined.Home
            ) {
                val mergedVillageCity = listOf(member.village.trim(), member.city.trim())
                    .filter { it.isNotBlank() }
                    .distinctBy { it.lowercase() }
                    .joinToString(", ")
                LocationProfileRow(
                    if (isGu) "ગામ / શહેર" else "Village / City",
                    com.example.domain.displayOrDash(mergedVillageCity),
                    showPin = mergedVillageCity.isNotBlank()
                )
                ProfileRow(if (isGu) "તાલુકો" else "Taluka", com.example.domain.displayOrDash(member.taluka))
                ProfileRow(if (isGu) "જિલ્લો" else "District", com.example.domain.displayOrDash(member.district))
                ProfileRow(if (isGu) "રાજ્ય / દેશ" else "State / Country", com.example.domain.displayOrDash(listOf(member.state, member.country).filter { it.isNotBlank() }.joinToString(", ")))
                if (member.pinCode.isNotBlank()) ProfileRow(if (isGu) "પિન કોડ" else "PIN Code", com.example.domain.displayOrDash(member.pinCode))
                LocationProfileRow(if (isGu) "હાલનું સ્થળ" else "Current Location", com.example.domain.displayOrDash(member.currentLocation), showPin = member.currentLocation.isNotBlank())
                ProfileRow(if (isGu) "કાયમી સરનામું" else "Permanent Address", com.example.domain.displayOrDash(member.permanentAddress.ifBlank { member.address }))
                if (member.currentAddress.isNotBlank()) {
                    ProfileRow(if (isGu) "હાલનું સરનામું" else "Current Address", com.example.domain.displayOrDash(member.currentAddress))
                }
            }
        }

        // 4. Contact Details
        item {
            ProfileSectionCard(
                title = if (isGu) "૪. સંપર્ક વિગતો" else "4. Contact Details",
                icon = Icons.Outlined.Call
            ) {
                ProfileRow(if (isGu) "મુખ્ય મોબાઇલ" else "Primary Mobile", com.example.domain.displayOrDash(member.phone))
                if (member.secondaryPhone.isNotBlank()) {
                    ProfileRow(if (isGu) "બીજો મોબાઇલ" else "Secondary Mobile", com.example.domain.displayOrDash(member.secondaryPhone))
                }
                ProfileRow("WhatsApp", com.example.domain.displayOrDash(member.whatsappNumber))
                ProfileRow("Email", com.example.domain.displayOrDash(member.email))
            }
        }

        // 5 & 6. Education, Occupation & Business
        item {
            ProfileSectionCard(
                title = if (isGu) "૫–૬. શિક્ષણ, વ્યવસાય અને બિઝનેસ" else "5–6. Education, Occupation & Business",
                icon = Icons.Outlined.WorkOutline
            ) {
                ProfileRow(if (isGu) "શિક્ષણ" else "Education", com.example.domain.displayOrDash(member.education))
                ProfileRow(if (isGu) "વ્યવસાય / નોકરી" else "Occupation", com.example.domain.displayOrDash(member.profession))
                ProfileRow(if (isGu) "બિઝનેસ વિગત" else "Business Details", com.example.domain.displayOrDash(member.businessName))
            }
        }

        // 7. Social Media
        item {
            val socials = listOfNotNull(
                member.instagramId.takeIf { it.isNotBlank() }?.let { "Instagram" to it },
                member.facebookUrl.takeIf { it.isNotBlank() }?.let { "Facebook" to it },
                member.youtubeUrl.takeIf { it.isNotBlank() }?.let { "YouTube" to it },
                member.linkedinUrl.takeIf { it.isNotBlank() }?.let { "LinkedIn" to it },
                member.twitterUrl.takeIf { it.isNotBlank() }?.let { "X (Twitter)" to it },
                member.telegramUsername.takeIf { it.isNotBlank() }?.let { "Telegram" to it },
                member.otherSocialLinks.takeIf { it.isNotBlank() }?.let { (if (isGu) "અન્ય" else "Other") to it }
            )
            ProfileSectionCard(
                title = if (isGu) "૭. સોશિયલ મીડિયા" else "7. Social Media",
                icon = Icons.Outlined.Public
            ) {
                if (socials.isEmpty()) {
                    Text(naText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        socials.forEach { (platform, handle) ->
                            AssistChip(
                                onClick = {
                                    val url = when (platform) {
                                        "Instagram" -> "https://instagram.com/${handle.removePrefix("@")}"
                                        "Telegram" -> "https://t.me/${handle.removePrefix("@")}"
                                        else -> handle
                                    }
                                    openExternalUrl(url)
                                },
                                label = { Text("$platform: $handle") }
                            )
                        }
                    }
                }
            }
        }

        // 8. Individual Photographs Gallery
        item {
            ProfileSectionCard(
                title = if (isGu) "૮. વ્યક્તિગત ફોટો ગેલેરી (${member.galleryUris.size})" else "8. Personal Photo Gallery (${member.galleryUris.size})",
                icon = Icons.Outlined.AddPhotoAlternate
            ) {
                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("add_member_gallery_photo_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGu) "નવો ફોટો ઉમેરો" else "Add Photo to Profile")
                }
                Spacer(Modifier.height(8.dp))
                if (member.galleryUris.isEmpty()) {
                    Text(
                        text = if (isGu) "હજી કોઈ ફોટો અપલોડ કરેલ નથી." else "No photos uploaded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(member.galleryUris) { uriStr ->
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                AsyncImage(
                                    model = uriStr,
                                    contentDescription = "Member Photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = {
                                        onSaveMember(member.copy(galleryUris = member.galleryUris - uriStr))
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete Photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Important Events & Milestones
        item {
            ProfileSectionCard(
                title = if (isGu) "૯. મહત્વપૂર્ણ તારીખો અને પ્રસંગો" else "9. Important Events & Dates",
                icon = Icons.Outlined.Cake
            ) {
                if (!member.isDeceased && member.birthDate.isNotBlank()) {
                    val days = FamilyInsightsHelper.daysUntilNextAnnualDate(member.birthDate)
                    ProfileRow(
                        if (isGu) "જન્મદિવસ" else "Birthday",
                        "${member.birthDate}" + (if (days != null) (if (isGu) " ($days દિવસ બાકી)" else " ($days days left)") else "")
                    )
                }
                if (member.anniversaryDate.isNotBlank()) {
                    val days = FamilyInsightsHelper.daysUntilNextAnnualDate(member.anniversaryDate)
                    ProfileRow(
                        if (isGu) "લગ્ન વર્ષગાંઠ" else "Marriage Anniversary",
                        "${member.anniversaryDate}" + (if (days != null) (if (isGu) " ($days દિવસ બાકી)" else " ($days days left)") else "")
                    )
                }
                if (member.isDeceased) {
                    val days = FamilyInsightsHelper.daysUntilNextAnnualDate(member.deathDate)
                    ProfileRow(
                        if (isGu) "પુણ્યતિથિ" else "Death Anniversary",
                        "${member.deathDate}" + (if (days != null) (if (isGu) " ($days દિવસ બાકી)" else " ($days days left)") else ""),
                        highlightColor = MaterialTheme.colorScheme.error
                    )
                }
                if (member.birthDate.isBlank() && member.anniversaryDate.isBlank() && member.deathDate.isBlank()) {
                    Text(naText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // 10. Contributions & Health Notes
        item {
            ProfileSectionCard(
                title = if (isGu) "૧૦. પરિવાર યોગદાન અને આરોગ્ય નોંધ" else "10. Family Contributions & Health Notes",
                icon = Icons.Outlined.FavoriteBorder
            ) {
                val plainContributions = com.example.domain.MemberRelationshipNotes.extractPlainContributions(member.contributions)
                ProfileRow(if (isGu) "પરિવાર યોગદાન" else "Contributions", com.example.domain.displayOrDash(plainContributions))
                ProfileRow(if (isGu) "આરોગ્ય નોંધ" else "Health Notes", com.example.domain.displayOrDash(member.healthNotes))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (isGu) "સભ્ય દૂર કરશો?" else "Delete Member?") },
            text = {
                Text(
                    if (isGu) {
                        "શું તમે ખરેખર '${member.displayName(language)}' ની પ્રોફાઇલ દૂર કરવા માંગો છો?"
                    } else {
                        "Are you sure you want to delete '${member.displayName(language)}'?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete(member.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "દૂર કરો" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun HeaderPill(text: String) {
    Surface(
        color = Color.White.copy(alpha = 0.2f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun RelativeChip(label: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
    )
}

@Composable
private fun ProfileSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun ProfileRow(
    label: String,
    value: String,
    highlightColor: Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun LocationProfileRow(
    label: String,
    value: String,
    showPin: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Row(
            modifier = Modifier.weight(0.58f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showPin) {
                MapPinIcon(size = 14.dp, tint = LocationPinAccentColor)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
