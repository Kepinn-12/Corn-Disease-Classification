package id.kkn.corndisease.shared

import kotlin.math.ln
import kotlin.test.*
import kotlinx.serialization.json.Json

class PredictionValidatorTest {
    private val corn = Disease.forPlant(PlantType.JAGUNG).map { it.modelLabel }
    private val rice = Disease.forPlant(PlantType.PADI).map { it.modelLabel }
    private val validator = PredictionValidator()

    private fun evaluate(vararg scores: Float) = validator.validate(makePrediction(corn, scores))

    @Test fun concentratedCornOutputIsAcceptedAndRankedWithoutModifyingScores() {
        val scores = floatArrayOf(.95f, .03f, .02f, 0f)
        val prediction = makePrediction(corn, scores)
        val result = validator.validate(prediction)
        assertEquals(ValidationStatus.ACCEPTED, result.status)
        assertTrue(result.reasons.isEmpty())
        with(assertNotNull(result.metrics)) {
            assertEquals(4, classCount)
            assertEquals(.95f, top1)
            assertEquals(.03f, top2)
            assertEquals(.92f, margin, 1e-6f)
            assertEquals(.23216583, entropy, 1e-6)
            assertEquals((.23216583 / ln(4.0)).toFloat(), normalizedEntropy, 1e-6f)
        }
        assertEquals(scores.toList(), prediction.scores.map { it.probability })
        assertEquals(result, evaluate(.02f, .95f, .03f, 0f))
    }

    @Test fun moderateConfidenceIsNotAnUnqualifiedDiagnosis() {
        val result = evaluate(.80f, .15f, .05f, 0f)
        assertEquals(ValidationStatus.ACCEPTED_WITH_WARNING, result.status)
        assertEquals(listOf(ValidationReason.MODERATE_CONFIDENCE), result.reasons)
        assertEquals(.65f, assertNotNull(result.metrics).margin, 1e-6f)
    }

    @Test fun lowConfidenceCloseAndUniformScoresAreUncertain() {
        val close = evaluate(.43f, .40f, .10f, .07f)
        assertEquals(ValidationStatus.UNCERTAIN, close.status)
        assertEquals(.03f, assertNotNull(close.metrics).margin, 1e-6f)
        assertEquals(
            listOf(ValidationReason.LOW_CONFIDENCE, ValidationReason.LOW_MARGIN, ValidationReason.HIGH_ENTROPY),
            close.reasons,
        )
        val uniform = evaluate(.25f, .25f, .25f, .25f)
        assertEquals(ValidationStatus.UNCERTAIN, uniform.status)
        assertTrue(assertNotNull(uniform.metrics).normalizedEntropy > .999f)
    }

    @Test fun zeroTermsDoNotProduceInvalidEntropy() {
        val result = evaluate(1f, 0f, 0f, 0f)
        assertEquals(ValidationStatus.ACCEPTED, result.status)
        with(assertNotNull(result.metrics)) {
            assertEquals(0f, top2)
            assertEquals(1f, margin)
            assertEquals(0.0, entropy)
            assertEquals(0f, normalizedEntropy)
        }
    }

    @Test fun riceUsesAllTenTermsForEntropyAndRetainsTies() {
        val strong = validator.validate(makePrediction(rice, FloatArray(10) { if (it == 0) .91f else .01f }))
        assertEquals(ValidationStatus.ACCEPTED, strong.status)
        with(assertNotNull(strong.metrics)) {
            assertEquals(10, classCount)
            assertEquals(.91f, top1)
            assertEquals(.01f, top2)
            assertEquals(.90f, margin, 1e-6f)
            assertEquals(.50028804, entropy, 1e-6)
            assertEquals(.21727233f, normalizedEntropy, 1e-6f)
        }
        val flat = validator.validate(makePrediction(rice, FloatArray(10) { .10f }))
        assertEquals(ValidationStatus.UNCERTAIN, flat.status)
        with(assertNotNull(flat.metrics)) {
            assertEquals(0f, margin)
            assertEquals(ln(10.0), entropy, 1e-6)
            assertEquals(1f, normalizedEntropy, 1e-6f)
        }
    }

    @Test fun bothConfidenceThresholdsAreInclusive() {
        fun status(top: Float) = evaluate(top, 1f - top, 0f, 0f).status
        assertEquals(ValidationStatus.UNCERTAIN, status(.6999f))
        assertEquals(ValidationStatus.ACCEPTED_WITH_WARNING, status(.70f))
        assertEquals(ValidationStatus.ACCEPTED_WITH_WARNING, status(.7001f))
        assertEquals(ValidationStatus.ACCEPTED_WITH_WARNING, status(.8499f))
        assertEquals(ValidationStatus.ACCEPTED, status(.85f))
        assertEquals(ValidationStatus.ACCEPTED, status(.8501f))
    }

