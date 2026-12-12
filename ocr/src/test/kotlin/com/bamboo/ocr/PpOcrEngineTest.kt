package com.bamboo.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class PpOcrEngineTest {

    @Test
    fun charsetMapsBlankCharactersAndSpace() {
        val charset = OcrCharset.parse("甲\n乙\r\n")
        assertEquals(2, charset.size)
        assertNull(charset.characterAt(0))
        assertEquals("甲", charset.characterAt(1))
        assertEquals("乙", charset.characterAt(2))
        assertEquals(" ", charset.characterAt(3))
        assertNull(charset.characterAt(4))
    }

    @Test
    fun readsRenderedChinesePage() {
        val assets = repositoryFile("app/src/main/assets/ocr")
        assumeTrue("OCR models are not present", File(assets, "det.onnx").isFile)
        val resources = File("src/test/resources")
        val engine = PpOcrEngine.create(
            detectionModel = File(assets, "det.onnx").readBytes(),
            recognitionModel = File(assets, "rec.onnx").readBytes(),
            charsetText = File(assets, "charset.txt").readText(),
        )
        try {
            val image = loadImage(File(resources, "chinese-page.png"))
            val result = engine.recognize(image)
            val lines = result.lines.map { it.text }
            assertTrue("Recognized lines: $lines", lines.any { it.contains("春眠不觉晓") })
            assertTrue("Recognized lines: $lines", lines.any { it.contains("处处闻啼鸟") })
            assertTrue("Recognized lines: $lines", lines.any { it.contains("你好，世界") })
            result.lines.forEach { line ->
                assertTrue(line.confidence > 0.5f)
                assertTrue(line.box.width > 0f && line.box.height > 0f)
            }
        } finally {
            engine.close()
        }
    }

    @Test
    fun blankPageHasNoLines() {
        val assets = repositoryFile("app/src/main/assets/ocr")
        assumeTrue("OCR models are not present", File(assets, "det.onnx").isFile)
        val engine = PpOcrEngine.create(
            detectionModel = File(assets, "det.onnx").readBytes(),
            recognitionModel = File(assets, "rec.onnx").readBytes(),
            charsetText = File(assets, "charset.txt").readText(),
        )
        try {
            val result = engine.recognize(OcrImage.solid(1200, 800))
            assertTrue(result.lines.isEmpty())
        } finally {
            engine.close()
        }
    }

    private fun repositoryFile(path: String): File {
        var current = File(".").absoluteFile
        repeat(4) {
            val candidate = File(current, path)
            if (candidate.exists()) return candidate
            current = current.parentFile ?: return@repeat
        }
        return File(path)
    }

    private fun loadImage(file: File): OcrImage {
        val buffered = ImageIO.read(file)
        requireNotNull(buffered) { "Could not read ${file.path}" }
        val rgb = BufferedImage(buffered.width, buffered.height, BufferedImage.TYPE_INT_ARGB)
        val graphics = rgb.createGraphics()
        graphics.drawImage(buffered, 0, 0, null)
        graphics.dispose()
        val pixels = IntArray(buffered.width * buffered.height)
        rgb.getRGB(0, 0, buffered.width, buffered.height, pixels, 0, buffered.width)
        return OcrImage.ofArgb(buffered.width, buffered.height, pixels)
    }
}
