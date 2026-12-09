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
import com.example.BuildConfig
import com.example.data.ActivityLog
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.UserRole
import com.example.domain.FamilyInsightsHelper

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
    onExportJsonBackup: () -> String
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
