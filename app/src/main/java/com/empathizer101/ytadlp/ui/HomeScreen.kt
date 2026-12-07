package com.empathizer101.ytadlp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.empathizer101.ytadlp.ActiveModal
import com.empathizer101.ytadlp.BuildConfig
import com.empathizer101.ytadlp.MainUiState
import com.empathizer101.ytadlp.R
import com.empathizer101.ytadlp.data.DownloadProgressSnapshot
import com.empathizer101.ytadlp.model.ConsoleLogLine
import com.empathizer101.ytadlp.model.DownloadPresets
import com.empathizer101.ytadlp.model.LogSeverity
import com.empathizer101.ytadlp.model.UrlSessionRecord
import com.empathizer101.ytadlp.model.UrlSessionState
import com.empathizer101.ytadlp.ui.theme.ArcticPalette
import com.empathizer101.ytadlp.ui.theme.YtAdlpTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    uiState: MainUiState,
    engineState: DownloadProgressSnapshot,
    onUrlChange: (String) -> Unit,
    onPresetSelect: (String) -> Unit,
    onPlaylistToggle: (Boolean) -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onUpdateYtDlp: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenModal: (ActiveModal, Int) -> Unit,
    onClearLogs: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var menuExpanded by remember { mutableStateOf(false) }
    var presetDropdownExpanded by remember { mutableStateOf(false) }

    val selectedPreset = DownloadPresets.findById(uiState.selectedPresetId)
    val cleanUrl = uiState.urlInput.trim()
    val urlRecord = when {
        cleanUrl.isEmpty() -> UrlSessionRecord(UrlSessionState.EMPTY)
        else -> engineState.urlHistory[cleanUrl] ?: UrlSessionRecord(UrlSessionState.NEW)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(contentPadding),
    ) {
        // 1. Deep Midnight Navy Header Banner
        Surface(
            color = ArcticPalette.BgHeader,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "yt-Adlp Logo",
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .padding(2.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "yt-Adlp v${BuildConfig.VERSION_NAME}",
                        color = ArcticPalette.FgLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "yt-dlp ${engineState.ytDlpVersion} • FFmpeg • QuickJS",
                        color = ArcticPalette.Accent,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(onClick = { onOpenModal(ActiveModal.SETTINGS, 0) }) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = ArcticPalette.FgLight,
                    )
                }
                IconButton(onClick = { onOpenModal(ActiveModal.TUTORIAL, 0) }) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = "Tutorial",
                        tint = ArcticPalette.Accent,
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More Menu",
                            tint = ArcticPalette.FgLight,
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Run Self-Diagnostic") },
                            onClick = {
                                menuExpanded = false
                                onOpenModal(ActiveModal.DIAGNOSTICS, 0)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Supported Sites (1,740+)") },
                            onClick = {
                                menuExpanded = false
                                onOpenModal(ActiveModal.SUPPORTED_SITES, 0)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Edit yt-dlp.conf") },
                            onClick = {
                                menuExpanded = false
                                onOpenModal(ActiveModal.CONFIG_EDITOR, 0)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Cookies & Login Guide") },
                            onClick = {
                                menuExpanded = false
                                onOpenModal(ActiveModal.COOKIES_GUIDE, 0)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("WebView Login & Cookies") },
                            onClick = {
                                menuExpanded = false
                                onOpenModal(ActiveModal.WEBVIEW_COOKIES, 0)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Changelog") },
                            onClick = {
                                menuExpanded = false
                                onOpenModal(ActiveModal.CHANGELOG, 0)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("About yt-Adlp") },
                            onClick = {
                                menuExpanded = false
                                onOpenModal(ActiveModal.ABOUT, 0)
                            },
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 2. URL Input Card + Session Status Badge & Color Legend
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ArcticPalette.Accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Video / Playlist URL",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )

                    val (urlBg, urlFg, urlBorder) = when (urlRecord.state) {
                        UrlSessionState.EMPTY -> Triple(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.onSurface,
                            MaterialTheme.colorScheme.outline,
                        )
                        UrlSessionState.NEW -> Triple(
                            ArcticPalette.StatusNewBg,
                            ArcticPalette.StatusNewFg,
                            ArcticPalette.StatusNewFg,
                        )
                        UrlSessionState.DOWNLOADING -> Triple(
                            ArcticPalette.StatusActiveBg,
                            ArcticPalette.StatusActiveFg,
                            ArcticPalette.StatusActiveFg,
                        )
                        UrlSessionState.DOWNLOADED -> Triple(
                            ArcticPalette.StatusDoneBg,
                            ArcticPalette.StatusDoneFg,
                            ArcticPalette.StatusDoneFg,
                        )
                        UrlSessionState.FAILED -> Triple(
                            ArcticPalette.StatusFailedBg,
                            ArcticPalette.StatusFailedFg,
                            ArcticPalette.StatusFailedFg,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = uiState.urlInput,
                            onValueChange = onUrlChange,
                            placeholder = { Text("Paste or share video / playlist link...", fontSize = 13.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = urlBg,
                                unfocusedContainerColor = urlBg,
                                focusedTextColor = urlFg,
                                unfocusedTextColor = urlFg,
                                focusedBorderColor = urlBorder,
                                unfocusedBorderColor = urlBorder,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                val text = clipboard.getText()?.text
                                if (!text.isNullOrBlank()) onUrlChange(text.trim())
                            },
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste")
                        }
                        IconButton(onClick = { onUrlChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }

                    // Live Session Status Badge + Compact Color Legend
                    val statusLabel = when (urlRecord.state) {
                        UrlSessionState.EMPTY -> "Status: Waiting for URL"
                        UrlSessionState.NEW -> "Status: New link (not downloaded this session)"
                        UrlSessionState.DOWNLOADING -> "Status: Currently downloading..."
                        UrlSessionState.DOWNLOADED -> "Status: Downloaded this session (${urlRecord.successCount}x)"
                        UrlSessionState.FAILED -> "Status: Previous attempt failed"
                    }
                    Text(
                        text = statusLabel,
                        color = urlFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LegendDot(ArcticPalette.StatusNewFg, "New")
                        LegendDot(ArcticPalette.StatusActiveFg, "Active")
                        LegendDot(ArcticPalette.StatusDoneFg, "Downloaded")
                        LegendDot(ArcticPalette.StatusFailedFg, "Failed")
                    }
                }
            }

            // 3. Download Mode + Playlist + Active Settings Summary
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ArcticPalette.Accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = presetDropdownExpanded,
                        onExpandedChange = { presetDropdownExpanded = !presetDropdownExpanded },
                    ) {
                        OutlinedTextField(
                            value = selectedPreset.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Download Mode") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = presetDropdownExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = presetDropdownExpanded,
                            onDismissRequest = { presetDropdownExpanded = false },
                        ) {
                            DownloadPresets.all.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.label, fontSize = 13.sp) },
                                    onClick = {
                                        onPresetSelect(preset.id)
                                        presetDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = uiState.playlistMode || selectedPreset.isPlaylistDefault,
                                onCheckedChange = onPlaylistToggle,
                            )
                            Text("Download Entire Playlist", fontSize = 13.sp)
                        }
                        TextButton(onClick = { onOpenModal(ActiveModal.SETTINGS, 0) }) {
                            Text("⚙ Settings", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Text(
                        text = "Output: ${uiState.settings.customFolderDisplay} • " +
                            "Subs: ${if (uiState.settings.embedSubs) "Embed(${uiState.settings.subLangs})" else "Off"} • " +
                            "Cookies: ${uiState.settings.cookiesMode.name} • " +
                            "Net: ${if (uiState.settings.useAria2c) "Aria2c" else uiState.settings.networkMode.name}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 4. Primary Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onStartDownload,
                    enabled = !engineState.isRunning && !uiState.isCheckingExistingFile,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcticPalette.Primary),
                    modifier = Modifier.weight(1.4f),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (uiState.isCheckingExistingFile) "Checking..." else "Start",
                        fontWeight = FontWeight.Bold,
                    )
                }

                Button(
                    onClick = onCancelDownload,
                    enabled = engineState.isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcticPalette.Danger),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Stop", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onUpdateYtDlp,
                    enabled = !engineState.isRunning && !engineState.isUpdatingEngine,
                    modifier = Modifier.weight(1.1f),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Update", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onOpenDownloads,
                    modifier = Modifier.weight(0.95f),
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = "Open Downloads", modifier = Modifier.size(18.dp))
                }
            }

            // 5. Progress Bar & Status
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = engineState.statusText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (engineState.isRunning && engineState.progressPercent > 0f) {
                        Text(
                            text = "${engineState.progressPercent.toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (engineState.isRunning && engineState.progressPercent <= 0f) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { (engineState.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // 6. Deep Navy Verbose Output Log
            Surface(
                color = ArcticPalette.ConsoleBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Verbose Console Log (${engineState.logs.size})",
                            color = ArcticPalette.Accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    val full = engineState.logs.joinToString("\n") { it.text }
                                    if (full.isNotEmpty()) clipboard.setText(AnnotatedString(full))
                                },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy Log",
                                    tint = ArcticPalette.FgLight,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = onClearLogs,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    Icons.Default.DeleteSweep,
                                    contentDescription = "Clear Log",
                                    tint = ArcticPalette.FgLight,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    val listState = rememberLazyListState()
                    LaunchedEffect(engineState.logs.size) {
                        if (engineState.logs.isNotEmpty()) {
                            listState.animateScrollToItem(engineState.logs.lastIndex)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(engineState.logs, key = { it.id }) { line ->
                            ConsoleLineItem(line)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ConsoleLineItem(line: ConsoleLogLine) {
    val color = when (line.severity) {
        LogSeverity.INFO -> ArcticPalette.ConsoleFg
        LogSeverity.CMD -> Color(0xFF98CCD3)
        LogSeverity.SUCCESS -> Color(0xFF81C784)
        LogSeverity.WARNING -> Color(0xFFFFD54F)
        LogSeverity.ERROR -> Color(0xFFEF9A9A)
        LogSeverity.PROGRESS -> Color(0xFF90CAF9)
    }
    Text(
        text = line.text,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    )
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    YtAdlpTheme {
        HomeScreen(
            contentPadding = PaddingValues(0.dp),
            uiState = MainUiState(urlInput = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
            engineState = DownloadProgressSnapshot(
                isInitialized = true,
                ytDlpVersion = "2026.11.23",
                statusText = "Ready (yt-dlp 2026.11.23)",
                logs = listOf(
                    ConsoleLogLine(1, "yt-Adlp initialized (FFmpeg + QuickJS + Aria2c ready)", LogSeverity.SUCCESS),
                    ConsoleLogLine(2, "CMD: yt-dlp Video MP4 -> https://youtu.be/...", LogSeverity.CMD),
                ),
            ),
            onUrlChange = {},
            onPresetSelect = {},
            onPlaylistToggle = {},
            onStartDownload = {},
            onCancelDownload = {},
            onUpdateYtDlp = {},
            onOpenDownloads = {},
            onOpenModal = { _, _ -> },
            onClearLogs = {},
        )
    }
}
