package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.domain.ContactAndExportHelpers
import com.example.ui.components.toGujaratiDigits
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val DADA_MEMORIAL_PROFILE_CATEGORY = "DADA_MEMORIAL_PROFILE"
const val DADA_MEMORIAL_TRIBUTE_CATEGORY = "DADA_MEMORIAL_TRIBUTE"
const val DADA_MEMORIAL_PUSHPANJALI_CATEGORY = "DADA_MEMORIAL_PUSHPANJALI"
const val DADA_MEMORIAL_PHOTO_CATEGORY = "DADA_MEMORIAL_PHOTO"
const val DADA_MEMORIAL_MILESTONE_CATEGORY = "DADA_MEMORIAL_MILESTONE"

internal const val DEFAULT_DADA_NAME_GU = "જગશીભાઈ ગોવદાભાઈ પટેલ"
internal const val DEFAULT_DADA_NAME_EN = "Jagshibhai Govdabhai Patel"
internal const val DEFAULT_DADA_SUBTITLE_GU = "બગલા પરિવારના વડીલ આધારસ્તંભ"
internal const val DEFAULT_DADA_SUBTITLE_EN = "Revered Pillar of Bagla Parivar"
internal const val DEFAULT_DADA_DATE_GU = "૨૭ ઓક્ટોબર, ૨૦૨૬"
internal const val DEFAULT_DADA_DATE_EN = "27 October, 2026"
internal const val DEFAULT_DADA_VILLAGE_GU = "રાણેસરી"
internal const val DEFAULT_DADA_VILLAGE_EN = "Ranesari"

private val MemorialGold = Color(0xFFC5A059)
private val MemorialGoldSoft = Color(0xFFEBD9B1)
private val SoftSageChipBg = Color(0xFFE8F0EC)
private const val PUSHPANJALI_PREFS_NAME = "dada_memorial_pushpanjali_prefs"

private data class FlowerPetalSpec(
    val xFraction: Float,
    val startYOffset: Float,
    val speedFactor: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val sizeDp: Float,
    val initialAngle: Float,
    val spinDeg: Float,
    val color: Color
)

/**
 * Clean, serene, and deeply respectful "દાદાની સ્મૃતિ" digital memorial experience
 * matching the BAGLA PARIVAR crisp white & Royal Sage-Green (#1E4635) theme.
 */
