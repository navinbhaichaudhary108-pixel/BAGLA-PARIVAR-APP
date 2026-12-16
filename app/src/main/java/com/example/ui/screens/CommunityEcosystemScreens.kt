package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.data.JOB_CATEGORIES
import com.example.data.PRIDE_CATEGORIES
import com.example.data.SKILL_CATEGORIES
import com.example.data.SUPPORT_CATEGORIES
import com.example.domain.ContactAndExportHelpers
import com.example.ui.theme.RoyalMaroon

enum class EcosystemHubType {
    FAMILY_PRIDE,
    JOBS_EXAMS,
    RURAL_SUPPORT,
    HERITAGE_BAL_GOKUL,
    GOKUL_GOPAL,
    DADA_MEMORIAL
}

/**
 * Modular Community Ecosystem Screens covering:
 * - પરિવારના રત્નો (BAGLA FAMILY PRIDE) — 12 categories, verified badge, public contact separate from private phone
 * - Jobs, Mentorship & Gujarat Competitive Exams (GPSC, GSSSB, Gujarat PSI, Forest Guard, Forester, UPSC, SSC)
 * - Rural Family Support (Family Assistance w/ UPI, Ride Sharing, Farmer Support, Local Skill Finder)
 * - Family Heritage (SARTHI AI Knowledge Base) & બાળ ગોકુળ (Kids Talent)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommunityEcosystemScreen(
    hubType: EcosystemHubType,
    language: AppLanguage,
    records: List<CommunityRecord>,
    members: List<FamilyMember> = emptyList(),
    isAdmin: Boolean = false,
    currentUserId: String = "",
    currentUserName: String = "",
    onSaveRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onOpenSarthiAi: () -> Unit = {},
    onBack: () -> Unit
) {
    if (hubType == EcosystemHubType.FAMILY_PRIDE) {
        FamilyPrideScreen(
            language = language,
            records = records,
            members = members,
            isAdmin = isAdmin,
            onSaveRecord = onSaveRecord,
            onDeleteRecord = onDeleteRecord,
            onBack = onBack
        )
        return
    }
    if (hubType == EcosystemHubType.HERITAGE_BAL_GOKUL) {
        HeritageAndBalGokulScreen(
            language = language,
            records = records,
            members = members,
            initialTab = 0,
            dedicatedMode = true,
            isAdmin = isAdmin,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            onSaveRecord = onSaveRecord,
            onDeleteRecord = onDeleteRecord,
            onOpenSarthiAi = onOpenSarthiAi,
            onBack = onBack
        )
        return
    }
    if (hubType == EcosystemHubType.GOKUL_GOPAL) {
        HeritageAndBalGokulScreen(
            language = language,
            records = records,
            members = members,
            initialTab = 1,
            dedicatedMode = true,
            isAdmin = isAdmin,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            onSaveRecord = onSaveRecord,
            onDeleteRecord = onDeleteRecord,
            onOpenSarthiAi = onOpenSarthiAi,
            onBack = onBack
        )
        return
    }
    if (hubType == EcosystemHubType.DADA_MEMORIAL) {
        DadaMemorialScreen(
            language = language,
            records = records,
            isAdmin = isAdmin,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            onSaveRecord = onSaveRecord,
            onDeleteRecord = onDeleteRecord,
            onBack = onBack
        )
        return
    }
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var subTab by remember(hubType) { mutableIntStateOf(0) }
    var selectedCategory by remember(hubType, subTab) { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    val activeModuleType = when (hubType) {
        EcosystemHubType.FAMILY_PRIDE -> "PRIDE_VIP"
        EcosystemHubType.JOBS_EXAMS -> "JOB_CAREER"
        EcosystemHubType.RURAL_SUPPORT -> when (subTab) {
            0 -> "FAMILY_SUPPORT"
            1 -> "RIDE_SHARE"
            2 -> "FARMER_UPDATE"
            else -> "LOCAL_SKILL"
        }
        EcosystemHubType.HERITAGE_BAL_GOKUL, EcosystemHubType.DADA_MEMORIAL -> "HERITAGE_STORY"
        EcosystemHubType.GOKUL_GOPAL -> "BAL_GOKUL"
    }

    val categories = when (activeModuleType) {
        "PRIDE_VIP" -> PRIDE_CATEGORIES
        "JOB_CAREER" -> JOB_CATEGORIES
        "FAMILY_SUPPORT" -> SUPPORT_CATEGORIES
        "LOCAL_SKILL" -> SKILL_CATEGORIES
        "HERITAGE_STORY" -> listOf("Kuldevi", "Ancestral Village", "Family History", "Traditions", "Grandparents Biography", "Family Rules")
        "BAL_GOKUL" -> listOf("Drawing / Art", "Academic Award", "Sports", "Music / Dance", "Essay / Speech", "Kids Photo")
        "FARMER_UPDATE" -> listOf("Market Price", "Weather Advisory", "Crop Guidance", "Govt Subsidy")
        else -> emptyList()
    }

    val filtered = remember(records, activeModuleType, selectedCategory) {
        records.filter { r ->
            r.moduleType == activeModuleType &&
                !r.category.startsWith("BULLETIN_POST:") &&
                !r.category.startsWith("EVENT_SEVA:") &&
                !r.category.startsWith("EVENT_RIDE:") &&
                !r.category.startsWith("DADA_MEMORIAL_") &&
                (selectedCategory == null || r.category.equals(selectedCategory, ignoreCase = true))
        }
    }

    val screenTitle = when (hubType) {
        EcosystemHubType.FAMILY_PRIDE -> if (isGu) "પરિવારના રત્નો – Family Pride" else "BAGLA FAMILY PRIDE (પરિવારના રત્નો)"
        EcosystemHubType.JOBS_EXAMS -> if (isGu) "નોકરી, માર્ગદર્શન & સ્પર્ધાત્મક પરીક્ષા" else "Jobs, Mentorship & Gujarat Exams"
        EcosystemHubType.RURAL_SUPPORT -> if (isGu) "ગ્રામીણ પરિવાર સહાય & રાઇડ શેર" else "Rural Support, Rides & Skills"
        EcosystemHubType.HERITAGE_BAL_GOKUL -> if (isGu) "પરિવાર વારસો" else "Family Heritage"
        EcosystemHubType.GOKUL_GOPAL -> if (isGu) "બાળ ગોપાલ" else "Bal Gopal"
        EcosystemHubType.DADA_MEMORIAL -> if (isGu) "દાદાની સ્મૃતિ" else "Dada Memorial"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screenTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("eco_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = RoyalMaroon,
                contentColor = Color.White,
                modifier = Modifier.testTag("eco_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sub-tabs for Rural Support or Heritage/Bal Gokul
            if (hubType == EcosystemHubType.RURAL_SUPPORT) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val tabs = listOf(
                            0 to (if (isGu) "પરિવાર સહાય (UPI)" else "Family Aid (UPI)"),
                            1 to (if (isGu) "રાઇડ શેરિંગ" else "Ride Sharing"),
                            2 to (if (isGu) "ખેડૂત સહાય" else "Farmer Support"),
                            3 to (if (isGu) "લોકલ સ્કિલ" else "Local Skills")
                        )
                        items(tabs) { (idx, label) ->
                            FilterChip(
                                selected = subTab == idx,
                                onClick = { subTab = idx; selectedCategory = null },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            } else if (hubType == EcosystemHubType.HERITAGE_BAL_GOKUL) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = subTab == 0,
                            onClick = { subTab = 0; selectedCategory = null },
                            label = { Text(if (isGu) "પરિવાર વારસો (AI નોલેજ બેઝ)" else "Heritage & Knowledge Base") }
                        )
                        FilterChip(
                            selected = subTab == 1,
                            onClick = { subTab = 1; selectedCategory = null },
                            label = { Text(if (isGu) "બાળ ગોપાલ • બાળ પ્રતિભા મંચ" else "Bal Gopal • Kids Talent") }
                        )
                    }
                }
            }

            // Helpful Contextual Info / SARTHI AI Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val note = when (activeModuleType) {
                            "PRIDE_VIP" -> if (isGu) "સરકારી વિભાગ, પોલીસ, ફોરેસ્ટ, મેડિકલ, એન્જિનિયરિંગ, વકીલ, CA અને ગૌરવવંતા સભ્યો. ખાનગી મોબાઇલ ગુપ્ત રાખી ફક્ત પબ્લિક સંપર્ક જ શેર થાય છે."
                            else "Spotlight achievers across Government, Police, Forest, Medical, Engineering, Law & CA with public-only contact privacy."
                            "JOB_CAREER" -> if (isGu) "GPSC, GSSSB, Gujarat PSI, Forest Guard, Forester, UPSC, SSC ભરતી, શિષ્યવૃત્તિ અને મેન્ટરશિપ માર્ગદર્શન."
                            else "GPSC, GSSSB, Gujarat PSI, Forest Guard, Forester, UPSC, SSC alerts, scholarships & mentorship."
                            "RIDE_SHARE" -> if (isGu) "ઉદા. 'રાણેસરી → જૂનાગઢ' કે 'પાલનપુર → અમદાવાદ' મુસાફરીમાં ખાલી સીટ પરિવારના સભ્યો સાથે શેર કરો."
                            else "Share available seats on routes like Ranesari -> Junagadh or Palanpur -> Ahmedabad."
                            "FAMILY_SUPPORT" -> if (isGu) "મેડિકલ, અકસ્માત, શિક્ષણ અને લગ્ન સહાય માટે વેરિફાઇડ UPI વિગતો અને પારદર્શક રસીદ."
                            else "Verified family support campaigns for medical, accident, education & marriage aid with UPI copy."
                            "FARMER_UPDATE" -> if (isGu) "બજાર ભાવ, પાક સલાહ, હવામાન અને ખેડૂત સરકારી સબસિડીની નોંધો — નવીન AI થી પણ પૂછી શકો છો."
                            else "Crop tips, market notes, weather & Gujarat farmer subsidies — also ask Navin AI directly."
                            "LOCAL_SKILL" -> if (isGu) "પરિવારના વિશ્વાસુ ઇલેક્ટ્રિશિયન, પ્લમ્બર, ડ્રાઇવર, મિકેનિક, ટ્રેક્ટર અને બાંધકામ કારીગરો."
                            else "Trusted family electricians, plumbers, drivers, mechanics, tractor services & craftsmen."
                            "HERITAGE_STORY" -> if (isGu) "કુળદેવી, મૂળ ગામ, પરિવારનો ઇતિહાસ, પરંપરા અને દાદા-દાદીની જીવનગાથા અહીં ઉમેરો — નવીન AI આપમેળે આ માહિતીથી જવાબ આપશે!"
                            else "Add Kuldevi, ancestral village, family history & traditions — Navin AI automatically answers from this Knowledge Base!"
                            else -> if (isGu) "પરિવારના બાળકોના ચિત્રો, શિક્ષણ/રમત એવોર્ડ્સ અને પ્રતિભાની યાદગાર ક્ષણો (એડમિન મોડરેશન સાથે)."
                            else "Celebrate kids' drawings, academic/sports awards and talents with moderation."
                        }
                        Text(note, style = MaterialTheme.typography.bodySmall)
                        if (activeModuleType in listOf("JOB_CAREER", "FARMER_UPDATE", "HERITAGE_STORY")) {
                            TextButton(onClick = onOpenSarthiAi, contentPadding = PaddingValues(0.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isGu) "નવીન AI પાસેથી વધુ માર્ગદર્શન લો" else "Ask Navin AI for guidance")
                            }
                        }
                    }
                }
            }

            if (copiedNotice != null) {
                item {
                    Text(copiedNotice!!, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            // Category Filter Chips
            if (categories.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text(if (isGu) "બધા (${filtered.size})" else "All (${filtered.size})") }
                            )
                        }
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val emptyIcon = when (activeModuleType) {
                                "PRIDE_VIP" -> Icons.Filled.EmojiEvents
                                "JOB_CAREER" -> Icons.Filled.Work
                                "RIDE_SHARE" -> Icons.Filled.DirectionsCar
                                "FAMILY_SUPPORT" -> Icons.Filled.VolunteerActivism
                                "FARMER_UPDATE" -> Icons.Filled.Agriculture
                                else -> Icons.Filled.Build
                            }
                            Icon(emptyIcon, contentDescription = null, modifier = Modifier.size(36.dp), tint = RoyalMaroon)
                            Text(
                                text = if (isGu) "હજી કોઈ વિગત ઉમેરાયેલ નથી. નીચેના + બટનથી પ્રથમ નોંધ ઉમેરો."
                                else "No entries yet. Tap '+' below to add the first record.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { rec ->
                    EcosystemRecordCard(
                        record = rec,
                        language = language,
                        onCopyUpi = { upi ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", upi))
                            copiedNotice = if (isGu) "UPI ID કોપી થઈ ગયો: $upi" else "Copied UPI ID: $upi"
                        },
                        onDelete = { onDeleteRecord(rec.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddCommunityRecordDialog(
            moduleType = activeModuleType,
            categories = categories,
            isGu = isGu,
            onDismiss = { showAddDialog = false },
            onSave = { created -> onSaveRecord(created) { showAddDialog = false } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EcosystemRecordCard(
    record: CommunityRecord,
    language: AppLanguage,
    onCopyUpi: (String) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val callNum = record.publicContact.ifBlank { record.whatsappNumber }
    val waNum = record.whatsappNumber.ifBlank { record.publicContact }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (record.photoUri.isNotBlank()) {
                AsyncImage(
                    model = record.photoUri,
                    contentDescription = record.displayTitle(language),
                    modifier = Modifier.fillMaxWidth().height(165.dp).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = record.displayTitle(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (record.verified) {
                            Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = Color(0xFF1B8A4B), modifier = Modifier.size(18.dp))
                        }
                    }
                    val meta = listOf(record.category, record.subtitle, record.location, record.eventDate, record.amountOrSeats)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (record.details.isNotBlank()) {
                Text(record.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (record.upiId.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("UPI: ${record.upiId}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onCopyUpi(record.upiId) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UPI", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (callNum.isNotBlank()) {
                    Button(
                        onClick = { ContactAndExportHelpers.dialPhone(context, callNum) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "કોલ" else "Call")
                    }
                    Button(
                        onClick = {
                            ContactAndExportHelpers.openWhatsApp(
                                context,
                                waNum,
                                if (isGu) "નમસ્તે! બગલા પરિવાર એપમાંથી '${record.displayTitle(language)}' અંગે સંપર્ક."
                                else "Namaste! Reaching out via Bagla Parivar regarding '${record.displayTitle(language)}'."
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B8A4B), contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp")
                    }
                }
                OutlinedButton(
                    onClick = {
                        val txt = buildString {
                            appendLine("📌 BAGLA PARIVAR — ${record.displayTitle(language)}")
                            if (record.category.isNotBlank()) appendLine("Category: ${record.category}")
                            if (record.location.isNotBlank()) appendLine("📍 ${record.location}")
                            if (record.amountOrSeats.isNotBlank()) appendLine("ℹ️ ${record.amountOrSeats}")
                            if (record.upiId.isNotBlank()) appendLine("UPI: ${record.upiId}")
                            if (record.details.isNotBlank()) appendLine(record.details)
                        }
                        ContactAndExportHelpers.shareText(context, txt, record.displayTitle(language))
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "શેર" else "Share")
                }
            }
        }
    }
}

@Composable
private fun AddCommunityRecordDialog(
    moduleType: String,
    categories: List<String>,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var guTitle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.firstOrNull().orEmpty()) }
    var subtitle by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf(ContactAndExportHelpers.todayIsoDate()) }
    var contact by remember { mutableStateOf("") }
    var amountOrSeats by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }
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
        title = {
            Text(
                when (moduleType) {
                    "PRIDE_VIP" -> if (isGu) "પરિવારના રત્ન ઉમેરો" else "Add Family Pride Achiever"
                    "JOB_CAREER" -> if (isGu) "નોકરી / પરીક્ષા માહિતી ઉમેરો" else "Add Job / Exam Update"
                    "RIDE_SHARE" -> if (isGu) "રાઇડ શેર ઉમેરો (ઉદા. રાણેસરી → જૂનાગઢ)" else "Post Ride Share"
                    "FAMILY_SUPPORT" -> if (isGu) "પરિવાર સહાય અભિયાન ઉમેરો" else "Add Family Assistance Request"
                    "LOCAL_SKILL" -> if (isGu) "લોકલ સ્કિલ / કારીગર ઉમેરો" else "Add Local Skilled Person"
                    "BAL_GOKUL" -> if (isGu) "બાળ ગોપાલ પ્રતિભા ઉમેરો" else "Add Bal Gopal Talent"
                    "HERITAGE_STORY" -> if (isGu) "પરિવાર ઇતિહાસ / કુળદેવી માહિતી" else "Add Heritage / Knowledge Entry"
                    else -> if (isGu) "ખેડૂત માહિતી ઉમેરો" else "Add Farmer Update"
                }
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
                    label = { Text(if (isGu) "ગુજરાતી શીર્ષક / નામ *" else "Gujarati Title / Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "English શીર્ષક (અથવા રૂટ)" else "English Title / Route *") },
                    singleLine = true
                )
                if (categories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                }
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = {
                        Text(
                            when (moduleType) {
                                "PRIDE_VIP" -> if (isGu) "હોદ્દો / સિદ્ધિ" else "Designation / Achievement"
                                "JOB_CAREER" -> if (isGu) "સંસ્થા / બોર્ડ (GPSC/GSSSB)" else "Organization / Board"
                                "BAL_GOKUL" -> if (isGu) "બાળકનું નામ અને ઉંમર" else "Child Name & Age"
                                else -> if (isGu) "પેટા-શીર્ષક" else "Subtitle / Role"
                            }
                        )
                    },
                    singleLine = true
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (isGu) "ગામ / શહેર / રૂટ" else "Village / City / Route") },
                    singleLine = true
                )
                if (moduleType in listOf("RIDE_SHARE", "FAMILY_SUPPORT", "JOB_CAREER")) {
                    OutlinedTextField(
                        value = amountOrSeats,
                        onValueChange = { amountOrSeats = it },
                        label = {
                            Text(
                                when (moduleType) {
                                    "RIDE_SHARE" -> if (isGu) "ખાલી સીટ અને સમય (ઉદા. ૩ સીટ, સવારે ૮ વાગે)" else "Available Seats & Time"
                                    "FAMILY_SUPPORT" -> if (isGu) "જરૂરી સહાય રકમ" else "Target Support Amount"
                                    else -> if (isGu) "છેલ્લી તારીખ / પગાર" else "Deadline / Package"
                                }
                            )
                        },
                        singleLine = true
                    )
                }
                if (moduleType == "FAMILY_SUPPORT") {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Verified UPI ID") },
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text(if (isGu) "પબ્લિક સંપર્ક / WhatsApp નંબર" else "Public Contact / WhatsApp") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = eventDate,
                    onValueChange = { eventDate = it },
                    label = { Text(if (isGu) "તારીખ" else "Date") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(if (isGu) "વિગતવાર માહિતી" else "Full Details") }
                )
                if (moduleType in listOf("BAL_GOKUL", "PRIDE_VIP", "HERITAGE_STORY")) {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri.isBlank()) (if (isGu) "ફોટો પસંદ કરો" else "Pick Photo") else (if (isGu) "ફોટો પસંદ થયો ✓" else "Photo Selected ✓"))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mainTitle = title.trim().ifBlank { guTitle.trim() }
                    if (mainTitle.isNotBlank()) {
                        onSave(
                            CommunityRecord(
                                moduleType = moduleType,
                                category = category,
                                title = mainTitle,
                                gujaratiTitle = guTitle.trim(),
                                subtitle = subtitle.trim(),
                                location = location.trim(),
                                eventDate = eventDate.trim(),
                                publicContact = contact.trim(),
                                whatsappNumber = contact.trim(),
                                amountOrSeats = amountOrSeats.trim(),
                                upiId = upiId.trim(),
                                details = details.trim(),
                                photoUri = photoUri,
                                status = "ACTIVE",
                                verified = true,
                                consentGiven = true
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() || guTitle.isNotBlank()
            ) {
                Text(if (isGu) "સેવ કરો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}
