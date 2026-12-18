package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.SiblingEntry
import com.example.domain.ContactAndExportHelpers
import com.example.domain.CurrentLocationHelper
import com.example.domain.CurrentLocationResult
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCardWhite
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.MutedSlateInk
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.ui.theme.homeHeritageFontFamily
import kotlinx.coroutines.launch

/**
 * Compact 2-line dual-mode family relationship card:
 * - Line 1: Relationship label on the left + sleek 32dp segmented toggle (`યાદીમાંથી` | `મેન્યુઅલી`) on the right.
 * - Line 2: Searchable family-tree selector (`વંશવૃક્ષમાંથી પસંદ કરો... શોધો ▾`) OR clean single-line name input.
 */
@Composable
fun DualRelationshipField(
    label: String,
    selectedMemberId: String,
    manualName: String,
    members: List<FamilyMember>,
    language: AppLanguage,
    testTagPrefix: String,
    onSelectMember: (memberId: String, resolvedName: String) -> Unit,
    onManualNameChange: (String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val uiFont = homeHeritageFontFamily(isGu)

    var isManualMode by remember(selectedMemberId, manualName) {
        mutableStateOf(selectedMemberId.isBlank() && manualName.isNotBlank())
    }
    var showSearchPicker by remember { mutableStateOf(false) }

    val selectedMember = remember(selectedMemberId, members) {
        members.firstOrNull { it.id == selectedMemberId }
    }

    val cardBg = if (isDark) HomeCardDarkSurface else HomeCardWhite
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else HomeCardBorder
    val titleColor = if (isDark) MaterialTheme.colorScheme.onSurface else DeepInk
    val mutedColor = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else HomeMutedGray
    val accentText = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val segmentTrackBg = if (isDark) Color(0xFF2B322E) else Color(0xFFF1F5F2)
    val segmentTrackBorder = if (isDark) Color(0xFF3E4A43) else Color(0xFFD8E3DC)
    val unselectedSegText = if (isDark) Color(0xFFCBD5E1) else MutedSlateInk

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.5.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Line 1: Relationship Label + Compact 32dp Single-Line Segmented Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 13.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.15.sp,
                        color = titleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )

                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = segmentTrackBg,
                    border = BorderStroke(1.dp, segmentTrackBorder),
                    tonalElevation = 0.dp,
                    modifier = Modifier.height(32.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (!isManualMode) RoyalSageGreen else Color.Transparent)
                                .clickable { isManualMode = false }
                                .padding(horizontal = 8.dp)
                                .testTag("${testTagPrefix}_mode_select"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "યાદીમાંથી" else "From List",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = if (!isManualMode) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (!isManualMode) Color.White else unselectedSegText
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isManualMode) RoyalSageGreen else Color.Transparent)
                                .clickable { isManualMode = true }
                                .padding(horizontal = 8.dp)
                                .testTag("${testTagPrefix}_mode_manual"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "મેન્યુઅલી" else "Manual",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = if (isManualMode) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isManualMode) Color.White else unselectedSegText
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Line 2: Compact Searchable Family-Tree Selector OR Clean Manual Name Input
            if (!isManualMode) {
                Surface(
                    onClick = { showSearchPicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_open_picker"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) Color(0xFF191E1B) else Color(0xFFFAFAFA),
                    border = BorderStroke(
                        1.dp,
                        if (selectedMember != null) accentText.copy(alpha = 0.65f) else cardBorder
                    ),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = selectedMember?.displayName(language)
                                ?: if (isGu) "વંશવૃક્ષમાંથી પસંદ કરો..." else "Select from family tree...",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                lineHeight = 17.5.sp,
                                fontWeight = if (selectedMember != null) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selectedMember != null) titleColor else mutedColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedMemberId.isNotBlank()) {
                            IconButton(
                                onClick = { onSelectMember("", "") }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = if (isGu) "દૂર કરો" else "Clear",
                                    tint = mutedColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isGu) "શોધો ▾" else "Find ▾",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentText
                            ),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = manualName,
                    onValueChange = { typed ->
                        if (selectedMemberId.isNotBlank()) {
                            onSelectMember("", typed)
                        }
                        onManualNameChange(typed)
                    },
                    placeholder = {
                        Text(
                            text = if (isGu) "નામ લખો..." else "Enter name...",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                color = mutedColor
                            ),
                            maxLines = 1
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 13.5.sp,
                        color = titleColor
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentText,
                        unfocusedBorderColor = cardBorder,
                        focusedContainerColor = if (isDark) Color(0xFF191E1B) else Color.White,
                        unfocusedContainerColor = if (isDark) Color(0xFF191E1B) else Color(0xFFFAFAFA),
                        cursorColor = accentText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_manual_input")
                )
            }
        }
    }

    if (showSearchPicker) {
        SearchableMemberPickerDialog(
            title = label,
            members = members,
            language = language,
            onDismiss = { showSearchPicker = false },
            onSelect = { member ->
                showSearchPicker = false
                if (member == null) {
                    onSelectMember("", "")
                } else {
                    onSelectMember(member.id, member.displayName(language))
                }
            },
            onSwitchToManual = { initialQuery ->
                showSearchPicker = false
                isManualMode = true
                if (initialQuery.isNotBlank()) {
                    onSelectMember("", initialQuery)
                    onManualNameChange(initialQuery)
                }
            }
        )
    }
}

