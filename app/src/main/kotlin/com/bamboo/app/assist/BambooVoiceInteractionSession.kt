package com.bamboo.app.assist

import android.app.assist.AssistContent
import android.app.assist.AssistStructure
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import com.bamboo.app.MainActivity
import java.io.File

/**
 * Receives the screen from Android's Assist API. A screenshot is written to the cache and the
 * reading screen is launched; if the system only exposes the view hierarchy, its text is passed
 * along instead. No content is sent anywhere.
 */
class BambooVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {

    private var launched = false

    override fun onCreate() {
        super.onCreate()
        setUiEnabled(false)
    }

    override fun onHandleScreenshot(screenshot: Bitmap?) {
        if (screenshot == null) return
        val directory = File(context.cacheDir, "lens").apply { mkdirs() }
        val file = File(directory, "lens-${System.currentTimeMillis()}.png")
        val saved = runCatching {
            file.outputStream().use { output ->
                screenshot.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        }.getOrDefault(false)
        if (saved) {
            launchLens(imagePath = file.absolutePath, text = null)
        }
    }

    @Deprecated("Deprecated in Android 14")
    override fun onHandleAssist(
        data: Bundle?,
        structure: AssistStructure?,
        content: AssistContent?,
    ) {
        val text = structure?.let(::extractText).orEmpty()
        if (text.isNotBlank()) launchLens(imagePath = null, text = text)
    }

    override fun onHandleAssist(state: AssistState) {
        val text = state?.assistStructure?.let(::extractText).orEmpty()
        if (text.isNotBlank()) launchLens(imagePath = null, text = text)
    }

    private fun launchLens(imagePath: String?, text: String?) {
        if (launched) return
        launched = true
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            imagePath?.let { putExtra(AssistContract.EXTRA_LENS_IMAGE, it) }
            text?.let { putExtra(AssistContract.EXTRA_LENS_TEXT, it.take(MAX_TEXT_CHARACTERS)) }
        }
        runCatching { context.startActivity(intent) }
        hide()
    }

    private fun extractText(structure: AssistStructure): String {
        val builder = StringBuilder()
        val seen = HashSet<String>()
        var visited = 0
        fun visit(node: AssistStructure.ViewNode?) {
            if (node == null || builder.length >= MAX_TEXT_CHARACTERS || visited > MAX_NODES) return
            visited++
            listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                .map(String::trim)
                .filter(String::isNotEmpty)
                .forEach { value ->
                    if (seen.add(value)) {
                        if (builder.isNotEmpty()) builder.append('\n')
                        builder.append(value)
                    }
                }
            for (index in 0 until node.childCount) {
                visit(node.getChildAt(index))
            }
        }
        for (index in 0 until structure.windowNodeCount) {
            visit(structure.getWindowNodeAt(index).rootViewNode)
        }
        return builder.toString()
    }

    private companion object {
        const val MAX_NODES = 600
        const val MAX_TEXT_CHARACTERS = 6000
    }
}

class BambooVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession =
        BambooVoiceInteractionSession(this)
}
