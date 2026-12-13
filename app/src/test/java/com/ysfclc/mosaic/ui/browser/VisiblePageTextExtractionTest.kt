package com.ysfclc.mosaic.ui.browser

import org.junit.Assert.*
import org.junit.Test

class VisiblePageTextExtractionTest {
    @Test fun snapshotReadsRenderedBodyTextAndRecordsOrigin() {
        val script = VisiblePageTextExtraction.snapshotScript()
        assertTrue(script.contains("document.body.innerText"))
        assertTrue(script.contains("location.href"))
        assertTrue(script.contains("window.__mosaicVisibleTextSnapshot"))
        assertTrue(script.contains("Object.freeze"))
        assertTrue(script.contains("configurable: false, writable: false"))
        assertTrue(script.contains("text.length"))
    }

    @Test fun chunksAreOrderedBoundedAndInvalidatedByNavigation() {
        val first = VisiblePageTextExtraction.chunkScript(0)
        val second = VisiblePageTextExtraction.chunkScript(VisiblePageTextExtraction.CHUNK_SIZE)
        assertTrue(first.contains("slice(0, next)"))
        assertTrue(first.contains("snapshot.url !== location.href"))
        assertTrue(second.contains("slice(8000, next)"))
        assertEquals(8_000, VisiblePageTextExtraction.CHUNK_SIZE)
    }

    @Test fun chunkBoundaryAvoidsSplittingSurrogatePairs() {
        assertTrue(VisiblePageTextExtraction.chunkScript(0).contains("code >= 0xD800 && code <= 0xDBFF"))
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
