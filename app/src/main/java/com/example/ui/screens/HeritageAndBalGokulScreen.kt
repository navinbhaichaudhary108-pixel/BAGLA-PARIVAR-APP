package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.ui.components.AddEditBalGokulDialog
import com.example.ui.components.AddEditHeritageDialog
import com.example.ui.components.BAL_GOKUL_CATEGORIES_GU
import com.example.ui.components.HERITAGE_CATEGORIES_GU
import com.example.ui.components.LocationPinOnDarkAccent
import com.example.ui.components.MapPinIcon
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.RoyalMaroonDark
import java.util.Locale

private val HeritageGoldBg = Color(0xFFFFF8E1)
private val HeritageGoldDark = Color(0xFF92400E)
private val BlessingsEmerald = Color(0xFF047857)

/**
 * Upgraded "પરિવાર વારસો & બાળ ગોકુળ" (Family Heritage & Kids Talent) Screen:
 * 1. Cultural temple/book empty state + 3 one-tap Quick-Start Heritage Templates
 * 2. Gujarati Heritage categories + Pinned Royal Golden Kuldevi / Gotra / Village Banner w/ Google Maps
 * 3. Elder-friendly Voice Typing (🎤 બોલીને લખો), Audio Readout (🔊 સાંભળો), and Edit/Delete
 * 4. Enhanced "બાળ ગોકુળ" tab with family member child selector, 5 Gujarati talent categories,
 *    photo/certificate upload, and interactive "👏 આશીર્વાદ / શાબાશી" reaction counter
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeritageAndBalGokulScreen(
    language: AppLanguage,
    records: List<CommunityRecord>,
    members: List<FamilyMember>,
    initialTab: Int = 0,
    dedicatedMode: Boolean = false,
    onSaveRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onOpenSarthiAi: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var subTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0 = પરિવાર વારસો, 1 = ગોકુળ ગોપાલ
    var selectedCategory by remember(subTab) { mutableStateOf<String?>(null) }

    var showHeritageDialog by remember { mutableStateOf(false) }
    var presetHeritageCategory by remember { mutableStateOf<String?>(null) }
    var editingHeritageRecord by remember { mutableStateOf<CommunityRecord?>(null) }

    var showBalGokulDialog by remember { mutableStateOf(false) }
    var editingBalGokulRecord by remember { mutableStateOf<CommunityRecord?>(null) }

    // Gujarati TTS for "🔊 સાંભળો" story audio readout
    var ttsReady by remember { mutableStateOf(false) }
    var speakingRecordId by remember { mutableStateOf<String?>(null) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = engine?.setLanguage(Locale("gu", "IN"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val hiRes = engine?.setLanguage(Locale("hi", "IN"))
                    if (hiRes == TextToSpeech.LANG_MISSING_DATA || hiRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine?.language = Locale.getDefault()
                    }
                }
                engine?.setSpeechRate(0.90f)
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        speakingRecordId = utteranceId
                    }

                    override fun onDone(utteranceId: String?) {
                        if (speakingRecordId == utteranceId) speakingRecordId = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (speakingRecordId == utteranceId) speakingRecordId = null
                    }
                })
                ttsReady = true
            }
        }
        ttsEngine = engine
        onDispose {
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
            ttsEngine = null
            speakingRecordId = null
        }
    }

    fun toggleSpeakRecord(rec: CommunityRecord) {
        val engine = ttsEngine ?: return
        if (speakingRecordId == rec.id) {
            engine.stop()
            speakingRecordId = null
            return
        }
        if (!ttsReady) return
        val locale = if (isGu) Locale("gu", "IN") else Locale.US
        val langRes = engine.setLanguage(locale)
        if (isGu && (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED)) {
            engine.setLanguage(Locale("hi", "IN"))
        }
        val textToSpeak = buildString {
            append(rec.displayTitle(language))
            if (rec.subtitle.isNotBlank()) {
                append(". ")
                append(rec.subtitle)
            }
            if (rec.location.isNotBlank() && !rec.location.startsWith("http", ignoreCase = true)) {
                append(". ")
                append(rec.location)
            }
            if (rec.details.isNotBlank()) {
                append(". ")
                append(rec.details)
            }
        }
        speakingRecordId = rec.id
        engine.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, rec.id)
    }

    fun openMapsLocation(rawLocation: String, fallbackName: String) {
        val cleaned = rawLocation.trim()
        val safeUrl = ContactAndExportHelpers.sanitizeExternalWebUrl(cleaned)
            ?: "https://www.google.com/maps/search/?api=1&query=${Uri.encode(cleaned.ifBlank { fallbackName })}"
        ContactAndExportHelpers.openExternalWebUrl(context, safeUrl)
    }

    val heritageRecords = remember(records) {
        records.filter {
            it.moduleType == "HERITAGE_STORY" &&
                !it.category.startsWith("DADA_MEMORIAL_", ignoreCase = true)
        }
    }
    val balGokulRecords = remember(records) {
        records.filter { it.moduleType == "BAL_GOKUL" }
    }

    // Pinned Kuldevi & Ancestral Village / Gotra entries for the Royal Golden Highlight Banner
    val kuldeviEntry = remember(heritageRecords) {
        heritageRecords.firstOrNull { matchesHeritageCategory(it.category, "કુળદેવી & મંદિર") }
    }
    val villageGotraEntry = remember(heritageRecords) {
        heritageRecords.firstOrNull { matchesHeritageCategory(it.category, "મૂળ ગામ & ગોત્ર") }
    }

    val activeCategories = if (subTab == 0) HERITAGE_CATEGORIES_GU else BAL_GOKUL_CATEGORIES_GU
    val activeFiltered = remember(heritageRecords, balGokulRecords, subTab, selectedCategory) {
        if (subTab == 0) {
            heritageRecords.filter { rec ->
                selectedCategory == null || matchesHeritageCategory(rec.category, selectedCategory!!)
            }
        } else {
            balGokulRecords.filter { rec ->
                selectedCategory == null || matchesBalGokulCategory(rec.category, selectedCategory!!)
            }
        }
    }

    val screenHeading = when {
        dedicatedMode && subTab == 0 -> if (isGu) "પરિવાર વારસો" else "Family Heritage"
        dedicatedMode && subTab == 1 -> if (isGu) "ગોકુળ ગોપાલ" else "Gokul Gopal"
        else -> if (isGu) "પરિવાર વારસો & ગોકુળ ગોપાલ" else "Family Heritage & Gokul Gopal"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = screenHeading,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("eco_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (subTab == 0) {
                        presetHeritageCategory = selectedCategory
                        editingHeritageRecord = null
                        showHeritageDialog = true
                    } else {
                        editingBalGokulRecord = null
                        showBalGokulDialog = true
                    }
                },
                containerColor = RoyalMaroon,
                contentColor = Color.White,
                modifier = Modifier.testTag("eco_add_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = if (isGu) "નવી નોંધ ઉમેરો" else "Add Entry")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Primary 2-Tab Switcher (shown only when opened in combined mode)
            if (!dedicatedMode) {
                item {
                    val tabLabels = if (isGu) {
                        listOf("પરિવાર વારસો", "ગોકુળ ગોપાલ")
                    } else {
                        listOf("Family Heritage", "Gokul Gopal")
                    }
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("heritage_subtab_switcher")
                    ) {
                        tabLabels.forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = subTab == idx,
                                onClick = {
                                    subTab = idx
                                    selectedCategory = null
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabLabels.size),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag(if (idx == 0) "tab_heritage" else "tab_bal_gokul")
                            ) {
                                Text(
                                    text = label,
                                    fontWeight = if (subTab == idx) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2. Pinned Royal Golden Kuldevi / Gotra / Ancestral Village Banner (when available in Heritage tab)
            if (subTab == 0 && (kuldeviEntry != null || villageGotraEntry != null)) {
                item(key = "pinned_kuldevi_banner") {
                    PinnedRoyalKuldeviBanner(
                        kuldeviEntry = kuldeviEntry,
                        villageGotraEntry = villageGotraEntry,
                        language = language,
                        onOpenMap = { loc, name -> openMapsLocation(loc, name) }
                    )
                }
            }

            // 3. Helpful SARTHI AI / Cultural Intro Strip
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (subTab == 0) Icons.Filled.AutoStories else Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = RoyalMaroon,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (subTab == 0) {
                                    if (isGu) "કુળદેવી, મૂળ ગામ, ગોત્ર અને વડીલોની જીવનગાથા સાચવો — Navin AI પણ આ માહિતીથી જવાબ આપશે."
                                    else "Preserve Kuldevi, Gotra, traditions & elder stories — Navin AI also learns from this Heritage Base."
                                } else {
                                    if (isGu) "પરિવારના બાળકોની ચિત્રકળા, શ્લોક, અભ્યાસ અને રમતગમતની પ્રતિભાને 👏 આશીર્વાદ આપો!"
                                    else "Celebrate our kids' drawings, shlokas, studies & sports with 👏 blessings!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (subTab == 0) {
                                TextButton(
                                    onClick = onOpenSarthiAi,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isGu) "Navin AI ને વારસા વિશે પૂછો" else "Ask Navin AI about heritage",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Gujarati Filter Chips Row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("heritage_category_chips")
                ) {
                    item {
                        val totalInTab = if (subTab == 0) heritageRecords.size else balGokulRecords.size
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(if (isGu) "બધા ($totalInTab)" else "All ($totalInTab)") },
                            modifier = Modifier.testTag("heritage_cat_all")
                        )
                    }
                    items(activeCategories, key = { it }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            // 5. Empty State with Warm Cultural Icon & 3 Quick-Start Heritage Templates OR Content Cards
            if (activeFiltered.isEmpty()) {
                item(key = "cultural_empty_state") {
                    if (subTab == 0) {
                        HeritageCulturalEmptyState(
                            isGu = isGu,
                            onSelectTemplate = { templateCat ->
                                presetHeritageCategory = templateCat
                                editingHeritageRecord = null
                                showHeritageDialog = true
                            }
                        )
                    } else {
                        BalGokulEmptyState(
                            isGu = isGu,
                            onAddKidsPost = {
                                editingBalGokulRecord = null
                                showBalGokulDialog = true
                            }
                        )
                    }
                }
            } else {
                items(activeFiltered, key = { it.id }) { rec ->
                    if (subTab == 0) {
                        HeritageStoryCard(
                            record = rec,
                            language = language,
                            isSpeaking = speakingRecordId == rec.id,
                            onToggleListen = { toggleSpeakRecord(rec) },
                            onOpenMap = { openMapsLocation(rec.location, rec.displayTitle(language)) },
                            onEdit = {
                                editingHeritageRecord = rec
                                presetHeritageCategory = rec.category
                                showHeritageDialog = true
                            },
                            onDelete = { onDeleteRecord(rec.id) }
                        )
                    } else {
                        BalGokulTalentCard(
                            record = rec,
                            language = language,
                            onBlessClick = {
                                val currentCount = rec.amountOrSeats.trim().toIntOrNull() ?: 0
                                val updated = rec.copy(amountOrSeats = (currentCount + 1).toString())
                                onSaveRecord(updated) {}
                            },
                            onEdit = {
                                editingBalGokulRecord = rec
                                showBalGokulDialog = true
                            },
                            onDelete = { onDeleteRecord(rec.id) }
                        )
                    }
                }
            }
        }
    }

    if (showHeritageDialog) {
        AddEditHeritageDialog(
            initial = editingHeritageRecord,
            presetCategory = presetHeritageCategory,
            language = language,
            onDismiss = {
                showHeritageDialog = false
                editingHeritageRecord = null
            },
            onSave = { saved ->
                showHeritageDialog = false
                editingHeritageRecord = null
                onSaveRecord(saved) {}
            }
        )
    }

    if (showBalGokulDialog) {
        AddEditBalGokulDialog(
            initial = editingBalGokulRecord,
            members = members,
            language = language,
            onDismiss = {
                showBalGokulDialog = false
                editingBalGokulRecord = null
            },
            onSave = { saved ->
                showBalGokulDialog = false
                editingBalGokulRecord = null
                onSaveRecord(saved) {}
            }
        )
    }
}

/**
 * Royal Golden Highlight Banner pinned at the top when Kuldevi or Ancestral Village/Gotra is recorded.
 */
