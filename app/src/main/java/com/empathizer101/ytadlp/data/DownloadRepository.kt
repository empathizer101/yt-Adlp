package com.empathizer101.ytadlp.data

import android.content.Context
import android.os.Build
import com.empathizer101.ytadlp.BuildConfig
import com.empathizer101.ytadlp.model.AppSettings
import com.empathizer101.ytadlp.model.AuthErrorPrompt
import com.empathizer101.ytadlp.model.ConsoleLogLine
import com.empathizer101.ytadlp.model.CookiesMode
import com.empathizer101.ytadlp.model.DiagnosticItem
import com.empathizer101.ytadlp.model.DownloadPreset
import com.empathizer101.ytadlp.model.DownloadPresets
import com.empathizer101.ytadlp.model.ExistingFileAction
import com.empathizer101.ytadlp.model.LogSeverity
import com.empathizer101.ytadlp.model.NetworkMode
import com.empathizer101.ytadlp.model.PresetCategory
import com.empathizer101.ytadlp.model.UrlSessionRecord
import com.empathizer101.ytadlp.model.UrlSessionState
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class DownloadProgressSnapshot(
    val isInitialized: Boolean = false,
    val initError: String? = null,
    val ytDlpVersion: String = "Checking...",
    val isRunning: Boolean = false,
    val isUpdatingEngine: Boolean = false,
    val progressPercent: Float = 0f,
    val etaSeconds: Long = -1L,
    val statusText: String = "Ready",
    val activeUrl: String = "",
    val logs: List<ConsoleLogLine> = emptyList(),
    val urlHistory: Map<String, UrlSessionRecord> = emptyMap(),
    val authErrorPrompt: AuthErrorPrompt? = null,
    val lastCompletedMessage: String? = null,
)

object DownloadRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initStarted = AtomicBoolean(false)
    private val cancelRequested = AtomicBoolean(false)
    private val logSeq = AtomicLong(0L)

    @Volatile
    private var activeProcessId: String? = null

    private val _state = MutableStateFlow(DownloadProgressSnapshot())
    val state: StateFlow<DownloadProgressSnapshot> = _state.asStateFlow()

    fun initialize(context: Context) {
        if (!initStarted.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        scope.launch {
            StorageHelper.ensureDefaultConfig(appContext)
            try {
                YoutubeDL.getInstance().init(appContext)
                runCatching { FFmpeg.getInstance().init(appContext) }
                runCatching { Aria2c.getInstance().init(appContext) }
                val version = runCatching { YoutubeDL.getInstance().version(appContext) }
                    .getOrNull()
                    ?.trim()
                    ?.ifBlank { "Bundled" }
                    ?: "Bundled"
                _state.update {
                    it.copy(
                        isInitialized = true,
                        initError = null,
                        ytDlpVersion = version,
                        statusText = "Ready (yt-dlp $version)",
                    )
                }
                appendLog(
                    "yt-Adlp v${BuildConfig.VERSION_NAME} initialized (yt-dlp: $version, FFmpeg + QuickJS + Aria2c ready)",
                    LogSeverity.SUCCESS,
                )
            } catch (e: Throwable) {
                val msg = e.message ?: e.javaClass.simpleName
                _state.update {
                    it.copy(
                        isInitialized = false,
                        initError = msg,
                        ytDlpVersion = "Init Failed",
                        statusText = "Initialization failed",
                    )
                }
                appendLog("ERROR: Engine initialization failed: $msg", LogSeverity.ERROR)
            }
        }
    }

    fun appendLog(rawText: String, forcedSeverity: LogSeverity? = null) {
        val text = rawText.trimEnd()
        if (text.isEmpty()) return
        val severity = forcedSeverity ?: classifyLogLine(text)
        val entry = ConsoleLogLine(
            id = logSeq.incrementAndGet(),
            text = text,
            severity = severity,
        )
        _state.update { current ->
            val updated = if (current.logs.size >= 600) {
                current.logs.drop(current.logs.size - 599) + entry
            } else {
                current.logs + entry
            }
            current.copy(logs = updated)
        }
    }

    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
    }

    fun dismissAuthErrorPrompt() {
        _state.update { it.copy(authErrorPrompt = null) }
    }

    fun clearLastCompletedMessage() {
        _state.update { it.copy(lastCompletedMessage = null) }
    }

    private fun classifyLogLine(line: String): LogSeverity {
        val lower = line.lowercase(Locale.ROOT)
        return when {
            lower.startsWith("error:") ||
                lower.contains("giving up after") ||
                lower.contains("unable to download") -> LogSeverity.ERROR
            lower.startsWith("warning:") ||
                lower.contains("retrying (") ||
                lower.contains("read timed out") ||
                lower.contains("connection reset") -> LogSeverity.WARNING
            lower.startsWith("[download]") && lower.contains("%") -> LogSeverity.PROGRESS
            lower.startsWith("cmd:") -> LogSeverity.CMD
            else -> LogSeverity.INFO
        }
    }

    fun getUrlRecord(url: String): UrlSessionRecord {
        val key = url.trim()
        if (key.isEmpty()) return UrlSessionRecord(UrlSessionState.EMPTY)
        return _state.value.urlHistory[key] ?: UrlSessionRecord(UrlSessionState.NEW)
    }

    fun checkExistingTarget(
        context: Context,
        url: String,
        preset: DownloadPreset,
        playlistMode: Boolean,
        settings: AppSettings,
    ): ExistingTargetInfo? {
        if (!_state.value.isInitialized) return null
        if (playlistMode || preset.isPlaylistDefault || preset.category == PresetCategory.CUSTOM) {
            return null
        }

        val stagingDir = StorageHelper.createJobStagingDir(context, "probe-${UUID.randomUUID()}")
        return try {
            val confFile = File(stagingDir, "job.conf")
            val confLines = mutableListOf<String>()
            confLines.add(CliTokenizer.formatConfLine(listOf("--simulate", "--no-playlist", "--print", "filename")))
            confLines.add(CliTokenizer.formatConfLine(listOf("-o", "%(title)s.%(ext)s")))
            if (preset.args.isNotEmpty()) {
                confLines.add(CliTokenizer.formatConfLine(preset.args))
            }
            val cookiesFile = resolveActiveCookiesFile(context, settings)
            if (cookiesFile != null) {
                confLines.add(CliTokenizer.formatConfLine(listOf("--cookies", cookiesFile.absolutePath)))
            }
            confFile.writeText(confLines.joinToString("\n"), Charsets.UTF_8)

            val request = YoutubeDLRequest(url.trim()).apply {
                addOption("--ignore-config")
                addOption("--config-locations", confFile.absolutePath)
            }
            val response = YoutubeDL.getInstance().execute(request, "probe-${System.currentTimeMillis()}", null)
            val resolvedName = response.out
                .lineSequence()
                .map { it.trim() }
                .lastOrNull { it.isNotBlank() && !it.startsWith("[") && !it.startsWith("WARNING") }
                ?.let { File(it).name }
                ?: return null

            StorageHelper.checkExistingTargetFile(context, settings, resolvedName)
        } catch (_: Exception) {
            null
        } finally {
            StorageHelper.cleanupDir(stagingDir)
        }
    }

    suspend fun runDownloadJob(
        context: Context,
        url: String,
        presetId: String,
        playlistMode: Boolean,
        settings: AppSettings,
        existingFileAction: ExistingFileAction,
    ) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return

        if (!_state.value.isInitialized) {
            appendLog("ERROR: Engine is still initializing or failed to initialize.", LogSeverity.ERROR)
            return
        }

        val preset = DownloadPresets.findById(presetId)
        val usePlaylist = playlistMode || preset.isPlaylistDefault
        val jobId = UUID.randomUUID().toString().take(8)
        val stagingDir = StorageHelper.createJobStagingDir(context, jobId)

        cancelRequested.set(false)
        _state.update { state ->
            val prev = state.urlHistory[cleanUrl]
            val updatedMap = state.urlHistory.toMutableMap().apply {
                put(
                    cleanUrl,
                    UrlSessionRecord(
                        state = UrlSessionState.DOWNLOADING,
                        successCount = prev?.successCount ?: 0,
                        lastMode = preset.label,
                    ),
                )
            }
            state.copy(
                isRunning = true,
                progressPercent = 0f,
                etaSeconds = -1L,
                statusText = "Starting download...",
                activeUrl = cleanUrl,
                urlHistory = updatedMap,
                authErrorPrompt = null,
                lastCompletedMessage = null,
            )
        }

        val isYouTube = cleanUrl.contains("youtube.com", ignoreCase = true) ||
            cleanUrl.contains("youtu.be", ignoreCase = true)

        try {
            var result = executeWithNetworkProfile(
                context = context,
                stagingDir = stagingDir,
                url = cleanUrl,
                preset = preset,
                usePlaylist = usePlaylist,
                settings = settings,
                forceHlsFallback = false,
                isYouTube = isYouTube,
                processId = "dl-$jobId-1",
            )

            if (!result.succeeded && result.triggeredAutoHls && !cancelRequested.get()) {
                appendLog(
                    "Detected repeated YouTube CDN timeout stalls — auto-switching to YouTube Anti-Stall HLS (m3u8)...",
                    LogSeverity.WARNING,
                )
                _state.update { it.copy(statusText = "Retrying via Anti-Stall HLS...", progressPercent = 0f) }
                result = executeWithNetworkProfile(
                    context = context,
                    stagingDir = stagingDir,
                    url = cleanUrl,
                    preset = preset,
                    usePlaylist = usePlaylist,
                    settings = settings,
                    forceHlsFallback = true,
                    isYouTube = isYouTube,
                    processId = "dl-$jobId-2",
                )
            }

            if (cancelRequested.get()) {
                markFailed(cleanUrl, preset.label, "Cancelled by user")
                _state.update {
                    it.copy(
                        isRunning = false,
                        progressPercent = 0f,
                        etaSeconds = -1L,
                        statusText = "Cancelled",
                        activeUrl = "",
                    )
                }
                appendLog("Download cancelled by user.", LogSeverity.WARNING)
                return
            }

            if (result.succeeded) {
                _state.update { it.copy(statusText = "Saving media to Downloads...", progressPercent = 100f) }
                val exported = StorageHelper.exportStagedFiles(
                    context = context,
                    settings = settings,
                    stagingDir = stagingDir,
                    existingAction = existingFileAction,
                )
                val destSummary = if (exported.exportedCount > 0) {
                    "Saved ${exported.exportedCount} file(s) to ${settings.customFolderDisplay}"
                } else {
                    "Finished (${settings.customFolderDisplay})"
                }
                appendLog("SUCCESS: $destSummary", LogSeverity.SUCCESS)
                exported.exportedPaths.forEach { path ->
                    appendLog("  -> $path", LogSeverity.SUCCESS)
                }
                _state.update { state ->
                    val prevCount = state.urlHistory[cleanUrl]?.successCount ?: 0
                    val updatedMap = state.urlHistory.toMutableMap().apply {
                        put(
                            cleanUrl,
                            UrlSessionRecord(
                                state = UrlSessionState.DOWNLOADED,
                                successCount = prevCount + 1,
                                lastMode = preset.label,
                            ),
                        )
                    }
                    state.copy(
                        isRunning = false,
                        progressPercent = 100f,
                        etaSeconds = 0L,
                        statusText = destSummary,
                        activeUrl = "",
                        urlHistory = updatedMap,
                        lastCompletedMessage = destSummary,
                    )
                }
            } else {
                val errMsg = result.errorSummary.ifBlank { "Download failed (check console log)." }
                markFailed(cleanUrl, preset.label, errMsg)
                val isAuthError = detectAuthError(errMsg)
                _state.update {
                    it.copy(
                        isRunning = false,
                        progressPercent = 0f,
                        etaSeconds = -1L,
                        statusText = "Failed",
                        activeUrl = "",
                        authErrorPrompt = if (isAuthError) AuthErrorPrompt(errMsg, cleanUrl) else null,
                    )
                }
            }
        } catch (ce: CancellationException) {
            markFailed(cleanUrl, preset.label, "Cancelled")
            _state.update {
                it.copy(isRunning = false, progressPercent = 0f, etaSeconds = -1L, statusText = "Cancelled", activeUrl = "")
            }
            throw ce
        } catch (t: Throwable) {
            val msg = t.message ?: t.javaClass.simpleName
            appendLog("ERROR: $msg", LogSeverity.ERROR)
            markFailed(cleanUrl, preset.label, msg)
            _state.update {
                it.copy(
                    isRunning = false,
                    progressPercent = 0f,
                    etaSeconds = -1L,
                    statusText = "Failed",
                    activeUrl = "",
                    authErrorPrompt = if (detectAuthError(msg)) AuthErrorPrompt(msg, cleanUrl) else null,
                )
            }
        } finally {
            activeProcessId = null
            StorageHelper.cleanupDir(stagingDir)
        }
    }

    private data class AttemptResult(
        val succeeded: Boolean,
        val triggeredAutoHls: Boolean,
        val errorSummary: String,
    )

    private fun executeWithNetworkProfile(
        context: Context,
        stagingDir: File,
        url: String,
        preset: DownloadPreset,
        usePlaylist: Boolean,
        settings: AppSettings,
        forceHlsFallback: Boolean,
        isYouTube: Boolean,
        processId: String,
    ): AttemptResult {
        val jobConf = File(stagingDir, "job.conf")
        val confLines = buildJobConfigLines(
            context = context,
            stagingDir = stagingDir,
            preset = preset,
            usePlaylist = usePlaylist,
            settings = settings,
            forceHlsFallback = forceHlsFallback,
            isYouTube = isYouTube,
        )
        jobConf.writeText(confLines.joinToString("\n"), Charsets.UTF_8)

        val request = YoutubeDLRequest(url).apply {
            addOption("--ignore-config")
            if (settings.useConf) {
                val userConf = StorageHelper.ensureDefaultConfig(context)
                if (userConf.isFile) {
                    addOption("--config-locations", userConf.absolutePath)
                }
            }
            addOption("--config-locations", jobConf.absolutePath)
        }

        appendLog("CMD: yt-dlp ${preset.label} -> $url", LogSeverity.CMD)
        if (settings.verboseLog) {
            appendLog("Staging: ${stagingDir.absolutePath}", LogSeverity.INFO)
        }

        val timeoutStallCount = AtomicInteger(0)
        val stallAborted = AtomicBoolean(false)
        val capturedErrors = mutableListOf<String>()

        activeProcessId = processId
        return try {
            val response = YoutubeDL.getInstance().execute(request, processId) { progress, etaInSeconds, line ->
                if (line.isNotBlank()) {
                    appendLog(line)
                    val lower = line.lowercase(Locale.ROOT)
                    if (lower.startsWith("error:") || lower.contains("giving up after")) {
                        synchronized(capturedErrors) {
                            if (capturedErrors.size < 8) capturedErrors.add(line.trim())
                        }
                    }
                    if (!forceHlsFallback &&
                        settings.autoFallbackHls &&
                        isYouTube &&
                        settings.networkMode == NetworkMode.RECOMMENDED_IPV4_CHUNKED &&
                        (lower.contains("read timed out") || lower.contains("connection reset by peer"))
                    ) {
                        if (timeoutStallCount.incrementAndGet() >= 2 && stallAborted.compareAndSet(false, true)) {
                            runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
                        }
                    }
                }
                if (progress >= 0f) {
                    _state.update {
                        it.copy(
                            progressPercent = progress.coerceIn(0f, 100f),
                            etaSeconds = etaInSeconds,
                            statusText = if (etaInSeconds >= 0) {
                                String.format(Locale.US, "Downloading %.1f%% (ETA %ds)", progress, etaInSeconds)
                            } else {
                                String.format(Locale.US, "Downloading %.1f%%", progress)
                            },
                        )
                    }
                }
            }
            val combinedErrors = synchronized(capturedErrors) { capturedErrors.joinToString("\n") }
            if (response.exitCode == 0 && !stallAborted.get()) {
                AttemptResult(succeeded = true, triggeredAutoHls = false, errorSummary = "")
            } else {
                AttemptResult(
                    succeeded = false,
                    triggeredAutoHls = stallAborted.get(),
                    errorSummary = combinedErrors.ifBlank { response.err.takeLast(800) },
                )
            }
        } catch (e: Throwable) {
            val combinedErrors = synchronized(capturedErrors) { capturedErrors.joinToString("\n") }
            val msg = e.message.orEmpty()
            AttemptResult(
                succeeded = false,
                triggeredAutoHls = stallAborted.get(),
                errorSummary = combinedErrors.ifBlank { msg },
            )
        } finally {
            activeProcessId = null
        }
    }

    private fun buildJobConfigLines(
        context: Context,
        stagingDir: File,
        preset: DownloadPreset,
        usePlaylist: Boolean,
        settings: AppSettings,
        forceHlsFallback: Boolean,
        isYouTube: Boolean,
    ): List<String> {
        val lines = mutableListOf<String>()
        lines.add(CliTokenizer.formatConfLine(listOf("--no-mtime")))
        lines.add(CliTokenizer.formatConfLine(listOf("-P", stagingDir.absolutePath)))

        val template = if (usePlaylist) {
            "%(playlist_title|Playlist)s/%(playlist_index)02d - %(title)s.%(ext)s"
        } else {
            "%(title)s.%(ext)s"
        }
        lines.add(CliTokenizer.formatConfLine(listOf("-o", template)))

        if (usePlaylist) {
            lines.add("--yes-playlist")
        } else {
            lines.add("--no-playlist")
        }

        if (preset.args.isNotEmpty()) {
            lines.add(CliTokenizer.formatConfLine(preset.args))
        }

        if (settings.verboseLog) {
            lines.add("-v")
        }

        // Network & CDN Mitigation
        val effectiveNetworkMode = if (forceHlsFallback) NetworkMode.YOUTUBE_ANTI_STALL_HLS else settings.networkMode
        when (effectiveNetworkMode) {
            NetworkMode.RECOMMENDED_IPV4_CHUNKED -> {
                lines.addAll(
                    listOf(
                        "-4",
                        "--socket-timeout 20",
                        "--retries 15",
                        "--fragment-retries 15",
                        "--retry-sleep http:exp=1:20",
                        "--retry-sleep fragment:exp=1:20",
                        "-N 4",
                    ),
                )
                if (isYouTube) {
                    lines.add("--http-chunk-size 2M")
                }
            }
            NetworkMode.YOUTUBE_ANTI_STALL_HLS -> {
                lines.addAll(
                    listOf(
                        "-4",
                        "--socket-timeout 20",
                        "--retries 15",
                        "--fragment-retries 15",
                        "--retry-sleep http:exp=1:20",
                        "--retry-sleep fragment:exp=1:20",
                        "-N 4",
                    ),
                )
                if (isYouTube) {
                    lines.add(CliTokenizer.formatConfLine(listOf("--extractor-args", "youtube:player_client=default,-tv")))
                    lines.add(CliTokenizer.formatConfLine(listOf("-S", "proto:m3u8")))
                }
            }
            NetworkMode.DEFAULT -> Unit
        }

        if (settings.useAria2c) {
            lines.add(CliTokenizer.formatConfLine(listOf("--downloader", "libaria2c.so")))
            lines.add(CliTokenizer.formatConfLine(listOf("--downloader-args", "aria2c:-x 8 -s 8 -k 1M")))
        }

        // Subtitles & Thumbnails (skip conflicting defaults in raw custom mode)
        if (preset.category != PresetCategory.CUSTOM) {
            if (settings.embedSubs && preset.category == PresetCategory.VIDEO) {
                lines.add("--embed-subs")
            }
            if (settings.writeSubs) {
                lines.add("--write-subs")
                lines.add(CliTokenizer.formatConfLine(listOf("--sub-format", "srt/best")))
            }
            if (settings.autoSubs) {
                lines.add("--write-auto-subs")
            }
            if ((settings.embedSubs && preset.category == PresetCategory.VIDEO) || settings.writeSubs || settings.autoSubs) {
                val langs = settings.subLangs.trim().ifBlank { "en.*,en" }
                lines.add(CliTokenizer.formatConfLine(listOf("--sub-langs", langs)))
            }

            if (settings.embedThumb && preset.id != "audio_wav") {
                lines.add("--embed-thumbnail")
            }
            if (settings.writeThumb) {
                lines.add("--write-thumbnail")
                lines.add(CliTokenizer.formatConfLine(listOf("--convert-thumbnails", "png")))
            }
        }

        // Cookies authentication
        val cookiesFile = resolveActiveCookiesFile(context, settings)
        if (cookiesFile != null) {
            lines.add(CliTokenizer.formatConfLine(listOf("--cookies", cookiesFile.absolutePath)))
        }

        // Extra / Direct Custom CLI flags
        val customTokens = CliTokenizer.tokenize(settings.customSyntax)
        if (customTokens.isNotEmpty()) {
            lines.add(CliTokenizer.formatConfLine(customTokens))
        }

        return lines
    }

    private fun resolveActiveCookiesFile(context: Context, settings: AppSettings): File? {
        return when (settings.cookiesMode) {
            CookiesMode.NONE -> null
            CookiesMode.APP_WEBVIEW -> StorageHelper.getAppWebViewCookiesFile(context).takeIf { it.isFile && it.length() > 0 }
            CookiesMode.IMPORTED_FILE -> StorageHelper.getImportedCookiesFile(context).takeIf { it.isFile && it.length() > 0 }
        }
    }

    private fun detectAuthError(errorText: String): Boolean {
        val lower = errorText.lowercase(Locale.ROOT)
        return lower.contains("sign in to confirm you're not a bot") ||
            lower.contains("confirm you’re not a bot") ||
            lower.contains("use --cookies") ||
            lower.contains("cookies-from-browser") ||
            lower.contains("login required") ||
            lower.contains("age-restricted") ||
            lower.contains("members-only") ||
            lower.contains("http error 403") ||
            lower.contains("nsfw")
    }

    private fun markFailed(url: String, presetLabel: String, error: String) {
        _state.update { state ->
            val prevCount = state.urlHistory[url]?.successCount ?: 0
            val updatedMap = state.urlHistory.toMutableMap().apply {
                put(
                    url,
                    UrlSessionRecord(
                        state = UrlSessionState.FAILED,
                        successCount = prevCount,
                        lastMode = presetLabel,
                        lastError = error,
                    ),
                )
            }
            state.copy(urlHistory = updatedMap)
        }
    }

    fun cancelActiveDownload() {
        cancelRequested.set(true)
        val pid = activeProcessId
        if (pid != null) {
            runCatching { YoutubeDL.getInstance().destroyProcessById(pid) }
        }
        appendLog("Cancelling active download...", LogSeverity.WARNING)
    }

    fun updateYtDlp(context: Context, channel: YoutubeDL.UpdateChannel = YoutubeDL.UpdateChannel.STABLE) {
        if (_state.value.isUpdatingEngine || _state.value.isRunning) return
        val appContext = context.applicationContext
        val channelLabel = when (channel) {
            YoutubeDL.UpdateChannel.STABLE -> "STABLE"
            YoutubeDL.UpdateChannel.NIGHTLY -> "NIGHTLY"
            YoutubeDL.UpdateChannel.MASTER -> "MASTER"
            else -> "CUSTOM"
        }
        scope.launch {
            _state.update { it.copy(isUpdatingEngine = true, statusText = "Updating yt-dlp ($channelLabel)...") }
            appendLog("Checking yt-dlp updates ($channelLabel channel)...", LogSeverity.CMD)
            try {
                val status = YoutubeDL.getInstance().updateYoutubeDL(appContext, channel)
                val newVersion = runCatching { YoutubeDL.getInstance().version(appContext) }
                    .getOrNull()
                    ?.trim()
                    ?.ifBlank { _state.value.ytDlpVersion }
                    ?: _state.value.ytDlpVersion
                val msg = when (status) {
                    YoutubeDL.UpdateStatus.DONE -> "yt-dlp updated to $newVersion!"
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp is already up to date ($newVersion)."
                    else -> "Update finished: ${status?.toString() ?: "OK"} ($newVersion)"
                }
                appendLog(msg, LogSeverity.SUCCESS)
                _state.update {
                    it.copy(
                        isUpdatingEngine = false,
                        ytDlpVersion = newVersion,
                        statusText = msg,
                    )
                }
            } catch (t: Throwable) {
                val msg = t.message ?: t.javaClass.simpleName
                appendLog("ERROR: yt-dlp update failed: $msg", LogSeverity.ERROR)
                _state.update {
                    it.copy(
                        isUpdatingEngine = false,
                        statusText = "yt-dlp update failed",
                    )
                }
            }
        }
    }

    suspend fun loadSupportedSites(): List<String> {
        if (!_state.value.isInitialized) return emptyList()
        return try {
            val req = YoutubeDLRequest("").apply {
                addOption("--ignore-config")
                addOption("--list-extractors")
            }
            val resp = YoutubeDL.getInstance().execute(req, "extractors-${System.currentTimeMillis()}", null)
            resp.out.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun runSelfDiagnostics(context: Context, settings: AppSettings): List<DiagnosticItem> {
        val items = mutableListOf<DiagnosticItem>()
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        val ytVer = _state.value.ytDlpVersion

        items += DiagnosticItem(
            name = "yt-dlp Engine (youtubedl-android 0.18.1)",
            ok = _state.value.isInitialized,
            detail = if (_state.value.isInitialized) "Initialized — version $ytVer" else (_state.value.initError ?: "Not ready"),
        )

        val ffmpegLib = File(nativeDir, "libffmpeg.so")
        items += DiagnosticItem(
            name = "FFmpeg / FFprobe (libffmpeg.so)",
            ok = ffmpegLib.exists(),
            detail = if (ffmpegLib.exists()) "Bundled (${StorageHelper.formatByteSize(ffmpegLib.length())})" else "Managed by youtubedl-android",
            warningOnly = !ffmpegLib.exists(),
        )

        val qjsLib = File(nativeDir, "libqjs.so")
        items += DiagnosticItem(
            name = "QuickJS Runtime for YouTube EJS (libqjs.so)",
            ok = qjsLib.exists(),
            detail = if (qjsLib.exists()) "Bundled (${StorageHelper.formatByteSize(qjsLib.length())})" else "Not found in nativeLibraryDir",
            warningOnly = !qjsLib.exists(),
        )

        val ariaLib = File(nativeDir, "libaria2c.so")
        items += DiagnosticItem(
            name = "Aria2c Multi-Connection Downloader (libaria2c.so)",
            ok = ariaLib.exists(),
            detail = if (ariaLib.exists()) "Bundled (${StorageHelper.formatByteSize(ariaLib.length())})" else "Not found",
            warningOnly = !ariaLib.exists(),
        )

        val confFile = StorageHelper.ensureDefaultConfig(context)
        items += DiagnosticItem(
            name = "Configuration File (yt-dlp.conf)",
            ok = confFile.isFile,
            detail = "${confFile.absolutePath} (${if (settings.useConf) "Enabled" else "Disabled"})",
        )

        val needsLegacyPerm = StorageHelper.needsLegacyWritePermission(context)
        items += DiagnosticItem(
            name = "Storage Access (${settings.customFolderDisplay})",
            ok = !needsLegacyPerm,
            detail = when {
                needsLegacyPerm -> "Android 7-9 requires WRITE_EXTERNAL_STORAGE permission"
                settings.customTreeUri.isNotBlank() -> "Custom SAF Folder active"
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> "Scoped MediaStore Downloads/yt-Adlp (no permission needed)"
                else -> "Public Downloads/yt-Adlp writable"
            },
        )

        val activeCookies = resolveActiveCookiesFile(context, settings)
        items += DiagnosticItem(
            name = "Cookies Authentication",
            ok = settings.cookiesMode == CookiesMode.NONE || activeCookies != null,
            warningOnly = settings.cookiesMode != CookiesMode.NONE && activeCookies == null,
            detail = when (settings.cookiesMode) {
                CookiesMode.NONE -> "None (Public videos)"
                CookiesMode.APP_WEBVIEW -> if (activeCookies != null) "WebView cookies ready (${activeCookies.length()} bytes)" else "WebView cookies empty — sign in first"
                CookiesMode.IMPORTED_FILE -> if (activeCookies != null) "Imported ${settings.importedCookiesLabel}" else "No cookies.txt imported"
            },
        )

        items += DiagnosticItem(
            name = "Device Environment",
            ok = true,
            detail = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ABIs: ${Build.SUPPORTED_ABIS.joinToString()}",
        )

        return items
    }
}
