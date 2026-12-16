package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ActivityLog
import com.example.data.AppLanguage
import com.example.data.BLOOD_GROUPS
import com.example.data.CommunityRecord
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.HEALTH_RECORD_TYPES
import com.example.data.HealthRecord
import com.example.data.SEVA_CATEGORIES
import com.example.data.VyavaharEntry
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.ui.theme.RoyalMaroon

enum class PrivateModuleType {
    HEALTH_VAULT,
    VYAVAHAR_DIARY,
    MATRIMONIAL,
    SEVA_EXCHANGE,
    NOTIFICATIONS_BULLETIN
}

/**
 * Private & Special Modules:
 * 1. Owner-Only Private Health Vault
 * 2. Owner-Only Private Vyavahar Diary (with Search, Edit, Totals & PDF Export)
 * 3. Consent-Gated Family Matrimonial Biodata
 * 4. "પરિવાર સેવા – આપ-લે" Free Resource Exchange
 * 5. Notification Center & Family Bulletin
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateModulesScreen(
    moduleType: PrivateModuleType,
    language: AppLanguage,
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    activityLogs: List<ActivityLog>,
    healthRecords: List<HealthRecord>,
    vyavaharEntries: List<VyavaharEntry>,
    communityRecords: List<CommunityRecord>,
    onSaveHealthRecord: (HealthRecord, () -> Unit) -> Unit,
    onDeleteHealthRecord: (String) -> Unit,
    onSaveVyavaharEntry: (VyavaharEntry, () -> Unit) -> Unit,
    onDeleteVyavaharEntry: (String) -> Unit,
    onSaveCommunityRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteCommunityRecord: (String) -> Unit,
    currentUserName: String = "",
    onMarkBulletinSeen: () -> Unit = {},
    onBack: () -> Unit
) {
    if (moduleType == PrivateModuleType.NOTIFICATIONS_BULLETIN) {
        FamilyBulletinScreen(
            language = language,
            members = members,
            events = events,
            activityLogs = activityLogs,
            communityRecords = communityRecords,
            currentUserName = currentUserName,
            onSaveCommunityRecord = onSaveCommunityRecord,
            onDeleteCommunityRecord = onDeleteCommunityRecord,
            onMarkNoticesSeen = onMarkBulletinSeen,
            onBack = onBack
        )
        return
    }
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var showAddHealth by remember { mutableStateOf(false) }
    var editingVyavahar by remember { mutableStateOf<VyavaharEntry?>(null) }
    var showAddVyavahar by remember { mutableStateOf(false) }
    var showAddMatrimonial by remember { mutableStateOf(false) }
    var showAddSeva by remember { mutableStateOf(false) }
    var searchQuery by remember(moduleType) { mutableStateOf("") }
    var selectedFilter by remember(moduleType) { mutableStateOf<String?>(null) }
    var exportNote by remember { mutableStateOf<String?>(null) }

    val screenTitle = when (moduleType) {
        PrivateModuleType.HEALTH_VAULT -> if (isGu) "ખાનગી હેલ્થ વોલ્ટ (માત્ર તમારા માટે)" else "Private Health Vault (Owner-Only)"
        PrivateModuleType.VYAVAHAR_DIARY -> if (isGu) "ખાનગી વ્યવહાર ડાયરી" else "Private Vyavahar Diary"
        PrivateModuleType.MATRIMONIAL -> if (isGu) "લગ્ન પરિચય (સંમતિ આધારિત)" else "Family Matrimonial (Consent-Gated)"
        PrivateModuleType.SEVA_EXCHANGE -> if (isGu) "પરિવાર સેવા – આપ-લે" else "Parivar Seva – Free Exchange"
        PrivateModuleType.NOTIFICATIONS_BULLETIN -> if (isGu) "પરિવાર બુલેટિન & સૂચનાઓ" else "Family Bulletin & Notifications"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screenTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("private_module_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (moduleType != PrivateModuleType.NOTIFICATIONS_BULLETIN) {
                FloatingActionButton(
                    onClick = {
                        when (moduleType) {
                            PrivateModuleType.HEALTH_VAULT -> showAddHealth = true
                            PrivateModuleType.VYAVAHAR_DIARY -> {
                                editingVyavahar = null
                                showAddVyavahar = true
                            }
                            PrivateModuleType.MATRIMONIAL -> showAddMatrimonial = true
                            PrivateModuleType.SEVA_EXCHANGE -> showAddSeva = true
                            PrivateModuleType.NOTIFICATIONS_BULLETIN -> Unit
                        }
                    },
                    containerColor = RoyalMaroon,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("private_module_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add")
                }
            }
        }
    ) { padding ->
        when (moduleType) {
            PrivateModuleType.HEALTH_VAULT -> {
                val filtered = healthRecords.filter { selectedFilter == null || it.recordType == selectedFilter }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OwnerOnlyPrivacyBanner(
                            text = if (isGu) "સંપૂર્ણ પ્રાઇવસી: તમારા હેલ્થ રિપોર્ટ્સ, પ્રિસ્ક્રિપ્શન અને ડૉક્ટર સંપર્ક ફક્ત તમારા જ એકાઉન્ટમાં સુરક્ષિત છે — અન્ય કોઈ સભ્ય કે એડમિન પણ તેને જોઈ શકતા નથી."
                            else "Strict Owner-Only Privacy: Your health reports, prescriptions & doctor contacts are locked exclusively to your account (inaccessible even to admins)."
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedFilter == null,
                                    onClick = { selectedFilter = null },
                                    label = { Text(if (isGu) "બધા (${healthRecords.size})" else "All (${healthRecords.size})") }
                                )
                            }
                            items(HEALTH_RECORD_TYPES) { type ->
                                FilterChip(
                                    selected = selectedFilter == type,
                                    onClick = { selectedFilter = if (selectedFilter == type) null else type },
                                    label = { Text(type.replace('_', ' ')) }
                                )
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            PrivateEmptyCard(
                                icon = Icons.Filled.MedicalServices,
                                text = if (isGu) "હજી કોઈ હેલ્થ રેકોર્ડ નથી. + બટનથી રિપોર્ટ, પ્રિસ્ક્રિપ્શન, ડૉક્ટર નંબર કે મેડિકલ સાધન ઉમેરો."
                                else "No health records yet. Tap '+' to store reports, prescriptions, doctor contacts, or medical equipment."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { rec ->
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (rec.attachmentUri.isNotBlank()) {
                                        AsyncImage(
                                            model = rec.attachmentUri,
                                            contentDescription = rec.title,
                                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                listOf(rec.recordType.replace('_', ' '), rec.memberName, rec.recordDate, rec.bloodGroup.takeIf { it != "UNKNOWN" })
                                                    .filter { !it.isNullOrBlank() }
                                                    .joinToString(" • "),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { onDeleteHealthRecord(rec.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete")
                                        }
                                    }
                                    if (rec.doctorName.isNotBlank() || rec.doctorPhone.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("🩺 ${rec.doctorName} ${rec.doctorPhone}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            if (rec.doctorPhone.isNotBlank()) {
                                                IconButton(onClick = { ContactAndExportHelpers.dialPhone(context, rec.doctorPhone) }) {
                                                    Icon(Icons.Filled.Call, contentDescription = "Call Doctor", tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                    }
                                    if (rec.notes.isNotBlank()) {
                                        Text(rec.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PrivateModuleType.VYAVAHAR_DIARY -> {
                val filtered = remember(vyavaharEntries, searchQuery, selectedFilter) {
                    val q = searchQuery.trim().lowercase()
                    vyavaharEntries.filter { v ->
                        val typeOk = selectedFilter == null || v.transactionType == selectedFilter
                        val qOk = q.isEmpty() ||
                            v.eventName.lowercase().contains(q) ||
                            v.personName.lowercase().contains(q) ||
                            v.notes.lowercase().contains(q)
                        typeOk && qOk
                    }
                }
                val totalGiven = vyavaharEntries.filter { it.transactionType == "GIVEN" }.sumOf { it.amount }
                val totalReceived = vyavaharEntries.filter { it.transactionType == "RECEIVED" }.sumOf { it.amount }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OwnerOnlyPrivacyBanner(
                            text = if (isGu) "ખાનગી વ્યવહાર ડાયરી: તમારો વ્યવહાર હિસાબ ફક્ત તમને જ દેખાય છે (અન્ય કોઈ સભ્ય કે એડમિન જોઈ શકતા નથી)."
                            else "Strict Owner-Only Vyavahar Diary: Visible exclusively to your account (never shared with anyone)."
                        )
                    }
                    // Summary Cards
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(if (isGu) "કુલ આપેલ (Given)" else "Total Given", style = MaterialTheme.typography.labelMedium)
                                    Text("₹${totalGiven.toLong()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(if (isGu) "કુલ મળેલ (Received)" else "Total Received", style = MaterialTheme.typography.labelMedium)
                                    Text("₹${totalReceived.toLong()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.weight(1f).testTag("vyavahar_search"),
                                placeholder = { Text(if (isGu) "વ્યક્તિ કે પ્રસંગ શોધો..." else "Search person or event...") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Button(
                                onClick = {
                                    val res = ContactAndExportHelpers.exportVyavaharPdf(context, filtered, language)
                                    exportNote = if (res.isSuccess) {
                                        if (isGu) "વ્યવહાર PDF રિપોર્ટ તૈયાર થઈ ગયો!" else "Vyavahar PDF exported!"
                                    } else {
                                        if (isGu) "PDF બનાવવામાં ભૂલ આવી." else "PDF export failed."
                                    }
                                },
                                enabled = filtered.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                                modifier = Modifier.testTag("vyavahar_pdf_export")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                        }
                        if (exportNote != null) {
                            Text(exportNote!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null }, label = { Text(if (isGu) "બધા" else "All") })
                            FilterChip(selected = selectedFilter == "GIVEN", onClick = { selectedFilter = if (selectedFilter == "GIVEN") null else "GIVEN" }, label = { Text(if (isGu) "આપેલ" else "Given") })
                            FilterChip(selected = selectedFilter == "RECEIVED", onClick = { selectedFilter = if (selectedFilter == "RECEIVED") null else "RECEIVED" }, label = { Text(if (isGu) "મળેલ" else "Received") })
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            PrivateEmptyCard(
                                icon = Icons.Filled.Lock,
                                text = if (isGu) "કોઈ વ્યવહાર નોંધ નથી. + બટનથી ઉદા. 'રમેશભાઈના દીકરાના લગ્નમાં ₹1100 વ્યવહાર કર્યો' જેવી નોંધ ઉમેરો."
                                else "No Vyavahar entries yet. Tap '+' to add a private wedding/social gift record."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { entry ->
                            val isGiven = entry.transactionType == "GIVEN"
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(entry.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${entry.eventName} • ${entry.entryDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (entry.notes.isNotBlank()) {
                                            Text(entry.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${if (isGiven) "-" else "+"}₹${entry.amount.toLong()}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isGiven) MaterialTheme.colorScheme.error else Color(0xFF1B8A4B)
                                        )
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    editingVyavahar = entry
                                                    showAddVyavahar = true
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(onClick = { onDeleteVyavaharEntry(entry.id) }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PrivateModuleType.MATRIMONIAL -> {
                val profiles = communityRecords.filter { it.moduleType == "MATRIMONIAL" && it.consentGiven }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OwnerOnlyPrivacyBanner(
                            text = if (isGu) "સંમતિ આધારિત લગ્ન પરિચય: ફક્ત સંબંધિત પરિવારની સ્પષ્ટ સંમતિ (Consent) ધરાવતા બાયોડેટા જ અહીં પ્રદર્શિત થાય છે."
                            else "Consent-Gated Matrimonial Section: Only biodata profiles with explicit family consent are displayed."
                        )
                    }
                    if (profiles.isEmpty()) {
                        item {
                            PrivateEmptyCard(
                                icon = Icons.Filled.Favorite,
                                text = if (isGu) "હજી કોઈ લગ્ન પરિચય બાયોડેટા ઉમેરાયો નથી. સંમતિ સાથે + બટનથી ઉમેરો."
                                else "No consented matrimonial biodata yet. Tap '+' to add with explicit consent."
                            )
                        }
                    } else {
                        items(profiles, key = { it.id }) { p ->
                            BiodataOrSevaCard(p, language, onDelete = { onDeleteCommunityRecord(p.id) })
                        }
                    }
                }
            }

            PrivateModuleType.SEVA_EXCHANGE -> {
                val sevaItems = communityRecords.filter {
                    it.moduleType == "SEVA_EXCHANGE" &&
                        !it.category.startsWith("EVENT_SEVA:") &&
                        (selectedFilter == null || it.category == selectedFilter)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = if (isGu) "પરિવાર સેવા – આપ-લે: જૂના પુસ્તકો, શાળા સામગ્રી, ફર્નિચર, ઘરેલુ કે ખેતીના સાધનો પરિવારના જરૂરિયાતમંદ સભ્યોને નિઃશુલ્ક આપીને મદદ કરો."
                                else "Parivar Seva Exchange: Freely share reusable books, school kits, furniture, household or farming tools within Bagla Parivar.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null }, label = { Text(if (isGu) "બધી વસ્તુઓ" else "All Items") })
                            }
                            items(SEVA_CATEGORIES) { c ->
                                FilterChip(selected = selectedFilter == c, onClick = { selectedFilter = if (selectedFilter == c) null else c }, label = { Text(c) })
                            }
                        }
                    }
                    if (sevaItems.isEmpty()) {
                        item {
                            PrivateEmptyCard(
                                icon = Icons.Filled.VolunteerActivism,
                                text = if (isGu) "હજી કોઈ 'આપ-લે' વસ્તુ ઉમેરાઈ નથી. + બટનથી ઉપલબ્ધ પુસ્તકો કે સાધન ઉમેરો."
                                else "No items listed yet. Tap '+' to offer books, furniture, or reusable items for free."
                            )
                        }
                    } else {
                        items(sevaItems, key = { it.id }) { item ->
                            BiodataOrSevaCard(item, language, onDelete = { onDeleteCommunityRecord(item.id) })
                        }
                    }
                }
            }

            PrivateModuleType.NOTIFICATIONS_BULLETIN -> {
                val upcomingCelebrations = remember(members) { FamilyInsightsHelper.upcomingCelebrations(members).take(10) }
                val activeSos = remember(communityRecords) { communityRecords.filter { it.moduleType == "SOS_ALERT" && it.status == "ACTIVE" } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeSos.isNotEmpty()) {
                        item {
                            Text(if (isGu) "🚨 સક્રિય ઇમરજન્સી SOS" else "🚨 Active SOS Alerts", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                        items(activeSos, key = { "ns_${it.id}" }) { sos ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(sos.displayTitle(language), fontWeight = FontWeight.Bold)
                                    Text("${sos.location} • ${sos.details}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        Text(if (isGu) "🎂 આગામી જન્મદિવસ & વર્ષગાંઠ" else "🎂 Upcoming Birthdays & Anniversaries", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    if (upcomingCelebrations.isEmpty()) {
                        item {
                            PrivateEmptyCard(Icons.Filled.Notifications, if (isGu) "કોઈ આગામી જન્મદિવસ કે વર્ષગાંઠ નોંધાયેલ નથી." else "No upcoming celebrations recorded.")
                        }
                    } else {
                        items(upcomingCelebrations, key = { "nc_${it.member.id}_${it.isBirthday}" }) { cel ->
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cel.member.displayName(language), fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (cel.isBirthday) (if (isGu) "જન્મદિવસ • ${cel.dateString}" else "Birthday • ${cel.dateString}")
                                            else (if (isGu) "લગ્ન વર્ષગાંઠ • ${cel.dateString}" else "Anniversary • ${cel.dateString}"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
                                        Text(
                                            if (cel.daysRemaining == 0) (if (isGu) "આજે!" else "Today!") else "${cel.daysRemaining}d",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (events.isNotEmpty()) {
                        item {
                            Text(if (isGu) "📢 તાજેતરના પ્રસંગો & સૂચનાઓ" else "📢 Recent Events & Notices", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        items(events.take(8), key = { "ne_${it.id}" }) { ev ->
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(ev.displayTitle(language), fontWeight = FontWeight.SemiBold)
                                    Text("${ev.eventDate} • ${ev.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (activityLogs.isNotEmpty()) {
                        item {
                            Text(if (isGu) "📋 તાજેતરની પ્રવૃત્તિઓ (Audit Log)" else "📋 Recent Family Activity", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        items(activityLogs.take(10), key = { "nl_${it.id}" }) { log ->
                            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${log.action}: ${log.summary}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    if (log.actorName.isNotBlank()) {
                                        Text(log.actorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHealth) {
        AddHealthRecordDialog(isGu = isGu, onDismiss = { showAddHealth = false }) { rec ->
            onSaveHealthRecord(rec) { showAddHealth = false }
        }
    }
    if (showAddVyavahar) {
        AddEditVyavaharDialog(initial = editingVyavahar, isGu = isGu, onDismiss = { showAddVyavahar = false }) { entry ->
            onSaveVyavaharEntry(entry) { showAddVyavahar = false }
        }
    }
    if (showAddMatrimonial) {
        AddMatrimonialDialog(isGu = isGu, onDismiss = { showAddMatrimonial = false }) { rec ->
            onSaveCommunityRecord(rec) { showAddMatrimonial = false }
        }
    }
    if (showAddSeva) {
        AddSevaDialog(isGu = isGu, onDismiss = { showAddSeva = false }) { rec ->
            onSaveCommunityRecord(rec) { showAddSeva = false }
        }
    }
}

@Composable
private fun OwnerOnlyPrivacyBanner(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PrivateEmptyCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = RoyalMaroon, modifier = Modifier.size(36.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun BiodataOrSevaCard(
    record: CommunityRecord,
    language: AppLanguage,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (record.photoUri.isNotBlank()) {
                AsyncImage(
                    model = record.photoUri,
                    contentDescription = record.displayTitle(language),
                    modifier = Modifier.fillMaxWidth().height(165.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(record.displayTitle(language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        listOf(record.category, record.subtitle, record.location).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete")
                }
            }
            if (record.details.isNotBlank()) {
                Text(record.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (record.publicContact.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { ContactAndExportHelpers.dialPhone(context, record.publicContact) }) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "કોલ" else "Call")
                    }
                    Button(
                        onClick = { ContactAndExportHelpers.openWhatsApp(context, record.publicContact) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B8A4B), contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddHealthRecordDialog(isGu: Boolean, onDismiss: () -> Unit, onSave: (HealthRecord) -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var memberName by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(HEALTH_RECORD_TYPES.first()) }
    var doctor by remember { mutableStateOf("") }
    var docPhone by remember { mutableStateOf("") }
    var blood by remember { mutableStateOf("UNKNOWN") }
    var date by remember { mutableStateOf(ContactAndExportHelpers.todayIsoDate()) }
    var notes by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "ખાનગી હેલ્થ રેકોર્ડ ઉમેરો" else "Add Private Health Record") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isGu) "શીર્ષક (રિપોર્ટ/દવા/સાધન) *" else "Record Title *") }, singleLine = true)
                OutlinedTextField(value = memberName, onValueChange = { memberName = it }, label = { Text(if (isGu) "સભ્યનું નામ" else "Member Name") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HEALTH_RECORD_TYPES) { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.replace('_', ' ')) })
                    }
                }
                OutlinedTextField(value = doctor, onValueChange = { doctor = it }, label = { Text(if (isGu) "ડૉક્ટર / હોસ્પિટલ" else "Doctor / Hospital") }, singleLine = true)
                OutlinedTextField(value = docPhone, onValueChange = { docPhone = it }, label = { Text(if (isGu) "ડૉક્ટર ફોન નંબર" else "Doctor Phone") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BLOOD_GROUPS) { bg ->
                        FilterChip(selected = blood == bg, onClick = { blood = bg }, label = { Text(bg) })
                    }
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(if (isGu) "તારીખ" else "Date") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isGu) "નોંધ / દવા વિગત" else "Notes / Prescription") })
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) (if (isGu) "રિપોર્ટ ફોટો જોડો" else "Attach Report Photo") else (if (isGu) "ફોટો જોડાયો ✓" else "Attached ✓"))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            HealthRecord(
                                title = title.trim(),
                                memberName = memberName.trim(),
                                recordType = type,
                                doctorName = doctor.trim(),
                                doctorPhone = docPhone.trim(),
                                bloodGroup = blood,
                                recordDate = date.trim(),
                                notes = notes.trim(),
                                attachmentUri = photoUri
                            )
                        )
                    }
                },
                enabled = title.isNotBlank()
            ) { Text(if (isGu) "સેવ કરો" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") } }
    )
}

@Composable
private fun AddEditVyavaharDialog(
    initial: VyavaharEntry?,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (VyavaharEntry) -> Unit
) {
    var person by remember { mutableStateOf(initial?.personName.orEmpty()) }
    var event by remember { mutableStateOf(initial?.eventName.orEmpty()) }
    var amountStr by remember { mutableStateOf(if (initial != null && initial.amount > 0) initial.amount.toLong().toString() else "") }
    var type by remember { mutableStateOf(initial?.transactionType ?: "GIVEN") }
    var date by remember { mutableStateOf(initial?.entryDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() } ?: ContactAndExportHelpers.todayIsoDate()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) (if (isGu) "નવો વ્યવહાર ઉમેરો" else "Add Vyavahar Entry") else (if (isGu) "વ્યવહાર સુધારો" else "Edit Vyavahar Entry")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text(if (isGu) "વ્યક્તિનું નામ *" else "Person Name *") }, singleLine = true)
                OutlinedTextField(value = event, onValueChange = { event = it }, label = { Text(if (isGu) "પ્રસંગ (લગ્ન / સગાઈ / કથા) *" else "Event Name *") }, singleLine = true)
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text(if (isGu) "રકમ (₹) *" else "Amount (₹) *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "GIVEN", onClick = { type = "GIVEN" }, label = { Text(if (isGu) "આપેલ (Given)" else "Given") })
                    FilterChip(selected = type == "RECEIVED", onClick = { type = "RECEIVED" }, label = { Text(if (isGu) "મળેલ (Received)" else "Received") })
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(if (isGu) "તારીખ" else "Date") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isGu) "નોંધ" else "Notes") })
            }
        },
        confirmButton = {
            val amt = amountStr.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (person.isNotBlank() && event.isNotBlank()) {
                        onSave(
                            VyavaharEntry(
                                id = initial?.id.orEmpty(),
                                personName = person.trim(),
                                eventName = event.trim(),
                                amount = amt,
                                transactionType = type,
                                entryDate = date.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                enabled = person.isNotBlank() && event.isNotBlank()
            ) { Text(if (isGu) "સેવ કરો" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") } }
    )
}

@Composable
private fun AddMatrimonialDialog(isGu: Boolean, onDismiss: () -> Unit, onSave: (CommunityRecord) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var eduJob by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "લગ્ન પરિચય બાયોડેટા ઉમેરો" else "Add Matrimonial Biodata") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isGu) "નામ અને ઉંમર *" else "Name & Age *") }, singleLine = true)
                OutlinedTextField(value = eduJob, onValueChange = { eduJob = it }, label = { Text(if (isGu) "શિક્ષણ અને વ્યવસાય" else "Education & Occupation") }, singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(if (isGu) "મૂળ ગામ અને હાલનું શહેર" else "Village & Current City") }, singleLine = true)
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(if (isGu) "વાલીનો સંપર્ક નંબર" else "Family Contact Number") }, singleLine = true)
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(if (isGu) "પારિવારિક પૃષ્ઠભૂમિ અને અપેક્ષા" else "Family Background & Preferences") })
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) (if (isGu) "ફોટો પસંદ કરો" else "Pick Photo") else "✓")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = consent, onCheckedChange = { consent = it })
                    Text(
                        if (isGu) "હું પરિવારની સંમતિથી આ બાયોડેટા બગલા પરિવાર એપમાં શેર કરવા સંમત છું."
                        else "I confirm explicit family consent to publish this biodata inside Bagla Parivar.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CommunityRecord(
                            moduleType = "MATRIMONIAL",
                            category = "Biodata",
                            title = name.trim(),
                            gujaratiTitle = name.trim(),
                            subtitle = eduJob.trim(),
                            location = location.trim(),
                            publicContact = contact.trim(),
                            whatsappNumber = contact.trim(),
                            details = details.trim(),
                            photoUri = photoUri,
                            status = "ACTIVE",
                            consentGiven = true
                        )
                    )
                },
                enabled = name.isNotBlank() && consent
            ) { Text(if (isGu) "સેવ કરો" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") } }
    )
}

@Composable
private fun AddSevaDialog(isGu: Boolean, onDismiss: () -> Unit, onSave: (CommunityRecord) -> Unit) {
    val context = LocalContext.current
    var itemName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SEVA_CATEGORIES.first()) }
    var location by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "પરિવાર સેવા – આપ-લે વસ્તુ ઉમેરો" else "Share Free Item (Parivar Seva)") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text(if (isGu) "વસ્તુનું નામ (પુસ્તકો/સાધન) *" else "Item Name *") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SEVA_CATEGORIES) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(if (isGu) "ગામ / શહેર" else "Village / City") }, singleLine = true)
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(if (isGu) "સંપર્ક નંબર" else "Contact Phone") }, singleLine = true)
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(if (isGu) "સ્થિતિ અને વિગત" else "Condition & Details") })
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) (if (isGu) "ફોટો ઉમેરો" else "Add Photo") else "✓")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (itemName.isNotBlank()) {
                        onSave(
                            CommunityRecord(
                                moduleType = "SEVA_EXCHANGE",
                                category = category,
                                title = itemName.trim(),
                                gujaratiTitle = itemName.trim(),
                                location = location.trim(),
                                publicContact = contact.trim(),
                                whatsappNumber = contact.trim(),
                                details = details.trim(),
                                photoUri = photoUri,
                                status = "ACTIVE",
                                consentGiven = true
                            )
                        )
                    }
                },
                enabled = itemName.isNotBlank()
            ) { Text(if (isGu) "સેવ કરો" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") } }
    )
}
