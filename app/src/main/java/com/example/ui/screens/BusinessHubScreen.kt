package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CUSTOM_BUSINESS_CATEGORY_OPTION
import com.example.data.DEFAULT_SELECTABLE_BUSINESS_CATEGORIES
import com.example.data.FamilyBusiness
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.LocationPinLabel
import com.example.ui.components.PinCodeAutoFillField
import com.example.ui.theme.RoyalMaroon

/**
 * Tab 4: Family Business Hub (પરિવાર બિઝનેસ હબ)
 * Supports 30 essential Gujarati + English categories, Custom Category creation & Firestore auto-sync,
 * searchable category selectors, Verified badge, Family Discounts, Recommendations,
 * Digital Visiting Card share, Call + WhatsApp + Google Maps, and member-linked businesses.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessHubScreen(
    language: AppLanguage,
    businesses: List<FamilyBusiness>,
    members: List<FamilyMember>,
    onSaveBusiness: (FamilyBusiness, () -> Unit) -> Unit,
    onRecommendBusiness: (FamilyBusiness) -> Unit,
    onDeleteBusiness: (String) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showDirectoryCategoryPicker by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBusiness by remember { mutableStateOf<FamilyBusiness?>(null) }

    // Custom categories synced from Firestore businesses (auto-available for all family members!)
    val firestoreCustomCategories = remember(businesses) {
        businesses
            .map { it.category.trim() }
            .filter { cat ->
                cat.isNotBlank() &&
                    cat != CUSTOM_BUSINESS_CATEGORY_OPTION &&
                    DEFAULT_SELECTABLE_BUSINESS_CATEGORIES.none { it.equals(cat, ignoreCase = true) }
            }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    val allFilterCategories = remember(firestoreCustomCategories) {
        DEFAULT_SELECTABLE_BUSINESS_CATEGORIES + firestoreCustomCategories
    }

    val filteredBusinesses = remember(businesses, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        businesses.filter { b ->
            val catOk = selectedCategory == null || b.category.trim().equals(selectedCategory, ignoreCase = true)
            val qOk = q.isEmpty() ||
                b.businessName.lowercase().contains(q) ||
                b.ownerName.lowercase().contains(q) ||
                b.category.lowercase().contains(q) ||
                b.city.lowercase().contains(q) ||
                b.description.lowercase().contains(q)
            catOk && qOk
        }
    }

    val memberProfessionals = remember(members, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        val catTokens = selectedCategory
            ?.lowercase()
            ?.split(" ", "(", ")", "&", "/", ",", "-")
            ?.map { it.trim() }
            ?.filter { it.length >= 3 }
            .orEmpty()
        members.filter { m ->
            val hasWork = m.businessName.isNotBlank() || m.profession.isNotBlank()
            val workBlob = "${m.profession} ${m.businessName}".lowercase()
            val catOk = selectedCategory == null ||
                catTokens.any { token -> workBlob.contains(token) }
            val qOk = q.isEmpty() ||
                m.businessName.lowercase().contains(q) ||
                m.profession.lowercase().contains(q) ||
                m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.city.lowercase().contains(q)
            hasWork && catOk && qOk
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_hub_search"),
                    placeholder = {
                        Text(
                            if (isGu) "બિઝનેસ, ડોક્ટર, ખેતી, કાપડ, પ્લમ્બર કે શહેર શોધો..."
                            else "Search business, doctor, agriculture, shop, city..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // Searchable Category Picker Bar + Filterable Chips (30 Default + Firestore Custom Categories)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isGu) {
                                "બિઝનેસ શ્રેણીઓ (${allFilterCategories.size})"
                            } else {
                                "Business Categories (${allFilterCategories.size})"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            onClick = { showDirectoryCategoryPicker = true },
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.testTag("business_search_categories_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Category,
                                    contentDescription = "Search Categories",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isGu) "શ્રેણી શોધો" else "Browse All",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("business_category_chips_row")
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text(if (isGu) "બધી શ્રેણી" else "All Categories") },
                                modifier = Modifier.testTag("business_cat_all")
                            )
                        }
                        items(allFilterCategories, key = { it }) { cat ->
                            val isCustom = cat in firestoreCustomCategories
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = {
                                    Text(
                                        text = if (isCustom) "✨ $cat" else cat,
                                        maxLines = 1
                                    )
                                },
                                colors = if (isCustom) {
                                    FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                    )
                                } else {
                                    FilterChipDefaults.filterChipColors()
                                }
                            )
                        }
                    }
                }
            }

            // Featured Business Listings
            item {
                Text(
                    text = if (isGu) "પરિવારના વ્યવસાયો (${filteredBusinesses.size})" else "Family Business Listings (${filteredBusinesses.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (filteredBusinesses.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (selectedCategory != null) {
                                    if (isGu) "'$selectedCategory' શ્રેણીમાં હજી કોઈ બિઝનેસ ઉમેરાયો નથી."
                                    else "No businesses listed under '$selectedCategory' yet."
                                } else {
                                    if (isGu) "હજી કોઈ બિઝનેસ લિસ્ટિંગ ઉમેરાયું નથી."
                                    else "No dedicated business listings yet."
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isGu) "નીચેના + બટનથી તમારી દુકાન, હોસ્પિટલ, ખેતી, કન્સ્ટ્રક્શન કે નવી કસ્ટમ શ્રેણી સાથે વ્યવસાય ઉમેરો."
                                else "Tap '+' below to list your business or create a new custom category.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredBusinesses, key = { it.id }) { biz ->
                    BusinessHubCard(
                        business = biz,
                        isGu = isGu,
                        onCall = { ContactAndExportHelpers.dialPhone(context, biz.phone.ifBlank { biz.whatsappNumber }) },
                        onWhatsApp = {
                            ContactAndExportHelpers.openWhatsApp(
                                context,
                                biz.whatsappNumber.ifBlank { biz.phone },
                                if (isGu) "નમસ્તે! બગલા પરિવાર બિઝનેસ હબમાંથી '${biz.businessName}' માટે સંપર્ક."
                                else "Namaste! Contacting '${biz.businessName}' via Bagla Parivar Business Hub."
                            )
                        },
                        onMap = {
                            val mapUri = ContactAndExportHelpers.sanitizeExternalWebUrl(biz.mapsUrl)
                                ?: "https://www.google.com/maps/search/?api=1&query=${Uri.encode("${biz.businessName} ${biz.address} ${biz.city}")}"
                            ContactAndExportHelpers.openExternalWebUrl(context, mapUri)
                        },
                        onShareVisitingCard = {
                            val cardText = buildString {
                                appendLine("🏢 BAGLA PARIVAR DIGITAL VISITING CARD")
                                appendLine("━━━━━━━━━━━━━━━━━━━━━━")
                                appendLine("Business: ${biz.businessName}")
                                if (biz.ownerName.isNotBlank()) appendLine("Owner: ${biz.ownerName}")
                                appendLine("Category: ${biz.category}")
                                if (biz.familyDiscount.isNotBlank()) appendLine("🎁 Family Offer: ${biz.familyDiscount}")
                                if (biz.phone.isNotBlank()) appendLine("📞 Phone: ${biz.phone}")
                                if (biz.address.isNotBlank() || biz.city.isNotBlank()) {
                                    appendLine("📍 Location: ${listOf(biz.address, biz.city).filter { it.isNotBlank() }.joinToString(", ")}")
                                }
                                if (biz.openingHours.isNotBlank()) appendLine("⏰ Hours: ${biz.openingHours}")
                                if (biz.description.isNotBlank()) appendLine("ℹ️ ${biz.description}")
                            }
                            ContactAndExportHelpers.shareText(context, biz.businessName, cardText)
                        },
                        onRecommend = { onRecommendBusiness(biz) },
                        onEdit = { editingBusiness = biz },
                        onDelete = { onDeleteBusiness(biz.id) }
                    )
                }
            }

            // Linked Member Professions / Businesses from Family Directory
            if (memberProfessionals.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isGu) "પરિવાર ડિરેક્ટરીમાંથી વ્યવસાયિક સભ્યો (${memberProfessionals.size})"
                        else "Professionals from Family Directory (${memberProfessionals.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(memberProfessionals, key = { "m_biz_${it.id}" }) { m ->
                    val callNum = m.phone.ifBlank { m.whatsappNumber }
                    val waNum = m.whatsappNumber.ifBlank { m.phone }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.BusinessCenter,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = m.businessName.ifBlank { m.profession },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaLine = listOf(m.displayName(language), m.profession)
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .joinToString(" • ")
                                if (metaLine.isNotBlank()) {
                                    Text(
                                        text = metaLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val memberLoc = m.primaryLocation()
                                if (memberLoc.isNotBlank()) {
                                    LocationPinLabel(
                                        text = memberLoc,
                                        iconSize = 13.dp,
                                        iconTint = LocationPinAccentColor,
                                        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            if (callNum.isNotBlank()) {
                                IconButton(onClick = { ContactAndExportHelpers.dialPhone(context, callNum) }) {
                                    Icon(Icons.Filled.Call, contentDescription = "Call", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (waNum.isNotBlank()) {
                                IconButton(onClick = { ContactAndExportHelpers.openWhatsApp(context, waNum) }) {
                                    Icon(Icons.Filled.Chat, contentDescription = "WhatsApp", tint = Color(0xFF1B8A4B))
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = RoyalMaroon,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_business_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = if (isGu) "બિઝનેસ ઉમેરો" else "Add Business")
        }
    }

    // Searchable Category Filter Picker for Main Business Directory
    if (showDirectoryCategoryPicker) {
        SearchableCategoryPickerDialog(
            title = if (isGu) "બિઝનેસ શ્રેણી પસંદ કરો" else "Filter by Category",
            isGu = isGu,
            customCategories = firestoreCustomCategories,
            selectedCategory = selectedCategory,
            includeAllOption = true,
            includeCustomCreationOption = false,
            onSelect = { chosen ->
                selectedCategory = chosen
                showDirectoryCategoryPicker = false
            },
            onDismiss = { showDirectoryCategoryPicker = false }
        )
    }

    // Add Business Modal
    if (showAddDialog) {
        AddEditBusinessDialog(
            initial = null,
            isGu = isGu,
            customCategoriesFromFirestore = firestoreCustomCategories,
            onDismiss = { showAddDialog = false },
            onSave = { biz ->
                showAddDialog = false
                onSaveBusiness(biz) {}
            }
        )
    }

    // Edit Business Modal
    editingBusiness?.let { currentBiz ->
        AddEditBusinessDialog(
            initial = currentBiz,
            isGu = isGu,
            customCategoriesFromFirestore = firestoreCustomCategories,
            onDismiss = { editingBusiness = null },
            onSave = { updated ->
                editingBusiness = null
                onSaveBusiness(updated) {}
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusinessHubCard(
    business: FamilyBusiness,
    isGu: Boolean,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onMap: () -> Unit,
    onShareVisitingCard: () -> Unit,
    onRecommend: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = business.businessName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (business.verified) {
                            Icon(
                                Icons.Filled.Verified,
                                contentDescription = "Verified",
                                tint = Color(0xFF1B8A4B),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = listOf(business.category, business.ownerName)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (business.city.isNotBlank()) {
                        LocationPinLabel(
                            text = business.city,
                            iconSize = 13.dp,
                            iconTint = LocationPinAccentColor,
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = if (isGu) "સુધારો" else "Edit",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = if (isGu) "કાઢી નાખો" else "Delete",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (business.familyDiscount.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "🎁 ${if (isGu) "પરિવાર વિશેષ ડિસ્કાઉન્ટ" else "Family Discount"}: ${business.familyDiscount}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (business.description.isNotBlank()) {
                Text(
                    text = business.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (business.address.isNotBlank() || business.openingHours.isNotBlank()) {
                if (business.address.isNotBlank()) {
                    LocationPinLabel(
                        text = listOf(business.address, business.openingHours)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        iconSize = 13.dp,
                        iconTint = LocationPinAccentColor,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2
                    )
                } else {
                    Text(
                        text = business.openingHours,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (business.phone.isNotBlank() || business.whatsappNumber.isNotBlank()) {
                    Button(
                        onClick = onCall,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "કોલ" else "Call")
                    }
                    Button(
                        onClick = onWhatsApp,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B8A4B), contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp")
                    }
                }
                OutlinedButton(
                    onClick = onMap,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "મેપ" else "Map")
                }
                OutlinedButton(
                    onClick = onShareVisitingCard,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "વિઝિટિંગ કાર્ડ" else "Card")
                }
                OutlinedButton(
                    onClick = onRecommend,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${business.recommendations}")
                }
            }
        }
    }
}

@Composable
private fun AddEditBusinessDialog(
    initial: FamilyBusiness?,
    isGu: Boolean,
    customCategoriesFromFirestore: List<String>,
    onDismiss: () -> Unit,
    onSave: (FamilyBusiness) -> Unit
) {
    val isEditing = !initial?.id.isNullOrBlank()
    var name by remember { mutableStateOf(initial?.businessName.orEmpty()) }
    var owner by remember { mutableStateOf(initial?.ownerName.orEmpty()) }
    var selectedCategory by remember {
        mutableStateOf(
            initial?.category?.takeIf { it.isNotBlank() }
                ?: DEFAULT_SELECTABLE_BUSINESS_CATEGORIES.first()
        )
    }
    var customCategoryInput by remember { mutableStateOf("") }
    var showCategoryPicker by remember { mutableStateOf(false) }

    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var whatsapp by remember { mutableStateOf(initial?.whatsappNumber.orEmpty()) }
    var pinCode by remember {
        mutableStateOf(
            Regex("\\b\\d{6}\\b").find(initial?.address.orEmpty())?.value.orEmpty()
        )
    }
    var city by remember { mutableStateOf(initial?.city.orEmpty()) }
    var taluka by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("India") }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var lastAutoFilledAddress by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf(initial?.familyDiscount.orEmpty()) }
    var hours by remember { mutableStateOf(initial?.openingHours.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }

    val isCustomSelected = selectedCategory == CUSTOM_BUSINESS_CATEGORY_OPTION
    val resolvedCategory = if (isCustomSelected) customCategoryInput.trim().take(80) else selectedCategory.trim()
    val canSave = name.isNotBlank() && resolvedCategory.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) {
                    if (isGu) "બિઝનેસ વિગત સુધારો" else "Edit Family Business"
                } else {
                    if (isGu) "નવો બિઝનેસ ઉમેરો" else "Add Family Business"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isGu) "બિઝનેસનું નામ *" else "Business Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_name_input")
                )
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    label = { Text(if (isGu) "માલિકનું નામ" else "Owner Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Searchable Category Selector (All 30 Default Options + Custom Firestore Categories)
                Text(
                    text = if (isGu) "શ્રેણી પસંદ કરો *" else "Select Category *",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = { showCategoryPicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCustomSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("business_category_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = selectedCategory,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Choose category",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Custom Category Input revealed when "➕ અન્ય (જાતે નવી શ્રેણી લખો)" is selected
                if (isCustomSelected) {
                    OutlinedTextField(
                        value = customCategoryInput,
                        onValueChange = { customCategoryInput = it.take(80) },
                        label = {
                            Text(
                                if (isGu) "નવી શ્રેણીનું નામ *" else "New Category Name *"
                            )
                        },
                        placeholder = {
                            Text(
                                if (isGu) "તમારા વ્યવસાયની નવી શ્રેણીનું નામ લખો (ઉદા. હીરા ઘસવાનું, ટ્રાવેલ એજન્ટ...)"
                                else "Enter custom business category (e.g., Diamond Polishing, Travel Agent...)"
                            )
                        },
                        supportingText = {
                            Text(
                                if (isGu) "આ નવી શ્રેણી બધા પરિવાર સભ્યો માટે બિઝનેસ ડિરેક્ટરીમાં આપમેળે ઉમેરાઈ જશે."
                                else "This custom category will sync automatically to the directory for all family members."
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_business_category_input")
                    )
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isGu) "ફોન નંબર" else "Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("WhatsApp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                // Address & Location Section with Automatic PIN Code Lookup
                Text(
                    text = if (isGu) "સરનામું અને સ્થાન" else "Address & Location",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = RoyalMaroon
                )
                PinCodeAutoFillField(
                    pinCode = pinCode,
                    onPinCodeChange = { pinCode = it },
                    language = if (isGu) AppLanguage.GUJARATI else AppLanguage.ENGLISH,
                    showNativeVsCurrentToggle = false,
                    testTagPrefix = "business_pincode",
                    onAddressAutoFilled = { result ->
                        if (result.taluka.isNotBlank()) taluka = result.taluka
                        if (result.district.isNotBlank()) district = result.district
                        if (result.state.isNotBlank()) state = result.state
                        country = result.country.ifBlank { "India" }
                        if (city.isBlank()) {
                            city = result.taluka.ifBlank { result.district }
                        }
                        val formatted = buildString {
                            val parts = listOf(result.taluka, result.district, result.state, result.country)
                                .filter { it.isNotBlank() }
                                .distinct()
                            append(parts.joinToString(", "))
                            if (result.pinCode.isNotBlank()) append(" - ${result.pinCode}")
                        }
                        if (address.isBlank() || address == lastAutoFilledAddress) {
                            address = formatted
                            lastAutoFilledAddress = formatted
                        }
                    },
                    onPostOfficeSelected = { postOffice, _ ->
                        city = postOffice.name
                        if (postOffice.taluka.isNotBlank()) taluka = postOffice.taluka
                        if (postOffice.district.isNotBlank()) district = postOffice.district
                        if (postOffice.state.isNotBlank()) state = postOffice.state
                        country = postOffice.country.ifBlank { "India" }
                        val formatted = buildString {
                            val parts = listOf(postOffice.name, postOffice.taluka, postOffice.district, postOffice.state)
                                .filter { it.isNotBlank() }
                                .distinct()
                            append(parts.joinToString(", "))
                            if (pinCode.length == 6) append(" - $pinCode")
                        }
                        if (address.isBlank() || address == lastAutoFilledAddress) {
                            address = formatted
                            lastAutoFilledAddress = formatted
                        }
                    }
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text(if (isGu) "શહેર / ગામ" else "City / Village") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = taluka,
                        onValueChange = { taluka = it },
                        label = { Text(if (isGu) "તાલુકો" else "Taluka") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        label = { Text(if (isGu) "જિલ્લો" else "District") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state,
                        onValueChange = { state = it },
                        label = { Text(if (isGu) "રાજ્ય" else "State") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text(if (isGu) "દેશ" else "Country") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(if (isGu) "સંપૂર્ણ સરનામું (દુકાન / વિસ્તાર)" else "Full Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = discount,
                    onValueChange = { discount = it },
                    label = { Text(if (isGu) "પરિવાર ડિસ્કાઉન્ટ ઓફર" else "Family Discount Offer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it },
                    label = { Text(if (isGu) "સમય (ઉદા. 9 AM - 8 PM)" else "Opening Hours") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (isGu) "વિગત / સેવાઓ" else "Services / Description") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSave) {
                        val composedFallbackAddress = buildString {
                            val parts = listOf(taluka.trim(), district.trim(), state.trim(), country.trim())
                                .filter { it.isNotBlank() }
                                .distinct()
                            append(parts.joinToString(", "))
                            if (pinCode.trim().length == 6) {
                                if (isNotEmpty()) append(" - ")
                                append(pinCode.trim())
                            }
                        }
                        onSave(
                            FamilyBusiness(
                                id = initial?.id.orEmpty(),
                                businessName = name.trim(),
                                ownerName = owner.trim(),
                                category = resolvedCategory,
                                phone = phone.trim(),
                                whatsappNumber = whatsapp.trim().ifBlank { phone.trim() },
                                city = city.trim(),
                                address = address.trim().ifBlank { composedFallbackAddress },
                                mapsUrl = initial?.mapsUrl.orEmpty(),
                                website = initial?.website.orEmpty(),
                                logoUri = initial?.logoUri.orEmpty(),
                                familyDiscount = discount.trim(),
                                openingHours = hours.trim(),
                                description = desc.trim(),
                                verified = initial?.verified ?: true,
                                recommendations = initial?.recommendations ?: 0L,
                                createdAt = initial?.createdAt
                            )
                        )
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("save_business_button")
            ) {
                Text(if (isGu) "સેવ કરો" else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )

    if (showCategoryPicker) {
        SearchableCategoryPickerDialog(
            title = if (isGu) "વ્યવસાયની શ્રેણી પસંદ કરો" else "Select Business Category",
            isGu = isGu,
            customCategories = customCategoriesFromFirestore,
            selectedCategory = selectedCategory,
            includeAllOption = false,
            includeCustomCreationOption = true,
            onSelect = { chosen ->
                if (chosen != null) {
                    selectedCategory = chosen
                }
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false }
        )
    }
}

/**
 * Searchable Category Picker Dialog supporting all 30 bilingual options plus
 * any previously added custom categories from Firestore.
 */
