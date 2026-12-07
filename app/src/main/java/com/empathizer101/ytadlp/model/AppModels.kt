package com.empathizer101.ytadlp.model

import android.content.Context
import org.json.JSONObject
import java.io.File

enum class PresetCategory { VIDEO, AUDIO, CUSTOM }

data class DownloadPreset(
    val id: String,
    val label: String,
    val args: List<String>,
    val category: PresetCategory,
    val isPlaylistDefault: Boolean = false,
)

enum class NetworkMode(val label: String) {
    RECOMMENDED_IPV4_CHUNKED("Recommended (Force IPv4 + Chunked CDN)"),
    YOUTUBE_ANTI_STALL_HLS("YouTube Anti-Stall (IPv4 + HLS m3u8 + 4x Frag)"),
    DEFAULT("Standard (yt-dlp Default)"),
}

enum class CookiesMode(val label: String) {
    NONE("None (Public Videos)"),
    APP_WEBVIEW("In-App WebView Cookies (cookies.txt)"),
    IMPORTED_FILE("Imported Cookies File (.txt)"),
}

enum class UrlSessionState {
    EMPTY,
    NEW,
    DOWNLOADING,
    DOWNLOADED,
    FAILED,
}

data class UrlSessionRecord(
    val state: UrlSessionState,
    val successCount: Int = 0,
    val lastMode: String = "",
    val lastError: String = "",
)

enum class LogSeverity {
    INFO,
    CMD,
    SUCCESS,
    WARNING,
    ERROR,
    PROGRESS,
}

data class ConsoleLogLine(
    val id: Long,
    val text: String,
    val severity: LogSeverity,
)

enum class ExistingFileAction {
    OVERWRITE,
    DUPLICATE,
}

data class ExistingFilePrompt(
    val fileName: String,
    val folderDisplay: String,
    val sizeBytes: Long,
    val url: String,
    val presetId: String,
    val playlistMode: Boolean,
)

data class DiagnosticItem(
    val name: String,
    val ok: Boolean,
    val warningOnly: Boolean = false,
    val detail: String,
)

data class AuthErrorPrompt(
    val message: String,
    val url: String,
)

