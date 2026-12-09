package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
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
import com.example.data.BUSINESS_CATEGORIES
import com.example.data.FamilyBusiness
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.ui.theme.RoyalMaroon

/**
 * Tab 4: Family Business Hub (પરિવાર બિઝનેસ હબ)
 * Supports 17 categories, Verified badge, Family Discounts, Recommendations,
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
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredBusinesses = remember(businesses, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        businesses.filter { b ->
            val catOk = selectedCategory == null || b.category.equals(selectedCategory, ignoreCase = true)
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
        members.filter { m ->
            val hasWork = m.businessName.isNotBlank() || m.profession.isNotBlank()
            val catOk = selectedCategory == null ||
                m.profession.lowercase().contains(selectedCategory!!.lowercase().take(4)) ||
                m.businessName.lowercase().contains(selectedCategory!!.lowercase().take(4))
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
                    modifier = Modifier.fillMaxWidth().testTag("business_hub_search"),
                    placeholder = {
                        Text(
                            if (isGu) "બિઝનેસ, ડૉક્ટર, દુકાન, પ્લમ્બર કે શહેર શોધો..."
                            else "Search business, doctor, shop, plumber, city..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // 17 Categories Filter Row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(if (isGu) "બધી ૧૭ શ્રેણી" else "All 17 Categories") }
                        )
                    }
                    items(BUSINESS_CATEGORIES) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat) }
                        )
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
                                text = if (isGu) "હજી કોઈ બિઝનેસ લિસ્ટિંગ ઉમેરાયું નથી." else "No dedicated business listings yet.",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isGu) "નીચેના + બટનથી તમારી દુકાન, હોસ્પિટલ, ખેતી, કન્સ્ટ્રક્શન, મહિલા ઉદ્યોગ કે સેવાની વિગત ઉમેરો."
                                else "Tap '+' below to list your shop, clinic, agriculture, construction, women-led or home business.",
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
                            val mapUri = if (biz.mapsUrl.isNotBlank()) biz.mapsUrl
                            else "https://www.google.com/maps/search/?api=1&query=${Uri.encode("${biz.businessName} ${biz.address} ${biz.city}")}"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapUri))) }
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
                            ContactAndExportHelpers.shareText(context, cardText, biz.businessName)
                        },
                        onRecommend = { onRecommendBusiness(biz) },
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
                                    Icon(Icons.Filled.BusinessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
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
                                Text(
                                    text = listOf(m.displayName(language), m.profession, m.primaryLocation())
                                        .filter { it.isNotBlank() }
                                        .distinct()
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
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

    if (showAddDialog) {
        AddBusinessDialog(
            isGu = isGu,
            onDismiss = { showAddDialog = false },
            onSave = { biz -> onSaveBusiness(biz) { showAddDialog = false } }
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
                        text = listOf(business.category, business.ownerName, business.city)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text(
                    text = listOf(business.address, business.openingHours).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
private fun AddBusinessDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (FamilyBusiness) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(BUSINESS_CATEGORIES.first()) }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "નવો બિઝનેસ ઉમેરો" else "Add Family Business") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isGu) "બિઝનેસનું નામ *" else "Business Name *") }, singleLine = true)
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text(if (isGu) "માલિકનું નામ" else "Owner Name") }, singleLine = true)
                Text(if (isGu) "શ્રેણી પસંદ કરો" else "Select Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BUSINESS_CATEGORIES) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (isGu) "ફોન નંબર" else "Phone Number") }, singleLine = true)
                OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp") }, singleLine = true)
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(if (isGu) "શહેર / ગામ" else "City / Village") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(if (isGu) "સરનામું" else "Address") })
                OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text(if (isGu) "પરિવાર ડિસ્કાઉન્ટ ઓફર" else "Family Discount Offer") }, singleLine = true)
                OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text(if (isGu) "સમય (ઉદા. 9 AM - 8 PM)" else "Opening Hours") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (isGu) "વિગત / સેવાઓ" else "Services / Description") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            FamilyBusiness(
                                businessName = name.trim(),
                                ownerName = owner.trim(),
                                category = category,
                                phone = phone.trim(),
                                whatsappNumber = whatsapp.trim().ifBlank { phone.trim() },
                                city = city.trim(),
                                address = address.trim(),
                                familyDiscount = discount.trim(),
                                openingHours = hours.trim(),
                                description = desc.trim(),
                                verified = true
                            )
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text(if (isGu) "સેવ કરો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}