@Composable
fun DadaMemorialScreen(
    language: AppLanguage,
    records: List<CommunityRecord>,
    isAdmin: Boolean = false,
    currentUserId: String = "",
    currentUserName: String = "",
    onSaveRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val screenBg = if (isDark) Color(0xFF111815) else Color(0xFFF6F8F7)
    val cardBg = if (isDark) Color(0xFF1F2421) else Color.White
    val borderColor = if (isDark) Color(0xFF33443B) else Color(0xFFE2E8E4)
    val titleInk = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else Color(0xFF55625B)
    val accentSage = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val mutedSageBg = if (isDark) Color(0xFF23332B) else SoftSageChipBg
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

    val effectiveUserId = remember(currentUserId, currentUserName) {
        currentUserId.trim().ifBlank {
            currentUserName.trim().lowercase().replace(Regex("[^a-z0-9]"), "_").ifBlank { "local_family_member" }
        }
    }

    val memorialProfile = remember(records) {
        records.firstOrNull {
            it.moduleType == "HERITAGE_STORY" &&
                it.category.equals(DADA_MEMORIAL_PROFILE_CATEGORY, ignoreCase = true)
        }
    }
    val familyTributes = remember(records) {
        records.filter {
            it.moduleType == "HERITAGE_STORY" &&
                it.category.equals(DADA_MEMORIAL_TRIBUTE_CATEGORY, ignoreCase = true)
        }
    }
    val pushpanjaliRecords = remember(records) {
        records.filter {
            it.moduleType == "HERITAGE_STORY" &&
                it.category.equals(DADA_MEMORIAL_PUSHPANJALI_CATEGORY, ignoreCase = true)
        }
    }
    val galleryPhotos = remember(records) {
        records.filter {
            it.moduleType == "HERITAGE_STORY" &&
                it.category.equals(DADA_MEMORIAL_PHOTO_CATEGORY, ignoreCase = true) &&
                it.photoUri.isNotBlank()
        }
    }
    val lifeMilestones = remember(records) {
        records.filter {
            it.moduleType == "HERITAGE_STORY" &&
                it.category.equals(DADA_MEMORIAL_MILESTONE_CATEGORY, ignoreCase = true)
        }
    }

    // Strict One-User-One-Tribute (Pushpanjali) state backed by Firestore records + SharedPreferences lock
    val pushpanjaliPrefs = remember(context) {
        context.getSharedPreferences(PUSHPANJALI_PREFS_NAME, Context.MODE_PRIVATE)
    }
    val offeredUserIds = remember(pushpanjaliRecords) {
        pushpanjaliRecords.mapNotNull { rec ->
            rec.subtitle.trim().ifBlank { rec.createdBy.trim() }.takeIf { it.isNotBlank() }
        }.toSet()
    }
    var localOfferedThisUser by remember(effectiveUserId) {
        mutableStateOf(pushpanjaliPrefs.getBoolean("offered_$effectiveUserId", false))
    }
    val hasOfferedPushpanjali = (effectiveUserId in offeredUserIds) || localOfferedThisUser
    val legacyBaseCount = memorialProfile?.amountOrSeats?.toIntOrNull() ?: 0
    val localOptimisticExtra = if (localOfferedThisUser && effectiveUserId !in offeredUserIds) 1 else 0
    val totalPushpanjaliCount = legacyBaseCount + offeredUserIds.size + localOptimisticExtra

    // Gentle Flower-Petal Shower Animation state
    var petalShowerTrigger by remember { mutableIntStateOf(0) }
    val petalProgress = remember { Animatable(1f) }
    LaunchedEffect(petalShowerTrigger) {
        if (petalShowerTrigger > 0) {
            petalProgress.snapTo(0f)
            petalProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2500, easing = LinearEasing)
            )
        }
    }

    // Screen UI State
    var activeTab by remember { mutableIntStateOf(0) } // 0 = સ્મૃતિ & પ્રાર્થના, 1 = ફોટો ગેલેરી, 2 = જીવન સફર
    var showAdminMenu by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddTributeDialog by remember { mutableStateOf(false) }
    var pendingTributePrefill by remember { mutableStateOf("") }
    var showAddPhotoDialog by remember { mutableStateOf(false) }
    var showAddMilestoneDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var isExportingCard by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<CommunityRecord?>(null) }
    var deletingRecord by remember { mutableStateOf<CommunityRecord?>(null) }

    // Resolved Memorial Display Fields
    val dadaName = remember(memorialProfile, isGu) {
        val raw = memorialProfile?.displayTitle(language)?.trim().orEmpty()
        if (raw.isBlank() || raw == "પૂજ્ય સ્વ. દાદાશ્રી" || raw == "Beloved Late Dada") {
            if (isGu) DEFAULT_DADA_NAME_GU else DEFAULT_DADA_NAME_EN
        } else {
            raw
        }
    }
    val dadaSubtitle = remember(memorialProfile, isGu) {
        memorialProfile?.subtitle?.trim()?.ifBlank { null }
            ?: if (isGu) DEFAULT_DADA_SUBTITLE_GU else DEFAULT_DADA_SUBTITLE_EN
    }
    val memorialDate = remember(memorialProfile, isGu) {
        val raw = memorialProfile?.eventDate?.trim().orEmpty()
        when {
            raw.isBlank() || raw == "૨૭/૧૦/૨૦૨૬" || raw == "27/10/2026" ->
                if (isGu) DEFAULT_DADA_DATE_GU else DEFAULT_DADA_DATE_EN
            else -> raw
        }
    }
    val dadaVillage = remember(memorialProfile, isGu) {
        memorialProfile?.location?.trim()?.ifBlank { null }
            ?: if (isGu) DEFAULT_DADA_VILLAGE_GU else DEFAULT_DADA_VILLAGE_EN
    }
    val dateAndVillagePillText = remember(memorialDate, dadaVillage, isGu) {
        val prefix = if (isGu) "💐 સ્વર્ગવાસ: $memorialDate" else "💐 Passed Away: $memorialDate"
        if (dadaVillage.isNotBlank()) "$prefix • $dadaVillage" else prefix
    }
    val dadaBiography = remember(memorialProfile, isGu) {
        memorialProfile?.details?.trim()?.ifBlank { null }
            ?: if (isGu) {
                "આપના અમૂલ્ય સંસ્કાર, સ્નેહ, સાદગી અને આશીર્વાદ સમગ્ર બગલા પરિવારના હૃદયમાં સદૈવ જીવંત રહેશે. પરમ કૃપાળુ પરમાત્મા આપના દિવ્ય આત્માને પરમ શાંતિ અર્પે એ જ ભાવભીની પ્રાર્થના."
            } else {
                "Your timeless values, love, simplicity, and blessings will forever live in the hearts of Bagla Parivar. May the Almighty grant eternal peace to your noble soul."
            }
    }
    val dadaPhotoUri = memorialProfile?.photoUri.orEmpty()

    fun buildFormattedShareText(): String = buildString {
        appendLine(
            if (isGu) "🙏 બગલા પરિવાર — ભાવભીની શ્રદ્ધાંજલિ • ॐ શાંતિ"
            else "🙏 Bagla Parivar — Heartfelt Tribute • Om Shanti"
        )
        appendLine(dadaName)
        appendLine(dadaSubtitle)
        appendLine(dateAndVillagePillText)
        appendLine()
        appendLine(dadaBiography)
        appendLine(if (isGu) "🙏 ॐ શાંતિ" else "🙏 Om Shanti")
    }

    fun handlePushpanjaliTap() {
        if (hasOfferedPushpanjali) {
            Toast.makeText(
                context,
                if (isGu) "તમે પહેલેથી જ પુષ્પાંજલિ અર્પણ કરી છે" else "You have already offered Pushpanjali",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        localOfferedThisUser = true
        pushpanjaliPrefs.edit().putBoolean("offered_$effectiveUserId", true).apply()
        petalShowerTrigger += 1

        val record = CommunityRecord(
            id = "",
            moduleType = "HERITAGE_STORY",
            category = DADA_MEMORIAL_PUSHPANJALI_CATEGORY,
            title = currentUserName.trim().ifBlank { "Family Member" },
            gujaratiTitle = currentUserName.trim().ifBlank { "પરિવારજન" },
            subtitle = effectiveUserId,
            eventDate = ContactAndExportHelpers.todayIsoDate(),
            details = if (isGu) "🙏 પુષ્પાંજલિ અર્પણ" else "🙏 Offered Pushpanjali",
            status = "ACTIVE",
            verified = true,
            consentGiven = true
        )
        onSaveRecord(record) {}
    }

    fun handleQuickTributeChip(phrase: String) {
        val safeAuthor = currentUserName.trim()
        if (safeAuthor.isNotBlank()) {
            onSaveRecord(
                CommunityRecord(
                    id = "",
                    moduleType = "HERITAGE_STORY",
                    category = DADA_MEMORIAL_TRIBUTE_CATEGORY,
                    title = safeAuthor,
                    gujaratiTitle = safeAuthor,
                    subtitle = if (isGu) "પરિવારજન" else "Family Member",
                    eventDate = ContactAndExportHelpers.todayIsoDate(),
                    details = phrase,
                    status = "ACTIVE",
                    verified = true,
                    consentGiven = true
                )
            ) {
                Toast.makeText(
                    context,
                    if (isGu) "તમારી ભાવભીની પ્રાર્થના અર્પણ થઈ 🙏" else "Your prayer has been shared 🙏",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            pendingTributePrefill = phrase
            showAddTributeDialog = true
        }
    }

    Scaffold(containerColor = screenBg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(screenBg)
        ) {
            // 1. Clean Top App Bar: ONLY Back Arrow + "દાદાની સ્મૃતિ" on left, Admin-only "⋮" on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("dada_memorial_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isGu) "પાછા જાઓ" else "Back",
                        tint = titleInk
                    )
                }
                Text(
                    text = if (isGu) "દાદાની સ્મૃતિ" else "Dada Memorial",
                    style = TextStyle(
                        fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleInk
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )
                if (isAdmin) {
                    Box {
                        IconButton(
                            onClick = { showAdminMenu = true },
                            modifier = Modifier.testTag("dada_memorial_admin_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = if (isGu) "એડમિન વિકલ્પો" else "Admin Options",
                                tint = titleInk
                            )
                        }
                        DropdownMenu(
                            expanded = showAdminMenu,
                            onDismissRequest = { showAdminMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isGu) "દાદાની વિગત સુધારો" else "Edit Memorial Details") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = accentSage) },
                                onClick = {
                                    showAdminMenu = false
                                    showEditProfileDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isGu) "ફોટો ગેલેરીમાં ફોટો ઉમેરો" else "Add Gallery Photo") },
                                leadingIcon = { Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = accentSage) },
                                onClick = {
                                    showAdminMenu = false
                                    showAddPhotoDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isGu) "જીવન સફર પ્રસંગ ઉમેરો" else "Add Life Milestone") },
                                leadingIcon = { Icon(Icons.Filled.Timeline, contentDescription = null, tint = accentSage) },
                                onClick = {
                                    showAdminMenu = false
                                    showAddMilestoneDialog = true
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = borderColor.copy(alpha = 0.8f))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 2. Main Memorial Card (Crisp White & Gold Theme + Gentle Flower-Petal Shower Overlay)
                item(key = "dada_memorial_hero") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dada_memorial_hero_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        shadowElevation = if (isDark) 1.dp else 2.5.dp
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Top dark-green pill badge
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = RoyalSageGreen
                                ) {
                                    Text(
                                        text = if (isGu) "🙏 ભાવભીની શ્રદ્ધાંજલિ • ॐ શાંતિ" else "🙏 Sacred Tribute • Om Shanti",
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        ),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                    )
                                }

                                Spacer(Modifier.height(2.dp))

                                // Circular Portrait with Thin Golden Border & Soft Floral/Golden Halo
                                DadaPortraitWithFloralHalo(
                                    photoUri = dadaPhotoUri,
                                    contentDescription = dadaName,
                                    isDark = isDark,
                                    accentSage = accentSage
                                )

                                // Grandfather's Name
                                Text(
                                    text = dadaName,
                                    style = TextStyle(
                                        fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                                        fontSize = 21.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleInk
                                    ),
                                    textAlign = TextAlign.Center
                                )

                                // Subtitle
                                Text(
                                    text = dadaSubtitle,
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = mutedInk
                                    ),
                                    textAlign = TextAlign.Center
                                )

                                // Single Combined Date & Village Pill Badge
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = mutedSageBg,
                                    border = BorderStroke(1.dp, accentSage.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = dateAndVillagePillText,
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentSage
                                        ),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }

                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MemorialGold.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .padding(vertical = 3.dp)
                                )

                                // Tribute Paragraph with comfortable line spacing
                                Text(
                                    text = dadaBiography,
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 13.5.sp,
                                        lineHeight = 23.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = titleInk.copy(alpha = 0.88f)
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                Spacer(Modifier.height(4.dp))

                                // 3. Interactive Action Buttons (One-Time Pushpanjali + Share)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val countDisplay = if (isGu) toGujaratiDigits(totalPushpanjaliCount) else totalPushpanjaliCount.toString()

                                    if (!hasOfferedPushpanjali) {
                                        Button(
                                            onClick = { handlePushpanjaliTap() },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = RoyalSageGreen,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1.45f)
                                                .height(44.dp)
                                                .testTag("dada_memorial_pushpanjali_btn")
                                        ) {
                                            Text(
                                                text = if (isGu) "🙏 પુષ્પાંજલિ અર્પણ ($countDisplay)" else "🙏 Offer Pushpanjali ($countDisplay)",
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        // Locked / Completed Soft Muted Green Outlined Badge (tapping again shows subtle toast)
                                        Surface(
                                            onClick = { handlePushpanjaliTap() },
                                            shape = RoundedCornerShape(12.dp),
                                            color = mutedSageBg,
                                            border = BorderStroke(1.dp, accentSage.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .weight(1.45f)
                                                .height(44.dp)
                                                .testTag("dada_memorial_pushpanjali_done_badge")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            ) {
                                                Text(
                                                    text = if (isGu) "✓ પુષ્પાંજલિ અર્પણ કરેલ છે ($countDisplay)" else "✓ Pushpanjali Offered ($countDisplay)",
                                                    style = TextStyle(
                                                        fontFamily = uiFont,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentSage
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { showShareDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, accentSage),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = cardBg,
                                            contentColor = accentSage
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(0.75f)
                                            .height(44.dp)
                                            .testTag("dada_memorial_share_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isGu) "શેર કરો" else "Share",
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Gentle Flower-Petal Shower Animation Overlay when Pushpanjali is offered
                            if (petalProgress.value < 0.99f) {
                                FlowerPetalShowerOverlay(
                                    progress = petalProgress.value,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                        }
                    }
                }

                // 4. Structured 3-Tab Navigation Bar directly below the main card
                item(key = "dada_memorial_tabs") {
                    DadaMemorialTabBar(
                        activeTab = activeTab,
                        isGu = isGu,
                        cardBg = cardBg,
                        borderColor = borderColor,
                        accentSage = accentSage,
                        mutedInk = mutedInk,
                        uiFont = uiFont,
                        onSelectTab = { activeTab = it }
                    )
                }

                // Tab 0: સ્મૃતિ & પ્રાર્થના (Family Memories & Quick Tribute Section)
                if (activeTab == 0) {
                    item(key = "tributes_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGu) "પરિવારની યાદો અને પ્રાર્થનાઓ" else "Family Memories & Prayers",
                                style = TextStyle(
                                    fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = titleInk
                                )
                            )
                            Text(
                                text = if (isGu) "${toGujaratiDigits(familyTributes.size)} સંદેશ" else "${familyTributes.size} messages",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedInk
                                )
                            )
                        }
                    }

                    if (familyTributes.isEmpty()) {
                        item(key = "empty_tributes") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Text(
                                    text = if (isGu) {
                                        "દાદાની મીઠી યાદો, સંસ્મરણો કે ભાવભીની પ્રાર્થના લખીને અહીં શેર કરો."
                                    } else {
                                        "Share your cherished memories and heartfelt prayers in remembrance of Dada."
                                    },
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = mutedInk
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)
                                )
                            }
                        }
                    } else {
                        items(familyTributes, key = { it.id }) { tribute ->
                            DadaTributeCard(
                                tribute = tribute,
                                language = language,
                                isGu = isGu,
                                isAdmin = isAdmin,
                                cardBg = cardBg,
                                borderColor = borderColor,
                                accentSage = accentSage,
                                titleInk = titleInk,
                                mutedInk = mutedInk,
                                uiFont = uiFont,
                                onDelete = { deletingRecord = tribute }
                            )
                        }
                    }

                    // Quick Suggestion Chips for Elders (one-tap posting)
                    item(key = "quick_tribute_chips") {
                        val quickPhrases = remember(isGu) {
                            if (isGu) {
                                listOf("ॐ શાંતિ 🙏", "સદાય સ્મરણમાં 💐", "ભાવભીની શ્રદ્ધાંજલિ 🕯️")
                            } else {
                                listOf("Om Shanti 🙏", "Forever Remembered 💐", "Heartfelt Tribute 🕯️")
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickPhrases.forEachIndexed { idx, phrase ->
                                Surface(
                                    onClick = { handleQuickTributeChip(phrase) },
                                    shape = RoundedCornerShape(99.dp),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, accentSage.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("dada_quick_chip_$idx")
                                ) {
                                    Text(
                                        text = phrase,
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = accentSage
                                        ),
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Full-Width Outlined Dark-Green Write Button
                    item(key = "add_tribute_cta") {
                        Surface(
                            onClick = {
                                pendingTributePrefill = ""
                                showAddTributeDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = cardBg,
                            border = BorderStroke(1.3.dp, accentSage),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("dada_memorial_add_tribute_btn")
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
                                    text = if (isGu) "શ્રદ્ધાંજલિ / સ્મૃતિ લખો" else "Write Tribute / Memory",
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentSage
                                    )
                                )
                            }
                        }
                    }
                }

                // Tab 1: ફોટો ગેલેરી (Family Photos)
                if (activeTab == 1) {
                    item(key = "gallery_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGu) "દાદાની યાદગાર તસવીરો" else "Cherished Photo Gallery",
                                style = TextStyle(
                                    fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = titleInk
                                )
                            )
                            Text(
                                text = if (isGu) "${toGujaratiDigits(galleryPhotos.size)} ફોટા" else "${galleryPhotos.size} photos",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    color = mutedInk
                                )
                            )
                        }
                    }

                    if (galleryPhotos.isEmpty()) {
                        item(key = "empty_gallery") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = null,
                                        tint = accentSage.copy(alpha = 0.7f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = if (isGu) {
                                            "અહીં દાદાના પરિવાર સાથેના યાદગાર ફોટા સંગ્રહિત કરવામાં આવશે."
                                        } else {
                                            "Memorable family photos of Dada will be preserved here."
                                        },
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 13.sp,
                                            lineHeight = 20.sp,
                                            color = mutedInk
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        val photoRows = galleryPhotos.chunked(2)
                        items(photoRows.size, key = { idx -> "photo_row_$idx" }) { rowIndex ->
                            val rowItems = photoRows[rowIndex]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { photo ->
                                    Surface(
                                        onClick = { previewPhoto = photo },
                                        shape = RoundedCornerShape(14.dp),
                                        color = cardBg,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1.1f)
                                            ) {
                                                AsyncImage(
                                                    model = photo.photoUri,
                                                    contentDescription = photo.displayTitle(language),
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (isAdmin) {
                                                    IconButton(
                                                        onClick = { deletingRecord = photo },
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(4.dp)
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.45f))
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.DeleteOutline,
                                                            contentDescription = if (isGu) "દૂર કરો" else "Delete",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = photo.displayTitle(language),
                                                    style = TextStyle(
                                                        fontFamily = uiFont,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = titleInk
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (photo.subtitle.isNotBlank()) {
                                                    Text(
                                                        text = photo.subtitle,
                                                        style = TextStyle(
                                                            fontFamily = uiFont,
                                                            fontSize = 11.sp,
                                                            color = mutedInk
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (isAdmin) {
                        item(key = "add_gallery_photo_cta") {
                            OutlinedButton(
                                onClick = { showAddPhotoDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, accentSage),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = accentSage),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "+ ફોટો ગેલેરીમાં ઉમેરો" else "+ Add Gallery Photo",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Tab 2: જીવન સફર (Life Timeline / Biography)
                if (activeTab == 2) {
                    item(key = "journey_header") {
                        Text(
                            text = if (isGu) "પૂજ્ય દાદાની જીવન સફર" else "Life Journey & Legacy",
                            style = TextStyle(
                                fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleInk
                            )
                        )
                    }

                    val timelineItems = if (lifeMilestones.isNotEmpty()) {
                        lifeMilestones
                    } else {
                        listOf(
                            CommunityRecord(
                                id = "default_m1",
                                eventDate = if (isGu) "પરિવારના મૂળ" else "Roots",
                                title = "Village Heritage — Ranesari",
                                gujaratiTitle = "રાણેસરી — બગલા પરિવારના સંસ્કારી મૂળ",
                                details = if (isGu) {
                                    "સાદગી, પરિશ્રમ અને સત્યનિષ્ઠાથી સમગ્ર પરિવારને એકતાના તાંતણે બાંધી રાખનાર પ્રેરણાસ્ત્રોત."
                                } else {
                                    "A lifelong pillar of simplicity, hard work, and unity for the entire Bagla Parivar."
                                }
                            ),
                            CommunityRecord(
                                id = "default_m2",
                                eventDate = if (isGu) "સમાજ સેવા" else "Community",
                                title = "Guidance & Elder Wisdom",
                                gujaratiTitle = "વડીલ માર્ગદર્શન અને સ્નેહભર્યો વ્યવહાર",
                                details = if (isGu) {
                                    "દરેક પેઢીને પ્રેમ, ધૈર્ય અને સદાચારનો સાચો માર્ગ બતાવનાર આદરણીય વડીલ."
                                } else {
                                    "Guided every generation with patience, warmth, and timeless cultural values."
                                }
                            ),
                            CommunityRecord(
                                id = "default_m3",
                                eventDate = memorialDate,
                                title = "Eternal Peace",
                                gujaratiTitle = "અનંતની સફર • સદૈવ સ્મરણમાં",
                                details = dadaBiography
                            )
                        )
                    }

                    items(timelineItems, key = { it.id }) { milestone ->
                        val isCustom = !milestone.id.startsWith("default_m")
                        DadaTimelineMilestoneCard(
                            milestone = milestone,
                            language = language,
                            isGu = isGu,
                            canDelete = isAdmin && isCustom,
                            cardBg = cardBg,
                            borderColor = borderColor,
                            accentSage = accentSage,
                            mutedSageBg = mutedSageBg,
                            titleInk = titleInk,
                            mutedInk = mutedInk,
                            uiFont = uiFont,
                            onDelete = { deletingRecord = milestone }
                        )
                    }

                    if (isAdmin) {
                        item(key = "add_milestone_cta") {
                            OutlinedButton(
                                onClick = { showAddMilestoneDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, accentSage),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = accentSage),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "જીવન પ્રસંગ ઉમેરો" else "Add Life Milestone",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showShareDialog) {
        DadaMemorialShareDialog(
            isGu = isGu,
            isBusy = isExportingCard,
            onShareCardImage = {
                isExportingCard = true
                scope.launch {
                    val res = DadaMemorialCardExporter.shareMemorialImage(
                        context = context,
                        name = dadaName,
                        subtitle = dadaSubtitle,
                        dateAndVillage = dateAndVillagePillText,
                        biography = dadaBiography,
                        photoUri = dadaPhotoUri,
                        caption = buildFormattedShareText(),
                        isGu = isGu
                    )
                    isExportingCard = false
                    showShareDialog = false
                    if (res.isFailure) {
                        ContactAndExportHelpers.shareText(context, buildFormattedShareText(), dadaName)
                    }
                }
            },
            onDownloadCardImage = {
                isExportingCard = true
                scope.launch {
                    val res = DadaMemorialCardExporter.saveToGallery(
                        context = context,
                        name = dadaName,
                        subtitle = dadaSubtitle,
                        dateAndVillage = dateAndVillagePillText,
                        biography = dadaBiography,
                        photoUri = dadaPhotoUri,
                        isGu = isGu
                    )
                    isExportingCard = false
                    showShareDialog = false
                    Toast.makeText(
                        context,
                        if (res.isSuccess) {
                            if (isGu) "શ્રદ્ધાંજલિ ઈ-કાર્ડ ગેલેરીમાં સેવ થયું ✓" else "Memorial e-card saved to Gallery ✓"
                        } else {
                            if (isGu) "કાર્ડ સેવ કરવામાં મુશ્કેલી આવી" else "Could not save card"
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onShareTextOnly = {
                showShareDialog = false
                ContactAndExportHelpers.shareText(context, buildFormattedShareText(), dadaName)
            },
            onDismiss = { showShareDialog = false }
        )
    }

    if (showEditProfileDialog) {
        EditDadaMemorialProfileDialog(
            initial = memorialProfile,
            defaultName = dadaName,
            defaultDate = memorialDate,
            defaultSubtitle = dadaSubtitle,
            defaultVillage = dadaVillage,
            defaultBio = dadaBiography,
            isGu = isGu,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveRecord(updated) { showEditProfileDialog = false }
            }
        )
    }

    if (showAddTributeDialog) {
        AddDadaTributeDialog(
            isGu = isGu,
            defaultAuthorName = currentUserName.trim(),
            initialMessage = pendingTributePrefill,
            onDismiss = {
                showAddTributeDialog = false
                pendingTributePrefill = ""
            },
            onSave = { created ->
                onSaveRecord(created) {
                    showAddTributeDialog = false
                    pendingTributePrefill = ""
                }
            }
        )
    }

    if (showAddPhotoDialog) {
        AddDadaGalleryPhotoDialog(
            isGu = isGu,
            onDismiss = { showAddPhotoDialog = false },
            onSave = { created ->
                onSaveRecord(created) { showAddPhotoDialog = false }
            }
        )
    }

    if (showAddMilestoneDialog) {
        AddDadaLifeMilestoneDialog(
            isGu = isGu,
            onDismiss = { showAddMilestoneDialog = false },
            onSave = { created ->
                onSaveRecord(created) { showAddMilestoneDialog = false }
            }
        )
    }

    previewPhoto?.let { photo ->
        AlertDialog(
            onDismissRequest = { previewPhoto = null },
            title = { Text(photo.displayTitle(language), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsyncImage(
                        model = photo.photoUri,
                        contentDescription = photo.displayTitle(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    if (photo.subtitle.isNotBlank()) {
                        Text(photo.subtitle, fontSize = 13.sp, color = mutedInk)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewPhoto = null }) {
                    Text(if (isGu) "બંધ કરો" else "Close")
                }
            }
        )
    }

    deletingRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            title = { Text(if (isGu) "વિગત દૂર કરો?" else "Delete Item?", fontWeight = FontWeight.Bold) },
            text = { Text(if (isGu) "આ નોંધ દૂર કરવાની ખાતરી કરો." else "Are you sure you want to remove this entry?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRecord(target.id)
                        deletingRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White)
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
}

@Composable
private fun DadaPortraitWithFloralHalo(
    photoUri: String,
    contentDescription: String,
    isDark: Boolean,
    accentSage: Color
) {
    val avatarBackdrop = if (isDark) Color(0xFF26352E) else Color(0xFFEAF2EE)
    Box(
        modifier = Modifier.size(126.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft subtle golden/floral halo ring behind portrait
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerRadius = size.minDimension / 2f

            // Subtle radial golden halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MemorialGold.copy(alpha = 0.24f),
                        MemorialGoldSoft.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerRadius
                ),
                radius = outerRadius,
                center = Offset(cx, cy)
            )

            // 12 delicate golden floral petals softly arrayed around the halo
            val petalRingRadius = outerRadius * 0.87f
            val petalW = outerRadius * 0.12f
            val petalH = outerRadius * 0.20f
            for (i in 0 until 12) {
                val deg = i * 30f
                val rad = deg * (PI / 180.0)
                val px = cx + (petalRingRadius * cos(rad)).toFloat()
                val py = cy + (petalRingRadius * sin(rad)).toFloat()
                rotate(degrees = deg + 90f, pivot = Offset(px, py)) {
                    drawOval(
                        color = MemorialGold.copy(alpha = if (i % 2 == 0) 0.42f else 0.26f),
                        topLeft = Offset(px - petalW / 2f, py - petalH / 2f),
                        size = Size(petalW, petalH)
                    )
                }
            }
        }

        // Crisp circular portrait with thin golden border
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(avatarBackdrop)
                .border(2.dp, MemorialGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (photoUri.isNotBlank()) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = contentDescription,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.ic_dada_memorial_avatar),
                    contentDescription = contentDescription,
                    tint = accentSage,
                    modifier = Modifier.size(64.dp)
                )
            }
        }
    }
}

@Composable
private fun FlowerPetalShowerOverlay(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val petals = remember {
        val palette = listOf(
            Color(0xFFF59E0B), // Marigold gold
            Color(0xFFFBBF24), // Soft saffron
            Color(0xFFFDE68A), // Pale petal gold
            Color(0xFFFDA4AF), // Soft rose
            Color(0xFFE5C17A)  // Warm champagne gold
        )
        List(24) { idx ->
            FlowerPetalSpec(
                xFraction = ((idx * 17 + 7) % 94 + 3) / 100f,
                startYOffset = -((idx % 5) * 0.08f),
                speedFactor = 0.85f + (idx % 4) * 0.12f,
                swayAmp = 14f + (idx % 3) * 8f,
                swayFreq = 2.2f + (idx % 4) * 0.55f,
                sizeDp = 7f + (idx % 3) * 2.5f,
                initialAngle = (idx * 37f) % 360f,
                spinDeg = if (idx % 2 == 0) 140f else -130f,
                color = palette[idx % palette.size]
            )
        }
    }

    Canvas(modifier = modifier) {
        val globalFade = when {
            progress < 0.12f -> progress / 0.12f
            progress > 0.72f -> ((1f - progress) / 0.28f).coerceIn(0f, 1f)
            else -> 1f
        }
        petals.forEach { p ->
            val localP = (progress * p.speedFactor + p.startYOffset).coerceIn(0f, 1.15f)
            if (localP > 0f) {
                val y = localP * size.height
                val x = (p.xFraction * size.width) +
                    sin(localP * p.swayFreq * PI.toFloat()) * p.swayAmp
                val petalPx = p.sizeDp.dp.toPx()
                val angle = p.initialAngle + localP * p.spinDeg
                rotate(degrees = angle, pivot = Offset(x, y)) {
                    drawOval(
                        color = p.color.copy(alpha = 0.82f * globalFade),
                        topLeft = Offset(x - petalPx * 0.65f, y - petalPx * 0.35f),
                        size = Size(petalPx * 1.3f, petalPx * 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DadaMemorialTabBar(
    activeTab: Int,
    isGu: Boolean,
    cardBg: Color,
    borderColor: Color,
    accentSage: Color,
    mutedInk: Color,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    onSelectTab: (Int) -> Unit
) {
    val tabs = listOf(
        if (isGu) "સ્મૃતિ & પ્રાર્થના" else "Memories",
        if (isGu) "ફોટો ગેલેરી" else "Gallery",
        if (isGu) "જીવન સફર" else "Life Journey"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { index, title ->
                val selected = activeTab == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectTab(index) }
                        .padding(top = 12.dp)
                        .testTag("dada_memorial_tab_$index"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) accentSage else mutedInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(if (selected) accentSage else Color.Transparent)
                    )
                }
            }
        }
    }
}

@Composable
private fun DadaTributeCard(
    tribute: CommunityRecord,
    language: AppLanguage,
    isGu: Boolean,
    isAdmin: Boolean,
    cardBg: Color,
    borderColor: Color,
    accentSage: Color,
    titleInk: Color,
    mutedInk: Color,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tribute.displayTitle(language),
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentSage
                        )
                    )
                    val meta = listOf(tribute.subtitle, tribute.eventDate)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                color = mutedInk
                            )
                        )
                    }
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = if (isGu) "દૂર કરો" else "Delete",
                            tint = Color(0xFFDC2626).copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (tribute.details.isNotBlank()) {
                Text(
                    text = tribute.details,
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 13.5.sp,
                        lineHeight = 21.sp,
                        color = titleInk
                    )
                )
            }
        }
    }
}

@Composable
private fun DadaTimelineMilestoneCard(
    milestone: CommunityRecord,
    language: AppLanguage,
    isGu: Boolean,
    canDelete: Boolean,
    cardBg: Color,
    borderColor: Color,
    accentSage: Color,
    mutedSageBg: Color,
    titleInk: Color,
    mutedInk: Color,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(accentSage)
                    .border(2.dp, MemorialGold, CircleShape)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (milestone.eventDate.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = mutedSageBg
                        ) {
                            Text(
                                text = milestone.eventDate,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentSage
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = if (isGu) "દૂર કરો" else "Delete",
                                tint = Color(0xFFDC2626).copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = milestone.displayTitle(language),
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleInk
                    )
                )
                if (milestone.details.isNotBlank()) {
                    Text(
                        text = milestone.details,
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = mutedInk
                        )
                    )
                }
            }
        }
    }
}
