package com.bamboo.app.ocr

import android.content.Context
import android.graphics.Bitmap
import com.bamboo.ocr.OcrConfig
import com.bamboo.ocr.OcrImage
import com.bamboo.ocr.OcrResult
import com.bamboo.ocr.PpOcrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Owns the PP-OCRv5 sessions for the process and converts Android bitmaps to the JVM image type. */
class OcrProcessor(private val context: Context) {

    private val appContext = context.applicationContext
    private val engineMutex = Mutex()

    @Volatile
    private var engine: PpOcrEngine? = null

    suspend fun recognize(bitmap: Bitmap, onProgress: (Float) -> Unit = {}): OcrResult =
        withContext(Dispatchers.Default) {
            val activeEngine = engineMutex.withLock {
                engine ?: createEngine().also { engine = it }
            }
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            activeEngine.recognize(
                image = OcrImage.ofArgb(bitmap.width, bitmap.height, pixels),
                onProgress = onProgress,
            )
        }

    private fun createEngine(): PpOcrEngine {
        val detection = appContext.assets.open("ocr/det.onnx").use { it.readBytes() }
        val recognition = appContext.assets.open("ocr/rec.onnx").use { it.readBytes() }
        val charset = appContext.assets.open("ocr/charset.txt").use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        }
        return PpOcrEngine.create(
            detectionModel = detection,
            recognitionModel = recognition,
            charsetText = charset,
            config = OcrConfig(
                threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4),
            ),
        )
    }
}
