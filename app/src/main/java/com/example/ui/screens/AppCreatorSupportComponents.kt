package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon

internal data class CreatorFaqItem(
    val id: String,
    val questionGu: String,
    val answerGu: String,
    val questionEn: String,
    val answerEn: String
)

internal val CREATOR_FAQ_ITEMS = listOf(
    CreatorFaqItem(
        id = "add_member",
        questionGu = "નવો સભ્ય કેવી રીતે ઉમેરવો?",
        answerGu = "હોમ સ્ક્રીન પર 'નવો સભ્ય' બટન પર ક્લિક કરો અથવા વંશવૃક્ષ સ્ક્રીન પર '+ સભ્ય ઉમેરો' પસંદ કરીને નામ, પિતાનું નામ, શાખા, ગામ અને મોબાઈલ નંબર ભરીને સેવ કરો.",
        questionEn = "How do I add a new family member?",
        answerEn = "Tap 'New Member' on the Home screen or '+ Add Member' inside Family Tree, fill in name, father's name, branch, village, and phone, then save."
    ),
    CreatorFaqItem(
        id = "edit_info",
        questionGu = "માહિતી કે ફોટો કેવી રીતે સુધારવો?",
        answerGu = "તમે 'પ્રોફાઈલ' સ્ક્રીનમાં 'પ્રોફાઈલ સુધારો' દ્વારા તમારી વિગતો અપડેટ કરી શકો છો, અથવા ઉપરના ફોર્મમાં 'માહિતી સુધારવી છે' પસંદ કરી ફોટો જોડીને સીધા WhatsApp/ઈમેલ દ્વારા મોકલી શકો છો.",
        questionEn = "How can I correct member info or update a photo?",
        answerEn = "Use 'Edit Profile' in the Profile tab, or select 'Update Information' in the form above, attach a photo if needed, and send directly via WhatsApp or Email."
    ),
    CreatorFaqItem(
        id = "digital_id",
        questionGu = "ડિજિટલ પરિવાર આઈડી કાર્ડ કેવી રીતે મેળવવું?",
        answerGu = "હોમ સ્ક્રીન પર 'ડિજિટલ ID' અથવા પ્રોફાઈલમાં 'મારું ડિજિટલ પરિવાર કાર્ડ' પર ક્લિક કરો. ત્યાંથી તમે Front અને Back બંને બાજુ જોઈ, સેવ અને શેર કરી શકો છો.",
        questionEn = "How do I get my Digital Parivar ID Card?",
        answerEn = "Tap 'Digital ID' on the Home screen or 'My Digital Parivar Card' in Profile. You can flip between Front & Back and download or share it anytime."
    ),
    CreatorFaqItem(
        id = "sarthi_ai",
        questionGu = "સારથિ AI નો ઉપયોગ કેવી રીતે કરવો?",
        answerGu = "નીચેના મેનૂમાં લીલા રંગના 'Sarthi AI' ટેબ પર જાઓ અને ગુજરાતીમાં બોલીને અથવા લખીને કોઈપણ સભ્ય, બ્લડ ડોનર, બિઝનેસ કે પ્રસંગ વિશે તરત માહિતી મેળવો.",
        questionEn = "How do I use Sarthi AI?",
        answerEn = "Open the green 'Sarthi AI' tab in the bottom bar and speak or type in Gujarati or English to find family members, blood donors, businesses, or events."
    ),
    CreatorFaqItem(
        id = "app_update",
        questionGu = "એપનું નવું અપડેટ કેવી રીતે ડાઉનલોડ કરવું?",
        answerGu = "હોમ સ્ક્રીન પર 'સેટિંગ્સ & APK' અથવા 'પ્રોફાઈલ' ટેબમાં જઈને 'નવું અપડેટ તપાસો' પર ક્લિક કરો. નવું વર્ઝન ઉપલબ્ધ હશે તો સીધું ડાઉનલોડ કરી શકાશે.",
        questionEn = "How do I download the latest app update?",
        answerEn = "Open 'Settings & APK' from Home or the Profile tab and tap 'Check for Updates' to download and install the latest official APK."
    )
)

/**
 * Compact Cream-and-Gold Privacy Assurance Strip for the App Creator Trust Hub.
 */
