package com.example.ui.components

import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyTreeGraphBuilder
import com.example.domain.GujaratiTransliterator
import com.example.domain.RelationshipFinder
import com.example.domain.RelationshipResult
import com.example.ui.theme.RoyalSageGreenDarkAccent
import java.util.Locale

/**
 * Rich Gujarati Cultural Relationship Finder ("સંબંધ શોધક") styled in Notion-inspired
 * Royal Sage-Green (#1E4635) + crisp white cards:
 * 1. Searchable Member Pickers (Name, Village, Branch) + "હું (Me)" button + animated Swap (⇅)
 * 2. Royal Sage-Green avatars, soft sage-ivory Cultural Etiquette Tip, single-icon Gujarati TTS
 * 3. Non-clipping Vertical Stepper Chain + Quick Actions (Tree, WhatsApp Intro, Call)
 * 4. Expandable "મારી પેઢીના સભ્યો" & "નજીકનો પરિવાર" accordions
 */
@Composable
fun RelationshipFinderSection(
    language: AppLanguage,
    members: List<FamilyMember>,
    currentUserName: String,
    currentUserEmail: String?,
    onOpenMemberProfile: (String) -> Unit,
    onHighlightPathInTree: ((Set<String>, String) -> Unit)? = null,
    showHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary
    val cardBg = if (isDark) Color(0xFF1F2421) else Color.White
    val cardBorder = if (isDark) Color(0xFF33443B) else RelNotionCardBorderLight

    val byId = remember(members) { members.associateBy { it.id } }
    val meMember = remember(members, currentUserEmail, currentUserName) {
        FamilyTreeGraphBuilder.findDefaultUserMember(
            members = members,
            currentUserEmail = currentUserEmail,
            currentUserName = currentUserName
        )
    }

    var fromMemberId by rememberSaveable { mutableStateOf("") }
    var toMemberId by rememberSaveable { mutableStateOf("") }
    var swapClickCount by remember { mutableIntStateOf(0) }
    var pickingSlot by remember { mutableStateOf<Int?>(null) } // 1 = Person 1, 2 = Person 2
    var sameGenExpanded by rememberSaveable { mutableStateOf(false) }
    var immediateFamilyExpanded by rememberSaveable { mutableStateOf(false) }

    val swapIconRotation by animateFloatAsState(
        targetValue = swapClickCount * 180f,
        animationSpec = tween(durationMillis = 280),
        label = "rel_swap_rotation"
    )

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

    val immediateFamily = remember(members, fromMemberId, language) {
        if (fromMemberId.isNotBlank()) {
            RelationshipFinder.findImmediateFamilyCircle(members, fromMemberId, language)
        } else emptyList()
    }

    fun speakRelationship(res: RelationshipResult) {
        val engine = ttsInstance
        if (engine == null) {
            Toast.makeText(
                context,
                if (isGu) "આ ડિવાઇસ પર વૉઇસ સેવા ઉપલબ્ધ નથી." else "Voice readout unavailable on this device.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (isSpeaking) {
            engine.stop()
            isSpeaking = false
            return
        }
        if (!ttsReady) {
            Toast.makeText(
                context,
                if (isGu) "ગુજરાતી અવાજ તૈયાર થઈ રહ્યો છે..." else "Preparing speech engine...",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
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

    fun sendWhatsAppIntro(res: RelationshipResult) {
        val target = toMember
        val myName = meMember?.displayName(language)?.takeIf { it.isNotBlank() }
            ?: currentUserName.takeIf { it.isNotBlank() }
            ?: fromMember?.displayName(language).orEmpty().ifBlank { if (isGu) "બગલા પરિવાર સભ્ય" else "Bagla Parivar Member" }
        val introMsg = if (isGu) {
            "જય શ્રી કૃષ્ણ! 🙏\nહું $myName બોલું છું.\nઆપણા બગલા પરિવારના સંબંધ શોધક મુજબ તમે મારા *${res.gujaratiTitle}* થાઓ છો."
        } else {
            "Jai Shri Krishna! 🙏\nThis is $myName.\nAccording to our Bagla Parivar Relationship Finder, you are my *${res.englishTitle}* (${res.gujaratiTitle})."
        }

        val targetPhone = target?.phone?.ifBlank { target.whatsappNumber }.orEmpty()
        val phoneDigits = targetPhone.filter { it.isDigit() }
        if (phoneDigits.length >= 10) {
            ContactAndExportHelpers.openWhatsApp(context, targetPhone, introMsg)
            return
        }

        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, introMsg)
        }
        val openedWa = runCatching {
            context.startActivity(waIntent)
            true
        }.getOrDefault(false)
        if (!openedWa) {
            ContactAndExportHelpers.shareText(
                context = context,
                title = if (isGu) "WhatsApp પરિચય" else "WhatsApp Intro",
                text = introMsg
            )
        }
    }

    fun shareRelationSummary(res: RelationshipResult) {
        val shareBody = if (isGu) {
            buildString {
                appendLine("🙏 બગલા પરિવાર — સંબંધ શોધક")
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("✨ ${res.gujaratiSentence}")
                appendLine("📌 ચોક્કસ સંબંધ: ${res.gujaratiTitle} (${res.englishTitle})")
                if (!res.commonAncestorGu.isNullOrBlank()) {
                    appendLine("👑 સમાન પૂર્વજ: ${res.commonAncestorGu}")
                }
                appendLine("📊 પેઢી તફાવત: ${res.generationDifference}")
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
                appendLine("📊 Gen Gap: ${res.generationDifference}")
                appendLine("🔗 Path: ${res.englishPath}")
                if (res.etiquetteEn.isNotBlank()) {
                    appendLine("💐 Cultural Tip: ${res.etiquetteEn}")
                }
                append("— BAGLA PARIVAR App")
            }
        }
        ContactAndExportHelpers.shareText(
            context = context,
            title = if (isGu) "સંબંધ શેર કરો" else "Share Relationship",
            text = shareBody
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Unified Member Selector & Result Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("relationship_finder_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.5.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showHeader) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = sageAccent.copy(alpha = 0.12f),
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CompareArrows,
                                    contentDescription = "Relationship Finder",
                                    tint = sageAccent
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGu) "સંબંધ શોધક" else "Relationship Finder",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = sageAccent
                            )
                            Text(
                                text = if (isGu) "ચોક્કસ ગુજરાતી સંબંધ, પૂર્વજ માર્ગ અને વ્યવહાર સૂચન" else "Exact Gujarati kinship, lineage path & etiquette",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
                            val isMeSelected = fromMemberId == meMember.id
                            Surface(
                                onClick = {
                                    fromMemberId = meMember.id
                                    if (toMemberId == meMember.id) {
                                        toMemberId = members.firstOrNull { it.id != meMember.id }?.id ?: meMember.id
                                    }
                                },
                                shape = RoundedCornerShape(99.dp),
                                color = if (isMeSelected) RelSagePrimary else sageAccent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, if (isMeSelected) RelSagePrimary else sageAccent.copy(alpha = 0.35f)),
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
                                        tint = if (isMeSelected) Color.White else sageAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isGu) "હું (Me)" else "Me (હું)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMeSelected) Color.White else sageAccent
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
                        isDark = isDark,
                        onClick = { pickingSlot = 1 },
                        modifier = Modifier.testTag("rel_from_picker")
                    )

                    // Circular Swap (⇅) Button between Person 1 and Person 2
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalDivider(color = cardBorder)
                        Surface(
                            onClick = {
                                val oldFrom = fromMemberId
                                val oldTo = toMemberId
                                if (oldFrom != oldTo) {
                                    fromMemberId = oldTo
                                    toMemberId = oldFrom
                                }
                                swapClickCount++
                            },
                            shape = CircleShape,
                            color = RelSagePrimary,
                            shadowElevation = 3.dp,
                            border = BorderStroke(2.dp, cardBg),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("rel_swap_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.SwapVert,
                                    contentDescription = if (isGu) "સભ્યોની અદલાબદલી કરો" else "Swap Persons",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .rotate(swapIconRotation)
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
                        isDark = isDark,
                        onClick = { pickingSlot = 2 },
                        modifier = Modifier.testTag("rel_to_picker")
                    )

                    // 2. Cohesive Royal Sage-Green Result Card
                    if (relationshipResult != null) {
                        Spacer(Modifier.height(2.dp))
                        RelationshipResultCard(
                            result = relationshipResult,
                            language = language,
                            isDark = isDark,
                            isSpeaking = isSpeaking,
                            onListenClick = { speakRelationship(relationshipResult) },
                            onShareRelationCard = { shareRelationSummary(relationshipResult) },
                            onTapPathMember = { m -> onOpenMemberProfile(m.id) }
                        )
                    }
                }
            }
        }

        // 3. Compact One-Tap Quick Actions below the result card
        val res = relationshipResult
        if (res != null && res.connected) {
            val targetPhone = toMember?.phone?.ifBlank { toMember.whatsappNumber }.orEmpty()
            val hasPhone = targetPhone.filter { it.isDigit() }.length >= 6
            val treeAction = if (onHighlightPathInTree != null && res.pathMemberIds.size >= 2) {
                {
                    val label = if (isGu) {
                        "${res.toMemberNameGu} → ${res.fromMemberNameGu} (${res.gujaratiTitle})"
                    } else {
                        "${res.toMemberNameEn} → ${res.fromMemberNameEn} (${res.englishTitle})"
                    }
                    onHighlightPathInTree(res.pathMemberIds, label)
                }
            } else null

            SelectedMemberQuickActionsRow(
                isGu = isGu,
                isDark = isDark,
                hasRegisteredPhone = hasPhone,
                onHighlightInTree = treeAction,
                onWhatsAppIntro = { sendWhatsAppIntro(res) },
                onCallMember = { ContactAndExportHelpers.dialPhone(context, targetPhone) }
            )
        }

        // 4. Bottom Expandable Accordions in consistent #1E4635 styling
        if (fromMember != null) {
            SameGenerationAccordionCard(
                fromMember = fromMember,
                peers = sameGenPeers,
                selectedToId = toMemberId,
                expanded = sameGenExpanded,
                language = language,
                isDark = isDark,
                onToggle = { sameGenExpanded = !sameGenExpanded },
                onSelectPeer = { chosen -> toMemberId = chosen.id }
            )

            ImmediateFamilyAccordionCard(
                fromMember = fromMember,
                circleMembers = immediateFamily,
                selectedToId = toMemberId,
                expanded = immediateFamilyExpanded,
                language = language,
                isDark = isDark,
                onToggle = { immediateFamilyExpanded = !immediateFamilyExpanded },
                onSelectMember = { chosen -> toMemberId = chosen.id }
            )
        }
    }

    // Searchable Member Picker Dialog (Search by Name, Village, or Branch)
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
            isDark = isDark,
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
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary
    val fieldBg = if (isDark) Color(0xFF141B18) else RelNotionSubsurfaceLight
    val fieldBorder = if (isDark) Color(0xFF33443B) else RelSageIvoryBorder

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = fieldBg,
        border = BorderStroke(1.2.dp, fieldBorder),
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
                VamshvrukshAvatar(member = member, size = 42.dp, borderColor = sageAccent)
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
                    val metaText = listOfNotNull(
                        member.village.takeIf { it.isNotBlank() },
                        member.branchName.takeIf { it.isNotBlank() },
                        if (isGu) "પેઢી ${member.generation}" else "Gen ${member.generation}"
                    ).joinToString(" • ")
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = sageAccent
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
                tint = sageAccent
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
    isDark: Boolean,
    onSelect: (FamilyMember) -> Unit,
    onDismiss: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(members, searchQuery, language) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        val latQ = GujaratiTransliterator.transliterateToEnglish(q).lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            members.sortedWith(compareBy({ it.generation }, { it.displayName(language) }))
        } else {
            members.filter { m ->
                val haystack = listOf(
                    m.gujaratiName,
                    m.fullName,
                    m.nickname,
                    m.branchName,
                    m.village,
                    m.city,
                    m.taluka,
                    m.memberCode
                ).joinToString(" ").lowercase(Locale.ROOT)
                val latHaystack = GujaratiTransliterator.transliterateToEnglish(haystack).lowercase(Locale.ROOT)
                haystack.contains(q) || (latQ.length >= 2 && latHaystack.contains(latQ))
            }.sortedWith(compareBy({ it.generation }, { it.displayName(language) }))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) Color(0xFF1A221E) else Color.White,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = sageAccent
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
                        Text(if (isGu) "નામ, ગામ અથવા શાખા શોધો..." else "Search name, village, or branch...")
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = sageAccent) },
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
                            Surface(
                                onClick = { onSelect(m) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    if (isDark) Color(0xFF23382D) else RelSageIvoryBg
                                } else {
                                    if (isDark) Color(0xFF141B18) else RelNotionSubsurfaceLight
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) sageAccent else if (isDark) Color(0xFF2F4539) else RelNotionCardBorderLight
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VamshvrukshAvatar(member = m, size = 38.dp, borderColor = sageAccent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.displayName(language),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            softWrap = true
                                        )
                                        val meta = listOfNotNull(
                                            m.village.takeIf { it.isNotBlank() },
                                            m.branchName.takeIf { it.isNotBlank() },
                                            if (isGu) "પેઢી ${m.generation}" else "Gen ${m.generation}"
                                        ).joinToString(" • ")
                                        Text(
                                            text = meta,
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
                Text(if (isGu) "બંધ કરો" else "Close", color = sageAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}
