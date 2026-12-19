package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToDrive
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NotebookSource
import com.example.data.ResearchMode
import com.example.data.SourceSearchScope
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen

private val SourcesGold = Color(0xFFC5A059)
private val SourcesSoftSage = Color(0xFFE8F0EC)
private val SourcesDarkSageSurface = Color(0xFF1E2923)
private val SourcesDarkDropSurface = Color(0xFF19221D)
private val SourcesLightDropSurface = Color(0xFFF6F8F5)

/**
 * Side-by-side NotebookLM action pill buttons:
 * - `+ Add sources` (opens multi-source modal sheet)
 * - `+ Create note` (opens note creation dialog)
 */
@Composable
fun SourcesTopActionButtonsRow(
    isGu: Boolean,
    dark: Boolean,
    accent: Color,
    borderCol: Color,
    cardBg: Color,
    onAddSourcesClick: () -> Unit,
    onCreateNoteClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onAddSourcesClick,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = RoyalSageGreen,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("sources_add_sources_pill_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (isGu) "સોર્સ ઉમેરો" else "Add sources",
                fontFamily = NotoSansGujaratiFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        OutlinedButton(
            onClick = onCreateNoteClick,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.2.dp, SourcesGold.copy(alpha = 0.85f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (dark) SourcesDarkSageSurface else cardBg,
                contentColor = accent
            ),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("sources_create_note_pill_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (isGu) "નવી નોટ બનાવો" else "Create note",
                fontFamily = NotoSansGujaratiFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Smart Web / Drive Search Box with Dual Interactive Dropdown Pills (`Web ▾` & `Fast Research ▾`)
 * and `→` submit button. Reused identically in the Sources tab and the `+ Add sources` modal.
 */
@Composable
fun SmartNotebookResearchSearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    searchScope: SourceSearchScope,
    onSearchScopeChange: (SourceSearchScope) -> Unit,
    researchMode: ResearchMode,
    onResearchModeChange: (ResearchMode) -> Unit,
    isGu: Boolean,
    busy: Boolean,
    dark: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    tagPrefix: String,
    onSubmit: () -> Unit
) {
    var scopeMenuOpen by remember { mutableStateOf(false) }
    var modeMenuOpen by remember { mutableStateOf(false) }

    val pillBg = if (dark) SourcesDarkSageSurface else SourcesSoftSage
    val placeholderText = when {
        searchScope == SourceSearchScope.DRIVE && isGu -> "Google Drive માંથી સોર્સ શોધો"
        searchScope == SourceSearchScope.DRIVE -> "Search Drive for new sources"
        isGu -> "નવા સોર્સ માટે વેબ પર શોધો"
        else -> "Search the web for new sources"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}_research_search_box"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.2.dp, if (query.isNotBlank()) SourcesGold else borderCol),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholderText,
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 14.sp,
                            color = mutedCol,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        enabled = !busy,
                        textStyle = TextStyle(
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 14.sp,
                            color = titleCol
                        ),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${tagPrefix}_research_input")
                    )
                }
                Spacer(Modifier.width(6.dp))
                val canSubmit = !busy && (query.isNotBlank() || searchScope == SourceSearchScope.DRIVE)
                IconButton(
                    onClick = onSubmit,
                    enabled = canSubmit,
                    modifier = Modifier.testTag("${tagPrefix}_research_submit_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (canSubmit) RoyalSageGreen else pillBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = if (isGu) "શોધો" else "Submit search",
                            tint = if (canSubmit) Color.White else accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Dual Interactive Dropdown Pills: Web ▾ & Fast Research ▾
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Source Scope Dropdown (Web / Drive)
                Box {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !busy) { scopeMenuOpen = true }
                            .testTag("${tagPrefix}_scope_dropdown_btn"),
                        shape = RoundedCornerShape(50),
                        color = pillBg,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (searchScope == SourceSearchScope.WEB) {
                                    Icons.Filled.Public
                                } else {
                                    Icons.Filled.AddToDrive
                                },
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isGu) searchScope.guTitle else searchScope.enTitle,
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = scopeMenuOpen,
                        onDismissRequest = { scopeMenuOpen = false }
                    ) {
                        SourceSearchScope.entries.forEach { option ->
                            val selected = option == searchScope
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = if (isGu) option.guTitle else option.enTitle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = if (selected) accent else titleCol
                                        )
                                        Text(
                                            text = if (isGu) option.guDesc else option.enDesc,
                                            fontSize = 11.5.sp,
                                            color = mutedCol
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (option == SourceSearchScope.WEB) {
                                            Icons.Filled.Public
                                        } else {
                                            Icons.Filled.AddToDrive
                                        },
                                        contentDescription = null,
                                        tint = accent
                                    )
                                },
                                trailingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, tint = SourcesGold, modifier = Modifier.size(17.dp)) }
                                } else null,
                                onClick = {
                                    scopeMenuOpen = false
                                    onSearchScopeChange(option)
                                },
                                modifier = Modifier.testTag("${tagPrefix}_scope_opt_${option.name.lowercase()}")
                            )
                        }
                    }
                }

                // 2. Research Mode Dropdown (Fast Research / Deep Research)
                Box {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !busy) { modeMenuOpen = true }
                            .testTag("${tagPrefix}_mode_dropdown_btn"),
                        shape = RoundedCornerShape(50),
                        color = pillBg,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (researchMode == ResearchMode.FAST) {
                                    Icons.Filled.RocketLaunch
                                } else {
                                    Icons.Filled.TravelExplore
                                },
                                contentDescription = null,
                                tint = SourcesGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isGu) researchMode.guTitle else researchMode.enTitle,
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = modeMenuOpen,
                        onDismissRequest = { modeMenuOpen = false }
                    ) {
                        ResearchMode.entries.forEach { option ->
                            val selected = option == researchMode
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = if (isGu) option.guTitle else option.enTitle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = if (selected) accent else titleCol
                                        )
                                        Text(
                                            text = if (isGu) option.guDesc else option.enDesc,
                                            fontSize = 11.5.sp,
                                            color = mutedCol
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (option == ResearchMode.FAST) {
                                            Icons.Filled.RocketLaunch
                                        } else {
                                            Icons.Filled.TravelExplore
                                        },
                                        contentDescription = null,
                                        tint = SourcesGold
                                    )
                                },
                                trailingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, tint = SourcesGold, modifier = Modifier.size(17.dp)) }
                                } else null,
                                onClick = {
                                    modeMenuOpen = false
                                    onResearchModeChange(option)
                                },
                                modifier = Modifier.testTag("${tagPrefix}_mode_opt_${option.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Centered NotebookLM Empty State for the Sources tab when no sources are added yet.
 */
@Composable
fun SourcesEmptyStateCard(
    isGu: Boolean,
    dark: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    onAddSourceClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("sources_empty_state_card"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (dark) SourcesDarkSageSurface else SourcesSoftSage,
                border = BorderStroke(1.2.dp, SourcesGold.copy(alpha = 0.7f)),
                modifier = Modifier.size(58.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = if (isGu) "સોર્સ ઉમેરો" else "Add sources",
                fontFamily = NavinAiGujaratiSerifFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = titleCol,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (isGu) {
                    "ફાઈલો, વેબસાઇટ્સ અને વધુ ઉમેરો. ત્યારબાદ આ સોર્સના આધારે પ્રશ્નો પૂછો અથવા સ્ટુડિયોમાં કંઈક નવું બનાવો."
                } else {
                    "Add files, websites, and more. Then ask questions or create something based on these sources."
                },
                fontFamily = NotoSansGujaratiFamily,
                fontSize = 13.sp,
                color = mutedCol,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAddSourceClick)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("empty_add_source_link"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isGu) "સોર્સ ઉમેરો" else "Add a source",
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    textDecoration = TextDecoration.Underline
                )
            }
        }
    }
}