/**
 * Unified "ભાઈ / બહેન (Siblings)" card replacing the 4 separate sibling cards.
 * Supports unlimited sibling entries with clean 2x2 non-truncated relation chips,
 * independent Tree / Manual mode toggles, searchable family-tree picker, and remove action.
 */
@Composable
fun UnifiedSiblingsCard(
    siblings: List<SiblingEntry>,
    members: List<FamilyMember>,
    language: AppLanguage,
    onSiblingsChange: (List<SiblingEntry>) -> Unit,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val uiFont = homeHeritageFontFamily(isGu)

    val cardBg = if (isDark) HomeCardDarkSurface else HomeCardWhite
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else HomeCardBorder
    val innerRowBg = if (isDark) Color(0xFF191E1B) else Color(0xFFFDFBF7)
    val titleColor = if (isDark) MaterialTheme.colorScheme.onSurface else DeepInk
    val mutedColor = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else HomeMutedGray
    val accentText = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val goldAccent = Color(0xFFC5A059)
    val segmentTrackBg = if (isDark) Color(0xFF2B322E) else Color(0xFFF1F5F2)
    val segmentTrackBorder = if (isDark) Color(0xFF3E4A43) else Color(0xFFD8E3DC)
    val unselectedSegText = if (isDark) Color(0xFFCBD5E1) else MutedSlateInk

    var activePickerIndex by remember { mutableStateOf<Int?>(null) }

    fun updateAt(index: Int, transform: (SiblingEntry) -> SiblingEntry) {
        if (index !in siblings.indices) return
        val updated = siblings.mapIndexed { i, entry ->
            if (i == index) transform(entry).copy(orderIndex = i) else entry.copy(orderIndex = i)
        }
        onSiblingsChange(updated)
    }

    fun removeAt(index: Int) {
        if (index !in siblings.indices) return
        val updated = siblings.filterIndexed { i, _ -> i != index }
            .mapIndexed { i, entry -> entry.copy(orderIndex = i) }
        onSiblingsChange(updated)
    }

    fun addSiblingRow() {
        val nextRel = when {
            siblings.none { it.relation == SiblingEntry.RELATION_ELDER_BROTHER } -> SiblingEntry.RELATION_ELDER_BROTHER
            siblings.none { it.relation == SiblingEntry.RELATION_YOUNGER_BROTHER } -> SiblingEntry.RELATION_YOUNGER_BROTHER
            siblings.none { it.relation == SiblingEntry.RELATION_ELDER_SISTER } -> SiblingEntry.RELATION_ELDER_SISTER
            else -> SiblingEntry.RELATION_YOUNGER_SISTER
        }
        val nextList = siblings.mapIndexed { i, entry -> entry.copy(orderIndex = i) } + SiblingEntry(
            relation = nextRel,
            mode = SiblingEntry.MODE_TREE,
            memberId = "",
            name = "",
            orderIndex = siblings.size
        )
        onSiblingsChange(nextList)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("unified_siblings_card"),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.2.dp, accentText.copy(alpha = 0.45f)),
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.5.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PeopleOutline,
                        contentDescription = null,
                        tint = accentText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isGu) "ભાઈ / બહેન (Siblings)" else "Brothers & Sisters (Siblings)",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val filledCount = siblings.count { it.hasContent() }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = goldAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (isGu) "$filledCount ઉમેરેલ" else "$filledCount added",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) goldAccent else Color(0xFF7A5611)
                        ),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            if (siblings.isEmpty()) {
                Text(
                    text = if (isGu) {
                        "ભાઈ અથવા બહેન ઉમેરવા નીચે '+ બીજા ભાઈ / બહેન ઉમેરો' પર ટૅપ કરો."
                    } else {
                        "Tap '+ Add Another Sibling' below to add brothers or sisters."
                    },
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 12.5.sp,
                        color = mutedColor
                    ),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                siblings.forEachIndexed { index, entry ->
                    val isManualMode = entry.mode == SiblingEntry.MODE_MANUAL
                    val selectedMember = remember(entry.memberId, members) {
                        entry.memberId.takeIf { it.isNotBlank() }?.let { id ->
                            members.firstOrNull { it.id == id }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sibling_row_$index"),
                        shape = RoundedCornerShape(12.dp),
                        color = innerRowBg,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Top row: Number Pill + Mode Toggle + Remove button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accentText.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "#${index + 1}",
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentText
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = segmentTrackBg,
                                    border = BorderStroke(1.dp, segmentTrackBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(if (!isManualMode) RoyalSageGreen else Color.Transparent)
                                                .clickable {
                                                    updateAt(index) { cur ->
                                                        cur.copy(mode = SiblingEntry.MODE_TREE)
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                                .testTag("sibling_row_${index}_mode_select"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isGu) "યાદીમાંથી" else "From Tree",
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (!isManualMode) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (!isManualMode) Color.White else unselectedSegText
                                                ),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(if (isManualMode) RoyalSageGreen else Color.Transparent)
                                                .clickable {
                                                    updateAt(index) { cur ->
                                                        cur.copy(
                                                            mode = SiblingEntry.MODE_MANUAL,
                                                            memberId = ""
                                                        )
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                                .testTag("sibling_row_${index}_mode_manual"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isGu) "મેન્યુઅલી" else "Manual",
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isManualMode) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (isManualMode) Color.White else unselectedSegText
                                                ),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { removeAt(index) },
                                    modifier = Modifier.testTag("sibling_row_${index}_remove")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = if (isGu) "આ ભાઈ/બહેન દૂર કરો" else "Remove sibling",
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // 2x2 Relation Chips — full single-line labels with zero truncation
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val row1 = listOf(
                                    SiblingEntry.RELATION_ELDER_BROTHER to (if (isGu) "મોટો ભાઈ" else "Elder Brother"),
                                    SiblingEntry.RELATION_YOUNGER_BROTHER to (if (isGu) "નાનો ભાઈ" else "Younger Brother")
                                )
                                val row2 = listOf(
                                    SiblingEntry.RELATION_ELDER_SISTER to (if (isGu) "મોટી બહેન" else "Elder Sister"),
                                    SiblingEntry.RELATION_YOUNGER_SISTER to (if (isGu) "નાની બહેન" else "Younger Sister")
                                )
                                listOf(row1, row2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        pair.forEach { (relKey, relLabel) ->
                                            val isSelected = entry.relation == relKey
                                            Surface(
                                                onClick = {
                                                    updateAt(index) { cur -> cur.copy(relation = relKey) }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("sibling_row_${index}_rel_$relKey"),
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (isSelected) RoyalSageGreen else segmentTrackBg,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelected) RoyalSageGreen else segmentTrackBorder
                                                ),
                                                tonalElevation = 0.dp
                                            ) {
                                                Text(
                                                    text = relLabel,
                                                    style = TextStyle(
                                                        fontFamily = uiFont,
                                                        fontSize = 12.sp,
                                                        lineHeight = 16.sp,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (isSelected) Color.White else unselectedSegText
                                                    ),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 6.dp, vertical = 9.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Input Field: Tree Search Picker OR Manual Name
                            if (!isManualMode) {
                                val displayLabel = selectedMember?.displayName(language)
                                    ?: entry.name.takeIf { it.isNotBlank() }
                                Surface(
                                    onClick = { activePickerIndex = index },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("sibling_row_${index}_open_picker"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDark) Color(0xFF141815) else Color.White,
                                    border = BorderStroke(
                                        1.dp,
                                        if (displayLabel != null) accentText.copy(alpha = 0.65f) else cardBorder
                                    ),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = displayLabel
                                                ?: if (isGu) "વંશવૃક્ષમાંથી પસંદ કરો..." else "Select from family tree...",
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 13.sp,
                                                fontWeight = if (displayLabel != null) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (displayLabel != null) titleColor else mutedColor
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (isGu) "શોધો ▾" else "Find ▾",
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentText
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = entry.name,
                                    onValueChange = { typed ->
                                        updateAt(index) { cur ->
                                            cur.copy(
                                                mode = SiblingEntry.MODE_MANUAL,
                                                memberId = "",
                                                name = typed
                                            )
                                        }
                                    },
                                    placeholder = {
                                        Text(
                                            text = if (isGu) "ભાઈ / બહેનનું નામ લખો..." else "Enter sibling name...",
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 13.sp,
                                                color = mutedColor
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 13.5.sp,
                                        color = titleColor
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accentText,
                                        unfocusedBorderColor = cardBorder,
                                        focusedContainerColor = if (isDark) Color(0xFF141815) else Color.White,
                                        unfocusedContainerColor = if (isDark) Color(0xFF141815) else Color.White,
                                        cursorColor = accentText
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sibling_row_${index}_manual_input")
                                )
                            }
                        }
                    }
                }
            }

            // Prominent bottom button to add another sibling dynamically
            OutlinedButton(
                onClick = { addSiblingRow() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("add_another_sibling_button"),
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.2.dp, accentText.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = accentText.copy(alpha = 0.08f),
                    contentColor = accentText
                )
            ) {
                Text(
                    text = if (isGu) "+ બીજા ભાઈ / બહેન ઉમેરો" else "+ Add Another Sibling",
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    val pickerIdx = activePickerIndex
    if (pickerIdx != null && pickerIdx in siblings.indices) {
        val currentRow = siblings[pickerIdx]
        val pickerTitle = when (currentRow.relation) {
            SiblingEntry.RELATION_ELDER_BROTHER -> if (isGu) "મોટો ભાઈ પસંદ કરો" else "Select Elder Brother"
            SiblingEntry.RELATION_YOUNGER_BROTHER -> if (isGu) "નાનો ભાઈ પસંદ કરો" else "Select Younger Brother"
            SiblingEntry.RELATION_ELDER_SISTER -> if (isGu) "મોટી બહેન પસંદ કરો" else "Select Elder Sister"
            SiblingEntry.RELATION_YOUNGER_SISTER -> if (isGu) "નાની બહેન પસંદ કરો" else "Select Younger Sister"
            else -> if (isGu) "ભાઈ / બહેન પસંદ કરો" else "Select Sibling"
        }
        SearchableMemberPickerDialog(
            title = pickerTitle,
            members = members,
            language = language,
            onDismiss = { activePickerIndex = null },
            onSelect = { member ->
                activePickerIndex = null
                updateAt(pickerIdx) { cur ->
                    if (member == null) {
                        cur.copy(memberId = "", name = "")
                    } else {
                        cur.copy(
                            mode = SiblingEntry.MODE_TREE,
                            memberId = member.id,
                            name = member.displayName(language)
                        )
                    }
                }
            },
            onSwitchToManual = { initialQuery ->
                activePickerIndex = null
                updateAt(pickerIdx) { cur ->
                    cur.copy(
                        mode = SiblingEntry.MODE_MANUAL,
                        memberId = "",
                        name = initialQuery.ifBlank { cur.name }
                    )
                }
            }
        )
    }
}

@Composable
internal fun SearchableMemberPickerDialog(
    title: String,
    members: List<FamilyMember>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSelect: (FamilyMember?) -> Unit,
    onSwitchToManual: (String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var query by remember { mutableStateOf("") }

    val filtered = remember(query, members) {
        val q = query.trim().lowercase()
        if (q.isBlank()) {
            members
        } else {
            members.filter { m ->
                m.fullName.lowercase().contains(q) ||
                    m.gujaratiName.lowercase().contains(q) ||
                    m.village.lowercase().contains(q) ||
                    m.branchName.lowercase().contains(q) ||
                    m.phone.contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    label = { Text(if (isGu) "નામ અથવા ગામથી શોધો" else "Search by name or village") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(null) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = if (isGu) "— કોઈ પસંદ નહીં —" else "— None —",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = if (isGu) {
                                    "કોઈ સભ્ય મળ્યો નથી. તમે નીચેથી મેન્યુઅલી નામ લખી શકો છો."
                                } else {
                                    "No matching member found. You can type their name manually below."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    } else {
                        items(filtered.take(40), key = { it.id }) { m ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(m) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = m.displayName(language),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = buildString {
                                            append(m.branchName)
                                            append(" • ")
                                            append(if (isGu) "પેઢી ${m.generation}" else "Gen ${m.generation}")
                                            if (m.village.isNotBlank()) append(" • ${m.village}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onSwitchToManual(query.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGu) "અથવા મેન્યુઅલી નામ લખો" else "Or Type Name Manually")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "બંધ કરો" else "Close")
            }
        }
    )
}

/**
 * Current Location field with prominent location pin icon (📍), manual typing support,
 * AND a "મેપ પરથી પસંદ કરો" (Set via Map / Current GPS) picker button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CurrentLocationMapField(
    value: String,
    onValueChange: (String) -> Unit,
    language: AppLanguage,
    testTagPrefix: String = "member_current_location",
    onAddressResolved: (taluka: String, district: String, state: String, country: String, pinCode: String) -> Unit = { _, _, _, _, _ -> }
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showMapPickerDialog by remember { mutableStateOf(false) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }
    var isGpsError by remember { mutableStateOf(false) }

    fun triggerGpsFetch() {
        isFetchingGps = true
        isGpsError = false
        gpsStatusMessage = if (isGu) "હાલનું GPS સ્થળ મેળવાઈ રહ્યું છે..." else "Fetching current GPS location..."
        scope.launch {
            when (val res = CurrentLocationHelper.fetchCurrentLocation(context)) {
                is CurrentLocationResult.Success -> {
                    onValueChange(res.displayAddress)
                    onAddressResolved(res.taluka, res.district, res.state, res.country, res.pinCode)
                    isGpsError = false
                    gpsStatusMessage = if (isGu) {
                        "✅ હાલનું સ્થળ સેટ થયું: ${res.displayAddress}"
                    } else {
                        "✅ Current location set: ${res.displayAddress}"
                    }
                }
                is CurrentLocationResult.Error -> {
                    isGpsError = true
                    gpsStatusMessage = if (isGu) res.gujaratiMessage else res.englishMessage
                }
            }
            isFetchingGps = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerGpsFetch()
        } else {
            isGpsError = true
            gpsStatusMessage = if (isGu) {
                "લોકેશન પરમિશન મળી નથી. તમે ઉપર મેન્યુઅલી સ્થળ લખી શકો છો."
            } else {
                "Location permission denied. You can still type your location manually."
            }
        }
    }

    fun requestGpsLocation() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            triggerGpsFetch()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val isDarkLoc = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val sageAccentLoc = if (isDarkLoc) RoyalSageGreenDarkAccent else RoyalSageGreen

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                gpsStatusMessage = null
            },
            label = {
                Text(if (isGu) "હાલનું સ્થળ (Current Location)" else "Current Location")
            },
            placeholder = {
                Text(if (isGu) "દા.ત. અમદાવાદ, પાલનપુર અથવા મેપ પરથી પસંદ કરો" else "e.g. Ahmedabad, Palanpur or set via Map")
            },
            leadingIcon = {
                MapPinIcon(tint = LocationPinAccentColor, size = 20.dp)
            },
            trailingIcon = {
                IconButton(
                    onClick = { showMapPickerDialog = true },
                    modifier = Modifier.testTag("${testTagPrefix}_map_icon_btn")
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = if (isGu) "મેપ / GPS સ્થળ" else "Set via Map / GPS",
                            tint = sageAccentLoc
                        )
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_input")
        )

        OutlinedButton(
            onClick = { showMapPickerDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("${testTagPrefix}_map_picker_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, sageAccentLoc.copy(alpha = 0.65f))
        ) {
            MapPinIcon(tint = sageAccentLoc, size = 18.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isGu) "મેપ પરથી પસંદ કરો / GPS સ્થળ" else "Set via Map / Current GPS",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = sageAccentLoc
            )
        }

        gpsStatusMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall,
                color = if (isGpsError) MaterialTheme.colorScheme.error else Color(0xFF1B5E20),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    if (showMapPickerDialog) {
        val quickLocations = remember(isGu) {
            if (isGu) {
                listOf("રાણેસરી", "પાલનપુર", "ડીસા", "મહેસાણા", "અમદાવાદ", "ગાંધીનગર", "સુરત", "વડોદરા", "મુંબઈ")
            } else {
                listOf("Ranesari", "Palanpur", "Deesa", "Mehsana", "Ahmedabad", "Gandhinagar", "Surat", "Vadodara", "Mumbai")
            }
        }
        var draftLoc by remember(value) { mutableStateOf(value) }

        AlertDialog(
            onDismissRequest = { showMapPickerDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MapPinIcon(tint = sageAccentLoc, size = 22.dp)
                    Text(
                        text = if (isGu) "હાલનું સ્થળ પસંદ કરો" else "Set Current Location",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { requestGpsLocation() },
                        enabled = !isFetchingGps,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("${testTagPrefix}_fetch_gps_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalSageGreen,
                            contentColor = Color.White
                        )
                    ) {
                        if (isFetchingGps) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isGu) "મારું હાલનું GPS સ્થળ મેળવો" else "Fetch My Current GPS Location",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val q = draftLoc.trim().ifBlank { "Gujarat, India" }
                            val mapsUrl = "https://www.google.com/maps/search/?api=1&query=${Uri.encode(q)}"
                            ContactAndExportHelpers.openExternalWebUrl(context, mapsUrl)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isGu) "Google Maps માં સ્થળ જુઓ" else "Open in Google Maps")
                    }

                    OutlinedTextField(
                        value = draftLoc,
                        onValueChange = { draftLoc = it },
                        label = { Text(if (isGu) "સ્થળ / સરનામું" else "Location / Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = if (isGu) "ઝડપી પસંદગી:" else "Quick Select:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickLocations.forEach { cityOption ->
                            AssistChip(
                                onClick = { draftLoc = cityOption },
                                label = { Text(cityOption) }
                            )
                        }
                    }

                    gpsStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isGpsError) MaterialTheme.colorScheme.error else Color(0xFF1B5E20)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onValueChange(draftLoc.trim())
                        showMapPickerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalSageGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isGu) "સ્થળ સેટ કરો" else "Set Location", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMapPickerDialog = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}
