package id.kkn.corndisease.shared

import kotlin.test.*
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

class PredictionTest {
    private val labels = listOf("karat_daun", "bercak_daun_abu_abu", "hawar_daun")

    @Test fun preservesModelLabelOrderAndRanks() {
        val prediction = makePrediction(labels, floatArrayOf(.10f, .15f, .75f))
        assertEquals(Disease.BLIGHT, prediction.best.disease)
        assertEquals(.75f, prediction.best.probability)
        assertFalse(prediction.lowConfidence)
    }

    @Test fun suggestsDiseaseForFollowUpOnlyAtOrAboveThreshold() {
        val uncertain = makePrediction(labels, floatArrayOf(.599f, .201f, .20f))
        assertTrue(uncertain.lowConfidence)
        assertNull(uncertain.suggestedDisease)

        val formerThreshold = makePrediction(labels, floatArrayOf(.60f, .20f, .20f))
        assertNull(formerThreshold.suggestedDisease)
        val accepted = makePrediction(labels, floatArrayOf(.70f, .15f, .15f))
        assertFalse(accepted.lowConfidence)
        assertEquals(Disease.RUST, accepted.suggestedDisease)
    }

    @Test fun rejectsUnexpectedLabel() {
        assertFails { makePrediction(listOf("healthy", labels[1], labels[2]), floatArrayOf(.2f,.4f,.4f)) }
    }

    @Test fun rejectsInvalidModelValues() {
        assertFails { makePrediction(labels, floatArrayOf(Float.NaN, .3f, .7f)) }
        assertFails { makePrediction(labels, floatArrayOf(.4f, .3f, .4f)) }
        assertFails { makePrediction(labels, floatArrayOf(.4f, .6f)) }
    }

    @Test fun mapsEveryClass() {
        labels.forEachIndexed { index, label ->
            val values = FloatArray(3) { if (it == index) .8f else .1f }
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
        assertFails { makePrediction(listOf("karat_daun", "rice_healthy"), floatArrayOf(.5f, .5f)) }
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
        assertFails { makePrediction(labels, floatArrayOf(-.01f, 1.01f, 0f)) }
        assertFails { makePrediction(labels, floatArrayOf(Float.POSITIVE_INFINITY, 0f, 0f)) }
        assertFails { makePrediction(labels.reversed(), floatArrayOf(0f, 0f, 1f)) }
        assertFails { makePrediction(riceLabels.reversed(), FloatArray(10) { .1f }) }
        assertFails { makePrediction(listOf(labels.first()), floatArrayOf(1f)) }
        assertFails { makePrediction(emptyList(), floatArrayOf()) }
        assertFails { makePrediction(labels.take(2) + labels.first(), floatArrayOf(0f, 0f, 1f)) }
    }
}
