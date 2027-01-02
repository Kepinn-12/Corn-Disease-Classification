package id.kkn.corndisease.shared

import kotlin.test.*

/** Synthetic inputs exercise image statistics only, never field performance. */
class ImageQualityTest {
    private val validator = ImageQualityValidator()

    private fun image(originalSide: Int = 1024, pixel: (Int, Int) -> Int) =
        ValidationImage(64, 64, IntArray(64 * 64) { pixel(it % 64, it / 64) }, originalSide, originalSide)

    private fun stripes(a: Int, b: Int) = image { x, _ -> if (x % 6 < 3) a else b }

    private fun assertRejected(image: ValidationImage, reason: ValidationReason) {
        val result = validator.validate(image)
        assertEquals(Severity.REJECT, result.severity)
        assertEquals(reason, result.reason)
    }

    @Test fun blackAndWhitePrioritizeLightingOverBlur() {
        assertRejected(image { _, _ -> 0 }, ValidationReason.TOO_DARK)
        assertRejected(image { _, _ -> 0x141414 }, ValidationReason.TOO_DARK)
        assertRejected(image { _, _ -> 0xffffff }, ValidationReason.TOO_BRIGHT)
        assertRejected(image { x, y -> if (x == y) 0x555555 else 0xffffff }, ValidationReason.TOO_BRIGHT)
    }

    @Test fun uniformAndBarelyVaryingSurfacesLackDetail() {
        assertRejected(image { _, _ -> 0x808080 }, ValidationReason.LOW_CONTRAST)
        assertRejected(image { _, _ -> 0x558833 }, ValidationReason.LOW_CONTRAST)
        assertRejected(stripes(0x7f7f7f, 0x848484), ValidationReason.LOW_CONTRAST)
    }

    @Test fun emptyInvalidAndOverflowingSizesCannotBeAnalyzed() {
        for (invalid in listOf(
            ValidationImage(0, 0, intArrayOf()),
            ValidationImage(-1, 2, intArrayOf()),
            ValidationImage(64, 64, IntArray(64)),
            ValidationImage(65536, 65536, intArrayOf()),
            ValidationImage(3, 3, IntArray(9), 0, 40),
        )) {
            assertRejected(invalid, ValidationReason.INVALID_IMAGE)
        }
    }

    @Test fun resolutionUsesOriginalDimensionsEvenWithSmallThumbnail() {
        val sharp: (Int, Int) -> Int = { x, _ -> if (x % 6 < 3) 0x80cc33 else 0x452000 }
        assertRejected(image(223, sharp), ValidationReason.LOW_RESOLUTION)
        val pixels = image(224, sharp).pixels
        assertRejected(ValidationImage(64, 64, pixels, 512, 223), ValidationReason.LOW_RESOLUTION)
        val valid = validator.validate(ValidationImage(64, 64, pixels, 224, 480))
        assertEquals(Severity.PASS, valid.severity)
        val metrics = assertNotNull(valid.metrics)
        assertEquals(224, metrics.originalWidth)
        assertEquals(480, metrics.originalHeight)
        assertEquals(64, metrics.width)
        assertEquals(64, metrics.height)
    }

    @Test fun darkAndOverexposedPhotosCanBeRejectedEvenWithEdges() {
        assertRejected(stripes(0x101010, 0x303030), ValidationReason.TOO_DARK)
        assertRejected(image { x, _ -> if (x % 4 == 0) 0xc0c0c0 else 0xfafafa }, ValidationReason.TOO_BRIGHT)
    }

    @Test fun darkGreenDetailCanPassDespiteLowMeanBrightness() {
        val result = validator.validate(stripes(0x042802, 0x0a4205))
        val metrics = assertNotNull(result.metrics)
        assertTrue(metrics.meanBrightness < 40f)
        assertEquals(0f, metrics.darkPixelRatio)
        assertEquals(Severity.PASS, result.severity)
    }

    @Test fun localizedHighlightsDoNotBlockOtherwiseClearImage() {
        val input = image { x, y ->
            if (x < 8 && y < 8) 0xffffff else if (x % 6 < 3) 0x3a7f16 else 0x78ad60
        }
        val result = validator.validate(input)
        assertEquals(1f / 64, assertNotNull(result.metrics).brightPixelRatio)
        assertEquals(Severity.PASS, result.severity)
    }

    @Test fun sharpCheckerboardDoesNotOverflowVariance() {
        val pixels = IntArray(320 * 320) { if ((it / 320 + it % 320) % 2 == 0) 0 else 0xffffff }
        val result = validator.validate(ValidationImage(320, 320, pixels))
        val metrics = assertNotNull(result.metrics)
        assertEquals(Severity.PASS, result.severity)
        assertNull(result.reason)
        assertEquals(127.5f, metrics.meanBrightness)
        assertEquals(127.5f, metrics.brightnessStdDev)
        assertEquals(1_040_400f, metrics.sharpness)
        assertEquals(.5f, metrics.darkPixelRatio)
        assertEquals(.5f, metrics.brightPixelRatio)
    }

    @Test fun smoothRampAndHeavilySmoothedStripesHaveLowLaplacianVariance() {
        val ramp = image { x, _ -> (32 + 3 * x) * 0x010101 }
        val smooth = image { x, _ -> (126 + 60 * kotlin.math.cos(x * kotlin.math.PI / 16)).toInt() * 0x010101 }
        assertRejected(ramp, ValidationReason.BLURRY)
        assertRejected(smooth, ValidationReason.BLURRY)
        assertEquals(0f, assertNotNull(validator.validate(ramp).metrics).sharpness)
    }

    @Test fun noColorAloneBlocksSharpPhotosAtQualityStage() {
        for (color in listOf(0x459831, 0xe9c630, 0x9f6732, 0x929292, 0xbca984, 0x2040ff)) {
            assertEquals(Severity.PASS, validator.validate(stripes(color, 0x392416)).severity)
        }
        val spots = image { x, y -> if ((x * y) % 7 < 2) 0x623920 else 0x659934 }
        assertEquals(Severity.PASS, validator.validate(spots).severity)
    }
}
