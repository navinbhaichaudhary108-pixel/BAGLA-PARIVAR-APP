package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.CUSTOM_BUSINESS_CATEGORY_OPTION
import com.example.data.DEFAULT_SELECTABLE_BUSINESS_CATEGORIES
import com.example.data.FamilyBusiness
import com.example.data.FamilyMember
import com.example.data.UserRole
import com.example.domain.BusinessLocationHelper
import com.example.domain.CloudPhotoEncoder
import com.example.domain.ContactAndExportHelpers
import com.example.domain.CurrentLocationHelper
import com.example.domain.CurrentLocationResult
import com.example.ui.components.BusinessVisitingCardModal
import com.example.ui.components.ExecutiveBusinessCard
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.PinCodeAutoFillField
import com.example.ui.components.ShopInteractiveMapPickerDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.ui.text.input.KeyboardType
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmGoldContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Tab 4: Executive Bagla Parivar Business Directory (બગલા પરિવાર બિઝનેસ ડિરેક્ટરી)
 * - Royal header bar with "+ બિઝનેસ ઉમેરો"
 * - Search + City Filter Dropdown (શહેર મુજબ) + Category Filter (શ્રેણી મુજબ)
 * - 3-mode Exact Shop Map Location Picker (GPS / Interactive Map Pin / Google Maps Link)
 * - Owner / Super Admin gated Edit & Delete (all card fields fully editable)
 * - Dynamic per-user Star Rating & Review dialog
 * - Royal Maroon-and-Gold Digital Visiting Card Modal with PNG download, WhatsApp share & copy
 */
