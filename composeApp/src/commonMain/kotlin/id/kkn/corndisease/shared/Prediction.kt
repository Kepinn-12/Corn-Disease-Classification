package id.kkn.corndisease.shared

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ConditionCategory(val title: String) {
    DISEASE("Penyakit"), PEST("Hama"), HEALTHY("Sehat")
}

// Enum names are part of the persisted history format. Declaration order follows assets.
@Serializable
enum class Disease(
    val modelLabel: String,
    val title: String,
    val plant: PlantType,
    val category: ConditionCategory = ConditionCategory.DISEASE,
) {
    RUST("karat_daun", "Karat Daun", PlantType.JAGUNG),
    GRAY_LEAF_SPOT("bercak_daun_abu_abu", "Bercak Daun Abu-Abu", PlantType.JAGUNG),
    BLIGHT("hawar_daun", "Hawar Daun", PlantType.JAGUNG),
    RICE_BACTERIAL("rice_bacterial_leaf_blight", "Hawar Daun Bakteri", PlantType.PADI),
    RICE_BROWN("rice_brown_spot", "Bercak Cokelat", PlantType.PADI),
    RICE_HEALTHY("rice_healthy", "Padi Sehat", PlantType.PADI, ConditionCategory.HEALTHY),
    RICE_LEAF_BLAST("rice_leaf_blast", "Blas Daun", PlantType.PADI),
    RICE_SCALD("rice_leaf_scald", "Lepuh Daun", PlantType.PADI),
    RICE_NARROW("rice_narrow_brown_spot", "Bercak Cokelat Sempit", PlantType.PADI),
    RICE_NECK_BLAST("rice_neck_blast", "Blas Leher Malai", PlantType.PADI),
    RICE_HISPA("rice_hispa", "Serangan Hama Hispa", PlantType.PADI, ConditionCategory.PEST),
    RICE_SHEATH("rice_sheath_blight", "Hawar Pelepah", PlantType.PADI),
    RICE_TUNGRO("rice_tungro", "Tungro", PlantType.PADI);

    companion object {
        fun forPlant(plant: PlantType) = entries.filter { it.plant == plant }

        fun fromLabel(label: String): Disease = entries.firstOrNull { it.modelLabel == label }
            ?: error("Label model tidak dikenali: $label")
    }
}

@Serializable
data class DiseaseScore(val disease: Disease, val probability: Float) {
    val percent: Int get() = (probability * 100).roundToInt()
}

@Serializable
data class Prediction(val scores: List<DiseaseScore>, val plant: PlantType = PlantType.JAGUNG) {
    init {
        require(scores.isNotEmpty() && scores.map { it.disease }.distinct().size == scores.size)
        require(scores.all { it.disease.plant == plant })
        require(scores.all { it.probability.isFinite() && it.probability in 0f..1f })
        require(abs(scores.sumOf { it.probability.toDouble() } - 1.0) < 0.01)
    }
    @kotlinx.serialization.Transient
    val ranked = scores.sortedByDescending { it.probability }
    val best: DiseaseScore get() = ranked.first()
    val lowConfidence: Boolean get() = ConfidencePolicy.isUncertain(plant, ranked)
    val suggestedDisease: Disease? get() = if (lowConfidence) null else best.disease
}

// Display heuristics only. Raw scores and their order are never changed.
private object ConfidencePolicy {
    const val CORN_MIN = .60f
    const val RICE_MIN_MARGIN = .05f
    const val RICE_UNIFORM_MULTIPLIER = 2f

    fun isUncertain(plant: PlantType, ranked: List<DiseaseScore>): Boolean {
        val first = ranked.first().probability
        return when (plant) {
            PlantType.JAGUNG -> first < CORN_MIN
            PlantType.PADI -> ranked.size < 2 ||
                first <= RICE_UNIFORM_MULTIPLIER / ranked.size ||
                first - ranked[1].probability < RICE_MIN_MARGIN
        }
    }
}

fun makePrediction(labels: List<String>, output: FloatArray): Prediction {
    require(labels.isNotEmpty() && output.size == labels.size)
    val plant = Disease.fromLabel(labels.first()).plant
    val conditions = Disease.forPlant(plant)
    require(labels == conditions.map { it.modelLabel }) { "Urutan label model tidak cocok." }
    return Prediction(conditions.mapIndexed { index, disease -> DiseaseScore(disease, output[index]) }, plant)
}

@Serializable
data class DetectionRecord(
    val id: String,
    val timeText: String,
    val prediction: Prediction,
    val timestampMillis: Long? = null,
    val classId: String? = null,
)

interface HistoryRepository {
    suspend fun read(): List<DetectionRecord>
    suspend fun add(record: DetectionRecord): List<DetectionRecord>
    suspend fun deleteAll()
}
