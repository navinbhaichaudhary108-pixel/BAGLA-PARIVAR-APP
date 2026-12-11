package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

data class GitHubApkReleaseInfo(
    val repoSlug: String,
    val tagName: String,
    val releaseName: String,
    val apkFileName: String,
    val apkDownloadUrl: String,
    val apkSizeMb: Double,
    val releaseNotes: String,
    val publishedAt: String,
    val htmlUrl: String
) {
    val hasDirectApk: Boolean
        get() = apkDownloadUrl.isNotBlank() && GitHubReleaseFetcher.isTrustedGitHubDownloadUrl(apkDownloadUrl)
}

sealed class GitHubReleaseLookupResult {
    data class Success(val release: GitHubApkReleaseInfo) : GitHubReleaseLookupResult()
    data class Error(
        val gujaratiMessage: String,
        val englishMessage: String,
        val fallbackReleasesUrl: String = ""
    ) : GitHubReleaseLookupResult()
}

/**
 * Fetches the latest published Android APK directly from a public GitHub repository's
 * Releases API (https://api.github.com/repos/{owner}/{repo}/releases/latest).
 */
object GitHubReleaseFetcher {

    private val repoSlugRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Parses either `owner/repo` or a full GitHub URL such as
     * `https://github.com/owner/repo` or `https://github.com/owner/repo/releases`
     * into a validated `owner/repo` slug. Returns null for invalid or non-GitHub inputs.
     */
    fun parseOwnerRepo(raw: String): String? {
        val cleaned = raw.trim().removeSuffix("/")
        if (cleaned.isBlank() || cleaned.any { it.isWhitespace() || it.isISOControl() }) return null

        val extracted = if (cleaned.startsWith("http://", ignoreCase = true) ||
            cleaned.startsWith("https://", ignoreCase = true)
        ) {
            runCatching {
                val uri = java.net.URI(cleaned)
                val host = uri.host?.lowercase(Locale.ROOT) ?: return null
                if (host != "github.com" && host != "www.github.com") return null
                val segments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
                if (segments.size < 2) return null
                val owner = segments[0]
                val repo = segments[1].removeSuffix(".git")
                "$owner/$repo"
            }.getOrNull() ?: return null
        } else {
            val noPrefix = cleaned
                .removePrefix("github.com/")
                .removePrefix("www.github.com/")
                .removeSuffix(".git")
            val segments = noPrefix.split('/').filter { it.isNotBlank() }
            if (segments.size < 2) return null
            "${segments[0]}/${segments[1]}"
        }

        return if (repoSlugRegex.matches(extracted)) extracted else null
    }

    /**
     * Validates that an APK asset URL points strictly to GitHub's HTTPS download domains.
     */
    fun isTrustedGitHubDownloadUrl(url: String): Boolean {
        val cleaned = url.trim()
        if (!cleaned.startsWith("https://")) return false
        return runCatching {
            val host = java.net.URI(cleaned).host?.lowercase(Locale.ROOT) ?: return false
            host == "github.com" ||
                host.endsWith(".github.com") ||
                host == "objects.githubusercontent.com" ||
                host.endsWith(".githubusercontent.com")
        }.getOrDefault(false)
    }

