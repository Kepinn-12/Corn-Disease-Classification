package id.kkn.corndisease.shared

import kotlin.test.*
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

class PredictionTest {
    private val labels = listOf("Common_Rust", "Gray_Leaf_Spot", "Blight", "Healthy")

    @Test fun preservesModelLabelOrderAndRanks() {
        val prediction = makePrediction(labels, floatArrayOf(.10f, .15f, .75f, 0f))
        assertEquals(Disease.BLIGHT, prediction.best.disease)
        assertEquals(.75f, prediction.best.probability)
        assertFalse(prediction.lowConfidence)
    }

    @Test fun suggestsDiseaseForFollowUpOnlyAtOrAboveThreshold() {
        val uncertain = makePrediction(labels, floatArrayOf(.599f, .201f, .20f, 0f))
        assertTrue(uncertain.lowConfidence)
        assertNull(uncertain.suggestedDisease)

        val formerThreshold = makePrediction(labels, floatArrayOf(.60f, .20f, .20f, 0f))
        assertNull(formerThreshold.suggestedDisease)
        val accepted = makePrediction(labels, floatArrayOf(.70f, .15f, .15f, 0f))
        assertFalse(accepted.lowConfidence)
        assertEquals(Disease.RUST, accepted.suggestedDisease)
    }

    @Test fun rejectsUnexpectedLabel() {
        assertFails { makePrediction(labels.dropLast(1) + "healthy", floatArrayOf(.2f,.4f,.4f, 0f)) }
    }

    @Test fun rejectsInvalidModelValues() {
        assertFails { makePrediction(labels, floatArrayOf(Float.NaN, .3f, .7f, 0f)) }
        assertFails { makePrediction(labels, floatArrayOf(.4f, .3f, .4f, 0f)) }
        assertFails { makePrediction(labels, floatArrayOf(.4f, .6f)) }
    }

    @Test fun legacyScoresAreOnlyValidInHistory() {
        val old = Prediction(listOf(DiseaseScore(Disease.RUST, .9f),
            DiseaseScore(Disease.GRAY_LEAF_SPOT, .05f), DiseaseScore(Disease.BLIGHT, .05f)))
        assertEquals(ValidationStatus.INVALID, PredictionValidator().validate(old).status)
        assertFailsWith<InvalidOutputException> { makePrediction(labels.take(3), floatArrayOf(.9f, .05f, .05f)) }
        val record = DetectionRecord("1", "old", old, classId = "karat_daun")
        assertEquals(ValidationStatus.ACCEPTED, record.displayStatus)
        assertEquals(ValidationStatus.ACCEPTED_WITH_WARNING,
            record.copy(validationStatus = ValidationStatus.ACCEPTED_WITH_WARNING).displayStatus)
    }

    @Test fun healthyHistoryUsesCareGuidance() {
        val prediction = makePrediction(labels, floatArrayOf(.02f, .03f, .05f, .90f))
        assertEquals(Disease.CORN_HEALTHY, prediction.best.disease)
        assertEquals(.90f, prediction.best.probability)
        val record = AnalysisDecision(ValidationStatus.ACCEPTED, emptyList(), prediction).record("2", "now", 2)
        val saved = Json.encodeToString(DetectionRecord.serializer(), record)
        val restored = Json.decodeFromString<DetectionRecord>(saved)
        assertEquals("Healthy", restored.classId)
        assertEquals(ValidationStatus.ACCEPTED, restored.displayStatus)
        val condition = assertNotNull(restored.prediction.suggestedDisease)
        assertEquals("Daun Sehat", condition.title)
        assertEquals(ConditionCategory.HEALTHY, condition.category)
        assertNull(condition.info.scientificName)
        assertContains(condition.info.firstStep, "rutin")
    }

    @Test fun previousBlightRecordDoesNotReplaceNewHealthyScan() {
        val oldBlight = makePrediction(labels, floatArrayOf(.02f, .03f, .90f, .05f))
        val newHealthy = makePrediction(labels, floatArrayOf(.02f, .03f, .05f, .90f))
        val oldDecision = AnalysisDecision(ValidationStatus.ACCEPTED, emptyList(), oldBlight)
        val oldRecord = oldDecision.record("old", "old", 1)
        val newDecision = AnalysisDecision(ValidationStatus.ACCEPTED, emptyList(), newHealthy)
        val scan = ScanUiState(stage = ScanStage.ANALYZING).completed(newDecision)
        assertEquals(Disease.CORN_HEALTHY, scan.prediction?.best?.disease)
        assertEquals(Disease.BLIGHT, oldRecord.prediction.best.disease)
    }

