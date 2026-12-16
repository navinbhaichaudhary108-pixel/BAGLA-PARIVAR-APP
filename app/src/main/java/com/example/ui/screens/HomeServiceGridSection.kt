package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeActionGreen
import com.example.ui.theme.HomeActionRed
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCardWhite
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.HomePrideAmberBg
import com.example.ui.theme.HomePrideAmberBorder
import com.example.ui.theme.HomePrideAmberText
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.ui.theme.homeHeritageFontFamily
import com.example.ui.theme.notionHeadingFontFamily

/**
 * 3. Primary Action Buttons Row: Navin AI (#15803D) & ઈમરજન્સી SOS (#DC2626)
 */
@Composable
internal fun HomePrimaryActionsRow(
    isGu: Boolean,
    homeFont: FontFamily,
    onNavigateToAi: () -> Unit,
    onOpenSosCenter: () -> Unit
) {
    val actionCardHeight = 82.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier
                .weight(1f)
                .height(actionCardHeight)
                .clickable(onClick = onNavigateToAi)
                .testTag("home_sarthi_ai_hero"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = HomeActionGreen),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.20f),
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Navin AI",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Navin AI",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                            color = Color.White
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGu) "AI માર્ગદર્શક" else "AI Assistant",
                        style = TextStyle(
                            fontFamily = homeFont,
                            fontSize = 12.sp,
                            lineHeight = 16.2.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.2.sp,
                            color = Color.White.copy(alpha = 0.90f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Card(
            modifier = Modifier
                .weight(1f)
                .height(actionCardHeight)
                .clickable(onClick = onOpenSosCenter)
                .testTag("home_emergency_sos_hero"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = HomeActionRed),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.20f),
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Emergency,
                            contentDescription = "Emergency SOS",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isGu) "ઈમરજન્સી SOS" else "Emergency SOS",
                        style = TextStyle(
                            fontFamily = homeFont,
                            fontSize = 14.5.sp,
                            lineHeight = 19.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.1.sp,
                            color = Color.White
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGu) "તાત્કાલિક મદદ" else "Urgent Help",
                        style = TextStyle(
                            fontFamily = homeFont,
                            fontSize = 12.sp,
                            lineHeight = 16.2.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.2.sp,
                            color = Color.White.copy(alpha = 0.90f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 4. 2x2 Pure White Grid Cards with Subtle #E5E7EB Border & Soft Shadow
 */
@Composable
internal fun HomeStatsAndQuickActionsGrid(
    isGu: Boolean,
    darkTheme: Boolean,
    membersCount: Int,
    eventsCount: Int,
    onAddNewMember: () -> Unit,
    onNavigateToDirectory: () -> Unit,
    onOpenRelationshipFinder: () -> Unit,
    onNavigateToEvents: () -> Unit
) {
    val gridCardHeight = 84.dp
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Row 1: નવો સભ્ય & કુલ સભ્યો
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionStatTile(
                modifier = Modifier
                    .weight(1f)
                    .height(gridCardHeight)
                    .testTag("home_add_member_stat_card"),
                icon = Icons.Filled.PersonAdd,
                title = if (isGu) "નવો સભ્ય" else "New Member",
                subtitle = if (isGu) "સભ્ય ઉમેરો" else "Add Member",
                isGu = isGu,
                darkTheme = darkTheme,
                onClick = onAddNewMember
            )
            StatTile(
                modifier = Modifier
                    .weight(1f)
                    .height(gridCardHeight)
                    .testTag("home_total_members_stat_card"),
                icon = Icons.Filled.Groups,
                value = "$membersCount",
                label = if (isGu) "કુલ સભ્યો" else "Total Members",
                isGu = isGu,
                darkTheme = darkTheme,
                onClick = onNavigateToDirectory
            )
        }

        // Row 2: સંબંધ શોધક & પ્રસંગો
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionStatTile(
                modifier = Modifier
                    .weight(1f)
                    .height(gridCardHeight)
                    .testTag("home_relationship_finder_stat_card"),
                icon = Icons.AutoMirrored.Filled.CompareArrows,
                title = if (isGu) "સંબંધ શોધક" else "Relation Finder",
                subtitle = if (isGu) "પરિવાર સંબંધ જાણો" else "Find Relation",
                isGu = isGu,
                darkTheme = darkTheme,
                onClick = onOpenRelationshipFinder
            )
            StatTile(
                modifier = Modifier
                    .weight(1f)
                    .height(gridCardHeight),
                icon = Icons.Filled.Event,
                value = "$eventsCount",
                label = if (isGu) "પ્રસંગો" else "Events",
                isGu = isGu,
                darkTheme = darkTheme,
                onClick = onNavigateToEvents
            )
        }
    }
}

