package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.FlashcardFilter
import com.example.data.FlashcardItem
import com.example.data.FlashcardMastery
import com.example.data.FlashcardsPayload
import com.example.data.QuizPayload
import com.example.data.ReportPayload
import com.example.domain.NavinAiPdfExporter
import com.example.domain.SmartNotebookHelper
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.launch

/**
 * 5. INTERACTIVE FLASHCARDS VIEWER — Filter pills, card counter, See answer flip,
 * soft blue/mint tinted answer view with Explain button, and Prev / × / ? / ✓ / Next controls.
 */
@Composable
internal fun NotebookFlashcardsViewer(
    payload: FlashcardsPayload,
    initialStatuses: Map<String, String>,
    isGu: Boolean,
    dark: Boolean,
    editRequestCounter: Int = 0,
    onStatusesChange: (Map<String, String>, Int) -> Unit,
    onSaveEditedPayload: (FlashcardsPayload) -> Unit = {},
    onExplainCard: (question: String, answer: String, onResult: (Result<String>) -> Unit) -> Unit = { _, _, cb ->
        cb(Result.failure(IllegalStateException("Unavailable")))
    }
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk
    val answerTint = if (dark) Color(0xFF1A2D2A) else Color(0xFFE8F4F2)
    val answerBorder = if (dark) Color(0xFF4C8B7D) else Color(0xFF7CB2A6)

    val cards = payload.cards
    if (cards.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (isGu) "કોઈ ફ્લેશકાર્ડ ઉપલબ્ધ નથી." else "No flashcards available.",
                color = HomeMutedGray
            )
        }
        return
    }

    val statusMap = remember(cards.size) {
        mutableStateMapOf<Int, FlashcardMastery>().apply {
            initialStatuses.forEach { (k, v) ->
                val idx = k.toIntOrNull()
                if (idx != null && idx in cards.indices) {
                    put(idx, FlashcardMastery.fromRaw(v))
                }
            }
        }
    }
    var cardOrder by remember(cards.size) { mutableStateOf(cards.indices.toList()) }
    var activeFilter by remember { mutableStateOf(FlashcardFilter.TODAYS_SET) }
    var position by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var explanationText by remember { mutableStateOf<String?>(null) }
    var explaining by remember { mutableStateOf(false) }
    var cardMenuOpen by remember { mutableStateOf(false) }
    var editingCardIdx by remember { mutableStateOf<Int?>(null) }

    val knowCount = cards.indices.count { statusMap[it] == FlashcardMastery.KNOW }
    val dontKnowCount = cards.indices.count { statusMap[it] == FlashcardMastery.DONT_KNOW }
    val allCount = cards.size

    val filteredIndices = remember(activeFilter, cardOrder, statusMap.toMap()) {
        when (activeFilter) {
            FlashcardFilter.TODAYS_SET -> cardOrder
            FlashcardFilter.ALL -> cardOrder
            FlashcardFilter.DONT_KNOW -> cardOrder.filter {
                val st = statusMap[it]
                st == FlashcardMastery.DONT_KNOW || st == FlashcardMastery.UNSURE
            }
            FlashcardFilter.KNOW -> cardOrder.filter { statusMap[it] == FlashcardMastery.KNOW }
        }
    }

    LaunchedEffect(editRequestCounter) {
        if (editRequestCounter > 0 && filteredIndices.isNotEmpty()) {
            editingCardIdx = filteredIndices[position.coerceIn(0, filteredIndices.lastIndex)]
        }
    }

    fun persistStatuses() {
        val out = buildMap {
            statusMap.forEach { (k, v) ->
                if (v != FlashcardMastery.UNSEEN) put(k.toString(), v.name)
            }
        }
        onStatusesChange(out, cards.size)
    }

    fun markCurrent(status: FlashcardMastery) {
        if (filteredIndices.isEmpty()) return
        val realIdx = filteredIndices[position.coerceIn(0, filteredIndices.lastIndex)]
        statusMap[realIdx] = status
        persistStatuses()
        flipped = false
        explanationText = null
        // Advance nicely inside remaining filtered set
        val nextFiltered = when (activeFilter) {
            FlashcardFilter.DONT_KNOW -> cardOrder.filter {
                val st = statusMap[it]
                st == FlashcardMastery.DONT_KNOW || st == FlashcardMastery.UNSURE
            }
            FlashcardFilter.KNOW -> cardOrder.filter { statusMap[it] == FlashcardMastery.KNOW }
            else -> cardOrder
        }
        if (nextFiltered.isNotEmpty()) {
            position = (position + if (activeFilter == FlashcardFilter.DONT_KNOW || activeFilter == FlashcardFilter.KNOW) 0 else 1)
                .coerceIn(0, nextFiltered.lastIndex)
        } else {
            position = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Filter Pills: Today's set (N), Don't know (X), Know (Y), All (N)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("flashcard_filter_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                FlashcardFilter.TODAYS_SET to allCount,
                FlashcardFilter.DONT_KNOW to dontKnowCount,
                FlashcardFilter.KNOW to knowCount,
                FlashcardFilter.ALL to allCount
            ).forEach { (filter, count) ->
                val selected = activeFilter == filter
                val label = "${if (isGu) filter.guLabel else filter.enLabel} ($count)"
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            activeFilter = filter
                            position = 0
                            flipped = false
                            explanationText = null
                        }
                        .testTag("flashcard_filter_${filter.name.lowercase()}"),
                    shape = RoundedCornerShape(50),
                    color = if (selected) accent else cardBg,
                    border = BorderStroke(1.dp, if (selected) accent else borderCol)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else titleCol,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (filteredIndices.isEmpty()) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isGu) "આ ફિલ્ટરમાં હજી કોઈ કાર્ડ નથી." else "No cards in this filter yet.",
                        fontFamily = NavinAiGujaratiSerifFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleCol,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { activeFilter = FlashcardFilter.ALL; position = 0 },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (isGu) "બધા કાર્ડ જુઓ" else "View All Cards")
                    }
                }
            }
        } else {
            val safePos = position.coerceIn(0, filteredIndices.lastIndex)
            val realIdx = filteredIndices[safePos]
            val card = cards[realIdx]
            val currentStatus = statusMap[realIdx] ?: FlashcardMastery.UNSEEN

            // Main Large Flashcard Area
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable {
                        flipped = !flipped
                        if (!flipped) explanationText = null
                    }
                    .testTag("flashcard_main_card"),
                shape = RoundedCornerShape(24.dp),
                color = if (flipped) answerTint else cardBg,
                border = BorderStroke(
                    width = if (flipped) 1.6.dp else 1.2.dp,
                    color = if (flipped) answerBorder else borderCol
                ),
                shadowElevation = 3.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Card top header: counter `1 / N` + status pill + `⋮` menu
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 6.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${safePos + 1} / ${filteredIndices.size}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.testTag("flashcard_counter")
                            )
                            if (currentStatus != FlashcardMastery.UNSEEN) {
                                val (badgeText, badgeCol) = when (currentStatus) {
                                    FlashcardMastery.KNOW -> (if (isGu) "આવડે છે" else "Know") to accent
                                    FlashcardMastery.DONT_KNOW -> (if (isGu) "આવડતું નથી" else "Don't know") to Color(0xFFB91C1C)
                                    FlashcardMastery.UNSURE -> (if (isGu) "અનિશ્ચિત" else "Unsure") to StudioGold
                                    FlashcardMastery.UNSEEN -> "" to accent
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeCol.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeCol,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { cardMenuOpen = true },
                                modifier = Modifier.testTag("flashcard_card_menu_btn")
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Card menu", tint = accent)
                            }
                            DropdownMenu(
                                expanded = cardMenuOpen,
                                onDismissRequest = { cardMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isGu) "કાર્ડ શફલ કરો" else "Shuffle deck") },
                                    leadingIcon = { Icon(Icons.Filled.Shuffle, contentDescription = null) },
                                    onClick = {
                                        cardMenuOpen = false
                                        cardOrder = cardOrder.shuffled()
                                        position = 0
                                        flipped = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isGu) "પ્રશ્ન/જવાબ કૉપી કરો" else "Copy card") },
                                    leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        cardMenuOpen = false
                                        clipboard.setText(AnnotatedString("Q: ${card.frontQuestion}\nA: ${card.backAnswer}"))
                                        Toast.makeText(context, if (isGu) "કોપી થયું ✓" else "Copied ✓", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isGu) "આ કાર્ડ સંપાદિત કરો" else "Edit card") },
                                    onClick = {
                                        cardMenuOpen = false
                                        editingCardIdx = realIdx
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isGu) "પ્રગતિ રીસેટ કરો" else "Reset progress") },
                                    leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                    onClick = {
                                        cardMenuOpen = false
                                        statusMap.clear()
                                        persistStatuses()
                                        position = 0
                                        flipped = false
                                    }
                                )
                            }
                        }
                    }

                    // Centered Question or Tinted Answer Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (flipped) answerBorder.copy(alpha = 0.2f) else if (dark) Color(0xFF1F2D26) else StudioSoftSage
                        ) {
                            Text(
                                text = if (flipped) {
                                    if (isGu) "જવાબ" else "ANSWER"
                                } else {
                                    if (isGu) "પ્રશ્ન" else "QUESTION"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = if (flipped) card.backAnswer else card.frontQuestion,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontSize = if (flipped) 17.5.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleCol,
                            textAlign = TextAlign.Center,
                            lineHeight = 28.sp
                        )

                        if (flipped) {
                            if (card.hint.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "💡 ${card.hint}",
                                    fontSize = 12.5.sp,
                                    color = HomeMutedGray,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                            OutlinedButton(
                                onClick = {
                                    if (explaining) return@OutlinedButton
                                    explaining = true
                                    onExplainCard(card.frontQuestion, card.backAnswer) { res ->
                                        explaining = false
                                        explanationText = res.getOrElse {
                                            card.hint.ifBlank {
                                                if (isGu) {
                                                    "આ જવાબ મુખ્ય ખ્યાલ પર આધારિત છે: ${card.backAnswer}"
                                                } else {
                                                    "Key concept summary: ${card.backAnswer}"
                                                }
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, accent),
                                modifier = Modifier
                                    .height(44.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("flashcard_explain_btn")
                            ) {
                                if (explaining) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = StudioGold, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "સમજાવો" else "Explain",
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            explanationText?.let { exp ->
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = exp,
                                        fontSize = 13.sp,
                                        color = titleCol,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.height(22.dp))
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { flipped = true }
                                    .testTag("flashcard_see_answer_btn"),
                                shape = RoundedCornerShape(50),
                                color = if (dark) Color(0xFF1F2D26) else StudioSoftSage,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isGu) "જવાબ જુઓ" else "See answer",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action Controls: Previous (`←`), `×` (Don't Know), `?` (Unsure), `✓` (Know highlighted), Next (`→`)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("flashcard_action_controls"),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (safePos > 0) {
                            position = safePos - 1
                            flipped = false
                            explanationText = null
                        }
                    },
                    enabled = safePos > 0,
                    modifier = Modifier.testTag("flashcard_prev_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isGu) "પાછલું" else "Previous",
                        tint = if (safePos > 0) accent else HomeMutedGray.copy(alpha = 0.45f)
                    )
                }

                // × Don't Know
                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable { markCurrent(FlashcardMastery.DONT_KNOW) }
                        .testTag("flashcard_dont_know_btn"),
                    shape = CircleShape,
                    color = cardBg,
                    border = BorderStroke(1.5.dp, Color(0xFFDC2626).copy(alpha = 0.7f)),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isGu) "આવડતું નથી" else "Don't know",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // ? Unsure
                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable { markCurrent(FlashcardMastery.UNSURE) }
                        .testTag("flashcard_unsure_btn"),
                    shape = CircleShape,
                    color = cardBg,
                    border = BorderStroke(1.5.dp, StudioGold),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.QuestionMark,
                            contentDescription = if (isGu) "અનિશ્ચિત" else "Unsure",
                            tint = StudioGold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // ✓ Know (Highlighted Circular Button)
                Surface(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable { markCurrent(FlashcardMastery.KNOW) }
                        .testTag("flashcard_know_btn"),
                    shape = CircleShape,
                    color = accent,
                    border = BorderStroke(2.dp, StudioGold),
                    shadowElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = if (isGu) "આવડે છે" else "Know",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (safePos < filteredIndices.lastIndex) {
                            position = safePos + 1
                            flipped = false
                            explanationText = null
                        }
                    },
                    enabled = safePos < filteredIndices.lastIndex,
                    modifier = Modifier.testTag("flashcard_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = if (isGu) "આગળ" else "Next",
                        tint = if (safePos < filteredIndices.lastIndex) accent else HomeMutedGray.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }

    editingCardIdx?.let { idx ->
        val orig = cards[idx]
        var qDraft by remember(idx) { mutableStateOf(orig.frontQuestion) }
        var aDraft by remember(idx) { mutableStateOf(orig.backAnswer) }
        var hDraft by remember(idx) { mutableStateOf(orig.hint) }
        AlertDialog(
            onDismissRequest = { editingCardIdx = null },
            containerColor = cardBg,
            title = { Text(if (isGu) "ફ્લેશકાર્ડ સંપાદિત કરો" else "Edit Flashcard", fontWeight = FontWeight.Bold, color = accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qDraft, onValueChange = { qDraft = it }, label = { Text(if (isGu) "પ્રશ્ન" else "Question") })
                    OutlinedTextField(value = aDraft, onValueChange = { aDraft = it }, label = { Text(if (isGu) "જવાબ" else "Answer") })
                    OutlinedTextField(value = hDraft, onValueChange = { hDraft = it }, label = { Text(if (isGu) "હિંટ" else "Hint") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedCards = cards.toMutableList().apply {
                            set(idx, FlashcardItem(qDraft.trim().ifBlank { orig.frontQuestion }, aDraft.trim().ifBlank { orig.backAnswer }, hDraft.trim()))
                        }
                        onSaveEditedPayload(payload.copy(cards = updatedCards))
                        editingCardIdx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
                ) { Text(if (isGu) "સેવ કરો" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingCardIdx = null }) { Text(if (isGu) "રદ કરો" else "Cancel") }
            }
        )
    }
}

/**
 * 6. REPORTS / STRUCTURED LESSON VIEWER — Collapsible reading sections (e.g. `Introduction ^`)
 * with bold lead-ins and A4 PDF export.
 */
@Composable
internal fun NotebookReportsViewer(
    payload: ReportPayload,
    language: AppLanguage,
    dark: Boolean,
    editRequestCounter: Int = 0,
    expandAllSignal: Int = 0,
    collapseAllSignal: Int = 0,
    onSaveEditedPayload: (ReportPayload) -> Unit = {}
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    val sections = remember(payload.reportMarkdown, payload.title, isGu) {
        SmartNotebookHelper.parseReportSections(
            markdown = payload.reportMarkdown,
            fallbackHeading = if (isGu) "પરિચય" else "Introduction"
        )
    }
    val expanded = remember(sections.size) {
        mutableStateMapOf<Int, Boolean>().apply {
            sections.indices.forEach { put(it, true) }
        }
    }
    var showEditDialog by remember { mutableStateOf(false) }

    LaunchedEffect(editRequestCounter) { if (editRequestCounter > 0) showEditDialog = true }
    LaunchedEffect(expandAllSignal) { if (expandAllSignal > 0) sections.indices.forEach { expanded[it] = true } }
    LaunchedEffect(collapseAllSignal) { if (collapseAllSignal > 0) sections.indices.forEach { expanded[it] = false } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Title Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = payload.title,
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = accent
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) "${sections.size} વિભાગો • વાંચવા માટે ટૅપ કરો" else "${sections.size} sections • Tap headings to collapse",
                        fontSize = 12.sp,
                        color = HomeMutedGray
                    )
                    Row {
                        IconButton(onClick = { sections.indices.forEach { expanded[it] = true } }) {
                            Icon(Icons.Filled.UnfoldMore, contentDescription = "Expand all", tint = accent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { sections.indices.forEach { expanded[it] = false } }) {
                            Icon(Icons.Filled.UnfoldLess, contentDescription = "Collapse all", tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Collapsible Sections
        sections.forEachIndexed { idx, section ->
            val isOpen = expanded[idx] ?: true
            val arrowRot by animateFloatAsState(if (isOpen) 180f else 0f, label = "section_chevron_$idx")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_section_$idx"),
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, if (isOpen) accent.copy(alpha = 0.4f) else borderCol)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded[idx] = !isOpen }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("report_section_header_$idx"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = section.heading,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = titleCol,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = if (isOpen) "Collapse" else "Expand",
                            tint = accent,
                            modifier = Modifier.rotate(arrowRot)
                        )
                    }
                    AnimatedVisibility(visible = isOpen) {
                        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                            HorizontalDivider(color = borderCol, modifier = Modifier.padding(bottom = 10.dp))
                            NavinAiEditorialDocument(
                                markdown = section.bodyMarkdown,
                                isDark = dark
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                scope.launch {
                    val res = NavinAiPdfExporter.exportAiResponseToPdf(
                        context = context,
                        documentTitle = payload.title,
                        markdownText = payload.reportMarkdown,
                        language = language,
                        shareImmediately = true
                    )
                    if (res.isFailure) {
                        Toast.makeText(
                            context,
                            if (isGu) "PDF એક્સપોર્ટ નિષ્ફળ ગયું." else "PDF export failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("report_export_pdf_btn")
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isGu) "A4 PDF એક્સપોર્ટ & શેર" else "Export & Share A4 PDF", fontWeight = FontWeight.Bold)
        }
    }

    if (showEditDialog) {
        var titleDraft by remember { mutableStateOf(payload.title) }
        var mdDraft by remember { mutableStateOf(payload.reportMarkdown) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = cardBg,
            title = { Text(if (isGu) "રિપોર્ટ સંપાદિત કરો" else "Edit Report", fontWeight = FontWeight.Bold, color = accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleDraft, onValueChange = { titleDraft = it }, label = { Text(if (isGu) "શીર્ષક" else "Title") })
                    OutlinedTextField(
                        value = mdDraft,
                        onValueChange = { mdDraft = it },
                        label = { Text("Markdown") },
                        minLines = 5,
                        maxLines = 10
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveEditedPayload(ReportPayload(titleDraft.trim().ifBlank { payload.title }, mdDraft))
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
                ) { Text(if (isGu) "સેવ કરો" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(if (isGu) "રદ કરો" else "Cancel") }
            }
        )
    }
}

/**
 * 7. INTERACTIVE QUIZ VIEWER — Counter (`1 / N`), `⋮` menu, 4 tappable MCQ option cards (`A.`-`D.`),
 * instant answer feedback + fixed prominent `Next` pill button at the bottom.
 */
@Composable
internal fun NotebookQuizViewer(
    payload: QuizPayload,
    initialSelections: Map<String, Int>,
    isGu: Boolean,
    dark: Boolean,
    onQuizProgressChange: (selections: Map<String, Int>, score: Int, totalCount: Int) -> Unit
) {
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    val questions = payload.questions
    if (questions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (isGu) "કોઈ પ્રશ્ન ઉપલબ્ધ નથી." else "No quiz questions available.", color = HomeMutedGray)
        }
        return
    }

    var qIdx by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember(questions.size) {
        mutableStateMapOf<Int, Int>().apply {
            initialSelections.forEach { (k, v) ->
                val i = k.toIntOrNull()
                if (i != null && i in questions.indices && v >= 0) put(i, v)
            }
        }
    }
    var showScorecard by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    fun persistProgress() {
        val out = selectedAnswers.entries.associate { (k, v) -> k.toString() to v }
        val score = questions.indices.count { i -> selectedAnswers[i] == questions[i].correctIndex }
        onQuizProgressChange(out, score, questions.size)
    }

    val liveScore = questions.indices.count { i -> selectedAnswers[i] == questions[i].correctIndex }

    if (showScorecard) {
        val pct = (liveScore * 100) / questions.size
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.5.dp, StudioGold)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$pct%", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        text = if (isGu) "ક્વિઝ પૂર્ણ થઈ!" else "Quiz Completed!",
                        fontFamily = NavinAiGujaratiSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = accent
                    )
                    Text(
                        text = if (isGu) "સ્કોર: $liveScore / ${questions.size} સાચા જવાબ"
                        else "Score: $liveScore / ${questions.size} correct",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleCol,
                        modifier = Modifier.testTag("quiz_scorecard_text")
                    )
                    Button(
                        onClick = {
                            selectedAnswers.clear()
                            qIdx = 0
                            showScorecard = false
                            persistProgress()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "ફરી પ્રયાસ કરો" else "Retry Quiz", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    val current = questions[qIdx]
    val picked = selectedAnswers[qIdx]

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Counter Row: `1 / N`, Score pill, `⋮` menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${qIdx + 1} / ${questions.size}",
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("quiz_counter")
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (dark) Color(0xFF1F2D26) else StudioSoftSage,
                        border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = if (isGu) "સ્કોર: $liveScore" else "Score: $liveScore",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("quiz_menu_btn")) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Quiz menu", tint = accent)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isGu) "સ્કોરકાર્ડ જુઓ" else "View scorecard") },
                                onClick = { menuOpen = false; showScorecard = true }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isGu) "ક્વિઝ ફરી શરૂ કરો" else "Restart quiz") },
                                onClick = {
                                    menuOpen = false
                                    selectedAnswers.clear()
                                    qIdx = 0
                                    persistProgress()
                                }
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (qIdx + 1).toFloat() / questions.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = if (dark) Color(0xFF1F2D26) else StudioSoftSage
            )

            // Question Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderCol)
            ) {
                Text(
                    text = current.question,
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.5.sp,
                    color = titleCol,
                    lineHeight = 26.sp,
                    modifier = Modifier.padding(18.dp)
                )
            }

            // 4 Tappable MCQ Option Cards (A. B. C. D.)
            current.options.forEachIndexed { optIdx, optText ->
                val answered = picked != null
                val isCorrect = optIdx == current.correctIndex
                val isPicked = optIdx == picked
                val optBg = when {
                    !answered -> cardBg
                    isCorrect -> if (dark) Color(0xFF1B3A26) else Color(0xFFDCFCE7)
                    isPicked -> if (dark) Color(0xFF3E1D1D) else Color(0xFFFEE2E2)
                    else -> cardBg
                }
                val optBorder = when {
                    !answered -> borderCol
                    isCorrect -> Color(0xFF15803D)
                    isPicked -> Color(0xFFDC2626)
                    else -> borderCol
                }
                val badgeBg = when {
                    !answered -> if (dark) Color(0xFF1F2D26) else StudioSoftSage
                    isCorrect -> Color(0xFF15803D)
                    isPicked -> Color(0xFFDC2626)
                    else -> if (dark) Color(0xFF1F2D26) else StudioSoftSage
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !answered) {
                            selectedAnswers[qIdx] = optIdx
                            persistProgress()
                        }
                        .testTag("quiz_option_$optIdx"),
                    shape = RoundedCornerShape(14.dp),
                    color = optBg,
                    border = BorderStroke(if (isPicked || (answered && isCorrect)) 1.6.dp else 1.dp, optBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${('A' + optIdx)}",
                                fontWeight = FontWeight.Bold,
                                color = if (answered && (isCorrect || isPicked)) Color.White else accent,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = optText,
                            fontSize = 14.5.sp,
                            color = titleCol,
                            lineHeight = 20.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (answered && isCorrect) {
                            Icon(Icons.Filled.Check, contentDescription = "Correct", tint = Color(0xFF15803D), modifier = Modifier.size(18.dp))
                        } else if (answered && isPicked) {
                            Icon(Icons.Filled.Close, contentDescription = "Incorrect", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (picked != null && current.explanation.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (dark) Color(0xFF1F2D26) else StudioSoftSage,
                    border = BorderStroke(1.dp, StudioGold)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (picked == current.correctIndex) {
                                if (isGu) "સાચો જવાબ ✓" else "Correct! ✓"
                            } else {
                                if (isGu) "સમજૂતી:" else "Explanation:"
                            },
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(text = current.explanation, fontSize = 13.sp, color = titleCol, lineHeight = 19.sp)
                    }
                }
            }
        }

        // Fixed Prominent Next Pill Button at Bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (qIdx > 0) {
                OutlinedButton(
                    onClick = { qIdx -= 1 },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isGu) "પાછલો" else "Prev")
                }
            }
            Button(
                onClick = {
                    if (qIdx < questions.lastIndex) qIdx += 1 else showScorecard = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quiz_next_btn")
            ) {
                Text(
                    text = if (qIdx < questions.lastIndex) {
                        if (isGu) "આગળ (Next)" else "Next"
                    } else {
                        if (isGu) "સ્કોરકાર્ડ જુઓ" else "View Scorecard"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
