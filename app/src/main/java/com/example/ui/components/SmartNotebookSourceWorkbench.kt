package com.example.ui.components

import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.NotebookSource
import com.example.domain.SmartNotebookHelper
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 4. SOURCE WORKBENCH / TRANSLATION TOOL:
 * - Gold tag: `SOURCE WORKBENCH`
 * - Document metadata: file name, page count, dimensions
 * - Side-by-side / bilingual cards: Source Document info, Verified Page Structure (e.g., `7 Folios`),
 *   and live Translation Progress counter (e.g., `0 / 7 Pages`)
 * - Persistent page-by-page translation (AI + manual edit)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceWorkbenchDialog(
    source: NotebookSource,
    isGu: Boolean,
    dark: Boolean,
    onDismiss: () -> Unit,
    onTranslatePage: (pageIndex: Int, pageText: String, targetLang: String, onDone: (Result<String>) -> Unit) -> Unit,
    onSaveManualTranslation: (pageIndex: Int, translatedText: String, pageCount: Int, dimensions: String) -> Unit
) {
    val context = LocalContext.current
    val pageBg = if (dark) Color(0xFF111814) else HomeCreamBackground
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    val pages = remember(source.id, source.contentText) {
        SmartNotebookHelper.splitSourceIntoPages(source)
    }
    var detectedDimensions by remember(source.id) {
        mutableStateOf(source.dimensionsLabel.ifBlank { "A4 • 595 × 842 pt" })
    }
    var detectedPageCount by remember(source.id) {
        mutableIntStateOf(source.pageCountHint.takeIf { it > 0 } ?: pages.size)
    }

    // Attempt to inspect real PDF dimensions/page count when a local content URI is present
    LaunchedEffect(source.uriOrUrl) {
        if (source.uriOrUrl.startsWith("content://")) {
            val info = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(source.uriOrUrl)
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val count = renderer.pageCount
                            val dims = if (count > 0) {
                                val p = renderer.openPage(0)
                                val d = "${p.width} × ${p.height} pt"
                                p.close()
                                d
                            } else "A4 • 595 × 842 pt"
                            count to dims
                        }
                    }
                }.getOrNull()
            }
            if (info != null) {
                detectedPageCount = info.first.coerceAtLeast(pages.size)
                detectedDimensions = info.second
            }
        }
    }

    var selectedPageIdx by remember(source.id) { mutableIntStateOf(0) }
    var targetLang by remember { mutableStateOf(if (isGu) "ગુજરાતી" else "English") }
    var translatingPage by remember { mutableStateOf(false) }
    var editTranslationOpen by remember { mutableStateOf(false) }

    val safePageIdx = selectedPageIdx.coerceIn(0, pages.lastIndex)
    val translatedCount = pages.indices.count { !source.translatedPages[it.toString()].isNullOrBlank() }
    val currentTranslated = source.translatedPages[safePageIdx.toString()].orEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("source_workbench_dialog"),
            containerColor = pageBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = pageBg),
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("workbench_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = accent)
                        }
                    },
                    title = {
                        Text(
                            text = source.title,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = titleCol,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("workbench_close_btn")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = accent)
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Yellow / Gold Tag: SOURCE WORKBENCH
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StudioGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, StudioGold),
                    modifier = Modifier.testTag("source_workbench_gold_tag")
                ) {
                    Text(
                        text = "SOURCE WORKBENCH",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = if (dark) Color(0xFFF3D590) else Color(0xFF7B5B17),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Adaptive Side-by-Side / Stacked Info Cards
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 600.dp
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WorkbenchSourceInfoCard(
                                source = source,
                                pageCount = detectedPageCount,
                                dimensions = detectedDimensions,
                                isGu = isGu,
                                cardBg = cardBg,
                                borderCol = borderCol,
                                accent = accent,
                                titleCol = titleCol,
                                modifier = Modifier.weight(1f)
                            )
                            WorkbenchStructureAndProgressCard(
                                folioCount = pages.size,
                                translatedCount = translatedCount,
                                isGu = isGu,
                                dark = dark,
                                cardBg = cardBg,
                                borderCol = borderCol,
                                accent = accent,
                                titleCol = titleCol,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            WorkbenchSourceInfoCard(
                                source = source,
                                pageCount = detectedPageCount,
                                dimensions = detectedDimensions,
                                isGu = isGu,
                                cardBg = cardBg,
                                borderCol = borderCol,
                                accent = accent,
                                titleCol = titleCol,
                                modifier = Modifier.fillMaxWidth()
                            )
                            WorkbenchStructureAndProgressCard(
                                folioCount = pages.size,
                                translatedCount = translatedCount,
                                isGu = isGu,
                                dark = dark,
                                cardBg = cardBg,
                                borderCol = borderCol,
                                accent = accent,
                                titleCol = titleCol,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Folio Selector Pills
                Text(
                    text = if (isGu) "ચકાસાયેલ પાનાં (${pages.size} Folios)" else "Verified Page Structure (${pages.size} Folios)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pages.indices.forEach { idx ->
                        val active = idx == safePageIdx
                        val done = !source.translatedPages[idx.toString()].isNullOrBlank()
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedPageIdx = idx }
                                .testTag("workbench_folio_pill_$idx"),
                            shape = RoundedCornerShape(50),
                            color = when {
                                active -> accent
                                done -> if (dark) Color(0xFF1F332A) else StudioSoftSage
                                else -> cardBg
                            },
                            border = BorderStroke(1.dp, if (active) accent else if (done) StudioGold else borderCol)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isGu) "પાનું ${idx + 1}" else "Folio ${idx + 1}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else titleCol
                                )
                                if (done) {
                                    Text("✓", fontSize = 11.sp, color = if (active) Color(0xFFF3D590) else accent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Target Language & Translate Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("ગુજરાતી", "English", "हिन्दी").forEach { lang ->
                        val sel = targetLang == lang
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { targetLang = lang },
                            shape = RoundedCornerShape(50),
                            color = if (sel) StudioGold.copy(alpha = 0.24f) else cardBg,
                            border = BorderStroke(1.dp, if (sel) StudioGold else borderCol)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = lang,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) (if (dark) Color(0xFFF3D590) else Color(0xFF7B5B17)) else titleCol
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (translatingPage) return@Button
                            translatingPage = true
                            onTranslatePage(safePageIdx, pages[safePageIdx], targetLang) { res ->
                                translatingPage = false
                                res.onSuccess {
                                    Toast.makeText(
                                        context,
                                        if (isGu) "ભાષાંતર સેવ થયું ✓" else "Translation saved ✓",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = !translatingPage,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("workbench_translate_page_btn")
                    ) {
                        if (translatingPage) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "ભાષાંતર" else "Translate", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Side-by-Side / Bilingual Original + Translation Cards
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 600.dp
                    val originalCard: @Composable (Modifier) -> Unit = { mod ->
                        Surface(
                            modifier = mod,
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderCol)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = if (isGu) "મૂળ દસ્તાવેજ • પાનું ${safePageIdx + 1}" else "Original Text • Folio ${safePageIdx + 1}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = pages[safePageIdx],
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontSize = 13.5.sp,
                                    color = titleCol,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                    val translationCard: @Composable (Modifier) -> Unit = { mod ->
                        Surface(
                            modifier = mod,
                            shape = RoundedCornerShape(14.dp),
                            color = if (dark) Color(0xFF1A2A22) else StudioSoftSage,
                            border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isGu) "ભાષાંતર ($targetLang)" else "Translation ($targetLang)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    IconButton(
                                        onClick = { editTranslationOpen = true },
                                        modifier = Modifier.testTag("workbench_edit_translation_btn")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit translation", tint = accent, modifier = Modifier.size(17.dp))
                                    }
                                }
                                Text(
                                    text = currentTranslated.ifBlank {
                                        if (isGu) {
                                            "આ પાનાનું ભાષાંતર કરવા ઉપર 'ભાષાંતર' બટન દબાવો અથવા જાતે લખવા પેન્સિલ ટૅપ કરો."
                                        } else {
                                            "Tap 'Translate' above to translate this page, or tap the pencil icon to enter a manual translation."
                                        }
                                    },
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontSize = 13.5.sp,
                                    color = if (currentTranslated.isBlank()) HomeMutedGray else titleCol,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            originalCard(Modifier.weight(1f))
                            translationCard(Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            originalCard(Modifier.fillMaxWidth())
                            translationCard(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }

    if (editTranslationOpen) {
        var draft by remember(safePageIdx, currentTranslated) { mutableStateOf(currentTranslated) }
        AlertDialog(
            onDismissRequest = { editTranslationOpen = false },
            containerColor = cardBg,
            title = { Text(if (isGu) "ભાષાંતર સંપાદિત કરો" else "Edit Page Translation", fontWeight = FontWeight.Bold, color = accent) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 5,
                    maxLines = 10,
                    label = { Text(if (isGu) "પાનું ${safePageIdx + 1} ($targetLang)" else "Folio ${safePageIdx + 1} ($targetLang)") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveManualTranslation(safePageIdx, draft, detectedPageCount, detectedDimensions)
                        editTranslationOpen = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
                ) { Text(if (isGu) "સેવ કરો" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { editTranslationOpen = false }) { Text(if (isGu) "રદ કરો" else "Cancel") }
            }
        )
    }
}

@Composable
private fun WorkbenchSourceInfoCard(
    source: NotebookSource,
    pageCount: Int,
    dimensions: String,
    isGu: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("workbench_source_info_card"),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = if (isGu) "દસ્તાવેજ માહિતી" else "Source Document",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(text = source.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = titleCol, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (isGu) "પ્રકાર: ${source.type.guLabel} • $pageCount પાનાં" else "Type: ${source.type.enLabel} • $pageCount Pages",
                fontSize = 12.sp,
                color = HomeMutedGray
            )
            Text(
                text = if (isGu) "માપ: $dimensions" else "Dimensions: $dimensions",
                fontSize = 12.sp,
                color = HomeMutedGray
            )
        }
    }
}

@Composable
private fun WorkbenchStructureAndProgressCard(
    folioCount: Int,
    translatedCount: Int,
    isGu: Boolean,
    dark: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("workbench_translation_progress_card"),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = StudioGold, modifier = Modifier.size(16.dp))
                Text(
                    text = if (isGu) "ભાષાંતર પ્રગતિ" else "Translation Progress",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(
                text = "$translatedCount / $folioCount ${if (isGu) "પાનાં" else "Pages"}",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = titleCol,
                modifier = Modifier.testTag("workbench_progress_counter")
            )
            LinearProgressIndicator(
                progress = { if (folioCount > 0) translatedCount.toFloat() / folioCount.toFloat() else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = StudioGold,
                trackColor = if (dark) Color(0xFF1F2D26) else StudioSoftSage
            )
            Text(
                text = if (isGu) "$folioCount Folios ચકાસાયેલ" else "$folioCount Folios verified",
                fontSize = 11.5.sp,
                color = HomeMutedGray
            )
        }
    }
}
