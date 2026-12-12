package com.bamboo.app.assist

import android.content.Intent
import android.speech.RecognitionService

/**
 * Required companion recognition service for a voice interaction service. Bamboo has no voice
 * input of its own; the screen lens is the feature exposed through the Assist API.
 */
class BambooRecognitionService : RecognitionService() {
    override fun onStartListening(intent: Intent?, listener: Callback?) = Unit
    override fun onStopListening(listener: Callback?) = Unit
    override fun onCancel(listener: Callback?) = Unit
}
