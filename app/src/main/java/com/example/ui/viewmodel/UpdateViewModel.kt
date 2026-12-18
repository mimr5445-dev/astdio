package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.update.ApkSessionInstaller
import com.example.update.AppUpdateManager
import com.example.update.DeltaPatchInfo
import com.example.update.InstallEvent
import com.example.update.InstalledAppInfo
import com.example.update.PreparedUpdate
import com.example.update.UpdateCheckResult
import com.example.update.UpdateManifest
import com.example.util.ArabicFormatters
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val latestVersionName: String?) : UpdateUiState
    data object NoReleasesYet : UpdateUiState
    data class Available(
        val manifest: UpdateManifest,
        val matchingPatch: DeltaPatchInfo?,
        val signatureCompatible: Boolean
    ) : UpdateUiState
    data class Downloading(
        val manifest: UpdateManifest,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val isDelta: Boolean
    ) : UpdateUiState
    data class Verifying(val manifest: UpdateManifest) : UpdateUiState
    data class Patching(val manifest: UpdateManifest, val progress: Float) : UpdateUiState
    data class ReadyToInstall(
        val prepared: PreparedUpdate,
        val isInstalling: Boolean = false,
        val pendingConfirmIntent: Intent? = null,
        val confirmLaunchNonce: Int = 0,
        val installError: String? = null,
        val installErrorDetail: String? = null
    ) : UpdateUiState
    data class AuthRequired(val releasesPageUrl: String) : UpdateUiState
    data class Error(val message: String, val releasesPageUrl: String) : UpdateUiState
}

