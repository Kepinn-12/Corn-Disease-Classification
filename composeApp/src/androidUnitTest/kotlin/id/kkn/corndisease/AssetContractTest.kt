package id.kkn.corndisease

import id.kkn.corndisease.shared.Disease
import id.kkn.corndisease.shared.PlantType
import java.io.File
import java.nio.ByteOrder
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class AssetContractTest {
    private val assets = File("src/androidMain/assets")

    @Test fun modelSelectionAndSharedRgbInput() {
        assertEquals("corn/corn_disease.tflite", PlantType.JAGUNG.modelPath)
        assertEquals("rice/model.tflite", PlantType.PADI.modelPath)
        val buffer = rgbFloatBuffer(intArrayOf(0xffff8000.toInt(), 0xff0000ff.toInt()), 2, 1)
        assertEquals(ByteOrder.nativeOrder(), buffer.order())
        assertEquals(0, buffer.position())
        val input = buffer.asFloatBuffer()
        assertEquals(224 * 224 * 3, input.remaining())
        assertEquals(listOf(255f, 128f, 0f), List(3) { input[it] })
        assertEquals(listOf(0f, 0f, 255f), List(3) { input[input.limit() - 3 + it] })
        assertEquals(255f * 111f / 224f, input[112 * 3], .0001f)
    }

    @Test fun packagedLabelOrderMatchesBothRegistries() {
        for ((folder, plant) in listOf("corn" to PlantType.JAGUNG, "rice" to PlantType.PADI)) {
            val labels = assets.resolve("$folder/labels.txt").readLines()
                .map { it.removePrefix("\uFEFF").trim() }.filter { it.isNotEmpty() }
            assertEquals(Disease.forPlant(plant).map { it.modelLabel }, labels)
        }
    }

    @Test fun bundledModelsAndRicePreprocessingContract() {
        fun hash(path: String) = MessageDigest.getInstance("SHA-256")
            .digest(assets.resolve(path).readBytes()).joinToString("") { "%02x".format(it) }
        assertEquals("619c50e3fe976dc1ee6c8ff5d88c4df07fdc65d56372c56800d1662d1bc00d41",
            hash("corn/corn_disease.tflite"))
        val riceHash = hash("rice/model.tflite")
        assertEquals("2c2915d50a2b9e20a0a8e0d43c66739d4a85e2d2192ad6799558977aefd3e7b4", riceHash)
        val meta = Json.parseToJsonElement(assets.resolve("rice/metadata.json").readText()).jsonObject
        fun list(key: String) = meta.getValue(key).jsonArray.map { it.jsonPrimitive.content }
        assertEquals(Disease.forPlant(PlantType.PADI).map { it.modelLabel }, list("labels"))
        assertEquals(listOf("1", "224", "224", "3"), list("input_shape"))
        assertEquals(listOf("1", "10"), list("output_shape"))
        assertEquals(listOf("0", "255"), list("range"))
        mapOf("sha256" to riceHash, "dtype" to "float32", "color" to "RGB", "resize" to "stretch_bilinear",
            "normalization" to "internal", "output" to "softmax").forEach { (key, value) ->
            assertEquals(value, meta.getValue(key).jsonPrimitive.content)
        }
    }
}
