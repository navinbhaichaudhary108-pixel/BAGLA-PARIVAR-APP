package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.ContactAndExportHelpers
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.MapPinIcon
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon

private const val CREATOR_NAME = "Navin K. Chaudhary"
private const val CREATOR_EMAIL = "navinbhaichaudhary108@gmail.com"
private const val DEFAULT_WHATSAPP_GREETING_GU =
    "જય શ્રી કૃષ્ણ, બગલા પરિવાર એપ બાબતે મદદ/માહિતી માટે સંપર્ક કરું છું."
private const val DEFAULT_WHATSAPP_GREETING_EN =
    "Jay Shree Krishna, contacting regarding Bagla Parivar app help/information."

private data class CreatorIssueOption(
    val id: String,
    val labelGu: String,
    val labelEn: String
)

private val CREATOR_ISSUE_OPTIONS = listOf(
    CreatorIssueOption("EDIT_INFO", "માહિતી સુધારવી છે", "Update Information"),
    CreatorIssueOption("TECH_ISSUE", "એપમાં ટેકનિકલ સમસ્યા", "Technical Issue"),
    CreatorIssueOption("SUGGESTION", "નવું સૂચન", "New Suggestion"),
    CreatorIssueOption("OTHER_HELP", "અન્ય મદદ", "Other Help")
)

