package id.kkn.corndisease.shared

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.*

/** Synthetic color and texture patterns, not evidence of botanical identification. */
class HeuristicLeafValidatorTest {
    private val validator = HeuristicLeafValidator()

    private fun image(pixel: (Int, Int) -> Int) =
        ValidationImage(64, 64, IntArray(64 * 64) { pixel(it % 64, it / 64) })

    private fun stripes(first: Int, second: Int) = image { x, _ -> if (x % 8 < 4) first else second }

    // The CPU-only heuristic completes synchronously. This keeps common tests platform-independent.
    private fun inspect(image: ValidationImage, plant: PlantType = PlantType.JAGUNG): LeafValidationResult {
        val evaluate: suspend () -> LeafValidationResult = { validator.validate(image, plant) }
        var output: Result<LeafValidationResult>? = null
        evaluate.startCoroutine(Continuation(EmptyCoroutineContext) { output = it })
        return checkNotNull(output).getOrThrow()
    }

    @Test fun greenAndYellowPatternsPassIndependentlyOfSelectedPlant() {
        val green = inspect(stripes(0x117744, 0x90d444))
        val yellow = inspect(stripes(0xffeb48, 0x968000), PlantType.PADI)
        assertIs<LeafValidationResult.Plausible>(green)
        assertIs<LeafValidationResult.Plausible>(yellow)
        assertEquals(1f, assertNotNull(green.metrics).greenRatio)
        assertEquals(1f, assertNotNull(yellow.metrics).yellowRatio)
        assertNull(green.detectedPlant)
        assertNull(yellow.confidence)
    }

    @Test fun alignedBrownAndReddishBrownTissueNeedsNoGreen() {
        val result = inspect(stripes(0xb64324, 0x753611))
        val metrics = assertNotNull(assertIs<LeafValidationResult.Plausible>(result).metrics)
        assertEquals(0f, metrics.greenRatio)
        assertEquals(1f, metrics.brownRatio)
        assertEquals(1f, metrics.vegetationRatio)
        assertEquals(1f, metrics.alignedEdgeRatio)
        assertTrue(metrics.edgeDensity > 0f)
        assertTrue(metrics.meanGradient > 0f)
    }

    @Test fun greenAndBrownFractionsAreCountedWithoutOverlap() {
        val result = inspect(stripes(0x5aaa33, 0x754522))
        val metrics = assertNotNull(assertIs<LeafValidationResult.Plausible>(result).metrics)
        assertEquals(.5f, metrics.greenRatio)
        assertEquals(.5f, metrics.brownRatio)
        assertEquals(0f, metrics.yellowRatio)
        assertEquals(1f, metrics.vegetationRatio)
    }

    @Test fun lowSaturationAndLowValueDoNotCountAsVegetation() {
        val gray = assertIs<LeafValidationResult.Uncertain>(inspect(stripes(0x777777, 0xf6fff6)))
        assertEquals(1f, assertNotNull(gray.metrics).lowSaturationRatio)
        assertEquals(0f, assertNotNull(gray.metrics).vegetationRatio)
        val darkGreen = inspect(stripes(0x001000, 0x001800))
        assertEquals(0f, assertNotNull(darkGreen.metrics).vegetationRatio)
    }

    @Test fun blueAndMagentaOnlyProduceAdviceDespiteStrongEdges() {
        val result = inspect(stripes(0x2040ff, 0xff55ff))
        val advice = assertIs<LeafValidationResult.Uncertain>(result)
        val metrics = assertNotNull(advice.metrics)
        assertEquals(listOf(ValidationReason.APPEARANCE), advice.reasons)
        assertEquals(0f, metrics.vegetationRatio)
        assertEquals(0f, metrics.centerVegetationRatio)
        assertEquals(1f, metrics.alignedEdgeRatio)
    }

    @Test fun centralRegionCanOffsetDistractingBackground() {
        val result = inspect(image { x, y ->
            if (x in 24..39 && y in 16..47) 0x78cc38 else 0x2040ff
        })
        val metrics = assertNotNull(assertIs<LeafValidationResult.Plausible>(result).metrics)
        assertEquals(.125f, metrics.vegetationRatio)
        assertEquals(.5f, metrics.centerVegetationRatio)
    }

    @Test fun flatColorsReturnFiniteValuesAndAdviceIfTestedDirectly() {
        for (color in listOf(0, 0xffffff, 0x6c9900, 0xaa6622)) {
            val result = assertIs<LeafValidationResult.Uncertain>(inspect(image { _, _ -> color }))
            val metrics = assertNotNull(result.metrics)
            assertEquals(0f, metrics.alignedEdgeRatio)
            assertEquals(0f, metrics.edgeDensity)
            assertEquals(0f, metrics.meanGradient)
        }
    }

    @Test fun heuristicNeverClaimsObjectIdentityOrPlantMismatch() {
        val patterns = listOf(stripes(0xff0000, 0x0000ff), stripes(0x909090, 0xaf6622), stripes(0x117744, 0x90d444))
        for (plant in PlantType.entries) {
            for (pattern in patterns) {
                val result = inspect(pattern, plant)
                assertFalse(result is LeafValidationResult.NonLeaf)
                assertFalse(result is LeafValidationResult.PlantMismatch)
                assertTrue(result is LeafValidationResult.Plausible || result is LeafValidationResult.Uncertain)
            }
        }
    }

    @Test fun invalidBuffersFailWithoutTryingToRecognizeTheObject() {
        val result = inspect(ValidationImage(16, 16, IntArray(1)))
        assertEquals(LeafValidationResult.ValidationFailed(ValidationReason.INVALID_IMAGE), result)
    }
}
