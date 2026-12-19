package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.AppCreatorOverride
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.LocalEcosystemStore
import com.example.domain.ContactAndExportHelpers
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CREATOR_NAME_GU = "નવીન ચૌધરી"
private const val CREATOR_NAME_EN = "Navin Chaudhari"
private const val CREATOR_EMAIL = "navinbhaichaudhary108@gmail.com"
private const val OFFICIAL_APK_RELEASE_URL =
    "https://github.com/navinbhaichaudhary108-pixel/BAGLA-PARIVAR-APP/releases/latest"
private const val DEFAULT_WHATSAPP_GREETING_GU =
    "જય શ્રી કૃષ્ણ, બગલા પરિવાર એપ બાબતે મદદ/માહિતી માટે સંપર્ક કરું છું."
private const val DEFAULT_WHATSAPP_GREETING_EN =
    "Jay Shree Krishna, contacting regarding Bagla Parivar app help/information."

private val AntiqueGold = Color(0xFFC5A059)
private val SoftGoldAccent = Color(0xFFF3D999)
private val PurposeHeartRed = Color(0xFFDC2626)
private val LuxuryWarmCream = Color(0xFFFFFBF2)
private val WhatsAppBrandGreen = Color(0xFF128C7E)

private data class CreatorIssueOption(
    val id: String,
    val labelGu: String,
    val labelEn: String
)

private val CREATOR_ISSUE_OPTIONS = listOf(
    CreatorIssueOption("EDIT_INFO", "✏️ માહિતી સુધારવી છે", "✏️ Update Info"),
    CreatorIssueOption("TECH_ISSUE", "⚙️ એપમાં ટેકનિકલ સમસ્યા", "⚙️ Technical Issue"),
    CreatorIssueOption("SUGGESTION", "💡 નવું સૂચન", "💡 New Suggestion"),
    CreatorIssueOption("OTHER_HELP", "🤝 અન્ય મદદ", "🤝 Other Help")
)

private data class SubmittedRequestReceipt(
    val topicLabel: String,
    val channelLabel: String,
    val timeLabel: String,
    val hasPhoto: Boolean
)

