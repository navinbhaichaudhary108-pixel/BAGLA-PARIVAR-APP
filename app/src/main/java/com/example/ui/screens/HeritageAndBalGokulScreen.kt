package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.data.HeritageCategoryRepository
import com.example.data.LocalEcosystemStore
import com.example.domain.BalGokulCertificateGenerator
import com.example.domain.BalGokulHelper
import com.example.domain.ContactAndExportHelpers
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.FamilyHeritageHelper
import com.example.domain.HeritageCategorySpec
import com.example.ui.components.AddEditBalGokulDialog
import com.example.ui.components.AddEditHeritageCategoryDialog
import com.example.ui.components.AddEditHeritageDialog
import com.example.ui.components.BalGokulCategoryFilterBar
import com.example.ui.components.BalGokulCertificatePreviewDialog
import com.example.ui.components.BalGopalEmptyStateCard
import com.example.ui.components.BalGopalTalentCard
import com.example.ui.components.EditKuldeviHeroDialog
import com.example.ui.components.HeritageAntiqueGold
import com.example.ui.components.HeritageArchiveCard
import com.example.ui.components.HeritageCategoryFilterBar
import com.example.ui.components.HeritageKuldeviHeroCard
import com.example.ui.components.HeritagePhotoZoomDialog
import com.example.ui.components.StarBalGokulBanner
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Unified "પરિવાર વારસો & બાળ ગોપાલ" Screen in Notion-inspired Royal Sage-Green (#1E4635) & Antique Gold (#C5A059):
 * - Heritage tab (`subTab == 0`): Living Digital Heritage Archive with Kuldevi Hero card, 5-category filter bar,
 *   deduplicated story cards, and bottom outlined "+ નવો વારસો ઉમેરો" button.
 * - Bal Gopal tab (`subTab == 1`): "બાળ ગોપાલ • બાળ પ્રતિભા મંચ" with Star Bal Gopal banner, 6-category filter bar,
 *   strict one-blessing-per-person enforcement, "🏅 પ્રશંસા પત્ર" PNG Certificate generator,
 *   and bottom outlined "+ બાળકની પ્રતિભા ઉમેરો" button when talent posts exist (hidden during empty state).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeritageAndBalGokulScreen(
    language: AppLanguage,
    records: List<CommunityRecord>,
    members: List<FamilyMember>,
    initialTab: Int = 0,
    dedicatedMode: Boolean = false,
    isAdmin: Boolean = false,
    currentUserId: String = "",
    currentUserName: String = "",
    onSaveRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onOpenSarthiAi: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isGu = language == AppLanguage.GUJARATI
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen

    var subTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0 = પરિવાર વારસો, 1 = બાળ ગોપાલ
    var selectedCategory by remember(subTab) { mutableStateOf<String?>(null) }

    var showHeritageDialog by remember { mutableStateOf(false) }
    var presetHeritageCategory by remember { mutableStateOf<String?>(null) }
    var editingHeritageRecord by remember { mutableStateOf<CommunityRecord?>(null) }
    var photoViewerRecord by remember { mutableStateOf<CommunityRecord?>(null) }
    var recordPendingDelete by remember { mutableStateOf<CommunityRecord?>(null) }
    var pendingDeleteKuldeviHero by remember { mutableStateOf(false) }

    var showBalGokulDialog by remember { mutableStateOf(false) }
    var editingBalGokulRecord by remember { mutableStateOf<CommunityRecord?>(null) }
    var certificatePreview by remember { mutableStateOf<Pair<CommunityRecord, Bitmap>?>(null) }

    val ecosystemStore = remember(context) { LocalEcosystemStore(context) }
    val categoryRepository = remember(context, ecosystemStore) {
        HeritageCategoryRepository(context, ecosystemStore)
    }
    var customCategories by remember(categoryRepository) {
        mutableStateOf(categoryRepository.loadLocalCategories())
    }
    DisposableEffect(categoryRepository) {
        val reg = categoryRepository.observeCategories { updated ->
            customCategories = updated
        }
        onDispose { reg?.remove() }
    }
    val allHeritageCategories = remember(customCategories) {
        FamilyHeritageHelper.mergeCategories(customCategories)
    }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<HeritageCategorySpec?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<HeritageCategorySpec?>(null) }

    var isKuldeviHeroDeleted by remember(ecosystemStore) {
        mutableStateOf(ecosystemStore.isKuldeviHeroDeleted())
    }
    var kuldeviHeroOverride by remember(ecosystemStore) {
        mutableStateOf(ecosystemStore.loadKuldeviHeroOverride())
    }
    var showEditKuldeviHeroDialog by remember { mutableStateOf(false) }
    val userActorKey = remember(currentUserId) { currentUserId.trim().ifBlank { "local_device" } }
    var localBlessedIds by remember(userActorKey) {
        mutableStateOf(ecosystemStore.loadBlessedBalGokulIds(userActorKey))
    }
    val currentMember = remember(members, currentUserId, currentUserName) {
        val uid = currentUserId.trim()
        val uname = currentUserName.trim()
        members.firstOrNull { m ->
            (uid.isNotEmpty() && (m.id == uid || m.createdBy == uid)) ||
                (uname.isNotEmpty() && (m.fullName.equals(uname, true) || m.gujaratiName.equals(uname, true)))
        }
    }
    val effectiveActorName = remember(currentUserName, currentMember, isGu) {
        currentUserName.trim().ifBlank {
            currentMember?.let {
                if (isGu) it.gujaratiName.ifBlank { it.fullName } else it.fullName.ifBlank { it.gujaratiName }
            }.orEmpty()
        }
    }

    // Gujarati TTS for Heritage "સાંભળો" story audio readout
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
        val textToSpeak = FamilyHeritageHelper.buildTtsNarrationText(rec, isGu)
        speakingRecordId = rec.id
        engine.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, rec.id)
    }

    fun openMapsLocation(rawLocation: String, fallbackName: String) {
        val cleaned = rawLocation.trim()
        val safeUrl = ContactAndExportHelpers.sanitizeExternalWebUrl(cleaned)
            ?: "https://www.google.com/maps/search/?api=1&query=${Uri.encode(cleaned.ifBlank { fallbackName })}"
        ContactAndExportHelpers.openExternalWebUrl(context, safeUrl)
    }

    fun shareHeritageRecord(rec: CommunityRecord) {
        val shareText = FamilyHeritageHelper.buildShareHeritageText(rec, isGu)
        if (rec.photoUri.isNotBlank()) {
            scope.launch(Dispatchers.IO) {
                DigitalInvitationGenerator.sharePhotoUri(
                    context = context,
                    uriString = rec.photoUri,
                    caption = shareText,
                    preferWhatsApp = false
                )
            }
        } else {
            ContactAndExportHelpers.shareText(context, rec.displayTitle(language), shareText)
        }
    }

    fun shareBalGopalRecord(rec: CommunityRecord) {
        val shareText = BalGokulHelper.buildShareTalentText(rec, isGu)
        if (rec.photoUri.isNotBlank()) {
            scope.launch(Dispatchers.IO) {
                DigitalInvitationGenerator.sharePhotoUri(
                    context = context,
                    uriString = rec.photoUri,
                    caption = shareText,
                    preferWhatsApp = false
                )
            }
        } else {
            ContactAndExportHelpers.shareText(context, rec.displayTitle(language), shareText)
        }
    }

    val heritageRecords = remember(records, allHeritageCategories) {
        FamilyHeritageHelper.filterAndDeduplicateRecords(records, allHeritageCategories)
    }
    val heroData = remember(heritageRecords, isGu, kuldeviHeroOverride) {
        FamilyHeritageHelper.resolveKuldeviHeroData(heritageRecords, isGu, kuldeviHeroOverride)
    }
    val balGokulRecords = remember(records) {
        records.filter { it.moduleType == "BAL_GOKUL" }
    }
    val starKidRecord = remember(balGokulRecords) {
        BalGokulHelper.selectStarKid(balGokulRecords)
    }

    val activeFiltered = remember(heritageRecords, balGokulRecords, subTab, selectedCategory, allHeritageCategories) {
        if (subTab == 0) {
            heritageRecords.filter { rec ->
                FamilyHeritageHelper.matchesCategory(rec.category, selectedCategory, allHeritageCategories)
            }
        } else {
            balGokulRecords.filter { rec ->
                BalGokulHelper.matchesCategory(rec.category, selectedCategory)
            }
        }
    }

    val screenHeading = when {
        dedicatedMode && subTab == 0 -> if (isGu) "પરિવાર વારસો" else "Family Heritage"
        dedicatedMode && subTab == 1 -> if (isGu) "બાળ ગોપાલ • બાળ પ્રતિભા મંચ" else "Bal Gopal • Kids Talent Stage"
        else -> if (isGu) "પરિવાર વારસો & બાળ ગોપાલ" else "Family Heritage & Bal Gopal"
    }
    val screenSubtitle = if (subTab == 0) {
        if (isGu) "બગલા પરિવારનો જીવંત ડિજિટલ આર્કાઇવ" else "Bagla Parivar Living Digital Archive"
    } else {
        if (isGu) "બાળકોની કલા, શ્લોક, અભ્યાસ અને સંસ્કારનું ગૌરવ" else "Celebrating Our Kids' Art, Shlokas, Studies & Sports"
    }

    Scaffold(
        containerColor = if (!darkTheme) HomeCreamBackground else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (!darkTheme) HomeCreamBackground else MaterialTheme.colorScheme.surface
                ),
                title = {
                    Column {
                        Text(
                            text = screenHeading,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            color = sageAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = screenSubtitle,
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("eco_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = sageAccent
                        )
                    }
                },
                actions = {
                    if (subTab == 0) {
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenSarthiAi)
                                .testTag("heritage_navin_ai_action"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (darkTheme) Color(0xFF22332B) else Color(0xFFF4F8F5),
                                border = BorderStroke(1.dp, HeritageAntiqueGold),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isGu) "✨ AI પૂછો" else "✨ Ask AI",
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sageAccent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("heritage_main_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Primary 2-Tab Switcher (shown only when opened in combined mode)
            if (!dedicatedMode) {
                item {
                    val tabLabels = if (isGu) {
                        listOf("પરિવાર વારસો", "બાળ ગોપાલ")
                    } else {
                        listOf("Family Heritage", "Bal Gopal")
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
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontWeight = if (subTab == idx) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (subTab == 0) {
                // 2. Enhanced Kuldevi & Family Identity Hero Card (hidden permanently if deleted)
                if (!isKuldeviHeroDeleted) {
                    item(key = "pinned_kuldevi_banner") {
                        HeritageKuldeviHeroCard(
                            heroData = heroData,
                            isGu = isGu,
                            onOpenMap = { loc, name -> openMapsLocation(loc, name) },
                            onShareTemple = {
                                val shareText = FamilyHeritageHelper.buildShareTempleInfoText(heroData, isGu)
                                ContactAndExportHelpers.shareToWhatsApp(
                                    context = context,
                                    text = shareText,
                                    title = heroData.kuldeviName
                                )
                            },
                            onEdit = { showEditKuldeviHeroDialog = true },
                            onDelete = { pendingDeleteKuldeviHero = true }
                        )
                    }
                }

                // 3. Single-Row Dynamic Category Filter Bar + "+ કેટેગરી" Button
                item(key = "heritage_filter_bar") {
                    HeritageCategoryFilterBar(
                        selectedCategoryCode = selectedCategory,
                        isGu = isGu,
                        darkTheme = darkTheme,
                        availableCategories = allHeritageCategories,
                        onSelectCategory = { selectedCategory = it },
                        onAddCategory = {
                            editingCategory = null
                            showCategoryDialog = true
                        },
                        onManageCategory = { spec ->
                            editingCategory = spec
                            showCategoryDialog = true
                        }
                    )
                }

                // 4. Heritage Archive Cards OR Clean Empty State
                if (activeFiltered.isEmpty()) {
                    item(key = "heritage_empty_state") {
                        HeritageArchiveEmptyState(
                            isGu = isGu,
                            darkTheme = darkTheme,
                            hasCategoryFilter = selectedCategory != null,
                            onResetFilter = { selectedCategory = null },
                            onAddHeritage = { presetCat ->
                                presetHeritageCategory = presetCat ?: selectedCategory ?: FamilyHeritageHelper.CAT_KULDEVI
                                editingHeritageRecord = null
                                showHeritageDialog = true
                            }
                        )
                    }
                } else {
                    items(activeFiltered, key = { it.id }) { rec ->
                        HeritageArchiveCard(
                            record = rec,
                            language = language,
                            darkTheme = darkTheme,
                            isAdmin = isAdmin,
                            isSpeaking = speakingRecordId == rec.id,
                            availableCategories = allHeritageCategories,
                            onToggleListen = { toggleSpeakRecord(rec) },
                            onOpenMap = { openMapsLocation(rec.location, rec.displayTitle(language)) },
                            onShare = { shareHeritageRecord(rec) },
                            onPhotoClick = { photoViewerRecord = rec },
                            onEdit = {
                                editingHeritageRecord = rec
                                presetHeritageCategory = rec.category
                                showHeritageDialog = true
                            },
                            onDelete = { recordPendingDelete = rec }
                        )
                    }

                    // 5. Single Full-Width Outlined "+ નવો વારસો ઉમેરો" Button below list
                    item(key = "heritage_add_bottom_cta") {
                        OutlinedButton(
                            onClick = {
                                presetHeritageCategory = selectedCategory ?: FamilyHeritageHelper.CAT_KULDEVI
                                editingHeritageRecord = null
                                showHeritageDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, sageAccent),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (darkTheme) Color(0xFF1F2421) else Color.White,
                                contentColor = sageAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("heritage_add_bottom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = sageAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "નવો વારસો ઉમેરો" else "Add New Heritage",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = sageAccent
                            )
                        }
                    }
                }
            } else {
                // BAL GOPAL: Star Kid Banner + 6-Pill Filter Bar + Talent Cards + Full-Width Add CTA
                if (starKidRecord != null) {
                    item(key = "star_bal_gopal_banner") {
                        StarBalGokulBanner(
                            starRecord = starKidRecord,
                            language = language,
                            onPhotoClick = {
                                if (starKidRecord.photoUri.isNotBlank()) {
                                    photoViewerRecord = starKidRecord
                                }
                            }
                        )
                    }
                }

                item(key = "bal_gopal_filter_bar") {
                    BalGokulCategoryFilterBar(
                        selectedCategoryCode = selectedCategory,
                        isGu = isGu,
                        darkTheme = darkTheme,
                        onSelectCategory = { selectedCategory = it }
                    )
                }

                if (activeFiltered.isEmpty()) {
                    item(key = "bal_gokul_empty_state") {
                        BalGopalEmptyStateCard(
                            isGu = isGu,
                            darkTheme = darkTheme,
                            hasCategoryFilter = selectedCategory != null,
                            onResetFilter = { selectedCategory = null },
                            onAddKidsPost = {
                                editingBalGokulRecord = null
                                showBalGokulDialog = true
                            }
                        )
                    }
                } else {
                    items(activeFiltered, key = { it.id }) { rec ->
                        val uid = currentUserId.trim()
                        val mid = currentMember?.id.orEmpty()
                        val hasBlessed = BalGokulHelper.hasUserBlessed(
                            record = rec,
                            currentUserId = uid,
                            currentMemberId = mid,
                            localBlessedIds = localBlessedIds
                        )
                        val canManage = isAdmin || rec.createdBy.isBlank() || (uid.isNotEmpty() && rec.createdBy == uid)

                        BalGopalTalentCard(
                            record = rec,
                            members = members,
                            language = language,
                            darkTheme = darkTheme,
                            hasBlessed = hasBlessed,
                            canManage = canManage,
                            onBlessClick = { wishMessage ->
                                val result = BalGokulHelper.applySingleBlessing(
                                    record = rec,
                                    currentUserId = uid,
                                    currentUserName = effectiveActorName,
                                    currentMemberId = mid,
                                    wishMessage = wishMessage,
                                    localBlessedIds = localBlessedIds
                                )
                                if (result.alreadyBlessed) {
                                    Toast.makeText(
                                        context,
                                        if (isGu) "🙏 તમારા આશીર્વાદ અગાઉ નોંધાઈ ચૂક્યા છે"
                                        else "🙏 Your blessing has already been recorded",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    try {
                                        onSaveRecord(result.updatedRecord) {
                                            localBlessedIds = result.updatedLocalBlessedIds
                                            ecosystemStore.saveBlessedBalGokulIds(
                                                userActorKey,
                                                result.updatedLocalBlessedIds
                                            )
                                            Toast.makeText(
                                                context,
                                                if (isGu) "🙏 તમારા આશીર્વાદ નોંધાયા!"
                                                else "🙏 Your blessing has been recorded!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } catch (e: Exception) {
                                        val debugPath = "families/${com.example.data.GLOBAL_FAMILY_ID}/bulletins/${result.updatedRecord.id.ifBlank { "<auto-doc-id>" }}"
                                        android.util.Log.e("BalGopalFirestore", "Save blessing failed at $debugPath", e)
                                        val isPerm = com.example.firebase.isPermissionDeniedError(e)
                                        val errText = if (isPerm) {
                                            com.example.firebase.friendlyFirestorePermissionMessage(
                                                isGujarati = isGu,
                                                debugPath = debugPath
                                            )
                                        } else {
                                            if (isGu) {
                                                "માફ કરશો, આશીર્વાદ સેવ કરવામાં મુશ્કેલી આવી.\n[Firestore Path: $debugPath]"
                                            } else {
                                                "Could not save blessing.\n[Firestore Path: $debugPath]"
                                            }
                                        }
                                        Toast.makeText(context, errText, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            onAlreadyBlessedClick = {
                                Toast.makeText(
                                    context,
                                    if (isGu) "🙏 તમારા આશીર્વાદ અગાઉ નોંધાઈ ચૂક્યા છે"
                                    else "🙏 Your blessing has already been recorded",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onCertificateClick = {
                                scope.launch {
                                    val bmp = withContext(Dispatchers.Default) {
                                        BalGokulCertificateGenerator.renderCertificateBitmap(rec, language)
                                    }
                                    certificatePreview?.second?.let { old ->
                                        if (!old.isRecycled) old.recycle()
                                    }
                                    certificatePreview = rec to bmp
                                }
                            },
                            onShareClick = { shareBalGopalRecord(rec) },
                            onPhotoClick = {
                                if (rec.photoUri.isNotBlank()) {
                                    photoViewerRecord = rec
                                }
                            },
                            onEdit = {
                                editingBalGokulRecord = rec
                                showBalGokulDialog = true
                            },
                            onDelete = { recordPendingDelete = rec }
                        )
                    }

                    // Bottom Outlined "+ બાળકની પ્રતિભા ઉમેરો" Button (shown only when posts exist, hidden when empty-state card is visible)
                    item(key = "bal_gopal_add_bottom_cta") {
                        OutlinedButton(
                            onClick = {
                                editingBalGokulRecord = null
                                showBalGokulDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, sageAccent),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (darkTheme) Color(0xFF1F2421) else Color.White,
                                contentColor = sageAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("bal_gopal_add_bottom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = sageAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "બાળકની પ્રતિભા ઉમેરો" else "Add Child's Talent",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = sageAccent
                            )
                        }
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
            availableCategories = allHeritageCategories,
            onDismiss = {
                showHeritageDialog = false
                editingHeritageRecord = null
            },
            onSave = { saved ->
                val wasEditing = !editingHeritageRecord?.id.isNullOrBlank()
                showHeritageDialog = false
                editingHeritageRecord = null
                onSaveRecord(saved) {}
                Toast.makeText(
                    context,
                    if (isGu) "માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!"
                    else if (wasEditing) "Information updated successfully!"
                    else "Information saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    if (showCategoryDialog) {
        AddEditHeritageCategoryDialog(
            initial = editingCategory,
            isGu = isGu,
            onDismiss = {
                showCategoryDialog = false
                editingCategory = null
            },
            onSave = { spec ->
                val wasEdit = editingCategory != null
                showCategoryDialog = false
                editingCategory = null
                customCategories = categoryRepository.saveCategory(spec, currentUserId)
                selectedCategory = spec.code
                Toast.makeText(
                    context,
                    if (isGu) {
                        if (wasEdit) "કેટેગરી સફળતાપૂર્વક અપડેટ થઈ ગઈ!" else "નવી કેટેગરી ઉમેરાઈ ગઈ!"
                    } else {
                        if (wasEdit) "Category updated successfully!" else "Category added successfully!"
                    },
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDelete = { toDelete ->
                showCategoryDialog = false
                editingCategory = null
                pendingDeleteCategory = toDelete
            }
        )
    }

    val deleteCategoryTarget = pendingDeleteCategory
    if (deleteCategoryTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            title = {
                Text(
                    text = if (isGu) "કેટેગરી ડીલીટ કરો" else "Delete Category",
                    fontFamily = NotoSansGujaratiFamily,
                    fontWeight = FontWeight.Bold,
                    color = sageAccent
                )
            },
            text = {
                Text(
                    text = if (isGu) {
                        "શું તમે ખરેખર \"${deleteCategoryTarget.emoji} ${deleteCategoryTarget.guLabel}\" કેટેગરી ડીલીટ કરવા માંગો છો?"
                    } else {
                        "Delete \"${deleteCategoryTarget.emoji} ${deleteCategoryTarget.enLabel}\" category?"
                    },
                    fontFamily = NotoSansGujaratiFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteCategory = null
                        customCategories = categoryRepository.deleteCategory(deleteCategoryTarget)
                        if (selectedCategory == deleteCategoryTarget.code) {
                            selectedCategory = null
                        }
                        Toast.makeText(
                            context,
                            if (isGu) "કેટેગરી ડીલીટ થઈ ગઈ." else "Category deleted.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB91C1C),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("heritage_confirm_delete_category_btn")
                ) {
                    Text(
                        text = if (isGu) "હા, ડીલીટ કરો" else "Yes, Delete",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteCategory = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isGu) "રદ કરો" else "Cancel", color = sageAccent)
                }
            }
        )
    }

    if (showEditKuldeviHeroDialog) {
        EditKuldeviHeroDialog(
            heroData = heroData,
            isGu = isGu,
            onDismiss = { showEditKuldeviHeroDialog = false },
            onSave = { updatedOverride ->
                showEditKuldeviHeroDialog = false
                kuldeviHeroOverride = updatedOverride
                ecosystemStore.saveKuldeviHeroOverride(updatedOverride)
                val existingKuldevi = heritageRecords.firstOrNull { rec ->
                    val c = rec.category.trim()
                    c.equals(FamilyHeritageHelper.CAT_KULDEVI, ignoreCase = true) ||
                        c.equals("Kuldevi", ignoreCase = true) ||
                        c.contains("કુળદેવી", ignoreCase = true)
                }
                val cloudRecord = (existingKuldevi ?: CommunityRecord(
                    id = "kuldevi_hero_main",
                    moduleType = "HERITAGE_STORY",
                    category = FamilyHeritageHelper.CAT_KULDEVI,
                    eventDate = ContactAndExportHelpers.todayIsoDate(),
                    status = "ACTIVE",
                    verified = true,
                    consentGiven = true
                )).copy(
                    title = updatedOverride.kuldeviName,
                    gujaratiTitle = updatedOverride.kuldeviName,
                    subtitle = updatedOverride.gotra,
                    location = updatedOverride.mapsQueryOrUrl.ifBlank { updatedOverride.ancestralVillage },
                    details = updatedOverride.templeDetails
                )
                onSaveRecord(cloudRecord) {}
                Toast.makeText(
                    context,
                    if (isGu) "માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!"
                    else "Information updated successfully!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    val zoomTarget = photoViewerRecord
    if (zoomTarget != null && zoomTarget.photoUri.isNotBlank()) {
        HeritagePhotoZoomDialog(
            photoUri = zoomTarget.photoUri,
            title = zoomTarget.displayTitle(language),
            onDismiss = { photoViewerRecord = null }
        )
    }

    val certTarget = certificatePreview
    if (certTarget != null) {
        val (certRecord, certBitmap) = certTarget
        BalGokulCertificatePreviewDialog(
            bitmap = certBitmap,
            childName = certRecord.subtitle.ifBlank { certRecord.displayTitle(language) },
            isGu = isGu,
            onShare = {
                scope.launch(Dispatchers.IO) {
                    val caption = BalGokulHelper.buildShareTalentText(certRecord, isGu)
                    BalGokulCertificateGenerator.shareCertificateBitmap(
                        context = context,
                        bitmap = certBitmap,
                        caption = caption,
                        preferWhatsApp = false
                    )
                }
            },
            onSaveToGallery = {
                scope.launch {
                    val res = withContext(Dispatchers.IO) {
                        BalGokulCertificateGenerator.saveCertificateToGallery(
                            context = context,
                            bitmap = certBitmap,
                            childName = certRecord.subtitle.ifBlank { certRecord.displayTitle(language) }
                        )
                    }
                    val msg = if (res.isSuccess) {
                        if (isGu) "🏅 પ્રશંસા પત્ર ગેલેરીમાં સેવ થઈ ગયું ✓" else "🏅 Certificate saved to gallery ✓"
                    } else {
                        if (isGu) "સેવ કરવામાં મુશ્કેલી આવી" else "Could not save certificate"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = {
                certificatePreview = null
                if (!certBitmap.isRecycled) certBitmap.recycle()
            }
        )
    }

    if (pendingDeleteKuldeviHero) {
        val targetTitle = heroData.kuldeviName
        AlertDialog(
            onDismissRequest = { pendingDeleteKuldeviHero = false },
            title = {
                Text(
                    text = if (isGu) "વિગત ડીલીટ કરો" else "Delete Entry",
                    fontFamily = NotoSansGujaratiFamily,
                    fontWeight = FontWeight.Bold,
                    color = sageAccent
                )
            },
            text = {
                Text(
                    text = if (isGu) {
                        "શું તમે ખરેખર \"$targetTitle\" ને કાયમ માટે ડીલીટ કરવા માંગો છો?"
                    } else {
                        "Are you sure you want to permanently delete \"$targetTitle\"?"
                    },
                    fontFamily = NotoSansGujaratiFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteKuldeviHero = false
                        isKuldeviHeroDeleted = true
                        ecosystemStore.setKuldeviHeroDeleted(true)
                        heritageRecords
                            .filter { rec ->
                                val recTitle = rec.displayTitle(language).trim()
                                FamilyHeritageHelper.normalizeCategoryCode(rec.category) == FamilyHeritageHelper.CAT_KULDEVI &&
                                    (recTitle.equals(targetTitle, ignoreCase = true) ||
                                        rec.gujaratiTitle.contains("ચામુંડા") ||
                                        rec.title.contains("Chamunda", ignoreCase = true))
                            }
                            .forEach { matching ->
                                ecosystemStore.markCommunityRecordDeleted(matching.id)
                                onDeleteRecord(matching.id)
                            }
                        Toast.makeText(
                            context,
                            if (isGu) "સફળતાપૂર્વક ડીલીટ થઈ ગયું." else "Deleted successfully.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB91C1C),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("heritage_confirm_delete_btn")
                ) {
                    Text(if (isGu) "હા, ડીલીટ કરો" else "Yes, Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteKuldeviHero = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("heritage_cancel_delete_btn")
                ) {
                    Text(if (isGu) "રદ કરો" else "Cancel", color = sageAccent)
                }
            }
        )
    }

    val deleteTarget = recordPendingDelete
    if (deleteTarget != null) {
        val isBalGopalDelete = deleteTarget.moduleType == "BAL_GOKUL"
        val targetTitle = deleteTarget.displayTitle(language)
        AlertDialog(
            onDismissRequest = { recordPendingDelete = null },
            title = {
                Text(
                    text = if (isBalGopalDelete) {
                        if (isGu) "બાળ ગોપાલ પોસ્ટ કાઢી નાખો?" else "Delete Bal Gopal Post?"
                    } else {
                        if (isGu) "વિગત ડીલીટ કરો" else "Delete Entry"
                    },
                    fontFamily = NotoSansGujaratiFamily,
                    fontWeight = FontWeight.Bold,
                    color = sageAccent
                )
            },
            text = {
                Text(
                    text = if (isBalGopalDelete) {
                        if (isGu) "\"$targetTitle\" ને કાયમ માટે દૂર કરવામાં આવશે."
                        else "\"$targetTitle\" will be permanently removed."
                    } else {
                        if (isGu) "શું તમે ખરેખર \"$targetTitle\" ને કાયમ માટે ડીલીટ કરવા માંગો છો?"
                        else "Are you sure you want to permanently delete \"$targetTitle\"?"
                    },
                    fontFamily = NotoSansGujaratiFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = deleteTarget.id
                        val isChamundaEntry = !isBalGopalDelete && (
                            deleteTarget.gujaratiTitle.contains("ચામુંડા") ||
                                deleteTarget.title.contains("Chamunda", ignoreCase = true) ||
                                targetTitle.equals(heroData.kuldeviName, ignoreCase = true)
                            )
                        recordPendingDelete = null
                        if (!isBalGopalDelete) {
                            ecosystemStore.markCommunityRecordDeleted(id)
                            if (isChamundaEntry) {
                                isKuldeviHeroDeleted = true
                                ecosystemStore.setKuldeviHeroDeleted(true)
                            }
                        }
                        onDeleteRecord(id)
                        if (!isBalGopalDelete) {
                            Toast.makeText(
                                context,
                                if (isGu) "સફળતાપૂર્વક ડીલીટ થઈ ગયું." else "Deleted successfully.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB91C1C),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("heritage_confirm_delete_btn")
                ) {
                    Text(
                        text = if (isBalGopalDelete) {
                            if (isGu) "કાઢી નાખો" else "Delete"
                        } else {
                            if (isGu) "હા, ડીલીટ કરો" else "Yes, Delete"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { recordPendingDelete = null },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("heritage_cancel_delete_btn")
                ) {
                    Text(if (isGu) "રદ કરો" else "Cancel", color = sageAccent)
                }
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
                try {
                    onSaveRecord(saved) {}
                } catch (e: Exception) {
                    val debugPath = "families/${com.example.data.GLOBAL_FAMILY_ID}/bulletins/${saved.id.ifBlank { "<auto-doc-id>" }}"
                    android.util.Log.e("BalGopalFirestore", "Save Bal Gopal post failed at $debugPath", e)
                    val errText = if (com.example.firebase.isPermissionDeniedError(e)) {
                        com.example.firebase.friendlyFirestorePermissionMessage(
                            isGujarati = isGu,
                            debugPath = debugPath
                        )
                    } else {
                        if (isGu) {
                            "માફ કરશો, પ્રતિભા સેવ કરવામાં મુશ્કેલી આવી — કૃપા કરીને થોડી વાર પછી ફરી પ્રયાસ કરો.\n[Firestore Path: $debugPath]"
                        } else {
                            "Could not save talent post — please try again.\n[Firestore Path: $debugPath]"
                        }
                    }
                    Toast.makeText(context, errText, Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeritageArchiveEmptyState(
    isGu: Boolean,
    darkTheme: Boolean,
    hasCategoryFilter: Boolean,
    onResetFilter: () -> Unit,
    onAddHeritage: (String?) -> Unit
) {
    val cardBg = if (darkTheme) Color(0xFF1F2421) else Color.White
    val cardBorder = if (darkTheme) Color(0xFF33443B) else Color(0xFFE2E8E4)
    val sageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("heritage_empty_state_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder)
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
                color = if (darkTheme) Color(0xFF26352E) else Color(0xFFE8F0EC),
                border = BorderStroke(1.dp, HeritageAntiqueGold),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = sageAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = if (hasCategoryFilter) {
                    if (isGu) "આ શ્રેણીમાં હજી કોઈ વારસો ઉમેરાયો નથી" else "No records in this category yet"
                } else {
                    if (isGu) "પરિવારનો ડિજિટલ વારસો ઉમેરો" else "Start Your Living Heritage Archive"
                },
                fontFamily = NotoSansGujaratiFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isGu) {
                    "વડીલોની જીવનગાથા, રીત-રિવાજો, તિથિ અને ઐતિહાસિક ફોટા સાચવીને આવનારી પેઢી માટે સુરક્ષિત રાખો."
                } else {
                    "Preserve elders' biographies, rituals, tithi dates, and historic family photos for future generations."
                },
                fontFamily = NotoSansGujaratiFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (hasCategoryFilter) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onResetFilter,
                        border = BorderStroke(1.dp, sageAccent),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = if (isGu) "બધી શ્રેણીઓ જુઓ" else "Show All Categories",
                            color = sageAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = { onAddHeritage(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("heritage_empty_add_btn")
                    ) {
                        Text(
                            text = if (isGu) "+ નવો વારસો ઉમેરો" else "+ Add New Heritage",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Button(
                    onClick = { onAddHeritage(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("heritage_empty_add_btn")
                ) {
                    Text(
                        text = if (isGu) "+ નવો વારસો ઉમેરો" else "+ Add New Heritage",
                        fontFamily = NotoSansGujaratiFamily,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                // 3 Quick-Start Category Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickStarts = listOf(
                        Triple(
                            FamilyHeritageHelper.CAT_KULDEVI,
                            if (isGu) "+ કુળદેવી ઇતિહાસ" else "+ Kuldevi History",
                            "heritage_quick_kuldevi"
                        ),
                        Triple(
                            FamilyHeritageHelper.CAT_ELDERS,
                            if (isGu) "+ વડીલની જીવનગાથા" else "+ Elder Biography",
                            "heritage_quick_elders"
                        ),
                        Triple(
                            FamilyHeritageHelper.CAT_PHOTOS,
                            if (isGu) "+ ઐતિહાસિક ફોટો" else "+ Historic Photo",
                            "heritage_quick_photos"
                        )
                    )
                    quickStarts.forEach { (categoryCode, label, tag) ->
                        Surface(
                            onClick = { onAddHeritage(categoryCode) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (darkTheme) Color(0xFF26352E) else Color(0xFFF4F8F5),
                            border = BorderStroke(
                                1.dp,
                                if (darkTheme) HeritageAntiqueGold else RoyalSageGreen.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 36.dp)
                                .testTag(tag)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sageAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
