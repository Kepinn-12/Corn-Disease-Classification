package id.kkn.corndisease

import id.kkn.corndisease.shared.Disease
import id.kkn.corndisease.shared.PlantType
import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class AssetContractTest {
    private val assets = File("src/androidMain/assets")

    @Test fun packagedLabelOrderMatchesBothRegistries() {
        for ((folder, plant) in listOf("corn" to PlantType.JAGUNG, "rice" to PlantType.PADI)) {
            val labels = assets.resolve("$folder/labels.txt").readLines()
                .map { it.removePrefix("\uFEFF").trim() }.filter { it.isNotEmpty() }
            assertEquals(Disease.forPlant(plant).map { it.modelLabel }, labels)
        }
    }

    @Test fun originalModelsAndRicePreprocessingContract() {
        fun hash(path: String) = MessageDigest.getInstance("SHA-256")
            .digest(assets.resolve(path).readBytes()).joinToString("") { "%02x".format(it) }
        assertEquals("90a5d2ac119bc2feaaa47459eca8ae7d179f54dff24a204b695cdb008289d85f",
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