/**
 * NotebookLM-style "+ Add sources" Rounded Modal Bottom Sheet:
 * - Title: "Create Audio and Video Overviews from your documents"
 * - Embedded Search Bar + Web/Drive & Fast/Deep Research Dropdowns
 * - 2-Row 6-Pill Grid:
 *   Row 1: Upload files, Websites / YouTube, Play Books
 *   Row 2: Drive, Textbooks, Copied text
 * - Dashed-border Drop/Upload Zone for PDF, images, docs, audio, and more
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSourcesBottomSheet(
    query: String,
    onQueryChange: (String) -> Unit,
    searchScope: SourceSearchScope,
    onSearchScopeChange: (SourceSearchScope) -> Unit,
    researchMode: ResearchMode,
    onResearchModeChange: (ResearchMode) -> Unit,
    isGu: Boolean,
    busy: Boolean,
    dark: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    onDismiss: () -> Unit,
    onSubmitSearch: () -> Unit,
    onUploadFiles: () -> Unit,
    onWebsitesYouTube: () -> Unit,
    onPlayBooks: () -> Unit,
    onDrive: () -> Unit,
    onTextbooks: () -> Unit,
    onCopiedText: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (dark) Color(0xFF151C18) else HomeCreamBackground
    val dropBg = if (dark) SourcesDarkDropSurface else SourcesLightDropSurface

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = sheetBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp)
                .testTag("add_sources_modal_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isGu) {
                        "તમારા દસ્તાવેજોમાંથી Audio અને Video ઓવરવ્યુ બનાવો"
                    } else {
                        "Create Audio and Video Overviews from your documents"
                    },
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleCol,
                    lineHeight = 24.sp,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("add_sources_modal_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isGu) "બંધ કરો" else "Close",
                        tint = mutedCol
                    )
                }
            }

            SmartNotebookResearchSearchBox(
                query = query,
                onQueryChange = onQueryChange,
                searchScope = searchScope,
                onSearchScopeChange = onSearchScopeChange,
                researchMode = researchMode,
                onResearchModeChange = onResearchModeChange,
                isGu = isGu,
                busy = busy,
                dark = dark,
                cardBg = cardBg,
                borderCol = borderCol,
                accent = accent,
                titleCol = titleCol,
                mutedCol = mutedCol,
                tagPrefix = "modal",
                onSubmit = onSubmitSearch
            )

            // 2-Row Multi-Source Pill Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModalSourceTypePill(
                        icon = Icons.Filled.CloudUpload,
                        label = if (isGu) "ફાઈલો અપલોડ" else "Upload files",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        titleCol = titleCol,
                        modifier = Modifier.weight(1f).testTag("modal_upload_files_btn"),
                        onClick = onUploadFiles
                    )
                    ModalSourceTypePill(
                        icon = Icons.Filled.Language,
                        label = if (isGu) "વેબ / YouTube" else "Websites / YouTube",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        titleCol = titleCol,
                        modifier = Modifier.weight(1f).testTag("modal_websites_youtube_btn"),
                        onClick = onWebsitesYouTube
                    )
                    ModalSourceTypePill(
                        icon = Icons.Filled.AutoStories,
                        label = if (isGu) "Play Books" else "Play Books",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        titleCol = titleCol,
                        modifier = Modifier.weight(1f).testTag("modal_play_books_btn"),
                        onClick = onPlayBooks
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModalSourceTypePill(
                        icon = Icons.Filled.AddToDrive,
                        label = if (isGu) "Drive" else "Drive",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        titleCol = titleCol,
                        modifier = Modifier.weight(1f).testTag("modal_drive_btn"),
                        onClick = onDrive
                    )
                    ModalSourceTypePill(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = if (isGu) "પાઠ્યપુસ્તકો" else "Textbooks",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        titleCol = titleCol,
                        modifier = Modifier.weight(1f).testTag("modal_textbooks_btn"),
                        onClick = onTextbooks
                    )
                    ModalSourceTypePill(
                        icon = Icons.Filled.ContentPaste,
                        label = if (isGu) "કોપી કરેલ લખાણ" else "Copied text",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        titleCol = titleCol,
                        modifier = Modifier.weight(1f).testTag("modal_copied_text_btn"),
                        onClick = onCopiedText
                    )
                }
            }

            // Dashed-border Drop / Upload Zone
            val dashColor = SourcesGold.copy(alpha = 0.75f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(dropBg)
                    .drawBehind {
                        drawRoundRect(
                            color = dashColor,
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                            )
                        )
                    }
                    .clickable(enabled = !busy, onClick = onUploadFiles)
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .testTag("modal_drag_drop_upload_zone"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = if (isGu) {
                            "ફાઈલો અપલોડ કરવા અહીં ટૅપ કરો અથવા ડ્રેગ કરો. સપોર્ટેડ ફાઈલો: pdf, images, docs, audio અને વધુ."
                        } else {
                            "Drag & drop your files to upload. Supported file types: pdf, images, docs, audio, and more."
                        },
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 12.5.sp,
                        color = mutedCol,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ModalSourceTypePill(
    icon: ImageVector,
    label: String,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                fontFamily = NotoSansGujaratiFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleCol,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlayBooksSourceDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onAdd: (bookTitle: String, authorOrLink: String, notes: String) -> Unit
) {
    var bookTitle by remember { mutableStateOf("") }
    var authorOrLink by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "📖 Play Books / પુસ્તક ઉમેરો" else "📖 Add from Play Books",
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bookTitle,
                    onValueChange = { bookTitle = it },
                    label = { Text(if (isGu) "પુસ્તકનું નામ" else "Book Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("play_books_title_input")
                )
                OutlinedTextField(
                    value = authorOrLink,
                    onValueChange = { authorOrLink = it },
                    label = { Text(if (isGu) "લેખક અથવા Play Books લિંક (વૈકલ્પિક)" else "Author or Play Books Link (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isGu) "પુસ્તકના મુખ્ય અંશો / નોંધ પેસ્ટ કરો..." else "Paste book highlights or excerpt...") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth().testTag("play_books_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(bookTitle, authorOrLink, notes) },
                enabled = bookTitle.isNotBlank() && notes.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                modifier = Modifier.testTag("play_books_save_btn")
            ) {
                Text(if (isGu) "ઉમેરો" else "Add Source")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}

@Composable
fun TextbookSourceDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onPickTextbookPdf: () -> Unit,
    onScanPageCamera: () -> Unit,
    onScanPagePhoto: () -> Unit,
    onAddManualChapter: (subjectAndClass: String, chapterTitle: String, chapterText: String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var chapterTitle by remember { mutableStateOf("") }
    var chapterText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "📚 પાઠ્યપુસ્તક (Textbooks) ઉમેરો" else "📚 Add Textbook Source",
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickTextbookPdf,
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onScanPageCamera,
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "કેમેરા" else "Camera", fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onScanPagePhoto,
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "ફોટો" else "Photo", fontSize = 12.sp, maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(if (isGu) "ધોરણ / વિષય (દા.ત. Std 10 વિજ્ઞાન)" else "Class / Subject (e.g., Std 10 Science)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chapterTitle,
                    onValueChange = { chapterTitle = it },
                    label = { Text(if (isGu) "પ્રકરણનું નામ" else "Chapter Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chapterText,
                    onValueChange = { chapterText = it },
                    label = { Text(if (isGu) "પાઠ્યપુસ્તકનું લખાણ / મુદ્દા..." else "Chapter text or key notes...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddManualChapter(subject, chapterTitle, chapterText) },
                enabled = chapterText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
            ) {
                Text(if (isGu) "ઉમેરો" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}

@Composable
fun DriveMatchesPickerDialog(
    query: String,
    matches: List<NotebookSource>,
    isGu: Boolean,
    onImportMatch: (NotebookSource) -> Unit,
    onOpenSystemDrivePicker: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "Google Drive / સાચવેલ દસ્તાવેજો" else "Google Drive & Saved Sources",
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (matches.isEmpty()) {
                    Text(
                        text = if (isGu) {
                            "\"$query\" માટે એપમાં કોઈ જૂનો દસ્તાવેજ મળ્યો નથી. Google Drive / ઉપકરણમાંથી ફાઈલ પસંદ કરવા નીચેનું બટન દબાવો."
                        } else {
                            "No saved notebook source matched \"$query\". Tap below to browse and import directly from Google Drive."
                        },
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        text = if (isGu) "મળેલા દસ્તાવેજો (ઉમેરવા ટૅપ કરો):" else "Matching saved sources (tap to import):",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    matches.forEach { src ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onImportMatch(src) },
                            shape = RoundedCornerShape(12.dp),
                            color = SourcesSoftSage,
                            border = BorderStroke(1.dp, SourcesGold.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${src.type.emoji} ${src.title}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = src.contentText.take(90),
                                    fontSize = 11.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenSystemDrivePicker,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
            ) {
                Icon(Icons.Filled.AddToDrive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isGu) "Drive ફાઈલ ખોલો" else "Browse Drive")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}

@Suppress("DEPRECATION")
@Composable
fun ClipboardVoiceNoteHelperRow(
    isGu: Boolean,
    accent: Color,
    onPasteText: (String) -> Unit,
    onVoiceInput: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = {
                val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                if (clip.isNotEmpty()) onPasteText(clip)
            },
            modifier = Modifier.weight(1f).height(48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (isGu) "ક્લિપબોર્ડ પેસ્ટ" else "Paste Clipboard",
                fontSize = 12.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        OutlinedButton(
            onClick = onVoiceInput,
            modifier = Modifier.weight(1f).height(48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Icon(Icons.Filled.Mic, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (isGu) "વૉઇસ નોટ" else "Voice Dictate",
                fontSize = 12.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