class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val manager = AppUpdateManager(application)
    private var activeJob: Job? = null
    private var lastAvailableState: UpdateUiState.Available? = null

    private val _installedInfo = MutableStateFlow<InstalledAppInfo?>(null)
    val installedInfo: StateFlow<InstalledAppInfo?> = _installedInfo.asStateFlow()

    private val _uiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private val _configuredRepo = MutableStateFlow(manager.getConfiguredRepo())
    val configuredRepo: StateFlow<String> = _configuredRepo.asStateFlow()

    private val _hasAccessToken = MutableStateFlow(manager.getAccessToken().isNotBlank())
    val hasAccessToken: StateFlow<Boolean> = _hasAccessToken.asStateFlow()

    private val _lastCheckedAt = MutableStateFlow(manager.getLastCheckedAt())
    val lastCheckedAt: StateFlow<Long> = _lastCheckedAt.asStateFlow()

    private val _cachedBytes = MutableStateFlow(0L)
    val cachedBytes: StateFlow<Long> = _cachedBytes.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val hasAvailableUpdate: StateFlow<Boolean> = _uiState
        .map { it is UpdateUiState.Available || it is UpdateUiState.ReadyToInstall }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { manager.cleanupInstalledAndLegacyUpdates() }
            val info = manager.inspectInstalledApp()
            _installedInfo.value = info
            refreshCacheSize()
            if (manager.shouldRunBackgroundCheck()) {
                checkForUpdates(silent = true)
            }
        }

        viewModelScope.launch {
            ApkSessionInstaller.events.collect { event ->
                val current = _uiState.value as? UpdateUiState.ReadyToInstall ?: return@collect
                when (event) {
                    is InstallEvent.PendingUserAction -> {
                        _uiState.value = current.copy(
                            isInstalling = true,
                            pendingConfirmIntent = event.confirmIntent,
                            confirmLaunchNonce = current.confirmLaunchNonce + 1,
                            installError = null,
                            installErrorDetail = null
                        )
                    }
                    is InstallEvent.Succeeded -> {
                        _uiState.value = current.copy(
                            isInstalling = false,
                            pendingConfirmIntent = null,
                            installError = null,
                            installErrorDetail = null
                        )
                        _statusMessage.value = "تم تثبيت التحديث بنجاح."
                    }
                    is InstallEvent.Failed -> {
                        _uiState.value = current.copy(
                            isInstalling = false,
                            pendingConfirmIntent = null,
                            installError = event.userMessage,
                            installErrorDetail = event.rawDetail
                        )
                    }
                }
            }
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        val state = _uiState.value
        if (state is UpdateUiState.Checking ||
            state is UpdateUiState.Downloading ||
            state is UpdateUiState.Patching ||
            state is UpdateUiState.Verifying ||
            (state is UpdateUiState.ReadyToInstall && state.isInstalling)
        ) {
            return
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            if (!silent) {
                _uiState.value = UpdateUiState.Checking
            }
            val info = _installedInfo.value ?: manager.inspectInstalledApp().also {
                _installedInfo.value = it
            }
            val result = manager.checkForUpdates(info)
            _lastCheckedAt.value = manager.getLastCheckedAt()
            refreshCacheSize()

            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val available = UpdateUiState.Available(
                        manifest = result.manifest,
                        matchingPatch = result.matchingPatch,
                        signatureCompatible = result.signatureCompatible
                    )
                    lastAvailableState = available
                    _uiState.value = available
                }
                is UpdateCheckResult.UpToDate -> {
                    lastAvailableState = null
                    if (!silent || _uiState.value is UpdateUiState.Idle) {
                        _uiState.value = if (silent) {
                            UpdateUiState.Idle
                        } else {
                            UpdateUiState.UpToDate(result.latestVersionName)
                        }
                    }
                }
                UpdateCheckResult.NoReleasesYet -> {
                    lastAvailableState = null
                    if (!silent) {
                        _uiState.value = UpdateUiState.NoReleasesYet
                    }
                }
                is UpdateCheckResult.AuthRequired -> {
                    if (!silent) {
                        _uiState.value = UpdateUiState.AuthRequired(result.releasesPageUrl)
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (!silent) {
                        _uiState.value = UpdateUiState.Error(result.message, result.releasesPageUrl)
                    }
                }
            }
        }
    }

    fun startUpdateDownload(useDeltaIfAvailable: Boolean = true) {
        val current = (_uiState.value as? UpdateUiState.Available) ?: lastAvailableState ?: return
        val patch = if (useDeltaIfAvailable) current.matchingPatch else null

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = UpdateUiState.Downloading(
                manifest = current.manifest,
                downloadedBytes = 0L,
                totalBytes = patch?.sizeBytes ?: current.manifest.apk.sizeBytes,
                isDelta = patch != null
            )
            try {
                val prepared = manager.downloadAndPrepareUpdate(
                    manifest = current.manifest,
                    patch = patch,
                    onDownloadProgress = { dl, total, isDelta ->
                        _uiState.value = UpdateUiState.Downloading(
                            manifest = current.manifest,
                            downloadedBytes = dl,
                            totalBytes = total,
                            isDelta = isDelta
                        )
                    },
                    onVerifying = {
                        _uiState.value = UpdateUiState.Verifying(current.manifest)
                    },
                    onPatchProgress = { progress ->
                        _uiState.value = UpdateUiState.Patching(current.manifest, progress)
                    }
                )
                refreshCacheSize()
                _uiState.value = UpdateUiState.ReadyToInstall(prepared = prepared)
            } catch (e: CancellationException) {
                refreshCacheSize()
                _uiState.value = lastAvailableState ?: UpdateUiState.Idle
                throw e
            } catch (e: Exception) {
                refreshCacheSize()
                _uiState.value = UpdateUiState.Error(
                    message = e.localizedMessage ?: "تعذر تحميل التحديث أو التحقق منه.",
                    releasesPageUrl = current.manifest.releasePageUrl.ifBlank { manager.releasesPageUrl() }
                )
            }
        }
    }

    fun startSessionInstall() {
        val current = _uiState.value as? UpdateUiState.ReadyToInstall ?: return
        if (current.isInstalling && current.pendingConfirmIntent != null) {
            // Re-emit the pending OS confirmation dialog if the user tapped Install again.
            _uiState.value = current.copy(confirmLaunchNonce = current.confirmLaunchNonce + 1)
            return
        }
        if (current.isInstalling) return

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = current.copy(
                isInstalling = true,
                pendingConfirmIntent = null,
                installError = null,
                installErrorDetail = null
            )
            try {
                val installed = _installedInfo.value ?: manager.inspectInstalledApp().also {
                    _installedInfo.value = it
                }
                val archiveError = withContext(Dispatchers.IO) {
                    manager.verifyArchiveBeforeInstall(current.prepared.apkFile, installed)
                }
                if (archiveError != null) {
                    _uiState.value = current.copy(
                        isInstalling = false,
                        installError = archiveError,
                        installErrorDetail = "ARCHIVE_PRECHECK_FAILED"
                    )
                    return@launch
                }

                ApkSessionInstaller.stageAndCommit(
                    appContext = getApplication(),
                    apkFile = current.prepared.apkFile,
                    versionName = current.prepared.versionName
                )
            } catch (e: CancellationException) {
                _uiState.value = current.copy(isInstalling = false)
                throw e
            } catch (e: Exception) {
                _uiState.value = current.copy(
                    isInstalling = false,
                    installError = "تعذر بدء جلسة التثبيت عبر النظام.",
                    installErrorDetail = "${e.javaClass.simpleName}: ${e.localizedMessage.orEmpty()}"
                )
            }
        }
    }

    fun onConfirmIntentLaunchFailed(error: Throwable) {
        val current = _uiState.value as? UpdateUiState.ReadyToInstall ?: return
        _uiState.value = current.copy(
            isInstalling = false,
            installError = "تعذر فتح نافذة تأكيد التثبيت.",
            installErrorDetail = "${error.javaClass.simpleName}: ${error.localizedMessage.orEmpty()}"
        )
    }

    fun cancelActiveOperation() {
        activeJob?.cancel()
        activeJob = null
        _uiState.value = lastAvailableState ?: UpdateUiState.Idle
        viewModelScope.launch { refreshCacheSize() }
    }

    fun saveUpdateSource(repoInput: String, tokenInput: String?) {
        val cleanedRepo = repoInput.trim().removePrefix("https://github.com/").removeSuffix("/")
        val targetRepo = cleanedRepo.ifBlank { AppUpdateManager.DEFAULT_REPO }
        if (!UpdateManifest.isValidRepoSlug(targetRepo)) {
            _statusMessage.value = "صيغة المستودع غير صحيحة. مثال: mimr5445-dev/astdio"
            return
        }
        manager.setConfiguredRepo(targetRepo)
        _configuredRepo.value = manager.getConfiguredRepo()
        if (tokenInput != null && tokenInput.isNotBlank()) {
            manager.setAccessToken(tokenInput)
            _hasAccessToken.value = true
        }
        _statusMessage.value = "تم حفظ إعدادات مصدر التحديثات."
        checkForUpdates(silent = false)
    }

    fun clearAccessToken() {
        manager.setAccessToken("")
        _hasAccessToken.value = false
        _statusMessage.value = "تم حذف رمز الوصول المحلي."
    }

    fun clearUpdateCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { manager.clearCachedUpdates() }
            _cachedBytes.value = 0L
            if (_uiState.value is UpdateUiState.ReadyToInstall) {
                _uiState.value = lastAvailableState ?: UpdateUiState.Idle
            }
            _statusMessage.value = if (freed > 0L) {
                "تم تحرير ${ArabicFormatters.formatBytes(freed)} من ملفات التحديث المؤقتة."
            } else {
                "لا توجد ملفات تحديث مؤقتة لمسحها."
            }
        }
    }

    fun releasesPageUrl(): String = manager.releasesPageUrl()

    fun canRequestPackageInstalls(): Boolean = manager.canRequestPackageInstalls()

    fun buildInstallUri(apkFile: File): Uri = manager.buildInstallUri(apkFile)

    fun postMessage(message: String) {
        _statusMessage.value = message
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    private suspend fun refreshCacheSize() {
        _cachedBytes.value = withContext(Dispatchers.IO) { manager.getCachedUpdatesSizeBytes() }
    }
}