    @Test fun marginThresholdIndependentlyRejectsOnlyBelowTheBoundary() {
        val config = PredictionValidationConfig(
            minimumConfidence = .5f, highConfidence = .5f, minimumMargin = .15f, maximumNormalizedEntropy = 1f,
        )
        val custom = PredictionValidator(ValidationConfig(corn = config))
        fun check(second: Float) = custom.validate(makePrediction(corn, floatArrayOf(.55f, second, .45f - second, 0f)))
        val close = check(.4001f)
        assertEquals(ValidationStatus.UNCERTAIN, close.status)
        assertEquals(listOf(ValidationReason.LOW_MARGIN), close.reasons)
        assertEquals(.15f, assertNotNull(check(.40f).metrics).margin)
        assertEquals(ValidationStatus.ACCEPTED, check(.40f).status)
        assertEquals(ValidationStatus.ACCEPTED, check(.3999f).status)
    }

    @Test fun entropyThresholdIndependentlyRejectsOnlyAboveTheBoundary() {
        val prediction = makePrediction(corn, floatArrayOf(.9f, .06f, .04f, 0f))
        val entropy = assertNotNull(validator.validate(prediction).metrics).normalizedEntropy
        fun check(limit: Float) = PredictionValidator(
            ValidationConfig(corn = PredictionValidationConfig(maximumNormalizedEntropy = limit)),
        ).validate(prediction)
        val above = check(entropy - .0001f)
        assertEquals(ValidationStatus.UNCERTAIN, above.status)
        assertEquals(listOf(ValidationReason.HIGH_ENTROPY), above.reasons)
        assertEquals(ValidationStatus.ACCEPTED, check(entropy).status)
        assertEquals(ValidationStatus.ACCEPTED, check(entropy + .0001f).status)
    }

    @Test fun riceAndCornCanBeTunedIndependently() {
        val custom = PredictionValidator(ValidationConfig(rice = PredictionValidationConfig(highConfidence = .95f)))
        assertEquals(
            ValidationStatus.ACCEPTED_WITH_WARNING,
            custom.validate(makePrediction(rice, FloatArray(10) { if (it == 9) .91f else .01f })).status,
        )
        assertEquals(ValidationStatus.ACCEPTED, custom.validate(makePrediction(corn, floatArrayOf(.91f, .09f, 0f, 0f))).status)
    }

    @Test fun malformedModelOutputsThrowSpecificFailureWithoutRescaling() {
        for (scores in listOf(
            floatArrayOf(), floatArrayOf(.8f, .2f),
            floatArrayOf(Float.NaN, .5f, .5f, 0f), floatArrayOf(1f, Float.POSITIVE_INFINITY, 0f, 0f),
            floatArrayOf(-.01f, .51f, .5f, 0f), floatArrayOf(1.01f, 0f, 0f, 0f), floatArrayOf(.5f, .2f, .299f, 0f),
        )) {
            assertFailsWith<InvalidOutputException> { makePrediction(corn, scores) }
        }
        val scores = floatArrayOf(.5f, .2f, .300001f, 0f)
        assertEquals(scores.toList(), makePrediction(corn, scores).scores.map { it.probability })
    }

    @Test fun legacyPartialOrImpreciseHistoryRemainsReadableWithoutDiagnosing() {
        val full = makePrediction(corn, floatArrayOf(.9f, .05f, .05f, 0f))
        for (old in listOf(
            Prediction(listOf(DiseaseScore(Disease.BLIGHT, 1f))),
            Prediction(full.scores.reversed()),
            Prediction(full.scores.dropLast(1) + DiseaseScore(Disease.CORN_HEALTHY, .001f)),
        )) {
            val result = validator.validate(old)
            assertEquals(ValidationStatus.INVALID, result.status)
            assertEquals(listOf(ValidationReason.INVALID_OUTPUT), result.reasons)
            assertNull(result.metrics)
            assertNull(old.suggestedDisease)
            val record = DetectionRecord("1", "now", old, validationStatus = ValidationStatus.ACCEPTED)
            assertEquals(ValidationStatus.INVALID, record.displayStatus)
        }
    }

    @Test fun historyPreservesModerateAndOverriddenWarningsAcrossSerialization() {
        val prediction = makePrediction(corn, floatArrayOf(.95f, .03f, .02f, 0f))
        for (appearance in listOf(true, false)) {
            val record = DetectionRecord(
                "1", "now", prediction, validationStatus = ValidationStatus.ACCEPTED_WITH_WARNING,
                appearanceWarning = appearance,
            )
            val encoded = Json.encodeToString(DetectionRecord.serializer(), record)
            val restored = Json.decodeFromString(DetectionRecord.serializer(), encoded)
            assertEquals(record, restored)
            assertEquals(ValidationStatus.ACCEPTED_WITH_WARNING, restored.displayStatus)
            assertFalse("displayStatus" in encoded)
        }
    }
}
