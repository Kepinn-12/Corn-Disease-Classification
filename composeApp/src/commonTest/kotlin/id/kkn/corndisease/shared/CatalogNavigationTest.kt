package id.kkn.corndisease.shared

import kotlinx.serialization.json.Json
import kotlin.test.*

class CatalogNavigationTest {
    private val corn = makePrediction(Disease.forPlant(PlantType.JAGUNG).map { it.modelLabel },
        floatArrayOf(.9f, .05f, .05f, 0f))
    private val rice = makePrediction(Disease.forPlant(PlantType.PADI).map { it.modelLabel },
        FloatArray(10) { if (it == 8) 1f else 0f })

    private val accepted = AnalysisDecision(ValidationStatus.ACCEPTED, emptyList(), corn)

    @Test fun everyConditionHasOfflineGuidance() {
        assertEquals(14, Disease.entries.size)
        assertEquals(8, Disease.forPlant(PlantType.PADI).count { it.category == ConditionCategory.DISEASE })
        assertEquals(ConditionCategory.HEALTHY, Disease.RICE_HEALTHY.category)
        assertEquals(ConditionCategory.PEST, Disease.RICE_HISPA.category)
        assertContains(Disease.RICE_NECK_BLAST.info.parts, "malai")
        assertContains(Disease.RICE_SHEATH.info.parts.lowercase(), "pelepah")
        Disease.entries.forEach { disease ->
            with(disease.info) {
                assertTrue(listOf(parts, description, cause, signs, inspect, firstStep, care, prevention, consult)
                    .all { it.isNotBlank() })
                assertTrue(references.isNotEmpty() && references.all { "https://" in it })
            }
        }
    }

    @Test fun switchingPlantClearsScanUnlessBusy() {
        val scan = ScanUiState(decision = accepted, validation = PhotoValidation(PlantType.JAGUNG, Severity.PASS))
        assertEquals(ScanUiState(PlantType.PADI), scan.select(PlantType.PADI))
        assertSame(scan, scan.select(PlantType.JAGUNG))
        assertFalse(scan.canAnalyze(true))
        for (stage in ScanStage.entries.filterNot { it == ScanStage.IDLE }) {
            val busy = scan.copy(stage = stage)
            assertSame(busy, busy.select(PlantType.PADI))
        }
    }

    @Test fun catalogDetailAndBackPreserveGuideAndHome() {
        val scan = ScanUiState(decision = accepted)
        val guide = NavigationState(tab = Tab.GUIDE, guidePlant = PlantType.PADI)
        Disease.entries.forEach {
            val page = guide.copy(guidePlant = it.plant)
            assertEquals(it, page.open(it).detail)
            assertEquals(page, page.open(it).back())
        }
        assertEquals(Tab.HOME, guide.back().tab)
        assertEquals(PlantType.JAGUNG, scan.plant)
        assertEquals(corn, scan.prediction)
        assertNull(NavigationState().open(Disease.RUST).back().detail)
    }

    @Test fun historyUsesRecordedPlantAndSurvivesStateRoundTrip() {
        val records = listOf(DetectionRecord("1", "now", corn), DetectionRecord("2", "now", rice))
        val history = NavigationState(Tab.HISTORY)
        assertEquals(records, history.filtered(records))
        assertEquals("1", history.copy(filter = PlantType.JAGUNG).filtered(records).single().id)
        val filtered = history.copy(filter = PlantType.PADI)
        val record = filtered.filtered(records).single()
        val result = filtered.copy(recordId = record.id)
        val detail = result.open(assertNotNull(record.prediction.suggestedDisease))
        val saved = Json.encodeToString(NavigationState.serializer(), detail)
        val restored = Json.decodeFromString(NavigationState.serializer(), saved)
        assertEquals(Disease.RICE_SHEATH, restored.detail)
        assertEquals(result, restored.back())
        assertEquals(filtered, restored.back().back())
    }
}
