package com.bamboo.app.data

import android.graphics.Bitmap
import com.bamboo.app.ocr.OcrProcessor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Runs OCR, then persists the page and its recognized lines as a scan. */
class ScanRepository(
    private val ocrProcessor: OcrProcessor,
    private val scanStore: ScanStore,
) {

    suspend fun scan(
        bitmap: Bitmap,
        source: ScanSource,
        onProgress: (Float) -> Unit = {},
    ): ScanSummary {
        onProgress(0.01f)
        val prepared = withContext(Dispatchers.Default) { BitmapLoader.scaleDown(bitmap, MAX_OCR_SIDE) }
        onProgress(0.04f)
        val result = ocrProcessor.recognize(prepared) { fraction ->
            onProgress(0.05f + fraction * 0.85f)
        }
        val summary = scanStore.save(
            bitmap = prepared,
            lines = result.lines.map { it.text }.filter { it.isNotBlank() },
            source = source,
        )
        onProgress(1f)
        return summary
    }

    suspend fun scanFile(
        path: String,
        source: ScanSource,
        onProgress: (Float) -> Unit = {},
    ): ScanSummary {
        return try {
            val bitmap = BitmapLoader.fromFile(path, MAX_OCR_SIDE)
            scan(bitmap, source, onProgress)
        } finally {
            withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
        }
    }

    suspend fun scanText(text: String, source: ScanSource): ScanSummary {
        val lines = text.lineSequence()
            .flatMap { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) emptySequence()
                else trimmed.chunked(MAX_TEXT_LINE).asSequence()
            }
            .take(120)
            .toList()
        return scanStore.save(bitmap = null, lines = lines, source = source)
    }

    private companion object {
        const val MAX_OCR_SIDE = 2200
        const val MAX_TEXT_LINE = 34
    }
}
