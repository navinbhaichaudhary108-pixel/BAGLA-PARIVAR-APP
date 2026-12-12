package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.ui.components.LocationPinOnDarkAccent
import com.example.ui.components.MapPinIcon
import com.example.ui.components.PinCodeAutoFillField
import com.example.ui.components.formatDeduplicatedVillageLocation

/**
 * Dedicated Complete Family Profile System.
 * Allows creating, viewing, and editing Family & Branch Profiles with Logo, Cover Photo,
 * Introduction, Main Village, History, Achievements, Contact, Gallery, and linked Members.
 */
@Composable
fun FamilyProfileScreen(
    profiles: List<FamilyProfile>,
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    language: AppLanguage,
    onBack: () -> Unit,
    onSaveProfile: (FamilyProfile, () -> Unit) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onOpenMember: (String) -> Unit
) {
    BackHandler { onBack() }

    val isGu = language == AppLanguage.GUJARATI
    var editingProfile by remember { mutableStateOf<FamilyProfile?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProfile = null
                    showCreateDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_family_profile_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Family Profile")
            }
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("family_profile_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "પરિવાર પ્રોફાઇલ અને વારસો" else "Family Profiles & Heritage",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (profiles.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (isGu) "હજી કોઈ પરિવાર પ્રોફાઇલ બનાવેલ નથી" else "No Family Profiles Yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isGu) {
                                    "તમારા પરિવાર કે શાખાનો ઇતિહાસ, મૂળ ગામ, સિદ્ધિઓ, કવર ફોટો અને ફોટો ગેલેરી ઉમેરવા '+' બટન દબાવો."
                                } else {
                                    "Tap '+' to create a dedicated profile with family history, village, achievements, cover photo, and gallery."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    editingProfile = null
                                    showCreateDialog = true
                                }
                            ) {
                                Text(if (isGu) "પ્રથમ પરિવાર પ્રોફાઇલ બનાવો" else "Create First Family Profile")
                            }
                        }
                    }
                }
            } else {
                items(profiles, key = { it.id }) { profile ->
                    FamilyProfileCard(
                        profile = profile,
                        members = members,
                        eventsCount = events.size,
                        language = language,
                        onEdit = {
                            editingProfile = profile
                            showCreateDialog = true
                        },
                        onDelete = { onDeleteProfile(profile.id) },
                        onOpenMember = onOpenMember
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog) {
        FamilyProfileEditorDialog(
            initial = editingProfile,
            language = language,
            onDismiss = { showCreateDialog = false },
            onSave = { updated ->
                onSaveProfile(updated) { showCreateDialog = false }
            }
        )
    }
}

@Composable
private fun FamilyProfileCard(
    profile: FamilyProfile,
    members: List<FamilyMember>,
    eventsCount: Int,
    language: AppLanguage,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenMember: (String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var confirmDelete by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cover Banner + Logo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                        )
                    )
            ) {
                if (profile.coverPhotoUri.isNotBlank()) {
                    AsyncImage(
                        model = profile.coverPhotoUri,
                        contentDescription = "Family Cover Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                    )
                }

                if (profile.familyCode.isNotBlank()) {
                    androidx.compose.material3.Surface(
                        color = Color(0xFF4A0E17).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(999.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE8C868)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Family ID: ${profile.familyCode}",
                            color = Color(0xFFF6DE96),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Family Profile", tint = Color.White)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Family Profile", tint = Color.White)
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.logoUri.isNotBlank()) {
                            AsyncImage(
                                model = profile.logoUri,
                                contentDescription = "Family Logo",
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = profile.displayTitle(language),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        val cleanLocation = formatDeduplicatedVillageLocation(
                            mainVillage = profile.mainVillage,
                            currentLocation = profile.currentLocation,
                            isGu = isGu
                        )
                        if (cleanLocation.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MapPinIcon(
                                    size = 15.dp,
                                    tint = LocationPinOnDarkAccent
                                )
                                Text(
                                    text = cleanLocation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.95f)
                                )
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (profile.introduction.isNotBlank()) {
                    Text(
                        text = profile.introduction,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (profile.history.isNotBlank()) {
                    Text(
                        text = if (isGu) "પરિવારનો ઇતિહાસ:" else "Family History:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(profile.history, style = MaterialTheme.typography.bodySmall)
                }
                if (profile.achievements.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.StarOutline, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "સિદ્ધિઓ:" else "Achievements:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(profile.achievements, style = MaterialTheme.typography.bodySmall)
                }
                if (profile.branchDetails.isNotBlank()) {
                    Text(
                        text = "${if (isGu) "શાખા વિગત" else "Branch Details"}: ${profile.branchDetails}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (profile.contactInfo.isNotBlank()) {
                    Text(
                        text = "${if (isGu) "સંપર્ક" else "Contact"}: ${profile.contactInfo}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Quick Stats + Linked Members
                Text(
                    text = if (isGu) {
                        "નોંધાયેલ સભ્યો: ${members.size} • પરિવાર પ્રસંગો: $eventsCount"
                    } else {
                        "Registered Members: ${members.size} • Family Events: $eventsCount"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (members.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(members.take(12), key = { it.id }) { m ->
                            AssistChip(
                                onClick = { onOpenMember(m.id) },
                                label = { Text(m.displayName(language)) }
                            )
                        }
                    }
                }

                if (profile.galleryUris.isNotEmpty()) {
                    Text(
                        text = if (isGu) "પરિવાર ફોટો ગેલેરી (${profile.galleryUris.size})" else "Family Gallery (${profile.galleryUris.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(profile.galleryUris) { uriStr ->
                            AsyncImage(
                                model = uriStr,
                                contentDescription = "Family Photo",
                                modifier = Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (isGu) "પરિવાર પ્રોફાઇલ દૂર કરશો?" else "Delete Family Profile?") },
            text = { Text(profile.displayTitle(language)) },
            confirmButton = {
                Button(onClick = { confirmDelete = false; onDelete() }) {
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
private fun FamilyProfileEditorDialog(
    initial: FamilyProfile?,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (FamilyProfile) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current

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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) {
                    if (isGu) "નવી પરિવાર પ્રોફાઇલ" else "New Family Profile"
                } else {
                    if (isGu) "પરિવાર પ્રોફાઇલ સુધારો" else "Edit Family Profile"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (!initial?.familyCode.isNullOrBlank()) {
                            if (isGu) "🪪 Family ID: ${initial?.familyCode} (કાયમી • ક્યારેય બદલાશે નહીં)"
                            else "🪪 Family ID: ${initial?.familyCode} (Permanent • Immutable)"
                        } else {
                            if (isGu) "🪪 નવો કાયમી Family ID (BF-XXXX) સેવ કરતી વખતે આપમેળે ફાળવાશે."
                            else "🪪 Permanent Family ID (BF-XXXX) will be assigned automatically on save."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isGu) "લોગો પસંદ કરો" else "Pick Logo")
                    }
                    OutlinedButton(
                        onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isGu) "કવર ફોટો" else "Cover Photo")
                    }
                }
                OutlinedTextField(
                    value = gujaratiFamilyName,
                    onValueChange = { gujaratiFamilyName = it },
                    label = { Text(if (isGu) "પરિવારનું ગુજરાતી નામ *" else "Gujarati Family Name") },
                    placeholder = { Text("બગલા પરિવાર – મુખ્ય શાખા") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    label = { Text(if (isGu) "અંગ્રેજી નામ *" else "English Family Name *") },
                    placeholder = { Text("Bagla Parivar - Main Heritage") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PinCodeAutoFillField(
                    pinCode = profilePinCode,
                    onPinCodeChange = { profilePinCode = it },
                    language = language,
                    showNativeVsCurrentToggle = true,
                    testTagPrefix = "family_profile_pincode",
                    onAddressAutoFilled = { result ->
                        val summary = listOf(result.taluka, result.district)
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString(", ")
                        if (mainVillage.isBlank() && summary.isNotBlank()) {
                            mainVillage = summary
                        }
                    },
                    onPostOfficeSelected = { postOffice, fillNative ->
                        val areaText = listOf(postOffice.name, postOffice.district)
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString(", ")
                        if (fillNative) {
                            mainVillage = postOffice.name
                            if (currentLocation.isBlank()) {
                                currentLocation = areaText
                            }
                        } else {
                            currentLocation = areaText
                        }
                    }
                )
                OutlinedTextField(
                    value = mainVillage,
                    onValueChange = { mainVillage = it },
                    label = { Text(if (isGu) "મૂળ ગામ" else "Main Village") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                    label = { Text(if (isGu) "શાખાની વિગતો" else "Branch Details") },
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
                        onSave(
                            FamilyProfile(
                                id = initial?.id.orEmpty(),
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
                                familyCode = initial?.familyCode.orEmpty()
                            )
                        )
                    }
                }
            ) {
                Text(if (isGu) "સેવ કરો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}