    @Test fun cameraAndPreviewGuideNameTheSelectedPlant() {
        assertContains(PlantType.JAGUNG.photoTip, "daun jagung")
        assertContains(PlantType.JAGUNG.previewTip, "daun jagung")
        assertContains(PlantType.PADI.photoTip, "daun padi")
        assertContains(PlantType.PADI.previewTip, "daun padi")
    }

    @Test fun mapsEveryClass() {
        labels.forEachIndexed { index, label ->
            val values = FloatArray(4) { if (it == index) .85f else .05f }
            val prediction = makePrediction(labels, values)
            assertEquals(label, prediction.best.disease.modelLabel)
            assertEquals(Disease.fromLabel(label), prediction.suggestedDisease)
        }
    }
    @Test fun riceScoresRetainOrderAndAreNotSoftmaxedAgain() {
        val rice = Disease.forPlant(PlantType.PADI).map { it.modelLabel }
        val values = floatArrayOf(.1f, .1f, .1f, .1f, .1f, .1f, .1f, .1f, .1f, .1f)
        val prediction = makePrediction(rice, values)
        assertEquals(PlantType.PADI, prediction.plant)
        assertEquals(rice, prediction.scores.map { it.disease.modelLabel })
        assertEquals(.1f, prediction.best.probability)
        assertNull(prediction.suggestedDisease)
    }

    @Test fun legacyHistoryDefaultsToCornAndRiceRoundTrips() {
        val old = """{"id":"1","timeText":"now","prediction":{"scores":[{"disease":"RUST","probability":1.0}]}}"""
        val legacy = Json.decodeFromString<DetectionRecord>(old)
        assertEquals(PlantType.JAGUNG, legacy.prediction.plant)
        assertEquals(ValidationStatus.INVALID, legacy.displayStatus)
        assertNull(legacy.prediction.suggestedDisease)
        val rice = Disease.forPlant(PlantType.PADI).map { it.modelLabel }
        val record = DetectionRecord("2", "now", makePrediction(rice, FloatArray(10) { .1f }))
        val json = Json.encodeToString(DetectionRecord.serializer(), record)
        assertEquals(record, Json.decodeFromString<DetectionRecord>(json))
        assertEquals(ValidationStatus.UNCERTAIN, record.displayStatus)
    }

    @Test fun rejectsMixedPlants() {
        assertFails { makePrediction(listOf("Common_Rust", "rice_healthy"), floatArrayOf(.5f, .5f)) }
    }

    private val riceLabels = listOf(
        "rice_bacterial_leaf_blight", "rice_brown_spot", "rice_healthy", "rice_leaf_blast",
        "rice_leaf_scald", "rice_narrow_brown_spot", "rice_neck_blast", "rice_hispa",
        "rice_sheath_blight", "rice_tungro",
    )

    @Test fun riceLabelOrderAndEveryWinner() {
        assertEquals(riceLabels, Disease.forPlant(PlantType.PADI).map { it.modelLabel })
        riceLabels.forEachIndexed { index, label ->
            val output = FloatArray(10) { if (it == index) .91f else .01f }
            val p = makePrediction(riceLabels, output)
            assertEquals(label, p.suggestedDisease?.modelLabel)
            assertEquals(output.toList(), p.scores.map { it.probability })
            val weak = makePrediction(riceLabels, FloatArray(10) { if (it == index) .55f else .05f })
            assertEquals(label, weak.best.disease.modelLabel)
            assertNull(weak.suggestedDisease)
        }
    }

    @Test fun riceTieSmallGapAndDiffuseScoresRemainUncertain() {
        for (output in listOf(
            floatArrayOf(.5f, .5f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
            floatArrayOf(0f, 0f, .51f, .49f, 0f, 0f, 0f, 0f, 0f, 0f),
            FloatArray(10) { if (it == 4) .19f else .09f },
        )) {
            assertNull(makePrediction(riceLabels, output).suggestedDisease)
        }
    }

    @Test fun malformedOutputAndChangedOrderAreRejected() {
        assertFails { makePrediction(labels, floatArrayOf(-.01f, 1.01f, 0f, 0f)) }
        assertFails { makePrediction(labels, floatArrayOf(Float.POSITIVE_INFINITY, 0f, 0f, 0f)) }
        assertFails { makePrediction(labels.reversed(), floatArrayOf(0f, 0f, 1f, 0f)) }
        assertFails { makePrediction(riceLabels.reversed(), FloatArray(10) { .1f }) }
        assertFails { makePrediction(listOf(labels.first()), floatArrayOf(1f)) }
        assertFails { makePrediction(emptyList(), floatArrayOf()) }
        assertFails { makePrediction(labels.take(3) + labels.first(), floatArrayOf(0f, 0f, 1f, 0f)) }
    }
}