    /**
     * Compares semantic version prefixes (e.g. `v1.4.0-build-9` vs `1.3.0`) to indicate
     * whether the remote GitHub release tag is newer than the installed app version.
     */
    fun isNewerReleaseTag(remoteTag: String, installedVersionName: String): Boolean {
        val remoteParts = extractNumericVersionParts(remoteTag)
        val installedParts = extractNumericVersionParts(installedVersionName)
        if (remoteParts.isEmpty() || installedParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, installedParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = installedParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun extractNumericVersionParts(raw: String): List<Int> {
        val match = Regex("""(\d+(?:\.\d+){0,3})""").find(raw) ?: return emptyList()
        return match.groupValues[1].split('.').mapNotNull { it.toIntOrNull() }
    }

    /**
     * Strips markdown punctuation from GitHub release notes for clean Gujarati/English reading.
     */
    fun formatReleaseNotesForDisplay(rawNotes: String): String {
        if (rawNotes.isBlank()) return ""
        return rawNotes
            .lineSequence()
            .map { line ->
                line.trim()
                    .replace(Regex("^#{1,6}\\s*"), "")
                    .replace(Regex("^[-*]\\s+"), "• ")
                    .replace("**", "")
                    .replace("`", "")
                    .trim()
            }
            .filter { it.isNotBlank() && !it.startsWith("Signing SHA", ignoreCase = true) && !it.startsWith("• Signing SHA", ignoreCase = true) && !it.startsWith("• APK SHA-256", ignoreCase = true) }
            .take(6)
            .joinToString("\n")
    }

    suspend fun fetchLatestApkRelease(rawRepoInput: String): GitHubReleaseLookupResult = withContext(Dispatchers.IO) {
        val slug = parseOwnerRepo(rawRepoInput)
            ?: return@withContext GitHubReleaseLookupResult.Error(
                gujaratiMessage = "કૃપા કરીને સાચું GitHub રેપો નામ લખો (દા.ત. owner/repo અથવા https://github.com/owner/repo).",
                englishMessage = "Please enter a valid GitHub repository (e.g. owner/repo or https://github.com/owner/repo)."
            )

        val fallbackUrl = "https://github.com/$slug/releases"
        val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "BaglaParivarAndroidApp")
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    404 -> return@withContext GitHubReleaseLookupResult.Error(
                        gujaratiMessage = "GitHub પર '$slug' માટે હજી કોઈ પબ્લિશ્ડ રિલીઝ મળી નથી. GitHub Repo URL તપાસો અથવા નીચેથી Releases પેજ ખોલો.",
                        englishMessage = "No published GitHub Release found for '$slug' yet. Check the GitHub Repo URL or open the Releases page below.",
                        fallbackReleasesUrl = fallbackUrl
                    )
                    403 -> return@withContext GitHubReleaseLookupResult.Error(
                        gujaratiMessage = "GitHub API લિમિટ પૂરી થઈ છે. થોડી વાર પછી ફરી પ્રયાસ કરો અથવા સીધું GitHub Releases પેજ ખોલો.",
                        englishMessage = "GitHub API rate limit reached. Try again shortly or open the GitHub Releases page directly.",
                        fallbackReleasesUrl = fallbackUrl
                    )
                    !in 200..299 -> return@withContext GitHubReleaseLookupResult.Error(
                        gujaratiMessage = "GitHub સાથે જોડાઈ શકાયું નથી (HTTP ${response.code}).",
                        englishMessage = "Could not connect to GitHub (HTTP ${response.code}).",
                        fallbackReleasesUrl = fallbackUrl
                    )
                }

                val bodyStr = response.body?.string().orEmpty()
                val json = JSONObject(bodyStr)
                val tagName = json.optString("tag_name").trim().ifBlank { "latest" }
                val releaseName = json.optString("name").trim().ifBlank { tagName }
                val releaseNotes = formatReleaseNotesForDisplay(json.optString("body"))
                val publishedAt = json.optString("published_at").take(10)
                val htmlUrl = json.optString("html_url").trim().ifBlank { "https://github.com/$slug/releases/latest" }
                val assets = json.optJSONArray("assets")

                var chosenName = ""
                var chosenUrl = ""
                var chosenBytes = 0L

                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        val downloadUrl = asset.optString("browser_download_url")
                        if (name.endsWith(".apk", ignoreCase = true) && isTrustedGitHubDownloadUrl(downloadUrl)) {
                            // Prefer versioned APK over generic latest alias if both exist
                            if (chosenUrl.isBlank() || (!name.contains("latest", ignoreCase = true) && chosenName.contains("latest", ignoreCase = true))) {
                                chosenName = name
                                chosenUrl = downloadUrl
                                chosenBytes = asset.optLong("size", 0L)
                            }
                        }
                    }
                }

                val sizeMb = if (chosenBytes > 0L) {
                    kotlin.math.round((chosenBytes / (1024.0 * 1024.0)) * 10.0) / 10.0
                } else {
                    0.0
                }

                GitHubReleaseLookupResult.Success(
                    GitHubApkReleaseInfo(
                        repoSlug = slug,
                        tagName = tagName,
                        releaseName = releaseName,
                        apkFileName = chosenName,
                        apkDownloadUrl = chosenUrl,
                        apkSizeMb = sizeMb,
                        releaseNotes = releaseNotes,
                        publishedAt = publishedAt,
                        htmlUrl = htmlUrl
                    )
                )
            }
        }.getOrElse {
            GitHubReleaseLookupResult.Error(
                gujaratiMessage = "ઇન્ટરનેટ અથવા GitHub કનેક્શનમાં સમસ્યા આવી. કૃપા કરીને નેટવર્ક તપાસીને ફરી પ્રયાસ કરો.",
                englishMessage = "Network error while contacting GitHub. Please check your connection and retry.",
                fallbackReleasesUrl = fallbackUrl
            )
        }
    }
}
