package com.ysfclc.mosaic

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainActivityShareIntentTest {
    @Test
    fun preservesFullSharedContextInsteadOfReducingItToFirstUrl() {
        val shared = "  Watch this first: https://example.org/a\nThen compare https://example.org/b  "
        val intent = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, shared)

        assertEquals(
            "Watch this first: https://example.org/a\nThen compare https://example.org/b",
            extractSharedText(intent),
        )
    }

    @Test
    fun ignoresNonSendIntentsAndBlankSharedText() {
        assertNull(extractSharedText(Intent(Intent.ACTION_VIEW)))
        assertNull(extractSharedText(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "  ")))
    }
}
