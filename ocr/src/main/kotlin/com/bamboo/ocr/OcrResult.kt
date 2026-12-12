package com.bamboo.ocr

/** Axis-aligned rectangle in source-image pixel coordinates. */
data class OcrBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerY: Float get() = (top + bottom) / 2f
    val centerX: Float get() = (left + right) / 2f
}

data class OcrLine(
    val text: String,
    val confidence: Float,
    val box: OcrBox,
)

data class OcrResult(
    val lines: List<OcrLine>,
    val imageWidth: Int,
    val imageHeight: Int,
) {
    val text: String get() = lines.joinToString("\n") { it.text }
}

data class OcrConfig(
    val detectionMaxSide: Int = 960,
    val detectionThreshold: Float = 0.3f,
    val boxThreshold: Float = 0.45f,
    val unclipRatio: Float = 1.6f,
    val minimumComponentArea: Int = 18,
    val minimumRecognitionConfidence: Float = 0.5f,
    val recognitionHeight: Int = 48,
    val minimumRecognitionWidth: Int = 16,
    val maximumRecognitionWidth: Int = 960,
    val maxLines: Int = 96,
    val threads: Int = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4),
)
