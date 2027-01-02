package id.kkn.corndisease.shared

import kotlinx.serialization.Serializable

// Experimental defaults. Recalibrate sharpness and Sobel thresholds when maxSide changes.
data class ImageQualityConfig(
    val maxSide: Int = 320,
    val minOriginalSide: Int = 224,
    val darkPixel: Int = 20,
    val brightPixel: Int = 245,
    val darkMean: Float = 40f,
    val brightMean: Float = 220f,
    val minDarkRatio: Float = .50f,
    val minBrightRatio: Float = .60f,
    val minContrast: Float = 5f,
    val lowDetailVariance: Float = 40f,
    val minSharpness: Float = 12f,
)

data class LeafAppearanceConfig(
    val brownStart: Float = 5f,
    val yellowStart: Float = 40f,
    val greenStart: Float = 72f,
    val greenEnd: Float = 165f,
    val minSaturation: Float = .18f,
    val minValue: Float = .12f,
    val minVegetation: Float = .18f,
    val minCenterVegetation: Float = .30f,
    val dominantBrown: Float = .75f,
    val edgeThreshold: Float = 80f,
    val minEdgeDensity: Float = .01f,
    val minAlignedEdges: Float = .35f,
)

const val SOFTMAX_SUM_TOLERANCE = 1e-5

data class PredictionValidationConfig(
    val minimumConfidence: Float = .70f,
    val highConfidence: Float = .85f,
    val minimumMargin: Float = .15f,
    val maximumNormalizedEntropy: Float = .75f,
) {
    init {
        require(minimumConfidence in 0f..highConfidence && highConfidence in 0f..1f)
        require(minimumMargin in 0f..1f && maximumNormalizedEntropy in 0f..1f)
    }
}

data class ValidationConfig(
    val quality: ImageQualityConfig = ImageQualityConfig(),
    val appearance: LeafAppearanceConfig = LeafAppearanceConfig(),
    val corn: PredictionValidationConfig = PredictionValidationConfig(),
    val rice: PredictionValidationConfig = PredictionValidationConfig(),
) {
    fun prediction(plant: PlantType) = when (plant) {
        PlantType.JAGUNG -> corn
        PlantType.PADI -> rice
    }
}

enum class Severity { PASS, WARNING, REJECT }

@Serializable
enum class ValidationStatus {
    ACCEPTED, ACCEPTED_WITH_WARNING, UNCERTAIN, INVALID;

    val accepted get() = this == ACCEPTED || this == ACCEPTED_WITH_WARNING
}

enum class ValidationReason {
    INVALID_IMAGE, LOW_RESOLUTION, TOO_DARK, TOO_BRIGHT, LOW_CONTRAST, BLURRY,
    APPEARANCE, NON_LEAF, PLANT_MISMATCH, VALIDATION_FAILED,
    LOW_CONFIDENCE, LOW_MARGIN, HIGH_ENTROPY, MODERATE_CONFIDENCE,
    INVALID_OUTPUT, ANALYSIS_FAILED, INSUFFICIENT_MEMORY,
}
