package com.example.ui.screens

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LocalEcosystemStore
import com.example.domain.ContactAndExportHelpers
import com.example.domain.GitHubApkReleaseInfo
import com.example.domain.GitHubReleaseFetcher
import com.example.domain.GitHubReleaseLookupResult
import com.example.ui.theme.RoyalMaroon
import kotlinx.coroutines.launch

/**
 * Direct GitHub Releases APK Downloader card inside the Settings & APK Portal.
 * Lets users/admins enter their GitHub repo (owner/repo or full URL), fetch the latest
 * built APK directly from GitHub Releases, and download it via Android DownloadManager.
 */
@Composable
fun GitHubApkDownloaderCard(
    isGu: Boolean
) {
    val context = LocalContext.current
    val store = remember(context) { LocalEcosystemStore(context) }
    val scope = rememberCoroutineScope()

    var repoInput by remember { mutableStateOf(store.loadGitHubRepo()) }
    var isLoading by remember { mutableStateOf(false) }
    var fetchedRelease by remember { mutableStateOf<GitHubApkReleaseInfo?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    fun triggerGitHubApkDownload(info: GitHubApkReleaseInfo) {
        if (!GitHubReleaseFetcher.isTrustedGitHubDownloadUrl(info.apkDownloadUrl)) {
            isError = true
            statusMessage = if (isGu) {
                "અમાન્ય GitHub ડાઉનલોડ લિંક."
            } else {
                "Invalid GitHub download URL."
            }
            return
        }
        val queued = runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                ?: return@runCatching false
            val request = DownloadManager.Request(Uri.parse(info.apkDownloadUrl))
                .setTitle("Bagla Parivar ${info.tagName}")
                .setDescription(if (isGu) "GitHub પરથી APK ડાઉનલોડ થઈ રહી છે..." else "Downloading APK from GitHub...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setMimeType("application/vnd.android.package-archive")
            dm.enqueue(request)
            true
        }.getOrDefault(false)

        if (queued) {
            isError = false
            statusMessage = if (isGu) {
                "${info.apkFileName} ડાઉનલોડ શરૂ થઈ ગયું છે — નોટિફિકેશન બારમાંથી પૂર્ણ થયા પછી ટૅપ કરીને ઇન્સ્ટોલ કરો."
            } else {
                "Downloading ${info.apkFileName} — tap the notification when finished to install."
            }
        } else {
            val opened = ContactAndExportHelpers.openExternalWebUrl(context, info.apkDownloadUrl)
            isError = !opened
            statusMessage = if (opened) {
                if (isGu) "બ્રાઉઝરમાં GitHub APK ડાઉનલોડ ખોલવામાં આવ્યું છે." else "Opened GitHub APK download in browser."
            } else {
                if (isGu) "APK ડાઉનલોડ શરૂ થઈ શક્યું નથી." else "Could not start APK download."
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudDownload,
                    contentDescription = null,
                    tint = RoyalMaroon,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = if (isGu) "GitHub પરથી સીધું APK ડાઉનલોડ કરો" else "Direct GitHub Releases APK Download",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isGu) {
                            "તમારી GitHub રેપોઝિટરીમાંથી લેટેસ્ટ APK સીધું ફોનમાં ડાઉનલોડ કરો"
                        } else {
                            "Fetch and download the latest built APK directly from your GitHub repository"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = repoInput,
                onValueChange = {
                    repoInput = it
                    statusMessage = null
                },
                label = {
                    Text(
                        if (isGu) "GitHub રેપો (username/repo અથવા URL)" else "GitHub Repo (owner/repo or URL)"
                    )
                },
                placeholder = { Text("e.g. navinbhai/bagla-parivar") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_repo_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val trimmed = repoInput.trim()
                        val parsed = GitHubReleaseFetcher.parseOwnerRepo(trimmed)
                        if (parsed == null) {
                            isError = true
                            statusMessage = if (isGu) {
                                "સાચું GitHub રેપો નામ લખો (દા.ત. username/bagla-parivar)."
                            } else {
                                "Enter a valid GitHub repo (e.g. username/bagla-parivar)."
                            }
                            return@Button
                        }
                        repoInput = parsed
                        store.saveGitHubRepo(parsed)
                        isLoading = true
                        isError = false
                        statusMessage = null
                        scope.launch {
                            when (val result = GitHubReleaseFetcher.fetchLatestApkRelease(parsed)) {
                                is GitHubReleaseLookupResult.Success -> {
                                    fetchedRelease = result.release
                                    isError = false
                                    statusMessage = if (isGu) {
                                        "✅ લેટેસ્ટ APK મળી ગઈ: ${result.release.apkFileName}"
                                    } else {
                                        "✅ Found latest APK: ${result.release.apkFileName}"
                                    }
                                }
                                is GitHubReleaseLookupResult.Error -> {
                                    fetchedRelease = null
                                    isError = true
                                    statusMessage = if (isGu) result.gujaratiMessage else result.englishMessage
                                }
                            }
                            isLoading = false
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("check_github_apk_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalMaroon,
                        contentColor = Color.White
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isGu) "GitHub APK ચેક કરો" else "Check GitHub APK",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val parsedSlug = remember(repoInput) { GitHubReleaseFetcher.parseOwnerRepo(repoInput) }
                if (parsedSlug != null) {
                    OutlinedButton(
                        onClick = {
                            ContactAndExportHelpers.openExternalWebUrl(
                                context,
                                "https://github.com/$parsedSlug/releases/latest"
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_github_releases_browser_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = if (isGu) "GitHub Releases ખોલો" else "Open GitHub Releases",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            fetchedRelease?.let { info ->
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.releaseName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = buildString {
                                append(info.apkFileName)
                                if (info.apkSizeMb > 0.0) append(" • ${info.apkSizeMb} MB")
                                if (info.publishedAt.isNotBlank()) append(" • ${info.publishedAt}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = { triggerGitHubApkDownload(info) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("download_github_apk_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalMaroon,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "GitHub પરથી APK ડાઉનલોડ કરો (${info.tagName})"
                        else "Download APK from GitHub (${info.tagName})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            statusMessage?.let { msg ->
                Surface(
                    color = if (isError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