/**
 * 5. પરિવારના રત્નો (BAGLA FAMILY PRIDE) — Royal Warm Gold/Amber Highlight Banner
 */
@Composable
internal fun HomeFamilyPrideBanner(
    isGu: Boolean,
    darkTheme: Boolean,
    homeFont: FontFamily,
    prideRecordsCount: Int,
    onClick: () -> Unit
) {
    val prideBg = if (darkTheme) Color(0xFF3A2807) else HomePrideAmberBg
    val prideBorder = if (darkTheme) HomePrideAmberBorder.copy(alpha = 0.65f) else HomePrideAmberBorder
    val prideTitleInk = if (darkTheme) Color(0xFFFDE68A) else HomePrideAmberText
    val prideSubInk = if (darkTheme) Color(0xFFFCD34D).copy(alpha = 0.90f) else HomePrideAmberText.copy(alpha = 0.85f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_family_pride_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = prideBg),
        border = BorderStroke(1.dp, prideBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = RoyalMaroon,
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrightGold)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isGu) "પરિવારના રત્નો (BAGLA FAMILY PRIDE)" else "Bagla Family Pride",
                    style = TextStyle(
                        fontFamily = notionHeadingFontFamily(isGu),
                        fontSize = 15.sp,
                        lineHeight = 20.25.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.15.sp,
                        color = prideTitleInk
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (prideRecordsCount > 0) {
                        "$prideRecordsCount ${if (isGu) "ગૌરવશાળી સભ્યો — IAS, IPS, ડોક્ટર, ઉદ્યોગપતિ..." else "honored achievers"}"
                    } else {
                        if (isGu) "અધિકારીઓ, ડોક્ટર્સ, ખેડૂતો, સૈનિકો અને તેજસ્વી વિદ્યાર્થીઓ ઉમેરો"
                        else "Showcase officers, doctors, farmers, defence heroes & toppers"
                    },
                    style = TextStyle(
                        fontFamily = homeFont,
                        fontSize = 12.sp,
                        lineHeight = 17.4.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.15.sp,
                        color = prideSubInk
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 6. Uniform 12-Item BAGLA PARIVAR Digital Services Grid (4 Rows x 3 Columns)
 * Matches the crisp white surface (#FFFFFF / #1F2421), 1dp #E2E8E4 border, 14dp corners,
 * and circular #E8F0EC icon badge with #1E4635 icon of the upper "સંબંધ શોધક" card.
 */
@Composable
internal fun HomeDigitalServicesGrid(
    isGu: Boolean,
    darkTheme: Boolean,
    onOpenDigitalIdCard: () -> Unit,
    onOpenAppCreator: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenFamilyProfiles: () -> Unit,
    onOpenBloodDonate: () -> Unit,
    onOpenHeritage: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onOpenAiAgent: () -> Unit,
    onOpenMusicStudio: () -> Unit = {},
    onOpenDadaMemorial: () -> Unit = {},
    onOpenGokulGopal: () -> Unit = {},
    onOpenSmartNotebook: () -> Unit = {},
    noticesUnreadCount: Int = 0
) {
    Text(
        text = if (isGu) "બગલા પરિવાર ડિજિટલ સેવાઓ" else "Digital Family Services",
        style = TextStyle(
            fontFamily = notionHeadingFontFamily(isGu),
            fontSize = 16.5.sp,
            lineHeight = 22.3.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.15.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
    )
    Spacer(modifier = Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Row 1: 1. ડિજિટલ ID, 2. એપ નિર્માતા, 3. સૂચના
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_digital_id"),
                icon = Icons.Filled.Badge,
                label = if (isGu) "ડિજિટલ ID" else "Digital ID",
                darkTheme = darkTheme,
                onClick = onOpenDigitalIdCard
            )
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_app_creator"),
                icon = Icons.Filled.WorkspacePremium,
                label = if (isGu) "એપ નિર્માતા" else "App Creator",
                darkTheme = darkTheme,
                onClick = onOpenAppCreator
            )
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_bulletin"),
                icon = Icons.Filled.Notifications,
                label = if (isGu) "સૂચના" else "Notices",
                darkTheme = darkTheme,
                badgeCount = noticesUnreadCount,
                onClick = onOpenNotices
            )
        }
        // Row 2: 4. પરિવાર પ્રોફાઇલ, 5. બ્લડ ડોનેટ, 6. પરિવાર વારસો
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_family_profiles"),
                icon = Icons.Filled.Groups,
                label = if (isGu) "પરિવાર પ્રોફાઇલ" else "Family Profile",
                darkTheme = darkTheme,
                onClick = onOpenFamilyProfiles
            )
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_blood"),
                icon = Icons.Filled.Bloodtype,
                label = if (isGu) "બ્લડ ડોનેટ" else "Blood Donate",
                darkTheme = darkTheme,
                onClick = onOpenBloodDonate
            )
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_heritage"),
                icon = Icons.AutoMirrored.Filled.MenuBook,
                label = if (isGu) "પરિવાર વારસો" else "Family Heritage",
                darkTheme = darkTheme,
                onClick = onOpenHeritage
            )
        }
        // Row 3: 7. આંકડા & PDF, 8. સેટિંગ્સ & APK, 9. AI Agent (સ્માર્ટ પરિવાર સહાયક)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_analytics"),
                icon = Icons.Filled.BarChart,
                label = if (isGu) "આંકડા & PDF" else "Stats & PDF",
                darkTheme = darkTheme,
                onClick = onOpenAnalytics
            )
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_profile_settings"),
                icon = Icons.Filled.Settings,
                label = if (isGu) "સેટિંગ્સ & APK" else "Settings & APK",
                darkTheme = darkTheme,
                onClick = onNavigateToProfile
            )
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_ai_agent"),
                icon = Icons.Filled.SmartToy,
                label = "AI Agent",
                darkTheme = darkTheme,
                onClick = onOpenAiAgent
            )
        }
        // Row 4: 10. શુભ પ્રસંગ મ્યુઝિક, 11. દાદાની સ્મૃતિ, 12. ગોકુળ ગોપાલ
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_music_studio"),
                icon = Icons.Filled.MusicNote,
                label = if (isGu) "શુભ પ્રસંગ મ્યુઝિક" else "Festive Music",
                darkTheme = darkTheme,
                onClick = onOpenMusicStudio
            )
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_dada_memorial"),
                iconPainter = painterResource(id = R.drawable.ic_dada_memorial_avatar),
                iconSize = 25.dp,
                label = if (isGu) "દાદાની સ્મૃતિ" else "Dada Memorial",
                darkTheme = darkTheme,
                onClick = onOpenDadaMemorial
            )
            EcosystemActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("eco_gokul_gopal"),
                icon = Icons.Filled.ChildCare,
                label = if (isGu) "બાળ ગોપાલ" else "Bal Gopal",
                darkTheme = darkTheme,
                onClick = onOpenGokulGopal
            )
        }

        // Full-Width Search-Bar-Sized Anchor Bar: "📓 બગલા સ્માર્ટ નોટબુક (AI Study & Document Notebook)"
        HomeSmartNotebookAnchorBar(
            isGu = isGu,
            darkTheme = darkTheme,
            onClick = onOpenSmartNotebook
        )
    }
}

