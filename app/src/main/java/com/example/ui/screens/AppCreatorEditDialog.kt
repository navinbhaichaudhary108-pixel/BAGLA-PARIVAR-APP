package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppCreatorOverride
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

private val CreatorDialogGold = Color(0xFFC5A059)

/**
 * Clean Royal Sage-Green (#1E4635) & Antique Gold (#C5A059) modal form for editing
 * the "એપ નિર્માતા" (App Creator) profile card and dedicated purpose card.
 * Uses zero-permission Android Photo Picker (`PickVisualMedia`) for DP upload/change/remove.
 */
@Composable
fun AppCreatorEditDialog(
    initialPhotoUri: String,
    initialPhotoRemoved: Boolean,
    initialName: String,
    initialVillage: String,
    initialRoleJob: String,
    initialWorkLocation: String,
    initialVersionTagline: String,
    initialPurposeText: String,
    initialSignature: String,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (AppCreatorOverride) -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surfaceBg = if (isDark) Color(0xFF1A201D) else Color.White
    val headerBg = if (isDark) Color(0xFF1E2D26) else Color(0xFFF3EFE6)
    val accentSage = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleInk = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else Color(0xFF55625B)

    var photoUri by remember { mutableStateOf(if (initialPhotoRemoved) "" else initialPhotoUri) }
    var photoRemoved by remember { mutableStateOf(initialPhotoRemoved) }
    var name by remember { mutableStateOf(initialName) }
    var village by remember { mutableStateOf(initialVillage) }
    var roleJob by remember { mutableStateOf(initialRoleJob) }
    var workLocation by remember { mutableStateOf(initialWorkLocation) }
    var versionTagline by remember { mutableStateOf(initialVersionTagline) }
    var purposeText by remember { mutableStateOf(initialPurposeText) }
    var signature by remember { mutableStateOf(initialSignature) }

    val picker = rememberLauncherForActivityResult(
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
            photoRemoved = false
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accentSage,
        focusedLabelColor = accentSage,
        cursorColor = accentSage
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .testTag("creator_edit_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = surfaceBg,
            border = BorderStroke(1.2.dp, CreatorDialogGold.copy(alpha = 0.78f)),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = RoyalSageGreen,
                        border = BorderStroke(1.2.dp, CreatorDialogGold),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = CreatorDialogGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "એપ નિર્માતા વિગત સુધારો" else "Edit App Creator",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGu) "ફોટો, પ્રોફાઇલ અને શુભ હેતુ અપડેટ કરો" else "Update photo, profile & purpose",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 11.5.sp,
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("creator_edit_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isGu) "બંધ કરો" else "Close",
                            tint = titleInk
                        )
                    }
                }
                HorizontalDivider(color = CreatorDialogGold.copy(alpha = 0.45f))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Photo / DP Upload / Change / Remove section
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xFF222A26) else Color(0xFFFBF8F1),
                        border = BorderStroke(1.dp, CreatorDialogGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, CreatorDialogGold, CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(Color(0xFFFFF8E7), Color(0xFFF3DFBA))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (photoUri.isNotBlank() && !photoRemoved) {
                                    AsyncImage(
                                        model = photoUri,
                                        contentDescription = name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                                        contentDescription = name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        picker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = BorderStroke(1.dp, accentSage),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentSage),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("creator_edit_photo_pick_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (photoUri.isBlank() || photoRemoved) {
                                            if (isGu) "ફોટો અપલોડ" else "Upload DP"
                                        } else {
                                            if (isGu) "ફોટો બદલો" else "Change DP"
                                        },
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (photoUri.isNotBlank() && !photoRemoved) {
                                    OutlinedButton(
                                        onClick = {
                                            photoUri = ""
                                            photoRemoved = true
                                        },
                                        border = BorderStroke(1.dp, Color(0xFFB91C1C).copy(alpha = 0.65f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB91C1C)),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("creator_edit_photo_remove_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = if (isGu) "ફોટો દૂર કરો" else "Remove Photo",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isGu) "દૂર કરો" else "Remove",
                                            fontFamily = NotoSansGujaratiFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isGu) "નામ *" else "Name *") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_edit_name_input")
                    )

                    OutlinedTextField(
                        value = village,
                        onValueChange = { village = it },
                        label = { Text(if (isGu) "ગામ" else "Village") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_edit_village_input")
                    )

                    OutlinedTextField(
                        value = roleJob,
                        onValueChange = { roleJob = it },
                        label = { Text(if (isGu) "નોકરી / હોદ્દો" else "Role / Occupation") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_edit_role_input")
                    )

                    OutlinedTextField(
                        value = workLocation,
                        onValueChange = { workLocation = it },
                        label = { Text(if (isGu) "ફરજનું સ્થળ" else "Duty / Work Location") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_edit_location_input")
                    )

                    OutlinedTextField(
                        value = versionTagline,
                        onValueChange = { versionTagline = it },
                        label = { Text(if (isGu) "એપ વર્ઝન & ટેગલાઇન" else "App Version & Tagline") },
                        minLines = 2,
                        maxLines = 3,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_edit_tagline_input")
                    )

                    OutlinedTextField(
                        value = purposeText,
                        onValueChange = { purposeText = it },
                        label = { Text(if (isGu) "એપ બનાવવાનો શુભ હેતુ" else "Purpose of This App") },
                        minLines = 4,
                        maxLines = 10,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_edit_purpose_input")
                    )

                    OutlinedTextField(
                        value = signature,
                        onValueChange = { signature = it },
                        label = { Text(if (isGu) "હસ્તાક્ષર / શુભેચ્છા લાઇન" else "Signature Line") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_edit_signature_input")
                    )
                }

                HorizontalDivider(color = CreatorDialogGold.copy(alpha = 0.4f))

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.8f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (isGu) "રદ કરો" else "Cancel",
                            fontFamily = NotoSansGujaratiFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = mutedInk
                        )
                    }
                    Button(
                        onClick = {
                            if (name.trim().isNotBlank()) {
                                onSave(
                                    AppCreatorOverride(
                                        photoUri = if (photoRemoved) "" else photoUri.trim(),
                                        photoRemoved = photoRemoved,
                                        name = name.trim(),
                                        village = village.trim(),
                                        roleJob = roleJob.trim(),
                                        workLocation = workLocation.trim(),
                                        versionTagline = versionTagline.trim(),
                                        purposeText = purposeText.trim(),
                                        signature = signature.trim()
                                    )
                                )
                            }
                        },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalSageGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("creator_edit_save_btn")
                    ) {
                        Text(
                            text = if (isGu) "સેવ કરો" else "Save",
                            fontFamily = NotoSansGujaratiFamily,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
