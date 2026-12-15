package com.example.ui.screens

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.LocalEcosystemStore
import com.example.domain.ContactAndExportHelpers
import com.example.domain.GitHubApkReleaseInfo
import com.example.domain.GitHubLookupErrorReason
import com.example.domain.GitHubReleaseFetcher
import com.example.domain.GitHubReleaseLookupResult
import kotlinx.coroutines.launch

/**
 * Direct GitHub APK Release Updater & Downloader card.
 * Always fetches the latest `.apk` asset URL via the GitHub Releases API before downloading,
 * queues direct HTTPS `.apk` downloads via Android DownloadManager, and gracefully guides the
 * user when no repository is configured or when a repository is private/not found (404)
 * instead of ever opening a broken 404 link.
 */
@Composable
fun GitHubApkDownloaderCard(
    isGu: Boolean,
    autoFetchOnMount: Boolean = true
) {
    val context = LocalContext.current
    val store = remember(context) { LocalEcosystemStore(context) }
    val scope = rememberCoroutineScope()

    var savedRepo by remember { mutableStateOf(store.loadGitHubRepo()) }
    var repoInput by remember { mutableStateOf(savedRepo) }
    var showRepoSettings by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var fetchedRelease by remember { mutableStateOf<GitHubApkReleaseInfo?>(null) }
    var verifiedReleasesUrl by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    fun triggerDirectApkDownload(info: GitHubApkReleaseInfo) {
        if (!info.hasDirectApk) {
            isError = false
            statusMessage = if (isGu) {
                "હાલ તમે લેટેસ્ટ વર્ઝન વાપરી રહ્યા છો"
            } else {
                "You are currently using the latest version."
            }
            return
        }

        val safeDownloadUrl = ContactAndExportHelpers.sanitizeHttpsUrl(info.apkDownloadUrl)
        if (safeDownloadUrl == null) {
            isError = true
            statusMessage = if (isGu) "અમાન્ય APK ડાઉનલોડ લિંક છે." else "Invalid APK download link."
            return
        }

        val queued = runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                ?: return@runCatching false
            val request = DownloadManager.Request(Uri.parse(safeDownloadUrl))
                .setTitle("Bagla Parivar ${info.tagName}")
                .setDescription(if (isGu) "GitHub પરથી નવું APK ડાઉનલોડ થઈ રહ્યું છે..." else "Downloading latest APK from GitHub...")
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
            val opened = ContactAndExportHelpers.openExternalWebUrl(context, safeDownloadUrl)
            isError = !opened
            statusMessage = if (opened) {
                if (isGu) "બ્રાઉઝરમાં GitHub APK ડાઉનલોડ ખોલવામાં આવ્યું છે." else "Opened GitHub APK download in browser."
            } else {
                if (isGu) "APK ડાઉનલોડ શરૂ થઈ શક્યું નથી." else "Could not start APK download."
            }
        }
    }

    fun fetchReleaseFor(
        rawRepo: String,
        userInitiated: Boolean,
        autoDownloadOnSuccess: Boolean = false,
        openReleasesBrowserOnSuccess: Boolean = false
    ) {
        val trimmed = rawRepo.trim()
        if (trimmed.isBlank()) {
            fetchedRelease = null
            verifiedReleasesUrl = null
            if (userInitiated) {
                showRepoSettings = true
                isError = true
                statusMessage = if (isGu) {
                    "પહેલાં તમારું પબ્લિક GitHub Repo URL સેટ કરો (દા.ત. owner/bagla-parivar) — ત્યારબાદ સીધું નવું APK ડાઉનલોડ થશે."
                } else {
                    "Please enter your public GitHub repository (e.g. owner/bagla-parivar) first to download the latest APK."
                }
            }
            return
        }

        val parsed = GitHubReleaseFetcher.parseOwnerRepo(trimmed)
        if (parsed == null) {
            fetchedRelease = null
            verifiedReleasesUrl = null
            showRepoSettings = true
            isError = true
            statusMessage = if (isGu) {
                "સાચું GitHub રેપો નામ અથવા URL લખો (દા.ત. owner/repo અથવા https://github.com/owner/repo)."
            } else {
                "Enter a valid GitHub repo or URL (e.g. owner/repo or https://github.com/owner/repo)."
            }
            return
        }

        isLoading = true
        isError = false
        if (userInitiated) statusMessage = null

        scope.launch {
            when (val result = GitHubReleaseFetcher.fetchLatestApkRelease(parsed)) {
                is GitHubReleaseLookupResult.Success -> {
                    savedRepo = parsed
                    repoInput = parsed
                    store.saveGitHubRepo(parsed)
                    fetchedRelease = result.release
                    verifiedReleasesUrl = ContactAndExportHelpers.sanitizeHttpsUrl(result.release.htmlUrl)
                    isError = false
                    showRepoSettings = false

                    val isNewerRelease = GitHubReleaseFetcher.isNewerReleaseTag(
                        remoteTag = result.release.tagName,
                        installedVersionName = BuildConfig.VERSION_NAME
                    )
                    when {
                        autoDownloadOnSuccess -> triggerDirectApkDownload(result.release)
                        openReleasesBrowserOnSuccess -> {
                            val targetUrl = verifiedReleasesUrl
                            if (targetUrl != null) {
                                ContactAndExportHelpers.openExternalWebUrl(context, targetUrl)
                                statusMessage = if (isGu) "GitHub Releases પેજ બ્રાઉઝરમાં ખોલવામાં આવ્યું છે." else "Opened GitHub Releases page in browser."
                            }
                        }
                        !isNewerRelease -> {
                            isError = false
                            statusMessage = if (isGu) {
                                "હાલ તમે લેટેસ્ટ વર્ઝન વાપરી રહ્યા છો"
                            } else {
                                "You are currently using the latest version."
                            }
                        }
                        userInitiated -> {
                            isError = false
                            statusMessage = if (result.release.hasDirectApk) {
                                if (isGu) "નવું વર્ઝન ઉપલબ્ધ છે: ${result.release.tagName} (${result.release.apkFileName})"
                                else "New release available: ${result.release.tagName} (${result.release.apkFileName})"
                            } else {
                                if (isGu) "હાલ તમે લેટેસ્ટ વર્ઝન વાપરી રહ્યા છો"
                                else "You are currently using the latest version."
                            }
                        }
                    }
                }

                is GitHubReleaseLookupResult.Error -> {
                    fetchedRelease = null
                    verifiedReleasesUrl = if (result.repoExistsOnGitHub) {
                        ContactAndExportHelpers.sanitizeHttpsUrl(result.fallbackReleasesUrl)
                    } else {
                        null
                    }

                    // Persist repo only if GitHub confirmed the public repository actually exists
                    if (result.repoExistsOnGitHub) {
                        savedRepo = parsed
                        repoInput = parsed
                        store.saveGitHubRepo(parsed)
                    }

                    if (result.reason == GitHubLookupErrorReason.NO_RELEASES_PUBLISHED) {
                        isError = false
                        statusMessage = if (isGu) {
                            "હાલ તમે લેટેસ્ટ વર્ઝન વાપરી રહ્યા છો"
                        } else {
                            "You are currently using the latest version."
                        }
                        if (userInitiated && openReleasesBrowserOnSuccess && verifiedReleasesUrl != null) {
                            ContactAndExportHelpers.openExternalWebUrl(context, verifiedReleasesUrl!!)
                        }
                    } else if (userInitiated) {
                        isError = true
                        statusMessage = if (isGu) result.gujaratiMessage else result.englishMessage
                        if (result.reason == GitHubLookupErrorReason.REPO_NOT_FOUND_OR_PRIVATE ||
                            result.reason == GitHubLookupErrorReason.NOT_CONFIGURED ||
                            result.reason == GitHubLookupErrorReason.INVALID_REPO_FORMAT
                        ) {
                            showRepoSettings = true
                        } else if (openReleasesBrowserOnSuccess && verifiedReleasesUrl != null) {
                            ContactAndExportHelpers.openExternalWebUrl(context, verifiedReleasesUrl!!)
                        }
                    } else if (
                        result.reason == GitHubLookupErrorReason.REPO_NOT_FOUND_OR_PRIVATE &&
                        !parsed.equals(LocalEcosystemStore.DEFAULT_GITHUB_REPO, ignoreCase = true)
                    ) {
                        // Revert a stale broken custom override back to the built-in default repo
                        savedRepo = LocalEcosystemStore.DEFAULT_GITHUB_REPO
                        repoInput = LocalEcosystemStore.DEFAULT_GITHUB_REPO
                        store.saveGitHubRepo("")
                    }
                }
            }
            isLoading = false
        }
    }

    LaunchedEffect(autoFetchOnMount, savedRepo) {
        if (autoFetchOnMount && savedRepo.isNotBlank() && fetchedRelease == null && !isLoading) {
            fetchReleaseFor(savedRepo, userInitiated = false)
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val hasConfiguredRepo = savedRepo.isNotBlank()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("github_apk_updater_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = primaryColor.copy(alpha = 0.12f),
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isGu) "નવું APK ડાઉનલોડ કરો" else "Download Latest APK",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isGu) {
                                "ઇન્સ્ટોલ્ડ વર્ઝન: v${BuildConfig.VERSION_NAME} • GitHub અપડેટર"
                            } else {
                                "Installed: v${BuildConfig.VERSION_NAME} • GitHub Updater"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { fetchReleaseFor(repoInput.ifBlank { savedRepo }, userInitiated = true) },
                    enabled = !isLoading,
                    modifier = Modifier.testTag("check_github_apk_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = primaryColor
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = if (isGu) "અપડેટ તપાસો" else "Check Updates",
                            tint = primaryColor
                        )
                    }
                }
            }

            // Repo Config Strip (shows clearly if repo is not configured yet)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "GitHub રિપોઝિટરી" else "GitHub Repository",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (hasConfiguredRepo) {
                                savedRepo
                            } else {
                                if (isGu) "સેટ નથી (પબ્લિક Repo URL દાખલ કરો)" else "Not configured (enter public repo URL)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasConfiguredRepo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = { showRepoSettings = !showRepoSettings },
                        modifier = Modifier.testTag("toggle_github_repo_config_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isGu) "સેટ કરો" else "Edit")
                    }
                }
            }

            AnimatedVisibility(visible = showRepoSettings) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = {
                            repoInput = it
                            statusMessage = null
                        },
                        label = {
                            Text(if (isGu) "GitHub Repo URL અથવા owner/repo" else "GitHub Repo URL or owner/repo")
                        },
                        placeholder = { Text("https://github.com/owner/bagla-parivar") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_repo_input")
                    )
                    Button(
                        onClick = {
                            fetchReleaseFor(repoInput, userInitiated = true)
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_github_repo_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = onPrimaryColor
                        )
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "સેવ કરી લેટેસ્ટ રિલીઝ તપાસો" else "Save & Check Latest Release",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Latest Release Details Card (when fetched from GitHub Releases API)
            fetchedRelease?.let { info ->
                val isNewer = remember(info.tagName) {
                    GitHubReleaseFetcher.isNewerReleaseTag(info.tagName, BuildConfig.VERSION_NAME)
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = info.releaseName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = if (isNewer) Color(0xFF1B873F) else primaryColor,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (isNewer) {
                                        if (isGu) "નવું અપડેટ • ${info.tagName}" else "New • ${info.tagName}"
                                    } else {
                                        info.tagName
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = buildString {
                                if (info.apkFileName.isNotBlank()) {
                                    append(info.apkFileName)
                                    if (info.apkSizeMb > 0.0) append(" • ${info.apkSizeMb} MB")
                                } else {
                                    append(if (isGu) "રિલીઝ પેજ પર ઉપલબ્ધ" else "Available on Releases page")
                                }
                                if (info.publishedAt.isNotBlank()) append(" • ${info.publishedAt}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (info.releaseNotes.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Text(
                                text = info.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Primary Direct APK Download Button — ALWAYS fetches verified .apk asset from GitHub Releases API first
            Button(
                onClick = {
                    val info = fetchedRelease
                    if (info != null) {
                        triggerDirectApkDownload(info)
                    } else {
                        fetchReleaseFor(
                            rawRepo = repoInput.ifBlank { savedRepo },
                            userInitiated = true,
                            autoDownloadOnSuccess = true
                        )
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("download_github_apk_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = onPrimaryColor
                )
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isGu) "GitHub પરથી નવું APK ડાઉનલોડ કરો" else "Download Latest APK from GitHub",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Secondary Releases Browser Button — only opens a verified non-404 GitHub Releases URL
            OutlinedButton(
                onClick = {
                    val safeVerifiedUrl = verifiedReleasesUrl
                    if (!safeVerifiedUrl.isNullOrBlank()) {
                        ContactAndExportHelpers.openExternalWebUrl(context, safeVerifiedUrl)
                    } else {
                        fetchReleaseFor(
                            rawRepo = repoInput.ifBlank { savedRepo },
                            userInitiated = true,
                            openReleasesBrowserOnSuccess = true
                        )
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_github_releases_browser_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isGu) "GitHub Releases પેજ બ્રાઉઝરમાં ખોલો" else "Open GitHub Releases Page in Browser",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Status / Feedback Banner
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
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Filled.Info else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (isError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                }
            }

            // Step-by-Step Gujarati APK Installation Guide
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isGu) "નવું APK ઇન્સ્ટોલ કરવાની સરળ રીત:" else "Simple APK Installation Steps:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = if (isGu) {
                            "૧. ઉપરના 'GitHub પરથી નવું APK ડાઉનલોડ કરો' બટન પર ટૅપ કરો.\n" +
                                "૨. ડાઉનલોડ પૂર્ણ થયા પછી નોટિફિકેશન બાર અથવા Downloads ફોલ્ડરમાંથી APK ખોલો.\n" +
                                "૩. Android મંજૂરી માંગે ત્યારે 'Install' / 'Update' પર ક્લિક કરો.\n" +
                                "૪. જૂની એપ અનઇન્સ્ટોલ કરવાની જરૂર નથી — પરિવારનો બધો ડેટા સુરક્ષિત રહેશે."
                        } else {
                            "1. Tap 'Download Latest APK from GitHub' above.\n" +
                                "2. Open the downloaded .apk file from notifications or your Downloads folder.\n" +
                                "3. Approve 'Install' / 'Update' via Android's official Package Installer.\n" +
                                "4. No need to uninstall — all your family records stay completely safe."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
