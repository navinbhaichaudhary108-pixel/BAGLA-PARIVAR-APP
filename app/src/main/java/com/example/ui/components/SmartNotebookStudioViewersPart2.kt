package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.ComicsPayload
import com.example.data.FlashcardsPayload
import com.example.data.InfographicPayload
import com.example.data.QuizPayload
import com.example.data.ReportPayload
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.NavinAiPdfExporter
import com.example.domain.SmartNotebookExportHelper
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.RoyalSageGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// 5. FLASHCARDS — Interactive Tap-to-Flip Study Cards with Progress Tracking
@Composable
internal fun FlashcardsViewer(
    payload: FlashcardsPayload,
    isGu: Boolean,
    initialMasteredCount: Int = 0,
    onProgressUpdate: (completedCount: Int, totalCount: Int) -> Unit = { _, _ -> }
) {
    val cards = payload.cards
    if (cards.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (isGu) "કોઈ ફ્લેશકાર્ડ ઉપલબ્ધ નથી." else "No flashcards available.")
        }
        return
    }
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    val knownSet = remember(cards.size) {
        mutableStateMapOf<Int, Boolean>().apply {
            val preload = initialMasteredCount.coerceIn(0, cards.size)
            for (i in 0 until preload) put(i, true)
        }
    }

    val card = cards[index]
    val knownCount = knownSet.values.count { it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Progress Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isGu) "કાર્ડ ${index + 1} / ${cards.size}" else "Card ${index + 1} / ${cards.size}",
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen,
                fontSize = 13.5.sp
            )
            Text(
                text = if (isGu) "આવડી ગયા: $knownCount / ${cards.size}" else "Mastered: $knownCount / ${cards.size}",
                fontWeight = FontWeight.SemiBold,
                color = StudioGold,
                fontSize = 12.5.sp
            )
        }
        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / cards.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
            color = RoyalSageGreen,
            trackColor = StudioSoftSage
        )

        // Tap-to-Flip Card Surface
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { flipped = !flipped },
            shape = RoundedCornerShape(20.dp),
            color = if (flipped) RoyalSageGreen else Color.White,
            border = BorderStroke(1.5.dp, if (flipped) StudioGold else StudioBorderLight),
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (flipped) StudioGold.copy(alpha = 0.22f) else StudioSoftSage
                ) {
                    Text(
                        text = if (flipped) {
                            if (isGu) "✅ જવાબ (Answer)" else "✅ Answer"
                        } else {
                            if (isGu) "❓ પ્રશ્ન — જવાબ જોવા ટૅપ કરો" else "❓ Question — Tap to Flip"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (flipped) Color(0xFFF3D590) else RoyalSageGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (flipped) card.backAnswer else card.frontQuestion,
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (flipped) Color.White else DeepInk,
                    textAlign = TextAlign.Center,
                    lineHeight = 28.sp
                )
                if (!flipped && card.hint.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    if (showHint) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSoftSage
                        ) {
                            Text(
                                text = "💡 ${card.hint}",
                                fontSize = 13.sp,
                                color = RoyalSageGreen,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        OutlinedButton(onClick = { showHint = true }) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isGu) "હિંટ જુઓ" else "Show Hint", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Known / Navigation Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (index > 0) {
                        index -= 1
                        flipped = false
                        showHint = false
                    }
                },
                enabled = index > 0,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
            }
            Button(
                onClick = {
                    val nextKnown = !(knownSet[index] ?: false)
                    knownSet[index] = nextKnown
                    val updatedMastered = knownSet.values.count { it }
                    onProgressUpdate(updatedMastered, cards.size)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (knownSet[index] == true) StudioGold else RoyalSageGreen,
                    contentColor = if (knownSet[index] == true) DeepInk else Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (knownSet[index] == true) {
                        if (isGu) "આવડી ગયું ✓" else "Mastered ✓"
                    } else {
                        if (isGu) "આવડી ગયું માર્ક કરો" else "Mark Known"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = {
                    if (index < cards.lastIndex) {
                        index += 1
                        flipped = false
                        showHint = false
                    }
                },
                enabled = index < cards.lastIndex,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
            }
        }
    }
}

