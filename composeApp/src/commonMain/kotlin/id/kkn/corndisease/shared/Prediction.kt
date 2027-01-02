package id.kkn.corndisease.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlin.math.abs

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
    RUST("Common_Rust", "Karat Daun", PlantType.JAGUNG),
    GRAY_LEAF_SPOT("Gray_Leaf_Spot", "Bercak Daun Abu-Abu", PlantType.JAGUNG),
    BLIGHT("Blight", "Hawar Daun", PlantType.JAGUNG),
    CORN_HEALTHY("Healthy", "Daun Sehat", PlantType.JAGUNG, ConditionCategory.HEALTHY),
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
            ?: throw InvalidOutputException()
    }
}

@Serializable
data class DiseaseScore(val disease: Disease, val probability: Float)

// Preserve the previous decoding tolerance for stored records, including partial scores.
private const val LEGACY_SUM_TOLERANCE = 0.01
private val defaultValidator = PredictionValidator()

@Serializable
data class Prediction(val scores: List<DiseaseScore>, val plant: PlantType = PlantType.JAGUNG) {
    init {
        require(scores.isNotEmpty() && scores.map { it.disease }.distinct().size == scores.size)
        require(scores.all { it.disease.plant == plant })
        require(scores.all { it.probability.isFinite() && it.probability in 0f..1f })
        require(abs(scores.sumOf { it.probability.toDouble() } - 1.0) < LEGACY_SUM_TOLERANCE)
    }
    @Transient
    val ranked = scores.sortedByDescending { it.probability }
    val best: DiseaseScore get() = ranked.first()
    internal val defaultStatus: ValidationStatus get() = defaultValidator.validate(this).status
    val lowConfidence: Boolean get() = !defaultStatus.accepted
    val suggestedDisease: Disease? get() = if (lowConfidence) null else best.disease
}

class InvalidOutputException : IllegalArgumentException("Keluaran model tidak valid.")

fun makePrediction(labels: List<String>, output: FloatArray): Prediction {
    if (labels.isEmpty() || output.size != labels.size) throw InvalidOutputException()
    val plant = Disease.fromLabel(labels.first()).plant
    val conditions = Disease.forPlant(plant)
    if (labels != conditions.map { it.modelLabel }) throw InvalidOutputException()
    val scores = conditions.mapIndexed { index, disease -> DiseaseScore(disease, output[index]) }
    if (!scores.isSoftmaxDistribution()) throw InvalidOutputException()
    return Prediction(scores, plant)
}

@Serializable
data class DetectionRecord(
    val id: String,
    val timeText: String,
    val prediction: Prediction,
    val timestampMillis: Long? = null,
    val classId: String? = null,
    val validationStatus: ValidationStatus? = null,
    val appearanceWarning: Boolean = false,
) {
    // Only legacy records need today's thresholds. Preserve the original decision for new scans.
    @Transient
    val displayStatus: ValidationStatus = when {
        validationStatus == null -> defaultValidator.validateHistory(prediction).status
        !prediction.hasValidHistoryScores() -> ValidationStatus.INVALID
        appearanceWarning && validationStatus == ValidationStatus.ACCEPTED -> ValidationStatus.ACCEPTED_WITH_WARNING
        else -> validationStatus
    }
}

interface HistoryRepository {
    suspend fun read(): List<DetectionRecord>
    suspend fun add(record: DetectionRecord): List<DetectionRecord>
    suspend fun deleteAll()
}
