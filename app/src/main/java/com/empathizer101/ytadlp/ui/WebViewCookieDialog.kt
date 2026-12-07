package com.empathizer101.ytadlp.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.empathizer101.ytadlp.data.StorageHelper
import java.net.URI

private data class QuickSite(val label: String, val url: String)

private val QUICK_SITES = listOf(
    QuickSite("YouTube", "https://accounts.google.com/ServiceLogin?continue=https://www.youtube.com/"),
    QuickSite("X / Twitter", "https://x.com/i/flow/login"),
    QuickSite("Bilibili", "https://passport.bilibili.com/login"),
    QuickSite("Instagram", "https://www.instagram.com/accounts/login/"),
    QuickSite("TikTok", "https://www.tiktok.com/login"),
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewCookieDialog(
    onCookiesSaved: (cookieCount: Int, byteSize: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var currentUrl by remember { mutableStateOf("https://www.youtube.com/") }
    var urlField by remember { mutableStateOf(currentUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var statusNotice by remember { mutableStateOf("Sign in below, then tap Save Cookies for yt-Adlp.") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Text("WebView Login & Cookie Exporter", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(statusNotice, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QUICK_SITES.forEach { site ->
                        AssistChip(
                            onClick = {
                                urlField = site.url
                                webViewRef?.loadUrl(site.url)
                            },
                            label = { Text(site.label, fontSize = 11.sp) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = urlField,
                        onValueChange = { urlField = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = {
                        val normalized = if (urlField.startsWith("http")) urlField else "https://$urlField"
                        webViewRef?.loadUrl(normalized)
                    }) {
                        Text("Go")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                        urlField = url
                                    }
                                }
                            }
                            loadUrl(currentUrl)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            val cm = CookieManager.getInstance()
                            cm.flush()
                            val domains = buildList {
                                add(currentUrl)
                                add("https://www.youtube.com")
                                add("https://youtube.com")
                                add("https://accounts.google.com")
                                add("https://google.com")
                                add("https://x.com")
                                add("https://twitter.com")
                                add("https://www.bilibili.com")
                                add("https://www.instagram.com")
                                add("https://www.tiktok.com")
                            }.distinct()

                            val lines = linkedSetOf<String>()
                            val expiry = (System.currentTimeMillis() / 1000L) + 31_536_000L
                            for (target in domains) {
                                val cookieHeader = cm.getCookie(target) ?: continue
                                val host = runCatching { URI(target).host }.getOrNull().orEmpty()
                                if (host.isBlank()) continue
                                val domainField = if (host.startsWith(".")) host else ".$host"
                                val secure = if (target.startsWith("https")) "TRUE" else "FALSE"
                                cookieHeader.split(";").forEach { pair ->
                                    val eq = pair.indexOf('=')
                                    if (eq > 0) {
                                        val name = pair.substring(0, eq).trim()
                                        val value = pair.substring(eq + 1).trim()
                                        if (name.isNotEmpty()) {
                                            lines.add("$domainField\tTRUE\t/\t$secure\t$expiry\t$name\t$value")
                                        }
                                    }
                                }
                            }

                            if (lines.isEmpty()) {
                                statusNotice = "No cookies found yet. Please sign in completely first."
                            } else {
                                val file = StorageHelper.getAppWebViewCookiesFile(context)
                                val content = buildString {
                                    appendLine("# Netscape HTTP Cookie File")
                                    appendLine("# Exported by yt-Adlp WebView Cookie Exporter")
                                    lines.forEach { appendLine(it) }
                                }
                                file.writeText(content, Charsets.UTF_8)
                                onCookiesSaved(lines.size, file.length())
                            }
                        },
                    ) {
                        Text("Save Cookies for yt-Adlp")
                    }
                }
            }
        }
    }
}
