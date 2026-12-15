package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.domain.ContactAndExportHelpers
import com.example.ui.components.toGujaratiDigits
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

const val DADA_MEMORIAL_PROFILE_CATEGORY = "DADA_MEMORIAL_PROFILE"
const val DADA_MEMORIAL_TRIBUTE_CATEGORY = "DADA_MEMORIAL_TRIBUTE"

private val MemorialKhadiTop = Color(0xFFF4EFE6)
private val MemorialKhadiBottom = Color(0xFFEAE1D0)
private val MemorialGold = Color(0xFFC5A059)

/**
 * Serene, respectful Khadi Ivory (#F4EFE6 -> #EAE1D0) & Royal Sage-Green (#1E4635)
 * memorial & tribute screen honoring late Dada (સ્વર્ગવાસ: ૨૭/૧૦/૨૦૨૬).
 *
 * - Displays Dada's framed portrait, sacred remembrance date (27/10/2026), life biography,
 *   interactive Diya / Prayer counter, and family memories/shraddhanjali wall.
 * - Admins can add/edit Dada's portrait photo, name, village, and biography anytime.
 * - Family members can share tributes and light a virtual diya in remembrance.
 */
@Composable
fun DadaMemorialScreen(
    language: AppLanguage,
    records: List<CommunityRecord>,
    isAdmin: Boolean = false,
    onSaveRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val screenBg = if (isDark) Color(0xFF111815) else Color(0xFFF7F5EE)
    val cardBg = if (isDark) Color(0xFF1F2421) else Color.White
    val borderColor = if (isDark) Color(0xFF33443B) else Color(0xFFE2E8E4)
    val titleInk = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else Color(0xFF55625B)
    val accentSage = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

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

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddTributeDialog by remember { mutableStateOf(false) }
    var deletingTribute by remember { mutableStateOf<CommunityRecord?>(null) }

    val dadaName = memorialProfile?.displayTitle(language)?.ifBlank { null }
        ?: if (isGu) "પૂજ્ય સ્વ. દાદાશ્રી" else "Beloved Late Dada"
    val memorialDate = memorialProfile?.eventDate?.ifBlank { null }
        ?: if (isGu) "૨૭/૧૦/૨૦૨૬" else "27/10/2026"
    val dadaSubtitle = memorialProfile?.subtitle?.ifBlank { null }
        ?: if (isGu) "બગલા પરિવારના વડીલ આધારસ્તંભ" else "Revered Pillar of Bagla Parivar"
    val dadaVillage = memorialProfile?.location.orEmpty()
    val dadaBiography = memorialProfile?.details?.ifBlank { null }
        ?: if (isGu) {
            "આપના અમૂલ્ય સંસ્કાર, સ્નેહ, સાદગી અને આશીર્વાદ સમગ્ર બગલા પરિવારના હૃદયમાં સદૈવ જીવંત રહેશે. પરમ કૃપાળુ પરમાત્મા આપના દિવ્ય આત્માને પરમ શાંતિ અર્પે એ જ ભાવભીની પ્રાર્થના."
        } else {
            "Your timeless values, love, simplicity, and blessings will forever live in the hearts of Bagla Parivar. May the Almighty grant eternal peace to your noble soul."
        }
    val dadaPhotoUri = memorialProfile?.photoUri.orEmpty()
    val diyaPrayerCount = memorialProfile?.amountOrSeats?.toIntOrNull() ?: 0

    fun offerDiyaPrayer() {
        val nextCount = diyaPrayerCount + 1
        val updated = (memorialProfile ?: CommunityRecord(
            moduleType = "HERITAGE_STORY",
            category = DADA_MEMORIAL_PROFILE_CATEGORY,
            title = "Beloved Late Dada",
            gujaratiTitle = "પૂજ્ય સ્વ. દાદાશ્રી",
            subtitle = "બગલા પરિવારના વડીલ આધારસ્તંભ",
            eventDate = "૨૭/૧૦/૨૦૨૬",
            details = dadaBiography,
            status = "ACTIVE",
            verified = true,
            consentGiven = true
        )).copy(
            moduleType = "HERITAGE_STORY",
            category = DADA_MEMORIAL_PROFILE_CATEGORY,
            amountOrSeats = nextCount.toString()
        )
        onSaveRecord(updated) {}
    }

    Scaffold(containerColor = screenBg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(screenBg)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(screenBg)
                    .padding(start = 6.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "🪔 દાદાની સ્મૃતિ" else "🪔 Dada Memorial",
                        style = TextStyle(
                            fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGu) "સ્વર્ગવાસ: $memorialDate • ભાવભીની શ્રદ્ધાંજલિ" else "Passed Away: $memorialDate • Sacred Tribute",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = mutedInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isAdmin) {
                    IconButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.testTag("dada_memorial_edit_profile_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isGu) "દાદાની વિગત સુધારો" else "Edit Dada Tribute",
                            tint = accentSage
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = borderColor.copy(alpha = 0.7f))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Serene Khadi Ivory & Royal Sage-Green Hero Memorial Card
                item(key = "dada_memorial_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(MemorialKhadiTop, MemorialKhadiBottom)
                                )
                            )
                            .border(1.8.dp, MemorialGold, RoundedCornerShape(20.dp))
                            .padding(7.dp)
                            .testTag("dada_memorial_hero_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, MemorialGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = RoyalSageGreen,
                                border = BorderStroke(1.dp, MemorialGold.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = if (isGu) "🙏 ભાવભીની શ્રદ્ધાંજલિ • ॐ શાંતિ" else "🙏 Sacred Tribute • Om Shanti",
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }

                            Spacer(Modifier.height(2.dp))

                            // Framed Portrait with Antique Gold Ring
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(CircleShape)
                                    .background(MemorialGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(CircleShape)
                                        .background(RoyalSageGreen)
                                        .border(2.5.dp, MemorialGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dadaPhotoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = dadaPhotoUri,
                                            contentDescription = dadaName,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(2.dp)
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.LocalFireDepartment,
                                            contentDescription = dadaName,
                                            tint = Color(0xFFF6E6AE),
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = dadaName,
                                style = TextStyle(
                                    fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A2420)
                                ),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = dadaSubtitle,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF4D5D56)
                                ),
                                textAlign = TextAlign.Center
                            )

                            // Sacred Remembrance Date Badge (27/10/2026)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFE6EFEA),
                                border = BorderStroke(1.dp, RoyalSageGreen.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = if (isGu) "🪔 સ્વર્ગવાસ: $memorialDate" else "🪔 Remembrance Date: $memorialDate",
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalSageGreen
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }

                            if (dadaVillage.isNotBlank()) {
                                Text(
                                    text = "📍 $dadaVillage",
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF4D5D56)
                                    )
                                )
                            }

                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MemorialGold.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth(0.7f)
                                    .padding(vertical = 2.dp)
                            )

                            Text(
                                text = dadaBiography,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 13.5.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF232B26)
                                ),
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(4.dp))

                            // Action Row: Light a Diya / Offer Prayer + Share Tribute
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { offerDiyaPrayer() },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalSageGreen,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .height(42.dp)
                                        .testTag("dada_memorial_light_diya_btn")
                                ) {
                                    Text(
                                        text = if (diyaPrayerCount > 0) {
                                            if (isGu) "🪔 શ્રદ્ધાંજલિ (${toGujaratiDigits(diyaPrayerCount)})"
                                            else "🪔 Offer Prayer ($diyaPrayerCount)"
                                        } else {
                                            if (isGu) "🪔 દીપ પ્રગટાવો" else "🪔 Light a Diya"
                                        },
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val shareText = buildString {
                                            appendLine("🙏 બગલા પરિવાર — ભાવભીની શ્રદ્ધાંજલિ")
                                            appendLine("🪔 $dadaName")
                                            appendLine("સ્વર્ગવાસ: $memorialDate")
                                            if (dadaVillage.isNotBlank()) appendLine("📍 $dadaVillage")
                                            appendLine()
                                            appendLine(dadaBiography)
                                            appendLine("🙏 ॐ શાંતિ")
                                        }
                                        ContactAndExportHelpers.shareText(context, shareText, dadaName)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, RoyalSageGreen),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSageGreen),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .height(42.dp)
                                        .testTag("dada_memorial_share_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isGu) "શેર" else "Share",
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
                    }
                }

                // 2. Family Prayers & Cherished Memories Section Header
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
                            text = if (isGu) "${toGujaratiDigits(familyTributes.size)} સંદેશ" else "${familyTributes.size} notes",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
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
                                    "Share your cherished memories and prayers in loving remembrance of Dada."
                                },
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = mutedInk
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(familyTributes, key = { it.id }) { tribute ->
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
                                            onClick = { deletingTribute = tribute },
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
                }

                // 3. Single Clean "+ શ્રદ્ધાંજલિ / સ્મૃતિ લખો" CTA
                item(key = "add_tribute_cta") {
                    Surface(
                        onClick = { showAddTributeDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        border = BorderStroke(1.2.dp, accentSage),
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
                                text = if (isGu) "શ્રદ્ધાંજલિ / સ્મૃતિ લખો" else "Add Prayer or Memory",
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
        }
    }

    // Admin Edit Dada Memorial Profile Dialog (Photo, Name, Date, Village, Biography)
    if (showEditProfileDialog) {
        EditDadaMemorialProfileDialog(
            initial = memorialProfile,
            defaultName = dadaName,
            defaultDate = memorialDate,
            defaultSubtitle = dadaSubtitle,
            defaultBio = dadaBiography,
            isGu = isGu,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveRecord(updated) { showEditProfileDialog = false }
            }
        )
    }

    // Add Family Prayer / Memory Dialog
    if (showAddTributeDialog) {
        AddDadaTributeDialog(
            isGu = isGu,
            onDismiss = { showAddTributeDialog = false },
            onSave = { created ->
                onSaveRecord(created) { showAddTributeDialog = false }
            }
        )
    }

    deletingTribute?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingTribute = null },
            title = { Text(if (isGu) "સંદેશ દૂર કરો?" else "Delete Tribute?", fontWeight = FontWeight.Bold) },
            text = { Text(if (isGu) "આ સ્મૃતિ સંદેશ દૂર કરવાની ખાતરી કરો." else "Remove this remembrance note?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRecord(target.id)
                        deletingTribute = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White)
                ) {
                    Text(if (isGu) "દૂર કરો" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTribute = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun EditDadaMemorialProfileDialog(
    initial: CommunityRecord?,
    defaultName: String,
    defaultDate: String,
    defaultSubtitle: String,
    defaultBio: String,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val context = LocalContext.current
    var guName by remember(initial?.id) { mutableStateOf(initial?.gujaratiTitle?.ifBlank { defaultName } ?: defaultName) }
    var enName by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember(initial?.id) { mutableStateOf(initial?.subtitle?.ifBlank { defaultSubtitle } ?: defaultSubtitle) }
    var dateText by remember(initial?.id) { mutableStateOf(initial?.eventDate?.ifBlank { defaultDate } ?: defaultDate) }
    var village by remember(initial?.id) { mutableStateOf(initial?.location.orEmpty()) }
    var biography by remember(initial?.id) { mutableStateOf(initial?.details?.ifBlank { defaultBio } ?: defaultBio) }
    var photoUri by remember(initial?.id) { mutableStateOf(initial?.photoUri.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "🪔 દાદાની સ્મૃતિ વિગત સુધારો" else "🪔 Edit Dada Memorial",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = guName,
                    onValueChange = { guName = it },
                    label = { Text(if (isGu) "દાદાનું નામ (ગુજરાતી) *" else "Dada's Name (Gujarati) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = enName,
                    onValueChange = { enName = it },
                    label = { Text(if (isGu) "English નામ (વૈકલ્પિક)" else "English Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text(if (isGu) "પરિચય પંક્તિ" else "Tribute Subtitle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text(if (isGu) "સ્વર્ગવાસ તારીખ" else "Remembrance Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text(if (isGu) "ગામ" else "Village") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = biography,
                    onValueChange = { biography = it },
                    label = { Text(if (isGu) "જીવન ઝાંખી અને શ્રદ્ધાંજલિ" else "Life Tribute & Biography") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (photoUri.isBlank()) {
                            if (isGu) "દાદાનો ફોટો પસંદ કરો" else "Pick Dada's Photo"
                        } else {
                            if (isGu) "ફોટો પસંદ થયો ✓" else "Photo Selected ✓"
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeGu = guName.trim().ifBlank { "પૂજ્ય સ્વ. દાદાશ્રી" }
                    val safeEn = enName.trim().ifBlank { safeGu }
                    val updated = (initial ?: CommunityRecord(
                        moduleType = "HERITAGE_STORY",
                        category = DADA_MEMORIAL_PROFILE_CATEGORY
                    )).copy(
                        moduleType = "HERITAGE_STORY",
                        category = DADA_MEMORIAL_PROFILE_CATEGORY,
                        title = safeEn,
                        gujaratiTitle = safeGu,
                        subtitle = subtitle.trim(),
                        location = village.trim(),
                        eventDate = dateText.trim().ifBlank { "૨૭/૧૦/૨૦૨૬" },
                        details = biography.trim(),
                        photoUri = photoUri,
                        status = "ACTIVE",
                        verified = true,
                        consentGiven = true
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White)
            ) {
                Text(if (isGu) "સેવ કરો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

@Composable
private fun AddDadaTributeDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    var authorName by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "🙏 શ્રદ્ધાંજલિ / સ્મૃતિ લખો" else "🙏 Add Prayer or Memory",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = authorName,
                    onValueChange = { authorName = it },
                    label = { Text(if (isGu) "તમારું નામ *" else "Your Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text(if (isGu) "સંબંધ (ઉદા. પૌત્ર, પુત્ર, પરિવારજન)" else "Relation (e.g. Grandson, Family)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(if (isGu) "યાદગાર સ્મૃતિ કે પ્રાર્થના *" else "Your Memory or Prayer *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (authorName.isNotBlank() && message.isNotBlank()) {
                        onSave(
                            CommunityRecord(
                                moduleType = "HERITAGE_STORY",
                                category = DADA_MEMORIAL_TRIBUTE_CATEGORY,
                                title = authorName.trim(),
                                gujaratiTitle = authorName.trim(),
                                subtitle = relation.trim(),
                                eventDate = ContactAndExportHelpers.todayIsoDate(),
                                details = message.trim(),
                                status = "ACTIVE",
                                verified = true,
                                consentGiven = true
                            )
                        )
                    }
                },
                enabled = authorName.isNotBlank() && message.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White)
            ) {
                Text(if (isGu) "અર્પણ કરો" else "Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}
