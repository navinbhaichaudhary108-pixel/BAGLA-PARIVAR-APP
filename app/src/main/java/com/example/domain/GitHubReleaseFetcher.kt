package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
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

enum class GitHubLookupErrorReason {
    NOT_CONFIGURED,
    INVALID_REPO_FORMAT,
    REPO_NOT_FOUND_OR_PRIVATE,
    NO_RELEASES_PUBLISHED,
    RATE_LIMITED,
    NETWORK_OR_SERVER_ERROR
}

sealed class GitHubReleaseLookupResult {
    data class Success(val release: GitHubApkReleaseInfo) : GitHubReleaseLookupResult()
    data class Error(
        val gujaratiMessage: String,
        val englishMessage: String,
        val fallbackReleasesUrl: String = "",
        val reason: GitHubLookupErrorReason = GitHubLookupErrorReason.NETWORK_OR_SERVER_ERROR,
        val repoExistsOnGitHub: Boolean = false
    ) : GitHubReleaseLookupResult()
}

/**
 * Fetches the latest published Android APK directly from a public GitHub repository's
 * Releases API (`/releases/latest`, falling back to `/releases` for prereleases) and
 * distinguishes missing/private 404 repositories from valid repositories so the app
 * never opens a broken 404 browser URL.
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
            .filter {
                it.isNotBlank() &&
                    !it.startsWith("Signing SHA", ignoreCase = true) &&
                    !it.startsWith("• Signing SHA", ignoreCase = true) &&
                    !it.startsWith("• APK SHA-256", ignoreCase = true)
            }
            .take(6)
            .joinToString("\n")
    }

    /**
     * Parses a single GitHub Release JSON payload and selects the best trusted `.apk` asset URL.
     */
    fun parseReleaseJsonString(slug: String, rawJson: String): GitHubApkReleaseInfo =
        parseReleaseJson(slug, JSONObject(rawJson))

    fun parseReleaseJson(slug: String, json: JSONObject): GitHubApkReleaseInfo {
        val tagName = json.optString("tag_name").trim().ifBlank { "latest" }
        val releaseName = json.optString("name").trim().ifBlank { tagName }
        val releaseNotes = formatReleaseNotesForDisplay(json.optString("body"))
        val publishedAt = json.optString("published_at").take(10)
        val htmlUrl = json.optString("html_url").trim().ifBlank { "https://github.com/$slug/releases/tag/$tagName" }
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

        return GitHubApkReleaseInfo(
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
    }

    /**
     * Picks the latest non-draft release from a `/releases` JSON array, prioritizing the first
     * release that contains a direct `.apk` asset.
     */
    fun parseFirstApkReleaseFromArrayString(slug: String, rawJsonArray: String): GitHubApkReleaseInfo? {
        val array = runCatching { JSONArray(rawJsonArray) }.getOrNull() ?: return null
        return parseFirstApkReleaseFromArray(slug, array)
    }

    fun parseFirstApkReleaseFromArray(slug: String, releasesArray: JSONArray): GitHubApkReleaseInfo? {
        var firstNonDraft: GitHubApkReleaseInfo? = null
        for (i in 0 until releasesArray.length()) {
            val item = releasesArray.optJSONObject(i) ?: continue
            if (item.optBoolean("draft", false)) continue
            val parsed = parseReleaseJson(slug, item)
            if (firstNonDraft == null) {
                firstNonDraft = parsed
            }
            if (parsed.hasDirectApk) {
                return parsed
            }
        }
        return firstNonDraft
    }

    private fun buildApiRequest(url: String): Request =
        Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "BaglaParivarAndroidApp")
            .get()
            .build()

    suspend fun fetchLatestApkRelease(rawRepoInput: String): GitHubReleaseLookupResult = withContext(Dispatchers.IO) {
        if (rawRepoInput.trim().isBlank()) {
            return@withContext GitHubReleaseLookupResult.Error(
                gujaratiMessage = "GitHub રિપોઝિટરી હજી સેટ નથી. 'બદલો' પર ટૅપ કરી તમારું પબ્લિક GitHub Repo (દા.ત. owner/repo) દાખલ કરો.",
                englishMessage = "GitHub repository is not configured yet. Tap 'Edit' to enter your public GitHub repository (e.g. owner/repo).",
                fallbackReleasesUrl = "",
                reason = GitHubLookupErrorReason.NOT_CONFIGURED,
                repoExistsOnGitHub = false
            )
        }

        val slug = parseOwnerRepo(rawRepoInput)
            ?: return@withContext GitHubReleaseLookupResult.Error(
                gujaratiMessage = "કૃપા કરીને સાચું GitHub રેપો નામ લખો (દા.ત. owner/repo અથવા https://github.com/owner/repo).",
                englishMessage = "Please enter a valid GitHub repository (e.g. owner/repo or https://github.com/owner/repo).",
                fallbackReleasesUrl = "",
                reason = GitHubLookupErrorReason.INVALID_REPO_FORMAT,
                repoExistsOnGitHub = false
            )

        val latestApiUrl = "https://api.github.com/repos/$slug/releases/latest"

        runCatching {
            client.newCall(buildApiRequest(latestApiUrl)).execute().use { response ->
                when (response.code) {
                    in 200..299 -> {
                        val bodyStr = response.body?.string().orEmpty()
                        val info = parseReleaseJsonString(slug, bodyStr)
                        return@withContext GitHubReleaseLookupResult.Success(info)
                    }

                    404 -> {
                        // Distinguish between (a) prerelease-only / no releases yet on a valid public repo
                        // vs (b) repository not found or private (404 on /releases as well).
                        return@withContext fetchFromReleasesListFallback(slug)
                    }

                    403 -> return@withContext GitHubReleaseLookupResult.Error(
                        gujaratiMessage = "GitHub API લિમિટ પૂરી થઈ છે. કૃપા કરીને થોડી વાર પછી ફરી પ્રયાસ કરો.",
                        englishMessage = "GitHub API rate limit reached. Please try again in a few minutes.",
                        fallbackReleasesUrl = "",
                        reason = GitHubLookupErrorReason.RATE_LIMITED,
                        repoExistsOnGitHub = false
                    )

                    else -> return@withContext GitHubReleaseLookupResult.Error(
                        gujaratiMessage = "GitHub સાથે જોડાઈ શકાયું નથી (HTTP ${response.code}). થોડી વાર પછી ફરી પ્રયાસ કરો.",
                        englishMessage = "Could not connect to GitHub (HTTP ${response.code}). Please try again shortly.",
                        fallbackReleasesUrl = "",
                        reason = GitHubLookupErrorReason.NETWORK_OR_SERVER_ERROR,
                        repoExistsOnGitHub = false
                    )
                }
            }
        }.getOrElse {
            GitHubReleaseLookupResult.Error(
                gujaratiMessage = "ઇન્ટરનેટ અથવા GitHub કનેક્શનમાં સમસ્યા આવી. કૃપા કરીને નેટવર્ક તપાસીને ફરી પ્રયાસ કરો.",
                englishMessage = "Network error while contacting GitHub. Please check your connection and retry.",
                fallbackReleasesUrl = "",
                reason = GitHubLookupErrorReason.NETWORK_OR_SERVER_ERROR,
                repoExistsOnGitHub = false
            )
        }
    }

    private fun fetchFromReleasesListFallback(slug: String): GitHubReleaseLookupResult {
        val listApiUrl = "https://api.github.com/repos/$slug/releases?per_page=5"
        return client.newCall(buildApiRequest(listApiUrl)).execute().use { response ->
            when (response.code) {
                in 200..299 -> {
                    val bodyStr = response.body?.string().orEmpty()
                    val found = parseFirstApkReleaseFromArrayString(slug, bodyStr)
                    if (found != null) {
                        GitHubReleaseLookupResult.Success(found)
                    } else {
                        GitHubReleaseLookupResult.Error(
                            gujaratiMessage = "GitHub રિપોઝિટરી '$slug' ઉપલબ્ધ છે, પરંતુ હજી કોઈ પબ્લિશ્ડ APK રિલીઝ અપલોડ થઈ નથી.",
                            englishMessage = "GitHub repository '$slug' exists, but no published APK releases have been uploaded yet.",
                            fallbackReleasesUrl = "https://github.com/$slug/releases",
                            reason = GitHubLookupErrorReason.NO_RELEASES_PUBLISHED,
                            repoExistsOnGitHub = true
                        )
                    }
                }

                404 -> GitHubReleaseLookupResult.Error(
                    gujaratiMessage = "GitHub રિપોઝિટરી '$slug' ઉપલબ્ધ નથી અથવા પ્રાઇવેટ છે (404). કૃપા કરીને 'બદલો' પર ટૅપ કરી તમારું માન્ય પબ્લિક GitHub Repo (owner/repo) સેટ કરો.",
                    englishMessage = "GitHub repository '$slug' was not found or is private (404). Tap 'Edit' to enter your valid public GitHub repo (owner/repo).",
                    fallbackReleasesUrl = "",
                    reason = GitHubLookupErrorReason.REPO_NOT_FOUND_OR_PRIVATE,
                    repoExistsOnGitHub = false
                )

                403 -> GitHubReleaseLookupResult.Error(
                    gujaratiMessage = "GitHub API લિમિટ પૂરી થઈ છે. કૃપા કરીને થોડી વાર પછી ફરી પ્રયાસ કરો.",
                    englishMessage = "GitHub API rate limit reached. Please try again shortly.",
                    fallbackReleasesUrl = "",
                    reason = GitHubLookupErrorReason.RATE_LIMITED,
                    repoExistsOnGitHub = false
                )

                else -> GitHubReleaseLookupResult.Error(
                    gujaratiMessage = "GitHub રિલીઝ તપાસી શકાઈ નથી (HTTP ${response.code}).",
                    englishMessage = "Could not verify GitHub releases (HTTP ${response.code}).",
                    fallbackReleasesUrl = "",
                    reason = GitHubLookupErrorReason.NETWORK_OR_SERVER_ERROR,
                    repoExistsOnGitHub = false
                )
            }
        }
    }
}
