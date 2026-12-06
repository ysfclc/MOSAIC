package com.ysfclc.mosaic

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainActivityShareIntentTest {
    @Test
    fun preservesFullSharedContextInsteadOfReducingItToFirstUrl() {
        val shared = "  Watch this first: https://example.org/a\nThen compare https://example.org/b  "

        assertEquals(
            "Watch this first: https://example.org/a\nThen compare https://example.org/b",
            extractSharedText(Intent.ACTION_SEND, shared),
        )
    }

    @Test
    fun ignoresNonSendIntentsAndBlankSharedText() {
        assertNull(extractSharedText(Intent.ACTION_VIEW, "https://example.org"))
        assertNull(extractSharedText(Intent.ACTION_SEND, "  "))
        assertNull(extractSharedText(null, "https://example.org"))
    }
}