@Composable
private fun SearchableCategoryPickerDialog(
    title: String,
    isGu: Boolean,
    customCategories: List<String>,
    selectedCategory: String?,
    includeAllOption: Boolean,
    includeCustomCreationOption: Boolean,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val allOptions = remember(customCategories, includeCustomCreationOption) {
        buildList {
            addAll(DEFAULT_SELECTABLE_BUSINESS_CATEGORIES)
            addAll(customCategories)
            if (includeCustomCreationOption) {
                add(CUSTOM_BUSINESS_CATEGORY_OPTION)
            }
        }
    }

    val filteredOptions = remember(allOptions, query, includeCustomCreationOption) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            allOptions
        } else {
            val matches = allOptions.filter { it.lowercase().contains(q) }
            // Always keep "➕ અન્ય (જાતે નવી શ્રેણી લખો)" reachable even if user's search has 0 matches!
            if (includeCustomCreationOption && CUSTOM_BUSINESS_CATEGORY_OPTION !in matches) {
                matches + CUSTOM_BUSINESS_CATEGORY_OPTION
            } else {
                matches
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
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
                        Text(if (isGu) "શ્રેણી શોધો (ડોક્ટર, ખેતી, કાપડ...)" else "Search category (Doctor, Farm, Shop...)")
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
                        .testTag("category_picker_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (includeAllOption && query.isBlank()) {
                        item(key = "__all__") {
                            val isSelected = selectedCategory == null
                            Surface(
                                onClick = { onSelect(null) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isGu) "બધી શ્રેણી બતાવો" else "Show All Categories",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }

                    items(filteredOptions, key = { it }) { option ->
                        val isCustomTrigger = option == CUSTOM_BUSINESS_CATEGORY_OPTION
                        val isSyncedCustom = option in customCategories
                        val isSelected = selectedCategory == option

                        Surface(
                            onClick = { onSelect(option) },
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isCustomTrigger -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                isSelected -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isSelected || isCustomTrigger) 1.5.dp else 1.dp,
                                color = when {
                                    isCustomTrigger -> MaterialTheme.colorScheme.primary
                                    isSelected -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(if (isCustomTrigger) "cat_option_custom_trigger" else "cat_option_$option")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCustomTrigger || isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCustomTrigger) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSyncedCustom) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = if (isGu) "કસ્ટમ" else "Custom",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
