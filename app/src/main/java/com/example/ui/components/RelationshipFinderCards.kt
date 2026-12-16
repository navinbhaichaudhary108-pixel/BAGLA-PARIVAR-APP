package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.VolunteerActivism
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ImmediateFamilyMember
import com.example.domain.RelationshipPathStep
import com.example.domain.RelationshipResult
import com.example.domain.SameGenerationPeer
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

internal val RelSagePrimary = RoyalSageGreen // #1E4635
internal val RelSageIvoryBg = Color(0xFFF4F8F5)
internal val RelSageIvoryBorder = Color(0xFFC8D8CE)
internal val RelNotionCardBorderLight = Color(0xFFD9E2DC)
internal val RelNotionSubsurfaceLight = Color(0xFFF8FAF9)

@Composable
internal fun RelationshipResultCard(
    result: RelationshipResult,
    language: AppLanguage,
    isDark: Boolean,
    isSpeaking: Boolean,
    onListenClick: () -> Unit,
    onShareRelationCard: () -> Unit,
    onTapPathMember: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary
    val cardBg = if (isDark) Color(0xFF1A221E) else Color.White
    val cardBorder = if (isDark) Color(0xFF2F4539) else RelSageIvoryBorder
    val tipBg = if (isDark) Color(0xFF1D2B23) else RelSageIvoryBg
    val tipBorder = if (isDark) Color(0xFF355243) else RelSageIvoryBorder
    val tipBodyColor = if (isDark) Color(0xFFDCEBE2) else Color(0xFF233B2F)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, cardBorder),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("relationship_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Relationship Sentence Header + Share Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = if (isGu) result.gujaratiSentence.ifBlank { result.gujaratiTitle }
                    else result.englishSentence.ifBlank { result.englishTitle },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) Color(0xFFF1F5F2) else Color(0xFF132A1F),
                    lineHeight = 24.sp,
                    modifier = Modifier.weight(1f)
                )
                if (result.connected) {
                    IconButton(
                        onClick = onShareRelationCard,
                        modifier = Modifier.testTag("rel_share_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (isGu) "સંબંધ કાર્ડ શેર કરો" else "Share Relation Card",
                            tint = sageAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (result.connected) {
                // 2. Primary Gujarati Kinship Badge + English Equivalent
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = RelSagePrimary
                    ) {
                        Text(
                            text = if (isGu) result.gujaratiTitle else result.englishTitle,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = if (isGu) result.englishTitle else result.gujaratiTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = sageAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        softWrap = true
                    )
                }

                // 3. Common Ancestor (સમાન પૂર્વજ) & Generation Gap (પેઢી તફાવત) Strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) Color(0xFF141B18) else RelNotionSubsurfaceLight,
                    border = BorderStroke(1.dp, tipBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rel_ancestor_gap_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isGu) "સમાન પૂર્વજ" else "Common Ancestor",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isGu) {
                                    result.commonAncestorGu?.takeIf { it.isNotBlank() } ?: "સીધો કૌટુંબિક માર્ગ"
                                } else {
                                    result.commonAncestorEn?.takeIf { it.isNotBlank() } ?: "Direct Family Link"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFE6EFEA) else Color(0xFF162C22),
                                softWrap = true
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = sageAccent.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, sageAccent.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = if (isGu) {
                                    if (result.generationDifference == 0) "પેઢી તફાવત: 0 (સમપેઢી)"
                                    else "પેઢી તફાવત: ${result.generationDifference}"
                                } else {
                                    "Gen Gap: ${result.generationDifference}"
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = sageAccent
                            )
                        }
                    }
                }

                // 4. Cohesive Soft Sage-Ivory "સામાજિક વ્યવહાર સૂચન" Box (#F4F8F5 + #C8D8CE + #1E4635)
                val tipText = if (isGu) result.etiquetteGu else result.etiquetteEn
                if (tipText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tipBg,
                        border = BorderStroke(1.dp, tipBorder),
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
                                tint = sageAccent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isGu) "સામાજિક વ્યવહાર સૂચન" else "Cultural Etiquette Tip",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = sageAccent
                                )
                                Text(
                                    text = tipText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tipBodyColor,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }

                // 5. Single Clean Speaker TTS Button (no duplicate emoji)
                FilledTonalButton(
                    onClick = onListenClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rel_voice_readout_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isSpeaking) Color(0xFFB91C1C).copy(alpha = 0.14f)
                        else if (isDark) Color(0xFF22362C) else RelSageIvoryBg,
                        contentColor = if (isSpeaking) Color(0xFFB91C1C) else sageAccent
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isSpeaking) Color(0xFFB91C1C).copy(alpha = 0.4f) else tipBorder
                    )
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Filled.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isSpeaking) "Stop Voice" else "Listen to Relationship",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSpeaking) {
                            if (isGu) "અવાજ બંધ કરો" else "Stop Voice"
                        } else {
                            if (isGu) "સંબંધ સાંભળો" else "Listen Relationship"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                // 6. Non-Clipping Vertical Stepper Chain ("સંબંધની સાંકળ")
                if (result.pathSteps.isNotEmpty()) {
                    val genChainSummary = result.pathSteps.joinToString(" → ") {
                        if (isGu) "પેઢી ${it.member.generation}" else "Gen ${it.member.generation}"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rel_visual_chain"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGu) "સંબંધની સાંકળ (પૂર્વજ માર્ગ)" else "Vertical Lineage Chain",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = sageAccent
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = sageAccent.copy(alpha = 0.10f)
                        ) {
                            Text(
                                text = genChainSummary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = sageAccent
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            result.pathSteps.forEachIndexed { index, step ->
                                if (index > 0) {
                                    val edgeLabel = if (isGu) step.incomingEdgeGu else step.incomingEdgeEn
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 24.dp, top = 2.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .height(22.dp)
                                                .background(tipBorder)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = if (isDark) Color(0xFF21332A) else RelSageIvoryBg,
                                            border = BorderStroke(1.dp, tipBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ArrowDownward,
                                                    contentDescription = null,
                                                    tint = sageAccent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                if (edgeLabel.isNotBlank()) {
                                                    Text(
                                                        text = edgeLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = sageAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                VerticalStepperMemberNode(
                                    step = step,
                                    stepNumber = index + 1,
                                    isStart = index == 0,
                                    isEnd = index == result.pathSteps.lastIndex && result.pathSteps.size > 1,
                                    language = language,
                                    isDark = isDark,
                                    onClick = { onTapPathMember(step.member) }
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = if (isGu) result.gujaratiPath else result.englishPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
private fun VerticalStepperMemberNode(
    step: RelationshipPathStep,
    stepNumber: Int,
    isStart: Boolean,
    isEnd: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary
    val containerColor = when {
        step.isCommonAncestor && isDark -> Color(0xFF23362B)
        step.isCommonAncestor -> RelSageIvoryBg
        isDark -> Color(0xFF141B18)
        else -> Color.White
    }
    val borderColor = when {
        step.isCommonAncestor -> sageAccent
        isDark -> Color(0xFF2F4539)
        else -> RelNotionCardBorderLight
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (step.isCommonAncestor) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VamshvrukshAvatar(
                member = step.member,
                size = 40.dp,
                borderColor = sageAccent
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = step.member.displayName(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = true
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = sageAccent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (isGu) "પેઢી ${step.member.generation}" else "Gen ${step.member.generation}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = sageAccent
                        )
                    }
                    if (step.isCommonAncestor) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = LineageGlowGold.copy(alpha = 0.22f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Common Ancestor",
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isGu) "સમાન પૂર્વજ" else "Ancestor",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
                                )
                            }
                        }
                    } else if (isStart || isEnd) {
                        Text(
                            text = if (isStart) {
                                if (isGu) "પ્રથમ સભ્ય" else "Person 1"
                            } else {
                                if (isGu) "બીજો સભ્ય" else "Person 2"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = if (isGu) "કડી $stepNumber" else "Step $stepNumber",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SelectedMemberQuickActionsRow(
    isGu: Boolean,
    isDark: Boolean,
    hasRegisteredPhone: Boolean,
    onHighlightInTree: (() -> Unit)?,
    onWhatsAppIntro: () -> Unit,
    onCallMember: () -> Unit
) {
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rel_quick_actions_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onHighlightInTree != null) {
            Button(
                onClick = onHighlightInTree,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("rel_highlight_in_tree_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RelSagePrimary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = VamshvrukshIcons.TreesFilled,
                    contentDescription = "Highlight in Tree",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isGu) "વંશવૃક્ષમાં જુઓ" else "View in Tree",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        OutlinedButton(
            onClick = onWhatsAppIntro,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("rel_whatsapp_share_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, sageAccent),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = sageAccent),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = "WhatsApp Intro",
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isGu) "WhatsApp પરિચય" else "WhatsApp Intro",
                fontWeight = FontWeight.Bold
            )
        }

        if (hasRegisteredPhone) {
            OutlinedButton(
                onClick = onCallMember,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("rel_call_member_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, sageAccent),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = sageAccent),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = "Call Member",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isGu) "કોલ" else "Call",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun SameGenerationAccordionCard(
    fromMember: FamilyMember,
    peers: List<SameGenerationPeer>,
    selectedToId: String,
    expanded: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    onToggle: () -> Unit,
    onSelectPeer: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary
    val cardBg = if (isDark) Color(0xFF1F2421) else Color.White
    val border = if (isDark) Color(0xFF33443B) else RelNotionCardBorderLight

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("same_generation_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("same_generation_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = sageAccent.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = "Same Generation",
                            tint = sageAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "મારી પેઢીના સભ્યો" else "Same Generation Members",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isGu) {
                            "${fromMember.displayName(language)} • પેઢી ${fromMember.generation} (${peers.size} સભ્યો)"
                        } else {
                            "${fromMember.displayName(language)} • Gen ${fromMember.generation} (${peers.size} peers)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = sageAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${peers.size}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = sageAccent
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = sageAccent
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = border)
                    if (peers.isEmpty()) {
                        Text(
                            text = if (isGu) "આ પેઢીમાં હાલ અન્ય કોઈ સભ્ય નોંધાયેલ નથી." else "No other members recorded in this generation yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        peers.forEach { peer ->
                            AccordionMemberRow(
                                member = peer.member,
                                badgeText = if (isGu) peer.relationGu else peer.relationEn,
                                isSelected = selectedToId == peer.member.id,
                                isPrimaryHighlight = peer.isDirectSibling,
                                language = language,
                                isDark = isDark,
                                onClick = { onSelectPeer(peer.member) },
                                modifier = Modifier.testTag("same_gen_peer_${peer.member.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ImmediateFamilyAccordionCard(
    fromMember: FamilyMember,
    circleMembers: List<ImmediateFamilyMember>,
    selectedToId: String,
    expanded: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    onToggle: () -> Unit,
    onSelectMember: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary
    val cardBg = if (isDark) Color(0xFF1F2421) else Color.White
    val border = if (isDark) Color(0xFF33443B) else RelNotionCardBorderLight

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("immediate_family_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("immediate_family_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = sageAccent.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Diversity3,
                            contentDescription = "Immediate Family Circle",
                            tint = sageAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "નજીકનો પરિવાર (માતા-પિતા, ભાઈ-બહેન, સંતાનો)" else "Immediate Family Circle",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isGu) {
                            "${fromMember.displayName(language)} • ${circleMembers.size} નજીકના સભ્યો"
                        } else {
                            "${fromMember.displayName(language)} • ${circleMembers.size} close relatives"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = sageAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${circleMembers.size}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = sageAccent
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = sageAccent
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = border)
                    if (circleMembers.isEmpty()) {
                        Text(
                            text = if (isGu) "આ સભ્ય માટે માતા-પિતા, ભાઈ-બહેન કે સંતાનોની કડી હજુ ઉમેરાયેલ નથી." else "No parents, siblings, or children linked for this member yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        circleMembers.forEach { item ->
                            AccordionMemberRow(
                                member = item.member,
                                badgeText = if (isGu) item.relationGu else item.relationEn,
                                isSelected = selectedToId == item.member.id,
                                isPrimaryHighlight = item.groupKey == "PARENT" || item.groupKey == "SPOUSE",
                                language = language,
                                isDark = isDark,
                                onClick = { onSelectMember(item.member) },
                                modifier = Modifier.testTag("immediate_family_${item.member.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccordionMemberRow(
    member: FamilyMember,
    badgeText: String,
    isSelected: Boolean,
    isPrimaryHighlight: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RelSagePrimary
    val rowBg = when {
        isSelected && isDark -> Color(0xFF23382D)
        isSelected -> RelSageIvoryBg
        isDark -> Color(0xFF141B18)
        else -> RelNotionSubsurfaceLight
    }
    val rowBorder = if (isSelected) sageAccent else if (isDark) Color(0xFF2F4539) else RelNotionCardBorderLight

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = rowBg,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, rowBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VamshvrukshAvatar(
                member = member,
                size = 40.dp,
                borderColor = sageAccent
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = member.displayName(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = true
                )
                val subtitle = listOfNotNull(
                    member.village.takeIf { it.isNotBlank() },
                    member.branchName.takeIf { it.isNotBlank() },
                    if (isGu) "પેઢી ${member.generation}" else "Gen ${member.generation}"
                ).joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (isPrimaryHighlight) RelSagePrimary else sageAccent.copy(alpha = 0.13f)
            ) {
                Text(
                    text = badgeText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isPrimaryHighlight) Color.White else sageAccent
                )
            }
        }
    }
}
