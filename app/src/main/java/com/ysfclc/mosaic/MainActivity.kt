package com.ysfclc.mosaic

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.runtime.mutableStateOf
import com.ysfclc.mosaic.core.design.MosaicTheme
import com.ysfclc.mosaic.ui.MosaicApp

class MainActivity : ComponentActivity() {
    private val sharedText = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedText.value = extractSharedText(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedText.value = extractSharedText(intent)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.rgb(8, 11, 20)
        window.navigationBarColor = android.graphics.Color.rgb(8, 11, 20)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = false
        setContent {
            MosaicTheme {
                MosaicApp(
                    initialSharedText = sharedText.value,
                    onSharedTextConsumed = { sharedText.value = null },
                )
            }
        }
    }
}

internal fun extractSharedText(intent: Intent?): String? =
    extractSharedText(intent?.action, intent?.getCharSequenceExtra(Intent.EXTRA_TEXT))

/** Pure share-intent policy, kept separate so it can be tested without Android framework stubs. */
internal fun extractSharedText(action: String?, sharedText: CharSequence?): String? {
    if (action != Intent.ACTION_SEND) return null
    return sharedText
        ?.toString()
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}
