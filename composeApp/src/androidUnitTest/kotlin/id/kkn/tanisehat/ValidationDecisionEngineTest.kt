package id.kkn.tanisehat

import id.kkn.tanisehat.shared.*
import kotlin.test.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/** JVM host tests use coroutines and fake inference. They do not require an Android device. */
class ValidationDecisionEngineTest {
    private val corn = PlantType.JAGUNG
    private val rice = PlantType.PADI
    private val image = ValidationImage(64, 64,
        IntArray(4096) { if (it % 8 < 4) 0x90d444 else 0x137733 }, 800, 800)
    private val engine = ValidationDecisionEngine()
    private val warning = LeafValidator { _, _ ->
        LeafValidationResult.Uncertain(null, listOf(ValidationReason.APPEARANCE))
    }

    @Test fun legacyThreeClassHistorySurvivesRiceAppendAndDuplicate() {
        val raw = """[{"id":"legacy","timeText":"12:00","prediction":{"scores":[
            {"disease":"RUST","probability":0.95},
            {"disease":"GRAY_LEAF_SPOT","probability":0.03},
            {"disease":"BLIGHT","probability":0.02}]}}]"""
        val original = Json.decodeFromString<List<DetectionRecord>>(raw)
        val record = DetectionRecord("rice", "13:00", prediction(rice),
            validationStatus = ValidationStatus.ACCEPTED)
        val combined = historyWith(original, record)
        val saved = Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(DetectionRecord.serializer()), combined)
        val restored = Json.decodeFromString<List<DetectionRecord>>(saved)
        assertEquals(listOf(record, original.single()), historyWith(restored, record))
        assertEquals(corn, restored.last().prediction.plant)
        assertEquals(Disease.RUST, restored.last().prediction.best.disease)
        assertEquals(ValidationStatus.ACCEPTED, restored.last().displayStatus)
    }

    private fun prediction(plant: PlantType, top: Float = .95f): Prediction {
        val labels = Disease.forPlant(plant).map { it.modelLabel }
        return makePrediction(labels, FloatArray(labels.size) { if (it == 0) top else (1 - top) / (labels.size - 1) })
    }

    private suspend fun assertBlocked(
        engine: ValidationDecisionEngine, check: PhotoValidation, selected: PlantType, confirmed: Boolean,
    ) {
        assertNull(engine.analyze(check, selected, confirmed, { fail("Unexpected inference") }) {
            fail("Unexpected write")
        })
    }

    @Test fun qualityRejectSkipsAppearanceInferenceAndHistoryEvenWithOverride() = runBlocking {
        val guarded = ValidationDecisionEngine(leafValidator = LeafValidator { _, _ -> fail("Unexpected inspection") })
        val blocked = guarded.inspect(ValidationImage(320, 320, IntArray(320 * 320)), corn)
        assertEquals(ValidationReason.TOO_DARK, blocked.reason)
        assertEquals(Severity.REJECT, blocked.severity)
        assertBlocked(guarded, blocked, corn, true)
        val rejected = ScanUiState().inspected(blocked)
        assertEquals(ValidationStatus.INVALID, rejected.status)
        assertFalse(rejected.canAnalyze(true))
    }

    @Test fun onlySelectedPlantRunsOnceAndWritesOnce() = runBlocking {
        for (plant in PlantType.entries) {
            val check = engine.inspect(image, plant)
            assertEquals(Severity.PASS, check.severity)
            val calls = mutableListOf<PlantType>()
            val records = mutableListOf<DetectionRecord>()
            val result = engine.analyze(check, plant, false, {
                calls.add(it)
                prediction(it)
            }) { records.add(it.record("one", "today", 1L)) }
            assertEquals(listOf(plant), calls)
            assertEquals(plant, records.single().prediction.plant)
            assertEquals(ValidationStatus.ACCEPTED, records.single().displayStatus)
            assertFalse(ScanUiState(plant).inspected(check).completed(assertNotNull(result)).canAnalyze(true))
        }
    }

    @Test fun visualConfirmationRunsOnceAndPreservesTheWarning() = runBlocking {
        var inspections = 0
        val custom = ValidationDecisionEngine(leafValidator = LeafValidator { photo, selected ->
            inspections++
            assertSame(image, photo)
            assertEquals(rice, selected)
            warning.validate(photo, selected)
        })
        val check = custom.inspect(image, rice)
        val state = ScanUiState(rice).inspected(check)
        assertEquals(ValidationReason.APPEARANCE, state.dialog)
        assertFalse(state.canAnalyze(false))
        assertBlocked(custom, check, rice, false)
        val dismissed = state.copy(dialog = null)
        assertTrue(dismissed.canAnalyze(true))
        assertFalse(dismissed.canAnalyze(false))
        var calls = 0
        var stored: DetectionRecord? = null
        val result = custom.analyze(check, rice, true, { calls++; prediction(it) }) {
            stored = it.record("2", "today", 2L)
        }
        assertEquals(1, calls)
        assertEquals(1, inspections)
        val completed = state.completed(assertNotNull(result))
        assertNull(completed.dialog)
        assertFalse(completed.needsConfirmation)
        assertFalse(completed.canAnalyze(true))
        val json = Json.encodeToString(DetectionRecord.serializer(), assertNotNull(stored))
        val restored = Json.decodeFromString(DetectionRecord.serializer(), json)
        assertTrue(restored.appearanceWarning)
        assertEquals(ValidationStatus.ACCEPTED_WITH_WARNING, restored.displayStatus)
    }

    @Test fun overrideCannotBypassLowConfidence() = runBlocking {
        val custom = ValidationDecisionEngine(leafValidator = warning)
        val result = custom.analyze(custom.inspect(image, rice), rice, true, { prediction(it, .45f) }) {
            fail("Low confidence must not be saved")
        }
        assertEquals(ValidationStatus.UNCERTAIN, assertNotNull(result).status)
        assertTrue(result.appearanceWarning)
        assertNull(result.prediction?.suggestedDisease)
        assertEquals(ValidationReason.LOW_CONFIDENCE, ScanUiState(rice).completed(result).dialog)
        assertFails { result.record("3", "today", 3L) }
        Unit
    }

    @Test fun moderateResultIsStoredAsWarning() = runBlocking {
        val stored = mutableListOf<DetectionRecord>()
        engine.analyze(engine.inspect(image, corn), corn, false, { prediction(it, .80f) }) {
            stored.add(it.record("4", "today", 4L))
        }
        assertFalse(stored.single().appearanceWarning)
        assertEquals(ValidationStatus.ACCEPTED_WITH_WARNING, stored.single().displayStatus)
    }

    @Test fun isolatedMarginAndEntropyRejectionsNeverWrite() = runBlocking {
        for (policy in listOf(
            PredictionValidationConfig(minimumMargin = .90f),
            PredictionValidationConfig(maximumNormalizedEntropy = .05f),
        )) {
            val strict = ValidationDecisionEngine(ValidationConfig(corn = policy))
            val result = strict.analyze(strict.inspect(image, corn), corn, false, { prediction(it, .88f) }) {
                fail("Policy rejection was saved")
            }
            assertEquals(ValidationStatus.UNCERTAIN, assertNotNull(result).status)
        }
    }

    @Test fun replacementValidatorRejectsNonLeafMismatchOrFailureBeforeInference() = runBlocking {
        for (validator in listOf(
            LeafValidator { _, _ -> LeafValidationResult.NonLeaf(.9f) },
            LeafValidator { _, _ -> LeafValidationResult.PlantMismatch(corn, rice, .97f) },
            LeafValidator { _, _ -> LeafValidationResult.Plausible(detectedPlant = rice, confidence = .97f) },
            LeafValidator { _, _ -> LeafValidationResult.ValidationFailed(ValidationReason.VALIDATION_FAILED) },
            LeafValidator { _, _ -> LeafValidationResult.Uncertain(null, listOf(ValidationReason.INVALID_IMAGE)) },
            LeafValidator { _, _ -> LeafValidationResult.Uncertain(null, emptyList()) },
            LeafValidator { _, _ -> error("failure") },
        )) {
            val custom = ValidationDecisionEngine(leafValidator = validator)
            val check = custom.inspect(image, corn)
            assertEquals(Severity.REJECT, check.severity)
            assertBlocked(custom, check, corn, true)
        }
    }

    @Test fun changedPlantAndRepeatedClicksCannotStartOldScan() = runBlocking {
        val check = engine.inspect(image, corn)
        val state = ScanUiState(corn).inspected(check)
        assertTrue(state.canAnalyze(false))
        assertFalse(state.select(rice).canAnalyze(true))
        for (stage in ScanStage.entries.filterNot { it == ScanStage.IDLE }) {
            assertFalse(state.copy(stage = stage).canAnalyze(true))
        }
        assertBlocked(engine, check, rice, true)
    }

    @Test fun cancellationDuringClassificationDoesNotSave() = runBlocking {
        val check = engine.inspect(image, corn)
        val started = CompletableDeferred<Unit>()
        val work = launch {
            engine.analyze(check, corn, false, {
                started.complete(Unit)
                awaitCancellation()
            }) { fail("Cancelled scan saved") }
            fail("Cancellation was converted to a normal result")
        }
        started.await()
        work.cancelAndJoin()
        assertTrue(work.isCancelled)
    }

    @Test fun validationCancellationIsNotTreatedAsCameraError() = runBlocking {
        val custom = ValidationDecisionEngine(leafValidator = LeafValidator { _, _ -> throw CancellationException() })
        assertFailsWith<CancellationException> { custom.inspect(image, rice) }
        Unit
    }

    @Test fun classifierErrorsWrongPlantAndInvalidTensorsAreRecoverable() = runBlocking {
        val custom = ValidationDecisionEngine(leafValidator = warning)
        val check = custom.inspect(image, corn)
        val state = ScanUiState(corn).inspected(check)
        val failures = listOf<(PlantType) -> Prediction>(
            { throw java.io.FileNotFoundException("corn/labels.txt") }, { error("model load failed") }, { throw UnsatisfiedLinkError() }, { prediction(rice) },
            { makePrediction(emptyList(), floatArrayOf()) }, { Prediction(listOf(DiseaseScore(Disease.RUST, 1f))) },
        )
        for (failure in failures) {
            val result = custom.analyze(check, corn, true, { failure(it) }) { fail("Invalid output saved") }
            val failed = state.completed(assertNotNull(result))
            assertEquals(ValidationStatus.INVALID, result.status)
            assertNull(result.prediction)
            assertTrue(failed.canRetry)
            assertTrue(failed.canAnalyze(false))
            assertFalse(failed.needsConfirmation)
            assertFalse(failed.select(rice).canRetry)
        }
    }

    @Test fun historyGuardRejectsInvalidAndDeduplicatesBeforeLimitingTo100() {
        val prediction = prediction(corn)
        val old = List(100) { DetectionRecord(it.toString(), "old", prediction) }
        val fresh = DetectionRecord("new", "today", prediction, validationStatus = ValidationStatus.ACCEPTED)
        val stored = historyWith(old, fresh)
        assertEquals(100, stored.size)
        assertEquals(old.take(99), stored.drop(1))
        assertSame(stored, historyWith(stored, fresh))
        for (status in listOf(null, ValidationStatus.INVALID, ValidationStatus.UNCERTAIN)) {
            assertFails { historyWith(old, fresh.copy(validationStatus = status)) }
        }
    }
}
