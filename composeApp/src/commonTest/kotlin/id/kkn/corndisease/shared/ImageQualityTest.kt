package id.kkn.corndisease.shared

import kotlin.test.*

/** Synthetic patterns only. No claim about plant recognition or field performance. */
class ImageQualityTest {
    private fun pattern(pixel: (Int, Int) -> Int) =
        evaluatePixels(IntArray(64 * 64) { pixel(it % 64, it / 64) }, 64, 64)

    private fun stripes(a: Int, b: Int) = pattern { x, _ -> if (x % 6 < 3) a else b }

    @Test fun blackWhiteAndUniformAreBlocked() {
        listOf(0 to ImageQualityStatus.TOO_DARK, 0xffffff to ImageQualityStatus.TOO_BRIGHT,
            0x558833 to ImageQualityStatus.LOW_INFORMATION).forEach { (color, expected) ->
            val result = pattern { _, _ -> color }
            assertTrue(result.blocked)
            assertEquals(expected, result.status)
        }
        assertTrue(pattern { x, y -> if (x == y) 0x555555 else 0xffffff }.blocked)
    }

    @Test fun emptyAndInvalidSizesCannotBeAnalyzed() {
        assertTrue(evaluatePixels(intArrayOf(), 0, 0).blocked)
        assertEquals(ImageQualityStatus.ERROR, evaluatePixels(IntArray(1), 4, 4).status)
    }

    @Test fun lightingWarningsWithVisibleDetailCanBeConfirmed() {
        val dark = stripes(0x101010, 0x303030)
        val light = stripes(0xdadada, 0xfafafa)
        assertEquals(ImageQualityStatus.TOO_DARK, dark.status)
        assertEquals(ImageQualityStatus.TOO_BRIGHT, light.status)
        assertTrue(dark.needsConfirmation && light.needsConfirmation)
    }

    @Test fun smoothRampHasNoSharpEdges() {
        val blurred = pattern { x, _ -> (32 + 3 * x) * 0x010101 }
        assertEquals(ImageQualityStatus.TOO_BLURRY, blurred.status)
        assertTrue(blurred.needsConfirmation)
    }

    @Test fun greenYellowBrownGrayAndStrawDoNotRequireGreen() {
        for (color in listOf(0x459831, 0xe9c630, 0x9f6732, 0x929292, 0xbca984)) {
            assertEquals(ImageQualityStatus.ACCEPTABLE, stripes(color, 0x392416).status)
        }
        val spots = pattern { x, y -> if ((x * y) % 7 < 2) 0x623920 else 0x659934 }
        assertEquals(ImageQualityStatus.ACCEPTABLE, spots.status)
    }

    @Test fun blueOnlyWarnsAndOtherObjectsCanPass() {
        val warning = stripes(0x2040ff, 0x7099fa)
        assertEquals(ImageQualityStatus.POSSIBLY_UNSUITABLE, warning.status)
        assertTrue(warning.needsConfirmation)
        assertEquals(ImageQualityStatus.ACCEPTABLE, stripes(0xffffff, 0).status)
    }

    @Test fun confirmationDoesNotOverrideBlockedPhotosOrBusyState() {
        val warning = ScanUiState(quality = ImageQualityResult(ImageQualityStatus.POSSIBLY_UNSUITABLE))
        assertFalse(warning.canAnalyze(false))
        assertTrue(warning.canAnalyze(true))
        assertFalse(warning.copy(stage = ScanStage.ANALYZING).canAnalyze(true))
        assertFalse(warning.copy(quality = pattern { _, _ -> 0 }).canAnalyze(true))
        assertFalse(ScanUiState().canAnalyze(true))
    }
}
