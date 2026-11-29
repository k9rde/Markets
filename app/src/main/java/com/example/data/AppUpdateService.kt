package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AppUpdateRelease(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val changelogLines: List<String>,
    val apkDownloadUrl: String,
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

        val primary = try {
            fetchSingleRelease(LATEST_RELEASE_URL)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            lastError = e
            null
        }
        if (primary != null) {
            return@withContext Result.success(primary)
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

    private fun fetchReleaseFromWebRedirect(): AppUpdateRelease? {
        val request = Request.Builder()
            .url(WEB_LATEST_RELEASE_URL)
            .header("User-Agent", USER_AGENT)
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
                releaseTitle = "أسواقي $rawTag",
                changelogLines = currentVersionChangelog,
                apkDownloadUrl = DIRECT_APK_FALLBACK_URL,
                apkFileName = "Aswaqi-Markets.apk",
                apkSizeBytes = 0L,
                publishedDate = ""
            )
        }
    }

    private fun fetchSingleRelease(url: String): AppUpdateRelease? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", USER_AGENT)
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
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", USER_AGENT)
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
                if (preferredUrl.isEmpty() || name.equals("Aswaqi-Markets.apk", ignoreCase = true)) {
                    preferredUrl = url
                    preferredName = name
                    preferredSize = size
                }
            }
        }

        if (preferredUrl.isEmpty()) return null

        val notes = parseChangelogLines(rawBody).ifEmpty {
            listOf("تحسينات عامة على الأداء والاستقرار وإصلاح المشاكل")
        }

        return AppUpdateRelease(
            tagName = tagName,
            versionName = versionName,
            releaseTitle = releaseTitle,
            changelogLines = notes,
            apkDownloadUrl = preferredUrl,
            apkFileName = preferredName.ifBlank { "Aswaqi-Markets.apk" },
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

        val request = Request.Builder()
            .url(release.apkDownloadUrl)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("تعذر تنزيل التحديث (HTTP ${response.code})")
            }
            val body = response.body ?: error("ملف التحديث فارغ من الخادم")
            val contentLength = body.contentLength()
            val totalBytes = when {
                contentLength > 0L -> contentLength
                release.apkSizeBytes > 0L -> release.apkSizeBytes
                else -> 0L
            }

            try {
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
                    error("الملف الذي تم تنزيله غير صالح للتثبيت")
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
            } catch (e: Throwable) {
                if (partFile.exists()) partFile.delete()
                throw e
            }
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
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/k9rde/Markets/releases/latest"
        private const val RELEASES_LIST_URL = "https://api.github.com/repos/k9rde/Markets/releases?per_page=3"
        private const val WEB_LATEST_RELEASE_URL = "https://github.com/k9rde/Markets/releases/latest"
        private const val DIRECT_APK_FALLBACK_URL = "https://github.com/k9rde/Markets/releases/latest/download/Aswaqi-Markets.apk"
        private const val USER_AGENT = "AswaqiInventoryApp/1.2 (Android)"
        private const val UPDATES_DIR_NAME = "updates"
        private const val UPDATE_PART_FILE_NAME = "aswaqi_update.apk.part"
        private const val UPDATE_APK_FILE_NAME = "aswaqi_update.apk"

        val currentAppVersionName: String
            get() = normalizeVersionString(BuildConfig.VERSION_NAME)

        val currentVersionChangelog: List<String> = listOf(
            "إضافة نافذة إشعار التحديث التلقائية فور فتح التطبيق (حتى قبل تسجيل الدخول) مع شريط تنبيه علوي عند توفر نسخة جديدة.",
            "تحسين تناسق صفحات الجرد والمخزون والتنبيهات مع شاشة الهاتف وتقليص القوائم الثابتة لمساحة عرض أكبر.",
            "إضافة زر الحذف النهائي وزر التصفير السريع داخل الجرد والتنبيهات والدفعات المجمّعة.",
            "التحديث المباشر من داخل التطبيق مع شريط تقدم من 0% إلى 100% وطلب التثبيت التلقائي فور الاكتمال."
        )

        fun normalizeVersionString(raw: String): String {
            return raw.trim().removePrefix("v").removePrefix("V")
        }

        fun isNewerVersion(remoteVersion: String, currentVersion: String = currentAppVersionName): Boolean {
            val remoteParts = parseVersionSegments(remoteVersion)
            val currentParts = parseVersionSegments(currentVersion)
            if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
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
                "${context.packageName}.fileprovider",
                apkFile
            )
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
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
