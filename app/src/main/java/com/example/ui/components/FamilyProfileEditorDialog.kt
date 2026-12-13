package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.FamilyHierarchyHelper

/**
 * Upgraded Family Profile Editor supporting:
 * 1. Level 2 Main Branch vs Level 3 Independent Sub-Family Profile
 * 2. Exact Ancestor Connection Toggle:
 *    - "🔗 મુખ્ય વંશવૃક્ષ સાથે જોડાયેલ છે" (Select Parent Ancestor + Main Branch + Household Head)
 *    - "🌿 મૂળ વડવા હાલ અજ્ઞાત છે (સ્વતંત્ર શાખા)" (Unlinked Village Branch + "📝 જૂની માહિતી / સંકેત" note field)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyProfileEditorDialog(
    initial: FamilyProfile?,
    allProfiles: List<FamilyProfile>,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    presetMainBranchName: String = "",
    presetParentProfileId: String = "",
    presetUnlinked: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (FamilyProfile) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current

    var profileLevel by remember {
        mutableStateOf(
            initial?.profileLevel
                ?: if (presetMainBranchName.isNotBlank() || presetParentProfileId.isNotBlank()) {
                    FamilyProfile.PROFILE_LEVEL_SUB_FAMILY
                } else {
                    FamilyProfile.PROFILE_LEVEL_SUB_FAMILY
                }
        )
    }
    var linkStatus by remember {
        mutableStateOf(
            initial?.linkStatus
                ?: if (presetUnlinked) FamilyProfile.LINK_STATUS_UNLINKED else FamilyProfile.LINK_STATUS_LINKED
        )
    }
    var mainBranchName by remember {
        mutableStateOf(initial?.mainBranchName.orEmpty().ifBlank { presetMainBranchName })
    }
    var parentProfileId by remember {
        mutableStateOf(initial?.parentProfileId.orEmpty().ifBlank { presetParentProfileId })
    }
    var parentAncestorMemberId by remember { mutableStateOf(initial?.parentAncestorMemberId.orEmpty()) }
    var parentAncestorName by remember { mutableStateOf(initial?.parentAncestorName.orEmpty()) }
    var headMemberId by remember { mutableStateOf(initial?.headMemberId.orEmpty()) }
    var headMemberName by remember { mutableStateOf(initial?.headMemberName.orEmpty()) }
    var ancestorClues by remember { mutableStateOf(initial?.ancestorClues.orEmpty()) }

    var gujaratiFamilyName by remember { mutableStateOf(initial?.gujaratiFamilyName.orEmpty()) }
    var familyName by remember { mutableStateOf(initial?.familyName.orEmpty()) }
    var profilePinCode by remember { mutableStateOf("") }
    var mainVillage by remember { mutableStateOf(initial?.mainVillage.orEmpty()) }
    var currentLocation by remember { mutableStateOf(initial?.currentLocation.orEmpty()) }
    var introduction by remember { mutableStateOf(initial?.introduction.orEmpty()) }
    var history by remember { mutableStateOf(initial?.history.orEmpty()) }
    var achievements by remember { mutableStateOf(initial?.achievements.orEmpty()) }
    var contactInfo by remember { mutableStateOf(initial?.contactInfo.orEmpty()) }
    var branchDetails by remember { mutableStateOf(initial?.branchDetails.orEmpty()) }
    var logoUri by remember { mutableStateOf(initial?.logoUri.orEmpty()) }
    var coverPhotoUri by remember { mutableStateOf(initial?.coverPhotoUri.orEmpty()) }
    var galleryUris by remember { mutableStateOf(initial?.galleryUris.orEmpty()) }

    var ancestorDropdownExpanded by remember { mutableStateOf(false) }
    var headDropdownExpanded by remember { mutableStateOf(false) }

    val existingMainBranches = remember(allMembers, allProfiles) {
        FamilyHierarchyHelper.extractMainBranchNames(allMembers, allProfiles)
    }
    val sortedMembers = remember(allMembers, language) {
        allMembers.sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.displayName(language) })
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            logoUri = uri.toString()
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            coverPhotoUri = uri.toString()
        }
    }
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            galleryUris = (galleryUris + uri.toString()).distinct().take(30)
        }
    }

    val isUnlinked = linkStatus == FamilyProfile.LINK_STATUS_UNLINKED

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isGu) "નવી પરિવાર / શાખા પ્રોફાઇલ" else "New Family / Branch Profile"
                } else {
                    if (isGu) "પરિવાર પ્રોફાઇલ સુધારો" else "Edit Family Profile"
                },
                fontWeight = FontWeight.ExtraBold,
                color = BotanicalDeepText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Permanent Family ID / Sub-ID banner
                Surface(
                    color = BotanicalSageTint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BotanicalSageBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (!initial?.familyCode.isNullOrBlank()) {
                            val subPart = initial?.subFamilyCode?.takeIf { it.isNotBlank() && it != initial.familyCode }
                                ?.let { " • Sub-ID: $it" }.orEmpty()
                            if (isGu) "🪪 Family ID: ${initial?.familyCode}$subPart (કાયમી)"
                            else "🪪 Family ID: ${initial?.familyCode}$subPart (Permanent)"
                        } else {
                            if (isGu) "🪪 નવો કાયમી Family ID (BF-XXXX) અને ઉપ-પરિવાર ID સેવ કરતાં જ ફાળવાશે."
                            else "🪪 Permanent Family ID (BF-XXXX) & Sub-ID will be assigned on save."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BotanicalSageGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                // 1. Ancestor Connection Toggle (Exact required labels)
                Text(
                    text = if (isGu) "વંશવૃક્ષ જોડાણ સ્થિતિ" else "Master Tree Link Status",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = BotanicalDeepText
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConnectionOptionCard(
                        title = if (isGu) "🔗 મુખ્ય વંશવૃક્ષ સાથે જોડાયેલ છે" else "🔗 Linked to Master Tree",
                        subtitle = if (isGu) "હાલના વંશવૃક્ષમાંથી વડવા અને મુખ્ય શાખા પસંદ કરો" else "Select existing parent ancestor & main branch",
                        selected = !isUnlinked,
                        accentColor = BotanicalSageGreen,
                        selectedBg = BotanicalSageTint,
                        onClick = { linkStatus = FamilyProfile.LINK_STATUS_LINKED },
                        modifier = Modifier.testTag("profile_link_status_linked")
                    )
                    ConnectionOptionCard(
                        title = if (isGu) "🌿 મૂળ વડવા હાલ અજ્ઞાત છે (સ્વતંત્ર શાખા)" else "🌿 Ancestor Unknown (Independent Branch)",
                        subtitle = if (isGu) "અન્ય ગામ (દા.ત. દૈયપ) માટે — પાછળથી વડવા સાથે જોડી શકાશે" else "For other villages (e.g., Daiyap) — merge into master tree later",
                        selected = isUnlinked,
                        accentColor = DiscoveryAmberText,
                        selectedBg = DiscoveryAmberBg,
                        onClick = { linkStatus = FamilyProfile.LINK_STATUS_UNLINKED },
                        modifier = Modifier.testTag("profile_link_status_unlinked")
                    )
                }

                // 2. Hierarchy Level (Level 2 Main Branch vs Level 3 Sub-Family) when Linked
                if (!isUnlinked) {
                    Text(
                        text = if (isGu) "પ્રોફાઇલ સ્તર પસંદ કરો" else "Hierarchy Level",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BotanicalDeepText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = profileLevel == FamilyProfile.PROFILE_LEVEL_SUB_FAMILY,
                            onClick = { profileLevel = FamilyProfile.PROFILE_LEVEL_SUB_FAMILY },
                            label = {
                                Text(
                                    if (isGu) "🏠 ઉપ-પરિવાર" else "🏠 Sub-Family",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BotanicalSageTint,
                                selectedLabelColor = BotanicalSageGreen
                            ),
                            modifier = Modifier.weight(1f).testTag("profile_level_sub_family")
                        )
                        FilterChip(
                            selected = profileLevel == FamilyProfile.PROFILE_LEVEL_MAIN_BRANCH,
                            onClick = { profileLevel = FamilyProfile.PROFILE_LEVEL_MAIN_BRANCH },
                            label = {
                                Text(
                                    if (isGu) "🌿 મુખ્ય શાખા" else "🌿 Main Branch",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BotanicalSageTint,
                                selectedLabelColor = BotanicalSageGreen
                            ),
                            modifier = Modifier.weight(1f).testTag("profile_level_main_branch")
                        )
                    }

                    // Main Branch Name + Quick chips of existing main branches
                    OutlinedTextField(
                        value = mainBranchName,
                        onValueChange = { mainBranchName = it },
                        label = {
                            Text(
                                if (isGu) "મુખ્ય શાખા (દા.ત. ગોવદાભાઈ શાખા)"
                                else "Main Branch (e.g. Govdabhai Branch)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_main_branch_input")
                    )

                    if (existingMainBranches.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(existingMainBranches.take(8)) { br ->
                                val isChosen = mainBranchName.equals(br, ignoreCase = true)
                                FilterChip(
                                    selected = isChosen,
                                    onClick = {
                                        mainBranchName = br
                                        val matchingMain = allProfiles.firstOrNull {
                                            it.isMainBranchProfile() &&
                                                it.resolvedMainBranchName().equals(br, ignoreCase = true)
                                        }
                                        if (matchingMain != null && profileLevel == FamilyProfile.PROFILE_LEVEL_SUB_FAMILY) {
                                            parentProfileId = matchingMain.id
                                        }
                                    },
                                    label = { Text(br, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) }
                                )
                            }
                        }
                    }

                    // Parent Ancestor Picker from Master Tree
                    if (sortedMembers.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = ancestorDropdownExpanded,
                            onExpandedChange = { ancestorDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = parentAncestorName.ifBlank {
                                    if (isGu) "મુખ્ય વંશવૃક્ષમાંથી વડવા પસંદ કરો (વૈકલ્પિક)" else "Select Parent Ancestor (Optional)"
                                },
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(if (isGu) "🔗 જોડાયેલ વડવા / પૂર્વજ" else "🔗 Parent Ancestor") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ancestorDropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("profile_parent_ancestor_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = ancestorDropdownExpanded,
                                onDismissRequest = { ancestorDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isGu) "— કોઈ નહીં —" else "— None —") },
                                    onClick = {
                                        parentAncestorMemberId = ""
                                        parentAncestorName = ""
                                        ancestorDropdownExpanded = false
                                    }
                                )
                                sortedMembers.take(40).forEach { m ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${m.respectfulDisplayName(language)} (${m.branchName.ifBlank { "પેઢી ${m.generation}" }})",
                                                fontSize = 13.sp
                                            )
                                        },
                                        onClick = {
                                            parentAncestorMemberId = m.id
                                            parentAncestorName = m.respectfulDisplayName(language)
                                            if (mainBranchName.isBlank() && m.branchName.isNotBlank()) {
                                                mainBranchName = m.branchName
                                            }
                                            ancestorDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Unlinked Village Branch Oral History Clues ("📝 જૂની માહિતી / સંકેત")
                    OutlinedTextField(
                        value = ancestorClues,
                        onValueChange = { ancestorClues = it },
                        label = { Text(if (isGu) "📝 જૂની માહિતી / સંકેત (વડીલોના સંદર્ભ)" else "📝 Oral History Clues / Ancestor Notes") },
                        placeholder = {
                            Text(
                                if (isGu) "દા.ત. દૈયપ ગામની શાખા — વડીલો મુજબ ૩ પેઢી પહેલા રાણેસરીથી સ્થળાંતર થયેલ..."
                                else "E.g., Elders recall migrating from Ranesari 3 generations ago..."
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_ancestor_clues_input")
                    )
                }

                // Household / Sub-Family Head Picker (links exact sub-family members automatically!)
                if (sortedMembers.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = headDropdownExpanded,
                        onExpandedChange = { headDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = headMemberName.ifBlank {
                                if (isGu) "કુટુંબના મોભી પસંદ કરો (સભ્ય યાદી આપમેળે જોડાશે)" else "Select Household Head (Auto-links members)"
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isGu) "👤 કુટુંબના વડીલ / મોભી" else "👤 Family / Sub-Family Head") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = headDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("profile_head_member_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = headDropdownExpanded,
                            onDismissRequest = { headDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isGu) "— કોઈ નહીં —" else "— None —") },
                                onClick = {
                                    headMemberId = ""
                                    headMemberName = ""
                                    headDropdownExpanded = false
                                }
                            )
                            sortedMembers.take(40).forEach { m ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${m.respectfulDisplayName(language)} • ${m.village.ifBlank { m.branchName }}",
                                            fontSize = 13.sp
                                        )
                                    },
                                    onClick = {
                                        headMemberId = m.id
                                        headMemberName = m.respectfulDisplayName(language)
                                        if (mainVillage.isBlank() && m.village.isNotBlank()) {
                                            mainVillage = m.village
                                        }
                                        if (!isUnlinked && mainBranchName.isBlank() && m.branchName.isNotBlank()) {
                                            mainBranchName = m.branchName
                                        }
                                        headDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Photos
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isGu) "લોગો પસંદ કરો" else "Pick Logo", fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isGu) "કવર ફોટો" else "Cover Photo", fontSize = 12.5.sp)
                    }
                }

                OutlinedTextField(
                    value = gujaratiFamilyName,
                    onValueChange = { gujaratiFamilyName = it },
                    label = { Text(if (isGu) "પરિવાર / શાખાનું ગુજરાતી નામ *" else "Gujarati Family Name *") },
                    placeholder = {
                        Text(
                            when {
                                isUnlinked -> "દૈયપ બગલા પરિવાર શાખા"
                                profileLevel == FamilyProfile.PROFILE_LEVEL_MAIN_BRANCH -> "ગોવદાભાઈ શાખા"
                                else -> "જગશીભાઈ ગોવદાભાઈ પરિવાર"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_gujarati_name_input")
                )
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    label = { Text(if (isGu) "અંગ્રેજી નામ" else "English Family Name *") },
                    placeholder = {
                        Text(
                            when {
                                isUnlinked -> "Daiyap Bagla Parivar Branch"
                                profileLevel == FamilyProfile.PROFILE_LEVEL_MAIN_BRANCH -> "Govdabhai Branch"
                                else -> "Jagshibhai Govdabhai Family"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_english_name_input")
                )

                PinCodeAutoFillField(
                    pinCode = profilePinCode,
                    onPinCodeChange = { profilePinCode = it },
                    language = language,
                    showNativeVsCurrentToggle = false,
                    testTagPrefix = "family_profile_pincode",
                    onAddressAutoFilled = { res ->
                        val firstOffice = res.postOffices.firstOrNull()?.name.orEmpty()
                        if (mainVillage.isBlank() && firstOffice.isNotBlank()) {
                            mainVillage = firstOffice
                        }
                        if (currentLocation.isBlank() && res.district.isNotBlank()) {
                            currentLocation = "${res.district}, ${res.state}"
                        }
                    },
                    onPostOfficeSelected = { postOffice, _ ->
                        if (postOffice.name.isNotBlank()) mainVillage = postOffice.name
                    }
                )

                OutlinedTextField(
                    value = mainVillage,
                    onValueChange = { mainVillage = it },
                    label = { Text(if (isGu) "મૂળ ગામ (દા.ત. રાણેસરી, દૈયપ)" else "Main Village (e.g. Ranesari, Daiyap)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_main_village_input")
                )
                OutlinedTextField(
                    value = currentLocation,
                    onValueChange = { currentLocation = it },
                    label = { Text(if (isGu) "હાલનું મુખ્ય સ્થળ" else "Current Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = introduction,
                    onValueChange = { introduction = it },
                    label = { Text(if (isGu) "પરિવાર પરિચય" else "Family Introduction") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = history,
                    onValueChange = { history = it },
                    label = { Text(if (isGu) "પરિવારનો ઇતિહાસ" else "Family History") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = achievements,
                    onValueChange = { achievements = it },
                    label = { Text(if (isGu) "પરિવારની સિદ્ધિઓ" else "Family Achievements") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = branchDetails,
                    onValueChange = { branchDetails = it },
                    label = { Text(if (isGu) "શાખાની વધારાની વિગતો" else "Additional Branch Details") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactInfo,
                    onValueChange = { contactInfo = it },
                    label = { Text(if (isGu) "સંપર્ક માહિતી" else "Contact Info") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGu) "ગેલેરી ફોટો ઉમેરો (${galleryUris.size})" else "Add Gallery Photo (${galleryUris.size})")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = familyName.trim().ifBlank { gujaratiFamilyName.trim() }
                    if (safeName.isNotEmpty()) {
                        val effectiveMainBranch = if (isUnlinked) {
                            mainBranchName.trim().ifBlank { gujaratiFamilyName.trim().ifBlank { safeName } }
                        } else {
                            mainBranchName.trim().ifBlank {
                                if (profileLevel == FamilyProfile.PROFILE_LEVEL_MAIN_BRANCH) {
                                    gujaratiFamilyName.trim().ifBlank { safeName }
                                } else ""
                            }
                        }
                        onSave(
                            FamilyProfile(
                                id = initial?.id.orEmpty(),
                                familyCode = initial?.familyCode.orEmpty(),
                                familyName = safeName,
                                gujaratiFamilyName = gujaratiFamilyName.trim(),
                                logoUri = logoUri,
                                coverPhotoUri = coverPhotoUri,
                                introduction = introduction.trim(),
                                mainVillage = mainVillage.trim(),
                                currentLocation = currentLocation.trim(),
                                history = history.trim(),
                                achievements = achievements.trim(),
                                contactInfo = contactInfo.trim(),
                                branchDetails = branchDetails.trim(),
                                galleryUris = galleryUris,
                                profileLevel = if (isUnlinked) FamilyProfile.PROFILE_LEVEL_MAIN_BRANCH else profileLevel,
                                mainBranchName = effectiveMainBranch,
                                parentProfileId = if (isUnlinked || profileLevel == FamilyProfile.PROFILE_LEVEL_MAIN_BRANCH) "" else parentProfileId,
                                subFamilyCode = initial?.subFamilyCode.orEmpty(),
                                linkStatus = linkStatus,
                                parentAncestorMemberId = if (isUnlinked) "" else parentAncestorMemberId,
                                parentAncestorName = if (isUnlinked) "" else parentAncestorName,
                                headMemberId = headMemberId,
                                headMemberName = headMemberName,
                                ancestorClues = ancestorClues.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BotanicalSageGreen, contentColor = Color.White),
                modifier = Modifier.testTag("save_family_profile_btn")
            ) {
                Text(if (isGu) "સેવ કરો" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

@Composable
private fun ConnectionOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accentColor: Color,
    selectedBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedBg else BotanicalParchmentBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else BotanicalWarmBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) accentColor else BotanicalDeepText
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = BotanicalMossMuted
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
