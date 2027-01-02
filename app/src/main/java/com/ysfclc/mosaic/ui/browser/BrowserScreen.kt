package com.ysfclc.mosaic.ui.browser

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ysfclc.mosaic.core.design.MosaicPalette
import com.ysfclc.mosaic.core.media.PlayableStreamAddress
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference


@Composable
fun BrowserScreen(
    initialUrl: String? = null,
    onInitialUrlConsumed: () -> Unit = {},
    onPlayMedia: (String, String, String?) -> Boolean = { _, _, _ -> false },
) {
    val context = LocalContext.current
    var address by remember { mutableStateOf("") }
    var pageTitle by remember { mutableStateOf("New tab") }
    var pageHost by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var blockedRequests by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var shieldEnabled by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var detectedMediaUrl by remember { mutableStateOf<String?>(null) }
    var detectedMediaTitle by remember { mutableStateOf<String?>(null) }
    var detectedMediaType by remember { mutableStateOf<String?>(null) }
    var mediaDetectionMessage by remember { mutableStateOf<String?>(null) }
    var extractedPageText by remember { mutableStateOf<String?>(null) }
    var extractedPageTitle by remember { mutableStateOf<String?>(null) }
    var extractionMessage by remember { mutableStateOf<String?>(null) }
    var isExtractingPageText by remember { mutableStateOf(false) }
    val exportExtractedText = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val content = extractedPageText
        if (uri != null && content != null) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(content) }
                    ?: error("Could not open the selected destination")
            }
            extractionMessage = if (result.isSuccess) "Saved extracted page text." else "Could not save extracted page text: " + (result.exceptionOrNull()?.message ?: "storage error")
        }
    }

    val shieldRef = remember { AtomicBoolean(true) }
    val topHostRef = remember { AtomicReference("") }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val currentShieldEnabled by rememberUpdatedState(shieldEnabled)
    SideEffect { shieldRef.set(currentShieldEnabled) }

    val webView = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.safeBrowsingEnabled = true
            settings.setSupportMultipleWindows(false)
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.allowFileAccessFromFileURLs = false
            settings.allowUniversalAccessFromFileURLs = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    !BrowserNavigationPolicy.isAllowedNavigation(request.url.toString())

                override fun onReceivedSslError(
                    view: WebView,
                    handler: android.webkit.SslErrorHandler,
                    error: android.net.http.SslError,
                ) {
                    handler.cancel()
                }

                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    val scheme = request.url.scheme.orEmpty()
                    if (!shieldRef.get() || (!scheme.equals("http", true) && !scheme.equals("https", true))) return null
                    val referrerUrl = request.requestHeaders.entries
                        .firstOrNull { it.key.equals("Referer", ignoreCase = true) }
                        ?.value
                    if (!AdBlockPolicy.shouldBlock(request.url.toString(), topHostRef.get(), referrerUrl)) return null
                    mainHandler.post { blockedRequests += 1 }
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }

                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    topHostRef.set(android.net.Uri.parse(url).host.orEmpty())
                    mainHandler.post {
                        address = url
                        pageHost = topHostRef.get()
                        pageTitle = "Loading…"
                        progress = 5
                        loadError = null
                        canGoBack = view.canGoBack()
                    }
                }

                override fun onPageFinished(view: WebView, url: String) {
                    mainHandler.post {
                        address = url
                        pageTitle = view.title?.takeIf { it.isNotBlank() } ?: url
                        pageHost = android.net.Uri.parse(url).host.orEmpty()
                        progress = 100
                        canGoBack = view.canGoBack()
                    }
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                    if (request.isForMainFrame) {
                        mainHandler.post { loadError = error.description?.toString() ?: "Page failed to load" }
                    }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    mainHandler.post { progress = newProgress }
                }
            }
            loadUrl("https://www.google.com")
        }
    }

    fun extractVisiblePageText() {
        if (isExtractingPageText) return
        isExtractingPageText = true
        extractedPageText = null
        extractedPageTitle = null
        extractionMessage = "Reading text exposed in the current page DOM…"
        val snapshotKey = "__mosaicVisibleTextSnapshot_" + java.util.UUID.randomUUID().toString().replace("-", "")
        webView.evaluateJavascript(VisiblePageTextExtraction.snapshotScript(snapshotKey)) { rawSnapshot ->
            val snapshot = VisiblePageTextExtraction.decodeJavascriptObject(rawSnapshot)
            val sourceUrl = snapshot?.optString("url").orEmpty()
            val title = snapshot?.optString("title").orEmpty()
            val length = snapshot?.optInt("length", -1) ?: -1
            if (sourceUrl.isBlank() || length < 0) {
                webView.evaluateJavascript(VisiblePageTextExtraction.clearSnapshotScript(snapshotKey), null)
                isExtractingPageText = false
                extractionMessage = "The page did not expose a readable text snapshot."
                return@evaluateJavascript
            }
            val collected = StringBuilder()
            fun finish(partial: Boolean) {
                webView.evaluateJavascript(VisiblePageTextExtraction.clearSnapshotScript(snapshotKey), null)
                extractedPageText = collected.toString()
                extractedPageTitle = title.ifBlank { sourceUrl }
                isExtractingPageText = false
                extractionMessage = if (partial) {
                    "Partial snapshot: " + collected.length + " of " + length + " characters were read before the page changed or stopped exposing the snapshot. The captured portion can still be saved."
                } else {
                    "Captured all " + length + " characters exposed by this page's DOM at extraction start. Virtualized, collapsed, lazy-loaded or app-hidden source content may still be absent."
                }
            }
            lateinit var readChunk: (Int) -> Unit
            readChunk = { offset ->
                if (offset >= length) {
                    finish(false)
                } else {
                    webView.evaluateJavascript(VisiblePageTextExtraction.chunkScript(offset, snapshotKey)) { rawChunk ->
                        val chunk = VisiblePageTextExtraction.decodeJavascriptObject(rawChunk)
                        val returnedUrl = chunk?.optString("url").orEmpty()
                        val returnedStart = chunk?.optInt("start", -1) ?: -1
                        val next = chunk?.optInt("next", -1) ?: -1
                        val value = chunk?.optString("text")
                        if (returnedUrl != sourceUrl || returnedStart != offset || next <= offset || value == null || value.length != next - offset) {
                            finish(true)
                        } else {
                            collected.append(value)
                            readChunk(next)
                        }
                    }
                }
            }
            if (length == 0) finish(false) else readChunk(0)
        }
    }
    fun detectPageMedia() {
        mediaDetectionMessage = null
        webView.evaluateJavascript(
            """(function(){var nodes=Array.from(document.querySelectorAll('audio,video'));var el=nodes.find(function(node){var u=node.currentSrc||node.src;return /^https:\/\//i.test(u);});if(!el)return null;var source=el.querySelector('source');return JSON.stringify({url:el.currentSrc||el.src,title:document.title||'Web media',type:el.getAttribute('type')||(source?source.type:'')});})()""",
        ) { rawResult ->
            val payload = runCatching { JSONTokener(rawResult).nextValue() as? String }.getOrNull()
            val media = payload?.let { runCatching { JSONObject(it) }.getOrNull() }
            val candidate = media?.optString("url").orEmpty()
            val safeAddress = PlayableStreamAddress.normalize(candidate)
            if (safeAddress != null) {
                detectedMediaUrl = safeAddress
                detectedMediaTitle = media?.optString("title")?.takeIf { it.isNotBlank() }
                detectedMediaType = media?.optString("type")?.takeIf { it.isNotBlank() }
                mediaDetectionMessage = "Direct media URL found. DRM, blob and segmented app streams are not transferable."
            } else {
                detectedMediaUrl = null
                detectedMediaTitle = null
                detectedMediaType = null
                mediaDetectionMessage = "No direct HTTPS media URL found on this page."
            }
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    BackHandler(enabled = canGoBack) {
        if (webView.canGoBack()) webView.goBack()
    }

    fun navigate(input: String) {
        val value = input.trim()
        if (value.isEmpty()) return
        val target = when {
            value.startsWith("https://", true) || value.startsWith("http://", true) -> value
            value.contains(" ") || !value.contains(".") -> "https://www.google.com/search?q=" + android.net.Uri.encode(value)
            else -> "https://$value"
        }
        webView.loadUrl(target)
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            navigate(initialUrl)
            onInitialUrlConsumed()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("MOSAIC BROWSER", color = MosaicPalette.TextPrimary, fontSize = 16.sp)
                Text(
                    when {
                        !shieldEnabled -> "AD/TRACKER FILTER · OFF"
                        AdBlockPolicy.isProviderPage(pageHost) -> "SOURCE-AWARE FILTER · PROVIDER"
                        else -> "AD/TRACKER FILTER · ON"
                    },
                    color = MosaicPalette.Cyan,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                )
            }
            TextButton(onClick = { shieldEnabled = !shieldEnabled }) {
                Text(if (shieldEnabled) "Shield on" else "Shield off")
            }
            TextButton(onClick = {
                if (address.isNotBlank()) {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, address)
                    }
                    context.startActivity(Intent.createChooser(share, "Share page"))
                }
            }, enabled = address.isNotBlank()) { Text("Share") }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            TextButton(onClick = { if (webView.canGoBack()) webView.goBack() }, enabled = canGoBack) { Text("‹") }
            TextButton(onClick = { if (webView.canGoForward()) webView.goForward() }) { Text("›") }
            TextButton(onClick = { webView.reload() }) { Text("↻") }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Search or enter address") },
                textStyle = MaterialTheme.typography.bodySmall,
            )
            Button(
                onClick = { navigate(address) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) { Text("Go") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { navigate("https://www.youtube.com") }) { Text("YouTube") }
            TextButton(onClick = { navigate("https://open.spotify.com") }) { Text("Spotify") }
            TextButton(onClick = { navigate("https://www.google.com") }) { Text("Search") }
            TextButton(onClick = { detectPageMedia() }, enabled = address.isNotBlank()) { Text("Detect media") }
            TextButton(onClick = { extractVisiblePageText() }, enabled = address.isNotBlank() && !isExtractingPageText) {
                Text(if (isExtractingPageText) "Extracting…" else "Extract page text")
            }
        }

        if (detectedMediaUrl != null) {
            Surface(
                color = Color(0x77202E48),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("DIRECT MEDIA DETECTED", color = MosaicPalette.Cyan, fontSize = 8.sp, letterSpacing = 1.sp)
                    Text(detectedMediaTitle ?: "Web media", color = MosaicPalette.TextPrimary, fontSize = 11.sp)
                    Text(detectedMediaUrl.orEmpty(), color = MosaicPalette.TextMuted, fontSize = 8.sp, maxLines = 2)
                    Button(
                        onClick = {
                            val started = onPlayMedia(detectedMediaUrl.orEmpty(), detectedMediaTitle ?: pageTitle, detectedMediaType)
                            mediaDetectionMessage = if (started) "Opening in MOSAIC Player…" else "MOSAIC could not play this media URL."
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Play in MOSAIC") }
                }
            }
        }
        if (mediaDetectionMessage != null) {
            Text(mediaDetectionMessage.orEmpty(), color = MosaicPalette.TextMuted, fontSize = 8.sp, lineHeight = 12.sp)
        }

        if (extractionMessage != null) {
            Surface(color = Color(0x77202E48), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("SOURCE TEXT EXTRACTION", color = MosaicPalette.Cyan, fontSize = 8.sp, letterSpacing = 1.sp)
                    Text(extractionMessage.orEmpty(), color = MosaicPalette.TextMuted, fontSize = 9.sp, lineHeight = 13.sp)
                    if (extractedPageText != null) {
                        Text((extractedPageText?.length ?: 0).toString() + " characters · " + extractedPageTitle.orEmpty(), color = MosaicPalette.TextPrimary, fontSize = 9.sp, maxLines = 2)
                        Button(onClick = {
                            val safeName = (extractedPageTitle ?: "mosaic-page-text")
                                .replace(Regex("[^A-Za-z0-9._-]+"), "-").trim('-').take(64).ifBlank { "mosaic-page-text" }
                            exportExtractedText.launch(safeName + ".txt")
                        }, modifier = Modifier.fillMaxWidth()) { Text("Save extracted text…") }
                    }
                }
            }
        }
        if (progress in 1..99) {
            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
        } else {
            Spacer(Modifier.height(3.dp))
        }

        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            color = Color(0xFF111B2B),
            shape = RoundedCornerShape(17.dp),
        ) {
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(17.dp)))
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0x44151F31), RoundedCornerShape(12.dp)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(pageTitle, color = MosaicPalette.TextPrimary, fontSize = 11.sp, maxLines = 1)
                Text("$blockedRequests third-party ad/tracker requests blocked", color = MosaicPalette.TextMuted, fontSize = 9.sp)
            }
            if (loadError != null) Text("Load error", color = Color(0xFFFF9C9C), fontSize = 9.sp)
        }
        Text(
            "Provider pages are filtered too. YouTube player-dependent Google ad infrastructure remains temporarily allowlisted; unrelated ad/tracker hosts are still blocked. This is not a universal or system-wide ad blocker.",
            color = MosaicPalette.TextMuted,
            fontSize = 9.sp,
            lineHeight = 13.sp,
        )
    }
}

