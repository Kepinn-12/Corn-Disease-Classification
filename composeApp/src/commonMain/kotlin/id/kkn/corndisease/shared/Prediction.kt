package id.kkn.corndisease.shared

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
enum class Disease(val modelLabel: String, val title: String, val subtitle: String,
                   val symptoms: String, val actions: List<String>) {
    RUST(
        "karat_daun", "Karat daun", "Common rust",
        "Bintil kecil berwarna cokelat hingga kemerahan pada permukaan daun.",
        listOf("Amati daun lain untuk melihat penyebaran gejala.",
            "Catat perkembangan gejala dan kondisi tanaman.",
            "Konsultasikan hasil pengamatan dengan penyuluh pertanian setempat.")
    ),
    GRAY_LEAF_SPOT(
        "bercak_daun_abu_abu", "Bercak daun abu-abu", "Gray leaf spot",
        "Bercak memanjang berbentuk persegi panjang, sering dibatasi tulang daun.",
        listOf("Periksa bercak pada daun lain dan dokumentasikan perkembangannya.",
            "Evaluasi kelembapan serta sirkulasi udara di pertanaman.",
            "Diskusikan penanganan yang sesuai dengan penyuluh pertanian.")
    ),
    BLIGHT(
        "hawar_daun", "Hawar daun", "Leaf blight",
        "Bercak memanjang yang dapat meluas dan menyebabkan bagian daun mengering.",
        listOf("Periksa apakah bercak meluas ke daun lain.",
            "Dokumentasikan tanaman yang menunjukkan gejala.",
            "Mintalah konfirmasi penyuluh pertanian sebelum menentukan perlakuan.")
    );

    companion object {
        fun fromLabel(label: String): Disease = entries.firstOrNull { it.modelLabel == label }
            ?: error("Label model tidak dikenali: $label")
    }
}

@Serializable
data class DiseaseScore(val disease: Disease, val probability: Float) {
    val percent: Int get() = (probability * 100).roundToInt()
}

@Serializable
data class Prediction(val scores: List<DiseaseScore>) {
    init {
        require(scores.size == Disease.entries.size && scores.map { it.disease }.distinct().size == scores.size)
        require(scores.all { it.probability.isFinite() && it.probability in 0f..1f })
        require(abs(scores.sumOf { it.probability.toDouble() } - 1.0) < 0.01)
    }
    val ranked: List<DiseaseScore> get() = scores.sortedByDescending { it.probability }
    val best: DiseaseScore get() = ranked.first()
    // Product heuristic only; not a calibrated reliability/out-of-distribution test.
    val lowConfidence: Boolean get() = best.probability < 0.60f
}

fun makePrediction(labels: List<String>, output: FloatArray): Prediction {
    require(output.size == labels.size)
    return Prediction(labels.zip(output.toList()).map { (label, value) ->
        DiseaseScore(Disease.fromLabel(label), value)
    })
}

@Serializable
data class DetectionRecord(
    val id: String,
    val timeText: String,
    val prediction: Prediction,
)

interface HistoryRepository {
    suspend fun read(): List<DetectionRecord>
    suspend fun add(record: DetectionRecord): List<DetectionRecord>
    suspend fun deleteAll()
}