/**
 * Symmetrical full-width 48dp anchor tab bar directly below "બગલા પરિવાર ડિજિટલ સેવાઓ",
 * matching the horizontal alignment, 48dp height, and 14dp rounded border of the top Search Bar.
 */
@Composable
internal fun HomeSmartNotebookAnchorBar(
    isGu: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    val sageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen
    val surfaceColor = if (darkTheme) Color(0xFF1D2722) else Color(0xFFF4F8F5)
    val chipBg = if (darkTheme) Color(0xFF283A31) else Color(0xFFE6F0EA)
    val titleColor = if (darkTheme) Color(0xFFF8FAFC) else DeepInk

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("home_smart_notebook_bar"),
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor,
        border = BorderStroke(1.2.dp, sageAccent),
        tonalElevation = 0.dp,
        shadowElevation = if (darkTheme) 1.dp else 1.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = RoyalSageGreen,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "📓",
                        fontSize = 15.sp
                    )
                }
            }
            Text(
                text = if (isGu) "બગલા સ્માર્ટ નોટબુક" else "Bagla Smart Notebook",
                style = TextStyle(
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = chipBg,
                border = BorderStroke(0.7.dp, sageAccent.copy(alpha = 0.35f))
            ) {
                Text(
                    text = if (isGu) "AI નોટ્સ • Quiz • Audio" else "AI Notes • Quiz • Audio",
                    style = TextStyle(
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sageAccent
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (isGu) "બગલા સ્માર્ટ નોટબુક ખોલો" else "Open Smart Notebook",
                tint = sageAccent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun QuickActionStatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGu: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    val homeFont = homeHeritageFontFamily(isGu)
    val cardBg = if (darkTheme) HomeCardDarkSurface else HomeCardWhite
    val cardBorder = if (darkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else HomeCardBorder
    val titleColor = if (darkTheme) MaterialTheme.colorScheme.onSurface else DeepInk
    val subtitleColor = if (darkTheme) MaterialTheme.colorScheme.onSurfaceVariant else HomeMutedGray

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (darkTheme) 1.dp else 1.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = homeFont,
                        fontSize = 15.sp,
                        lineHeight = 20.2.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        color = titleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = homeFont,
                        fontSize = 12.sp,
                        lineHeight = 16.2.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.2.sp,
                        color = subtitleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun StatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    isGu: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    val homeFont = homeHeritageFontFamily(isGu)
    val cardBg = if (darkTheme) HomeCardDarkSurface else HomeCardWhite
    val cardBorder = if (darkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else HomeCardBorder
    val valueColor = if (darkTheme) MaterialTheme.colorScheme.onSurface else DeepInk
    val labelColor = if (darkTheme) MaterialTheme.colorScheme.onSurfaceVariant else HomeMutedGray

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (darkTheme) 1.dp else 1.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 20.2.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                        fontFeatureSettings = "tnum",
                        color = valueColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = homeFont,
                        fontSize = 12.sp,
                        lineHeight = 16.2.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.2.sp,
                        color = labelColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun EcosystemActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    iconSize: Dp = 19.dp,
    label: String,
    subtitle: String? = null,
    badgeCount: Int = 0,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    val cardBg = if (darkTheme) Color(0xFF1F2421) else Color.White
    val cardBorder = if (darkTheme) Color(0xFF33443B) else Color(0xFFE2E8E4)
    val iconCircleBg = if (darkTheme) Color(0xFF26352E) else Color(0xFFE8F0EC)
    val iconTint = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleColor = if (darkTheme) Color(0xFFF8FAFC) else DeepInk
    val subtitleColor = if (darkTheme) Color(0xFFA7B5AD) else HomeMutedGray
    val badgeText = com.example.domain.BulletinNotificationHelper.formatBadgeCount(badgeCount)

    Surface(
        onClick = onClick,
        modifier = modifier.height(92.dp),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (darkTheme) 1.dp else 1.5.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = iconCircleBg,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (iconPainter != null) {
                            Icon(
                                painter = iconPainter,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(iconSize)
                            )
                        } else if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.1.sp,
                        color = titleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 9.sp,
                            lineHeight = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.1.sp,
                            color = subtitleColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (badgeText.isNotEmpty()) {
                Surface(
                    color = HomeActionRed,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, cardBg),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .testTag("eco_bulletin_unread_badge")
                ) {
                    Text(
                        text = badgeText,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                            color = Color.White
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
