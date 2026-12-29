package com.group02.mobile.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Log
import com.group02.mobile.data.model.Detection
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import java.io.BufferedReader
import java.io.FileInputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.max
import kotlin.math.min

class YoloDetector(private val context: Context) {

    companion object {
        private const val TAG = "YoloDetector"
        private const val MODEL_NAME = "yolov8s-oiv7_float32.tflite"
        private const val LABELS_NAME = "oiv7_labels.txt"
        private const val INPUT_SIZE = 640
        private const val NUM_CLASSES = 601
        private const val NUM_ELEMENTS = 8400
        private const val CONFIDENCE_THRESHOLD = 0.35f
        private const val IOU_THRESHOLD = 0.45f
        private const val MAX_DETECTIONS = 10
        private const val MIN_BOX_SIDE = 0.015f
    }

    private data class LetterboxTransform(
        val padLeft: Float,
        val padTop: Float,
        val newWidth: Float,
        val newHeight: Float
    )

    private var interpreter: Interpreter? = null
    private var gpuDelegate: GpuDelegate? = null
    private var initAttempted = false

    @Volatile
    var isGpuActive: Boolean = false
        private set

    // Pre-allocated reusable buffers to eliminate per-frame GC / native allocation overhead
    private val inputBuffer: ByteBuffer =
        ByteBuffer.allocateDirect(1 * INPUT_SIZE * INPUT_SIZE * 3 * 4).apply {
            order(ByteOrder.nativeOrder())
        }
    private val outputBuffer: Array<Array<FloatArray>> =
        Array(1) { Array(4 + NUM_CLASSES) { FloatArray(NUM_ELEMENTS) } }
    private val intValues = IntArray(INPUT_SIZE * INPUT_SIZE)
    private val letterboxBitmap: Bitmap =
        Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888)
    private val letterboxCanvas = Canvas(letterboxBitmap)
    private val letterboxPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val dstRect = RectF()
    private val bestScores = FloatArray(NUM_ELEMENTS)
    private val bestClasses = IntArray(NUM_ELEMENTS)

    private val labels: List<String> by lazy { loadLabels() }

    /**
     * Must be called on the dedicated single detector thread so GpuDelegate stays thread-affine.
     */
    private fun ensureInitialized() {
        if (initAttempted) return
        initAttempted = true

        val modelFile = try {
            loadModelFile(MODEL_NAME)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load model $MODEL_NAME: ${e.message}", e)
            return
        }

        // Try GPU acceleration first (use default GpuDelegate() to stay independent of Options API)
        try {
            val compatList = CompatibilityList()
            if (compatList.isDelegateSupportedOnThisDevice) {
                val delegate = GpuDelegate()
                val gpuOptions = Interpreter.Options().apply {
                    addDelegate(delegate)
                }
                interpreter = Interpreter(modelFile, gpuOptions)
                gpuDelegate = delegate
                isGpuActive = true
                Log.d(TAG, "Initialized with GPU delegate")
                return
            }
        } catch (t: Throwable) {
            Log.w(TAG, "GPU delegate unavailable, falling back to XNNPACK CPU: ${t.message}")
            runCatching { gpuDelegate?.close() }
            gpuDelegate = null
        }

        // Fallback: multi-threaded CPU with XNNPACK SIMD optimization
        try {
            val cpuThreads = Runtime.getRuntime().availableProcessors().coerceIn(4, 6)
            val cpuOptions = Interpreter.Options().apply {
                useXNNPACK = true
                numThreads = cpuThreads
            }
            interpreter = Interpreter(modelFile, cpuOptions)
            isGpuActive = false
            Log.d(TAG, "Initialized with XNNPACK CPU ($cpuThreads threads)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TFLite interpreter: ${e.message}", e)
        }
    }

    private fun loadLabels(): List<String> {
        return try {
            BufferedReader(InputStreamReader(context.assets.open(LABELS_NAME))).use { reader ->
                reader.readLines().filter { it.isNotBlank() }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load labels: ${e.message}", e)
            emptyList()
        }
    }

    private fun loadModelFile(modelName: String): MappedByteBuffer {
        val fd = context.assets.openFd(modelName)
        return FileInputStream(fd.fileDescriptor).use { inputStream ->
            inputStream.channel.map(
                FileChannel.MapMode.READ_ONLY,
                fd.startOffset,
                fd.declaredLength
            )
        }
    }

    @Synchronized
    fun detect(bitmap: Bitmap): List<Detection> {
        ensureInitialized()
        val interp = interpreter ?: return emptyList()
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return emptyList()

        val transform = letterboxIntoBuffer(bitmap)
        inputBuffer.rewind()

        try {
            interp.run(inputBuffer, outputBuffer)
        } catch (e: Exception) {
            Log.e(TAG, "Inference failed: ${e.message}", e)
            return emptyList()
        }

        return postProcess(outputBuffer[0], transform)
    }

    private fun letterboxIntoBuffer(bitmap: Bitmap): LetterboxTransform {
        val scale = min(
            INPUT_SIZE.toFloat() / bitmap.width.toFloat(),
            INPUT_SIZE.toFloat() / bitmap.height.toFloat()
        )
        val newWidth = bitmap.width * scale
        val newHeight = bitmap.height * scale
        val padLeft = (INPUT_SIZE - newWidth) / 2f
        val padTop = (INPUT_SIZE - newHeight) / 2f

        letterboxCanvas.drawColor(Color.rgb(114, 114, 114))
        dstRect.set(padLeft, padTop, padLeft + newWidth, padTop + newHeight)
        letterboxCanvas.drawBitmap(bitmap, null, dstRect, letterboxPaint)

        letterboxBitmap.getPixels(intValues, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
        inputBuffer.rewind()
        val inv255 = 1.0f / 255.0f
        for (v in intValues) {
            inputBuffer.putFloat(((v shr 16) and 0xFF) * inv255) // R
            inputBuffer.putFloat(((v shr 8) and 0xFF) * inv255)  // G
            inputBuffer.putFloat((v and 0xFF) * inv255)          // B
        }

        return LetterboxTransform(
            padLeft = padLeft,
            padTop = padTop,
            newWidth = max(1f, newWidth),
            newHeight = max(1f, newHeight)
        )
    }

    private fun postProcess(
        output: Array<FloatArray>,
        transform: LetterboxTransform
    ): List<Detection> {
        // Row-major scan across [class][anchor] for much better CPU cache locality
        bestScores.fill(0f)
        bestClasses.fill(-1)

        for (c in 0 until NUM_CLASSES) {
            val row = output[4 + c]
            for (i in 0 until NUM_ELEMENTS) {
                val score = row[i]
                if (score > bestScores[i]) {
                    bestScores[i] = score
                    bestClasses[i] = c
                }
            }
        }

        val cxRow = output[0]
        val cyRow = output[1]
        val wRow = output[2]
        val hRow = output[3]
        val candidates = ArrayList<Detection>(32)

        for (i in 0 until NUM_ELEMENTS) {
            val conf = bestScores[i]
            if (conf < CONFIDENCE_THRESHOLD) continue
            val classId = bestClasses[i]
            if (classId < 0) continue

            val rawCx = cxRow[i]
            val rawCy = cyRow[i]
            val rawW = wRow[i]
            val rawH = hRow[i]
            val isNormalized = max(max(rawCx, rawCy), max(rawW, rawH)) <= 2f
            val scaleFactor = if (isNormalized) INPUT_SIZE.toFloat() else 1f

            val cxPx = rawCx * scaleFactor
            val cyPx = rawCy * scaleFactor
            val wPx = rawW * scaleFactor
            val hPx = rawH * scaleFactor

            // Un-pad from 640x640 letterbox back to original image normalized coordinates [0..1]
            val lx1 = cxPx - wPx / 2f
            val ly1 = cyPx - hPx / 2f
            val lx2 = cxPx + wPx / 2f
            val ly2 = cyPx + hPx / 2f

            val x1 = ((lx1 - transform.padLeft) / transform.newWidth).coerceIn(0f, 1f)
            val y1 = ((ly1 - transform.padTop) / transform.newHeight).coerceIn(0f, 1f)
            val x2 = ((lx2 - transform.padLeft) / transform.newWidth).coerceIn(0f, 1f)
            val y2 = ((ly2 - transform.padTop) / transform.newHeight).coerceIn(0f, 1f)

            if (x2 - x1 < MIN_BOX_SIDE || y2 - y1 < MIN_BOX_SIDE) continue

            val labelName = labels.getOrElse(classId) { "Vật thể $classId" }
            candidates.add(Detection(labelName, conf, x1, y1, x2, y2))
        }

        return applyNMS(candidates)
    }

    private fun applyNMS(detections: MutableList<Detection>): List<Detection> {
        if (detections.isEmpty()) return emptyList()
        detections.sortByDescending { it.confidence }
        val result = ArrayList<Detection>(MAX_DETECTIONS)

        while (detections.isNotEmpty() && result.size < MAX_DETECTIONS) {
            val best = detections.removeAt(0)
            result.add(best)
            val iter = detections.iterator()
            while (iter.hasNext()) {
                val other = iter.next()
                if (iou(best, other) > IOU_THRESHOLD) {
                    iter.remove()
                }
            }
        }
        return result
    }

    private fun iou(a: Detection, b: Detection): Float {
        val interX1 = max(a.x1, b.x1)
        val interY1 = max(a.y1, b.y1)
        val interX2 = min(a.x2, b.x2)
        val interY2 = min(a.y2, b.y2)

        val interW = (interX2 - interX1).coerceAtLeast(0f)
        val interH = (interY2 - interY1).coerceAtLeast(0f)
        val interArea = interW * interH
        if (interArea <= 0f) return 0f

        val aArea = (a.x2 - a.x1) * (a.y2 - a.y1)
        val bArea = (b.x2 - b.x1) * (b.y2 - b.y1)
        val union = aArea + bArea - interArea
        return if (union <= 0f) 0f else interArea / union
    }

    @Synchronized
    fun close() {
        runCatching { interpreter?.close() }
        interpreter = null
        runCatching { gpuDelegate?.close() }
        gpuDelegate = null
        initAttempted = false
    }
}