// 6. QUIZ — Exam-Oriented Gujarati MCQs with Instant Explanation & Final Scorecard
@Composable
internal fun QuizViewer(
    payload: QuizPayload,
    isGu: Boolean,
    onProgressUpdate: (completedCount: Int, totalCount: Int) -> Unit = { _, _ -> }
) {
    val questions = payload.questions
    if (questions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (isGu) "કોઈ પ્રશ્ન ઉપલબ્ધ નથી." else "No quiz questions available.")
        }
        return
    }
    var qIdx by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var showScorecard by remember { mutableStateOf(false) }

    if (showScorecard) {
        val correctCount = questions.indices.count { i -> selectedAnswers[i] == questions[i].correctIndex }
        val pct = (correctCount * 100) / questions.size
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, StudioGold)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(RoyalSageGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "$pct%", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        text = if (isGu) "ક્વિઝ પૂર્ણ થઈ!" else "Quiz Completed!",
                        fontFamily = NavinAiGujaratiSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = RoyalSageGreen
                    )
                    Text(
                        text = if (isGu) {
                            "તમારો સ્કોર: $correctCount / ${questions.size} સાચા જવાબ"
                        } else {
                            "Your Score: $correctCount / ${questions.size} correct"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepInk
                    )
                    Button(
                        onClick = {
                            selectedAnswers.clear()
                            qIdx = 0
                            showScorecard = false
                            onProgressUpdate(0, questions.size)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isGu) "પ્રશ્ન ${qIdx + 1} / ${questions.size}" else "Question ${qIdx + 1} / ${questions.size}",
            fontWeight = FontWeight.Bold,
            color = RoyalSageGreen,
            fontSize = 13.sp
        )
        LinearProgressIndicator(
            progress = { (qIdx + 1).toFloat() / questions.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
            color = RoyalSageGreen,
            trackColor = StudioSoftSage
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, StudioBorderLight)
        ) {
            Text(
                text = current.question,
                fontFamily = NavinAiGujaratiSerifFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = DeepInk,
                lineHeight = 25.sp,
                modifier = Modifier.padding(16.dp)
            )
        }

        current.options.forEachIndexed { optIdx, optText ->
            val answered = picked != null
            val isCorrect = optIdx == current.correctIndex
            val isPicked = optIdx == picked
            val bg = when {
                !answered -> Color.White
                isCorrect -> Color(0xFFDCFCE7)
                isPicked -> Color(0xFFFEE2E2)
                else -> Color.White
            }
            val border = when {
                !answered -> StudioBorderLight
                isCorrect -> Color(0xFF15803D)
                isPicked -> Color(0xFFDC2626)
                else -> StudioBorderLight
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !answered) {
                        selectedAnswers[qIdx] = optIdx
                        onProgressUpdate(selectedAnswers.size, questions.size)
                    },
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(1.2.dp, border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${('A' + optIdx)}.",
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = optText,
                        fontSize = 14.sp,
                        color = DeepInk,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (picked != null && current.explanation.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StudioSoftSage,
                border = BorderStroke(1.dp, StudioGold)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (picked == current.correctIndex) {
                            if (isGu) "✅ સાચો જવાબ!" else "✅ Correct!"
                        } else {
                            if (isGu) "❌ ખોટો જવાબ — સમજૂતી:" else "❌ Explanation:"
                        },
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(text = current.explanation, fontSize = 13.sp, color = DeepInk, lineHeight = 19.sp)
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (qIdx > 0) {
                OutlinedButton(
                    onClick = { qIdx -= 1 },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isGu) "પાછલો" else "Prev")
                }
            }
            Button(
                onClick = {
                    if (qIdx < questions.lastIndex) qIdx += 1 else showScorecard = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(
                    text = if (qIdx < questions.lastIndex) {
                        if (isGu) "આગળનો પ્રશ્ન →" else "Next Question →"
                    } else {
                        if (isGu) "સ્કોરકાર્ડ જુઓ 🏆" else "View Scorecard 🏆"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// 7. INFOGRAPHIC — Visual KPI Stats + Comparison Rows + PNG Save/WhatsApp Share
@Composable
internal fun InfographicViewer(
    payload: InfographicPayload,
    isGu: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = RoyalSageGreen,
            border = BorderStroke(1.2.dp, StudioGold)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = payload.title,
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = Color.White
                )
                if (payload.subtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(text = payload.subtitle, fontSize = 13.sp, color = Color(0xFFD6E7DE))
                }
            }
        }

        // 2x2 KPI Stats Grid
        payload.stats.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { st ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.2.dp, StudioGold)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = st.value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = RoyalSageGreen)
                            Spacer(Modifier.height(4.dp))
                            Text(text = st.label, fontSize = 12.sp, color = HomeMutedGray, textAlign = TextAlign.Center)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        // Comparison / Insights Rows
        payload.comparisons.forEach { row ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, StudioBorderLight)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = row.topic, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RoyalSageGreen)
                    Spacer(Modifier.height(4.dp))
                    Text(text = row.detail, fontSize = 13.sp, color = DeepInk, lineHeight = 19.sp)
                }
            }
        }

        if (payload.keyTakeaway.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = RoyalSageGreen,
                border = BorderStroke(1.2.dp, StudioGold)
            ) {
                Text(
                    text = "💡 ${payload.keyTakeaway}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Save / WhatsApp Share PNG Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderInfographicPng(payload) }
                        val res = withContext(Dispatchers.IO) {
                            DigitalInvitationGenerator.saveBitmapToGallery(context, bmp, "Bagla_Infographic")
                        }
                        Toast.makeText(
                            context,
                            if (res.isSuccess) (if (isGu) "ઇન્ફોગ્રાફિક PNG સેવ થયું ✓" else "Saved PNG ✓")
                            else (if (isGu) "સેવ નિષ્ફળ ગયું." else "Save failed"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isGu) "PNG સેવ" else "Save PNG")
            }
            Button(
                onClick = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderInfographicPng(payload) }
                        withContext(Dispatchers.IO) {
                            DigitalInvitationGenerator.shareInvitationBitmap(context, bmp, payload.title, preferWhatsApp = true)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isGu) "WhatsApp શેર" else "Share PNG", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 8. REPORTS — Detailed Study Notes / PYQ Analysis with A4 PDF Export
@Composable
internal fun ReportViewer(
    payload: ReportPayload,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, StudioBorderLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = payload.title,
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = RoyalSageGreen
                )
                NavinAiEditorialDocument(
                    markdown = payload.reportMarkdown,
                    isDark = false
                )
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
            colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isGu) "A4 PDF તરીકે એક્સપોર્ટ & શેર કરો" else "Export & Share A4 PDF", fontWeight = FontWeight.Bold)
        }
    }
}

