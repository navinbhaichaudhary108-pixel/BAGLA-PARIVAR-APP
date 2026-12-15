package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.data.PRIDE_CATEGORIES
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyPrideCardExporter
import com.example.ui.components.toGujaratiDigits
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val AntiqueGoldRing = Color(0xFFC5A059)
private val KhadiIvoryTop = Color(0xFFF4EFE6)
private val KhadiIvoryBottom = Color(0xFFEAE1D0)
private val WhatsAppGreen = Color(0xFF1B8A4B)

private enum class PrideFilterChipOption(
    val id: String,
    val labelGu: String,
    val labelEn: String
) {
    ALL("all", "🌟 બધા", "🌟 All"),
    GOVERNMENT("govt", "🏛️ સરકારી", "🏛️ Govt"),
    POLICE("police", "👮 પોલીસ", "👮 Police"),
    FOREST("forest", "🌳 ફોરેસ્ટ", "🌳 Forest"),
    DOCTOR("doctor", "🩺 ડૉક્ટર", "🩺 Doctor"),
    LAWYER_CA("lawyer_ca", "⚖️ વકીલ/CA", "⚖️ Lawyer/CA"),
    OTHER("other", "🏆 અન્ય", "🏆 Others");

    fun matchesCategory(rawCategory: String): Boolean {
        val lower = rawCategory.trim().lowercase()
        return when (this) {
            ALL -> true
            GOVERNMENT -> lower.contains("government") || lower.contains("સરકારી") || lower.contains("ias") || lower.contains("gpsc")
            POLICE -> lower.contains("police") || lower.contains("પોલીસ") || lower.contains("psi")
            FOREST -> lower.contains("forest") || lower.contains("ફોરેસ્ટ") || lower.contains("વન")
            DOCTOR -> lower.contains("doctor") || lower.contains("ડૉક્ટર") || lower.contains("medical")
            LAWYER_CA -> lower.contains("lawyer") || lower == "ca" || lower.contains("chartered") || lower.contains("વકીલ")
            OTHER -> !GOVERNMENT.matchesCategory(rawCategory) &&
                !POLICE.matchesCategory(rawCategory) &&
                !FOREST.matchesCategory(rawCategory) &&
                !DOCTOR.matchesCategory(rawCategory) &&
                !LAWYER_CA.matchesCategory(rawCategory)
        }
    }
}

/**
 * Clean, Notion-inspired Royal Sage-Green (#1E4635) Hall of Fame & Directory for
 * "પરિવારના રત્નો – Family Pride":
 * - Single-row category filter bar, clean search bar without redundant '?' icon
 * - Prestigious member cards with antique-gold (#C5A059) portrait ring, verified badge,
 *   department pill, designation, village, admin-only Edit/Delete, and 3 equal-width actions
 * - One-tap shareable Khadi Ivory & Gold "ગૌરવ કાર્ડ" (Digital Pride Card modal + PNG export)
 * - Single clean Notion-style "+ નવું રત્ન ઉમેરો" button (no duplicate floating '+' FAB)
 */
