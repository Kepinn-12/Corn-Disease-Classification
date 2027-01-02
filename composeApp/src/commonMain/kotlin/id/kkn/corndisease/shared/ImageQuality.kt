package id.kkn.corndisease.shared

import kotlin.math.sqrt

/** Read-only, oriented thumbnail for validation. The dimensions from the decoder precede sampling. */
class ValidationImage(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
    val originalWidth: Int = width,
    val originalHeight: Int = height,
) {
    internal val hasValidBuffer get() = width > 0 && height > 0 &&
        originalWidth > 0 && originalHeight > 0 && width.toLong() * height == pixels.size.toLong()

    // Reuse one luminance plane for both Laplacian and Sobel. The alpha channel is ignored.
    internal val luminance by lazy {
        IntArray(pixels.size) { index ->
            val pixel = pixels[index]
            val r = (pixel ushr 16) and 255
            val g = (pixel ushr 8) and 255
            val b = pixel and 255
            (299 * r + 587 * g + 114 * b + 500) / 1000
        }
    }
}

data class ImageQualityMetrics(
    val originalWidth: Int,
    val originalHeight: Int,
    val width: Int,
    val height: Int,
    val meanBrightness: Float,
    val brightnessStdDev: Float,
    val sharpness: Float,
    val darkPixelRatio: Float,
    val brightPixelRatio: Float,
)

data class ImageQualityResult(
    val metrics: ImageQualityMetrics?,
    val severity: Severity,
    val reason: ValidationReason? = null,
)

class ImageQualityValidator(private val config: ImageQualityConfig = ImageQualityConfig()) {
    fun validate(image: ValidationImage): ImageQualityResult {
        if (!image.hasValidBuffer) {
            return ImageQualityResult(null, Severity.REJECT, ValidationReason.INVALID_IMAGE)
        }
        val lowResolution = minOf(image.originalWidth, image.originalHeight) < config.minOriginalSide
        if (image.width < 3 || image.height < 3) {
            val reason = if (lowResolution) ValidationReason.LOW_RESOLUTION else ValidationReason.INVALID_IMAGE
            return ImageQualityResult(null, Severity.REJECT, reason)
        }

        val metrics = measure(image)
        // The order selects one actionable message, even for uniform black or white frames.
        val reason = with(metrics) {
            when {
                lowResolution -> ValidationReason.LOW_RESOLUTION
                meanBrightness < config.darkMean && darkPixelRatio >= config.minDarkRatio ->
                    ValidationReason.TOO_DARK
                meanBrightness > config.brightMean && brightPixelRatio >= config.minBrightRatio ->
                    ValidationReason.TOO_BRIGHT
                brightnessStdDev < config.minContrast && sharpness < config.lowDetailVariance ->
                    ValidationReason.LOW_CONTRAST
                sharpness < config.minSharpness -> ValidationReason.BLURRY
                else -> null
            }
        }
        return ImageQualityResult(metrics, if (reason == null) Severity.PASS else Severity.REJECT, reason)
    }

    private fun measure(image: ValidationImage): ImageQualityMetrics {
        val width = image.width
        val height = image.height
        val luma = image.luminance
        var dark = 0
        var bright = 0
        var sum = 0.0
        var squares = 0.0
        for (y in luma) {
            if (y <= config.darkPixel) dark++
            if (y >= config.brightPixel) bright++
            sum += y
            squares += y * y
        }

        var responseSum = 0.0
        var responseSquares = 0.0
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val i = y * width + x
                // Individual responses stay in -1020..1020. Accumulation requires a wider type.
                val laplacian = luma[i - 1] + luma[i + 1] + luma[i - width] + luma[i + width] - 4 * luma[i]
                responseSum += laplacian
                responseSquares += laplacian * laplacian
            }
        }
        val count = luma.size.toDouble()
        val mean = sum / count
        val interior = (width - 2).toDouble() * (height - 2)
        val responseMean = responseSum / interior
        return ImageQualityMetrics(
            originalWidth = image.originalWidth, originalHeight = image.originalHeight,
            width = width, height = height,
            meanBrightness = mean.toFloat(),
            brightnessStdDev = sqrt((squares / count - mean * mean).coerceAtLeast(0.0)).toFloat(),
            sharpness = (responseSquares / interior - responseMean * responseMean).coerceAtLeast(0.0).toFloat(),
            darkPixelRatio = (dark / count).toFloat(),
            brightPixelRatio = (bright / count).toFloat(),
        )
    }
}
