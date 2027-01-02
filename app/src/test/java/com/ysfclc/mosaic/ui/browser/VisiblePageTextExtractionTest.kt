package com.ysfclc.mosaic.ui.browser

import org.junit.Assert.*
import org.junit.Test

class VisiblePageTextExtractionTest {
    private val key = "__mosaicVisibleTextSnapshot_test"

    @Test fun snapshotReadsRenderedBodyTextAndRecordsOrigin() {
        val script = VisiblePageTextExtraction.snapshotScript(key)
        assertTrue(script.contains("document.body.innerText"))
        assertTrue(script.contains("location.href"))
        assertTrue(script.contains("Object.freeze"))
        assertTrue(script.contains("configurable: true"))
        assertTrue(script.contains("writable: false"))
        assertTrue(script.contains(key))
        assertTrue(script.contains("text.length"))
    }

    @Test fun snapshotCleanupDeletesOnlyTheValidatedWindowKey() {
        val script = VisiblePageTextExtraction.clearSnapshotScript(key)
        assertEquals("delete window['$key'];", script)
        assertTrue(runCatching { VisiblePageTextExtraction.clearSnapshotScript("bad-key';alert(1)//") }.isFailure)
    }

    @Test fun chunksAreOrderedBoundedAndInvalidatedByNavigation() {
        val first = VisiblePageTextExtraction.chunkScript(0, key)
        val second = VisiblePageTextExtraction.chunkScript(VisiblePageTextExtraction.CHUNK_SIZE, key)
        assertTrue(first.contains("slice(0, next)"))
        assertTrue(first.contains("snapshot.url !== location.href"))
        assertTrue(second.contains("slice(8000, next)"))
        assertEquals(8_000, VisiblePageTextExtraction.CHUNK_SIZE)
    }

    @Test fun invalidSnapshotKeysAreRejected() {
        val rejected = runCatching {
            VisiblePageTextExtraction.snapshotScript("bad-key';alert(1)//")
        }.isFailure
        assertTrue(rejected)
    }

    @Test fun chunkBoundaryAvoidsSplittingSurrogatePairs() {
        assertTrue(VisiblePageTextExtraction.chunkScript(0, key).contains("code >= 0xD800 && code <= 0xDBFF"))
    }

    @Test fun javascriptPayloadDecodesEncodedStringAndDirectObject() {
        val encodedString = JSONObject.quote("""{"url":"https://example.test","length":4}""")
        val fromEncodedString = VisiblePageTextExtraction.decodeJavascriptObject(encodedString)
        assertNotNull(fromEncodedString)
        assertEquals("https://example.test", fromEncodedString?.optString("url"))
        assertEquals(4, fromEncodedString?.optInt("length"))

        val directObject = """{"url":"https://direct.example","length":7}"""
        val fromDirectObject = VisiblePageTextExtraction.decodeJavascriptObject(directObject)
        assertNotNull(fromDirectObject)
        assertEquals("https://direct.example", fromDirectObject?.optString("url"))
        assertEquals(7, fromDirectObject?.optInt("length"))

        assertNull(VisiblePageTextExtraction.decodeJavascriptObject("null"))
        assertNull(VisiblePageTextExtraction.decodeJavascriptObject("true"))
    }
}