@Composable
fun FamilyPrideScreen(
    language: AppLanguage,
    records: List<CommunityRecord>,
    members: List<FamilyMember> = emptyList(),
    isAdmin: Boolean = false,
    onSaveRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val screenBg = if (isDark) Color(0xFF111815) else Color(0xFFF7F5EE)
    val cardSurface = if (isDark) Color(0xFF1F2421) else Color.White
    val borderColor = if (isDark) Color(0xFF33443B) else Color(0xFFDCE3DF)
    val titleInk = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else Color(0xFF55625B)
    val accentSage = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(PrideFilterChipOption.ALL) }
    var editingRecord by remember { mutableStateOf<CommunityRecord?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingRecord by remember { mutableStateOf<CommunityRecord?>(null) }
    var prideCardRecord by remember { mutableStateOf<CommunityRecord?>(null) }

    val prideRecords = remember(records) {
        records.filter { r ->
            r.moduleType == "PRIDE_VIP" &&
                !r.category.startsWith("BULLETIN_POST:") &&
                !r.category.startsWith("EVENT_SEVA:") &&
                !r.category.startsWith("EVENT_RIDE:")
        }
    }

    val hasOtherCategories = remember(prideRecords) {
        prideRecords.any { PrideFilterChipOption.OTHER.matchesCategory(it.category) }
    }

    val visibleFilterOptions = remember(hasOtherCategories) {
        buildList {
            add(PrideFilterChipOption.ALL)
            add(PrideFilterChipOption.GOVERNMENT)
            add(PrideFilterChipOption.POLICE)
            add(PrideFilterChipOption.FOREST)
            add(PrideFilterChipOption.DOCTOR)
            add(PrideFilterChipOption.LAWYER_CA)
            if (hasOtherCategories) add(PrideFilterChipOption.OTHER)
        }
    }

    val filteredRecords = remember(prideRecords, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        prideRecords.filter { rec ->
            val catOk = selectedFilter.matchesCategory(rec.category)
            val queryOk = if (q.isEmpty()) {
                true
            } else {
                rec.title.lowercase().contains(q) ||
                    rec.gujaratiTitle.lowercase().contains(q) ||
                    rec.subtitle.lowercase().contains(q) ||
                    rec.category.lowercase().contains(q) ||
                    rec.location.lowercase().contains(q) ||
                    rec.details.lowercase().contains(q)
            }
            catOk && queryOk
        }
    }

    val memberPhotoLookup: Map<String, String> = remember(members) {
        members
            .filter { it.profilePhotoUri.isNotBlank() }
            .flatMap { m ->
                listOfNotNull(
                    m.fullName.trim().lowercase().takeIf { it.isNotBlank() }?.let { it to m.profilePhotoUri },
                    m.gujaratiName.trim().lowercase().takeIf { it.isNotBlank() }?.let { it to m.profilePhotoUri }
                )
            }
            .toMap()
    }

    fun resolveMemberPhoto(rec: CommunityRecord): String {
        if (rec.photoUri.isNotBlank()) return rec.photoUri
        val byGu = rec.gujaratiTitle.trim().lowercase()
        val byEn = rec.title.trim().lowercase()
        return memberPhotoLookup[byGu] ?: memberPhotoLookup[byEn].orEmpty()
    }

    val countLabel = if (isGu) {
        "🏆 ગૌરવવંતા સભ્યોની ડિરેક્ટરી • કુલ સભ્યો: ${toGujaratiDigits(prideRecords.size)}"
    } else {
        "🏆 Directory of Pride Achievers • Total Members: ${prideRecords.size}"
    }

    Scaffold(
        containerColor = screenBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(screenBg)
        ) {
            // 1. Clean Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(screenBg)
                    .padding(start = 6.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("eco_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isGu) "પાછા જાઓ" else "Back",
                        tint = titleInk
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "પરિવારના રત્નો – Family Pride" else "Family Pride – પરિવારના રત્નો",
                        style = TextStyle(
                            fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                            fontSize = 18.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = countLabel,
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = mutedInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("family_pride_subtitle")
                    )
                }
            }

            // 2. Clean Search Bar (no unnecessary '?' icon; '✕' clear shown only when typing)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(44.dp)
                    .testTag("family_pride_search_bar"),
                shape = RoundedCornerShape(12.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = if (isGu) "શોધો" else "Search",
                        tint = mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (isGu) "નામ, હોદ્દો કે ક્ષેત્ર શોધો..." else "Search name, designation or field...",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 13.5.sp,
                                    color = mutedInk
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = titleInk
                            ),
                            cursorBrush = SolidColor(accentSage),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("family_pride_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("family_pride_search_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isGu) "શોધ સાફ કરો" else "Clear search",
                                tint = mutedInk,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3. Single-Row Horizontal Category Filter (36dp height, #1E4635 active / #FFFFFF inactive)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("family_pride_category_row"),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(visibleFilterOptions, key = { it.id }) { option ->
                    val selected = option == selectedFilter
                    Surface(
                        onClick = { selectedFilter = option },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) RoyalSageGreen else cardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) RoyalSageGreen else borderColor
                        ),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("pride_cat_${option.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) option.labelGu else option.labelEn,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) Color.White else titleInk
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 1.dp, color = borderColor.copy(alpha = 0.7f))

            // 4. Member Directory List + Single Clean "+ નવું રત્ન ઉમેરો" CTA (Zero floating FAB)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredRecords.isEmpty()) {
                    item(key = "empty_pride_state") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = cardSurface,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF26352E) else Color(0xFFE8F0EC)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = accentSage,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Text(
                                    text = if (searchQuery.isNotBlank() || selectedFilter != PrideFilterChipOption.ALL) {
                                        if (isGu) "આ શોધ અથવા શ્રેણીમાં કોઈ સભ્ય મળ્યા નથી." else "No achievers match this filter."
                                    } else {
                                        if (isGu) "હજી કોઈ પરિવારનું રત્ન ઉમેરાયેલ નથી." else "No Family Pride achievers added yet."
                                    },
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = mutedInk
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredRecords, key = { it.id }) { rec ->
                        FamilyPrideMemberCard(
                            record = rec,
                            resolvedPhotoUri = resolveMemberPhoto(rec),
                            language = language,
                            isDark = isDark,
                            isAdmin = isAdmin,
                            onCall = {
                                val phone = rec.publicContact.ifBlank { rec.whatsappNumber }
                                if (phone.isNotBlank()) {
                                    ContactAndExportHelpers.dialPhone(context, phone)
                                } else {
                                    Toast.makeText(
                                        context,
                                        if (isGu) "પબ્લિક ફોન નંબર ઉપલબ્ધ નથી." else "No public phone number available.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onWhatsApp = {
                                val phone = rec.whatsappNumber.ifBlank { rec.publicContact }
                                if (phone.isNotBlank()) {
                                    ContactAndExportHelpers.openWhatsApp(
                                        context,
                                        phone,
                                        if (isGu) "જય શ્રી કૃષ્ણ! બગલા પરિવાર એપના 'પરિવારના રત્નો' માંથી સંપર્ક કરી રહ્યો છું."
                                        else "Jay Shree Krishna! Reaching out via Bagla Parivar Family Pride directory."
                                    )
                                } else {
                                    Toast.makeText(
                                        context,
                                        if (isGu) "WhatsApp નંબર ઉપલબ્ધ નથી." else "No WhatsApp number available.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onOpenPrideCard = { prideCardRecord = rec },
                            onEdit = { editingRecord = rec },
                            onDelete = { deletingRecord = rec }
                        )
                    }
                }

                // Single Clean Notion-Style "+ નવું રત્ન ઉમેરો" Button Card (No duplicate floating FAB)
                item(key = "single_add_pride_cta") {
                    Surface(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = cardSurface,
                        border = BorderStroke(1.2.dp, accentSage),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("family_pride_add_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = accentSage,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "નવું રત્ન ઉમેરો" else "Add New Pride Member",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentSage
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Pride Member Dialog
    if (showAddDialog || editingRecord != null) {
        AddOrEditPrideMemberDialog(
            initial = editingRecord,
            isGu = isGu,
            onDismiss = {
                showAddDialog = false
                editingRecord = null
            },
            onSave = { saved ->
                onSaveRecord(saved) {
                    showAddDialog = false
                    editingRecord = null
                }
            }
        )
    }

    // Admin Delete Confirmation Dialog
    deletingRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            title = {
                Text(
                    text = if (isGu) "સભ્ય દૂર કરો?" else "Delete Entry?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isGu) {
                        "'${target.displayTitle(language)}' ને પરિવારના રત્નો યાદીમાંથી દૂર કરવાની ખાતરી કરો."
                    } else {
                        "Remove '${target.displayTitle(language)}' from the Family Pride directory?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRecord(target.id)
                        deletingRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isGu) "દૂર કરો" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRecord = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }

    // One-Tap Shareable "ગૌરવ કાર્ડ" (Digital Pride Card Modal + PNG Export)
    prideCardRecord?.let { rec ->
        DigitalPrideCardModal(
            record = rec,
            resolvedPhotoUri = resolveMemberPhoto(rec),
            language = language,
            onDismiss = { prideCardRecord = null }
        )
    }
}

@Composable
private fun FamilyPrideMemberCard(
    record: CommunityRecord,
    resolvedPhotoUri: String,
    language: AppLanguage,
    isDark: Boolean,
    isAdmin: Boolean,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onOpenPrideCard: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily
    val cardSurface = if (isDark) Color(0xFF1F2421) else Color.White
    val borderColor = if (isDark) Color(0xFF33443B) else Color(0xFFE0E7E3)
    val titleInk = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else Color(0xFF55625B)
    val accentSage = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val deptPillBg = if (isDark) Color(0xFF26352E) else Color(0xFFE8F0EC)
    val hasPhone = record.publicContact.isNotBlank() || record.whatsappNumber.isNotBlank()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pride_member_card_${record.id}"),
        shape = RoundedCornerShape(16.dp),
        color = cardSurface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: 54dp Gold-Ring Avatar + Name/Verified/Dept/Designation/Village + Admin-Only Edit/Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                PrideMemberAvatar(
                    name = record.displayTitle(language),
                    photoUri = resolvedPhotoUri,
                    sizeDp = 54
                )

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = record.displayTitle(language),
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 17.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleInk
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (record.verified) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = if (isGu) "વેરિફાઇડ સભ્ય" else "Verified Member",
                                tint = if (isDark) RoyalSageGreenDarkAccent else Color(0xFF1B8A4B),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    if (record.category.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = deptPillBg
                        ) {
                            Text(
                                text = "${FamilyPrideCardExporter.departmentEmojiFor(record.category)} ${record.category}",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentSage
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (record.subtitle.isNotBlank()) {
                        Text(
                            text = record.subtitle,
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = titleInk.copy(alpha = 0.88f)
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (record.location.isNotBlank()) {
                        Text(
                            text = "📍 ${record.location}",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = mutedInk
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Admin-Only Edit & Delete Icons
                if (isAdmin) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("pride_edit_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = if (isGu) "સુધારો" else "Edit",
                                tint = accentSage,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("pride_delete_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = if (isGu) "દૂર કરો" else "Delete",
                                tint = Color(0xFFDC2626).copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Action Row: 3 Full-Width Equal Columns (38dp height): 📞 કોલ | 💬 WhatsApp | 🏅 ગૌરવ કાર્ડ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onCall,
                    enabled = hasPhone,
                    shape = RoundedCornerShape(10.dp),
                    color = cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (hasPhone) accentSage else borderColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("pride_call_${record.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isGu) "📞 કોલ" else "📞 Call",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasPhone) accentSage else mutedInk.copy(alpha = 0.55f)
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onWhatsApp,
                    enabled = hasPhone,
                    shape = RoundedCornerShape(10.dp),
                    color = cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (hasPhone) WhatsAppGreen else borderColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("pride_wa_${record.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "💬 WhatsApp",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasPhone) WhatsAppGreen else mutedInk.copy(alpha = 0.55f)
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenPrideCard,
                    shape = RoundedCornerShape(10.dp),
                    color = RoyalSageGreen,
                    border = BorderStroke(1.dp, RoyalSageGreen),
                    modifier = Modifier
                        .weight(1.12f)
                        .height(38.dp)
                        .testTag("pride_card_btn_${record.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isGu) "🏅 ગૌરવ કાર્ડ" else "🏅 Pride Card",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrideMemberAvatar(
    name: String,
    photoUri: String,
    sizeDp: Int,
    modifier: Modifier = Modifier
) {
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().toString().uppercase() }
            .ifBlank { "BP" }
    }

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(RoyalSageGreen)
            .border(width = 2.dp, color = AntiqueGoldRing, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (photoUri.isNotBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                fontSize = (sizeDp * 0.34f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Refined Khadi Ivory (#F4EFE6 -> #EAE1D0) & Gold-bordered VVIP Digital Pride Card Modal
 * with one-tap "⬇️ કાર્ડ ડાઉનલોડ (PNG)" and "WhatsApp શેર" actions.
 */
@Composable
private fun DigitalPrideCardModal(
    record: CommunityRecord,
    resolvedPhotoUri: String,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isGu = language == AppLanguage.GUJARATI
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily
    var busyAction by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("digital_pride_card_modal"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) "🏅 ડિજિટલ ગૌરવ કાર્ડ" else "🏅 Digital Pride Card",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("pride_card_modal_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isGu) "બંધ કરો" else "Close"
                        )
                    }
                }

                // Khadi Ivory (#F4EFE6 -> #EAE1D0) & Antique-Gold VVIP Card Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(KhadiIvoryTop, KhadiIvoryBottom)
                            )
                        )
                        .border(2.dp, AntiqueGoldRing, RoundedCornerShape(18.dp))
                        .padding(7.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .border(1.dp, AntiqueGoldRing.copy(alpha = 0.55f), RoundedCornerShape(13.dp))
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top Royal Sage-Green Header Banner
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = RoyalSageGreen,
                            border = BorderStroke(1.dp, AntiqueGoldRing.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "બગલા પરિવારનું ગૌરવ • Family Pride",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(Modifier.height(2.dp))

                        // Portrait with soft gold halo
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .clip(CircleShape)
                                .background(AntiqueGoldRing.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            PrideMemberAvatar(
                                name = record.displayTitle(language),
                                photoUri = resolvedPhotoUri,
                                sizeDp = 86
                            )
                        }

                        // Name + Verified Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = record.displayTitle(language),
                                style = TextStyle(
                                    fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A2420)
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (record.verified) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = RoyalSageGreen,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // Department Pill
                        if (record.category.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = Color(0xFFE6EFEA),
                                border = BorderStroke(1.dp, RoyalSageGreen.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "${FamilyPrideCardExporter.departmentEmojiFor(record.category)} ${record.category}",
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalSageGreen
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Designation
                        if (record.subtitle.isNotBlank()) {
                            Text(
                                text = record.subtitle,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF1A2420)
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Village
                        if (record.location.isNotBlank()) {
                            Text(
                                text = "📍 ${record.location}",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF4D5D56)
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = AntiqueGoldRing.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(0.62f)
                        )
                        Text(
                            text = if (isGu) "BAGLA PARIVAR • બગલા પરિવાર" else "BAGLA PARIVAR • Digital Family",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoyalSageGreen,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }

                // Bottom Export Actions: ⬇️ કાર્ડ ડાઉનલોડ (PNG) | WhatsApp શેર
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (busyAction != null) return@Button
                            busyAction = "download"
                            coroutineScope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    FamilyPrideCardExporter.downloadPrideCardPng(
                                        context = context,
                                        record = record,
                                        fallbackPhotoUri = resolvedPhotoUri,
                                        language = language
                                    )
                                }
                                busyAction = null
                                val msg = res.fold(
                                    onSuccess = { it },
                                    onFailure = {
                                        if (isGu) "કાર્ડ ડાઉનલોડ થઈ શક્યું નહીં." else "Could not download Pride Card."
                                    }
                                )
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = busyAction == null,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalSageGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 44.dp)
                            .testTag("pride_card_download_png_btn")
                    ) {
                        if (busyAction == "download") {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isGu) "કાર્ડ ડાઉનલોડ (PNG)" else "Download PNG",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (busyAction != null) return@Button
                            busyAction = "whatsapp"
                            coroutineScope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    FamilyPrideCardExporter.sharePrideCardToWhatsApp(
                                        context = context,
                                        record = record,
                                        fallbackPhotoUri = resolvedPhotoUri,
                                        language = language
                                    )
                                }
                                busyAction = null
                                if (res.isFailure) {
                                    Toast.makeText(
                                        context,
                                        if (isGu) "કાર્ડ શેર થઈ શક્યું નહીં." else "Could not share Pride Card.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = busyAction == null,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .heightIn(min = 44.dp)
                            .testTag("pride_card_whatsapp_share_btn")
                    ) {
                        if (busyAction == "whatsapp") {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isGu) "WhatsApp શેર" else "WhatsApp Share",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddOrEditPrideMemberDialog(
    initial: CommunityRecord?,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val context = LocalContext.current
    var guTitle by remember(initial?.id) { mutableStateOf(initial?.gujaratiTitle.orEmpty()) }
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember(initial?.id) {
        mutableStateOf(initial?.category?.ifBlank { PRIDE_CATEGORIES.first() } ?: PRIDE_CATEGORIES.first())
    }
    var subtitle by remember(initial?.id) { mutableStateOf(initial?.subtitle.orEmpty()) }
    var location by remember(initial?.id) { mutableStateOf(initial?.location.orEmpty()) }
    var contact by remember(initial?.id) {
        mutableStateOf(initial?.publicContact?.ifBlank { initial.whatsappNumber }.orEmpty())
    }
    var details by remember(initial?.id) { mutableStateOf(initial?.details.orEmpty()) }
    var photoUri by remember(initial?.id) { mutableStateOf(initial?.photoUri.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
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
            Text(
                text = if (initial != null) {
                    if (isGu) "રત્ન વિગત સુધારો" else "Edit Family Pride Member"
                } else {
                    if (isGu) "નવું રત્ન ઉમેરો" else "Add Family Pride Member"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = guTitle,
                    onValueChange = { guTitle = it },
                    label = { Text(if (isGu) "ગુજરાતી નામ *" else "Gujarati Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "English નામ" else "English Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PRIDE_CATEGORIES) { c ->
                        FilterChip(
                            selected = category.equals(c, ignoreCase = true),
                            onClick = { category = c },
                            label = { Text("${FamilyPrideCardExporter.departmentEmojiFor(c)} $c") }
                        )
                    }
                }
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text(if (isGu) "હોદ્દો / પદવી *" else "Designation *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (isGu) "ગામ / શહેર" else "Village / City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text(if (isGu) "પબ્લિક કોલ / WhatsApp નંબર" else "Public Phone / WhatsApp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(if (isGu) "સિદ્ધિ / વિગત (વૈકલ્પિક)" else "Achievement Note (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (photoUri.isBlank()) {
                            if (isGu) "ફોટો પસંદ કરો" else "Pick Portrait Photo"
                        } else {
                            if (isGu) "ફોટો પસંદ થયો ✓" else "Photo Selected ✓"
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanEn = title.trim().ifBlank { guTitle.trim() }
                    val cleanGu = guTitle.trim().ifBlank { cleanEn }
                    if (cleanEn.isNotBlank()) {
                        val updated = (initial ?: CommunityRecord(moduleType = "PRIDE_VIP")).copy(
                            moduleType = "PRIDE_VIP",
                            category = category,
                            title = cleanEn,
                            gujaratiTitle = cleanGu,
                            subtitle = subtitle.trim(),
                            location = location.trim(),
                            eventDate = initial?.eventDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() }
                                ?: ContactAndExportHelpers.todayIsoDate(),
                            publicContact = contact.trim(),
                            whatsappNumber = contact.trim(),
                            details = details.trim(),
                            photoUri = photoUri,
                            status = "ACTIVE",
                            verified = true,
                            consentGiven = true
                        )
                        onSave(updated)
                    }
                },
                enabled = title.isNotBlank() || guTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White
                )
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
