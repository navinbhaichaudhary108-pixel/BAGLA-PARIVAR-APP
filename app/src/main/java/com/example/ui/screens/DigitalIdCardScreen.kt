package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.RoyalMaroonDark

/**
 * Digital Family ID Card Screen (ડિજિટલ પરિવાર આઇડી કાર્ડ)
 * Generates a royal maroon & gold family identity card with privacy-safe QR preview
 * (never exposes private home address or medical records) and PDF download/share.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalIdCardScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    initialMemberId: String? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var selectedId by remember(initialMemberId, members) {
        mutableStateOf(
            initialMemberId?.takeIf { id -> members.any { it.id == id } }
                ?: members.firstOrNull()?.id.orEmpty()
        )
    }
    var showQrPreviewDialog by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val selected = members.firstOrNull { it.id == selectedId } ?: members.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isGu) "ડિજિટલ પરિવાર આઇડી કાર્ડ" else "Digital Family ID Card",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("digital_id_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (members.isEmpty() || selected == null) {
                item {
                    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(44.dp), tint = RoyalMaroon)
                            Text(
                                text = if (isGu) "આઇડી કાર્ડ બનાવવા માટે પરિવાર ડિરેક્ટરીમાં સભ્ય ઉમેરો." else "Add a family member in Directory to generate a Digital ID Card.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                // Member Selector Strip
                item {
                    Text(
                        text = if (isGu) "સભ્ય પસંદ કરો" else "Select Family Member",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(members, key = { it.id }) { m ->
                            FilterChip(
                                selected = m.id == selected.id,
                                onClick = { selectedId = m.id },
                                label = { Text(m.displayName(language)) }
                            )
                        }
                    }
                }

                // Premium Royal Digital ID Card
                item {
                    val memberCode = "BP-${selected.id.take(6).uppercase().ifBlank { "MEMBER" }}"
                    val completion = ContactAndExportHelpers.profileCompletionPercent(selected)
                    val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected)

                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("digital_id_card_preview"),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Top Royal Maroon & Gold Banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.horizontalGradient(listOf(RoyalMaroonDark, RoyalMaroon)))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                                        contentDescription = "Bagla Parivar Logo",
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, HeritageGold, CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "BAGLA PARIVAR • બગલા પરિવાર",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFF6D993)
                                        )
                                    }
                                    Surface(
                                        color = HeritageGold,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = memberCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalMaroonDark,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Gold Accent Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(HeritageGold)
                            )

                            // Body Details + Privacy-Safe QR Graphic
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .border(2.5.dp, HeritageGold, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected.profilePhotoUri.isNotBlank()) {
                                            AsyncImage(
                                                model = selected.profilePhotoUri,
                                                contentDescription = selected.displayName(language),
                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Text(
                                                text = selected.displayName(language).take(1).uppercase(),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = RoyalMaroon,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = selected.displayName(AppLanguage.GUJARATI),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (selected.fullName.isNotBlank()) {
                                            Text(
                                                text = selected.fullName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "🩸 ${selected.bloodGroup}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = if (isGu) "પ્રોફાઇલ $completion%" else "Profile $completion%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IdFieldLine(
                                            label = if (isGu) "શાખા / પેઢી" else "Branch / Gen",
                                            value = "${selected.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${selected.generation}"
                                        )
                                        IdFieldLine(
                                            label = if (isGu) "ગામ / શહેર" else "Village / City",
                                            value = selected.primaryLocation().ifBlank { "Gujarat" }
                                        )
                                        IdFieldLine(
                                            label = if (isGu) "ઇમરજન્સી સંપર્ક" else "Emergency",
                                            value = selected.emergencyContact.ifBlank { selected.phone }.ifBlank { "-" }
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    // Tap-to-Inspect Privacy-Safe QR Graphic
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { showQrPreviewDialog = true }
                                            .background(Color.White)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                            .padding(8.dp)
                                            .testTag("digital_id_qr_box")
                                    ) {
                                        DeterministicQrCanvas(
                                            payload = safePayload,
                                            modifier = Modifier.size(86.dp)
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = if (isGu) "સુરક્ષિત QR" else "Safe QR",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalMaroonDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (isGu) {
                                                "પ્રાઇવસી સુરક્ષા: QR કોડમાં ફક્ત ઓળખ, બ્લડ ગ્રુપ અને ઇમરજન્સી સંપર્ક જ છે — ખાનગી સરનામું કે મેડિકલ રેકોર્ડ ક્યારેય શેર થતા નથી."
                                            } else {
                                                "Privacy Shield: QR contains only ID, Blood Group & Emergency Contact — private home address & health records are never exposed."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Actions: Download/Share PDF & Inspect QR
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val res = ContactAndExportHelpers.exportDigitalIdCardPdf(context, selected, language)
                                statusText = if (res.isSuccess) {
                                    if (isGu) "PDF આઇડી કાર્ડ તૈયાર થઈ ગયું!" else "Digital ID Card PDF generated!"
                                } else {
                                    if (isGu) "PDF બનાવવામાં ભૂલ આવી." else "Could not export PDF."
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("export_id_pdf_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "PDF ડાઉનલોડ / શેર" else "Download / Share PDF")
                        }
                        OutlinedButton(
                            onClick = { showQrPreviewDialog = true },
                            modifier = Modifier.weight(0.75f)
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isGu) "QR વિગત" else "QR Data")
                        }
                    }
                    if (statusText != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = statusText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showQrPreviewDialog && selected != null) {
        val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected)
        AlertDialog(
            onDismissRequest = { showQrPreviewDialog = false },
            title = {
                Text(if (isGu) "સુરક્ષિત QR ડેટા (Emergency Safe)" else "Privacy-Safe QR Payload")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = safePayload, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (isGu) {
                            "નોંધ: ખાનગી સરનામું, આરોગ્ય રિપોર્ટ્સ અને વ્યવહાર માહિતી આ QR માં સામેલ નથી."
                        } else {
                            "Note: Private home address, medical records, and financial logs are excluded."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    ContactAndExportHelpers.shareText(context, safePayload, "Bagla Parivar ID")
                    showQrPreviewDialog = false
                }) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "શેર કરો" else "Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQrPreviewDialog = false }) {
                    Text(if (isGu) "બંધ કરો" else "Close")
                }
            }
        )
    }
}

@Composable
private fun IdFieldLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DeterministicQrCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    val grid = remember(payload) {
        val size = 21
        val matrix = Array(size) { BooleanArray(size) }
        fun drawFinder(r0: Int, c0: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val border = r == 0 || r == 6 || c == 0 || c == 6
                    val center = r in 2..4 && c in 2..4
                    matrix[r0 + r][c0 + c] = border || center
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)
        var seed = payload.hashCode().toLong() xor 0x5DEECE66DL
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= size - 8
                val inBottomLeft = r >= size - 8 && c < 8
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    seed = (seed * 6364136223846793005L + 1442695040888963407L)
                    matrix[r][c] = ((seed ushr 33) and 1L) == 1L
                }
            }
        }
        matrix
    }
    Canvas(modifier = modifier) {
        val count = grid.size
        val cell = size.minDimension / count
        for (r in 0 until count) {
            for (c in 0 until count) {
                if (grid[r][c]) {
                    drawRect(
                        color = Color(0xFF1F1214),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}
