package id.kkn.corndisease.shared

import kotlin.test.*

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
}
