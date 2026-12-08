package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppBuild
import com.example.data.AppLanguage
import com.example.data.AppRelease
import com.example.ui.theme.RoyalMaroon

@Composable
fun RegisterReleaseDialog(
    language: AppLanguage,
    nextVersionCode: Long,
    onDismiss: () -> Unit,
    onCreate: (AppRelease) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var versionName by remember { mutableStateOf("1.0.$nextVersionCode") }
    var versionCodeText by remember { mutableStateOf(nextVersionCode.toString()) }
    var buildNumberText by remember { mutableStateOf(nextVersionCode.toString()) }
    var buildType by remember { mutableStateOf("RELEASE") }
    var releaseStatus by remember { mutableStateOf("PUBLISHED") }
    var apkUrl by remember { mutableStateOf("https://github.com/baglaparivar/android/releases/download/v1.0.$nextVersionCode/bagla-parivar-v1.0.$nextVersionCode.apk") }
    var apkSizeText by remember { mutableStateOf("14.5") }
    var sha256 by remember { mutableStateOf("") }
    var releaseNotes by remember { mutableStateOf("") }
    var minSupportedText by remember { mutableStateOf("1") }
    var markLatest by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "નવું APK રિલીઝ રજિસ્ટર કરો" else "Register APK Release") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = versionName,
                        onValueChange = { versionName = it },
                        label = { Text(if (isGu) "વર્ઝન નામ *" else "Version Name *") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = versionCodeText,
                        onValueChange = { versionCodeText = it.filter { c -> c.isDigit() } },
                        label = { Text(if (isGu) "કોડ *" else "Code *") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = buildType == "RELEASE",
                        onClick = { buildType = "RELEASE" },
                        label = { Text("Signed Release") }
                    )
                    FilterChip(
                        selected = buildType == "DEBUG",
                        onClick = { buildType = "DEBUG" },
                        label = { Text("Debug APK") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = releaseStatus == "PUBLISHED",
                        onClick = { releaseStatus = "PUBLISHED" },
                        label = { Text("PUBLISHED") }
                    )
                    FilterChip(
                        selected = releaseStatus == "DRAFT",
                        onClick = { releaseStatus = "DRAFT" },
                        label = { Text("DRAFT") }
                    )
                }

                OutlinedTextField(
                    value = apkUrl,
                    onValueChange = {
                        apkUrl = it
                        validationError = null
                    },
                    label = { Text(if (isGu) "HTTPS APK ડાઉનલોડ URL *" else "HTTPS APK Download URL *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = apkSizeText,
                        onValueChange = { apkSizeText = it },
                        label = { Text("APK Size (MB)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minSupportedText,
                        onValueChange = { minSupportedText = it.filter { c -> c.isDigit() } },
                        label = { Text(if (isGu) "ન્યૂનતમ વર્ઝન કોડ" else "Min Version Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = buildNumberText,
                    onValueChange = { buildNumberText = it.filter { c -> c.isDigit() } },
                    label = { Text(if (isGu) "બિલ્ડ નંબર" else "Build Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = sha256,
                    onValueChange = { sha256 = it },
                    label = { Text("SHA-256 Checksum") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = releaseNotes,
                    onValueChange = { releaseNotes = it },
                    label = { Text(if (isGu) "રિલીઝ નોટ્સ (નવું શું છે)" else "Release Notes (What's New)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = markLatest, onCheckedChange = { markLatest = it })
                    Text(
                        text = if (isGu) "આ વર્ઝનને લેટેસ્ટ (Latest) તરીકે સેટ કરો" else "Mark as Latest Release",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val url = apkUrl.trim()
                    if (!url.startsWith("https://")) {
                        validationError = if (isGu) {
                            "APK URL સુરક્ષિત https:// થી શરૂ થવું જરૂરી છે."
                        } else {
                            "APK download URL must start with https://"
                        }
                        return@Button
                    }
                    if (versionName.trim().isEmpty()) {
                        validationError = if (isGu) "વર્ઝન નામ દાખલ કરો." else "Version name is required."
                        return@Button
                    }
                    onCreate(
                        AppRelease(
                            versionName = versionName.trim(),
                            versionCode = versionCodeText.toLongOrNull()?.coerceAtLeast(1L) ?: nextVersionCode,
                            buildNumber = buildNumberText.toLongOrNull()?.coerceAtLeast(1L) ?: nextVersionCode,
                            buildType = buildType,
                            apkUrl = url,
                            apkSizeMb = apkSizeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            sha256Checksum = sha256.trim(),
                            releaseNotes = releaseNotes.trim(),
                            releaseStatus = releaseStatus,
                            latestRelease = markLatest,
                            minimumSupportedVersionCode = minSupportedText.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                modifier = Modifier.testTag("confirm_register_release_button")
            ) {
                Text(if (isGu) "સેવ કરો" else "Save Release")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

@Composable
fun RecordBuildDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onRecord: (AppBuild) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var versionName by remember { mutableStateOf(BuildConfig.VERSION_NAME) }
    var versionCodeText by remember { mutableStateOf(BuildConfig.VERSION_CODE.toString()) }
    var buildType by remember { mutableStateOf("DEBUG") }
    var buildStatus by remember { mutableStateOf("SUCCESS") }
    var logSummary by remember { mutableStateOf("GitHub Actions Android APK pipeline build completed.") }
    var artifactUrl by remember { mutableStateOf("") }
    var sha256 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "બિલ્ડ હિસ્ટ્રી / લોગ ઉમેરો" else "Record CI/CD Build Log") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = versionName,
                        onValueChange = { versionName = it },
                        label = { Text(if (isGu) "વર્ઝન" else "Version") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = versionCodeText,
                        onValueChange = { versionCodeText = it.filter { c -> c.isDigit() } },
                        label = { Text(if (isGu) "કોડ" else "Code") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = buildType == "DEBUG",
                        onClick = { buildType = "DEBUG" },
                        label = { Text("DEBUG") }
                    )
                    FilterChip(
                        selected = buildType == "RELEASE",
                        onClick = { buildType = "RELEASE" },
                        label = { Text("RELEASE") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SUCCESS", "QUEUED", "FAILED").forEach { st ->
                        FilterChip(
                            selected = buildStatus == st,
                            onClick = { buildStatus = st },
                            label = { Text(st) }
                        )
                    }
                }
                OutlinedTextField(
                    value = logSummary,
                    onValueChange = { logSummary = it },
                    label = { Text(if (isGu) "બિલ્ડ લોગ સારાંશ" else "Build Log Summary") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artifactUrl,
                    onValueChange = { artifactUrl = it },
                    label = { Text(if (isGu) "આર્ટિફેક્ટ HTTPS URL (વૈકલ્પિક)" else "Artifact HTTPS URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sha256,
                    onValueChange = { sha256 = it },
                    label = { Text("SHA-256 Checksum") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onRecord(
                        AppBuild(
                            versionName = versionName.trim().ifBlank { BuildConfig.VERSION_NAME },
                            versionCode = versionCodeText.toLongOrNull()?.coerceAtLeast(1L) ?: BuildConfig.VERSION_CODE.toLong(),
                            buildType = buildType,
                            buildStatus = buildStatus,
                            logSummary = logSummary.trim(),
                            artifactUrl = artifactUrl.trim(),
                            sha256Checksum = sha256.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
            ) {
                Text(if (isGu) "રેકોર્ડ કરો" else "Save Log")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}
