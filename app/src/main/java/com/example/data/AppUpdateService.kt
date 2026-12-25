package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class ApkInstallStatus {
    COMPATIBLE,
    SIGNATURE_MISMATCH,
    VERSION_DOWNGRADE,
    PACKAGE_MISMATCH,
    INVALID_ARCHIVE
}

data class ApkInstallCheck(
    val status: ApkInstallStatus,
    val archiveVersionName: String? = null,
    val archiveVersionCode: Long = 0L,
    val installedVersionCode: Long = 0L,
    val archiveCertSha256: String? = null,
    val installedCertSha256: String? = null
)

data class AppUpdateRelease(
    val tagName: String,
    val versionName: String,
    val versionCode: Long = 0L,
    val releaseTitle: String,
    val changelogLines: List<String>,
    val apkDownloadUrl: String,
    val fallbackApkUrl: String? = null,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val publishedDate: String
)

data class DownloadProgress(
    val progressPercent: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val completedFilePath: String? = null
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(
        val currentVersion: String,
        val latestRelease: AppUpdateRelease?
    ) : AppUpdateUiState

    data class UpdateAvailable(
        val release: AppUpdateRelease,
        val currentVersion: String
    ) : AppUpdateUiState

    data class Downloading(
        val release: AppUpdateRelease,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateUiState

    data class ReadyToInstall(
        val release: AppUpdateRelease,
        val apkFilePath: String,
        val autoPromptPending: Boolean
    ) : AppUpdateUiState

    data class Error(
        val message: String,
        val release: AppUpdateRelease? = null
    ) : AppUpdateUiState
}

class AppUpdateService(
    private val client: OkHttpClient = defaultClient()
) {
    suspend fun fetchLatestRelease(): Result<AppUpdateRelease?> = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null

        // Source 1 (Primary): GitHub Pages docs/version.json with cache-busting
        val pagesManifest = try {
            fetchFromPagesVersionJson(PAGES_VERSION_JSON_URL)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            lastError = e
            null
        }

        // Source 2 (Fallback): GitHub Releases API latest
        val githubLatest = try {
            fetchSingleRelease(LATEST_RELEASE_URL)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (lastError == null) lastError = e
            null
        }

        // Pick whichever valid source has the higher version (prevents CDN propagation delay lag)
        val bestFromPrimaryOrApi = chooseBestRelease(pagesManifest, githubLatest)
        if (bestFromPrimaryOrApi != null) {
            return@withContext Result.success(bestFromPrimaryOrApi)
        }

        val listFallback = try {
            fetchFirstFromReleasesList(RELEASES_LIST_URL)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            lastError = e
            null
        }
        if (listFallback != null) {
            return@withContext Result.success(listFallback)
        }

        val webFallback = try {
            fetchReleaseFromWebRedirect()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            lastError = e
            null
        }
        if (webFallback != null) {
            return@withContext Result.success(webFallback)
        }

        if (lastError != null) {
            Result.failure(lastError)
        } else {
            Result.success(null)
        }
    }

    private fun chooseBestRelease(first: AppUpdateRelease?, second: AppUpdateRelease?): AppUpdateRelease? {
        if (first == null) return second
        if (second == null) return first
        return if (
            isNewerVersion(
                remoteVersion = second.versionName,
                currentVersion = first.versionName,
                remoteVersionCode = second.versionCode,
                currentVersionCode = first.versionCode
            )
        ) {
            second
        } else {
            first
        }
    }

    private fun noCacheRequestBuilder(url: String): Request.Builder {
        return Request.Builder()
            .url(appendCacheBuster(url))
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Expires", "0")
            .header("User-Agent", USER_AGENT)
    }

    private fun fetchFromPagesVersionJson(url: String): AppUpdateRelease? {
        val request = noCacheRequestBuilder(url)
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val body = response.body?.string()?.trim().orEmpty()
            if (body.isEmpty() || !body.startsWith("{")) return null
            return parseVersionJsonManifest(body)
        }
    }

    internal fun parseVersionJsonManifest(jsonText: String): AppUpdateRelease? {
        val obj = JSONObject(jsonText)
        val rawVersion = obj.optString("versionName").trim()
        val rawTag = obj.optString("tagName").trim().ifBlank {
            if (rawVersion.isNotEmpty()) "v${normalizeVersionString(rawVersion)}" else ""
        }
        val versionName = normalizeVersionString(rawVersion.ifBlank { rawTag })
        if (versionName.isEmpty()) return null

        val versionCode = obj.optLong("versionCode", 0L)
        val apkFileName = obj.optString("apkFileName").trim().ifBlank { PREFERRED_APK_NAME }
        val apkDownloadUrl = obj.optString("apkDownloadUrl").trim().ifBlank { DIRECT_PAGES_APK_URL }
        val fallbackApkUrl = obj.optString("fallbackApkUrl").trim().ifBlank { DIRECT_RELEASE_APK_FALLBACK_URL }
        val apkSizeBytes = obj.optLong("apkSizeBytes", 0L)
        val publishedDate = obj.optString("publishedDate").trim().take(10)

        val changelogArray = obj.optJSONArray("changelog")
        val notes = buildList {
            if (changelogArray != null) {
                for (i in 0 until changelogArray.length()) {
                    val line = changelogArray.optString(i).trim()
                    if (line.isNotEmpty()) add(line)
                }
            }
        }.ifEmpty { currentVersionChangelog }

        return AppUpdateRelease(
            tagName = rawTag.ifBlank { "v$versionName" },
            versionName = versionName,
            versionCode = versionCode,
            releaseTitle = "أسواقي ${rawTag.ifBlank { "v$versionName" }}",
            changelogLines = notes,
            apkDownloadUrl = apkDownloadUrl,
            fallbackApkUrl = fallbackApkUrl,
            apkFileName = apkFileName,
            apkSizeBytes = apkSizeBytes,
            publishedDate = publishedDate
        )
    }

    private fun fetchReleaseFromWebRedirect(): AppUpdateRelease? {
        val request = noCacheRequestBuilder(WEB_LATEST_RELEASE_URL)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val finalUrl = response.request.url.toString()
            val marker = "/releases/tag/"
            val idx = finalUrl.indexOf(marker)
            if (idx == -1) return null
            val rawTag = finalUrl.substring(idx + marker.length)
                .substringBefore('?')
                .substringBefore('#')
                .substringBefore('/')
                .trim()
            if (rawTag.isEmpty()) return null
            return AppUpdateRelease(
                tagName = rawTag,
                versionName = normalizeVersionString(rawTag),
                versionCode = 0L,
                releaseTitle = "أسواقي $rawTag",
                changelogLines = currentVersionChangelog,
                apkDownloadUrl = DIRECT_RELEASE_APK_FALLBACK_URL,
                fallbackApkUrl = DIRECT_PAGES_APK_URL,
                apkFileName = PREFERRED_APK_NAME,
                apkSizeBytes = 0L,
                publishedDate = ""
            )
        }
    }

    private fun fetchSingleRelease(url: String): AppUpdateRelease? {
        val request = noCacheRequestBuilder(url)
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val body = response.body?.string()?.trim().orEmpty()
            if (body.isEmpty() || !body.startsWith("{")) return null
            return parseReleaseJson(body)
        }
    }

    private fun fetchFirstFromReleasesList(url: String): AppUpdateRelease? {
        val request = noCacheRequestBuilder(url)
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val body = response.body?.string()?.trim().orEmpty()
            if (body.isEmpty() || !body.startsWith("[")) return null
            val array = JSONArray(body)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false)) continue
                val parsed = parseReleaseObject(obj)
                if (parsed != null) return parsed
            }
            return null
        }
    }

    internal fun parseReleaseJson(jsonText: String): AppUpdateRelease? {
        val obj = JSONObject(jsonText)
        return parseReleaseObject(obj)
    }

    private fun parseReleaseObject(obj: JSONObject): AppUpdateRelease? {
        val tagName = obj.optString("tag_name").trim()
        if (tagName.isEmpty()) return null
        val versionName = normalizeVersionString(tagName)
        val releaseTitle = obj.optString("name").trim().ifBlank { "أسواقي $tagName" }
        val rawBody = obj.optString("body").orEmpty()
        val publishedDate = obj.optString("published_at").take(10)

        val assets = obj.optJSONArray("assets") ?: JSONArray()
        var preferredUrl = ""
        var preferredName = ""
        var preferredSize = 0L

        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").trim()
            val url = asset.optString("browser_download_url").trim()
            val size = asset.optLong("size", 0L)
            if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                val isHighestPriority = name.equals(PREFERRED_APK_NAME, ignoreCase = true)
                val isLegacyPriority = name.equals(LEGACY_APK_NAME, ignoreCase = true) &&
                    !preferredName.equals(PREFERRED_APK_NAME, ignoreCase = true)
                if (preferredUrl.isEmpty() || isHighestPriority || isLegacyPriority) {
                    preferredUrl = url
                    preferredName = name
                    preferredSize = size
                }
            }
        }

        if (preferredUrl.isEmpty()) return null

        val notes = parseChangelogLines(rawBody).ifEmpty {
            currentVersionChangelog
        }

        return AppUpdateRelease(
            tagName = tagName,
            versionName = versionName,
            versionCode = 0L,
            releaseTitle = releaseTitle,
            changelogLines = notes,
            apkDownloadUrl = preferredUrl,
            fallbackApkUrl = DIRECT_PAGES_APK_URL,
            apkFileName = preferredName.ifBlank { PREFERRED_APK_NAME },
            apkSizeBytes = preferredSize,
            publishedDate = publishedDate
        )
    }

    fun downloadApk(
        context: Context,
        release: AppUpdateRelease
    ): Flow<DownloadProgress> = flow {
        val appContext = context.applicationContext
        val updatesDir = File(appContext.cacheDir, UPDATES_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        val partFile = File(updatesDir, UPDATE_PART_FILE_NAME)
        val targetFile = File(updatesDir, UPDATE_APK_FILE_NAME)
        if (partFile.exists()) partFile.delete()
        if (targetFile.exists()) targetFile.delete()

        emit(
            DownloadProgress(
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes.coerceAtLeast(0L)
            )
        )

        val candidateUrls = buildList {
            if (release.apkDownloadUrl.isNotBlank()) add(release.apkDownloadUrl)
            val fallback = release.fallbackApkUrl
            if (!fallback.isNullOrBlank() && fallback != release.apkDownloadUrl) add(fallback)
        }

        var lastDownloadError: Throwable? = null
        var succeeded = false

        for (candidateUrl in candidateUrls) {
            if (partFile.exists()) partFile.delete()
            val request = noCacheRequestBuilder(candidateUrl)
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("تعذر تنزيل التحديث (HTTP ${response.code})")
                    }
                    val contentType = response.header("Content-Type").orEmpty()
                    if (contentType.contains("text/html", ignoreCase = true)) {
                        error("الخادم أعاد صفحة HTML بدلاً من ملف APK")
                    }
                    val body = response.body ?: error("ملف التحديث فارغ من الخادم")
                    val contentLength = body.contentLength()
                    val totalBytes = when {
                        contentLength > 0L -> contentLength
                        release.apkSizeBytes > 0L -> release.apkSizeBytes
                        else -> 0L
                    }

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = 0L
                            var lastPercent = 0
                            var lastEmitTime = System.currentTimeMillis()

                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val percent = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                } else {
                                    0
                                }
                                val now = System.currentTimeMillis()
                                if (percent > lastPercent || (now - lastEmitTime) >= 150L) {
                                    lastPercent = percent
                                    lastEmitTime = now
                                    emit(
                                        DownloadProgress(
                                            progressPercent = percent,
                                            downloadedBytes = downloaded,
                                            totalBytes = if (totalBytes > 0L) totalBytes else downloaded
                                        )
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    currentCoroutineContext().ensureActive()

                    if (!isValidApkZipHeader(partFile)) {
                        partFile.delete()
                        error("الملف الذي تم تنزيله غير صالح للتثبيت (رأس PK مفقود)")
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!partFile.renameTo(targetFile)) {
                        partFile.copyTo(targetFile, overwrite = true)
                        partFile.delete()
                    }

                    val finalSize = targetFile.length()
                    emit(
                        DownloadProgress(
                            progressPercent = 100,
                            downloadedBytes = finalSize,
                            totalBytes = finalSize,
                            completedFilePath = targetFile.absolutePath
                        )
                    )
                    succeeded = true
                }
                if (succeeded) break
            } catch (e: CancellationException) {
                if (partFile.exists()) partFile.delete()
                throw e
            } catch (e: Throwable) {
                if (partFile.exists()) partFile.delete()
                lastDownloadError = e
            }
        }

        if (!succeeded) {
            throw (lastDownloadError ?: IllegalStateException("تعذر تنزيل التحديث"))
        }
    }.flowOn(Dispatchers.IO)

    private fun isValidApkZipHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 64_000L) return false
        return runCatching {
            file.inputStream().use { stream ->
                val b0 = stream.read()
                val b1 = stream.read()
                b0 == 0x50 && b1 == 0x4B // 'PK' ZIP/APK signature
            }
        }.getOrDefault(false)
    }

    companion object {
        internal const val PAGES_VERSION_JSON_URL = "https://k9rde.github.io/Markets/version.json"
        internal const val DIRECT_PAGES_APK_URL = "https://k9rde.github.io/Markets/markets.apk"
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/k9rde/Markets/releases/latest"
        private const val RELEASES_LIST_URL = "https://api.github.com/repos/k9rde/Markets/releases?per_page=3"
        private const val WEB_LATEST_RELEASE_URL = "https://github.com/k9rde/Markets/releases/latest"
        private const val DIRECT_RELEASE_APK_FALLBACK_URL = "https://github.com/k9rde/Markets/releases/latest/download/markets.apk"
        private const val PREFERRED_APK_NAME = "markets.apk"
        private const val LEGACY_APK_NAME = "Aswaqi-Markets.apk"
        private const val USER_AGENT = "AswaqiInventoryApp/1.2 (Android)"
        private const val UPDATES_DIR_NAME = "updates"
        private const val UPDATE_PART_FILE_NAME = "aswaqi_update.apk.part"
        private const val UPDATE_APK_FILE_NAME = "aswaqi_update.apk"

        val currentAppVersionName: String
            get() = normalizeVersionString(BuildConfig.VERSION_NAME)

        val currentVersionChangelog: List<String> = listOf(
            "حل مشكلة صلاحيات الانضمام للشركاء عبر كود الدعوة ورمز PIN بالكامل.",
            "إضافة باركود QR لدعوة الشريك مع خيار المسح بالكاميرا أو الإدخال اليدوي.",
            "إضافة ميزة التحديد المفرد وتحديد الكل في المخزون للنقل بين الأقسام أو الحذف الجماعي.",
            "جلب معلومات المنتج تلقائياً عبر الإنترنت عند مسح باركود جديد (الاسم، القسم، الوحدة، الشركة والحجم).",
            "توحيد أيقونة التطبيق لتطابق شعار التطبيق نفسه وإصلاح بناء GitHub Actions التلقائي."
        )

        fun appendCacheBuster(url: String, timestampMillis: Long = System.currentTimeMillis()): String {
            val clean = url.trim()
            if (clean.isEmpty()) return clean
            val separator = if (clean.contains("?")) "&" else "?"
            return "${clean}${separator}t=${timestampMillis}"
        }

        fun normalizeVersionString(raw: String): String {
            return raw.trim().removePrefix("v").removePrefix("V")
        }

        fun isNewerVersion(
            remoteVersion: String,
            currentVersion: String = currentAppVersionName,
            remoteVersionCode: Long = 0L,
            currentVersionCode: Long = BuildConfig.VERSION_CODE.toLong()
        ): Boolean {
            val remoteParts = parseVersionSegments(remoteVersion)
            val currentParts = parseVersionSegments(currentVersion)
            if (remoteParts.isNotEmpty() && currentParts.isNotEmpty()) {
                val maxLen = maxOf(remoteParts.size, currentParts.size)
                for (i in 0 until maxLen) {
                    val r = remoteParts.getOrElse(i) { 0 }
                    val c = currentParts.getOrElse(i) { 0 }
                    if (r > c) return true
                    if (r < c) return false
                }
            }
            if (remoteVersionCode > 0L && currentVersionCode > 0L) {
                return remoteVersionCode > currentVersionCode
            }
            return false
        }

        private fun parseVersionSegments(raw: String): List<Int> {
            val cleaned = normalizeVersionString(raw)
                .substringBefore('-')
                .substringBefore('+')
            return cleaned.split('.')
                .mapNotNull { segment ->
                    val digits = segment.filter { it.isDigit() }
                    digits.toIntOrNull()
                }
        }

        internal fun parseChangelogLines(markdownBody: String): List<String> {
            if (markdownBody.isBlank()) return emptyList()
            val result = mutableListOf<String>()
            var skipInstallSection = false
            markdownBody.lines().forEach { rawLine ->
                val trimmed = rawLine.trim()
                if (trimmed.isEmpty()) return@forEach

                if (trimmed.startsWith("#")) {
                    val heading = trimmed.trimStart('#').trim()
                    skipInstallSection = heading.contains("التثبيت") || heading.contains("Install", ignoreCase = true)
                    return@forEach
                }
                if (skipInstallSection) return@forEach

                val isBullet = trimmed.startsWith("- ") ||
                    trimmed.startsWith("* ") ||
                    trimmed.startsWith("• ")
                if (isBullet || result.size < 8) {
                    val cleaned = trimmed
                        .removePrefix("- ")
                        .removePrefix("* ")
                        .removePrefix("• ")
                        .replace("**", "")
                        .replace("__", "")
                        .replace("`", "")
                        .trim()
                    if (cleaned.isNotEmpty() &&
                        !cleaned.startsWith("حمّل ملف") &&
                        !cleaned.startsWith("تطبيق أندرويد متكامل")
                    ) {
                        result.add(cleaned)
                    }
                }
            }
            return result.distinct().take(12)
        }

        fun formatBytesMb(bytes: Long): String {
            if (bytes <= 0L) return "0.0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return String.format(Locale.US, "%.1f MB", mb)
        }

        fun canInstallUnknownApps(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.packageManager.canRequestPackageInstalls()
            } else {
                true
            }
        }

        fun buildInstallPermissionIntent(context: Context): Intent {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                )
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }
        }

        fun buildInstallApkIntent(context: Context, apkFile: File): Intent? {
            if (!apkFile.exists()) return null
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                apkFile
            )
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        fun buildUninstallSelfIntent(context: Context): Intent {
            return Intent(
                Intent.ACTION_DELETE,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        fun evaluateArchiveCompatibility(
            expectedPackageName: String,
            archivePackageName: String?,
            archiveVersionCode: Long,
            installedVersionCode: Long,
            archiveCertSha256: String?,
            installedCertSha256: String?
        ): ApkInstallStatus {
            if (archivePackageName.isNullOrBlank()) return ApkInstallStatus.INVALID_ARCHIVE
            if (archivePackageName != expectedPackageName) return ApkInstallStatus.PACKAGE_MISMATCH
            if (archiveVersionCode > 0L && installedVersionCode > 0L && archiveVersionCode <= installedVersionCode) {
                return ApkInstallStatus.VERSION_DOWNGRADE
            }
            if (!archiveCertSha256.isNullOrBlank() &&
                !installedCertSha256.isNullOrBlank() &&
                !archiveCertSha256.equals(installedCertSha256, ignoreCase = true)
            ) {
                return ApkInstallStatus.SIGNATURE_MISMATCH
            }
            return ApkInstallStatus.COMPATIBLE
        }

        fun inspectDownloadedApk(context: Context, apkFile: File): ApkInstallCheck {
            if (!apkFile.exists() || apkFile.length() < 64_000L) {
                return ApkInstallCheck(status = ApkInstallStatus.INVALID_ARCHIVE)
            }
            return runCatching {
                val pm = context.packageManager
                val archiveInfo = readArchivePackageInfo(pm, apkFile.absolutePath)
                    ?: return ApkInstallCheck(status = ApkInstallStatus.INVALID_ARCHIVE)

                val installedInfo = readInstalledPackageInfo(pm, context.packageName)
                val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
                val installedVersionCode = installedInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 0L
                val archiveCert = extractFirstCertSha256(archiveInfo)
                val installedCert = installedInfo?.let { extractFirstCertSha256(it) }

                val status = evaluateArchiveCompatibility(
                    expectedPackageName = context.packageName,
                    archivePackageName = archiveInfo.packageName,
                    archiveVersionCode = archiveVersionCode,
                    installedVersionCode = installedVersionCode,
                    archiveCertSha256 = archiveCert,
                    installedCertSha256 = installedCert
                )

                ApkInstallCheck(
                    status = status,
                    archiveVersionName = archiveInfo.versionName,
                    archiveVersionCode = archiveVersionCode,
                    installedVersionCode = installedVersionCode,
                    archiveCertSha256 = archiveCert,
                    installedCertSha256 = installedCert
                )
            }.getOrElse {
                ApkInstallCheck(status = ApkInstallStatus.INVALID_ARCHIVE)
            }
        }

        @Suppress("DEPRECATION")
        private fun readArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val modern = pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                if (modern != null && modern.signingInfo != null) {
                    return modern
                }
            }
            return pm.getPackageArchiveInfo(
                apkPath,
                PackageManager.GET_SIGNATURES
            )
        }

        @Suppress("DEPRECATION")
        private fun readInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val modern = pm.getPackageInfo(
                        packageName,
                        PackageManager.GET_SIGNING_CERTIFICATES
                    )
                    if (modern.signingInfo != null) return modern
                }
                pm.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES
                )
            }.getOrNull()
        }

        @Suppress("DEPRECATION")
        private fun extractFirstCertSha256(info: PackageInfo): String? {
            val sigBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo
                val modernBytes = signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                    ?: signingInfo?.signingCertificateHistory?.firstOrNull()?.toByteArray()
                modernBytes ?: info.signatures?.firstOrNull()?.toByteArray()
            } else {
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (sigBytes == null || sigBytes.isEmpty()) return null
            val digest = MessageDigest.getInstance("SHA-256").digest(sigBytes)
            return digest.joinToString("") { "%02X".format(it) }
        }

        fun clearCachedUpdates(context: Context) {
            runCatching {
                val updatesDir = File(context.applicationContext.cacheDir, UPDATES_DIR_NAME)
                if (updatesDir.exists()) {
                    updatesDir.listFiles()?.forEach { it.delete() }
                }
            }
        }

        private fun defaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }
    }
}
