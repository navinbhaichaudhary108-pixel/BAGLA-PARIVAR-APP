package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyBusiness
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon

private data class SarthiPromptCategory(
    val titleGu: String,
    val titleEn: String,
    val icon: ImageVector,
    val accent: Color,
    val promptsGu: List<String>,
    val promptsEn: List<String>
)

private val SARTHI_CATEGORIES = listOf(
    SarthiPromptCategory(
        titleGu = "પરિવાર અને સંબંધ",
        titleEn = "Family & Relations",
        icon = Icons.Filled.Groups,
        accent = Color(0xFF7A1C1C),
        promptsGu = listOf(
            "પરિવારમાં ડૉક્ટર/વ્યવસાયી કોણ છે?",
            "શહેર મુજબ સભ્યો શોધો",
            "પરિવારનો ઈતિહાસ અને વારસો"
        ),
        promptsEn = listOf(
            "Who are doctors or professionals in our family?",
            "Find members by city",
            "Family history and heritage"
        )
    ),
    SarthiPromptCategory(
        titleGu = "ઇમરજન્સી બ્લડ બેંક",
        titleEn = "Emergency Blood Bank",
        icon = Icons.Filled.Bloodtype,
        accent = Color(0xFFC62828),
        promptsGu = listOf(
            "O+ બ્લડ ગ્રુપ દાતા શોધો",
            "તાત્કાલિક મદદ સંપર્ક"
        ),
        promptsEn = listOf(
            "Find O+ blood group donors",
            "Urgent emergency help contacts"
        )
    ),
    SarthiPromptCategory(
        titleGu = "સામાજિક પ્રસંગ અને સુવિચાર",
        titleEn = "Events & Daily Thought",
        icon = Icons.Filled.Celebration,
        accent = Color(0xFFB45309),
        promptsGu = listOf(
            "લગ્ન આમંત્રણ સંદેશ",
            "જન્મદિવસ / શ્રદ્ધાંજલિ સંદેશ",
            "આજનો સુવિચાર અને તિથિ"
        ),
        promptsEn = listOf(
            "Draft a wedding invitation message",
            "Birthday or Shradhanjali message",
            "Today's Suvichar and Panchang Tithi"
        )
    ),
    SarthiPromptCategory(
        titleGu = "કારકિર્દી, પ્રવાસ અને સંસ્કાર",
        titleEn = "Career, Travel & Sanskar",
        icon = Icons.Filled.School,
        accent = Color(0xFF1B5E20),
        promptsGu = listOf(
            "GPSC / ફોરેસ્ટ ગાર્ડ / CCE માર્ગદર્શન",
            "સરકારી દસ્તાવેજ ચેકલિસ્ટ",
            "ગામડે / પ્રવાસ રાઈડ શેર",
            "પરિવાર ક્વિઝ રમો"
        ),
        promptsEn = listOf(
            "GPSC / Forest Guard / CCE guidance",
            "Government document checklist",
            "Village / travel ride share",
            "Play family quiz"
        )
    )
)

/**
 * Royal Welcome & Live Daily Context Card displaying:
 * - "જય શ્રી કૃષ્ણ! હું સારથિ AI છું"
 * - Today's live Gujarati Panchang Tithi strip
 * - Any family member celebrating a Birthday or Anniversary today with a 1-tap "શુભેચ્છા મોકલો" button
 */