@Composable
internal fun CreatorPrivacyAssuranceStrip(
    isGu: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val stripBg = if (isDark) Color(0xFF281C18) else Color(0xFFFFFBF2)
    val stripTextColor = if (isDark) Color(0xFFF8E7C1) else Color(0xFF4A0E17)
    val goldAccent = Color(0xFFC59B27)
    val royalMaroon = Color(0xFF4A0E17)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("creator_privacy_seal_strip"),
        shape = RoundedCornerShape(16.dp),
        color = stripBg,
        border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.78f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = goldAccent.copy(alpha = 0.22f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = if (isGu) "સુરક્ષિત ડેટા" else "Secure Family Data",
                        tint = if (isDark) BrightGold else royalMaroon,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = if (isGu) {
                    "🔒 ૧૦૦% સુરક્ષિત: પરિવારનો ડેટા ફક્ત બગલા પરિવારના સભ્યો પૂરતો જ મર્યાદિત છે."
                } else {
                    "🔒 100% Secure: Family data is strictly private and limited to Bagla Parivar members only."
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = stripTextColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Collapsible "❓ વારંવાર પૂછાતા પ્રશ્નો (FAQ)" Accordion Card.
 */
@Composable
internal fun CreatorFaqAccordionCard(
    isGu: Boolean,
    modifier: Modifier = Modifier
) {
    var sectionExpanded by remember { mutableStateOf(false) }
    var expandedQuestionId by remember { mutableStateOf<String?>(null) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val goldAccent = Color(0xFFC59B27)
    val royalMaroon = Color(0xFF4A0E17)
    val warmCreamBg = if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFFFFBF2)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("creator_faq_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = warmCreamBg),
        border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.62f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { sectionExpanded = !sectionExpanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("creator_faq_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = royalMaroon.copy(alpha = if (isDark) 0.42f else 0.10f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.HelpOutline,
                            contentDescription = null,
                            tint = if (isDark) BrightGold else royalMaroon,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "❓ વારંવાર પૂછાતા પ્રશ્નો (FAQ)" else "❓ Frequently Asked Questions (FAQ)",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) BrightGold else royalMaroon
                    )
                    Text(
                        text = if (isGu) {
                            if (sectionExpanded) "પ્રશ્ન પર ક્લિક કરીને જવાબ જુઓ" else "એપના ઉપયોગ માટે ઝડપી માર્ગદર્શન જોવા ક્લિક કરો"
                        } else {
                            if (sectionExpanded) "Tap any question to view its answer" else "Tap to expand quick family help guides"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (sectionExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (sectionExpanded) "Collapse FAQ" else "Expand FAQ",
                    tint = if (isDark) BrightGold else royalMaroon
                )
            }

            AnimatedVisibility(
                visible = sectionExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = goldAccent.copy(alpha = 0.30f))
                    CREATOR_FAQ_ITEMS.forEach { item ->
                        val itemOpen = expandedQuestionId == item.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (itemOpen) 0.72f else 0.42f)
                            } else {
                                Color.White
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (itemOpen) goldAccent.copy(alpha = 0.85f)
                                else goldAccent.copy(alpha = 0.40f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedQuestionId = if (itemOpen) null else item.id
                                }
                                .testTag("creator_faq_item_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isGu) item.questionGu else item.questionEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) MaterialTheme.colorScheme.onSurface else royalMaroon,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (itemOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = if (isDark) BrightGold else royalMaroon,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                AnimatedVisibility(visible = itemOpen) {
                                    Text(
                                        text = if (isGu) item.answerGu else item.answerEn,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
 * Bottom "📲 બગલા પરિવાર એપ શેર કરો" Royal Maroon-and-Gold Share CTA button.
 */
@Composable
internal fun CreatorShareAppButton(
    isGu: Boolean,
    onShareApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onShareApp,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("creator_share_app_button"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, Color(0xFFC59B27)),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF4A0E17),
            contentColor = Color.White
        )
    ) {
        Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = null,
            tint = BrightGold,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isGu) "📲 બગલા પરિવાર એપ શેર કરો" else "📲 Share Bagla Parivar App",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
