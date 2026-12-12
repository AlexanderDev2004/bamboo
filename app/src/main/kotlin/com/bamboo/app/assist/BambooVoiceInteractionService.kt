package com.bamboo.app.assist

import android.service.voice.VoiceInteractionService

/**
 * Makes Bamboo selectable as the device's digital assistant so the Assist API can hand it the
 * current screen. The app does not provide a chat or voice assistant UI.
 */
class BambooVoiceInteractionService : VoiceInteractionService()
