package id.kkn.corndisease

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.util.Log
import id.kkn.corndisease.shared.Disease
import id.kkn.corndisease.shared.PlantType
import id.kkn.corndisease.shared.Prediction
import id.kkn.corndisease.shared.makePrediction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.security.MessageDigest
import org.json.JSONObject
import kotlin.math.floor

/**
 * Runs the selected model offline using the bundled LiteRT runtime.
 * Do not externally normalize: both models include preprocessing.
 */
internal class LiteRtCornClassifier(private val context: Context) {
    private val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private var interpreter: Interpreter? = null
    private var loadedPlant: PlantType? = null
    private var labels: List<String> = emptyList()

    suspend fun classify(bitmap: Bitmap, plant: PlantType): Prediction = withContext(Dispatchers.Default) {
        synchronized(this@LiteRtCornClassifier) {
            ensureActive()
            if (loadedPlant != plant) load(plant)
            ensureActive()
            val output = Array(1) { FloatArray(labels.size) }
            val input = rgbFloatBuffer(bitmap)
            checkNotNull(interpreter).run(input, output)
            val prediction = makePrediction(labels, output[0])
            if (debug && plant == PlantType.JAGUNG) {
                val values = input.duplicate().order(input.order()).apply { rewind() }.asFloatBuffer()
                var min = Float.POSITIVE_INFINITY
                var max = Float.NEGATIVE_INFINITY
                while (values.hasRemaining()) {
                    val value = values.get()
                    min = minOf(min, value)
                    max = maxOf(max, value)
                }
                val scores = labels.zip(output[0].asList()).joinToString { (label, score) -> "$label=$score" }
                val winner = prediction.best.disease.modelLabel
                Log.d("CornInference", "plant=$plant inputMin=$min inputMax=$max scores=[$scores] index=${labels.indexOf(winner)} label=$winner")
            }
            prediction
        }
    }

    private fun load(plant: PlantType) {
        interpreter?.close()
        interpreter = null
        loadedPlant = null
        val modelPath = plant.modelPath
        val prefix = modelPath.substringBefore('/')
        val newLabels = context.assets.open("$prefix/labels.txt").bufferedReader(Charsets.UTF_8).use { reader ->
            reader.readLines().map { it.trim().removePrefix("\uFEFF").trim() }.filter { it.isNotEmpty() }
        }
        val expected = Disease.forPlant(plant).map { it.modelLabel }
        check(newLabels == expected) { "Urutan label $prefix tidak cocok." }
        if (plant == PlantType.PADI) validateRiceMetadata(newLabels, modelPath)
        val model = context.assets.openFd(modelPath).use { asset ->
            FileInputStream(asset.fileDescriptor).channel.use { channel ->
                channel.map(FileChannel.MapMode.READ_ONLY, asset.startOffset, asset.declaredLength)
            }
        }
        val candidate = Interpreter(model, Interpreter.Options().apply { setNumThreads(2) })
        try {
            candidate.allocateTensors()
            check(candidate.inputTensorCount == 1 && candidate.outputTensorCount == 1)
            val input = candidate.getInputTensor(0)
            val output = candidate.getOutputTensor(0)
            check(input.shape().contentEquals(intArrayOf(1, SIZE, SIZE, 3)) && input.dataType() == DataType.FLOAT32) { "Tensor masukan $prefix tidak sesuai." }
            check(output.shape().contentEquals(intArrayOf(1, newLabels.size)) && output.dataType() == DataType.FLOAT32) { "Tensor keluaran $prefix tidak sesuai." }
            if (debug && plant == PlantType.JAGUNG) {
                Log.d("CornInference", "plant=$plant asset=$modelPath " +
                    "input=${input.shape().contentToString()}/${input.dataType()} " +
                    "output=${output.shape().contentToString()}/${output.dataType()}")
            }
            labels = newLabels
            interpreter = candidate
            loadedPlant = plant
        } catch (e: Throwable) {
            candidate.close()
            throw e
        }
    }

    private fun validateRiceMetadata(labels: List<String>, modelPath: String) {
        val metadata = context.assets.open("rice/metadata.json").bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        fun numbers(key: String): List<Int> = metadata.getJSONArray(key).let { a -> (0 until a.length()).map { a.getInt(it) } }
        val listed = metadata.getJSONArray("labels").let { a -> (0 until a.length()).map { a.getString(it) } }
        check(metadata.getString("plant_id") == "rice" && listed == labels)
        check(numbers("input_shape") == listOf(1, 224, 224, 3) && numbers("output_shape") == listOf(1, labels.size))
        check(metadata.getString("dtype") == "float32" && metadata.getString("color") == "RGB")
        check(numbers("range") == listOf(0, 255) && metadata.getString("resize") == "stretch_bilinear")
        check(metadata.getString("normalization") == "internal" && metadata.getString("output") == "softmax")
        if (metadata.has("sha256")) {
            val digest = MessageDigest.getInstance("SHA-256")
            context.assets.open(modelPath).use { stream ->
                val buffer = ByteArray(65536)
                while (true) { val n = stream.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
            check(actual.equals(metadata.getString("sha256"), ignoreCase = true)) { "Checksum model padi tidak cocok." }
        }
    }

    @Synchronized fun close() {
        interpreter?.close()
        interpreter = null
        loadedPlant = null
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
        return rgbFloatBuffer(pixels, width, height)
    }
}

internal val PlantType.modelPath get() = when (this) {
    PlantType.JAGUNG -> "corn/corn_disease.tflite"
    PlantType.PADI -> "rice/model.tflite"
}

internal fun rgbFloatBuffer(pixels: IntArray, width: Int, height: Int): ByteBuffer {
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

private const val SIZE = 224
private val RGB_SHIFTS = intArrayOf(16, 8, 0)
