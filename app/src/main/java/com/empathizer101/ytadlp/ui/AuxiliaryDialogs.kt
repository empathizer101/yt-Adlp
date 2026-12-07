package com.empathizer101.ytadlp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.empathizer101.ytadlp.BuildConfig
import com.empathizer101.ytadlp.R
import com.empathizer101.ytadlp.data.StorageHelper
import com.empathizer101.ytadlp.model.AuthErrorPrompt
import com.empathizer101.ytadlp.model.DiagnosticItem
import com.empathizer101.ytadlp.model.ExistingFileAction
import com.empathizer101.ytadlp.model.ExistingFilePrompt

@Composable
fun ExistingFileDialog(
    prompt: ExistingFilePrompt,
    onAction: (ExistingFileAction) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File Already Exists", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("A matching file already exists in ${prompt.folderDisplay}:", fontSize = 13.sp)
                Text(prompt.fileName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                    "Existing size: ${StorageHelper.formatByteSize(prompt.sizeBytes)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Choose whether to overwrite it or save a numbered duplicate.", fontSize = 12.sp)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onAction(ExistingFileAction.OVERWRITE) }) {
                    Text("Overwrite")
                }
                Button(onClick = { onAction(ExistingFileAction.DUPLICATE) }) {
                    Text("Duplicate (1)")
                }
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
fun AuthErrorDialog(
    prompt: AuthErrorPrompt,
    onOpenCookiesGuide: () -> Unit,
    onOpenAuthSettings: () -> Unit,
    onOpenWebViewLogin: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Authentication / Cookies Needed", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "This site rejected the anonymous request (bot check, age-restricted, members-only, or login-gated media).",
                    fontSize = 13.sp,
                )
                Text(
                    prompt.message.take(400),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    "Use WebView Login (fastest on phone) or import a Netscape cookies.txt file.",
                    fontSize = 12.sp,
                )
            }
        },
        confirmButton = {
            Button(onClick = onOpenWebViewLogin) {
                Text("WebView Login")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onOpenCookiesGuide) { Text("Guide") }
                TextButton(onClick = onOpenAuthSettings) { Text("Settings") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
    )
}

@Composable
fun ConfigEditorDialog(
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit yt-dlp.conf", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            )
        },
        confirmButton = {
            Button(onClick = { onSave(text) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun DiagnosticsDialog(
    items: List<DiagnosticItem>,
    onRerun: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Self-Diagnostic Report", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { item ->
                    Row(verticalAlignment = Alignment.Top) {
                        val (icon, tint) = when {
                            item.ok -> Icons.Default.CheckCircle to Color(0xFF2E7D32)
                            item.warningOnly -> Icons.Default.Warning to Color(0xFFF57C00)
                            else -> Icons.Default.Error to Color(0xFFC62828)
                        }
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(item.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {
            Button(onClick = onRerun) { Text("Re-check") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun SupportedSitesDialog(
    sites: List<String>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(sites, query) {
        if (query.isBlank()) sites
        else sites.filter { it.contains(query.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Supported Sites (${sites.size})", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(360.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search extractor (e.g. youtube, bilibili, twitter)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { query = "twitter" }) { Text("Twitter/X", fontSize = 11.sp) }
                    TextButton(onClick = { query = "bilibili" }) { Text("Bilibili", fontSize = 11.sp) }
                    TextButton(onClick = { query = "youtube" }) { Text("YouTube", fontSize = 11.sp) }
                }
                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        items(filtered) { site ->
                            Text(
                                text = "• $site",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun TextViewerDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = body.ifBlank { "No content available." },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun AboutDialog(
    ytDlpVersion: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "yt-Adlp Logo",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .padding(2.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("yt-Adlp v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Android Wrapper for YT-DLP", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Experimental AI-Assisted ('Vibecoded') Project Notice",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    "This app is an experimental, AI-assisted personal project studying yt-dlp on Android. Use at your own discretion and respect copyright laws and site terms of service.",
                    fontSize = 12.sp,
                )
                HorizontalDivider()
                Text("Author & Repository", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                    "@empathizer101\nhttps://github.com/empathizer101/yt-Adlp\nSibling desktop app: empathizer101/yt-dlp-gui",
                    fontSize = 12.sp,
                )
                HorizontalDivider()
                Text("Powered By & Credits", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                    "• yt-dlp ($ytDlpVersion) & yt-dlp-ejs — The Unlicense\n" +
                        "• yausername/youtubedl-android & JunkFood02 (0.18.1) — GPL-3.0\n" +
                        "• FFmpeg & FFprobe (libffmpeg.so) — GPL-3.0 / LGPL\n" +
                        "• QuickJS-NG (libqjs.so) — MIT\n" +
                        "• aria2 (libaria2c.so) — GPL-2.0+\n" +
                        "• Kotlin, Jetpack Compose & Material 3 — Apache-2.0",
                    fontSize = 12.sp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
