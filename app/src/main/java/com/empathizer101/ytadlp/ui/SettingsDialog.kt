package com.empathizer101.ytadlp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.empathizer101.ytadlp.model.AppSettings
import com.empathizer101.ytadlp.model.CookiesMode
import com.empathizer101.ytadlp.model.NetworkMode
import com.yausername.youtubedl_android.YoutubeDL

@Composable
fun SettingsDialog(
    settings: AppSettings,
    initialTab: Int,
    onUpdateSettings: (AppSettings) -> Unit,
    onPickSafFolder: () -> Unit,
    onResetFolder: () -> Unit,
    onPickCookiesFile: () -> Unit,
    onOpenWebViewLogin: () -> Unit,
    onOpenCookiesGuide: () -> Unit,
    onOpenConfigEditor: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSupportedSites: () -> Unit,
    onUpdateYtDlp: (YoutubeDL.UpdateChannel) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var draft by remember(settings) { mutableStateOf(settings) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Media", fontSize = 12.sp) })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Auth/Net", fontSize = 12.sp) })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Advanced", fontSize = 12.sp) })
                }
                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (selectedTab) {
                        0 -> OutputMediaTab(
                            draft = draft,
                            onChange = { draft = it },
                            onPickSafFolder = onPickSafFolder,
                            onResetFolder = onResetFolder,
                        )
                        1 -> AuthNetworkTab(
                            draft = draft,
                            onChange = { draft = it },
                            onPickCookiesFile = onPickCookiesFile,
                            onOpenWebViewLogin = onOpenWebViewLogin,
                            onOpenCookiesGuide = onOpenCookiesGuide,
                        )
                        2 -> AdvancedConfigTab(
                            draft = draft,
                            onChange = { draft = it },
                            onOpenConfigEditor = onOpenConfigEditor,
                            onOpenDiagnostics = onOpenDiagnostics,
                            onOpenSupportedSites = onOpenSupportedSites,
                            onUpdateYtDlp = onUpdateYtDlp,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onUpdateSettings(draft)
                    onDismiss()
                },
            ) {
                Text("Save & Close")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun OutputMediaTab(
    draft: AppSettings,
    onChange: (AppSettings) -> Unit,
    onPickSafFolder: () -> Unit,
    onResetFolder: () -> Unit,
) {
    Text("Output Folder", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Text(draft.customFolderDisplay, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPickSafFolder) { Text("Choose Folder...") }
        OutlinedButton(onClick = onResetFolder) { Text("Reset Default") }
    }

    HorizontalDivider()
    Text("Subtitles", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    CheckRow("Embed Subtitles in Video (--embed-subs)", draft.embedSubs) {
        onChange(draft.copy(embedSubs = it))
    }
    CheckRow("Save Subtitle File (.srt)", draft.writeSubs) {
        onChange(draft.copy(writeSubs = it))
    }
    CheckRow("Auto-Subs Fallback (--write-auto-subs)", draft.autoSubs) {
        onChange(draft.copy(autoSubs = it))
    }
    OutlinedTextField(
        value = draft.subLangs,
        onValueChange = { onChange(draft.copy(subLangs = it)) },
        label = { Text("Sub Langs (e.g. en.*,en,id.*)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    HorizontalDivider()
    Text("Thumbnails & Theme", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    CheckRow("Embed Cover Art / Thumbnail", draft.embedThumb) {
        onChange(draft.copy(embedThumb = it))
    }
    CheckRow("Save Thumbnail File (.png)", draft.writeThumb) {
        onChange(draft.copy(writeThumb = it))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Dark Navy Theme", fontSize = 13.sp)
        Switch(checked = draft.darkTheme, onCheckedChange = { onChange(draft.copy(darkTheme = it)) })
    }
}

@Composable
private fun AuthNetworkTab(
    draft: AppSettings,
    onChange: (AppSettings) -> Unit,
    onPickCookiesFile: () -> Unit,
    onOpenWebViewLogin: () -> Unit,
    onOpenCookiesGuide: () -> Unit,
) {
    Text("Cookies / Login Authentication", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    CookiesMode.entries.forEach { mode ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = draft.cookiesMode == mode,
                onClick = { onChange(draft.copy(cookiesMode = mode)) },
            )
            Text(mode.label, fontSize = 12.sp)
        }
    }
    if (draft.importedCookiesLabel.isNotBlank()) {
        Text(
            text = "Imported file: ${draft.importedCookiesLabel}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = onOpenWebViewLogin) { Text("WebView Login", fontSize = 12.sp) }
        OutlinedButton(onClick = onPickCookiesFile) { Text("Import .txt", fontSize = 12.sp) }
    }
    TextButton(onClick = onOpenCookiesGuide) {
        Text("Open Cookies & Login Setup Guide", fontSize = 12.sp)
    }

    HorizontalDivider()
    Text("Network & YouTube CDN Mitigation", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    NetworkMode.entries.forEach { mode ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = draft.networkMode == mode,
                onClick = { onChange(draft.copy(networkMode = mode)) },
            )
            Text(mode.label, fontSize = 12.sp)
        }
    }
    CheckRow("Auto-Switch to HLS if CDN Times Out", draft.autoFallbackHls) {
        onChange(draft.copy(autoFallbackHls = it))
    }
    CheckRow("Use Aria2c Downloader (libaria2c.so)", draft.useAria2c) {
        onChange(draft.copy(useAria2c = it))
    }
}

@Composable
private fun AdvancedConfigTab(
    draft: AppSettings,
    onChange: (AppSettings) -> Unit,
    onOpenConfigEditor: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSupportedSites: () -> Unit,
    onUpdateYtDlp: (YoutubeDL.UpdateChannel) -> Unit,
) {
    OutlinedTextField(
        value = draft.customSyntax,
        onValueChange = { onChange(draft.copy(customSyntax = it)) },
        label = { Text("Extra Custom yt-dlp CLI Flags") },
        placeholder = { Text("e.g. --sponsorblock-remove all") },
        modifier = Modifier.fillMaxWidth(),
    )
    CheckRow("Verbose Output (-v)", draft.verboseLog) {
        onChange(draft.copy(verboseLog = it))
    }
    CheckRow("Use yt-dlp.conf", draft.useConf) {
        onChange(draft.copy(useConf = it))
    }

    HorizontalDivider()
    Text("Utilities & Updates", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onOpenConfigEditor) { Text("Edit yt-dlp.conf", fontSize = 12.sp) }
        OutlinedButton(onClick = onOpenDiagnostics) { Text("Self-Diagnostic", fontSize = 12.sp) }
    }
    OutlinedButton(onClick = onOpenSupportedSites) {
        Text("Supported Sites Explorer (1,740+)", fontSize = 12.sp)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { onUpdateYtDlp(YoutubeDL.UpdateChannel.STABLE) }) {
            Text("Update yt-dlp (Stable)", fontSize = 12.sp)
        }
        OutlinedButton(onClick = { onUpdateYtDlp(YoutubeDL.UpdateChannel.NIGHTLY) }) {
            Text("Nightly", fontSize = 12.sp)
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, fontSize = 12.sp)
    }
}