/**
 * Royal Sage-Green & Antique Gold Trust & Support Hub ("એપ નિર્માતા") screen for BAGLA PARIVAR.
 * Contains ONLY creator profile, family-unity purpose with signature, compact 1-row quick contact,
 * smart feedback & correction form (with Voice-to-Text + Photo Picker), privacy seal, FAQs, and App Share.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppCreatorScreen(
    language: AppLanguage,
    currentUserName: String,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    onBack: () -> Unit,
    currentUserEmail: String? = null,
    communityRecords: List<CommunityRecord> = emptyList(),
    onSaveCreatorProfile: ((CommunityRecord) -> Unit)? = null
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ecosystemStore = remember(context) { LocalEcosystemStore(context) }

    BackHandler(onBack = onBack)

    // Resolve Creator profile details from directory with respectful defaults
    val creatorMember = remember(members) {
        members.firstOrNull { m ->
            m.email.equals(CREATOR_EMAIL, ignoreCase = true) ||
                (m.fullName.contains("navin", ignoreCase = true) &&
                    m.fullName.contains("chaudhary", ignoreCase = true)) ||
                m.gujaratiName.contains("નવીન")
        }
    }
    val primaryFamilyProfile = remember(familyProfiles) { familyProfiles.firstOrNull() }

    // Resolve Logged-in member for auto-filling "તમારું નામ *" and "સભ્ય ID / શાખા"
    val loggedInMember = remember(members, currentUserName, currentUserEmail) {
        val cleanEmail = currentUserEmail?.trim().orEmpty()
        val cleanName = currentUserName.trim()
        members.firstOrNull { m ->
            (cleanEmail.isNotBlank() && m.email.equals(cleanEmail, ignoreCase = true)) ||
                (cleanName.isNotBlank() && (
                    m.fullName.equals(cleanName, ignoreCase = true) ||
                        m.gujaratiName.equals(cleanName, ignoreCase = true)
                    ))
        }
    }

    val autoMemberIdAndBranch = remember(loggedInMember, isGu) {
        val code = loggedInMember?.memberCode?.trim().orEmpty()
        val branch = loggedInMember?.branchName?.trim().orEmpty()
        listOf(code, branch).filter { it.isNotBlank() }.joinToString(" • ")
    }

    val creatorPhone = remember(creatorMember, primaryFamilyProfile) {
        val fromMember = creatorMember?.phone?.trim().orEmpty()
            .ifBlank { creatorMember?.whatsappNumber?.trim().orEmpty() }
        if (fromMember.isNotBlank()) {
            fromMember
        } else {
            val contactDigits = primaryFamilyProfile?.contactInfo.orEmpty().filter { it.isDigit() }
            if (contactDigits.length >= 10) contactDigits.takeLast(10) else ""
        }
    }
    val creatorWhatsApp = remember(creatorMember, creatorPhone) {
        creatorMember?.whatsappNumber?.trim().orEmpty().ifBlank { creatorPhone }
    }
    val cloudCreatorOverride = remember(communityRecords) {
        communityRecords
            .firstOrNull {
                it.id == AppCreatorOverride.APP_CREATOR_RECORD_ID ||
                    it.moduleType == AppCreatorOverride.APP_CREATOR_MODULE_TYPE
            }
            ?.let { AppCreatorOverride.fromCommunityRecord(it) }
    }
    var localCreatorOverride by remember(ecosystemStore) {
        mutableStateOf(ecosystemStore.loadAppCreatorOverride())
    }
    val activeOverride = localCreatorOverride ?: cloudCreatorOverride
    var showEditCreatorDialog by remember { mutableStateOf(false) }

    val defaultCreatorName = if (isGu) CREATOR_NAME_GU else CREATOR_NAME_EN
    val defaultVillageRaw = remember(creatorMember, primaryFamilyProfile, isGu) {
        creatorMember?.village?.trim().orEmpty()
            .ifBlank { primaryFamilyProfile?.mainVillage?.trim().orEmpty() }
            .ifBlank { if (isGu) "રાણેસરી" else "Ranesari" }
    }
    val defaultRoleRaw = if (isGu) "વનરક્ષક, વન વિભાગ ગુજરાત" else "Forest Guard, Gujarat Forest Dept."
    val defaultWorkLocationRaw = if (isGu) "જૂનાગઢ" else "Junagadh"
    val defaultVersionTagline = if (isGu) {
        "બગલા પરિવાર એપ v${BuildConfig.VERSION_NAME} • એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો"
    } else {
        "Bagla Parivar App v${BuildConfig.VERSION_NAME} • One Family – One Identity – One Digital Heritage"
    }
    val defaultPurposeText = if (isGu) {
        "જય શ્રી કૃષ્ણ!\n\n" +
            "મારા પરમ પૂજ્ય દાદાશ્રી સ્વ. જગશીભાઈ ગોવદાભાઈ પટેલની પાવન સ્મૃતિ અને તેમના સંસ્કારોને જીવંત રાખવાના શુભ સંકલ્પ સાથે આ એપ તૈયાર કરવામાં આવી છે. બગલા પરિવારના દરેક સભ્યને ડિજિટલ રીતે એક તાંતણે જોડવા, આપણા પરિવારનો ગૌરવશાળી વારસો અને વંશવૃક્ષ આવનારી પેઢી માટે સુરક્ષિત રાખવા, તેમજ સુખ-દુઃખના પ્રસંગોએ પરિવારના સૌ સભ્યો એકબીજાને મદદરૂપ થઈ શકે તે જ આ એપનો મુખ્ય ઉદ્દેશ્ય છે.\n\n" +
            "આપ સૌ વડીલોના આશીર્વાદ અને પરિવારના સહકારથી આપણો પરિવાર હંમેશા એક અને સમૃદ્ધ રહે તેવી પ્રાર્થના."
    } else {
        "Jay Shree Krishna!\n\n" +
            "This app has been lovingly created in sacred memory of my beloved grandfather, Late Jagshibhai Govdabhai Patel, with a heartfelt resolve to keep his values alive. Its core purpose is to digitally unite every member of the Bagla Parivar, preserve our proud heritage and family tree for future generations, and help all family members support one another in moments of joy and need.\n\n" +
            "With the blessings of our elders and cooperation of every member, may our family always remain united and prosperous."
    }
    val defaultSignature = if (isGu) {
        "— આપનો સ્નેહી, નવીનભાઈ કાનાભાઈ ચૌધરી (રાણેસરી)"
    } else {
        "— With warm regards, Navinbhai Kanabhai Chaudhari (Ranesari)"
    }

    val creatorDisplayName = activeOverride?.name?.trim()?.takeIf { it.isNotBlank() } ?: defaultCreatorName
    val creatorVillageRaw = activeOverride?.village?.trim()?.takeIf { it.isNotBlank() } ?: defaultVillageRaw
    val creatorVillageLine = if (isGu) "ગામ: $creatorVillageRaw" else "Village: $creatorVillageRaw"
    val creatorRoleRaw = activeOverride?.roleJob?.trim()?.takeIf { it.isNotBlank() } ?: defaultRoleRaw
    val creatorRoleLine = if (isGu) "નોકરી: $creatorRoleRaw" else "Occupation: $creatorRoleRaw"
    val creatorWorkLocationRaw = activeOverride?.workLocation?.trim()?.takeIf { it.isNotBlank() } ?: defaultWorkLocationRaw
    val creatorWorkLocationLine = if (isGu) "ફરજનું સ્થળ: $creatorWorkLocationRaw" else "Duty Location: $creatorWorkLocationRaw"
    val creatorVersionTagline = activeOverride?.versionTagline?.trim()?.takeIf { it.isNotBlank() } ?: defaultVersionTagline
    val creatorPurposeText = activeOverride?.purposeText?.trim()?.takeIf { it.isNotBlank() } ?: defaultPurposeText
    val creatorSignatureText = activeOverride?.signature?.trim()?.takeIf { it.isNotBlank() } ?: defaultSignature
    val creatorPhotoRemoved = activeOverride?.photoRemoved == true
    val creatorPhotoUri = remember(creatorMember, activeOverride) {
        if (activeOverride?.photoRemoved == true) ""
        else activeOverride?.photoUri?.trim()?.takeIf { it.isNotBlank() }
            ?: creatorMember?.profilePhotoUri?.trim().orEmpty()
    }
    val warmCreamCardBg = if (isDark) MaterialTheme.colorScheme.surface else LuxuryWarmCream
    val cardTextPrimary = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF1A2420)

    var senderName by remember(currentUserName, loggedInMember) {
        mutableStateOf(
            currentUserName.trim().ifBlank { loggedInMember?.displayName(language).orEmpty() }
        )
    }
    var memberIdBranch by remember(autoMemberIdAndBranch) {
        mutableStateOf(autoMemberIdAndBranch)
    }
    var selectedIssueId by remember { mutableStateOf(CREATOR_ISSUE_OPTIONS.first().id) }
    var feedbackMessage by remember { mutableStateOf("") }
    var attachedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var isFeedbackError by remember { mutableStateOf(false) }
    var lastReceipt by remember { mutableStateOf<SubmittedRequestReceipt?>(null) }

    // Zero-permission Android Photo Picker for optional correction photo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedPhotoUri = uri
            feedbackBanner = null
        }
    }

    // Zero-permission Gujarati/English Voice-to-Text launcher for elder-friendly typing
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                feedbackMessage = if (feedbackMessage.isBlank()) spoken else "${feedbackMessage.trim()} $spoken"
                feedbackBanner = null
            }
        }
    }

    fun launchVoiceDictation() {
        val langTag = if (isGu) "gu-IN" else "en-IN"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isGu) "તમારો સંદેશ ગુજરાતીમાં બોલો..." else "Speak your message..."
            )
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            isFeedbackError = true
            feedbackBanner = if (isGu) {
                "આ ફોનમાં વોઇસ ટાઇપિંગ ઉપલબ્ધ નથી. કૃપા કરીને લખીને મોકલો."
            } else {
                "Voice typing is unavailable on this device. Please type your message."
            }
        }
    }

    fun openWhatsAppToCreator(message: String, photoUri: Uri? = null) {
        if (photoUri != null) {
            val imageIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, photoUri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setPackage("com.whatsapp")
            }
            val sentWithImage = runCatching {
                context.startActivity(imageIntent)
                true
            }.getOrDefault(false)
            if (sentWithImage) return
        }
        val digits = creatorWhatsApp.filter { it.isDigit() }
        if (digits.length >= 10) {
            ContactAndExportHelpers.openWhatsApp(context, digits, message)
        } else {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage("com.whatsapp")
            }
            val openedDirect = runCatching {
                context.startActivity(waIntent)
                true
            }.getOrDefault(false)
            if (!openedDirect) {
                ContactAndExportHelpers.shareText(
                    context = context,
                    title = if (isGu) "બગલા પરિવાર સંપર્ક" else "Contact Bagla Parivar Creator",
                    text = message
                )
            }
        }
    }

    fun openEmailToCreator(subject: String, body: String, photoUri: Uri? = null) {
        if (photoUri != null) {
            val attachIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(CREATOR_EMAIL))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                putExtra(Intent.EXTRA_STREAM, photoUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val opened = runCatching {
                context.startActivity(
                    Intent.createChooser(
                        attachIntent,
                        if (isGu) "ઈમેલ એપ પસંદ કરો" else "Choose Email App"
                    )
                )
                true
            }.getOrDefault(false)
            if (opened) return
        }
        val mailUri = Uri.parse(
            "mailto:$CREATOR_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
        val opened = runCatching {
            context.startActivity(Intent(Intent.ACTION_SENDTO, mailUri))
            true
        }.getOrDefault(false)
        if (!opened) {
            ContactAndExportHelpers.shareText(context, subject, body)
        }
    }

    fun buildFormattedFeedback(): String? {
        val cleanName = senderName.trim()
        val cleanMsg = feedbackMessage.trim()
        if (cleanName.isBlank() || cleanMsg.isBlank()) {
            isFeedbackError = true
            feedbackBanner = if (isGu) {
                "કૃપા કરીને તમારું નામ અને સંદેશ બંને લખો."
            } else {
                "Please enter both your name and message."
            }
            return null
        }
        val issueOption = CREATOR_ISSUE_OPTIONS.firstOrNull { it.id == selectedIssueId }
            ?: CREATOR_ISSUE_OPTIONS.first()
        val cleanIdBranch = memberIdBranch.trim()
        return if (isGu) {
            buildString {
                appendLine("જય શ્રી કૃષ્ણ! 🙏")
                appendLine("બગલા પરિવાર એપ (v${BuildConfig.VERSION_NAME}) — સહાય / સૂચન")
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("• નામ: $cleanName")
                if (cleanIdBranch.isNotBlank()) appendLine("• સભ્ય ID / શાખા: $cleanIdBranch")
                appendLine("• વિષય: ${issueOption.labelGu}")
                appendLine("• વિગત: $cleanMsg")
                if (attachedPhotoUri != null && selectedIssueId == "EDIT_INFO") {
                    appendLine("• ફોટો જોડાણ: સાથે મોકલેલ છે")
                }
            }
        } else {
            buildString {
                appendLine("Jay Shree Krishna! 🙏")
                appendLine("Bagla Parivar App (v${BuildConfig.VERSION_NAME}) — Support / Feedback")
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("• Name: $cleanName")
                if (cleanIdBranch.isNotBlank()) appendLine("• Member ID / Branch: $cleanIdBranch")
                appendLine("• Topic: ${issueOption.labelEn}")
                appendLine("• Message: $cleanMsg")
                if (attachedPhotoUri != null && selectedIssueId == "EDIT_INFO") {
                    appendLine("• Photo Attachment: Included")
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isGu) "એપ નિર્માતા" else "App Creator",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("app_creator_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isGu) "પાછા જાઓ" else "Go Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showEditCreatorDialog = true },
                        modifier = Modifier.testTag("app_creator_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isGu) "સુધારો" else "Edit",
                            tint = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Royal Sage-Green (#1E4635) & Antique Gold (#C5A059) Creator Profile Header Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_creator_profile_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalSageGreen),
                    border = BorderStroke(1.2.dp, AntiqueGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalSageGreen)
                            .padding(horizontal = 18.dp, vertical = 20.dp)
                    ) {
                        // Top-left Bagla Parivar Official Logo inside clean circular white/gold-bordered badge
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(1.4.dp, AntiqueGold),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(44.dp)
                                .testTag("creator_card_parivar_logo")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_launcher_logo),
                                contentDescription = if (isGu) "બગલા પરિવાર લોગો" else "Bagla Parivar Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp)
                                    .clip(CircleShape)
                            )
                        }

                        // Top-right Edit button on the green creator profile card
                        IconButton(
                            onClick = { showEditCreatorDialog = true },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .testTag("creator_profile_card_edit_btn")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.92f),
                                border = BorderStroke(1.2.dp, AntiqueGold)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = if (isGu) "સુધારો" else "Edit",
                                    tint = RoyalSageGreen,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(18.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            // Centered Circular Portrait Framed in a Double Antique Gold Ring + Gold Badge
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(CircleShape)
                                        .border(2.2.dp, AntiqueGold, CircleShape)
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .border(2.2.dp, SoftGoldAccent, CircleShape)
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFFDF7EC),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        if (creatorPhotoUri.isNotBlank()) {
                                            AsyncImage(
                                                model = creatorPhotoUri,
                                                contentDescription = creatorDisplayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.radialGradient(
                                                            colors = listOf(Color(0xFFFFF8E7), Color(0xFFF3DFBA))
                                                        )
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                                                    contentDescription = creatorDisplayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(4.dp)
                                                        .clip(CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = SoftGoldAccent,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .border(2.dp, RoyalSageGreen, CircleShape)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = null,
                                            tint = RoyalSageGreen,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            // Creator Name in Bold White Typography
                            Text(
                                text = creatorDisplayName,
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            // Antique Gold-Bordered Pill Badge: "⚙️ એપ નિર્માતા • બગલા પરિવાર"
                            Surface(
                                color = AntiqueGold.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.2.dp, AntiqueGold)
                            ) {
                                Text(
                                    text = if (isGu) "⚙️ એપ નિર્માતા • બગલા પરિવાર" else "⚙️ App Creator • Bagla Parivar",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftGoldAccent,
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp)
                                )
                            }

                            // Clean Centered Village, Job & Duty Location Details (no red pin icon)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = creatorVillageLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = creatorRoleLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = SoftGoldAccent,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = creatorWorkLocationLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.94f),
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Fine Subtle Antique Gold Divider Line
                            HorizontalDivider(
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .padding(top = 4.dp),
                                thickness = 0.8.dp,
                                color = AntiqueGold.copy(alpha = 0.45f)
                            )

                            // Official Footer Tagline
                            Text(
                                text = creatorVersionTagline,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF6E7BF).copy(alpha = 0.92f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 2A. Warm Cream-and-Gold Purpose Card ("એપ બનાવવાનો શુભ હેતુ") with single crisp Red Heart icon
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creator_purpose_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = warmCreamCardBg),
                    border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.75f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PurposeHeartRed.copy(alpha = if (isDark) 0.22f else 0.12f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = PurposeHeartRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isGu) "એપ બનાવવાનો શુભ હેતુ" else "Purpose of This App",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { showEditCreatorDialog = true },
                                modifier = Modifier.testTag("creator_purpose_card_edit_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = if (isGu) "સુધારો" else "Edit",
                                    tint = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = creatorPurposeText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 23.5.sp
                            ),
                            color = cardTextPrimary
                        )
                        HorizontalDivider(color = AntiqueGold.copy(alpha = 0.45f))
                        Text(
                            text = creatorSignatureText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontStyle = FontStyle.Italic
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) SoftGoldAccent else Color(0xFF9A6D12),
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 2B. Sleek Single-Row 3-Button Quick-Contact Bar (Unified Royal Sage-Green & Antique Gold)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creator_quick_contact_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Button 1: "[ 📞 કૉલ ]" (Royal Sage-Green #1E4635)
                    Surface(
                        onClick = {
                            if (creatorPhone.isNotBlank()) {
                                ContactAndExportHelpers.dialPhone(context, creatorPhone)
                            } else {
                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL)) }
                                isFeedbackError = false
                                feedbackBanner = if (isGu) {
                                    "ડાયલર ખોલવામાં આવ્યું છે. તમે સીધા WhatsApp અથવા ઈમેલ પર પણ સંપર્ક કરી શકો છો."
                                } else {
                                    "Dialer opened. You can also reach out directly via WhatsApp or Email."
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = RoyalSageGreen,
                        border = BorderStroke(1.2.dp, AntiqueGold.copy(alpha = 0.85f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("creator_call_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = if (isGu) "📞 કૉલ" else "📞 Call",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Button 2: "[ 💬 WhatsApp ]" (WhatsApp Green)
                    Surface(
                        onClick = {
                            openWhatsAppToCreator(
                                if (isGu) DEFAULT_WHATSAPP_GREETING_GU else DEFAULT_WHATSAPP_GREETING_EN
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = WhatsAppBrandGreen,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("creator_whatsapp_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = "💬 WhatsApp",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Button 3: "[ ✉️ ઈમેલ ]" (White with Antique Gold border #C5A059 and Royal Sage-Green text)
                    Surface(
                        onClick = {
                            openEmailToCreator(
                                subject = if (isGu) "બગલા પરિવાર એપ — મદદ / સૂચન" else "Bagla Parivar App — Help / Feedback",
                                body = if (isGu) DEFAULT_WHATSAPP_GREETING_GU else DEFAULT_WHATSAPP_GREETING_EN
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) Color(0xFF1F2421) else Color.White,
                        border = BorderStroke(1.2.dp, AntiqueGold),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("creator_email_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = if (isGu) "✉️ ઈમેલ" else "✉️ Email",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) SoftGoldAccent else RoyalSageGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. Smart Feedback & Correction Form ("સમસ્યા અથવા સૂચન લખો") — Unified Crisp White & Royal Sage-Green (#1E4635)
            item {
                val formCardBg = if (isDark) Color(0xFF1F2421) else Color.White
                val formBorder = if (isDark) Color(0xFF33443B) else Color(0xFFE2E8E4)
                val accentSage = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                val softSageBg = if (isDark) Color(0xFF23332B) else Color(0xFFE8F0EC)
                val formTitleInk = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creator_feedback_form_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = formCardBg),
                    border = BorderStroke(1.dp, formBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 1.dp else 1.5.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isGu) "સમસ્યા અથવા સૂચન લખો" else "Write Feedback or Correction",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentSage
                        )

                        // Auto-filled Name Field
                        OutlinedTextField(
                            value = senderName,
                            onValueChange = {
                                senderName = it
                                feedbackBanner = null
                            },
                            label = { Text(if (isGu) "તમારું નામ *" else "Your Name *") },
                            placeholder = {
                                Text(if (isGu) "દા.ત. રમેશભાઈ ચૌધરી" else "e.g. Rameshbhai Chaudhary")
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_feedback_name_input")
                        )

                        // Auto-filled Member ID / Branch Field
                        OutlinedTextField(
                            value = memberIdBranch,
                            onValueChange = { memberIdBranch = it },
                            label = { Text(if (isGu) "સભ્ય ID / શાખા" else "Member ID / Branch") },
                            placeholder = {
                                Text(
                                    if (isGu) "દા.ત. B-1508-NK-001 • ગોવદાભાઈ શાખા"
                                    else "e.g. B-1508-NK-001 • Govdabhai Branch"
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_feedback_member_id_input")
                        )

                        Text(
                            text = if (isGu) "વિષય પસંદ કરો:" else "Select Topic:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = formTitleInk
                        )

                        // Strict Symmetrical 2x2 Equal Width & Equal Height Topic Grid (Royal Sage-Green #1E4635 Active Pill)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                CREATOR_ISSUE_OPTIONS[0] to CREATOR_ISSUE_OPTIONS[1],
                                CREATOR_ISSUE_OPTIONS[2] to CREATOR_ISSUE_OPTIONS[3]
                            ).forEach { (leftOpt, rightOpt) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(leftOpt, rightOpt).forEach { option ->
                                        val isSelected = selectedIssueId == option.id
                                        Surface(
                                            onClick = {
                                                selectedIssueId = option.id
                                                if (option.id != "EDIT_INFO") {
                                                    attachedPhotoUri = null
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) {
                                                RoyalSageGreen
                                            } else if (isDark) {
                                                Color(0xFF252D28)
                                            } else {
                                                Color.White
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 1.2.dp else 1.dp,
                                                color = if (isSelected) RoyalSageGreen else formBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("creator_issue_chip_${option.id}")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (isGu) option.labelGu else option.labelEn,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontSize = 12.5.sp,
                                                        lineHeight = 16.sp
                                                    ),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isSelected) Color.White else formTitleInk,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Message Box ("તમારો સંદેશ / વિગત *") with Embedded Voice-to-Text Mic & Optional Photo Attachment
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isGu) "તમારો સંદેશ / વિગત *" else "Your Message / Details *",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = formTitleInk
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) Color(0xFF171E1A) else Color.White,
                                border = BorderStroke(1.dp, formBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                    ) {
                                        if (feedbackMessage.isEmpty()) {
                                            Text(
                                                text = if (isGu) {
                                                    "અહીં તમારી સમસ્યા, સુધારો અથવા સૂચન લખો... અથવા નીચે 'બોલીને લખો' પર ક્લિક કરો."
                                                } else {
                                                    "Write your issue, correction, or suggestion here... or tap 'Speak to Type' below."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }
                                        BasicTextField(
                                            value = feedbackMessage,
                                            onValueChange = {
                                                feedbackMessage = it
                                                feedbackBanner = null
                                            },
                                            textStyle = TextStyle(
                                                fontSize = 15.sp,
                                                lineHeight = 22.sp,
                                                color = formTitleInk
                                            ),
                                            cursorBrush = SolidColor(RoyalSageGreen),
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("creator_feedback_message_input")
                                        )
                                    }

                                    // Attached Photo Preview Pill (when selected)
                                    AnimatedVisibility(visible = attachedPhotoUri != null && selectedIssueId == "EDIT_INFO") {
                                        attachedPhotoUri?.let { uri ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = softSageBg,
                                                border = BorderStroke(1.dp, accentSage.copy(alpha = 0.35f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    AsyncImage(
                                                        model = uri,
                                                        contentDescription = if (isGu) "જોડેલો ફોટો" else "Attached Photo",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                    )
                                                    Text(
                                                        text = if (isGu) "ફોટો જોડાયો ✓" else "Photo attached ✓",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentSage,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = { attachedPhotoUri = null }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Close,
                                                            contentDescription = if (isGu) "ફોટો દૂર કરો" else "Remove Photo",
                                                            tint = accentSage,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = formBorder)

                                    // Embedded Message Box Utility Bar: "🎙️ બોલીને લખો" + Optional "📷 ફોટો જોડો"
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = { launchVoiceDictation() },
                                            shape = RoundedCornerShape(50),
                                            color = softSageBg,
                                            border = BorderStroke(1.dp, accentSage.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .height(38.dp)
                                                .testTag("creator_voice_to_text_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Mic,
                                                    contentDescription = if (isGu) "બોલીને લખો" else "Speak to Type",
                                                    tint = accentSage,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (isGu) "🎙️ બોલીને લખો" else "🎙️ Speak",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accentSage
                                                )
                                            }
                                        }

                                        if (selectedIssueId == "EDIT_INFO") {
                                            Surface(
                                                onClick = {
                                                    photoPickerLauncher.launch(
                                                        PickVisualMediaRequest(
                                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(50),
                                                color = formCardBg,
                                                border = BorderStroke(1.dp, accentSage.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .height(38.dp)
                                                    .testTag("creator_attach_photo_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                                        contentDescription = if (isGu) "ફોટો જોડો" else "Attach Photo",
                                                        tint = accentSage,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = if (isGu) "📷 ફોટો જોડો" else "📷 Attach Photo",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentSage
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Equal-Width, Equal-Height Full-Row Action Buttons (Royal Sage-Green #1E4635 Unified)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val formatted = buildFormattedFeedback() ?: return@Button
                                    val issueOption = CREATOR_ISSUE_OPTIONS.firstOrNull { it.id == selectedIssueId }
                                        ?: CREATOR_ISSUE_OPTIONS.first()
                                    val photoForSend = if (selectedIssueId == "EDIT_INFO") attachedPhotoUri else null
                                    openWhatsAppToCreator(formatted, photoForSend)
                                    val nowStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                                    lastReceipt = SubmittedRequestReceipt(
                                        topicLabel = if (isGu) issueOption.labelGu else issueOption.labelEn,
                                        channelLabel = "WhatsApp",
                                        timeLabel = nowStr,
                                        hasPhoto = photoForSend != null
                                    )
                                    isFeedbackError = false
                                    feedbackBanner = if (isGu) {
                                        "આભાર! તમારો સંદેશ WhatsApp માં મોકલવા માટે તૈયાર છે."
                                    } else {
                                        "Thank you! Your message is ready to send via WhatsApp."
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("creator_submit_whatsapp_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalSageGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = if (isGu) "💬 WhatsApp પર મોકલો" else "💬 Send via WhatsApp",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val formatted = buildFormattedFeedback() ?: return@OutlinedButton
                                    val issueOption = CREATOR_ISSUE_OPTIONS.firstOrNull { it.id == selectedIssueId }
                                        ?: CREATOR_ISSUE_OPTIONS.first()
                                    val photoForSend = if (selectedIssueId == "EDIT_INFO") attachedPhotoUri else null
                                    openEmailToCreator(
                                        subject = if (isGu) {
                                            "બગલા પરિવાર એપ: ${issueOption.labelGu}"
                                        } else {
                                            "Bagla Parivar App: ${issueOption.labelEn}"
                                        },
                                        body = formatted,
                                        photoUri = photoForSend
                                    )
                                    val nowStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                                    lastReceipt = SubmittedRequestReceipt(
                                        topicLabel = if (isGu) issueOption.labelGu else issueOption.labelEn,
                                        channelLabel = if (isGu) "ઈમેલ" else "Email",
                                        timeLabel = nowStr,
                                        hasPhoto = photoForSend != null
                                    )
                                    isFeedbackError = false
                                    feedbackBanner = if (isGu) {
                                        "આભાર! તમારો સંદેશ ઈમેલ દ્વારા મોકલવા માટે ખુલી ગયો છે."
                                    } else {
                                        "Thank you! Your email draft has been opened."
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("creator_submit_email_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, accentSage),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = formCardBg,
                                    contentColor = accentSage
                                )
                            ) {
                                Text(
                                    text = if (isGu) "✉️ ઈમેલ દ્વારા મોકલો" else "✉️ Send via Email",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = accentSage,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Validation / Info Banner (Royal Sage-Green soft banner for info/success)
                        feedbackBanner?.let { banner ->
                            Surface(
                                color = if (isFeedbackError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    softSageBg
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isFeedbackError) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                                    else accentSage.copy(alpha = 0.32f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!isFeedbackError) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = accentSage,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = banner,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFeedbackError) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            accentSage
                                        }
                                    )
                                }
                            }
                        }

                        // Compact Request Status Tracker Card (shown after submission)
                        lastReceipt?.let { receipt ->
                            Surface(
                                color = softSageBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, accentSage.copy(alpha = 0.38f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("creator_request_status_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = accentSage,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isGu) {
                                                "વિનંતી સ્થિતિ: ${receipt.channelLabel} દ્વારા તૈયાર (${receipt.timeLabel})"
                                            } else {
                                                "Request Status: Ready via ${receipt.channelLabel} (${receipt.timeLabel})"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentSage
                                        )
                                        Text(
                                            text = buildString {
                                                append(receipt.topicLabel)
                                                if (receipt.hasPhoto) {
                                                    append(if (isGu) " • ફોટો સાથે" else " • With photo")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4A. Compact Cream-and-Gold Privacy Assurance Strip
            item {
                CreatorPrivacyAssuranceStrip(isGu = isGu)
            }

            // 4B. Collapsible "❓ વારંવાર પૂછાતા પ્રશ્નો (FAQ)" Section
            item {
                CreatorFaqAccordionCard(isGu = isGu)
            }

            // 4C. Bottom "📲 બગલા પરિવાર એપ શેર કરો" Button (Multi-layer Native Share + WhatsApp + Clipboard Fallback)
            item {
                CreatorShareAppButton(
                    isGu = isGu,
                    onShareApp = {
                        val shareTitle = if (isGu) "બગલા પરિવાર એપ શેર કરો" else "Share Bagla Parivar App"
                        val shareMessage = if (isGu) {
                            "🙏 જય શ્રી કૃષ્ણ!\n\n" +
                                "આપણા 'બગલા પરિવાર' ની સત્તાવાર ડિજિટલ એપ ડાઉનલોડ કરો — વંશવૃક્ષ, પરિવાર ડિરેક્ટરી, બિઝનેસ કાર્ડ અને ઇમરજન્સી SOS સેવાઓ એક જ જગ્યાએ.\n\n" +
                                "⬇️ લેટેસ્ટ એપ ડાઉનલોડ લિંક:\n" +
                                OFFICIAL_APK_RELEASE_URL
                        } else {
                            "🙏 Jay Shree Krishna!\n\n" +
                                "Download the official 'Bagla Parivar' digital app — Family Tree, Member Directory, Business Cards & Emergency SOS services all in one place.\n\n" +
                                "⬇️ Latest App Download Link:\n" +
                                OFFICIAL_APK_RELEASE_URL
                        }

                        // Helper fallback: Copy invite message + link to clipboard with clear Toast & open WhatsApp share URL
                        fun runClipboardAndWhatsAppFallback() {
                            runCatching {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText(shareTitle, shareMessage))
                            }
                            Toast.makeText(
                                context,
                                if (isGu) "✅ એપ લિંક કોપી થઈ ગઈ છે — હવે WhatsApp માં શેર કરો"
                                else "✅ App link copied — now share it on WhatsApp",
                                Toast.LENGTH_LONG
                            ).show()
                            val waUri = Uri.parse("https://wa.me/?text=${Uri.encode(shareMessage)}")
                            val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(waIntent) }
                        }

                        // Layer 1: Native Android Share Sheet (Intent.ACTION_SEND)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TITLE, shareTitle)
                            putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                            putExtra(Intent.EXTRA_TEXT, shareMessage)
                        }
                        val hasShareTargets = runCatching {
                            context.packageManager.queryIntentActivities(sendIntent, 0).isNotEmpty()
                        }.getOrDefault(false)

                        if (hasShareTargets) {
                            val chooser = Intent.createChooser(sendIntent, shareTitle).apply {
                                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            val launched = runCatching {
                                context.startActivity(chooser)
                                true
                            }.getOrDefault(false)
                            if (!launched) {
                                runClipboardAndWhatsAppFallback()
                            }
                        } else {
                            // Layer 2/3: WhatsApp Share + Clipboard copy with confirmation Toast
                            runClipboardAndWhatsAppFallback()
                        }
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (showEditCreatorDialog) {
        AppCreatorEditDialog(
            initialPhotoUri = creatorPhotoUri,
            initialPhotoRemoved = creatorPhotoRemoved,
            initialName = creatorDisplayName,
            initialVillage = creatorVillageRaw,
            initialRoleJob = creatorRoleRaw,
            initialWorkLocation = creatorWorkLocationRaw,
            initialVersionTagline = creatorVersionTagline,
            initialPurposeText = creatorPurposeText,
            initialSignature = creatorSignatureText,
            isGu = isGu,
            onDismiss = { showEditCreatorDialog = false },
            onSave = { updated ->
                showEditCreatorDialog = false
                localCreatorOverride = updated
                ecosystemStore.saveAppCreatorOverride(updated)
                onSaveCreatorProfile?.invoke(updated.toCommunityRecord())
                Toast.makeText(
                    context,
                    if (isGu) "માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!"
                    else "Information updated successfully!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}