data class AppSettings(
    val customTreeUri: String = "",
    val customFolderDisplay: String = "Downloads/yt-Adlp",
    val embedSubs: Boolean = true,
    val writeSubs: Boolean = false,
    val autoSubs: Boolean = false,
    val subLangs: String = "en.*,en",
    val embedThumb: Boolean = true,
    val writeThumb: Boolean = false,
    val cookiesMode: CookiesMode = CookiesMode.NONE,
    val importedCookiesLabel: String = "",
    val networkMode: NetworkMode = NetworkMode.RECOMMENDED_IPV4_CHUNKED,
    val autoFallbackHls: Boolean = true,
    val useAria2c: Boolean = false,
    val customSyntax: String = "",
    val verboseLog: Boolean = true,
    val useConf: Boolean = true,
    val darkTheme: Boolean = false,
) {
    companion object {
        private const val FILE_NAME = "gui-settings.json"

        fun load(context: Context): AppSettings {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.isFile) return AppSettings()
            return try {
                val json = JSONObject(file.readText(Charsets.UTF_8))
                AppSettings(
                    customTreeUri = json.optString("customTreeUri", ""),
                    customFolderDisplay = json.optString("customFolderDisplay", "Downloads/yt-Adlp")
                        .ifBlank { "Downloads/yt-Adlp" },
                    embedSubs = json.optBoolean("embedSubs", true),
                    writeSubs = json.optBoolean("writeSubs", false),
                    autoSubs = json.optBoolean("autoSubs", false),
                    subLangs = json.optString("subLangs", "en.*,en").ifBlank { "en.*,en" },
                    embedThumb = json.optBoolean("embedThumb", true),
                    writeThumb = json.optBoolean("writeThumb", false),
                    cookiesMode = CookiesMode.entries.firstOrNull {
                        it.name == json.optString("cookiesMode", CookiesMode.NONE.name)
                    } ?: CookiesMode.NONE,
                    importedCookiesLabel = json.optString("importedCookiesLabel", ""),
                    networkMode = NetworkMode.entries.firstOrNull {
                        it.name == json.optString("networkMode", NetworkMode.RECOMMENDED_IPV4_CHUNKED.name)
                    } ?: NetworkMode.RECOMMENDED_IPV4_CHUNKED,
                    autoFallbackHls = json.optBoolean("autoFallbackHls", true),
                    useAria2c = json.optBoolean("useAria2c", false),
                    customSyntax = json.optString("customSyntax", ""),
                    verboseLog = json.optBoolean("verboseLog", true),
                    useConf = json.optBoolean("useConf", true),
                    darkTheme = json.optBoolean("darkTheme", false),
                )
            } catch (_: Exception) {
                AppSettings()
            }
        }

        fun save(context: Context, settings: AppSettings) {
            try {
                val json = JSONObject().apply {
                    put("customTreeUri", settings.customTreeUri)
                    put("customFolderDisplay", settings.customFolderDisplay)
                    put("embedSubs", settings.embedSubs)
                    put("writeSubs", settings.writeSubs)
                    put("autoSubs", settings.autoSubs)
                    put("subLangs", settings.subLangs)
                    put("embedThumb", settings.embedThumb)
                    put("writeThumb", settings.writeThumb)
                    put("cookiesMode", settings.cookiesMode.name)
                    put("importedCookiesLabel", settings.importedCookiesLabel)
                    put("networkMode", settings.networkMode.name)
                    put("autoFallbackHls", settings.autoFallbackHls)
                    put("useAria2c", settings.useAria2c)
                    put("customSyntax", settings.customSyntax)
                    put("verboseLog", settings.verboseLog)
                    put("useConf", settings.useConf)
                    put("darkTheme", settings.darkTheme)
                }
                File(context.filesDir, FILE_NAME).writeText(json.toString(2), Charsets.UTF_8)
            } catch (_: Exception) {
            }
        }
    }
}

