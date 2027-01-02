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
                    configurable: true,
                    writable: false,
                    value: Object.freeze({ url: location.href, title: document.title || '', text: text })
                });
                return JSON.stringify({ url: location.href, title: document.title || '', length: text.length });
            })()
        """.trimIndent()
    }

    fun clearSnapshotScript(snapshotKey: String): String {
        require(keyPattern.matches(snapshotKey))
        return "delete window['$snapshotKey'];"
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
     * WebView evaluateJavascript returns a JSON-encoded representation of the
     * JavaScript result. Depending on the caller, a JSON object may arrive directly
     * or inside one or more JSON string layers. Unwrap only string layers and accept
     * only an object at the end; primitives, null and malformed payloads stay rejected.
     */
    fun decodeJavascriptObject(raw: String?): JSONObject? {
        if (raw.isNullOrBlank()) return null

        fun decode(value: Any?, depth: Int): JSONObject? = when (value) {
            is JSONObject -> value
            is String -> {
                if (depth >= 3 || value.isBlank() || value == "null") {
                    null
                } else {
                    runCatching { JSONObject(value) }.getOrNull()
                        ?: runCatching { JSONTokener(value).nextValue() }.getOrNull()
                            ?.let { decode(it, depth + 1) }
                }
            }
            else -> null
        }

        return runCatching { decode(JSONTokener(raw).nextValue(), 0) }.getOrNull()
    }
}
