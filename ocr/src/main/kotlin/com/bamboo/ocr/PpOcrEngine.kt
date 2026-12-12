package com.bamboo.ocr

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OnnxValue
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtException
import ai.onnxruntime.OrtSession
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * PP-OCRv5 mobile detection and recognition, running entirely in this process through ONNX
 * Runtime.
 *
 * The detector is a differentiable-binarization model whose output is a probability map of
 * shrunken text regions. Boxes are expanded with the usual unclip rule, then each crop is
 * resized to a 48px line and decoded with the model's CTC head.
 */
class PpOcrEngine private constructor(
    private val environment: OrtEnvironment,
    private val detector: OrtSession,
    private val recognizer: OrtSession,
    private val charset: OcrCharset,
    private val config: OcrConfig,
) : AutoCloseable {

    private val detectorInput = detector.inputNames.first()
    private val detectorOutput = detector.outputNames.first()
    private val recognizerInput = recognizer.inputNames.first()
    private val recognizerOutput = recognizer.outputNames.first()
    private val lock = Any()

    /**
     * Runs detection and recognition. Returns lines in reading order, with boxes in the
     * coordinate space of [image].
     */
    fun recognize(image: OcrImage, onProgress: ((Float) -> Unit)? = null): OcrResult =
        synchronized(lock) {
            val candidates = detect(image)
            onProgress?.invoke(0.12f)
            val lines = ArrayList<OcrLine>(candidates.size)
            candidates.forEachIndexed { index, box ->
                recognizeBox(image, box)?.let(lines::add)
                onProgress?.invoke(0.12f + 0.88f * (index + 1) / max(1, candidates.size))
            }
            OcrResult(
                lines = lines,
                imageWidth = image.width,
                imageHeight = image.height,
            )
        }

    private fun detect(image: OcrImage): List<OcrBox> {
        val maxSide = max(image.width, image.height)
        val scale = if (maxSide > config.detectionMaxSide) {
            config.detectionMaxSide.toFloat() / maxSide
        } else {
            1f
        }
        val detWidth = roundUpToMultipleOf32(image.width * scale)
        val detHeight = roundUpToMultipleOf32(image.height * scale)
        val resized = image.scaledTo(detWidth, detHeight)
        val input = planarNormalized(
            image = resized,
            means = DETECTION_MEANS,
            deviations = DETECTION_DEVIATIONS,
        )

        val probabilities: FloatArray
        val mapWidth: Int
        val mapHeight: Int
        OnnxTensor.createTensor(
            environment,
            FloatBuffer.wrap(input),
            longArrayOf(1, 3, detHeight.toLong(), detWidth.toLong()),
        ).use { tensor ->
            detector.run(mapOf(detectorInput to tensor)).use { result ->
                val (values, shape) = readTensor(result.get(0))
                mapHeight = shape[shape.size - 2].toInt()
                mapWidth = shape[shape.size - 1].toInt()
                require(values.size == mapWidth * mapHeight) {
                    "Unexpected detector output shape ${shape.contentToString()}"
                }
                probabilities = values
            }
        }

        val components = findComponents(
            probabilities = probabilities,
            width = mapWidth,
            height = mapHeight,
            threshold = config.detectionThreshold,
            minimumArea = config.minimumComponentArea,
        )

        val scaleX = image.width.toFloat() / mapWidth
        val scaleY = image.height.toFloat() / mapHeight
        val boxes = components
            .filter { it.score >= config.boxThreshold }
            .map { component ->
                val distance = unclipDistance(component)
                OcrBox(
                    left = ((component.left - distance) * scaleX).coerceIn(0f, image.width.toFloat()),
                    top = ((component.top - distance) * scaleY).coerceIn(0f, image.height.toFloat()),
                    right = ((component.right + distance) * scaleX).coerceIn(0f, image.width.toFloat()),
                    bottom = ((component.bottom + distance) * scaleY).coerceIn(0f, image.height.toFloat()),
                )
            }
            .filter { it.width >= 3f && it.height >= 3f }

        return readingOrder(boxes).take(config.maxLines)
    }

    private fun recognizeBox(image: OcrImage, box: OcrBox): OcrLine? {
        val pad = 2
        val left = (box.left.toInt() - pad).coerceIn(0, image.width - 1)
        val top = (box.top.toInt() - pad).coerceIn(0, image.height - 1)
        val right = (box.right.toInt() + pad).coerceIn(left + 1, image.width)
        val bottom = (box.bottom.toInt() + pad).coerceIn(top + 1, image.height)
        if (right - left < 4 || bottom - top < 4) return null

        val crop = image.crop(left, top, right, bottom)
        val recHeight = config.recognitionHeight
        val recWidth = (crop.width.toFloat() * recHeight / crop.height)
            .roundToInt()
            .coerceIn(config.minimumRecognitionWidth, config.maximumRecognitionWidth)
        val resized = crop.scaledTo(recWidth, recHeight)
        val input = planarNormalized(
            image = resized,
            means = RECOGNITION_MEANS,
            deviations = RECOGNITION_DEVIATIONS,
        )

        return try {
            OnnxTensor.createTensor(
                environment,
                FloatBuffer.wrap(input),
                longArrayOf(1, 3, recHeight.toLong(), recWidth.toLong()),
            ).use { tensor ->
                recognizer.run(mapOf(recognizerInput to tensor)).use { result ->
                    val (values, shape) = readTensor(result.get(0))
                    val timeSteps = shape[shape.size - 2].toInt()
                    val classes = shape[shape.size - 1].toInt()
                    if (classes != charset.size + 2) {
                        throw IllegalStateException(
                            "Model has $classes classes but the character table has ${charset.size}; " +
                                "the model and charset do not belong together",
                        )
                    }
                    decode(values, timeSteps, classes)?.let { decoded ->
                        OcrLine(
                            text = decoded.text,
                            confidence = decoded.confidence,
                            box = OcrBox(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat()),
                        )
                    }?.takeIf { it.confidence >= config.minimumRecognitionConfidence }
                }
            }
        } catch (error: OrtException) {
            null
        }
    }

    private fun decode(values: FloatArray, timeSteps: Int, classes: Int): Decoded? {
        if (timeSteps <= 0 || classes <= 0) return null
        val text = StringBuilder()
        var previous = 0
        var confidenceSum = 0f
        var emitted = 0
        for (step in 0 until timeSteps) {
            val offset = step * classes
            var bestIndex = 0
            var bestValue = values[offset]
            for (index in 1 until classes) {
                val value = values[offset + index]
                if (value > bestValue) {
                    bestValue = value
                    bestIndex = index
                }
            }
            if (bestIndex != 0 && bestIndex != previous) {
                val character = charset.characterAt(bestIndex)
                if (character != null) {
                    if (!(character == " " && text.lastOrNull() == ' ')) text.append(character)
                    confidenceSum += bestValue
                    emitted++
                }
            }
            previous = bestIndex
        }
        val textValue = text.toString().trim()
        if (textValue.isEmpty() || emitted == 0) return null
        return Decoded(textValue, confidenceSum / emitted)
    }

    override fun close() {
        runCatching { recognizer.close() }
        runCatching { detector.close() }
    }

    private data class Decoded(val text: String, val confidence: Float)

    private data class Component(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val area: Int,
        val score: Float,
    ) {
        val perimeter: Float get() = 2f * ((right - left) + (bottom - top))
        val minimumSide: Float get() = minOf(right - left, bottom - top)
    }

    private fun unclipDistance(component: Component): Float {
        if (component.perimeter <= 0f) return 0f
        val distance = component.area * config.unclipRatio / component.perimeter
        return distance.coerceAtMost(component.minimumSide * 0.6f)
    }

    companion object {
        private val DETECTION_MEANS = floatArrayOf(0.485f, 0.456f, 0.406f)
        private val DETECTION_DEVIATIONS = floatArrayOf(0.229f, 0.224f, 0.225f)
        private val RECOGNITION_MEANS = floatArrayOf(0.5f, 0.5f, 0.5f)
        private val RECOGNITION_DEVIATIONS = floatArrayOf(0.5f, 0.5f, 0.5f)

        fun create(
            detectionModel: ByteArray,
            recognitionModel: ByteArray,
            charsetText: String,
            config: OcrConfig = OcrConfig(),
        ): PpOcrEngine {
            require(detectionModel.isNotEmpty()) { "The detection model is empty" }
            require(recognitionModel.isNotEmpty()) { "The recognition model is empty" }
            val charset = OcrCharset.parse(charsetText)
            val environment = OrtEnvironment.getEnvironment()
            val options = OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                setIntraOpNumThreads(config.threads)
                setInterOpNumThreads(1)
                setMemoryPatternOptimization(true)
            }
            try {
                val detector = environment.createSession(directBuffer(detectionModel), options)
                val recognizer = environment.createSession(directBuffer(recognitionModel), options)
                return PpOcrEngine(environment, detector, recognizer, charset, config)
            } finally {
                options.close()
            }
        }

        private fun directBuffer(bytes: ByteArray): ByteBuffer =
            ByteBuffer.allocateDirect(bytes.size).apply {
                put(bytes)
                rewind()
            }

        private fun roundUpToMultipleOf32(value: Float): Int =
            max(32, ((value / 32f).roundToInt() * 32).coerceAtLeast(32))

        private fun planarNormalized(
            image: OcrImage,
            means: FloatArray,
            deviations: FloatArray,
        ): FloatArray {
            val width = image.width
            val height = image.height
            val planeSize = width * height
            val out = FloatArray(planeSize * 3)
            for (y in 0 until height) {
                val row = y * width
                for (x in 0 until width) {
                    val pixel = image.pixels[row + x]
                    val index = row + x
                    out[index] = (((pixel shr 16) and 0xFF) / 255f - means[0]) / deviations[0]
                    out[planeSize + index] =
                        (((pixel shr 8) and 0xFF) / 255f - means[1]) / deviations[1]
                    out[planeSize * 2 + index] =
                        ((pixel and 0xFF) / 255f - means[2]) / deviations[2]
                }
            }
            return out
        }

        private fun readTensor(value: OnnxValue): Pair<FloatArray, LongArray> {
            val tensor = value as? OnnxTensor
                ?: throw IllegalStateException("Model output was not a tensor")
            val buffer = tensor.floatBuffer
            val values = FloatArray(buffer.remaining())
            buffer.get(values)
            return values to tensor.info.shape
        }

        /**
         * 8-connected components of the probability map. PP-OCR's DB head produces one solid
         * blob per text region, so components map directly to boxes.
         */
        private fun findComponents(
            probabilities: FloatArray,
            width: Int,
            height: Int,
            threshold: Float,
            minimumArea: Int,
        ): List<Component> {
            val visited = BooleanArray(width * height)
            val queue = IntArray(width * height)
            val components = ArrayList<Component>()
            for (start in 0 until width * height) {
                if (visited[start] || probabilities[start] < threshold) continue
                var head = 0
                var tail = 0
                queue[tail++] = start
                visited[start] = true
                var count = 0
                var sum = 0f
                var left = width
                var top = height
                var right = 0
                var bottom = 0
                while (head < tail) {
                    val index = queue[head++]
                    val x = index % width
                    val y = index / width
                    count++
                    sum += probabilities[index]
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                    for (dy in -1..1) {
                        val ny = y + dy
                        if (ny !in 0 until height) continue
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue
                            val nx = x + dx
                            if (nx !in 0 until width) continue
                            val neighbor = ny * width + nx
                            if (!visited[neighbor] && probabilities[neighbor] >= threshold) {
                                visited[neighbor] = true
                                queue[tail++] = neighbor
                            }
                        }
                    }
                }
                if (count >= minimumArea) {
                    components += Component(
                        left = left.toFloat(),
                        top = top.toFloat(),
                        right = right + 1f,
                        bottom = bottom + 1f,
                        area = count,
                        score = sum / count,
                    )
                }
            }
            return components
        }

        /** Sorts boxes top-to-bottom, and left-to-right within a visual line. */
        private fun readingOrder(boxes: List<OcrBox>): List<OcrBox> {
            if (boxes.size <= 1) return boxes
            val heights = boxes.map { it.height }.sorted()
            val medianHeight = heights[heights.size / 2].coerceAtLeast(8f)
            val tolerance = (medianHeight * 0.55f).coerceAtLeast(8f)
            return boxes
                .sortedWith(
                    compareBy(
                        { (it.centerY / tolerance).roundToInt() },
                        { it.left },
                    ),
                )
        }
    }
}
