package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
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
import com.example.data.AppLanguage
import com.example.data.FamilyAccessMember
import com.example.data.SyncDiagnosticsState
import com.example.data.SyncStatus
import com.example.data.UserRole
import com.example.ui.theme.RoyalMaroon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
        if (syncDiagnostics.isSharedFamilyActive && syncDiagnostics.connectedMemberCount > 0) {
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
 * Global Real-Time Sync & Shared Family Space Center rendered inside Tab 5 (Profile & Settings).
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
    onCreateSharedFamily: (familyName: String, gujaratiName: String, village: String, onDone: () -> Unit) -> Unit,
    onJoinFamilyByCode: (code: String, onDone: () -> Unit) -> Unit,
    onSwitchToPersonalCloud: () -> Unit,
    onUpdateMemberRole: (targetUid: String, role: UserRole, status: String) -> Unit,
    onMigratePersonalToFamily: () -> Unit,
    onMigrateLocalToCloud: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }

    var createEnName by remember { mutableStateOf("Bagla Parivar") }
    var createGuName by remember { mutableStateOf("બગલા પરિવાર") }
    var createVillage by remember { mutableStateOf("") }
    var joinCodeInput by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            icon = { Icon(Icons.Filled.Groups, contentDescription = null, tint = RoyalMaroon) },
            title = {
                Text(
                    if (isGu) "શેર્ડ પરિવાર સ્પેસ બનાવો" else "Create Shared Family Space",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isGu) {
                            "બધા પરિવારજનો અલગ-અલગ ફોન પરથી લાઇવ એકસાથે ડેટા જોઈ અને અપડેટ કરી શકશે. ખાનગી હેલ્થ વોલ્ટ અને વ્યવહાર ડાયરી હંમેશા ખાનગી જ રહેશે."
                        } else {
                            "All family members can view & update family data live across devices. Private Health Vault & Vyavahar Diary always remain strictly personal."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = createGuName,
                        onValueChange = { createGuName = it },
                        label = { Text(if (isGu) "પરિવારનું નામ (ગુજરાતી)" else "Family Name (Gujarati)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_family_gu_input")
                    )
                    OutlinedTextField(
                        value = createEnName,
                        onValueChange = { createEnName = it },
                        label = { Text(if (isGu) "પરિવારનું નામ (English)" else "Family Name (English)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_family_en_input")
                    )
                    OutlinedTextField(
                        value = createVillage,
                        onValueChange = { createVillage = it },
                        label = { Text(if (isGu) "મૂળ ગામ (વૈકલ્પિક)" else "Main Village (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_family_village_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateSharedFamily(createEnName, createGuName, createVillage) {
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                    modifier = Modifier.testTag("confirm_create_family_btn")
                ) {
                    Text(if (isGu) "બનાવો" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }

    if (showJoinDialog) {
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            icon = { Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = RoyalMaroon) },
            title = {
                Text(
                    if (isGu) "ઇન્વાઇટ કોડથી પરિવારમાં જોડાઓ" else "Join Family with Invite Code",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isGu) {
                            "પરિવારના એડમિને આપેલો 8-અક્ષરનો ઇન્વાઇટ કોડ દાખલ કરો (ઉદા. BG7X9K2M)."
                        } else {
                            "Enter the 8-character invite code shared by your family admin (e.g. BG7X9K2M)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { joinCodeInput = it.uppercase().take(16) },
                        label = { Text(if (isGu) "પરિવાર ઇન્વાઇટ કોડ" else "Family Invite Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("join_family_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onJoinFamilyByCode(joinCodeInput) {
                            joinCodeInput = ""
                            showJoinDialog = false
                        }
                    },
                    enabled = joinCodeInput.trim().length >= 6,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                    modifier = Modifier.testTag("confirm_join_family_btn")
                ) {
                    Text(if (isGu) "જોડાઓ" else "Join Live")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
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
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isGu) "ગ્લોબલ લાઇવ સિંક સેન્ટર" else "Global Real-Time Sync Center",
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
                        "હાલમાં એપ લોકલ મોડ (ફોન સ્ટોરેજ) માં ચાલી રહી છે. બધા પરિવારજનો સાથે લાઇવ રીઅલ-ટાઇમ સિંક માટે ઉપરના બટનથી Google લોગિન કરો."
                    } else {
                        "App is currently running in Local Mode (on-device). Sign in with Google above to activate live multi-device family sync."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Live telemetry summary
                val lastSyncedLabel = if (syncDiagnostics.lastSyncedAtMillis > 0L) {
                    timeFormatter.format(Date(syncDiagnostics.lastSyncedAtMillis))
                } else {
                    if (isGu) "હમણાં જ" else "Just now"
                }
                val modeLabel = if (syncDiagnostics.isSharedFamilyActive) {
                    if (isGu) "શેર્ડ પરિવાર ક્લાઉડ (${syncDiagnostics.activeFamilyName.ifBlank { "બગલા પરિવાર" }})"
                    else "Shared Family Cloud (${syncDiagnostics.activeFamilyName.ifBlank { "Bagla Parivar" }})"
                } else {
                    if (isGu) "પર્સનલ ક્લાઉડ (માત્ર તમારું Google એકાઉન્ટ)"
                    else "Personal Cloud (Your Google Account Only)"
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isGu) {
                                "સક્રિય લાઇવ સ્ટ્રીમ્સ: ${syncDiagnostics.activeListenerCount} • છેલ્લું સિંક: $lastSyncedLabel • ઓફલાઇન કેશ: ચાલુ"
                            } else {
                                "Active live streams: ${syncDiagnostics.activeListenerCount} • Last synced: $lastSyncedLabel • Offline cache: ON"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!syncDiagnostics.lastErrorMessage.isNullOrBlank()) {
                            Text(
                                text = syncDiagnostics.lastErrorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (!syncDiagnostics.isSharedFamilyActive) {
                    Text(
                        text = if (isGu) {
                            "અન્ય પરિવારજનો સાથે લાઇવ સભ્ય યાદી, વંશવૃક્ષ, પ્રસંગો અને બિઝનેસ સિંક કરવા શેર્ડ પરિવાર સ્પેસ બનાવો અથવા ઇન્વાઇટ કોડથી જોડાઓ."
                        } else {
                            "Create a Shared Family Space or join with an invite code so all family members sync members, tree, events, and businesses live."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.weight(1f).testTag("open_create_family_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "નવો પરિવાર" else "Create Family")
                        }
                        OutlinedButton(
                            onClick = { showJoinDialog = true },
                            modifier = Modifier.weight(1f).testTag("open_join_family_btn")
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "કોડથી જોડાઓ" else "Join Code")
                        }
                    }
                } else {
                    // Invite Code Strip
                    if (syncDiagnostics.activeJoinCode.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isGu) "પરિવાર ઇન્વાઇટ કોડ (અન્ય સભ્યોને મોકલો)" else "Family Invite Code (Share with Family)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = syncDiagnostics.activeJoinCode,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (copiedNotice) {
                                        Text(
                                            text = if (isGu) "કોડ કોપી થઈ ગયો!" else "Code copied!",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF2E7D32)
                                        )
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(
                                                ClipData.newPlainText("Bagla Parivar Code", syncDiagnostics.activeJoinCode)
                                            )
                                            copiedNotice = true
                                        },
                                        modifier = Modifier.testTag("copy_invite_code_btn")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Invite Code")
                                    }
                                    IconButton(
                                        onClick = {
                                            val msg = if (isGu) {
                                                "જય શ્રી કૃષ્ણ! બગલા પરિવાર એપમાં અમારા શેર્ડ પરિવાર (${syncDiagnostics.activeFamilyName}) સાથે લાઇવ જોડાવા માટે આ ઇન્વાઇટ કોડ વાપરો: ${syncDiagnostics.activeJoinCode}"
                                            } else {
                                                "Join our Bagla Parivar shared space (${syncDiagnostics.activeFamilyName}) with live sync using invite code: ${syncDiagnostics.activeJoinCode}"
                                            }
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(intent, "Share Invite Code")) }
                                        },
                                        modifier = Modifier.testTag("share_invite_code_btn")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share Invite Code")
                                    }
                                }
                            }
                        }
                    }

                    // Connected Members & RBAC Management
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
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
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
                                            Text(
                                                text = accRole.label(language),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (isAdmin && !isSelf && accRole != UserRole.SUPER_ADMIN) {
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
                                                        selected = accRole == targetRole && acc.status == "APPROVED",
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

                    // Switch Space / Join Another
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSwitchToPersonalCloud,
                            modifier = Modifier.weight(1f).testTag("switch_personal_cloud_btn")
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isGu) "પર્સનલ ક્લાઉડ" else "Personal Cloud")
                        }
                        OutlinedButton(
                            onClick = { showJoinDialog = true },
                            modifier = Modifier.weight(1f).testTag("join_another_family_btn")
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isGu) "અન્ય કોડ" else "Join Another")
                        }
                    }
                }

                // Safe One-Tap Migration Buttons (Non-destructive)
                if (syncDiagnostics.canMigratePersonalToFamily || syncDiagnostics.canMigrateLocalToCloud) {
                    HorizontalDivider()
                    Text(
                        text = if (isGu) "સુરક્ષિત વન-ટેપ ડેટા માઇગ્રેશન (કોઈ ડેટા ડિલીટ નહીં થાય)" else "Safe One-Tap Migration (Zero Data Loss)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (syncDiagnostics.canMigratePersonalToFamily) {
                    Button(
                        onClick = onMigratePersonalToFamily,
                        enabled = !isMigrationRunning,
                        modifier = Modifier.fillMaxWidth().testTag("migrate_personal_to_family_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
                    ) {
                        if (isMigrationRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isGu) "મારો પર્સનલ ડેટા શેર્ડ પરિવારમાં લાવો"
                            else "Copy Personal Cloud Data to Shared Family"
                        )
                    }
                }

                if (syncDiagnostics.canMigrateLocalToCloud) {
                    OutlinedButton(
                        onClick = onMigrateLocalToCloud,
                        enabled = !isMigrationRunning,
                        modifier = Modifier.fillMaxWidth().testTag("migrate_local_to_cloud_btn")
                    ) {
                        if (isMigrationRunning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isGu) "ફોનનો લોકલ ડેટા ક્લાઉડમાં સિંક કરો"
                            else "Sync On-Device Local Data to Cloud"
                        )
                    }
                }
            }
        }
    }
}
