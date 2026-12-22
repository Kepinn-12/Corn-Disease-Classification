package id.kkn.corndisease

import android.content.Context
import android.graphics.Bitmap
import id.kkn.corndisease.shared.Disease
import id.kkn.corndisease.shared.Prediction
import id.kkn.corndisease.shared.makePrediction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.floor

/**
 * Runs the original MobileNetV3-Small model offline using the bundled LiteRT runtime.
 * Do not externally normalize: the Keras MobileNetV3 model includes its preprocessing.
 */
internal class LiteRtCornClassifier(private val context: Context) {
    suspend fun classify(bitmap: Bitmap): Prediction = withContext(Dispatchers.Default) {
        val labels = context.assets.open("labels.txt").bufferedReader().use { reader ->
            reader.readLines().map(String::trim).filter(String::isNotEmpty)
        }
        check(labels == Disease.entries.map { it.modelLabel }) { "Urutan label tidak cocok dengan model." }

        val model = context.assets.openFd("corn_disease.tflite").use { asset ->
            FileInputStream(asset.fileDescriptor).channel.use { channel ->
                channel.map(FileChannel.MapMode.READ_ONLY, asset.startOffset, asset.declaredLength)
            }
        }
        val options = Interpreter.Options().apply { setNumThreads(2) }
        Interpreter(model, options).use { interpreter ->
            interpreter.allocateTensors()
            check(interpreter.inputTensorCount == 1 && interpreter.outputTensorCount == 1)
            val inputTensor = interpreter.getInputTensor(0)
            val outputTensor = interpreter.getOutputTensor(0)
            check(inputTensor.shape().contentEquals(intArrayOf(1, SIZE, SIZE, 3)))
            check(inputTensor.dataType() == DataType.FLOAT32)
            check(outputTensor.shape().contentEquals(intArrayOf(1, labels.size)))
            check(outputTensor.dataType() == DataType.FLOAT32)

            val output = Array(1) { FloatArray(labels.size) }
            interpreter.run(rgbFloatBuffer(bitmap), output)
            makePrediction(labels, output[0])
        }
    }

    /**
     * Bilinear sampling with half-pixel centers, matching tf.image.resize.
     * RGB float32 values 0..255; MobileNetV3 handles scaling internally.
     */
    private fun rgbFloatBuffer(bitmap: Bitmap): ByteBuffer {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val input = ByteBuffer.allocateDirect(SIZE * SIZE * 3 * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
        for (y in 0 until SIZE) {
            val py = ((y + .5f) * height / SIZE - .5f).coerceIn(0f, (height - 1).toFloat())
            val y0 = floor(py).toInt()
            val y1 = minOf(y0 + 1, height - 1)
            val fy = py - y0
            for (x in 0 until SIZE) {
                val px = ((x + .5f) * width / SIZE - .5f).coerceIn(0f, (width - 1).toFloat())
                val x0 = floor(px).toInt()
                val x1 = minOf(x0 + 1, width - 1)
                val fx = px - x0
                val p00 = pixels[y0 * width + x0]
                val p01 = pixels[y0 * width + x1]
                val p10 = pixels[y1 * width + x0]
                val p11 = pixels[y1 * width + x1]
                for (shift in RGB_SHIFTS) {
                    val top = ((p00 ushr shift) and 255) * (1f - fx) + ((p01 ushr shift) and 255) * fx
                    val bottom = ((p10 ushr shift) and 255) * (1f - fx) + ((p11 ushr shift) and 255) * fx
                    input.putFloat(top * (1f - fy) + bottom * fy)
                }
            }
        }
        input.rewind()
        return input
    }

    private companion object {
        const val SIZE = 224
        val RGB_SHIFTS = intArrayOf(16, 8, 0)
    }
}
