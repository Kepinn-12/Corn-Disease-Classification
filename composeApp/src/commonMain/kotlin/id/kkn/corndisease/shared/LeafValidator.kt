package id.kkn.corndisease.shared

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

fun interface LeafValidator {
    suspend fun validate(image: ValidationImage, selectedPlant: PlantType): LeafValidationResult
}

sealed interface LeafValidationResult {
    val metrics: LeafAppearanceMetrics? get() = null

    // Only a future object classifier can supply detectedPlant or confidence.
    data class Plausible(
        override val metrics: LeafAppearanceMetrics? = null,
        val detectedPlant: PlantType? = null,
        val confidence: Float? = null,
    ) : LeafValidationResult

    data class Uncertain(
        override val metrics: LeafAppearanceMetrics?,
        val reasons: List<ValidationReason>,
    ) : LeafValidationResult

    data class ValidationFailed(val reason: ValidationReason) : LeafValidationResult
    data class NonLeaf(val confidence: Float) : LeafValidationResult
    data class PlantMismatch(
        val selectedPlant: PlantType,
        val detectedPlant: PlantType,
        val confidence: Float,
    ) : LeafValidationResult
}

data class LeafAppearanceMetrics(
    val greenRatio: Float,
    val yellowRatio: Float,
    val brownRatio: Float,
    val vegetationRatio: Float,
    val centerVegetationRatio: Float,
    val lowSaturationRatio: Float,
    val edgeDensity: Float,
    val meanGradient: Float,
    val alignedEdgeRatio: Float,
)

/** Advisory only. Both crops can show dry, yellow or brown tissue, including close-ups without veins. */
class HeuristicLeafValidator(
    private val config: LeafAppearanceConfig = LeafAppearanceConfig(),
) : LeafValidator {
    override suspend fun validate(image: ValidationImage, selectedPlant: PlantType): LeafValidationResult {
        if (!image.hasValidBuffer || image.width < 3 || image.height < 3) {
            return LeafValidationResult.ValidationFailed(ValidationReason.INVALID_IMAGE)
        }
        val metrics = measure(image)
        val littleColor = metrics.vegetationRatio < config.minVegetation &&
            metrics.centerVegetationRatio < config.minCenterVegetation
        val fewEdges = metrics.edgeDensity < config.minEdgeDensity
        val weakAlignment = metrics.alignedEdgeRatio < config.minAlignedEdges
        val ambiguousBrown = metrics.brownRatio >= config.dominantBrown && (fewEdges || weakAlignment)
        return if (littleColor || (fewEdges && weakAlignment) || ambiguousBrown) {
            LeafValidationResult.Uncertain(metrics, listOf(ValidationReason.APPEARANCE))
        } else {
            LeafValidationResult.Plausible(metrics)
        }
    }

    private fun measure(image: ValidationImage): LeafAppearanceMetrics {
        val width = image.width
        val height = image.height
        val insetX = width / 4
        val insetY = height / 4
        var green = 0
        var yellow = 0
        var brown = 0
        var centerVegetation = 0
        var lowSaturation = 0

        for (y in 0 until height) {
            for (x in 0 until width) {
                val rgb = image.pixels[y * width + x]
                val r = (rgb ushr 16) and 255
                val g = (rgb ushr 8) and 255
                val b = rgb and 255
                val max = maxOf(r, g, b)
                val delta = max - minOf(r, g, b)
                val saturation = if (max == 0) 0f else delta.toFloat() / max
                if (saturation < config.minSaturation) lowSaturation++
                if (delta == 0 || saturation < config.minSaturation || max / 255f < config.minValue) continue
                val sector = when (max) {
                    r -> (g - b).toFloat() / delta
                    g -> 2f + (b - r).toFloat() / delta
                    else -> 4f + (r - g).toFloat() / delta
                }
                val hue = 60f * (if (sector < 0f) sector + 6f else sector)
                when {
                    hue < config.brownStart || hue > config.greenEnd -> continue
                    hue < config.yellowStart -> brown++
                    hue < config.greenStart -> yellow++
                    else -> green++
                }
                if (x >= insetX && x < width - insetX && y >= insetY && y < height - insetY) {
                    centerVegetation++
                }
            }
        }

        val texture = sobel(image)
        val count = image.pixels.size.toFloat()
        val centerCount = (width - 2 * insetX) * (height - 2 * insetY)
        return LeafAppearanceMetrics(
            greenRatio = green / count,
            yellowRatio = yellow / count,
            brownRatio = brown / count,
            vegetationRatio = (green + yellow + brown) / count,
            centerVegetationRatio = centerVegetation.toFloat() / centerCount,
            lowSaturationRatio = lowSaturation / count,
            edgeDensity = texture.edgeDensity,
            meanGradient = texture.meanGradient,
            alignedEdgeRatio = texture.alignedEdgeRatio,
        )
    }

    private data class Texture(val edgeDensity: Float, val meanGradient: Float, val alignedEdgeRatio: Float)

    private fun sobel(image: ValidationImage): Texture {
        val directions = IntArray(8)
        val gray = image.luminance
        val w = image.width
        var edges = 0
        var gradientSum = 0.0
        for (y in 1 until image.height - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val diagonal = gray[i + w + 1] - gray[i - w - 1]
                val other = gray[i - w + 1] - gray[i + w - 1]
                val gx = diagonal + other + 2 * (gray[i + 1] - gray[i - 1])
                val gy = diagonal - other + 2 * (gray[i + w] - gray[i - w])
                val magnitude = sqrt((gx * gx + gy * gy).toDouble())
                gradientSum += magnitude
                if (magnitude >= config.edgeThreshold) {
                    edges++
                    // Opposing gradients along a vein contribute to the same orientation.
                    val radians = atan2(gy.toDouble(), gx.toDouble())
                    val bin = ((radians + PI) * directions.size / PI).roundToInt() % directions.size
                    directions[bin]++
                }
            }
        }
        val interior = (w - 2).toDouble() * (image.height - 2)
        return Texture(
            edgeDensity = (edges / interior).toFloat(),
            meanGradient = (gradientSum / interior).toFloat(),
            alignedEdgeRatio = if (edges == 0) 0f else directions.max().toFloat() / edges,
        )
    }
}