@Composable
fun SarthiRoyalWelcomeAndDailyCard(
    members: List<FamilyMember>,
    language: AppLanguage,
    onSendPrompt: (String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val (todayGu, todayEn) = remember { ContactAndExportHelpers.formatTodayGujaratiAndEnglish() }
    val todayCelebrations = remember(members) {
        FamilyInsightsHelper.upcomingCelebrations(members).filter { it.daysRemaining == 0 }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sarthi_royal_welcome_card"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, BrightGold.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(DeepMaroon, RoyalMaroon, Color(0xFF5D1313))
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = BrightGold,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Sarthi AI",
                                tint = DeepMaroon,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "જય શ્રી કૃષ્ણ! હું સારથિ AI છું" else "Jay Shree Krishna! I am Sarthi AI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (isGu) {
                                "ગુજરાતીમાં બોલો અથવા નીચેના વિષય પસંદ કરો"
                            } else {
                                "Speak in Gujarati or pick a category below"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFEFC7)
                        )
                    }
                }

                // Live Daily Gujarati Panchang Tithi Strip
                Surface(
                    color = Color.Black.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WbSunny,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isGu) todayGu else todayEn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFFF8E1)
                        )
                    }
                }

                // Live Today's Birthday / Anniversary Celebration Strip with 1-Tap "શુભેચ્છા મોકલો"
                if (todayCelebrations.isNotEmpty()) {
                    todayCelebrations.take(2).forEach { celebration ->
                        val name = celebration.member.displayName(language)
                        val occasionGu = if (celebration.isBirthday) "જન્મદિવસ" else "લગ્ન વર્ષગાંઠ"
                        val occasionEn = if (celebration.isBirthday) "Birthday" else "Anniversary"
                        Surface(
                            color = Color(0xFFFFF8E1),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cake,
                                    contentDescription = null,
                                    tint = RoyalMaroon,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isGu) "આજે $occasionGu છે!" else "Today's $occasionEn!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalMaroon,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2B1B17),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = {
                                        val prompt = if (isGu) {
                                            "$name ને $occasionGu ની હૃદયસ્પર્શી શુભેચ્છા સંદેશ ગુજરાતીમાં લખી આપો"
                                        } else {
                                            "Write a warm Gujarati $occasionEn wish for $name"
                                        }
                                        onSendPrompt(prompt)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalMaroon,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("sarthi_send_wish_today_btn")
                                ) {
                                    Text(
                                        text = if (isGu) "શુભેચ્છા મોકલો" else "Send Wish",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Spacious 2x2 Categorized Quick-Action Grid replacing the old 8-chip list.
 * Tapping any of the 4 royal category cards highlights its curated starter prompts cleanly.
 */
@Composable
fun SarthiCategorizedQuickActionGrid(
    language: AppLanguage,
    onSelectPrompt: (String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var selectedCategoryIdx by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sarthi_categorized_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 2x2 Grid of Category Cards
        for (rowIdx in 0..1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (colIdx in 0..1) {
                    val idx = rowIdx * 2 + colIdx
                    val cat = SARTHI_CATEGORIES[idx]
                    val isSelected = selectedCategoryIdx == idx
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp)
                            .clickable { selectedCategoryIdx = idx }
                            .testTag("sarthi_category_card_$idx"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                cat.accent.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) cat.accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.5.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = cat.accent.copy(alpha = 0.15f),
                                shape = CircleShape,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = null,
                                        tint = cat.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isGu) cat.titleGu else cat.titleEn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Selected Category's Starter Prompts Card
        val activeCategory = SARTHI_CATEGORIES[selectedCategoryIdx]
        val prompts = if (isGu) activeCategory.promptsGu else activeCategory.promptsEn
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, activeCategory.accent.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = activeCategory.icon,
                        contentDescription = null,
                        tint = activeCategory.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isGu) activeCategory.titleGu else activeCategory.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = activeCategory.accent
                    )
                }
                prompts.forEach { prompt ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPrompt(prompt) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = activeCategory.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rich Interactive Member / Donor Card inside Sarthi AI responses with:
 * - Avatar, Name, Village/City with Location Pin, Blood Group / Profession
 * - 1-tap Call, WhatsApp, AND "🌳 વંશવૃક્ષમાં જુઓ" (Family Tree Teleport) buttons!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SarthiMemberResultCard(
    member: FamilyMember,
    language: AppLanguage,
    onOpenMember: (FamilyMember) -> Unit,
    onOpenInTree: (FamilyMember) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val primaryPhone = member.phone.ifBlank { member.whatsappNumber }
    val whatsappPhone = member.whatsappNumber.ifBlank { member.phone }
    val locationText = member.primaryLocation()
    val roleLine = listOfNotNull(
        member.profession.ifBlank { member.businessName }.takeIf { it.isNotBlank() },
        member.bloodGroup.takeIf { it != "UNKNOWN" && it.isNotBlank() }?.let { "🩸 $it" }
    ).joinToString(" • ")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenMember(member) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (member.profilePhotoUri.isNotBlank()) {
                        AsyncImage(
                            model = member.profilePhotoUri,
                            contentDescription = member.displayName(language),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = member.displayName(language).take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.displayName(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (locationText.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MapPinIcon(tint = LocationPinAccentColor, size = 13.dp)
                            Text(
                                text = locationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (roleLine.isNotBlank()) {
                        Text(
                            text = roleLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalMaroon,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 1-Tap Action Row: Call, WhatsApp, and Tree Teleport
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (primaryPhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = { ContactAndExportHelpers.dialPhone(context, primaryPhone) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoyalMaroon)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "કૉલ" else "Call", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (whatsappPhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            ContactAndExportHelpers.openWhatsApp(
                                context,
                                whatsappPhone,
                                if (isGu) "જય શ્રી કૃષ્ણ! બગલા પરિવાર એપમાંથી સંપર્ક કરું છું." else "Jay Shree Krishna! Contacting from Bagla Parivar app."
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFF128C7E))
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp", style = MaterialTheme.typography.labelMedium, color = Color(0xFF128C7E))
                    }
                }
                Button(
                    onClick = { onOpenInTree(member) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalMaroon,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("sarthi_tree_teleport_${member.id}")
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(15.dp), tint = BrightGold)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isGu) "વંશવૃક્ષમાં જુઓ" else "View in Tree",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Parivar-First Business Card rendered inside Sarthi AI responses when matching family businesses exist.
 */
@Composable
fun SarthiBusinessResultCard(
    business: FamilyBusiness,
    language: AppLanguage
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val phone = business.phone.ifBlank { business.whatsappNumber }
    val wa = business.whatsappNumber.ifBlank { business.phone }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = RoyalMaroon,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = BrightGold, modifier = Modifier.size(20.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = business.businessName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = listOf(business.category, business.ownerName).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (business.city.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MapPinIcon(tint = LocationPinAccentColor, size = 13.dp)
                            Text(text = business.city, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (business.familyDiscount.isNotBlank()) {
                Text(
                    text = if (isGu) "🎁 પરિવાર ઓફર: ${business.familyDiscount}" else "🎁 Family Offer: ${business.familyDiscount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF1B5E20),
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (phone.isNotBlank()) {
                    OutlinedButton(
                        onClick = { ContactAndExportHelpers.dialPhone(context, phone) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "કૉલ" else "Call", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (wa.isNotBlank()) {
                    Button(
                        onClick = {
                            ContactAndExportHelpers.openWhatsApp(
                                context,
                                wa,
                                if (isGu) "જય શ્રી કૃષ્ણ! બગલા પરિવાર એપમાંથી '${business.businessName}' બાબતે સંપર્ક."
                                else "Jay Shree Krishna! Contacting '${business.businessName}' via Bagla Parivar app."
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E), contentColor = Color.White),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * Copy & WhatsApp Share Bar shown directly below drafted invitations, wishes, condolences,
 * daily Tithi Suvichar, biodata, and business visiting cards.
 */
@Composable
fun SarthiDraftShareBar(
    cleanText: String,
    language: AppLanguage
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    var copied by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Sarthi AI", cleanText))
                copied = true
            },
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .testTag("sarthi_draft_copy_button"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (copied) {
                    if (isGu) "કોપી થઈ ગયું" else "Copied"
                } else {
                    if (isGu) "કોપી કરો" else "Copy"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Button(
            onClick = {
                val waIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, cleanText)
                    setPackage("com.whatsapp")
                }
                val sentDirect = runCatching {
                    context.startActivity(waIntent)
                    true
                }.getOrDefault(false)
                if (!sentDirect) {
                    ContactAndExportHelpers.shareText(
                        context = context,
                        title = if (isGu) "સારથિ AI સંદેશ" else "Sarthi AI Message",
                        text = cleanText
                    )
                }
            },
            modifier = Modifier
                .weight(1.25f)
                .height(42.dp)
                .testTag("sarthi_draft_whatsapp_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF128C7E),
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(Icons.Filled.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isGu) "WhatsApp પર મોકલો" else "Share on WhatsApp",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
