package com.bamboo.ocr

/**
 * An immutable RGB image in row-major ARGB_8888 layout.
 *
 * The OCR module deliberately knows nothing about Android so it can be tested on the JVM and
 * reused by any caller that can hand over pixels.
 */
class OcrImage private constructor(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
) {
    init {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
        require(pixels.size == width * height) {
            "Expected ${width * height} pixels, got ${pixels.size}"
        }
    }

    fun pixel(x: Int, y: Int): Int = pixels[y * width + x]

    /**
     * Crops to [left, top, right, bottom), clamped to the image. The result always contains at
     * least one pixel.
     */
    fun crop(left: Int, top: Int, right: Int, bottom: Int): OcrImage {
        val l = left.coerceIn(0, width - 1)
        val t = top.coerceIn(0, height - 1)
        val r = right.coerceIn(l + 1, width)
        val b = bottom.coerceIn(t + 1, height)
        val out = IntArray((r - l) * (b - t))
        for (y in t until b) {
            pixels.copyInto(out, (y - t) * (r - l), y * width + l, y * width + r)
        }
        return OcrImage(r - l, b - t, out)
    }

    /** Bilinear resize. Good enough for both detection downscaling and recognition crops. */
    fun scaledTo(targetWidth: Int, targetHeight: Int): OcrImage {
        require(targetWidth > 0 && targetHeight > 0)
        if (targetWidth == width && targetHeight == height) return this
        val out = IntArray(targetWidth * targetHeight)
        val xScale = width.toFloat() / targetWidth
        val yScale = height.toFloat() / targetHeight
        for (y in 0 until targetHeight) {
            val sourceY = ((y + 0.5f) * yScale - 0.5f).coerceIn(0f, height - 1f)
            val y0 = sourceY.toInt()
            val y1 = (y0 + 1).coerceAtMost(height - 1)
            val fy = sourceY - y0
            val row0 = y0 * width
            val row1 = y1 * width
            for (x in 0 until targetWidth) {
                val sourceX = ((x + 0.5f) * xScale - 0.5f).coerceIn(0f, width - 1f)
                val x0 = sourceX.toInt()
                val x1 = (x0 + 1).coerceAtMost(width - 1)
                val fx = sourceX - x0
                out[y * targetWidth + x] = blend(
                    blend(pixels[row0 + x0], pixels[row0 + x1], fx),
                    blend(pixels[row1 + x0], pixels[row1 + x1], fx),
                    fy,
                )
            }
        }
        return OcrImage(targetWidth, targetHeight, out)
    }

    companion object {
        fun ofArgb(width: Int, height: Int, pixels: IntArray): OcrImage = OcrImage(width, height, pixels)

        fun solid(width: Int, height: Int, color: Int = 0xFFFFFFFF.toInt()): OcrImage =
            OcrImage(width, height, IntArray(width * height) { color })

        private fun blend(a: Int, b: Int, fraction: Float): Int {
            val inv = 1f - fraction
            val r = (((a shr 16) and 0xFF) * inv + ((b shr 16) and 0xFF) * fraction).toInt()
            val g = (((a shr 8) and 0xFF) * inv + ((b shr 8) and 0xFF) * fraction).toInt()
            val bl = ((a and 0xFF) * inv + (b and 0xFF) * fraction).toInt()
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
        }
    }
}
