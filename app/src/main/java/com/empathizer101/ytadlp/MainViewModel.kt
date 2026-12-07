package com.empathizer101.ytadlp

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.empathizer101.ytadlp.data.DownloadProgressSnapshot
import com.empathizer101.ytadlp.data.DownloadRepository
import com.empathizer101.ytadlp.data.StorageHelper
import com.empathizer101.ytadlp.model.AppSettings
import com.empathizer101.ytadlp.model.CookiesMode
import com.empathizer101.ytadlp.model.DiagnosticItem
import com.empathizer101.ytadlp.model.DownloadPresets
import com.empathizer101.ytadlp.model.ExistingFileAction
import com.empathizer101.ytadlp.model.ExistingFilePrompt
import com.empathizer101.ytadlp.model.LogSeverity
import com.empathizer101.ytadlp.model.UrlSessionRecord
import com.empathizer101.ytadlp.service.DownloadForegroundService
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ActiveModal {
    NONE,
    SETTINGS,
    WEBVIEW_COOKIES,
    CONFIG_EDITOR,
    DIAGNOSTICS,
    SUPPORTED_SITES,
    TUTORIAL,
    COOKIES_GUIDE,
    CHANGELOG,
    ABOUT,
}

data class MainUiState(
    val urlInput: String = "",
    val selectedPresetId: String = DownloadPresets.all.first().id,
    val playlistMode: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val activeModal: ActiveModal = ActiveModal.NONE,
    val settingsInitialTab: Int = 0,
    val existingFilePrompt: ExistingFilePrompt? = null,
    val isCheckingExistingFile: Boolean = false,
    val configEditorText: String = "",
    val diagnostics: List<DiagnosticItem> = emptyList(),
    val supportedSites: List<String> = emptyList(),
    val isLoadingSites: Boolean = false,
    val tutorialText: String = "",
    val changelogText: String = "",
    val snackbarMessage: String? = null,
    val requestLegacyStoragePermission: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext

    private val _uiState = MutableStateFlow(
        MainUiState(
            settings = AppSettings.load(appCtx),
            tutorialText = readAssetText("HOW_TO_USE.txt"),
            changelogText = readAssetText("CHANGELOG.md"),
        ),
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
    val engineState: StateFlow<DownloadProgressSnapshot> = DownloadRepository.state

    private fun readAssetText(fileName: String): String {
        return try {
            appCtx.assets.open(fileName).bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            ""
        }
    }

    fun onUrlChanged(newUrl: String) {
        _uiState.update { it.copy(urlInput = newUrl) }
    }

    fun onSharedUrlReceived(sharedText: String?) {
        if (sharedText.isNullOrBlank()) return
        val regex = Regex("""https?://\S+""")
        val extracted = regex.find(sharedText)?.value ?: sharedText.trim()
        _uiState.update { it.copy(urlInput = extracted, snackbarMessage = "Loaded shared URL into yt-Adlp") }
        DownloadRepository.appendLog("Received shared URL: $extracted", LogSeverity.INFO)
    }

    fun onPresetSelected(presetId: String) {
        val preset = DownloadPresets.findById(presetId)
        _uiState.update {
            it.copy(
                selectedPresetId = preset.id,
                playlistMode = if (preset.isPlaylistDefault) true else it.playlistMode,
            )
        }
    }

    fun onPlaylistToggle(enabled: Boolean) {
        _uiState.update { it.copy(playlistMode = enabled) }
    }

    fun updateSettings(newSettings: AppSettings) {
        AppSettings.save(appCtx, newSettings)
        _uiState.update { it.copy(settings = newSettings) }
    }

    fun onSafFolderPicked(uri: Uri?) {
        if (uri == null) return
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            appCtx.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: Exception) {
        }
        val doc = DocumentFile.fromTreeUri(appCtx, uri)
        val label = doc?.name?.let { "Custom/$it" } ?: "Custom Folder"
        updateSettings(
            _uiState.value.settings.copy(
                customTreeUri = uri.toString(),
                customFolderDisplay = label,
            ),
        )
        _uiState.update { it.copy(snackbarMessage = "Output folder set to $label") }
    }

    fun resetOutputFolderToDefault() {
        updateSettings(
            _uiState.value.settings.copy(
                customTreeUri = "",
                customFolderDisplay = "Downloads/yt-Adlp",
            ),
        )
        _uiState.update { it.copy(snackbarMessage = "Output folder reset to Downloads/yt-Adlp") }
    }

    fun onCookiesFilePicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val target = StorageHelper.getImportedCookiesFile(appCtx)
                appCtx.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { out -> input.copyTo(out) }
                }
                val doc = DocumentFile.fromSingleUri(appCtx, uri)
                val name = doc?.name ?: "cookies.txt"
                updateSettings(
                    _uiState.value.settings.copy(
                        cookiesMode = CookiesMode.IMPORTED_FILE,
                        importedCookiesLabel = name,
                    ),
                )
                _uiState.update { it.copy(snackbarMessage = "Imported $name (${target.length()} bytes)") }
                DownloadRepository.appendLog("Imported cookies file: $name", LogSeverity.SUCCESS)
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Failed to import cookies.txt: ${e.message}") }
            }
        }
    }

    fun onWebViewCookiesSaved(cookieCount: Int, byteSize: Long) {
        updateSettings(_uiState.value.settings.copy(cookiesMode = CookiesMode.APP_WEBVIEW))
        _uiState.update {
            it.copy(
                activeModal = ActiveModal.NONE,
                snackbarMessage = "Saved $cookieCount cookies ($byteSize bytes) for yt-Adlp",
            )
        }
        DownloadRepository.appendLog("Saved WebView Netscape cookies.txt ($cookieCount entries)", LogSeverity.SUCCESS)
    }

    fun startDownloadClicked() {
        val current = _uiState.value
        val url = current.urlInput.trim()
        if (url.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Please paste a video or playlist URL first.") }
            return
        }
        if (engineState.value.isRunning) {
            _uiState.update { it.copy(snackbarMessage = "A download is already running.") }
            return
        }
        if (StorageHelper.needsLegacyWritePermission(appCtx)) {
            _uiState.update { it.copy(requestLegacyStoragePermission = true) }
            return
        }
        if (!engineState.value.isInitialized) {
            _uiState.update { it.copy(snackbarMessage = "yt-dlp engine is still initializing...") }
            return
        }

        val preset = DownloadPresets.findById(current.selectedPresetId)
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingExistingFile = true) }
            val existing = withContext(Dispatchers.IO) {
                DownloadRepository.checkExistingTarget(
                    context = appCtx,
                    url = url,
                    preset = preset,
                    playlistMode = current.playlistMode,
                    settings = current.settings,
                )
            }
            _uiState.update { it.copy(isCheckingExistingFile = false) }

            if (existing != null) {
                _uiState.update {
                    it.copy(
                        existingFilePrompt = ExistingFilePrompt(
                            fileName = existing.fileName,
                            folderDisplay = existing.folderDisplay,
                            sizeBytes = existing.sizeBytes,
                            url = url,
                            presetId = preset.id,
                            playlistMode = current.playlistMode,
                        ),
                    )
                }
            } else {
                DownloadForegroundService.startDownload(
                    context = appCtx,
                    url = url,
                    presetId = preset.id,
                    playlistMode = current.playlistMode,
                    existingFileAction = ExistingFileAction.DUPLICATE,
                )
            }
        }
    }

    fun confirmExistingFileAction(action: ExistingFileAction) {
        val prompt = _uiState.value.existingFilePrompt ?: return
        _uiState.update { it.copy(existingFilePrompt = null) }
        DownloadForegroundService.startDownload(
            context = appCtx,
            url = prompt.url,
            presetId = prompt.presetId,
            playlistMode = prompt.playlistMode,
            existingFileAction = action,
        )
    }

    fun dismissExistingFilePrompt() {
        _uiState.update { it.copy(existingFilePrompt = null) }
    }

    fun onLegacyPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(requestLegacyStoragePermission = false) }
        if (granted) {
            startDownloadClicked()
        } else {
            _uiState.update {
                it.copy(snackbarMessage = "Storage permission is required on Android 7-9 to save into Downloads/yt-Adlp.")
            }
        }
    }

    fun cancelDownload() {
        DownloadRepository.cancelActiveDownload()
    }

    fun updateYtDlp(channel: YoutubeDL.UpdateChannel = YoutubeDL.UpdateChannel.STABLE) {
        DownloadRepository.updateYtDlp(appCtx, channel)
    }

    fun openModal(modal: ActiveModal, settingsTab: Int = 0) {
        when (modal) {
            ActiveModal.CONFIG_EDITOR -> {
                val conf = StorageHelper.ensureDefaultConfig(appCtx)
                _uiState.update {
                    it.copy(
                        activeModal = modal,
                        configEditorText = runCatching { conf.readText(Charsets.UTF_8) }.getOrDefault(""),
                    )
                }
            }
            ActiveModal.DIAGNOSTICS -> {
                val items = DownloadRepository.runSelfDiagnostics(appCtx, _uiState.value.settings)
                _uiState.update { it.copy(activeModal = modal, diagnostics = items) }
            }
            ActiveModal.SUPPORTED_SITES -> {
                _uiState.update { it.copy(activeModal = modal) }
                if (_uiState.value.supportedSites.isEmpty() && !_uiState.value.isLoadingSites) {
                    viewModelScope.launch {
                        _uiState.update { it.copy(isLoadingSites = true) }
                        val list = withContext(Dispatchers.IO) { DownloadRepository.loadSupportedSites() }
                        _uiState.update { it.copy(supportedSites = list, isLoadingSites = false) }
                    }
                }
            }
            ActiveModal.SETTINGS -> {
                _uiState.update { it.copy(activeModal = modal, settingsInitialTab = settingsTab) }
            }
            else -> _uiState.update { it.copy(activeModal = modal) }
        }
    }

    fun saveConfigText(newText: String) {
        val conf = StorageHelper.ensureDefaultConfig(appCtx)
        conf.writeText(newText, Charsets.UTF_8)
        _uiState.update {
            it.copy(
                activeModal = ActiveModal.NONE,
                snackbarMessage = "Saved yt-dlp.conf",
            )
        }
        DownloadRepository.appendLog("Saved yt-dlp.conf (${newText.length} chars)", LogSeverity.SUCCESS)
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun getUrlRecord(url: String): UrlSessionRecord = DownloadRepository.getUrlRecord(url)
}
