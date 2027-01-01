package id.kkn.corndisease.shared

import kotlin.test.*
import kotlinx.serialization.decodeFromString

class PredictionTest {
    private val labels = listOf("karat_daun", "bercak_daun_abu_abu", "hawar_daun")

    @Test fun preservesModelLabelOrderAndRanks() {
        val prediction = makePrediction(labels, floatArrayOf(.10f, .15f, .75f))
        assertEquals(Disease.BLIGHT, prediction.best.disease)
        assertEquals(75, prediction.best.percent)
        assertFalse(prediction.lowConfidence)
    }

    @Test fun suggestsDiseaseForFollowUpOnlyAtOrAboveThreshold() {
        val uncertain = makePrediction(labels, floatArrayOf(.599f, .201f, .20f))
        assertTrue(uncertain.lowConfidence)
        assertNull(uncertain.suggestedDisease)

        val accepted = makePrediction(labels, floatArrayOf(.60f, .20f, .20f))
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
        val rice = Disease.entries.filter { it.modelLabel.startsWith("rice_") }.map { it.modelLabel }
        val values = floatArrayOf(.1f, .1f, .1f, .1f, .1f, .1f, .1f, .1f, .1f, .1f)
        val prediction = makePrediction(rice, values)
        assertEquals(PlantType.PADI, prediction.plant)
        assertEquals(rice, prediction.scores.map { it.disease.modelLabel })
        assertEquals(.1f, prediction.best.probability)
        assertNotNull(prediction.suggestedDisease)
    }

    @Test fun legacyHistoryDefaultsToCornAndRiceRoundTrips() {
        val old = """{"id":"1","timeText":"now","prediction":{"scores":[{"disease":"RUST","probability":1.0}]}}"""
        val legacy = kotlinx.serialization.json.Json.decodeFromString<DetectionRecord>(old)
        assertEquals(PlantType.JAGUNG, legacy.prediction.plant)
        val rice = Disease.entries.filter { it.modelLabel.startsWith("rice_") }.map { it.modelLabel }
        val record = DetectionRecord("2", "now", makePrediction(rice, FloatArray(10) { .1f }))
        val json = kotlinx.serialization.json.Json.encodeToString(DetectionRecord.serializer(), record)
        assertEquals(record, kotlinx.serialization.json.Json.decodeFromString<DetectionRecord>(json))
    }

    @Test fun rejectsMixedPlants() {
        assertFails { makePrediction(listOf("karat_daun", "rice_healthy"), floatArrayOf(.5f, .5f)) }
    }
}
