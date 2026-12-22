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

    @Test fun lowConfidenceUsesExplicitRule() {
        assertTrue(makePrediction(labels, floatArrayOf(.41f, .39f, .20f)).lowConfidence)
        assertFalse(makePrediction(labels, floatArrayOf(.60f, .20f, .20f)).lowConfidence)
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
        labels.forEachIndexed { idx, label ->
            val values = FloatArray(3) { if(it == idx) .8f else .1f }
            assertEquals(label, makePrediction(labels, values).best.disease.modelLabel)
        }
    }
}
