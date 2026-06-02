package com.group02.mobile.utils

import android.content.Context
import android.graphics.Bitmap
import com.group02.mobile.data.model.Detection
import org.tensorflow.lite.Interpreter
import java.io.BufferedReader
import java.io.FileInputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class YoloDetector(private val context: Context) {

    private var interpreter: Interpreter? = null
    private val INPUT_SIZE = 640

    // OIV7 có 601 class → output shape [1, 605, 8400] (4 bbox + 601)
    private val NUM_CLASSES = 601
    private val NUM_ELEMENTS = 8400
    private val CONFIDENCE_THRESHOLD = 0.4f
    private val IOU_THRESHOLD = 0.5f

    private val labels: List<String> by lazy { loadLabels() }

    init {
        try {
            val modelFile = loadModelFile("yolov8s-oiv7_float32.tflite")
            val options = Interpreter.Options().apply { numThreads = 4 }
            interpreter = Interpreter(modelFile, options)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadLabels(): List<String> {
        return try {
            val reader = BufferedReader(InputStreamReader(context.assets.open("oiv7_labels.txt")))
            reader.readLines().filter { it.isNotBlank() }.also { reader.close() }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun loadModelFile(modelName: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, fileDescriptor.startOffset, fileDescriptor.declaredLength)
    }

    @Synchronized
    fun detect(bitmap: Bitmap): List<Detection> {
        if (interpreter == null) return emptyList()

        val resizedBitmap = letterbox(bitmap)
        val inputBuffer = convertBitmapToByteBuffer(resizedBitmap)
        inputBuffer.rewind() // Make sure buffer is read from the beginning

        // OIV7: output [1, 605, 8400]
        val output = Array(1) { Array(4 + NUM_CLASSES) { FloatArray(NUM_ELEMENTS) } }

        try {
            interpreter?.run(inputBuffer, output)
        } catch (e: Exception) {
            e.printStackTrace()
            return emptyList()
        }

        return postProcess(output[0])
    }

    private fun postProcess(output: Array<FloatArray>): List<Detection> {
        val candidates = mutableListOf<Detection>()

        for (i in 0 until NUM_ELEMENTS) {
            // Tìm class có confidence cao nhất
            var maxConf = 0f
            var maxClassId = -1
            for (j in 4 until (4 + NUM_CLASSES)) {
                val conf = output[j][i]
                if (conf > maxConf) {
                    maxConf = conf
                    maxClassId = j - 4
                }
            }

            if (maxConf < CONFIDENCE_THRESHOLD) continue

            // YOLOv8 bbox: cx, cy, w, h (đã được model chuẩn hóa sẵn về 0..1)
            val cx = output[0][i]
            val cy = output[1][i]
            val w  = output[2][i]
            val h  = output[3][i]

            val x1 = (cx - w / 2f).coerceIn(0f, 1f)
            val y1 = (cy - h / 2f).coerceIn(0f, 1f)
            val x2 = (cx + w / 2f).coerceIn(0f, 1f)
            val y2 = (cy + h / 2f).coerceIn(0f, 1f)

            val labelName = labels.getOrElse(maxClassId) { "Class $maxClassId" }
            candidates.add(Detection(labelName, maxConf, x1, y1, x2, y2))
        }

        // Non-Maximum Suppression
        return applyNMS(candidates)
    }

    private fun applyNMS(detections: List<Detection>): List<Detection> {
        val sorted = detections.sortedByDescending { it.confidence }.toMutableList()
        val result = mutableListOf<Detection>()

        while (sorted.isNotEmpty()) {
            val best = sorted.removeAt(0)
            result.add(best)
            sorted.removeAll { iou(best, it) > IOU_THRESHOLD }
        }

        return result.take(10) // Trả về tối đa 10 detection
    }

    private fun iou(a: Detection, b: Detection): Float {
        val interX1 = maxOf(a.x1, b.x1)
        val interY1 = maxOf(a.y1, b.y1)
        val interX2 = minOf(a.x2, b.x2)
        val interY2 = minOf(a.y2, b.y2)

        val interW = (interX2 - interX1).coerceAtLeast(0f)
        val interH = (interY2 - interY1).coerceAtLeast(0f)
        val interArea = interW * interH

        val aArea = (a.x2 - a.x1) * (a.y2 - a.y1)
        val bArea = (b.x2 - b.x1) * (b.y2 - b.y1)

        return if (aArea + bArea - interArea <= 0f) 0f
        else interArea / (aArea + bArea - interArea)
    }

    private fun letterbox(bitmap: Bitmap): Bitmap {
        val scale = minOf(INPUT_SIZE.toFloat() / bitmap.width, INPUT_SIZE.toFloat() / bitmap.height)
        val newWidth = (bitmap.width * scale).toInt()
        val newHeight = (bitmap.height * scale).toInt()

        val resizedBitmap = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
        val paddedBitmap = Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888)

        val canvas = android.graphics.Canvas(paddedBitmap)
        // YOLO thường pad bằng màu xám (114, 114, 114)
        canvas.drawColor(android.graphics.Color.rgb(114, 114, 114))

        val left = (INPUT_SIZE - newWidth) / 2f
        val top = (INPUT_SIZE - newHeight) / 2f
        canvas.drawBitmap(resizedBitmap, left, top, null)

        return paddedBitmap
    }

    private fun convertBitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val byteBuffer = ByteBuffer.allocateDirect(1 * INPUT_SIZE * INPUT_SIZE * 3 * 4)
        byteBuffer.order(ByteOrder.nativeOrder())
        val intValues = IntArray(INPUT_SIZE * INPUT_SIZE)
        bitmap.getPixels(intValues, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        var pixel = 0
        for (i in 0 until INPUT_SIZE) {
            for (j in 0 until INPUT_SIZE) {
                val v = intValues[pixel++]
                byteBuffer.putFloat(((v shr 16) and 0xFF) / 255.0f) // R
                byteBuffer.putFloat(((v shr 8)  and 0xFF) / 255.0f) // G
                byteBuffer.putFloat((v and 0xFF)           / 255.0f) // B
            }
        }
        return byteBuffer
    }
}
