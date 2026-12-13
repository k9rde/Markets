package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object AppUpdateController {
    private const val TAG = "AppUpdateController"
    private const val AUTO_CHECK_COOLDOWN_MILLIS = 2 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val service = AppUpdateService()

    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var checkJob: Job? = null
    private var downloadJob: Job? = null
    private var lastFetchedRelease: AppUpdateRelease? = null
    private var lastSuccessfulCheckMillis: Long = 0L
    private var dismissedTagForSession: String? = null

    fun checkForAppUpdate(silent: Boolean = false) {
        val currentState = _appUpdateState.value
        if (currentState is AppUpdateUiState.Downloading || currentState is AppUpdateUiState.ReadyToInstall) {
            if (!silent) _showUpdateDialog.value = true
            return
        }

        val now = System.currentTimeMillis()
        if (silent) {
            if (checkJob?.isActive == true) return
            if (lastSuccessfulCheckMillis > 0L && (now - lastSuccessfulCheckMillis) < AUTO_CHECK_COOLDOWN_MILLIS) {
                return
            }
        }

        checkJob?.cancel()
        if (!silent) {
            _appUpdateState.value = AppUpdateUiState.Checking
            _showUpdateDialog.value = true
        }

        checkJob = scope.launch {
            val result = service.fetchLatestRelease()
            result.onSuccess { release ->
                lastSuccessfulCheckMillis = System.currentTimeMillis()
                lastFetchedRelease = release
                val currentVersion = AppUpdateService.currentAppVersionName
                if (release != null &&
                    AppUpdateService.isNewerVersion(
                        remoteVersion = release.versionName,
                        currentVersion = currentVersion,
                        remoteVersionCode = release.versionCode,
                        currentVersionCode = BuildConfig.VERSION_CODE.toLong()
                    )
                ) {
                    _appUpdateState.value = AppUpdateUiState.UpdateAvailable(
                        release = release,
                        currentVersion = currentVersion
                    )
                    if (!silent || dismissedTagForSession != release.tagName) {
                        _showUpdateDialog.value = true
                    }
                } else {
                    _appUpdateState.value = AppUpdateUiState.UpToDate(
                        currentVersion = currentVersion,
                        latestRelease = release
                    )
                }
            }.onFailure { err ->
                Log.w(TAG, "App update check failed", err)
                if (!silent) {
                    _appUpdateState.value = AppUpdateUiState.Error(
                        message = "تعذر الاتصال للتحقق من التحديثات، تأكد من اتصال الإنترنت وحاول مجدداً."
                    )
                }
            }
        }
    }

    fun openUpdateOrWhatsNewDialog() {
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.Idle) {
            _appUpdateState.value = AppUpdateUiState.UpToDate(
                currentVersion = AppUpdateService.currentAppVersionName,
                latestRelease = lastFetchedRelease
            )
        }
        _showUpdateDialog.value = true
    }

    fun dismissUpdateDialog() {
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.Downloading) return
        if (current is AppUpdateUiState.UpdateAvailable) {
            dismissedTagForSession = current.release.tagName
        }
        _showUpdateDialog.value = false
    }

    fun startDirectApkDownload(context: Context, release: AppUpdateRelease) {
        if (_appUpdateState.value is AppUpdateUiState.Downloading) return
        val appContext = context.applicationContext
        downloadJob?.cancel()
        _showUpdateDialog.value = true
        _appUpdateState.value = AppUpdateUiState.Downloading(
            release = release,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes
        )
        downloadJob = scope.launch {
            try {
                service.downloadApk(appContext, release).collect { progress ->
                    val completedPath = progress.completedFilePath
                    if (progress.progressPercent >= 100 && completedPath != null) {
                        _appUpdateState.value = AppUpdateUiState.ReadyToInstall(
                            release = release,
                            apkFilePath = completedPath,
                            autoPromptPending = true
                        )
                    } else {
                        _appUpdateState.value = AppUpdateUiState.Downloading(
                            release = release,
                            progressPercent = progress.progressPercent,
                            downloadedBytes = progress.downloadedBytes,
                            totalBytes = progress.totalBytes
                        )
                    }
                }
            } catch (e: CancellationException) {
                _appUpdateState.value = AppUpdateUiState.UpdateAvailable(
                    release = release,
                    currentVersion = AppUpdateService.currentAppVersionName
                )
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Direct APK download failed", e)
                _appUpdateState.value = AppUpdateUiState.Error(
                    message = e.localizedMessage ?: "تعذر تنزيل ملف التحديث، حاول مرة أخرى.",
                    release = release
                )
            }
        }
    }

    fun cancelApkDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun markAutoInstallPromptConsumed() {
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.ReadyToInstall && current.autoPromptPending) {
            _appUpdateState.value = current.copy(autoPromptPending = false)
        }
    }
}