/**
 * Dedicated, elder-friendly "એપ નિર્માતા" (App Creator) screen visible to all family members.
 * Contains ONLY creator profile, family-unity purpose message, direct Help/Contact actions,
 * and a simple feedback/issue form — strictly NO admin controls, NO PIN login, NO app settings.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppCreatorScreen(
    language: AppLanguage,
    currentUserName: String,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    BackHandler(onBack = onBack)

    // Automatically resolve creator's photo, village, and live phone/WhatsApp from family directory if present
    val creatorMember = remember(members) {
        members.firstOrNull { m ->
            m.email.equals(CREATOR_EMAIL, ignoreCase = true) ||
                (m.fullName.contains("navin", ignoreCase = true) &&
                    m.fullName.contains("chaudhary", ignoreCase = true)) ||
                m.gujaratiName.contains("નવીન")
        }
    }

    val primaryFamilyProfile = remember(familyProfiles) { familyProfiles.firstOrNull() }

    val creatorPhone = remember(creatorMember, primaryFamilyProfile) {
        val fromMember = creatorMember?.phone?.trim().orEmpty()
            .ifBlank { creatorMember?.whatsappNumber?.trim().orEmpty() }
        if (fromMember.isNotBlank()) {
            fromMember
        } else {
            val contactDigits = primaryFamilyProfile?.contactInfo.orEmpty()
                .filter { it.isDigit() }
            if (contactDigits.length >= 10) contactDigits.takeLast(10) else ""
        }
    }

    val creatorWhatsApp = remember(creatorMember, creatorPhone) {
        creatorMember?.whatsappNumber?.trim().orEmpty().ifBlank { creatorPhone }
    }

    val creatorVillageLine = remember(creatorMember, primaryFamilyProfile, isGu) {
        val village = creatorMember?.village?.trim().orEmpty()
            .ifBlank { primaryFamilyProfile?.mainVillage?.trim().orEmpty() }
            .ifBlank { if (isGu) "રાણેસરી" else "Ranesari" }
        val city = creatorMember?.city?.trim().orEmpty()
            .ifBlank { primaryFamilyProfile?.currentLocation?.trim().orEmpty() }
        when {
            city.isNotBlank() && !city.equals(village, ignoreCase = true) ->
                if (isGu) "મૂળ ગામ: $village • હાલ: $city" else "Native: $village • Current: $city"
            else ->
                if (isGu) "મૂળ ગામ: $village • બગલા પરિવાર" else "Village: $village • Bagla Parivar"
        }
    }

    val creatorBranch = remember(creatorMember) {
        creatorMember?.branchName?.trim().orEmpty()
    }

    val creatorPhotoUri = remember(creatorMember) {
        creatorMember?.profilePhotoUri?.trim().orEmpty()
    }

    var senderName by remember(currentUserName) { mutableStateOf(currentUserName) }
    var selectedIssueId by remember { mutableStateOf(CREATOR_ISSUE_OPTIONS.first().id) }
    var feedbackMessage by remember { mutableStateOf("") }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var isFeedbackError by remember { mutableStateOf(false) }

    val whatsAppGreen = Color(0xFF128C7E)

    fun openWhatsAppToCreator(message: String) {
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

    fun openEmailToCreator(subject: String, body: String) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Royal Creator Profile Header Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_creator_profile_card"),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, BrightGold.copy(alpha = 0.7f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(DeepMaroon, RoyalMaroon, Color(0xFF5A1111))
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Circular Creator Avatar with Royal Gold Ring & Emblem
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFFDF7EC),
                                    modifier = Modifier
                                        .size(102.dp)
                                        .border(3.dp, BrightGold, CircleShape)
                                ) {
                                    if (creatorPhotoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = creatorPhotoUri,
                                            contentDescription = CREATOR_NAME,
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
                                                contentDescription = CREATOR_NAME,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(4.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = BrightGold,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .border(2.dp, DeepMaroon, CircleShape)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = null,
                                            tint = DeepMaroon,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            // Creator Name
                            Text(
                                text = CREATOR_NAME,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            // Subtitle Pill
                            Surface(
                                color = BrightGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = BrightGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isGu) "એપ નિર્માતા • બગલા પરિવાર" else "App Creator • Bagla Parivar",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = BrightGold
                                    )
                                }
                            }

                            // Village / Personal Details
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                MapPinIcon(
                                    tint = BrightGold,
                                    size = 16.dp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = creatorVillageLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFFFF4DC),
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (creatorBranch.isNotBlank()) {
                                Text(
                                    text = if (isGu) "શાખા: $creatorBranch" else "Branch: $creatorBranch",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFEBD9B8)
                                )
                            }

                            Text(
                                text = if (isGu) {
                                    "બગલા પરિવાર એપ v${BuildConfig.VERSION_NAME} • વસુધૈવ કુટુંબકમ્"
                                } else {
                                    "Bagla Parivar App v${BuildConfig.VERSION_NAME} • Vasudhaiva Kutumbakam"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }

            // 2. Purpose Message Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = RoyalMaroon.copy(alpha = 0.12f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = RoyalMaroon,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isGu) "એપ બનાવવાનો શુભ હેતુ" else "Purpose of This App",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (isGu) {
                                "જય શ્રી કૃષ્ણ!\n\n" +
                                    "બગલા પરિવારના દરેક સભ્યને ડિજિટલ રીતે એક તાંતણે જોડવા, આપણા પરિવારનો ગૌરવશાળી વારસો અને વંશવૃક્ષ આવનારી પેઢી માટે સુરક્ષિત રાખવા, તેમજ સુખ-દુઃખના પ્રસંગોએ પરિવારના સૌ સભ્યો એકબીજાને મદદરૂપ થઈ શકે તેવા શુભ આશયથી આ એપ તૈયાર કરવામાં આવી છે.\n\n" +
                                    "આપ સૌ વડીલોના આશીર્વાદ અને પરિવારના સહકારથી આપણો પરિવાર હંમેશા એક અને સમૃદ્ધ રહે તેવી પ્રાર્થના."
                            } else {
                                "Jay Shree Krishna!\n\n" +
                                    "This app was created with love and devotion to unite all members of the Bagla Parivar digitally, preserve our proud family heritage and lineage for future generations, and help every family member stay connected and support one another in times of joy and need.\n\n" +
                                    "With the blessings of our elders and cooperation of every member, may our family always remain united and prosperous."
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // 3. Help & Contact Section ("એપમાં કોઈ સમસ્યા કે સૂચન માટે સંપર્ક કરો")
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = RoyalMaroon.copy(alpha = 0.12f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SupportAgent,
                                        contentDescription = null,
                                        tint = RoyalMaroon,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (isGu) {
                                        "એપમાં કોઈ સમસ્યા કે સૂચન માટે સંપર્ક કરો"
                                    } else {
                                        "Contact for App Help or Suggestions"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isGu) {
                                        "કોઈ પણ માહિતી સુધારવા કે મદદ માટે નીચેના બટન પર ક્લિક કરો"
                                    } else {
                                        "Tap any option below for quick help or member updates"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 1-Tap WhatsApp Button
                        Button(
                            onClick = {
                                openWhatsAppToCreator(
                                    if (isGu) DEFAULT_WHATSAPP_GREETING_GU else DEFAULT_WHATSAPP_GREETING_EN
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("creator_whatsapp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = whatsAppGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isGu) "WhatsApp પર સંપર્ક કરો" else "Contact on WhatsApp",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        // 1-Tap Call Button
                        Button(
                            onClick = {
                                if (creatorPhone.isNotBlank()) {
                                    ContactAndExportHelpers.dialPhone(context, creatorPhone)
                                } else {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL))
                                    }
                                    feedbackBanner = if (isGu) {
                                        "સભ્ય યાદીમાં નિર્માતાનો ફોન નંબર ઉમેરાયા પછી સીધો કૉલ ડાયલ થશે. હાલ તમે WhatsApp અથવા ઈમેલ દ્વારા સંપર્ક કરી શકો છો."
                                    } else {
                                        "Direct dial will pre-fill once creator's phone is added in the directory. You can also use WhatsApp or Email below."
                                    }
                                    isFeedbackError = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("creator_call_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalMaroon,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (creatorPhone.isNotBlank()) {
                                    if (isGu) "સીધો કૉલ કરો ($creatorPhone)" else "Call Directly ($creatorPhone)"
                                } else {
                                    if (isGu) "સીધો કૉલ કરો (Call)" else "Call Directly"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        // Email Button
                        OutlinedButton(
                            onClick = {
                                openEmailToCreator(
                                    subject = if (isGu) "બગલા પરિવાર એપ — મદદ / સૂચન" else "Bagla Parivar App — Help / Feedback",
                                    body = if (isGu) DEFAULT_WHATSAPP_GREETING_GU else DEFAULT_WHATSAPP_GREETING_EN
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("creator_email_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Email,
                                contentDescription = null,
                                tint = LocationPinAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = CREATOR_EMAIL,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // 4. Quick Feedback / Issue Form ("સમસ્યા અથવા સૂચન લખો")
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isGu) "સમસ્યા અથવા સૂચન લખો" else "Write Feedback or Report an Issue",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isGu) {
                                "તમારું નામ અને વિગત લખીને સીધું WhatsApp અથવા ઈમેલ પર મોકલી શકો છો."
                            } else {
                                "Enter your name, select the topic, write your message, and send directly."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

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

                        Text(
                            text = if (isGu) "વિષય પસંદ કરો:" else "Select Topic:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CREATOR_ISSUE_OPTIONS.forEach { option ->
                                val isSelected = selectedIssueId == option.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedIssueId = option.id },
                                    label = {
                                        Text(
                                            text = if (isGu) option.labelGu else option.labelEn,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalMaroon,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("creator_issue_chip_${option.id}")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = feedbackMessage,
                            onValueChange = {
                                feedbackMessage = it
                                feedbackBanner = null
                            },
                            label = { Text(if (isGu) "તમારો સંદેશ / વિગત *" else "Your Message *") },
                            placeholder = {
                                Text(
                                    if (isGu) {
                                        "અહીં તમારી સમસ્યા, સુધારો અથવા સૂચન ટૂંકમાં લખો..."
                                    } else {
                                        "Write your issue, correction, or suggestion here..."
                                    }
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_feedback_message_input")
                        )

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
                            return if (isGu) {
                                buildString {
                                    appendLine("જય શ્રી કૃષ્ણ! 🙏")
                                    appendLine("બગલા પરિવાર એપ — સંદેશ / સૂચન")
                                    appendLine("━━━━━━━━━━━━━━━━━━")
                                    appendLine("• નામ: $cleanName")
                                    appendLine("• વિષય: ${issueOption.labelGu}")
                                    appendLine("• વિગત: $cleanMsg")
                                }
                            } else {
                                buildString {
                                    appendLine("Jay Shree Krishna! 🙏")
                                    appendLine("Bagla Parivar App — Feedback / Support")
                                    appendLine("━━━━━━━━━━━━━━━━━━")
                                    appendLine("• Name: $cleanName")
                                    appendLine("• Topic: ${issueOption.labelEn}")
                                    appendLine("• Message: $cleanMsg")
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val formatted = buildFormattedFeedback() ?: return@Button
                                openWhatsAppToCreator(formatted)
                                isFeedbackError = false
                                feedbackBanner = if (isGu) {
                                    "આભાર! તમારો સંદેશ WhatsApp માં મોકલવા માટે તૈયાર છે."
                                } else {
                                    "Thank you! Your message is ready to send via WhatsApp."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("creator_submit_whatsapp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalMaroon,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isGu) "WhatsApp પર મોકલો" else "Send via WhatsApp",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val formatted = buildFormattedFeedback() ?: return@OutlinedButton
                                val issueOption = CREATOR_ISSUE_OPTIONS.firstOrNull { it.id == selectedIssueId }
                                    ?: CREATOR_ISSUE_OPTIONS.first()
                                openEmailToCreator(
                                    subject = if (isGu) {
                                        "બગલા પરિવાર એપ: ${issueOption.labelGu}"
                                    } else {
                                        "Bagla Parivar App: ${issueOption.labelEn}"
                                    },
                                    body = formatted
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
                                .height(48.dp)
                                .testTag("creator_submit_email_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Email,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isGu) "ઈમેલ દ્વારા મોકલો" else "Send via Email")
                        }

                        feedbackBanner?.let { banner ->
                            Surface(
                                color = if (isFeedbackError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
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
                                            tint = whatsAppGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = banner,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFeedbackError) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
