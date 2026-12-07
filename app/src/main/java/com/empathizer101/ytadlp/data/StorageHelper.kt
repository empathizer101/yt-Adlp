package com.empathizer101.ytadlp.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.empathizer101.ytadlp.model.AppSettings
import com.empathizer101.ytadlp.model.ExistingFileAction
import java.io.File
import java.util.Locale

data class ExistingTargetInfo(
    val fileName: String,
    val folderDisplay: String,
    val sizeBytes: Long,
)

data class ExportedMediaResult(
    val exportedCount: Int,
    val exportedPaths: List<String>,
)

object StorageHelper {
    const val DEFAULT_SUBFOLDER = "yt-Adlp"

    fun needsLegacyWritePermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return false
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
        ) != PackageManager.PERMISSION_GRANTED
    }

    fun createJobStagingDir(context: Context, jobId: String): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val dir = File(base, "staging/$jobId")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun cleanupDir(dir: File?) {
        try {
            dir?.deleteRecursively()
        } catch (_: Exception) {
        }
    }

    fun getAppWebViewCookiesFile(context: Context): File = File(context.filesDir, "webview_cookies.txt")

    fun getImportedCookiesFile(context: Context): File = File(context.filesDir, "imported_cookies.txt")

    fun getConfigFile(context: Context): File = File(context.filesDir, "yt-dlp.conf")

    fun ensureDefaultConfig(context: Context): File {
        val file = getConfigFile(context)
        if (!file.exists()) {
            try {
                context.assets.open("default-yt-dlp.conf").use { input ->
                    file.writeBytes(input.readBytes())
                }
            } catch (_: Exception) {
                file.writeText("--continue\n--no-overwrites\n", Charsets.UTF_8)
            }
        }
        return file
    }

    fun openDownloadsFolderIntent(context: Context, settings: AppSettings): Intent? {
        if (settings.customTreeUri.isNotBlank()) {
            val uri = Uri.parse(settings.customTreeUri)
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "vnd.android.document/directory")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), DEFAULT_SUBFOLDER)
            if (!dir.exists()) dir.mkdirs()
            Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun checkExistingTargetFile(
        context: Context,
        settings: AppSettings,
        fileName: String,
    ): ExistingTargetInfo? {
        if (fileName.isBlank()) return null

        // 1. Custom SAF directory
        if (settings.customTreeUri.isNotBlank()) {
            val rootDoc = DocumentFile.fromTreeUri(context, Uri.parse(settings.customTreeUri))
            val existing = rootDoc?.findFile(fileName)
            if (existing != null && existing.exists()) {
                return ExistingTargetInfo(
                    fileName = fileName,
                    folderDisplay = settings.customFolderDisplay,
                    sizeBytes = existing.length(),
                )
            }
            return null
        }

        // 2. Android 10+ MediaStore.Downloads
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.RELATIVE_PATH,
            )
            val targetRel = "${Environment.DIRECTORY_DOWNLOADS}/$DEFAULT_SUBFOLDER/"
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            val args = arrayOf(fileName, targetRel)
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    return ExistingTargetInfo(
                        fileName = fileName,
                        folderDisplay = "Downloads/$DEFAULT_SUBFOLDER",
                        sizeBytes = size,
                    )
                }
            }
            return null
        }

        // 3. Android 7-9 Legacy public Downloads
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), DEFAULT_SUBFOLDER)
        val target = File(dir, fileName)
        if (target.isFile) {
            return ExistingTargetInfo(
                fileName = fileName,
                folderDisplay = dir.absolutePath,
                sizeBytes = target.length(),
            )
        }
        return null
    }

    fun exportStagedFiles(
        context: Context,
        settings: AppSettings,
        stagingDir: File,
        existingAction: ExistingFileAction,
    ): ExportedMediaResult {
        if (!stagingDir.exists()) return ExportedMediaResult(0, emptyList())
        val exported = mutableListOf<String>()
        val scanPaths = mutableListOf<String>()

        val files = stagingDir.walkTopDown()
            .filter { it.isFile }
            .filter { file ->
                val name = file.name.lowercase(Locale.ROOT)
                name != "job.conf" && !name.endsWith(".part") && !name.endsWith(".ytdl")
            }
            .toList()

        for (file in files) {
            val relativeParent = file.parentFile?.relativeToOrSelf(stagingDir)?.path
                ?.replace('\\', '/')
                ?.trim('/')
                ?.takeIf { it.isNotBlank() && it != "." }
                ?: ""

            val mime = guessMimeType(file.name)

            if (settings.customTreeUri.isNotBlank()) {
                val exportedUri = exportToSafTree(
                    context = context,
                    treeUri = Uri.parse(settings.customTreeUri),
                    subfolder = relativeParent,
                    sourceFile = file,
                    mime = mime,
                    action = existingAction,
                )
                if (exportedUri != null) exported.add(exportedUri)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relDir = if (relativeParent.isNotEmpty()) {
                    "${Environment.DIRECTORY_DOWNLOADS}/$DEFAULT_SUBFOLDER/$relativeParent/"
                } else {
                    "${Environment.DIRECTORY_DOWNLOADS}/$DEFAULT_SUBFOLDER/"
                }
                val savedName = exportToMediaStoreQ(
                    context = context,
                    relDir = relDir,
                    sourceFile = file,
                    mime = mime,
                    action = existingAction,
                )
                if (savedName != null) exported.add("$relDir$savedName")
            } else {
                val baseDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    DEFAULT_SUBFOLDER,
                )
                val destDir = if (relativeParent.isNotEmpty()) File(baseDir, relativeParent) else baseDir
                if (!destDir.exists()) destDir.mkdirs()

                val targetFile = resolveUniqueLegacyFile(destDir, file.name, existingAction)
                file.inputStream().use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                scanPaths.add(targetFile.absolutePath)
                exported.add(targetFile.absolutePath)
            }
        }

        if (scanPaths.isNotEmpty()) {
            MediaScannerConnection.scanFile(context, scanPaths.toTypedArray(), null, null)
        }

        return ExportedMediaResult(exported.size, exported)
    }

    private fun exportToSafTree(
        context: Context,
        treeUri: Uri,
        subfolder: String,
        sourceFile: File,
        mime: String,
        action: ExistingFileAction,
    ): String? {
        var dirDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        if (subfolder.isNotEmpty()) {
            for (segment in subfolder.split('/').filter { it.isNotBlank() }) {
                val next = dirDoc.findFile(segment)?.takeIf { it.isDirectory }
                    ?: dirDoc.createDirectory(segment)
                    ?: return null
                dirDoc = next
            }
        }

        var targetName = sourceFile.name
        val existing = dirDoc.findFile(targetName)
        if (existing != null && existing.exists()) {
            if (action == ExistingFileAction.OVERWRITE) {
                existing.delete()
            } else {
                targetName = nextDuplicateName(targetName) { candidate ->
                    dirDoc.findFile(candidate)?.exists() == true
                }
            }
        }

        val outDoc = dirDoc.createFile(mime, targetName) ?: return null
        context.contentResolver.openOutputStream(outDoc.uri)?.use { out ->
            sourceFile.inputStream().use { input -> input.copyTo(out) }
        } ?: return null
        return "${settingsSubLabel(subfolder)}$targetName"
    }

    private fun settingsSubLabel(subfolder: String): String =
        if (subfolder.isBlank()) "" else "$subfolder/"

    private fun exportToMediaStoreQ(
        context: Context,
        relDir: String,
        sourceFile: File,
        mime: String,
        action: ExistingFileAction,
    ): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver

        var targetName = sourceFile.name
        val existingUri = findMediaStoreUri(context, relDir, targetName)
        if (existingUri != null) {
            if (action == ExistingFileAction.OVERWRITE) {
                try {
                    resolver.delete(existingUri, null, null)
                } catch (_: Exception) {
                }
            } else {
                targetName = nextDuplicateName(targetName) { candidate ->
                    findMediaStoreUri(context, relDir, candidate) != null
                }
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, targetName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: return null
            val publish = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, publish, null, null)
            return targetName
        } catch (e: Exception) {
            try {
                resolver.delete(uri, null, null)
            } catch (_: Exception) {
            }
            throw e
        }
    }

    private fun findMediaStoreUri(context: Context, relDir: String, displayName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
        val args = arrayOf(displayName, relDir)
        context.contentResolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(0)
                return Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id.toString())
            }
        }
        return null
    }

    private fun resolveUniqueLegacyFile(dir: File, fileName: String, action: ExistingFileAction): File {
        val initial = File(dir, fileName)
        if (!initial.exists() || action == ExistingFileAction.OVERWRITE) return initial
        val dupName = nextDuplicateName(fileName) { File(dir, it).exists() }
        return File(dir, dupName)
    }

    private fun nextDuplicateName(fileName: String, existsCheck: (String) -> Boolean): String {
        val dot = fileName.lastIndexOf('.')
        val stem = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var index = 1
        while (index < 1000) {
            val candidate = "$stem ($index)$ext"
            if (!existsCheck(candidate)) return candidate
            index++
        }
        return "$stem (${System.currentTimeMillis()})$ext"
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mp3" -> "audio/mpeg"
            "m4a", "aac" -> "audio/mp4"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "opus", "ogg" -> "audio/ogg"
            "srt" -> "application/x-subrip"
            "vtt" -> "text/vtt"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }
}