@Composable
private fun PinnedRoyalKuldeviBanner(
    kuldeviEntry: CommunityRecord?,
    villageGotraEntry: CommunityRecord?,
    language: AppLanguage,
    onOpenMap: (String, String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val kuldeviName = kuldeviEntry?.displayTitle(language).orEmpty()
    val gotra = listOf(kuldeviEntry?.subtitle, villageGotraEntry?.subtitle)
        .firstOrNull { !it.isNullOrBlank() }
        .orEmpty()
    val village = listOf(villageGotraEntry?.displayTitle(language), villageGotraEntry?.location, kuldeviEntry?.location)
        .firstOrNull { !it.isNullOrBlank() && !it.startsWith("http", ignoreCase = true) }
        .orEmpty()
    val mapLocation = listOf(kuldeviEntry?.location, villageGotraEntry?.location)
        .firstOrNull { !it.isNullOrBlank() }
        .orEmpty()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pinned_kuldevi_golden_banner"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.8.dp, HeritageGold),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(RoyalMaroonDark, RoyalMaroon, Color(0xFF8B5A12))
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = HeritageGold,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = "Kuldevi Temple",
                                tint = RoyalMaroonDark,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "🙏 પરિવારની ઓળખ & કુળદેવી" else "🙏 KULDEVI & ANCESTRAL ROOTS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFDE68A)
                        )
                        if (kuldeviName.isNotBlank()) {
                            Text(
                                text = kuldeviName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (gotra.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text(
                                    text = if (isGu) "ગોત્ર / કુળ" else "Gotra",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A)
                                )
                                Text(
                                    text = gotra,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    if (village.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text(
                                    text = if (isGu) "મૂળ ગામ" else "Ancestral Village",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MapPinIcon(size = 14.dp, tint = LocationPinOnDarkAccent)
                                    Text(
                                        text = village,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                if (mapLocation.isNotBlank()) {
                    Button(
                        onClick = { onOpenMap(mapLocation, kuldeviName.ifBlank { village }) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HeritageGold,
                            contentColor = RoyalMaroonDark
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("kuldevi_temple_maps_btn")
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = "Temple Map",
                            tint = RoyalMaroonDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "મંદિર લોકેશન (Google Maps)" else "Open Temple in Google Maps",
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalMaroonDark
                        )
                    }
                }
            }
        }
    }
}

/**
 * Warm Cultural Empty State replacing the old red Wrench icon with Temple/Book iconography
 * and 3 one-tap Quick-Start Heritage Templates.
 */
@Composable
private fun HeritageCulturalEmptyState(
    isGu: Boolean,
    onSelectTemplate: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("heritage_empty_state_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, HeritageGold.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = HeritageGoldBg,
                border = BorderStroke(1.5.dp, HeritageGold),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = "Family Heritage Temple",
                        tint = RoyalMaroon,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Text(
                text = if (isGu) "પરિવારનો અમૂલ્ય વારસો સાચવવાની શરૂઆત કરો" else "Begin Preserving Our Family Heritage",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isGu) "નીચેના કોઈપણ કાર્ડ પર ટચ કરીને સીધી વિગત ઉમેરો:" else "Tap any quick-start template below to add the first record:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // 3 Quick-Start Heritage Template Cards
            QuickStartTemplateTile(
                icon = Icons.Filled.AccountBalance,
                title = if (isGu) "+ કુળદેવીની માહિતી ઉમેરો" else "+ Add Kuldevi & Temple Info",
                subtitle = if (isGu) "કુળદેવીનું નામ, મંદિર લોકેશન અને ઇતિહાસ" else "Kuldevi name, temple map & blessings",
                onClick = { onSelectTemplate("કુળદેવી & મંદિર") },
                testTag = "template_add_kuldevi"
            )
            QuickStartTemplateTile(
                icon = Icons.Filled.LocationOn,
                title = if (isGu) "+ મૂળ ગામ & ગોત્ર ઉમેરો" else "+ Add Ancestral Village & Gotra",
                subtitle = if (isGu) "મૂળ વતન, ગોત્ર અને કુળની વિગતો" else "Ancestral village, gotra & lineage roots",
                onClick = { onSelectTemplate("મૂળ ગામ & ગોત્ર") },
                testTag = "template_add_village_gotra"
            )
            QuickStartTemplateTile(
                icon = Icons.Filled.AutoStories,
                title = if (isGu) "+ વડીલોની જીવનગાથા લખો" else "+ Write Elders' Biography",
                subtitle = if (isGu) "દાદા-દાદીની યાદો અને જીવન પ્રસંગો (અવાજથી પણ લખી શકાશે)" else "Record grandparents' life stories with voice typing",
                onClick = { onSelectTemplate("વડીલોની જીવનગાથા") },
                testTag = "template_add_elders_bio"
            )
        }
    }
}

@Composable
private fun QuickStartTemplateTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.2.dp, HeritageGold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = RoyalMaroon.copy(alpha = 0.12f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = RoyalMaroon,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = RoyalMaroon
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BalGokulEmptyState(
    isGu: Boolean,
    onAddKidsPost: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = "Kids Talent",
                        tint = RoyalMaroon,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = if (isGu) "બાળ ગોકુળમાં હજી કોઈ પોસ્ટ નથી" else "No Kids Talent Posts Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isGu) "બાળકોના ચિત્રો, શ્લોક, અભ્યાસ સિદ્ધિ કે રમતગમતના પ્રમાણપત્રો અહીં ઉમેરો!" else "Upload kids' drawings, shlokas, academic awards or sports certificates!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAddKidsPost,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("bal_gokul_empty_add_btn")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isGu) "+ બાળ પ્રતિભા ઉમેરો" else "+ Add Kids Talent",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Saved Family Heritage Story Card with "🔊 સાંભળો" Gujarati TTS readout,
 * Google Maps button (if location present), and Edit / Delete buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeritageStoryCard(
    record: CommunityRecord,
    language: AppLanguage,
    isSpeaking: Boolean,
    onToggleListen: () -> Unit,
    onOpenMap: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("heritage_story_card_${record.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (record.photoUri.isNotBlank()) {
                AsyncImage(
                    model = record.photoUri,
                    contentDescription = record.displayTitle(language),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (record.category.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = HeritageGoldBg,
                            border = BorderStroke(1.dp, HeritageGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = record.category,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HeritageGoldDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = record.displayTitle(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (record.verified) {
                            Icon(
                                Icons.Filled.Verified,
                                contentDescription = "Verified",
                                tint = BlessingsEmerald,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    val meta = listOf(record.subtitle, record.location.takeIf { !it.startsWith("http", ignoreCase = true) }.orEmpty())
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Edit & Delete Buttons
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("heritage_edit_${record.id}")
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = if (isGu) "સુધારો" else "Edit",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("heritage_delete_${record.id}")
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = if (isGu) "કાઢી નાખો" else "Delete",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (record.details.isNotBlank()) {
                Text(
                    text = record.details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp
                )
            }

            // Action Row: "🔊 સાંભળો" (Listen) + Google Maps + Share
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = onToggleListen,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isSpeaking) Color(0xFFB91C1C).copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isSpeaking) Color(0xFFB91C1C)
                        else MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("heritage_listen_${record.id}")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Filled.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Listen Story",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSpeaking) {
                            if (isGu) "બંધ કરો" else "Stop"
                        } else {
                            if (isGu) "🔊 સાંભળો" else "🔊 Listen"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (record.location.isNotBlank()) {
                    OutlinedButton(
                        onClick = onOpenMap,
                        modifier = Modifier.height(44.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "લોકેશન" else "Map")
                    }
                }

                OutlinedButton(
                    onClick = {
                        val txt = buildString {
                            appendLine("🙏 બગલા પરિવાર વારસો — ${record.displayTitle(language)}")
                            if (record.category.isNotBlank()) appendLine("શ્રેણી: ${record.category}")
                            if (record.subtitle.isNotBlank()) appendLine(record.subtitle)
                            if (record.location.isNotBlank()) appendLine("📍 ${record.location}")
                            if (record.details.isNotBlank()) appendLine(record.details)
                        }
                        ContactAndExportHelpers.shareText(context, record.displayTitle(language), txt)
                    },
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "શેર" else "Share")
                }
            }
        }
    }
}

/**
 * Enhanced "બાળ ગોકુળ (Kids Talent)" Post Card with photo/certificate display,
 * child badge, Edit/Delete, Share, and interactive "👏 આશીર્વાદ / શાબાશી" reaction counter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BalGokulTalentCard(
    record: CommunityRecord,
    language: AppLanguage,
    onBlessClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val blessingsCount = record.amountOrSeats.trim().toIntOrNull() ?: 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bal_gokul_card_${record.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (record.photoUri.isNotBlank()) {
                AsyncImage(
                    model = record.photoUri,
                    contentDescription = record.displayTitle(language),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (record.category.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = record.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = record.displayTitle(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (record.subtitle.isNotBlank()) {
                        Text(
                            text = "🌟 ${record.subtitle}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = RoyalMaroon
                        )
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (record.details.isNotBlank()) {
                Text(
                    text = record.details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Interactive "👏 આશીર્વાદ / શાબાશી" Reaction Counter + Share
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onBlessClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlessingsEmerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("bal_gokul_bless_btn_${record.id}")
                ) {
                    Text(
                        text = if (isGu) "👏 આશીર્વાદ / શાબાશી ($blessingsCount)" else "👏 Blessings / Bravo ($blessingsCount)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val txt = buildString {
                            appendLine("🌟 બગલા પરિવાર — બાળ ગોકુળ પ્રતિભા")
                            appendLine("🏆 ${record.displayTitle(language)}")
                            if (record.subtitle.isNotBlank()) appendLine("👧👦 ${record.subtitle}")
                            if (record.category.isNotBlank()) appendLine("શ્રેણી: ${record.category}")
                            if (record.details.isNotBlank()) appendLine(record.details)
                            append("👏 કુલ આશીર્વાદ / શાબાશી: $blessingsCount")
                        }
                        ContactAndExportHelpers.shareText(context, record.displayTitle(language), txt)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(46.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "શેર" else "Share")
                }
            }
        }
    }
}

private fun matchesHeritageCategory(recordCat: String, targetGuCat: String): Boolean {
    val c = recordCat.trim()
    if (c.equals(targetGuCat, ignoreCase = true)) return true
    return when (targetGuCat) {
        "કુળદેવી & મંદિર" -> c.equals("Kuldevi", ignoreCase = true)
        "મૂળ ગામ & ગોત્ર" -> c.equals("Ancestral Village", ignoreCase = true)
        "રીત-રિવાજો & પરંપરા" -> c.equals("Traditions", ignoreCase = true) || c.equals("Family Rules", ignoreCase = true)
        "વડીલોની જીવનગાથા" -> c.equals("Grandparents Biography", ignoreCase = true) || c.equals("Family History", ignoreCase = true)
        else -> false
    }
}

private fun matchesBalGokulCategory(recordCat: String, targetGuCat: String): Boolean {
    val c = recordCat.trim()
    if (c.equals(targetGuCat, ignoreCase = true)) return true
    return when (targetGuCat) {
        "ચિત્રકળા / Drawing" -> c.contains("Drawing", ignoreCase = true) || c.contains("Art", ignoreCase = true)
        "શ્લોક & ભજન" -> c.contains("Music", ignoreCase = true) || c.contains("Speech", ignoreCase = true)
        "અભ્યાસ સિદ્ધિ" -> c.contains("Academic", ignoreCase = true) || c.contains("Essay", ignoreCase = true)
        "રમતગમત" -> c.contains("Sports", ignoreCase = true)
        "અન્ય કલા" -> c.contains("Kids Photo", ignoreCase = true) || c.contains("Dance", ignoreCase = true)
        else -> false
    }
}