// 9. COMICS — 4–6 Panel Illustrated Gujarati Story Strip + PNG Save/Share
@Composable
internal fun ComicsViewer(
    payload: ComicsPayload,
    isGu: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tints = listOf(
        Color(0xFFE8F0EC),
        Color(0xFFFCF6E8),
        Color(0xFFEBF3F8),
        Color(0xFFF5EFF8),
        Color(0xFFF0F7EC),
        Color(0xFFFDF2E9)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "💬 ${payload.storyTitle}",
            fontFamily = NavinAiGujaratiSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = RoyalSageGreen
        )

        payload.panels.forEachIndexed { idx, panel ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = tints[idx % tints.size],
                border = BorderStroke(1.5.dp, RoyalSageGreen)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalSageGreen)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "#${panel.panelNumber} • ${panel.setting.ifBlank { panel.speaker }}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.2.dp, StudioGold)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = panel.speaker,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalSageGreen
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "\"${panel.dialogue}\"",
                                    fontSize = 14.sp,
                                    color = DeepInk,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                        if (panel.caption.isNotBlank()) {
                            Text(
                                text = panel.caption,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RoyalSageGreen
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderComicsPng(payload) }
                        val res = withContext(Dispatchers.IO) {
                            DigitalInvitationGenerator.saveBitmapToGallery(context, bmp, "Bagla_ComicStrip")
                        }
                        Toast.makeText(
                            context,
                            if (res.isSuccess) (if (isGu) "કોમિક PNG ગેલેરીમાં સેવ થઈ ✓" else "Comic saved ✓")
                            else (if (isGu) "સેવ નિષ્ફળ ગયું." else "Save failed"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isGu) "PNG સેવ" else "Save PNG")
            }
            Button(
                onClick = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderComicsPng(payload) }
                        withContext(Dispatchers.IO) {
                            DigitalInvitationGenerator.shareInvitationBitmap(context, bmp, payload.storyTitle, false)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isGu) "PNG શેર" else "Share PNG", fontWeight = FontWeight.Bold)
            }
        }
    }
}
