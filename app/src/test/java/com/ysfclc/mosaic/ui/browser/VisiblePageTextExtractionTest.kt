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
        assertTrue(script.contains("configurable: false"))
        assertTrue(script.contains("writable: false"))
        assertTrue(script.contains(key))
        assertTrue(script.contains("text.length"))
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

    @Test fun javascriptPayloadDecodesAndNullIsRejected() {
        val raw = "\"{\\\"url\\\":\\\"https://example.test\\\",\\\"length\\\":4}\""
        val decoded = VisiblePageTextExtraction.decodeJavascriptObject(raw)
        assertNotNull(decoded)
        assertEquals("https://example.test", decoded?.optString("url"))
        assertEquals(4, decoded?.optInt("length"))
        assertNull(VisiblePageTextExtraction.decodeJavascriptObject("null"))
    }
}
