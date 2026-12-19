package com.ysfclc.mosaic.ui.browser

import org.json.JSONObject
import org.json.JSONTokener

/** Reads only text exposed by the current document's rendered DOM. */
internal object VisiblePageTextExtraction {
    const val CHUNK_SIZE = 8_000
    private val keyPattern = Regex("[A-Za-z0-9_]+")

    fun snapshotScript(snapshotKey: String): String {
        require(keyPattern.matches(snapshotKey))
        return """
            (function() {
                var text = document.body ? document.body.innerText : '';
                Object.defineProperty(window, '$snapshotKey', {
                    configurable: false,
                    writable: false,
                    value: Object.freeze({ url: location.href, title: document.title || '', text: text })
                });
                return JSON.stringify({ url: location.href, title: document.title || '', length: text.length });
            })()
        """.trimIndent()
    }

    fun chunkScript(start: Int, snapshotKey: String): String {
        require(start >= 0)
        require(keyPattern.matches(snapshotKey))
        val endLimit = start + CHUNK_SIZE
        return """
            (function() {
                var snapshot = window['$snapshotKey'];
                if (!snapshot || snapshot.url !== location.href) return null;
                var next = Math.min($endLimit, snapshot.text.length);
                if (next < snapshot.text.length && next > $start) {
                    var code = snapshot.text.charCodeAt(next - 1);
                    if (code >= 0xD800 && code <= 0xDBFF) next -= 1;
                }
                return JSON.stringify({url: location.href, start: $start, next: next, text: snapshot.text.slice($start, next)});
            })()
        """.trimIndent()
    }

    /**
     * WebView evaluateJavascript normally returns a JSON-encoded string because the
     * JavaScript helpers return JSON.stringify(...). Accept a JSONObject as well:
     * it makes this boundary tolerant of callers that return an object directly.
     */
    fun decodeJavascriptObject(raw: String?): JSONObject? {
        if (raw.isNullOrBlank() || raw == "null") return null
        return runCatching {
            when (val value = JSONTokener(raw).nextValue()) {
                is JSONObject -> value
                is String -> JSONObject(value)
                else -> null
            }
        }.getOrNull()
    }
}
