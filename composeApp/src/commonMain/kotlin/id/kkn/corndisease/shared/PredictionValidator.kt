package id.kkn.corndisease.shared

import kotlin.math.abs
import kotlin.math.ln

data class PredictionMetrics(
    val top1: Float,
    val top2: Float,
    val margin: Float,
    val entropy: Double,
    val normalizedEntropy: Float,
    val classCount: Int,
)

data class PredictionEvaluation(
    val status: ValidationStatus,
    val metrics: PredictionMetrics?,
    val reasons: List<ValidationReason>,
)

// Both models already produce FLOAT32 softmax. Never rescale damaged probabilities.
internal fun List<DiseaseScore>.isSoftmaxDistribution(): Boolean =
    size >= 2 && all { it.probability.isFinite() && it.probability in 0f..1f } &&
        abs(sumOf { it.probability.toDouble() } - 1.0) <= SOFTMAX_SUM_TOLERANCE

internal fun Prediction.hasValidOutput(): Boolean =
    scores.map { it.disease } == Disease.forPlant(plant) && scores.isSoftmaxDistribution()

// Only persisted results can use the exact three-class order of the old corn model.
internal fun Prediction.isLegacyCorn() = plant == PlantType.JAGUNG &&
    scores.map { it.disease } == listOf(Disease.RUST, Disease.GRAY_LEAF_SPOT, Disease.BLIGHT)

internal fun Prediction.hasValidHistoryScores() =
    hasValidOutput() || (isLegacyCorn() && scores.isSoftmaxDistribution())

class PredictionValidator(private val config: ValidationConfig = ValidationConfig()) {
    fun validate(prediction: Prediction) = evaluate(prediction, prediction.hasValidOutput())

    internal fun validateHistory(prediction: Prediction) = evaluate(prediction, prediction.hasValidHistoryScores())

    private fun evaluate(prediction: Prediction, valid: Boolean): PredictionEvaluation {
        if (!valid) {
            return PredictionEvaluation(ValidationStatus.INVALID, null, listOf(ValidationReason.INVALID_OUTPUT))
        }

        val ranked = prediction.ranked
        val top1 = ranked[0].probability
        val top2 = ranked[1].probability
        val entropy = ranked.sumOf {
            val p = it.probability.toDouble()
            if (p == 0.0) 0.0 else -p * ln(p)
        }
        val metrics = PredictionMetrics(
            top1 = top1,
            top2 = top2,
            margin = top1 - top2,
            entropy = entropy,
            normalizedEntropy = (entropy / ln(ranked.size.toDouble())).coerceIn(0.0, 1.0).toFloat(),
            classCount = ranked.size,
        )
        val policy = config.prediction(prediction.plant)
        val reasons = buildList {
            if (top1 < policy.minimumConfidence) add(ValidationReason.LOW_CONFIDENCE)
            if (metrics.margin < policy.minimumMargin) add(ValidationReason.LOW_MARGIN)
            if (metrics.normalizedEntropy > policy.maximumNormalizedEntropy) add(ValidationReason.HIGH_ENTROPY)
        }
        return when {
            reasons.isNotEmpty() -> PredictionEvaluation(ValidationStatus.UNCERTAIN, metrics, reasons)
            top1 < policy.highConfidence -> PredictionEvaluation(
                ValidationStatus.ACCEPTED_WITH_WARNING, metrics, listOf(ValidationReason.MODERATE_CONFIDENCE),
            )
            else -> PredictionEvaluation(ValidationStatus.ACCEPTED, metrics, emptyList())
        }
    }
}
