package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.FamilyAccessMember
import com.example.data.ForceSyncResult
import com.example.data.SyncDiagnosticsState
import com.example.data.SyncStatus
import com.example.data.UserRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val GlobalSyncGreenText = Color(0xFF1B5E20)
private val GlobalSyncGreenDot = Color(0xFF2E7D32)
private val GlobalSyncGreenBg = Color(0xFFE8F5E9)
private val GlobalSyncGreenBorder = Color(0xFF4CAF50)

/**
 * Compact live status pill for the HomeScreen hero banner.
 * Reflects real Firestore SnapshotMetadata (`isFromCache` / `hasPendingWrites`) in real time.
 */
@Composable
fun LiveSyncStatusPill(
    syncDiagnostics: SyncDiagnosticsState,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (dotColor, bgColor, icon) = when (syncDiagnostics.status) {
        SyncStatus.ONLINE_SYNCED -> Triple(Color(0xFF4CAF50), Color(0xFF1B5E20).copy(alpha = 0.85f), Icons.Filled.CloudDone)
        SyncStatus.SYNCING -> Triple(Color(0xFFFFD54F), Color(0xFF795548).copy(alpha = 0.85f), Icons.Filled.CloudSync)
        SyncStatus.OFFLINE_CACHED -> Triple(Color(0xFF90CAF9), Color(0xFF263238).copy(alpha = 0.85f), Icons.Filled.CloudOff)
        SyncStatus.LOCAL_ONLY -> Triple(Color(0xFFFFB74D), Color(0xFF4E342E).copy(alpha = 0.85f), Icons.Filled.PhoneAndroid)
        SyncStatus.ERROR -> Triple(Color(0xFFEF5350), Color(0xFFB71C1C).copy(alpha = 0.85f), Icons.Filled.ErrorOutline)
    }

    val labelText = buildString {
        append(syncDiagnostics.status.label(language))
        if (syncDiagnostics.status == SyncStatus.ONLINE_SYNCED &&
            syncDiagnostics.isSharedFamilyActive &&
            syncDiagnostics.connectedMemberCount > 0
        ) {
            append(" • ${syncDiagnostics.connectedMemberCount}")
        }
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("home_live_sync_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = labelText,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Global Bagla Parivar Real-Time Sync Card rendered inside Tab 5 (Profile & Settings).
 * All authenticated Google accounts sync live in `families/bagla_parivar_global` with zero invite codes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedFamilySyncCard(
    language: AppLanguage,
    isLocalMode: Boolean,
    isAdmin: Boolean,
    currentUserId: String,
    syncDiagnostics: SyncDiagnosticsState,
    familyAccessMembers: List<FamilyAccessMember>,
    isMigrationRunning: Boolean,
    onUpdateMemberRole: (targetUid: String, role: UserRole, status: String) -> Unit,
    onTriggerGlobalSyncCheck: () -> Unit = {},
    forceSyncResult: ForceSyncResult? = null,
    onDismissForceSyncResult: () -> Unit = {}
) {
    val isGu = language == AppLanguage.GUJARATI
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    if (forceSyncResult != null) {
        AlertDialog(
            onDismissRequest = onDismissForceSyncResult,
            icon = {
                Icon(
                    imageVector = if (forceSyncResult.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                    contentDescription = if (forceSyncResult.success) "Sync Complete" else "Sync Failed",
                    tint = if (forceSyncResult.success) GlobalSyncGreenDot else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (forceSyncResult.success) {
                        if (isGu) "લાઇવ સિંક પૂર્ણ થયું" else "Live Sync Complete"
                    } else {
                        if (isGu) "સિંક નિષ્ફળ (Firestore Error)" else "Sync Failed (Firestore Error)"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (forceSyncResult.success) {
                        Text(
                            text = if (isGu) {
                                "સફળતાપૂર્વક સિંક થયું! કુલ ${forceSyncResult.totalCloudMembers} સભ્યો ગ્લોબલ ક્લાઉડમાં સુરક્ષિત છે."
                            } else {
                                "Synced successfully! Total ${forceSyncResult.totalCloudMembers} members are safely stored in Global Cloud."
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = GlobalSyncGreenText
                        )
                        if (forceSyncResult.pushedMembers > 0) {
                            Text(
                                text = if (isGu) {
                                    "નવા અપલોડ થયેલા સભ્યો: ${forceSyncResult.pushedMembers}"
                                } else {
                                    "Newly uploaded members: ${forceSyncResult.pushedMembers}"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (forceSyncResult.otherRecordsSynced > 0) {
                            Text(
                                text = if (isGu) {
                                    "અન્ય મર્જ થયેલા રેકોર્ડ્સ (પ્રસંગ/બિઝનેસ/સૂચના): ${forceSyncResult.otherRecordsSynced}"
                                } else {
                                    "Other merged records (events/businesses/bulletins): ${forceSyncResult.otherRecordsSynced}"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = if (forceSyncResult.usedRestFallback) {
                                "Cloud Firestore REST API • families/bagla_parivar_global/members"
                            } else {
                                "Firestore Live SDK • families/bagla_parivar_global/members"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = forceSyncResult.errorMessage
                                ?: if (isGu) "ક્લાઉડ સિંક થઈ શક્યું નથી." else "Cloud sync failed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissForceSyncResult,
                    modifier = Modifier.testTag("force_sync_dialog_ok_btn")
                ) {
                    Text(if (isGu) "બરાબર" else "OK")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        tint = GlobalSyncGreenDot
                    )
                    Text(
                        text = if (isGu) "ગ્લોબલ લાઇવ સિંક" else "Global Live Sync",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                LiveSyncStatusPill(
                    syncDiagnostics = syncDiagnostics,
                    language = language,
                    onClick = {}
                )
            }

            if (isLocalMode) {
                Text(
                    text = if (isGu) {
                        "હાલમાં એપ લોકલ મોડ (ફોન સ્ટોરેજ) માં ચાલી રહી છે. ગ્લોબલ બગલા પરિવાર સાથે લાઇવ સિંક કરવા માટે ઉપરના બટનથી Google લોગિન કરો."
                    } else {
                        "App is currently running in Local Mode (on-device). Sign in with Google above to join Global Bagla Parivar live sync automatically."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Pending Approval Notice OR Green Global Live Status Badge
                if (syncDiagnostics.isPendingApproval) {
                    Surface(
                        color = Color(0xFFFFF8E1),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFFFB300).copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_pending_approval_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = "Pending Admin Approval",
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isGu) {
                                    "⏳ એડમિન મંજૂરી બાકી છે — તમે તમારી પ્રાથમિક સભ્ય નોંધણી મોકલી શકો છો. મંજૂરી મળતાં જ પરિવારનો સંપૂર્ણ ડેટા ઓટોમેટિક ખુલી જશે."
                                } else {
                                    "⏳ Pending Admin Approval — You may submit your initial member registration profile. Full family sync unlocks automatically once an Admin approves your account."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFBF360C),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Surface(
                        color = GlobalSyncGreenBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlobalSyncGreenBorder.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_live_sync_badge")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(GlobalSyncGreenDot)
                            )
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = "Global Live Sync Active",
                                tint = GlobalSyncGreenDot,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isGu) {
                                    "ગ્લોબલ બગલા પરિવાર • લાઇવ સિંક ચાલુ (બધા સભ્યો જોડાયેલા છે)"
                                } else {
                                    "Global Bagla Parivar • Live Sync Active (All Members Connected)"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = GlobalSyncGreenText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Prominent Firestore Error Banner whenever a read/write fails
                val activeError = syncDiagnostics.effectiveErrorMessage
                if (!activeError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_sync_error_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Firestore Sync Error",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isGu) "ક્લાઉડ સિંક એરર (Firestore)" else "Cloud Sync Error (Firestore)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = activeError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                // Live telemetry summary
                val lastSyncedLabel = if (syncDiagnostics.lastSyncedAtMillis > 0L) {
                    timeFormatter.format(Date(syncDiagnostics.lastSyncedAtMillis))
                } else {
                    if (isGu) "હમણાં જ" else "Just now"
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val modeLabel = if (syncDiagnostics.isRestFallbackActive) {
                            if (isGu) "REST લાઇવ સિંક (5s)" else "REST Live Sync (5s)"
                        } else {
                            if (isGu) "લાઇવ સ્ટ્રીમ ચાલુ" else "Live Stream ON"
                        }
                        Text(
                            text = if (isGu) {
                                "સક્રિય લાઇવ સ્ટ્રીમ્સ: ${syncDiagnostics.activeListenerCount} • છેલ્લું સિંક: $lastSyncedLabel • $modeLabel"
                            } else {
                                "Active live streams: ${syncDiagnostics.activeListenerCount} • Last synced: $lastSyncedLabel • $modeLabel"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isMigrationRunning) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = GlobalSyncGreenDot
                                )
                                Text(
                                    text = if (isGu) "families/bagla_parivar_global/members સાથે લાઇવ સિંક થઈ રહ્યું છે..." else "Syncing live with families/bagla_parivar_global/members...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GlobalSyncGreenDot,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Connected Family Accounts & Admin Role Controls
                if (familyAccessMembers.isNotEmpty()) {
                    Text(
                        text = if (isGu) {
                            "જોડાયેલા પરિવારજનો (${familyAccessMembers.size})"
                        } else {
                            "Connected Family Accounts (${familyAccessMembers.size})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        familyAccessMembers.take(12).forEach { acc ->
                            val accRole = acc.resolvedRole()
                            val isSelf = acc.uid == currentUserId || acc.id == currentUserId
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = acc.displayName.ifBlank { acc.email.ifBlank { acc.uid.take(8) } } +
                                                    if (isSelf) (if (isGu) " (તમે)" else " (You)") else "",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (acc.email.isNotBlank()) {
                                                Text(
                                                    text = acc.email,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = accRole.label(language),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (acc.isApprovedMember()) GlobalSyncGreenDot else Color(0xFFE65100),
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (!acc.isApprovedMember()) {
                                                Text(
                                                    text = if (isGu) "⏳ મંજૂરી બાકી" else "⏳ Pending",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFE65100),
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    if (isAdmin && !isSelf && accRole != UserRole.SUPER_ADMIN) {
                                        if (!acc.isApprovedMember()) {
                                            Button(
                                                onClick = {
                                                    onUpdateMemberRole(
                                                        acc.uid.ifBlank { acc.id },
                                                        UserRole.FAMILY_MEMBER,
                                                        "APPROVED"
                                                    )
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("approve_access_member_${acc.uid.ifBlank { acc.id }}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isGu) "✓ મંજૂર કરો (Approve Member)" else "✓ Approve Member")
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            listOf(
                                                UserRole.ADMIN,
                                                UserRole.FAMILY_MEMBER,
                                                UserRole.READ_ONLY_MEMBER
                                            ).forEach { targetRole ->
                                                FilterChip(
                                                    selected = accRole == targetRole && acc.isApprovedMember(),
                                                    onClick = {
                                                        onUpdateMemberRole(
                                                            acc.uid.ifBlank { acc.id },
                                                            targetRole,
                                                            "APPROVED"
                                                        )
                                                    },
                                                    label = { Text(targetRole.label(language)) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Manual non-destructive re-sync check (re-runs automatic local/personal merge if desired)
                OutlinedButton(
                    onClick = onTriggerGlobalSyncCheck,
                    enabled = !isMigrationRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_resync_check_btn")
                ) {
                    if (isMigrationRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isGu) "જૂનો ડેટા ફરી ચકાસીને સિંક કરો"
                        else "Re-check & Sync Legacy Data"
                    )
                }
            }
        }
    }
}
