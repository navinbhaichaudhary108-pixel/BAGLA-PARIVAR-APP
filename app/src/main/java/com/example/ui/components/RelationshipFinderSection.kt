package com.example.ui.components

import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.EtiquetteTone
import com.example.domain.FamilyTreeGraphBuilder
import com.example.domain.RelationshipFinder
import com.example.domain.RelationshipPathStep
import com.example.domain.RelationshipResult
import java.util.Locale

/**
 * Rich Gujarati Cultural Relationship Finder ("સંબંધ શોધક") with:
 * 1. Searchable Member Selectors (Photo/Initials, Full Name, Branch), "હું (Me)" button & Swap (⇅)
 * 2. Clear Gujarati Sentence + Authentic Kinship Terms + "સામાજિક વ્યવહાર સૂચન" Cultural Etiquette Tip
 * 3. Gujarati Voice Readout (🔊 સંબંધ સાંભળો) via Android TextToSpeech + Visual Step-by-Step Chain
 * 4. "વંશવૃક્ષમાં જુઓ" (Highlight in Tree), "WhatsApp પર શેર કરો", & Collapsible "મારી પેઢીના સભ્યો"
 */
@Composable
fun RelationshipFinderSection(
    language: AppLanguage,
    members: List<FamilyMember>,
    currentUserName: String,
    currentUserEmail: String?,
    onOpenMemberProfile: (String) -> Unit,
    onHighlightPathInTree: ((Set<String>, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val byId = remember(members) { members.associateBy { it.id } }
    val meMember = remember(members, currentUserEmail, currentUserName) {
        FamilyTreeGraphBuilder.findDefaultUserMember(
            members = members,
            currentUserEmail = currentUserEmail,
            currentUserName = currentUserName
        )
    }

    var fromMemberId by remember { mutableStateOf("") }
    var toMemberId by remember { mutableStateOf("") }
    var pickingSlot by remember { mutableStateOf<Int?>(null) } // 1 = Person 1, 2 = Person 2
    var sameGenExpanded by remember { mutableStateOf(false) }

    // Android TextToSpeech (Gujarati voice readout with safe cleanup)
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val guLocale = Locale("gu", "IN")
                val res = engine?.setLanguage(guLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val hiRes = engine?.setLanguage(Locale("hi", "IN"))
                    if (hiRes == TextToSpeech.LANG_MISSING_DATA || hiRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine?.language = Locale.getDefault()
                    }
                }
                engine?.setSpeechRate(0.92f)
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isSpeaking = true
                    }

                    override fun onDone(utteranceId: String?) {
                        isSpeaking = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isSpeaking = false
                    }
                })
                ttsReady = true
            }
        }
        ttsInstance = engine
        onDispose {
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
            ttsInstance = null
            ttsReady = false
            isSpeaking = false
        }
    }

    LaunchedEffect(members, meMember) {
        if (fromMemberId.isBlank() || !byId.containsKey(fromMemberId)) {
            fromMemberId = meMember?.id ?: members.firstOrNull()?.id.orEmpty()
        }
        if (toMemberId.isBlank() || !byId.containsKey(toMemberId) || toMemberId == fromMemberId) {
            toMemberId = members.firstOrNull { it.id != fromMemberId }?.id ?: fromMemberId
        }
    }

    val fromMember = byId[fromMemberId]
    val toMember = byId[toMemberId]

    val relationshipResult = remember(members, fromMemberId, toMemberId, language) {
        if (fromMemberId.isNotBlank() && toMemberId.isNotBlank()) {
            RelationshipFinder.findRelationship(members, fromMemberId, toMemberId, language)
        } else null
    }

    val sameGenPeers = remember(members, fromMemberId, language) {
        if (fromMemberId.isNotBlank()) {
            RelationshipFinder.findSameGenerationPeers(members, fromMemberId, language)
        } else emptyList()
    }

    fun speakRelationship(res: RelationshipResult) {
        val engine = ttsInstance ?: return
        if (isSpeaking) {
            engine.stop()
            isSpeaking = false
            return
        }
        if (!ttsReady) return
        val locale = if (isGu) Locale("gu", "IN") else Locale.US
        val langRes = engine.setLanguage(locale)
        if (isGu && (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED)) {
            engine.setLanguage(Locale("hi", "IN"))
        }
        val speechText = if (isGu) {
            buildString {
                append(res.gujaratiSentence)
                if (res.etiquetteGu.isNotBlank()) {
                    append(". ")
                    append(res.etiquetteGu.replace("•", ","))
                }
            }
        } else {
            buildString {
                append(res.englishSentence)
                if (res.etiquetteEn.isNotBlank()) {
                    append(". ")
                    append(res.etiquetteEn.replace("•", ","))
                }
            }
        }
        isSpeaking = true
        engine.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "bagla_rel_tts")
    }

    fun shareOnWhatsApp(res: RelationshipResult) {
        val shareBody = if (isGu) {
            buildString {
                appendLine("🙏 બગલા પરિવાર — સંબંધ શોધક")
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("✨ ${res.gujaratiSentence}")
                appendLine("📌 ચોક્કસ સંબંધ: ${res.gujaratiTitle} (${res.englishTitle})")
                if (!res.commonAncestorGu.isNullOrBlank()) {
                    appendLine("👑 સામાન્ય પૂર્વજ: ${res.commonAncestorGu}")
                }
                appendLine("🔗 સંબંધ માર્ગ: ${res.gujaratiPath}")
                if (res.etiquetteGu.isNotBlank()) {
                    appendLine("💐 સામાજિક વ્યવહાર સૂચન: ${res.etiquetteGu}")
                }
                append("— BAGLA PARIVAR App")
            }
        } else {
            buildString {
                appendLine("🙏 BAGLA PARIVAR — Relationship Finder")
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("✨ ${res.englishSentence}")
                appendLine("📌 Relation: ${res.englishTitle} (${res.gujaratiTitle})")
                if (!res.commonAncestorEn.isNullOrBlank()) {
                    appendLine("👑 Common Ancestor: ${res.commonAncestorEn}")
                }
                appendLine("🔗 Path: ${res.englishPath}")
                if (res.etiquetteEn.isNotBlank()) {
                    appendLine("💐 Cultural Tip: ${res.etiquetteEn}")
                }
                append("— BAGLA PARIVAR App")
            }
        }

        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        val launchedWhatsApp = runCatching {
            context.startActivity(waIntent)
            true
        }.getOrDefault(false)

        if (!launchedWhatsApp) {
            ContactAndExportHelpers.shareText(
                context = context,
                title = if (isGu) "સંબંધ શેર કરો" else "Share Relationship",
                text = shareBody
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Main Relationship Finder Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("relationship_finder_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CompareArrows,
                                contentDescription = "Relationship Finder",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "સંબંધ શોધક" else "Relationship Finder",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isGu) "ચોક્કસ ગુજરાતી સંબંધ, પૂર્વજ માર્ગ અને વ્યવહાર સૂચન" else "Exact Gujarati kinship, lineage path & etiquette",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (members.size < 2) {
                    Text(
                        text = if (isGu) "સંબંધ શોધવા માટે ઓછામાં ઓછા ૨ સભ્યો ઉમેરો." else "Add at least 2 members to discover relationships.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Person 1 Label Row + "હું (Me)" Quick-Select Chip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isGu) "પ્રથમ સભ્ય (જેમના સંબંધે જોવું છે)" else "Person 1 (Reference Member)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (meMember != null) {
                            Surface(
                                onClick = {
                                    fromMemberId = meMember.id
                                    if (toMemberId == meMember.id) {
                                        toMemberId = members.firstOrNull { it.id != meMember.id }?.id ?: meMember.id
                                    }
                                },
                                shape = RoundedCornerShape(99.dp),
                                color = if (fromMemberId == meMember.id) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("rel_me_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = "Select Me",
                                        tint = if (fromMemberId == meMember.id) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isGu) "હું (Me)" else "Me (હું)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (fromMemberId == meMember.id) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Searchable Selector 1
                    SearchableMemberSelectorField(
                        member = fromMember,
                        placeholder = if (isGu) "પ્રથમ સભ્ય શોધો..." else "Search Person 1...",
                        language = language,
                        onClick = { pickingSlot = 1 },
                        modifier = Modifier.testTag("rel_from_picker")
                    )

                    // Circular Swap (⇅) Button between Person 1 and Person 2
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        Surface(
                            onClick = {
                                val oldFrom = fromMemberId
                                fromMemberId = toMemberId
                                toMemberId = oldFrom
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 4.dp,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("rel_swap_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.SwapVert,
                                    contentDescription = if (isGu) "સભ્યોની અદલાબદલી કરો" else "Swap Persons",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Person 2 Label + Searchable Selector 2
                    Text(
                        text = if (isGu) "બીજો સભ્ય (જેમનો સંબંધ જાણવો છે)" else "Person 2 (Target Member)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SearchableMemberSelectorField(
                        member = toMember,
                        placeholder = if (isGu) "બીજો સભ્ય શોધો..." else "Search Person 2...",
                        language = language,
                        onClick = { pickingSlot = 2 },
                        modifier = Modifier.testTag("rel_to_picker")
                    )

                    // 2. Rich Result Card
                    if (relationshipResult != null) {
                        Spacer(Modifier.height(4.dp))
                        RelationshipResultCard(
                            result = relationshipResult,
                            language = language,
                            isDark = isDark,
                            isSpeaking = isSpeaking,
                            onListenClick = { speakRelationship(relationshipResult) },
                            onShareWhatsApp = { shareOnWhatsApp(relationshipResult) },
                            onHighlightInTree = if (onHighlightPathInTree != null && relationshipResult.connected && relationshipResult.pathMemberIds.size >= 2) {
                                {
                                    val label = if (isGu) {
                                        "${relationshipResult.toMemberNameGu} → ${relationshipResult.fromMemberNameGu} (${relationshipResult.gujaratiTitle})"
                                    } else {
                                        "${relationshipResult.toMemberNameEn} → ${relationshipResult.fromMemberNameEn} (${relationshipResult.englishTitle})"
                                    }
                                    onHighlightPathInTree(relationshipResult.pathMemberIds, label)
                                }
                            } else null,
                            onTapPathMember = { m -> onOpenMemberProfile(m.id) }
                        )
                    }
                }
            }
        }

        // 3. Collapsible "મારી પેઢીના સભ્યો (Same Generation Cousins)" Quick List
        if (fromMember != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("same_generation_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sameGenExpanded = !sameGenExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("same_generation_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0E7490).copy(alpha = 0.14f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = "Same Generation",
                                    tint = Color(0xFF0E7490),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGu) "મારી પેઢીના સભ્યો (પિતરાઈ ભાઈ-બહેન)" else "Same Generation Cousins",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isGu) {
                                    "${fromMember.displayName(language)} • પેઢી ${fromMember.generation} (${sameGenPeers.size} સભ્યો)"
                                } else {
                                    "${fromMember.displayName(language)} • Gen ${fromMember.generation} (${sameGenPeers.size} peers)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${sameGenPeers.size}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Icon(
                            imageVector = if (sameGenExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (sameGenExpanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = sameGenExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            if (sameGenPeers.isEmpty()) {
                                Text(
                                    text = if (isGu) "આ પેઢીમાં હાલ અન્ય કોઈ સભ્ય નોંધાયેલ નથી." else "No other members recorded in this generation yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                sameGenPeers.forEach { peer ->
                                    val isMale = peer.member.gender.equals("MALE", ignoreCase = true)
                                    val accent = if (isMale) Color(0xFF0E7490) else Color(0xFFC2415E)
                                    Surface(
                                        onClick = { toMemberId = peer.member.id },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (toMemberId == peer.member.id) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            width = if (toMemberId == peer.member.id) 1.5.dp else 1.dp,
                                            color = if (toMemberId == peer.member.id) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("same_gen_peer_${peer.member.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            VamshvrukshAvatar(
                                                member = peer.member,
                                                size = 40.dp,
                                                borderColor = accent
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = peer.member.displayName(language),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    softWrap = true
                                                )
                                                if (peer.member.branchName.isNotBlank()) {
                                                    Text(
                                                        text = peer.member.branchName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = if (peer.isDirectSibling) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                } else {
                                                    accent.copy(alpha = 0.12f)
                                                }
                                            ) {
                                                Text(
                                                    text = if (isGu) peer.relationGu else peer.relationEn,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (peer.isDirectSibling) MaterialTheme.colorScheme.primary else accent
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
        }
    }

    // Searchable Member Picker Dialog
    pickingSlot?.let { slot ->
        SearchableMemberPickerDialog(
            title = if (slot == 1) {
                if (isGu) "પ્રથમ સભ્ય પસંદ કરો" else "Select Person 1"
            } else {
                if (isGu) "બીજો સભ્ય પસંદ કરો" else "Select Person 2"
            },
            members = members,
            selectedId = if (slot == 1) fromMemberId else toMemberId,
            language = language,
            onSelect = { chosen ->
                if (slot == 1) fromMemberId = chosen.id else toMemberId = chosen.id
                pickingSlot = null
            },
            onDismiss = { pickingSlot = null }
        )
    }
}

@Composable
private fun SearchableMemberSelectorField(
    member: FamilyMember?,
    placeholder: String,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val isMale = member?.gender?.equals("MALE", ignoreCase = true) ?: true
    val accent = if (isMale) Color(0xFF0E7490) else Color(0xFFC2415E)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (member != null) {
                VamshvrukshAvatar(member = member, size = 42.dp, borderColor = accent)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = member.displayName(language),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = true
                    )
                    Text(
                        text = buildString {
                            if (member.branchName.isNotBlank()) append(member.branchName)
                            if (member.branchName.isNotBlank()) append(" • ")
                            append(if (isGu) "પેઢી ${member.generation}" else "Gen ${member.generation}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Open selector",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SearchableMemberPickerDialog(
    title: String,
    members: List<FamilyMember>,
    selectedId: String,
    language: AppLanguage,
    onSelect: (FamilyMember) -> Unit,
    onDismiss: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(members, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            members.sortedWith(compareBy({ it.generation }, { it.displayName(language) }))
        } else {
            members.filter { m ->
                m.gujaratiName.lowercase().contains(q) ||
                    m.fullName.lowercase().contains(q) ||
                    m.branchName.lowercase().contains(q) ||
                    m.village.lowercase().contains(q) ||
                    m.city.lowercase().contains(q)
            }.sortedWith(compareBy({ it.generation }, { it.displayName(language) }))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(if (isGu) "નામ, શાખા અથવા ગામ શોધો..." else "Search name, branch or village...")
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rel_picker_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = if (isGu) "કોઈ સભ્ય મળ્યો નથી." else "No matching member found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { m ->
                            val isSelected = m.id == selectedId
                            val isMale = m.gender.equals("MALE", ignoreCase = true)
                            val accent = if (isMale) Color(0xFF0E7490) else Color(0xFFC2415E)
                            Surface(
                                onClick = { onSelect(m) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VamshvrukshAvatar(member = m, size = 38.dp, borderColor = accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.displayName(language),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            softWrap = true
                                        )
                                        Text(
                                            text = "${m.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${m.generation}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (m.isDeceased) {
                                        DeceasedGoldenBadge(isGu = isGu)
                                    }
                                }
                            }
                        }
                    }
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

@Composable
private fun RelationshipResultCard(
    result: RelationshipResult,
    language: AppLanguage,
    isDark: Boolean,
    isSpeaking: Boolean,
    onListenClick: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onHighlightInTree: (() -> Unit)?,
    onTapPathMember: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI

    Surface(
        color = if (result.connected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.42f else 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.4.dp,
            color = if (result.connected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("relationship_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Clear Gujarati Sentence at Top: "[બીજો સભ્ય] એ [પ્રથમ સભ્ય] ના [ચોક્કસ ગુજરાતી સંબંધ] થાય."
            Text(
                text = if (isGu) result.gujaratiSentence.ifBlank { result.gujaratiTitle }
                else result.englishSentence.ifBlank { result.englishTitle },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                lineHeight = 24.sp
            )

            // Prominent Kinship Chip + English + Generation Difference
            if (result.connected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = if (isGu) result.gujaratiTitle else result.englishTitle,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(
                        text = if (isGu) result.englishTitle else result.gujaratiTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 2. Warm "સામાજિક વ્યવહાર સૂચન" (Gujarati Cultural Etiquette Tip) Badge
                val tipText = if (isGu) result.etiquetteGu else result.etiquetteEn
                if (tipText.isNotBlank()) {
                    val (tipBg, tipBorder, tipTint) = when (result.etiquetteTone) {
                        EtiquetteTone.ELDER -> Triple(
                            if (isDark) Color(0xFF332308) else Color(0xFFFFF8E1),
                            Color(0xFFD97706),
                            if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
                        )
                        EtiquetteTone.YOUNGER -> Triple(
                            if (isDark) Color(0xFF0A2E20) else Color(0xFFECFDF5),
                            Color(0xFF059669),
                            if (isDark) Color(0xFF6EE7B7) else Color(0xFF065F46)
                        )
                        EtiquetteTone.SPOUSE -> Triple(
                            if (isDark) Color(0xFF381622) else Color(0xFFFFF1F2),
                            Color(0xFFE11D48),
                            if (isDark) Color(0xFFFDA4AF) else Color(0xFF9F1239)
                        )
                        EtiquetteTone.PEER -> Triple(
                            if (isDark) Color(0xFF0D2835) else Color(0xFFF0F9FF),
                            Color(0xFF0E7490),
                            if (isDark) Color(0xFF7DD3FC) else Color(0xFF155E75)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tipBg,
                        border = BorderStroke(1.2.dp, tipBorder.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cultural_etiquette_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolunteerActivism,
                                contentDescription = "Cultural Etiquette",
                                tint = tipBorder,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isGu) "સામાજિક વ્યવહાર સૂચન" else "Cultural Etiquette Tip",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tipTint
                                )
                                Text(
                                    text = tipText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tipTint,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // 3. Voice Readout Button: "🔊 સંબંધ સાંભળો"
                FilledTonalButton(
                    onClick = onListenClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("rel_voice_readout_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isSpeaking) Color(0xFFB91C1C).copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isSpeaking) Color(0xFFB91C1C)
                        else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Filled.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Listen to Relationship",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSpeaking) {
                            if (isGu) "અવાજ બંધ કરો" else "Stop Voice"
                        } else {
                            if (isGu) "🔊 સંબંધ સાંભળો" else "🔊 Listen Relationship"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                // 4. Visual Step-by-Step Chain through Common Ancestor (સામાન્ય પૂર્વજ)
                if (result.pathSteps.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGu) "સંબંધની સાંકળ (પૂર્વજ માર્ગ)" else "Visual Lineage Path",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (isGu) "પેઢી તફાવત: ${result.generationDifference}" else "Gen Diff: ${result.generationDifference}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            contentPadding = PaddingValues(vertical = 4.dp),
                            modifier = Modifier.testTag("rel_visual_chain")
                        ) {
                            itemsIndexed(result.pathSteps) { index, step ->
                                if (index > 0) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        val edgeLabel = if (isGu) step.incomingEdgeGu else step.incomingEdgeEn
                                        if (edgeLabel.isNotBlank()) {
                                            Text(
                                                text = edgeLabel,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "next step",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                VisualPathMiniNode(
                                    step = step,
                                    language = language,
                                    onClick = { onTapPathMember(step.member) }
                                )
                            }
                        }
                    }
                }

                // 5. Tree Integration ("વંશવૃક્ષમાં જુઓ") & WhatsApp Share ("WhatsApp પર શેર કરો")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onHighlightInTree != null) {
                        Button(
                            onClick = onHighlightInTree,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rel_highlight_in_tree_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = VamshvrukshIcons.TreesFilled,
                                contentDescription = "Highlight in Tree",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "વંશવૃક્ષમાં જુઓ" else "View in Tree",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onShareWhatsApp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rel_whatsapp_share_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF15803D)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF15803D)),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share on WhatsApp",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "WhatsApp શેર" else "WhatsApp",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Text(
                    text = if (isGu) result.gujaratiPath else result.englishPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VisualPathMiniNode(
    step: RelationshipPathStep,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val isMale = step.member.gender.equals("MALE", ignoreCase = true)
    val borderColor = when {
        step.isCommonAncestor -> LineageGlowGold
        isMale -> Color(0xFF0E7490)
        else -> Color(0xFFC2415E)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (step.isCommonAncestor) {
            LineageGlowGold.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(if (step.isCommonAncestor) 2.dp else 1.2.dp, borderColor),
        modifier = Modifier.widthIn(min = 96.dp, max = 128.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (step.isCommonAncestor) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = LineageGlowGold
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Common Ancestor",
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = if (isGu) "સામાન્ય પૂર્વજ" else "Ancestor",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
            VamshvrukshAvatar(
                member = step.member,
                size = 34.dp,
                borderColor = borderColor
            )
            Text(
                text = step.member.displayName(language),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                softWrap = true,
                maxLines = 2,
                lineHeight = 14.sp
            )
            Text(
                text = if (isGu) "પેઢી ${step.member.generation}" else "Gen ${step.member.generation}",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
