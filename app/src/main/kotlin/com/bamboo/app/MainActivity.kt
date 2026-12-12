package com.bamboo.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bamboo.app.assist.AssistContract
import com.bamboo.app.assist.AssistContract.LensRequest
import com.bamboo.app.assist.AssistContract.OpenScanRequest
import com.bamboo.app.data.AppSettings
import com.bamboo.app.ui.BambooApp
import com.bamboo.app.ui.theme.BambooTheme
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val lensRequests = MutableStateFlow<LensRequest?>(null)
    private val openScanRequests = MutableStateFlow<OpenScanRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        lensRequests.value = readLensRequest(intent)
        openScanRequests.value = readOpenScanRequest(intent)
        val container = (application as BambooApplication).container
        setContent {
            val settings by container.userData.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )
            BambooTheme(themeMode = settings.theme) {
                BambooApp(
                    container = container,
                    lensRequests = lensRequests,
                    openScanRequests = openScanRequests,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        lensRequests.value = readLensRequest(intent)
        openScanRequests.value = readOpenScanRequest(intent)
    }

    private fun readLensRequest(intent: Intent?): LensRequest? {
        if (intent == null) return null
        val imagePath = intent.getStringExtra(AssistContract.EXTRA_LENS_IMAGE)
        val text = intent.getStringExtra(AssistContract.EXTRA_LENS_TEXT)
        if (imagePath == null && text == null) return null
        intent.removeExtra(AssistContract.EXTRA_LENS_IMAGE)
        intent.removeExtra(AssistContract.EXTRA_LENS_TEXT)
        return LensRequest(
            token = UUID.randomUUID().toString(),
            imagePath = imagePath,
            text = text,
        )
    }

    private fun readOpenScanRequest(intent: Intent?): OpenScanRequest? {
        if (intent == null) return null
        val scanId = intent.getStringExtra(AssistContract.EXTRA_OPEN_SCAN_ID) ?: return null
        intent.removeExtra(AssistContract.EXTRA_OPEN_SCAN_ID)
        return OpenScanRequest(
            token = UUID.randomUUID().toString(),
            scanId = scanId,
        )
    }
}
