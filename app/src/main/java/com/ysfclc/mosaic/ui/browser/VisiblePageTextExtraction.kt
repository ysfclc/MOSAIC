package com.ysfclc.mosaic.ui.browser

import org.json.JSONObject
import org.json.JSONTokener

/** Reads only text exposed by the current document's rendered DOM. */
internal object VisiblePageTextExtraction {
    const val CHUNK_SIZE = 8_000

    fun snapshotScript(): String = """
        (function() {
            var text = document.body ? document.body.innerText : '';
            Object.defineProperty(window, '__mosaicVisibleTextSnapshot', { configurable: false, writable: false, value: Object.freeze({ url: location.href, title: document.title || '', text: text }) });
            return JSON.stringify({ url: location.href, title: window.__mosaicVisibleTextSnapshot.title, length: text.length });
        })()
    """.trimIndent()

    fun chunkScript(start: Int): String {
        require(start >= 0)
        val endLimit = start + CHUNK_SIZE
        return """
            (function() {
                var snapshot = window.__mosaicVisibleTextSnapshot;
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

    fun decodeJavascriptObject(raw: String?): JSONObject? {
        if (raw.isNullOrBlank() || raw == "null") return null
        return runCatching {
            val encoded = JSONTokener(raw).nextValue() as? String ?: return null
            JSONObject(encoded)
        }.getOrNull()
    }
}
