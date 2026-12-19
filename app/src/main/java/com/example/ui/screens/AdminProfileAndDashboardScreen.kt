package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import com.example.BuildConfig
import com.example.data.ActivityLog
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.UserRole
import com.example.domain.BaglaIdSystem
import com.example.domain.FamilyInsightsHelper
import com.example.domain.IdGenerationHistoryEntry
import com.example.domain.IdRecordType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Advanced Administrator Profile & Dashboard Section.
 * Displays premium Admin identity card, 5-tier RBAC badge, 10 live KPIs,
 * Pending Approvals, JSON/Text Backup Export, and Activity History feed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminProfileAndDashboardSection(
    adminName: String,
    adminEmail: String?,
    adminId: String,
    role: UserRole,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    branches: List<String>,
    activityLogs: List<ActivityLog>,
    language: AppLanguage,
    onOpenFamilyProfiles: () -> Unit,
    onApproveMember: (String, String) -> Unit,
    onExportJsonBackup: () -> String,
    idGenerationHistory: List<IdGenerationHistoryEntry> = emptyList(),
    currentYearMemberCounter: Int = 0,
    isResettingMemberIdCounter: Boolean = false,
    onResetMemberIdCounter: ((Boolean, String) -> Unit) -> Unit = { cb -> cb(false, "") }
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current

    val maleCount = members.count { it.gender == "MALE" }
    val femaleCount = members.count { it.gender == "FEMALE" }
    val livingCount = members.count { !it.isDeceased }
    val deceasedCount = members.count { it.isDeceased }
    val pendingMembers = members.filter { it.approvalStatus == "PENDING" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Dedicated Premium Admin Profile Card
        Card(
            shape = RoundedCornerShape(22.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = "Admin Profile",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = adminName.ifBlank { if (isGu) "બગલા પરિવાર એડમિન" else "Bagla Parivar Admin" },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = adminEmail ?: (if (isGu) "લોકલ ડિવાઇસ એડમિન" else "Local Device Mode"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondary,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = role.label(language),
                                        color = Color(0xFF2B1800),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    color = Color(0xFF2E7D32),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (isGu) "સક્રિય • Verified" else "Active • Verified",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ID: ${adminId.take(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "App v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // 2. Role-Based Access Control (5 Roles Overview)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "રોલ આધારિત એક્સેસ કંટ્રોલ (RBAC)" else "Role-Based Access Control",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserRole.entries.forEach { r ->
                        val active = r == role
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = r.label(language),
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Comprehensive Admin KPI Dashboard Grid
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isGu) "એડમિન ડેશબોર્ડ આંકડાકીય સારાંશ" else "Admin Dashboard Analytics",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminMetricTile(if (isGu) "કુલ સભ્યો" else "Members", "${members.size}", Modifier.weight(1f))
                    AdminMetricTile(if (isGu) "પરિવાર પ્રોફાઇલ" else "Families", "${familyProfiles.size}", Modifier.weight(1f))
                    AdminMetricTile(if (isGu) "શાખાઓ" else "Branches", "${branches.size}", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminMetricTile(if (isGu) "પુરુષ" else "Male", "$maleCount", Modifier.weight(1f))
                    AdminMetricTile(if (isGu) "સ્ત્રી" else "Female", "$femaleCount", Modifier.weight(1f))
                    AdminMetricTile(if (isGu) "મંજૂરી બાકી" else "Pending", "${pendingMembers.size}", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminMetricTile(if (isGu) "હયાત સભ્યો" else "Living", "$livingCount", Modifier.weight(1f))
                    AdminMetricTile(if (isGu) "સ્વર્ગસ્થ" else "Deceased", "$deceasedCount", Modifier.weight(1f))
                    AdminMetricTile(if (isGu) "પ્રવૃત્તિ લોગ" else "Logs", "${activityLogs.size}", Modifier.weight(1f))
                }
            }
        }

        // 3b. Admin-Only Family ID & Member ID System Dashboard
        AdminIdSystemManagementCard(
            familyProfiles = familyProfiles,
            members = members,
            idGenerationHistory = idGenerationHistory,
            language = language,
            currentYearMemberCounter = currentYearMemberCounter,
            isResettingMemberIdCounter = isResettingMemberIdCounter,
            onResetMemberIdCounter = onResetMemberIdCounter
        )

        // 4. Admin Management Actions (Family Profiles & Data Export/Backup)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = onOpenFamilyProfiles,
                modifier = Modifier.weight(1f).testTag("admin_manage_families_button")
            ) {
                Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isGu) "પરિવાર પ્રોફાઇલ" else "Families")
            }
            OutlinedButton(
                onClick = {
                    val report = FamilyInsightsHelper.buildDirectoryExportReport(members, language)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "BAGLA PARIVAR Report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Export Report")) }
                },
                modifier = Modifier.weight(1f).testTag("admin_export_report_button")
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isGu) "રિપોર્ટ શેર" else "Report")
            }
        }

        OutlinedButton(
            onClick = {
                val backupJson = onExportJsonBackup()
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_SUBJECT, "BAGLA PARIVAR JSON Backup")
                    putExtra(Intent.EXTRA_TEXT, backupJson)
                }
                runCatching { context.startActivity(Intent.createChooser(intent, "Export JSON Backup")) }
            },
            modifier = Modifier.fillMaxWidth().testTag("admin_export_json_backup_button")
        ) {
            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isGu) "સંપૂર્ણ પરિવાર ડેટા JSON બેકઅપ એક્સપોર્ટ કરો" else "Export Complete Family Data JSON Backup")
        }

        // 5. Pending Member Approvals Queue (Approve / Request Correction / Reject)
        val reviewMembers = members.filter {
            it.approvalStatus == "PENDING" || it.approvalStatus == "CORRECTION_REQUESTED"
        }
        if (reviewMembers.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isGu) "મંજૂરી માટે બાકી સભ્યો (${reviewMembers.size})" else "Pending Approvals (${reviewMembers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    reviewMembers.forEach { m ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(m.displayName(language), fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${m.branchName} • ${m.primaryLocation()} • ${m.approvalStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { onApproveMember(m.id, "APPROVED") },
                                        modifier = Modifier.testTag("approve_member_${m.id}")
                                    ) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isGu) "મંજૂર" else "Approve")
                                    }
                                    OutlinedButton(
                                        onClick = { onApproveMember(m.id, "CORRECTION_REQUESTED") },
                                        modifier = Modifier.testTag("correction_member_${m.id}")
                                    ) {
                                        Text(if (isGu) "સુધારો માંગો" else "Correction")
                                    }
                                    OutlinedButton(
                                        onClick = { onApproveMember(m.id, "REJECTED") },
                                        modifier = Modifier.testTag("reject_member_${m.id}")
                                    ) {
                                        Text(
                                            text = if (isGu) "નામંજૂર" else "Reject",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Recent Activity Logs Feed
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "તાજેતરની એડમિન / પરિવાર પ્રવૃત્તિઓ" else "Recent Activity History",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (activityLogs.isEmpty()) {
                    Text(
                        text = if (isGu) "હજી કોઈ પ્રવૃત્તિ લોગ નોંધાયેલ નથી." else "No activity recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    activityLogs.take(8).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(
                                    "${log.action} • ${log.actorName.ifBlank { "System" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminIdSystemManagementCard(
    familyProfiles: List<FamilyProfile>,
    members: List<FamilyMember>,
    idGenerationHistory: List<IdGenerationHistoryEntry>,
    language: AppLanguage,
    currentYearMemberCounter: Int = 0,
    isResettingMemberIdCounter: Boolean = false,
    onResetMemberIdCounter: ((Boolean, String) -> Unit) -> Unit = { cb -> cb(false, "") }
) {
    val isGu = language == AppLanguage.GUJARATI
    var idSearchQuery by remember { mutableStateOf("") }
    var validationCheckCount by remember { mutableIntStateOf(0) }
    val timeFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val report = remember(familyProfiles, members, idGenerationHistory, validationCheckCount) {
        BaglaIdSystem.buildValidationReport(
            families = familyProfiles,
            members = members,
            history = idGenerationHistory
        )
    }

    val cleanQuery = idSearchQuery.trim()
    val matchedFamilies = remember(cleanQuery, familyProfiles) {
        if (cleanQuery.isEmpty()) {
            emptyList()
        } else {
            familyProfiles.filter { fp ->
                fp.familyCode.contains(cleanQuery, ignoreCase = true) ||
                    fp.familyName.contains(cleanQuery, ignoreCase = true) ||
                    fp.gujaratiFamilyName.contains(cleanQuery, ignoreCase = true)
            }.take(6)
        }
    }
    val matchedMembers = remember(cleanQuery, members) {
        if (cleanQuery.isEmpty()) {
            emptyList()
        } else {
            members.filter { m ->
                m.memberCode.contains(cleanQuery, ignoreCase = true) ||
                    m.familyCode.contains(cleanQuery, ignoreCase = true) ||
                    m.fullName.contains(cleanQuery, ignoreCase = true) ||
                    m.gujaratiName.contains(cleanQuery, ignoreCase = true)
            }.take(8)
        }
    }

    val royalMaroon = Color(0xFF4A0E17)
    val warmGold = Color(0xFFD4A017)
    val healthyGreen = Color(0xFF1B873F)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_id_system_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, warmGold.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Badge,
                        contentDescription = null,
                        tint = royalMaroon
                    )
                    Text(
                        text = if (isGu) "Family & Member ID સિસ્ટમ" else "Family & Member ID System",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = royalMaroon
                    )
                }
                Surface(
                    color = royalMaroon,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "ADMIN",
                        color = Color(0xFFFDE68A),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // 1. KPI Counters Row (Total Families, Total Members, Current Year Registrations)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminMetricTile(
                    label = if (isGu) "કુલ પરિવાર" else "Total Families",
                    value = "${report.totalFamiliesRegistered}",
                    modifier = Modifier.weight(1f)
                )
                AdminMetricTile(
                    label = if (isGu) "કુલ સભ્યો" else "Total Members",
                    value = "${report.totalMembersRegistered}",
                    modifier = Modifier.weight(1f)
                )
                AdminMetricTile(
                    label = if (isGu) "${report.currentYear} સભ્યો" else "${report.currentYear} Reg.",
                    value = "${report.currentYearMembersRegistered}",
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Last Generated Family ID & Member ID
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = royalMaroon.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, warmGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = if (isGu) "છેલ્લો Family ID" else "Last Family ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = report.lastGeneratedFamilyId.ifBlank { "BF-0000" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = royalMaroon,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1.35f),
                    shape = RoundedCornerShape(12.dp),
                    color = royalMaroon.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, warmGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = if (isGu) "છેલ્લો Member ID" else "Last Member ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = com.example.domain.displayOrDash(report.lastGeneratedMemberId),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = royalMaroon,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2b. One-Tap Member ID Counter Reset (Spark Free Plan — Client-Side Atomic Transaction)
            MemberIdCounterResetSection(
                currentYearMemberCounter = currentYearMemberCounter,
                isResetting = isResettingMemberIdCounter,
                language = language,
                onResetMemberIdCounter = onResetMemberIdCounter
            )

            // 3. Family ID & Member ID Search
            OutlinedTextField(
                value = idSearchQuery,
                onValueChange = { idSearchQuery = it },
                label = {
                    Text(
                        if (isGu) "Family ID (BF-0001) અથવા Member ID (BPM-2026-...) શોધો"
                        else "Search Family ID (BF-0001) or Member ID (BPM-2026-...)"
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (idSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { idSearchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_id_search_input")
            )

            if (cleanQuery.isNotEmpty()) {
                if (matchedFamilies.isEmpty() && matchedMembers.isEmpty()) {
                    Text(
                        text = if (isGu) "\"$cleanQuery\" માટે કોઈ Family ID અથવા Member ID મળ્યો નથી."
                        else "No matching Family ID or Member ID found for \"$cleanQuery\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchedFamilies.forEach { fp ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = fp.displayTitle(language),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isGu) "પરિવાર • ${fp.mainVillage.ifBlank { "રાણેસરી" }}" else "Family • ${fp.mainVillage.ifBlank { "Ranesari" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(color = royalMaroon, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = fp.familyCode.ifBlank { "BF-0001" },
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        matchedMembers.forEach { m ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.displayName(language),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Family ID: ${com.example.domain.displayOrDash(m.familyCode)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = com.example.domain.displayOrDash(m.memberCode),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Duplicate ID Validation & Health Status
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (report.isHealthy) healthyGreen.copy(alpha = 0.11f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                border = BorderStroke(
                    1.dp,
                    if (report.isHealthy) healthyGreen.copy(alpha = 0.4f) else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (report.isHealthy) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (report.isHealthy) healthyGreen else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (report.isHealthy) {
                                    if (isGu) "0 ડુપ્લિકેટ Family ID • 0 ડુપ્લિકેટ Member ID"
                                    else "0 Duplicate Family IDs • 0 Duplicate Member IDs"
                                } else {
                                    if (isGu) "ડુપ્લિકેટ/અમાન્ય ID મળ્યા: Family(${report.duplicateFamilyIds.size + report.invalidFamilyIds.size}), Member(${report.duplicateMemberIds.size + report.invalidMemberIds.size})"
                                    else "Issues found: Family(${report.duplicateFamilyIds.size + report.invalidFamilyIds.size}), Member(${report.duplicateMemberIds.size + report.invalidMemberIds.size})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (report.isHealthy) healthyGreen else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (!report.isHealthy) {
                        val details = buildList {
                            if (report.duplicateFamilyIds.isNotEmpty()) add("Dup Family: ${report.duplicateFamilyIds.joinToString()}")
                            if (report.duplicateMemberIds.isNotEmpty()) add("Dup Member: ${report.duplicateMemberIds.joinToString()}")
                            if (report.invalidFamilyIds.isNotEmpty()) add("Invalid Family: ${report.invalidFamilyIds.joinToString()}")
                            if (report.invalidMemberIds.isNotEmpty()) add("Invalid Member: ${report.invalidMemberIds.joinToString()}")
                        }.joinToString(" • ")
                        Text(
                            text = details,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OutlinedButton(
                        onClick = { validationCheckCount++ },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_validate_ids_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) {
                                if (validationCheckCount == 0) "ડુપ્લિકેટ ID વેલિડેશન ચલાવો"
                                else "વેલિડેશન પૂર્ણ (#$validationCheckCount) • ફરી ચકાસો"
                            } else {
                                if (validationCheckCount == 0) "Run Duplicate ID Validation"
                                else "Validation Passed (#$validationCheckCount) • Re-check"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 5. ID Generation Year-wise Records
            if (report.yearWiseRecords.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = royalMaroon,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isGu) "વર્ષ મુજબ ID જનરેશન રેકોર્ડ (${report.yearWiseRecords.size})"
                        else "ID Generation Year-wise Records (${report.yearWiseRecords.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = royalMaroon
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("admin_year_wise_id_records")
                ) {
                    report.yearWiseRecords.forEach { yrRecord ->
                        Surface(
                            color = royalMaroon.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, warmGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isGu) "વર્ષ ${yrRecord.year} • ${yrRecord.memberCount} સભ્યો"
                                        else "Year ${yrRecord.year} • ${yrRecord.memberCount} Members",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = royalMaroon
                                    )
                                    Text(
                                        text = if (isGu) "છેલ્લો Member ID: ${com.example.domain.displayOrDash(yrRecord.lastGeneratedMemberId)}"
                                        else "Last Member ID: ${com.example.domain.displayOrDash(yrRecord.lastGeneratedMemberId)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = warmGold.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "#%04d", yrRecord.lastSerial),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = royalMaroon,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. ID Generation History
            HorizontalDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = royalMaroon,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isGu) "ID જનરેશન હિસ્ટ્રી (${report.history.size})" else "ID Generation History (${report.history.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = royalMaroon
                )
            }

            if (report.history.isEmpty()) {
                Text(
                    text = if (isGu) "નવા પરિવાર અથવા સભ્યની નોંધણી થતા જ કાયમી ID હિસ્ટ્રી અહીં નોંધાશે."
                    else "Permanent Family & Member ID allocations will appear here as new records are created.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.history.take(10).forEach { entry ->
                        val isFamily = entry.type == IdRecordType.FAMILY
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.allocatedId,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = royalMaroon
                                    )
                                    Text(
                                        text = buildString {
                                            append(entry.displayName.ifBlank { if (isFamily) "Family" else "Member" })
                                            if (entry.createdAtMillis > 0L) {
                                                append(" • ")
                                                append(timeFormatter.format(Date(entry.createdAtMillis)))
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = if (isFamily) warmGold.copy(alpha = 0.25f) else royalMaroon.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (isFamily) "FAMILY" else "MEMBER",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = royalMaroon,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

@Composable
internal fun MemberIdCounterResetSection(
    currentYearMemberCounter: Int,
    isResetting: Boolean,
    language: AppLanguage,
    onResetMemberIdCounter: ((Boolean, String) -> Unit) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var showConfirmDialog by remember { mutableStateOf(false) }
    var resetFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val nextSerialFormatted = remember(currentYearMemberCounter) {
        String.format(Locale.US, "%04d", (currentYearMemberCounter + 1).coerceAtLeast(1))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("member_id_counter_reset_section"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isGu) "આગળનો Member ID ક્રમ" else "Next Member ID Serial",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "#$nextSerialFormatted",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                            .testTag("next_member_id_serial_badge")
                    )
                }
            }

            Text(
                text = if (isGu) {
                    "નવા ઉમેરાતા સભ્યો (નવો સભ્ય / AI Agent) માટે ક્રમ 0001 થી ફરી શરૂ કરવા નીચે ક્લિક કરો. જૂના સભ્યોના રેકોર્ડ સુરક્ષિત રહેશે."
                } else {
                    "Reset the sequence counter to 0 so the next added member (New Member / AI Agent) starts from 0001. Existing member records stay untouched."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = { showConfirmDialog = true },
                enabled = !isResetting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_reset_member_id_counter_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            ) {
                if (isResetting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "Member ID કાઉન્ટર રીસેટ થઈ રહ્યું છે..." else "Resetting Member ID Counter...",
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = if (isGu) "Member ID નંબરિંગ રીસેટ કરો" else "Reset Member ID numbering",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) {
                            "🔄 Member ID નંબરિંગ રીસેટ કરો (Start from 0001)"
                        } else {
                            "🔄 Reset Member ID Numbering (Start from 0001)"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            resetFeedback?.let { (success, message) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (success) {
                        Color(0xFF1B873F).copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (success) Color(0xFF1B873F) else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("member_id_reset_feedback_text")
                    )
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isResetting) showConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = if (isGu) {
                        "Member ID નંબરિંગ રીસેટ કરવું છે?"
                    } else {
                        "Reset Member ID Numbering?"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isGu) {
                        "આ વિકલ્પ Firestore Member ID કાઉન્ટરને 0 પર રીસેટ કરશે જેથી હવે પછી ઉમેરાતા પ્રથમ નવા સભ્યને 0001 થી ક્રમશઃ નંબર (0001 → 0002 → 0003...) મળશે.\n\nહાલના કોઈ પણ સભ્યનો ડેટા ડિલીટ કે બદલાશે નહીં અને ડુપ્લિકેટ ID આપમેળે ટાળવામાં આવશે."
                    } else {
                        "This will reset the Firestore Member ID counter to 0 so the very next newly added member starts fresh from 0001 sequentially (0001 → 0002 → 0003...).\n\nNo existing members will be deleted or modified, and duplicate IDs are automatically prevented."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onResetMemberIdCounter { ok, msg ->
                            resetFeedback = ok to msg
                        }
                    },
                    modifier = Modifier.testTag("confirm_reset_member_id_counter_btn")
                ) {
                    Text(if (isGu) "હા, 0001 થી રીસેટ કરો" else "Yes, Reset to 0001")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_reset_member_id_counter_btn")
                ) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