@Composable
fun BusinessHubScreen(
    language: AppLanguage,
    businesses: List<FamilyBusiness>,
    members: List<FamilyMember>,
    onSaveBusiness: (FamilyBusiness, () -> Unit) -> Unit,
    onRecommendBusiness: (FamilyBusiness) -> Unit,
    onRateBusiness: (FamilyBusiness, Int) -> Unit = { b, _ -> onRecommendBusiness(b) },
    onDeleteBusiness: (String) -> Unit,
    currentUserId: String = "",
    currentUserName: String = "",
    currentUserRole: UserRole = UserRole.FAMILY_MEMBER,
    isAdmin: Boolean = false,
    likedBusinessIds: Set<String> = emptySet()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isGu = language == AppLanguage.GUJARATI
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedCity by remember { mutableStateOf<String?>(null) }
    var showCityMenu by remember { mutableStateOf(false) }
    var showDirectoryCategoryPicker by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBusiness by remember { mutableStateOf<FamilyBusiness?>(null) }
    var visitingCardBusiness by remember { mutableStateOf<FamilyBusiness?>(null) }
    var ratingBusiness by remember { mutableStateOf<FamilyBusiness?>(null) }
    var pendingDeleteBusiness by remember { mutableStateOf<FamilyBusiness?>(null) }
    var dpPickerTargetBusiness by remember { mutableStateOf<FamilyBusiness?>(null) }

    // Direct 1-tap DP photo picker on Business Card (zero-permission Android Photo Picker)
    val cardDpPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = dpPickerTargetBusiness
        dpPickerTargetBusiness = null
        if (uri != null && target != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CloudPhotoEncoder.encodeForCloudSync(uri.toString(), maxDimension = 360)
                }
                if (encoded.isNotBlank()) {
                    onSaveBusiness(target.copy(logoUri = encoded)) {}
                }
            }
        }
    }

    // Custom categories synced from Firestore businesses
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

    // Unique City / Village options across registered businesses (excluding generic "India")
    val availableCities = remember(businesses) {
        businesses.map { it.city.trim() }
            .filter { c ->
                c.isNotBlank() &&
                    !c.equals("India", ignoreCase = true) &&
                    !c.equals("ભારત", ignoreCase = true)
            }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    // Match owner avatar photo from Family Directory when business logoUri is blank
    fun findOwnerPhotoUri(ownerName: String): String {
        val clean = ownerName.trim()
        if (clean.isBlank()) return ""
        return members.firstOrNull { m ->
            m.profilePhotoUri.isNotBlank() && (
                m.gujaratiName.equals(clean, ignoreCase = true) ||
                    m.fullName.equals(clean, ignoreCase = true) ||
                    m.gujaratiName.contains(clean, ignoreCase = true) ||
                    m.fullName.contains(clean, ignoreCase = true)
                )
        }?.profilePhotoUri.orEmpty()
    }

    val filteredBusinesses = remember(businesses, searchQuery, selectedCategory, selectedCity) {
        val q = searchQuery.trim().lowercase()
        businesses.filter { b ->
            val catOk = selectedCategory == null || b.category.trim().equals(selectedCategory, ignoreCase = true)
            val cityOk = selectedCity == null ||
                b.city.trim().equals(selectedCity, ignoreCase = true) ||
                b.address.lowercase().contains(selectedCity!!.lowercase())
            val qOk = q.isEmpty() ||
                b.businessName.lowercase().contains(q) ||
                b.subtitle.lowercase().contains(q) ||
                b.ownerName.lowercase().contains(q) ||
                b.category.lowercase().contains(q) ||
                b.city.lowercase().contains(q) ||
                b.address.lowercase().contains(q) ||
                b.description.lowercase().contains(q)
            catOk && cityOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Royal Top Header Bar
        item(key = "business_royal_header") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_directory_header"),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, BrightGold.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(DeepMaroon, RoyalMaroon)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (isGu) "બગલા પરિવાર બિઝનેસ ડિરેક્ટરી" else "Bagla Parivar Business Directory",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isGu) "પરિવારનો વિકાસ, પરિવારના સથવારે" else "Growing Together with Family",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrightGold,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrightGold,
                                contentColor = DeepMaroon
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("add_business_header_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isGu) "બિઝનેસ ઉમેરો" else "Add",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. Search Input
        item(key = "business_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_hub_search"),
                placeholder = {
                    Text(
                        if (isGu) "બિઝનેસ, ડૉક્ટર, ખેતી, કાપડ કે શહેર શોધો..."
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

        // 3. Smart Filters Row: City Filter Dropdown (શહેર મુજબ) + Category Filter (શ્રેણી મુજબ)
        item(key = "business_smart_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // City Filter Dropdown (શહેર મુજબ)
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            onClick = { showCityMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selectedCity != null) WarmGoldContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selectedCity != null) 1.3.dp else 1.dp,
                                color = if (selectedCity != null) SaffronGold else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("business_city_filter_dropdown")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationCity,
                                    contentDescription = if (isGu) "શહેર મુજબ" else "By City",
                                    tint = RoyalMaroon,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = selectedCity ?: if (isGu) "શહેર મુજબ" else "By City",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedCity != null) DeepMaroon else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showCityMenu,
                            onDismissRequest = { showCityMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isGu) "બધા શહેર / ગામ" else "All Cities / Villages",
                                        fontWeight = if (selectedCity == null) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedCity = null
                                    showCityMenu = false
                                }
                            )
                            availableCities.forEach { cityOption ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "📍 $cityOption",
                                            fontWeight = if (selectedCity == cityOption) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedCity = cityOption
                                        showCityMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Category Filter Picker (શ્રેણી મુજબ)
                    Surface(
                        onClick = { showDirectoryCategoryPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedCategory != null) WarmGoldContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (selectedCategory != null) 1.3.dp else 1.dp,
                            color = if (selectedCategory != null) SaffronGold else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("business_search_categories_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Category,
                                contentDescription = if (isGu) "શ્રેણી મુજબ" else "By Category",
                                tint = RoyalMaroon,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = selectedCategory ?: if (isGu) "શ્રેણી મુજબ" else "By Category",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedCategory != null) DeepMaroon else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Scrollable Top Category Chips with clean icons
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("business_category_chips_row")
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(if (isGu) "✨ બધી શ્રેણી" else "✨ All Categories") },
                            modifier = Modifier.testTag("business_cat_all")
                        )
                    }
                    items(allFilterCategories, key = { it }) { cat ->
                        val isCustom = cat in firestoreCustomCategories
                        val emoji = BusinessLocationHelper.categoryEmoji(cat)
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = {
                                Text(
                                    text = if (isCustom) "✨ $cat" else "$emoji $cat",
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

        // 4. Featured Family Business Listings Section
        item(key = "business_listings_heading") {
            Text(
                text = if (isGu) "પરિવારના વ્યવસાયો (${filteredBusinesses.size})" else "Family Businesses (${filteredBusinesses.size})",
                style = MaterialTheme.typography.titleSmall,
                color = RoyalMaroon,
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (filteredBusinesses.isEmpty()) {
            item(key = "business_empty") {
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
                            text = if (selectedCategory != null || selectedCity != null) {
                                if (isGu) "આ ફિલ્ટર મુજબ કોઈ બિઝનેસ મળ્યો નથી."
                                else "No businesses match the selected filter."
                            } else {
                                if (isGu) "હજી કોઈ બિઝનેસ ઉમેરાયો નથી."
                                else "No business listings added yet."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isGu) "ઉપરના '+ બિઝનેસ ઉમેરો' બટનથી તમારી દુકાન, ઓફિસ કે સેવાનું મેપ લોકેશન સાથે લિસ્ટિંગ ઉમેરો."
                            else "Tap '+ Add' above to list your shop, office, or service with exact map navigation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredBusinesses, key = { it.id }) { biz ->
                val canManage = BusinessLocationHelper.canManageBusiness(
                    business = biz,
                    currentUserId = currentUserId,
                    currentUserName = currentUserName,
                    currentUserRole = currentUserRole,
                    isSuperAdmin = isAdmin
                )
                val effectiveUserRating = biz.userRating(currentUserId.ifBlank { "local_device" })
                ExecutiveBusinessCard(
                    business = biz,
                    ownerPhotoUri = findOwnerPhotoUri(biz.ownerName),
                    isGu = isGu,
                    canManage = canManage,
                    isLiked = biz.id in likedBusinessIds || effectiveUserRating > 0,
                    onCall = {
                        ContactAndExportHelpers.dialPhone(context, biz.phone.ifBlank { biz.whatsappNumber })
                    },
                    onWhatsApp = {
                        ContactAndExportHelpers.openWhatsApp(
                            context,
                            biz.whatsappNumber.ifBlank { biz.phone },
                            if (isGu) "જય શ્રી કૃષ્ણ! બગલા પરિવાર બિઝનેસ ડિરેક્ટરીમાંથી '${biz.businessName}' બાબતે સંપર્ક કરું છું."
                            else "Namaste! Contacting '${biz.businessName}' via Bagla Parivar Business Directory."
                        )
                    },
                    onMap = {
                        val mapUrl = BusinessLocationHelper.resolveShopMapUrl(biz)
                        ContactAndExportHelpers.openExternalWebUrl(context, mapUrl)
                    },
                    onOpenVisitingCard = { visitingCardBusiness = biz },
                    onRecommend = { ratingBusiness = biz },
                    onChangePhoto = if (canManage) {
                        {
                            dpPickerTargetBusiness = biz
                            cardDpPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    } else {
                        null
                    },
                    onEdit = { editingBusiness = biz },
                    onDelete = { pendingDeleteBusiness = biz }
                )
            }
        }
    }

    // Interactive Star Rating & Like Dialog (live dynamic rating & review count)
    ratingBusiness?.let { bizToRate ->
        val latestBiz = businesses.firstOrNull { it.id == bizToRate.id } ?: bizToRate
        val userKey = currentUserId.ifBlank { "local_device" }
        val existingStars = latestBiz.userRating(userKey)
        BusinessRatingDialog(
            business = latestBiz,
            initialStars = existingStars,
            isGu = isGu,
            onDismiss = { ratingBusiness = null },
            onSubmitRating = { stars ->
                ratingBusiness = null
                onRateBusiness(latestBiz, stars)
            }
        )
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

    // Interactive Royal Digital Visiting Card Modal
    visitingCardBusiness?.let { biz ->
        val latestBiz = businesses.firstOrNull { it.id == biz.id } ?: biz
        BusinessVisitingCardModal(
            business = latestBiz,
            ownerPhotoUri = findOwnerPhotoUri(latestBiz.ownerName),
            language = language,
            onDismiss = { visitingCardBusiness = null }
        )
    }

    // Confirm Delete Business Dialog
    pendingDeleteBusiness?.let { bizToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBusiness = null },
            title = {
                Text(
                    text = if (isGu) "બિઝનેસ દૂર કરવો છે?" else "Delete Business?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (isGu) "શું તમે '${bizToDelete.businessName}' ને બિઝનેસ ડિરેક્ટરીમાંથી દૂર કરવા માંગો છો?"
                    else "Remove '${bizToDelete.businessName}' from the Business Directory?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = bizToDelete.id
                        pendingDeleteBusiness = null
                        onDeleteBusiness(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "દૂર કરો" else "Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBusiness = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }

    // Add Business Modal
    if (showAddDialog) {
        AddEditBusinessDialog(
            initial = null,
            ownerPhotoFallbackUri = findOwnerPhotoUri(currentUserName),
            isGu = isGu,
            currentUserId = currentUserId,
            defaultOwnerName = currentUserName,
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
            ownerPhotoFallbackUri = findOwnerPhotoUri(currentBiz.ownerName),
            isGu = isGu,
            currentUserId = currentUserId,
            defaultOwnerName = currentUserName,
            customCategoriesFromFirestore = firestoreCustomCategories,
            onDismiss = { editingBusiness = null },
            onSave = { updated ->
                editingBusiness = null
                onSaveBusiness(updated) {}
            }
        )
    }
}

@Composable
private fun AddEditBusinessDialog(
    initial: FamilyBusiness?,
    ownerPhotoFallbackUri: String = "",
    isGu: Boolean,
    currentUserId: String,
    defaultOwnerName: String,
    customCategoriesFromFirestore: List<String>,
    onDismiss: () -> Unit,
    onSave: (FamilyBusiness) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = !initial?.id.isNullOrBlank()

    var logoUri by remember { mutableStateOf(initial?.logoUri.orEmpty()) }
    var isEncodingLogo by remember { mutableStateOf(false) }
    val dpPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncodingLogo = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CloudPhotoEncoder.encodeForCloudSync(uri.toString(), maxDimension = 360)
                }
                if (encoded.isNotBlank()) {
                    logoUri = encoded
                }
                isEncodingLogo = false
            }
        }
    }

    var name by remember { mutableStateOf(initial?.businessName.orEmpty()) }
    var subtitle by remember { mutableStateOf(initial?.subtitle.orEmpty()) }
    var experienceYearsInput by remember {
        val expYears = initial?.experienceYears ?: 0
        mutableStateOf(if (expYears > 0) expYears.toString() else "")
    }
    var owner by remember { mutableStateOf(initial?.ownerName?.ifBlank { defaultOwnerName } ?: defaultOwnerName) }
    var categoryInput by remember {
        mutableStateOf(
            initial?.category?.takeIf { it.isNotBlank() }
                ?: DEFAULT_SELECTABLE_BUSINESS_CATEGORIES.first()
        )
    }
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

    // Exact Shop / Office Map Location state (GPS / Interactive Map Pin / Google Maps Link)
    val initialCoords = remember(initial) {
        val lat = initial?.lat
        val lng = initial?.lng
        if (BusinessLocationHelper.isValidCoordinates(lat, lng) && lat != null && lng != null) {
            lat to lng
        } else {
            BusinessLocationHelper.parseCoordinatesFromInput(initial?.mapsUrl.orEmpty())
        }
    }
    var shopLat by remember { mutableStateOf(initialCoords?.first) }
    var shopLng by remember { mutableStateOf(initialCoords?.second) }
    var mapsUrlInput by remember { mutableStateOf(initial?.mapsUrl.orEmpty()) }
    var fetchingGps by remember { mutableStateOf(false) }
    var locationNotice by remember { mutableStateOf<String?>(null) }
    var showInteractiveMapPicker by remember { mutableStateOf(false) }

    var discount by remember { mutableStateOf(initial?.familyDiscount.orEmpty()) }
    var hours by remember { mutableStateOf(initial?.openingHours.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }

    fun captureCurrentShopGps() {
        if (fetchingGps) return
        fetchingGps = true
        locationNotice = if (isGu) "હાલનું GPS લોકેશન મેળવી રહ્યા છીએ..." else "Fetching current GPS location..."
        scope.launch {
            when (val res = CurrentLocationHelper.fetchCurrentLocation(context)) {
                is CurrentLocationResult.Success -> {
                    shopLat = res.latitude
                    shopLng = res.longitude
                    mapsUrlInput = BusinessLocationHelper.buildGoogleMapsCoordinateUrl(res.latitude, res.longitude)
                    if (address.isBlank() && res.displayAddress.isNotBlank()) {
                        address = res.displayAddress
                    }
                    if (city.isBlank() && res.displayAddress.isNotBlank()) {
                        city = res.displayAddress.split(",").firstOrNull()?.trim().orEmpty()
                    }
                    locationNotice = if (isGu) {
                        "📍 દુકાનનું GPS લોકેશન સેટ થયું: ${String.format(Locale.US, "%.5f, %.5f", res.latitude, res.longitude)}"
                    } else {
                        "📍 Shop GPS captured: ${String.format(Locale.US, "%.5f, %.5f", res.latitude, res.longitude)}"
                    }
                }
                is CurrentLocationResult.Error -> {
                    locationNotice = if (isGu) res.gujaratiMessage else res.englishMessage
                }
            }
            fetchingGps = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            captureCurrentShopGps()
        } else {
            locationNotice = if (isGu) {
                "GPS પરમિશન મંજૂર ન થઈ. તમે નીચે 'મેપ પર પિન મૂકીને પસંદ કરો' અથવા Google Maps લિંક વાપરી શકો છો."
            } else {
                "Location permission denied. You can pick on the interactive map or paste a Google Maps link below."
            }
        }
    }

    fun requestGpsOrCapture() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            captureCurrentShopGps()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val resolvedCategory = categoryInput.trim().take(120)
    val parsedExperienceYears = experienceYearsInput.trim().toIntOrNull()?.coerceIn(0, 100) ?: 0
    val canSave = name.isNotBlank() && resolvedCategory.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) {
                    if (isGu) "✏️ બિઝનેસ સુધારો" else "✏️ Edit Business"
                } else {
                    if (isGu) "+ નવો બિઝનેસ ઉમેરો" else "+ Add Family Business"
                },
                fontWeight = FontWeight.ExtraBold,
                color = RoyalMaroon
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // DP / Business Profile Photo Selector
                val previewPhotoUri = logoUri.ifBlank { ownerPhotoFallbackUri }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarmGoldContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(WarmGoldContainer.copy(alpha = 0.6f))
                                .border(2.dp, SaffronGold, CircleShape)
                                .clickable(enabled = !isEncodingLogo) {
                                    dpPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("business_edit_dp_preview"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (previewPhotoUri.isNotBlank()) {
                                AsyncImage(
                                    model = previewPhotoUri,
                                    contentDescription = if (isGu) "બિઝનેસ DP ફોટો" else "Business DP Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_business_owner_avatar_1797129174499),
                                    contentDescription = if (isGu) "બિઝનેસ DP ફોટો" else "Business DP Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            if (isEncodingLogo) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isGu) "બિઝનેસ DP / લોગો ફોટો" else "Business DP / Logo Photo",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepMaroon
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        dpPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isEncodingLogo,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, RoyalMaroon),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("business_edit_pick_photo_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoCamera,
                                        contentDescription = null,
                                        tint = RoyalMaroon,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (isGu) "ફોટો સેટ કરો" else "Set Photo",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalMaroon
                                    )
                                }
                                if (logoUri.isNotBlank()) {
                                    TextButton(
                                        onClick = { logoUri = "" },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("business_edit_remove_photo_btn")
                                    ) {
                                        Text(
                                            text = if (isGu) "હટાવો" else "Remove",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(160) },
                    label = { Text(if (isGu) "બિઝનેસનું નામ *" else "Business Name *") },
                    placeholder = { Text(if (isGu) "ઉદા. Okhabhai LIC Office" else "e.g. Okhabhai LIC Office") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_name_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it.take(180) },
                    label = { Text(if (isGu) "સબટાઇટલ / ટેગલાઇન / ભૂમિકા" else "Subtitle / Tagline / Role") },
                    placeholder = {
                        Text(
                            if (isGu) "ઉદા. નવીન ચૌધરી — LIC એડવાઇઝર & ફાઇનાન્સિયલ કન્સલ્ટન્ટ"
                            else "e.g. Navin Chaudhary — LIC Advisor & Financial Consultant"
                        )
                    },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_subtitle_input")
                )
                OutlinedTextField(
                    value = experienceYearsInput,
                    onValueChange = { raw ->
                        experienceYearsInput = raw.filter { it.isDigit() }.take(3)
                    },
                    label = { Text(if (isGu) "અનુભવના વર્ષો (Years of Experience)" else "Years of Experience") },
                    placeholder = { Text(if (isGu) "ઉદા. 10" else "e.g. 10") },
                    supportingText = {
                        if (parsedExperienceYears > 0) {
                            Text(
                                text = if (isGu) "કાર્ડ બેજ પર '$parsedExperienceYears+ વર્ષનો અનુભવ' દેખાશે"
                                else "Displays as '$parsedExperienceYears+ Yrs Exp' on card badge"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_experience_input")
                )
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it.take(120) },
                    label = { Text(if (isGu) "માલિકનું નામ" else "Owner Name") },
                    placeholder = { Text(if (isGu) "ઉદા. નવીનભાઈ કાનાભાઈ ચૌધરી" else "Owner full name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_owner_input")
                )

                // Editable Category / Department Tag with 1-tap Preset Picker
                OutlinedTextField(
                    value = categoryInput,
                    onValueChange = { categoryInput = it.take(120) },
                    label = { Text(if (isGu) "શ્રેણી / વિભાગ ટેગ *" else "Category / Department Tag *") },
                    placeholder = {
                        Text(
                            if (isGu) "ઉદા. વીમા, ફાઇનાન્સ & બચત આયોજન (Insurance & Savings)"
                            else "e.g. Insurance, Finance & Savings"
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { showCategoryPicker = true },
                            modifier = Modifier.testTag("business_category_selector")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Category,
                                contentDescription = if (isGu) "યાદીમાંથી શ્રેણી પસંદ કરો" else "Pick preset category",
                                tint = RoyalMaroon
                            )
                        }
                    },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("business_category_input")
                )
                TextButton(
                    onClick = { showCategoryPicker = true },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = RoyalMaroon,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isGu) "તૈયાર શ્રેણી યાદીમાંથી પસંદ કરો" else "Choose from standard categories",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = RoyalMaroon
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

                // Dedicated Exact Shop / Office Map Location Picker Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarmGoldContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_map_location_section")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = LocationPinAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isGu) "દુકાન / ઓફિસનું મેપ લોકેશન" else "Shop / Office Map Location",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepMaroon
                            )
                        }

                        // Option 1: One-tap Current GPS Location
                        Button(
                            onClick = { requestGpsOrCapture() },
                            enabled = !fetchingGps,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalMaroon,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("shop_gps_capture_btn")
                        ) {
                            if (fetchingGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "હાલનું GPS લોકેશન સેટ કરો" else "Use Current GPS Location",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        // Option 2: Pick on Interactive Map (Tap / Drag Pin)
                        OutlinedButton(
                            onClick = { showInteractiveMapPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, RoyalMaroon),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("shop_interactive_map_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Map,
                                contentDescription = null,
                                tint = RoyalMaroon,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "મેપ પર પિન મૂકીને પસંદ કરો" else "Pick on Interactive Map",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = RoyalMaroon,
                                maxLines = 1
                            )
                        }

                        // Option 3: Paste Google Maps URL / Coordinates
                        OutlinedTextField(
                            value = mapsUrlInput,
                            onValueChange = { raw ->
                                mapsUrlInput = raw
                                BusinessLocationHelper.parseCoordinatesFromInput(raw)?.let { (la, ln) ->
                                    shopLat = la
                                    shopLng = ln
                                }
                            },
                            label = {
                                Text(if (isGu) "Google Maps લિંક / કોઓર્ડિનેટ્સ" else "Google Maps Link / Coordinates")
                            },
                            placeholder = {
                                Text(if (isGu) "https://maps.google.com/... પેસ્ટ કરો" else "Paste Google Maps URL...")
                            },
                            leadingIcon = {
                                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_maps_url_input")
                        )

                        if (BusinessLocationHelper.isValidCoordinates(shopLat, shopLng)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF15803D).copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "📍 ${String.format(Locale.US, "%.5f, %.5f", shopLat, shopLng)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF15803D)
                                    )
                                    TextButton(
                                        onClick = {
                                            val lat = shopLat
                                            val lng = shopLng
                                            if (lat != null && lng != null) {
                                                val previewUrl = BusinessLocationHelper.buildGoogleMapsCoordinateUrl(lat, lng)
                                                ContactAndExportHelpers.openExternalWebUrl(context, previewUrl)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = if (isGu) "મેપ ચકાસો" else "Preview",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        locationNotice?.let { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepMaroon
                            )
                        }
                    }
                }

                // Address & Location Section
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
                    onAddressAutoFilled = { },
                    onPostOfficeSelected = { _, _ -> }
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text(if (isGu) "શહેર / ગામ" else "City / Village") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(if (isGu) "સંપૂર્ણ સરનામું (દુકાન / વિસ્તાર)" else "Full Shop / Area Address") },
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
                            val parts = listOf(taluka.trim(), district.trim(), state.trim())
                                .filter { it.isNotBlank() }
                                .distinct()
                            append(parts.joinToString(", "))
                            if (pinCode.trim().length == 6) {
                                if (isNotEmpty()) append(" - ")
                                append(pinCode.trim())
                            }
                        }
                        val curLat = shopLat
                        val curLng = shopLng
                        val finalCoords = if (BusinessLocationHelper.isValidCoordinates(curLat, curLng) && curLat != null && curLng != null) {
                            curLat to curLng
                        } else {
                            BusinessLocationHelper.parseCoordinatesFromInput(mapsUrlInput)
                        }
                        val finalMapsUrl = when {
                            finalCoords != null -> BusinessLocationHelper.buildGoogleMapsCoordinateUrl(
                                finalCoords.first,
                                finalCoords.second
                            )
                            mapsUrlInput.isNotBlank() -> mapsUrlInput.trim()
                            else -> initial?.mapsUrl.orEmpty()
                        }
                        val ownerUid = initial?.createdByUserId
                            ?.ifBlank { BusinessLocationHelper.extractOwnerUidFromWebsite(initial.website) }
                            ?.ifBlank { currentUserId }
                            ?: currentUserId

                        onSave(
                            FamilyBusiness(
                                id = initial?.id.orEmpty(),
                                businessName = name.trim(),
                                subtitle = subtitle.trim(),
                                ownerName = owner.trim(),
                                category = resolvedCategory,
                                phone = phone.trim(),
                                whatsappNumber = whatsapp.trim().ifBlank { phone.trim() },
                                city = city.trim(),
                                address = address.trim().ifBlank { composedFallbackAddress },
                                mapsUrl = finalMapsUrl,
                                lat = finalCoords?.first,
                                lng = finalCoords?.second,
                                createdByUserId = ownerUid,
                                website = BusinessLocationHelper.encodeOwnerUidInWebsite(
                                    existingWebsite = initial?.website.orEmpty(),
                                    ownerUid = ownerUid
                                ),
                                logoUri = logoUri.trim(),
                                familyDiscount = discount.trim(),
                                openingHours = hours.trim(),
                                description = desc.trim(),
                                verified = initial?.verified ?: true,
                                experienceYears = parsedExperienceYears,
                                recommendations = initial?.recommendations ?: 0L,
                                ratingSum = initial?.ratingSum ?: 0L,
                                ratingCount = initial?.ratingCount ?: 0L,
                                ratingsByUser = initial?.ratingsByUser ?: emptyMap(),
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
            selectedCategory = categoryInput,
            includeAllOption = false,
            includeCustomCreationOption = false,
            onSelect = { chosen ->
                if (!chosen.isNullOrBlank()) {
                    categoryInput = chosen
                }
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showInteractiveMapPicker) {
        ShopInteractiveMapPickerDialog(
            initialLat = shopLat,
            initialLng = shopLng,
            isGu = isGu,
            onDismiss = { showInteractiveMapPicker = false },
            onLocationConfirmed = { lat, lng, resolvedAddr ->
                shopLat = lat
                shopLng = lng
                mapsUrlInput = BusinessLocationHelper.buildGoogleMapsCoordinateUrl(lat, lng)
                if (!resolvedAddr.isNullOrBlank()) {
                    if (address.isBlank()) address = resolvedAddr
                    if (city.isBlank()) city = resolvedAddr.split(",").firstOrNull()?.trim().orEmpty()
                }
                locationNotice = if (isGu) {
                    "🗺️ મેપ પર પિન સેટ થયો: ${String.format(Locale.US, "%.5f, %.5f", lat, lng)}"
                } else {
                    "🗺️ Map pin set: ${String.format(Locale.US, "%.5f, %.5f", lat, lng)}"
                }
                showInteractiveMapPicker = false
            }
        )
    }
}

/**
 * Searchable Category Picker Dialog supporting all 30 bilingual options + icons + custom Firestore categories.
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
                        Text(if (isGu) "શ્રેણી શોધો (ડૉક્ટર, ખેતી, કાપડ...)" else "Search category (Doctor, Farm, Shop...)")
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
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isGu) "✨ બધી શ્રેણી બતાવો" else "✨ Show All Categories",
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
                        val emoji = if (isCustomTrigger) "" else "${BusinessLocationHelper.categoryEmoji(option)} "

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
                                    text = "$emoji$option",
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

/**
 * Interactive Star Rating & Like Dialog for real-time dynamic business reviews.
 * Users can tap 1–5 stars (defaults to 5 stars for instant 1-tap like/rating) or remove their rating.
 */
@Composable
private fun BusinessRatingDialog(
    business: FamilyBusiness,
    initialStars: Int,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSubmitRating: (Int) -> Unit
) {
    var selectedStars by remember(business.id, initialStars) {
        mutableStateOf(if (initialStars in 1..5) initialStars else 5)
    }
    val totalReviews = business.effectiveReviewCount()
    val avgRating = business.effectiveAverageRating()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isGu) "બિઝનેસ રેટિંગ અને લાઇક" else "Rate & Like Business",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = RoyalMaroon
                )
                Text(
                    text = business.businessName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmGoldContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (totalReviews > 0L) {
                            val avgStr = String.format(Locale.US, "%.1f", avgRating)
                            if (isGu) "હાલનું રેટિંગ: ★ $avgStr ($totalReviews રિવ્યૂ)"
                            else "Current Rating: ★ $avgStr ($totalReviews Reviews)"
                        } else {
                            if (isGu) "હજી સુધી કોઈ રિવ્યૂ નથી — પ્રથમ રિવ્યૂ આપો!"
                            else "No reviews yet — be the first to rate!"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeepMaroon,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (star in 1..5) {
                        IconButton(
                            onClick = { selectedStars = star },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("business_rating_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= selectedStars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$star stars",
                                tint = if (star <= selectedStars) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Text(
                    text = when (selectedStars) {
                        5 -> if (isGu) "5★ ઉત્તમ સેવા (લાઇક)" else "5★ Excellent Service"
                        4 -> if (isGu) "4★ ખૂબ સરસ" else "4★ Very Good"
                        3 -> if (isGu) "3★ સારું" else "3★ Good"
                        2 -> if (isGu) "2★ સાધારણ" else "2★ Fair"
                        else -> if (isGu) "1★ સુધારાની જરૂર" else "1★ Needs Improvement"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = DeepMaroon
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitRating(selectedStars) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("business_rating_submit_btn")
            ) {
                Text(
                    text = if (isGu) "રેટિંગ સેવ કરો" else "Save Rating",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialStars > 0) {
                    TextButton(
                        onClick = { onSubmitRating(0) },
                        modifier = Modifier.testTag("business_rating_remove_btn")
                    ) {
                        Text(
                            text = if (isGu) "હટાવો" else "Remove",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        }
    )
}