object DownloadPresets {
    val all: List<DownloadPreset> = listOf(
        DownloadPreset(
            id = "mp4_compat",
            label = "Video MP4 (Compatible H.264/AAC - Recommended)",
            args = listOf("-t", "mp4"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "best_default",
            label = "Default Video (Best Available Quality)",
            args = emptyList(),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "4k_mp4",
            label = "Video 4K / 2160p (MP4)",
            args = listOf("-S", "res:2160", "--merge-output-format", "mp4", "--remux-video", "mp4"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "4k_mkv",
            label = "Video 4K / 2160p (MKV - Best VP9/AV1)",
            args = listOf("-S", "res:2160", "-t", "mkv"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "2k_mp4",
            label = "Video 2K / 1440p (MP4)",
            args = listOf("-S", "res:1440", "--merge-output-format", "mp4", "--remux-video", "mp4"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "1080p_mp4",
            label = "Video 1080p Full HD (MP4)",
            args = listOf("-t", "mp4", "-S", "res:1080"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "720p_mp4",
            label = "Video 720p HD (MP4)",
            args = listOf("-t", "mp4", "-S", "res:720"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "480p_mp4",
            label = "Video 480p (MP4)",
            args = listOf("-t", "mp4", "-S", "res:480"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "360p_mp4",
            label = "Video 360p (MP4)",
            args = listOf("-t", "mp4", "-S", "res:360"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "mkv_best",
            label = "Video MKV (Best Quality)",
            args = listOf("-t", "mkv"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "mp4_recode",
            label = "Video MP4 (Force FFmpeg Recode)",
            args = listOf("--merge-output-format", "mp4", "--recode-video", "mp4"),
            category = PresetCategory.VIDEO,
        ),
        DownloadPreset(
            id = "audio_mp3",
            label = "Audio Only - MP3 (Best Quality 320k / VBR 0)",
            args = listOf("-x", "--audio-format", "mp3", "--audio-quality", "0"),
            category = PresetCategory.AUDIO,
        ),
        DownloadPreset(
            id = "audio_m4a",
            label = "Audio Only - M4A / AAC (Best Quality)",
            args = listOf("-x", "--audio-format", "m4a", "--audio-quality", "0"),
            category = PresetCategory.AUDIO,
        ),
        DownloadPreset(
            id = "audio_flac",
            label = "Audio Only - FLAC (Lossless Music)",
            args = listOf("-x", "--audio-format", "flac"),
            category = PresetCategory.AUDIO,
        ),
        DownloadPreset(
            id = "audio_wav",
            label = "Audio Only - WAV (Uncompressed)",
            args = listOf("-x", "--audio-format", "wav"),
            category = PresetCategory.AUDIO,
        ),
        DownloadPreset(
            id = "audio_orig",
            label = "Audio Only - Original Best Audio Stream",
            args = listOf("-x"),
            category = PresetCategory.AUDIO,
        ),
        DownloadPreset(
            id = "pl_mp4",
            label = "Playlist - Video MP4 (All Videos in Playlist)",
            args = listOf("-t", "mp4"),
            category = PresetCategory.VIDEO,
            isPlaylistDefault = true,
        ),
        DownloadPreset(
            id = "pl_4k",
            label = "Playlist - Video 4K / 2160p (MP4)",
            args = listOf("-S", "res:2160", "--merge-output-format", "mp4", "--remux-video", "mp4"),
            category = PresetCategory.VIDEO,
            isPlaylistDefault = true,
        ),
        DownloadPreset(
            id = "pl_1080p",
            label = "Playlist - Video 1080p (MP4)",
            args = listOf("-t", "mp4", "-S", "res:1080"),
            category = PresetCategory.VIDEO,
            isPlaylistDefault = true,
        ),
        DownloadPreset(
            id = "pl_mp3",
            label = "Playlist - Audio Only MP3 (Best Quality Music)",
            args = listOf("-x", "--audio-format", "mp3", "--audio-quality", "0"),
            category = PresetCategory.AUDIO,
            isPlaylistDefault = true,
        ),
        DownloadPreset(
            id = "custom_cli",
            label = "Custom / Direct CLI Command",
            args = emptyList(),
            category = PresetCategory.CUSTOM,
        ),
    )

    fun findById(id: String): DownloadPreset = all.firstOrNull { it.id == id } ?: all.first()
}

object AndroidCookiesGuide {
    val text = """
        COOKIES & LOGIN AUTHENTICATION ON ANDROID
        ==========================================

        1. WHY DO SOME VIDEOS REQUIRE COOKIES?
        Most public videos work with Cookies set to "None". However, YouTube
        ("Sign in to confirm you're not a bot", 18+ age-restricted, Members-only),
        Twitter/X (NSFW/protected posts), and Bilibili (1080p60/4K) block anonymous
        requests unless an active signed-in session cookie is supplied.

        2. WHY DESKTOP "--cookies-from-browser" DOESN'T WORK ON ANDROID
        Android isolates every app inside its own Linux UID sandbox. Non-rooted
        apps cannot read Chrome or Firefox's private cookie database.

        3. METHOD A (EASIEST ON PHONE): BUILT-IN WEBVIEW LOGIN
        - Open Settings -> Auth & Network -> tap "WebView Login & Export Cookies".
        - Sign into YouTube, X/Twitter, or Bilibili inside the built-in browser.
        - Tap "Save Cookies for yt-Adlp" — cookies are exported directly to
          private Netscape cookies.txt storage and enabled automatically.

        4. METHOD B: IMPORT A NETSCAPE cookies.txt FILE
        - Export cookies.txt (e.g. from desktop Chrome/Edge Incognito using
          "Get cookies.txt LOCALLY" on youtube.com/robots.txt, then close
          Incognito without signing out).
        - Transfer cookies.txt to your phone, pick "Imported Cookies File (.txt)"
          in Settings -> Auth & Network, and tap "Import cookies.txt...".

        SAFETY RULES:
        - Keep Cookies on "None" for normal public downloads.
        - Never share your cookies.txt file (it holds active login tokens).
    """.trimIndent()
}
