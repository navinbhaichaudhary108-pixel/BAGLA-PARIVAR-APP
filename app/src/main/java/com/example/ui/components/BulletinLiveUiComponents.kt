package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.domain.BulletinNotificationHelper
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.delay

/**
 * Sleek Notion-inspired Royal Sage-Green (#1E4635) floating slide-down banner
 * displayed over the active screen when a new family bulletin notice arrives live.
 * Auto-dismisses after 8 seconds unless the notice is urgent (blood need / SOS).
 */
@Composable
fun LiveNoticeSlideDownBanner(
    notice: CommunityRecord,
    language: AppLanguage,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val meta = BulletinNotificationHelper.categoryDisplayInfo(notice, isGu)
    val noticeTitle = notice.displayTitle(language).ifBlank { meta.label }
    val previewLine = buildString {
        val details = notice.details.trim().replace("\n", " ")
        if (details.isNotBlank()) {
            append(details)
        } else if (notice.location.isNotBlank()) {
            append(notice.location.trim())
        }
        if (notice.subtitle.isNotBlank()) {
            if (isNotEmpty()) append(" • ")
            append("👤 ${notice.subtitle.trim()}")
        }
    }

    LaunchedEffect(notice.id, meta.isUrgent) {
        if (!meta.isUrgent) {
            delay(BulletinNotificationHelper.AUTO_DISMISS_MILLIS)
            onDismiss()
        }
    }

    val containerBg = if (meta.isUrgent) Color(0xFF3E181B) else RoyalSageGreen
    val borderColor = if (meta.isUrgent) Color(0xFFFCA5A5).copy(alpha = 0.7f) else Color(0xFFC5A059).copy(alpha = 0.72f)
    val badgeBg = if (meta.isUrgent) Color(0xFFDC2626) else Color.White.copy(alpha = 0.16f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 580.dp)
            .clickable(onClick = onOpen)
            .testTag("live_notice_slide_banner"),
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        border = BorderStroke(1.2.dp, borderColor),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = meta.label,
                            tint = Color(0xFFF7D56B),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${meta.emoji} ${meta.label}",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("live_notice_dismiss_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isGu) "બંધ કરો" else "Dismiss",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = noticeTitle,
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (previewLine.isNotBlank()) {
                        Text(
                            text = previewLine,
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = onOpen,
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = Color.White,
                        contentColor = RoyalSageGreen
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("live_notice_open_btn")
                ) {
                    Text(
                        text = if (isGu) "જુઓ" else "Open",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Dismissible Pinned Announcement Strip rendered at the top of HomeScreen
 * whenever an active bulletin has Pin at Top enabled (`verified == true`).
 */
@Composable
fun PinnedAnnouncementStrip(
    notice: CommunityRecord,
    language: AppLanguage,
    darkTheme: Boolean,
    onOpenBulletin: () -> Unit,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val meta = BulletinNotificationHelper.categoryDisplayInfo(notice, isGu)
    val sageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen
    val bgColor = if (darkTheme) Color(0xFF1A2620) else Color(0xFFF4F8F5)
    val borderColor = if (darkTheme) Color(0xFF395848) else RoyalSageGreen.copy(alpha = 0.55f)
    val titleColor = if (darkTheme) Color(0xFFF8FAFC) else DeepInk
    val subtitleColor = if (darkTheme) Color(0xFFA7B5AD) else HomeMutedGray

    val bodyText = notice.details.trim().replace("\n", " ").ifBlank { notice.subtitle.trim() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenBulletin)
            .testTag("home_pinned_notice_strip"),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (darkTheme) 1.dp else 1.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = sageAccent,
                shape = CircleShape,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = if (isGu) "પિન કરેલ સૂચના" else "Pinned Notice",
                        tint = if (darkTheme) Color(0xFF11221A) else Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "📌 ${meta.emoji} ${meta.label}",
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = sageAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = notice.displayTitle(language).ifBlank { meta.label },
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (bodyText.isNotBlank()) {
                    Text(
                        text = bodyText,
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 12.sp,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = sageAccent,
                modifier = Modifier.size(18.dp)
            )
            IconButton(
                onClick = { onDismiss(notice.id) },
                modifier = Modifier.testTag("pinned_notice_dismiss_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = if (isGu) "પિન સૂચના છુપાવો" else "Dismiss Pinned Notice",
                    tint = subtitleColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
