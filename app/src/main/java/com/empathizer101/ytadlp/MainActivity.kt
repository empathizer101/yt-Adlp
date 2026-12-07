package com.empathizer101.ytadlp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.empathizer101.ytadlp.data.DownloadRepository
import com.empathizer101.ytadlp.data.StorageHelper
import com.empathizer101.ytadlp.ui.AboutDialog
import com.empathizer101.ytadlp.ui.AuthErrorDialog
import com.empathizer101.ytadlp.ui.ConfigEditorDialog
import com.empathizer101.ytadlp.ui.DiagnosticsDialog
import com.empathizer101.ytadlp.ui.ExistingFileDialog
import com.empathizer101.ytadlp.ui.HomeScreen
import com.empathizer101.ytadlp.ui.SettingsDialog
import com.empathizer101.ytadlp.ui.SupportedSitesDialog
import com.empathizer101.ytadlp.ui.TextViewerDialog
import com.empathizer101.ytadlp.ui.WebViewCookieDialog
import com.empathizer101.ytadlp.ui.theme.YtAdlpTheme
import com.empathizer101.ytadlp.model.AndroidCookiesGuide

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    private val legacyStoragePermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onLegacyPermissionResult(granted)
    }

    private val safFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        viewModel.onSafFolderPicked(uri)
    }

    private val cookiesFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        viewModel.onCookiesFilePicked(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val engineState by viewModel.engineState.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(uiState.snackbarMessage) {
                val msg = uiState.snackbarMessage
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.consumeSnackbar()
                }
            }

            LaunchedEffect(uiState.requestLegacyStoragePermission) {
                if (uiState.requestLegacyStoragePermission) {
                    legacyStoragePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }

            YtAdlpTheme(darkTheme = uiState.settings.darkTheme) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                ) { innerPadding ->
                    HomeScreen(
                        contentPadding = innerPadding,
                        uiState = uiState,
                        engineState = engineState,
                        onUrlChange = viewModel::onUrlChanged,
                        onPresetSelect = viewModel::onPresetSelected,
                        onPlaylistToggle = viewModel::onPlaylistToggle,
                        onStartDownload = viewModel::startDownloadClicked,
                        onCancelDownload = viewModel::cancelDownload,
                        onUpdateYtDlp = { viewModel.updateYtDlp() },
                        onOpenDownloads = {
                            val openIntent = StorageHelper.openDownloadsFolderIntent(this, uiState.settings)
                            if (openIntent != null) {
                                runCatching { startActivity(openIntent) }
                            }
                        },
                        onOpenModal = viewModel::openModal,
                        onClearLogs = DownloadRepository::clearLogs,
                    )
                }

                // Modals & Prompts
                uiState.existingFilePrompt?.let { prompt ->
                    ExistingFileDialog(
                        prompt = prompt,
                        onAction = viewModel::confirmExistingFileAction,
                        onDismiss = viewModel::dismissExistingFilePrompt,
                    )
                }

                engineState.authErrorPrompt?.let { authPrompt ->
                    AuthErrorDialog(
                        prompt = authPrompt,
                        onOpenCookiesGuide = {
                            DownloadRepository.dismissAuthErrorPrompt()
                            viewModel.openModal(ActiveModal.COOKIES_GUIDE)
                        },
                        onOpenAuthSettings = {
                            DownloadRepository.dismissAuthErrorPrompt()
                            viewModel.openModal(ActiveModal.SETTINGS, settingsTab = 1)
                        },
                        onOpenWebViewLogin = {
                            DownloadRepository.dismissAuthErrorPrompt()
                            viewModel.openModal(ActiveModal.WEBVIEW_COOKIES)
                        },
                        onDismiss = DownloadRepository::dismissAuthErrorPrompt,
                    )
                }

                when (uiState.activeModal) {
                    ActiveModal.NONE -> Unit
                    ActiveModal.SETTINGS -> SettingsDialog(
                        settings = uiState.settings,
                        initialTab = uiState.settingsInitialTab,
                        onUpdateSettings = viewModel::updateSettings,
                        onPickSafFolder = { safFolderLauncher.launch(null) },
                        onResetFolder = viewModel::resetOutputFolderToDefault,
                        onPickCookiesFile = { cookiesFileLauncher.launch(arrayOf("text/*", "*/*")) },
                        onOpenWebViewLogin = { viewModel.openModal(ActiveModal.WEBVIEW_COOKIES) },
                        onOpenCookiesGuide = { viewModel.openModal(ActiveModal.COOKIES_GUIDE) },
                        onOpenConfigEditor = { viewModel.openModal(ActiveModal.CONFIG_EDITOR) },
                        onOpenDiagnostics = { viewModel.openModal(ActiveModal.DIAGNOSTICS) },
                        onOpenSupportedSites = { viewModel.openModal(ActiveModal.SUPPORTED_SITES) },
                        onUpdateYtDlp = viewModel::updateYtDlp,
                        onDismiss = { viewModel.openModal(ActiveModal.NONE) },
                    )
                    ActiveModal.WEBVIEW_COOKIES -> WebViewCookieDialog(
                        onCookiesSaved = viewModel::onWebViewCookiesSaved,
                        onDismiss = { viewModel.openModal(ActiveModal.SETTINGS, settingsTab = 1) },
                    )
                    ActiveModal.CONFIG_EDITOR -> ConfigEditorDialog(
                        initialText = uiState.configEditorText,
                        onSave = viewModel::saveConfigText,
                        onDismiss = { viewModel.openModal(ActiveModal.NONE) },
                    )
                    ActiveModal.DIAGNOSTICS -> DiagnosticsDialog(
                        items = uiState.diagnostics,
                        onRerun = { viewModel.openModal(ActiveModal.DIAGNOSTICS) },
                        onDismiss = { viewModel.openModal(ActiveModal.NONE) },
                    )
                    ActiveModal.SUPPORTED_SITES -> SupportedSitesDialog(
                        sites = uiState.supportedSites,
                        isLoading = uiState.isLoadingSites,
                        onDismiss = { viewModel.openModal(ActiveModal.NONE) },
                    )
                    ActiveModal.TUTORIAL -> TextViewerDialog(
                        title = "Quick Start & Tutorial",
                        body = uiState.tutorialText,
                        onDismiss = { viewModel.openModal(ActiveModal.NONE) },
                    )
                    ActiveModal.COOKIES_GUIDE -> TextViewerDialog(
                        title = "Cookies & Login Setup Guide",
                        body = AndroidCookiesGuide.text,
                        onDismiss = { viewModel.openModal(ActiveModal.NONE) },
                    )
                    ActiveModal.CHANGELOG -> TextViewerDialog(
                        title = "Changelog (yt-Adlp)",
                        body = uiState.changelogText,
                        onDismiss = { viewModel.openModal(ActiveModal.NONE) },
                    )
                    ActiveModal.ABOUT -> AboutDialog(
                        ytDlpVersion = engineState.ytDlpVersion,
                        onDismiss = { viewModel.openModal(ActiveModal.NONE) },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            viewModel.onSharedUrlReceived(shared)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
