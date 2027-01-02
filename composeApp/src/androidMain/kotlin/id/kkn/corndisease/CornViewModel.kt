package id.kkn.corndisease

import android.app.Application
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.kkn.corndisease.shared.DetectionRecord
import id.kkn.corndisease.shared.PhotoValidation
import id.kkn.corndisease.shared.PlantType
import id.kkn.corndisease.shared.ScanStage
import id.kkn.corndisease.shared.ScanUiState
import id.kkn.corndisease.shared.Severity
import id.kkn.corndisease.shared.ValidationConfig
import id.kkn.corndisease.shared.ValidationDecisionEngine
import id.kkn.corndisease.shared.ValidationReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.EmptyCoroutineContext

class CornViewModel(application: Application) : AndroidViewModel(application) {
    private val config = ValidationConfig()
    private val imageReader = AndroidImageReader(application, config.quality.minOriginalSide)
    private val extractor = ImageQualityAnalyzer(config.quality)
    private val engine = ValidationDecisionEngine(config)
    private val classifier = LiteRtCornClassifier(application)
    private val repository = LocalHistoryRepository(application)
    private val historyUpdates = Mutex()
    private val debug = application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private var photo: Bitmap? = null
    private var activeScan: Job? = null

    private val _scan = MutableStateFlow(ScanUiState())
    val scan = _scan.asStateFlow()
    private val _history = MutableStateFlow<List<DetectionRecord>>(emptyList())
    val history = _history.asStateFlow()
    private val _historyError = MutableStateFlow<String?>(null)
    val historyError = _historyError.asStateFlow()

    init { refreshHistory() }

    override fun onCleared() {
        activeScan?.cancel()
        // close() shares the interpreter lock and can wait for a native call to finish.
        val resource = classifier
        Dispatchers.Default.dispatch(EmptyCoroutineContext, Runnable { resource.close() })
        super.onCleared()
    }

    fun receivePhoto(uri: Uri, temporary: File? = null) {
        if (_scan.value.busy) {
            temporary?.delete()
            return
        }
        val plant = _scan.value.plant
        _scan.value = ScanUiState(plant, stage = ScanStage.READING)
        photo = null
        activeScan = viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            try {
                val loaded = imageReader.read(uri)
                val decoded = SystemClock.elapsedRealtime()
                if (debug) Log.d("ImageQuality", "plant=$plant decodeMs=${decoded - started}")
                val preview = ScanUiState(plant, loaded.bitmap.asImageBitmap(), ScanStage.CHECKING)
                _scan.value = preview
                val check = withContext(Dispatchers.Default) {
                    val thumbnail = extractor.extract(loaded)
                    var appearanceStart = 0L
                    val result = engine.inspect(thumbnail, plant) { quality ->
                        if (debug) Log.d("ImageQuality", "plant=$plant qualityMs=${SystemClock.elapsedRealtime() - decoded} $quality")
                        if (quality.severity == Severity.PASS) {
                            withContext(Dispatchers.Main.immediate) {
                                ensureActive()
                                _scan.value = preview.copy(stage = ScanStage.APPEARANCE)
                            }
                            appearanceStart = SystemClock.elapsedRealtime()
                        }
                    }
                    if (debug && result.leaf != null) {
                        Log.d("LeafValidation", "plant=$plant appearanceMs=${SystemClock.elapsedRealtime() - appearanceStart} " +
                            "status=${result.severity} reason=${result.reason} ${result.leaf.metrics}")
                    }
                    result
                }
                ensureActive()
                photo = loaded.bitmap.takeUnless { check.severity == Severity.REJECT }
                _scan.value = preview.inspected(check)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ResolutionTooLow) {
                ensureActive()
                if (debug) Log.d("ImageQuality", "plant=$plant original=${e.width}x${e.height}")
                rejectPhoto(ValidationReason.LOW_RESOLUTION)
            } catch (_: OutOfMemoryError) {
                ensureActive()
                rejectPhoto(ValidationReason.INSUFFICIENT_MEMORY)
            } catch (_: Exception) {
                ensureActive()
                rejectPhoto(ValidationReason.INVALID_IMAGE)
            } finally {
                temporary?.delete()
            }
        }
    }

    fun rejectPhoto(reason: ValidationReason) {
        val plant = _scan.value.plant
        if (debug) Log.d("ImageQuality", "plant=$plant status=REJECT reason=$reason")
        photo = null
        _scan.value = ScanUiState(plant).inspected(PhotoValidation(plant, Severity.REJECT, reason))
    }

    fun dismissDialog() {
        _scan.value = _scan.value.copy(dialog = null)
    }

    fun analyze(confirmed: Boolean) {
        val image = photo ?: return
        val previous = _scan.value
        val check = previous.validation ?: return
        if (!previous.canAnalyze(confirmed)) {
            if (!previous.busy && previous.prediction == null && previous.needsConfirmation) {
                _scan.value = previous.copy(dialog = ValidationReason.APPEARANCE)
            }
            return
        }
        val running = previous.copy(stage = ScanStage.ANALYZING, dialog = null, error = null)
        _scan.value = running
        activeScan = viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            var evaluatedAt: Long? = null
            var savedAt: Long? = null
            val result = engine.analyze(
                check, previous.plant, confirmed || previous.decision?.appearanceWarning == true,
                classify = { plant -> classifier.classify(image, plant) },
                onEvaluating = {
                    evaluatedAt = SystemClock.elapsedRealtime()
                    _scan.value = running.copy(stage = ScanStage.EVALUATING)
                },
                persist = { accepted ->
                    savedAt = SystemClock.elapsedRealtime()
                    _scan.value = running.copy(stage = ScanStage.SAVING)
                    val now = System.currentTimeMillis()
                    val record = accepted.record(
                        UUID.randomUUID().toString(),
                        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id", "ID")).format(Date(now)),
                        now,
                    )
                    updateHistory("Hasil tersedia, tetapi riwayat gagal disimpan.") { repository.add(record) }
                },
            ) ?: run {
                ensureActive()
                _scan.value = previous
                return@launch
            }
            ensureActive()
            if (debug) {
                val end = SystemClock.elapsedRealtime()
                Log.d("PredictionValidation", "plant=${previous.plant} inferenceMs=${(evaluatedAt ?: end) - started} " +
                    "postprocessMs=${evaluatedAt?.let { (savedAt ?: end) - it }} status=${result.status} " +
                    "reasons=${result.reasons} ${result.metrics}")
            }
            _scan.value = running.completed(result)
        }
    }

    fun selectPlant(plant: PlantType) {
        val next = _scan.value.select(plant)
        if (next === _scan.value) return
        photo = null
        _scan.value = next
    }

    fun reset() {
        // Saving starts after acceptance. Do not interrupt a SharedPreferences commit.
        if (_scan.value.stage == ScanStage.SAVING) return
        activeScan?.cancel()
        activeScan = null
        photo = null
        _scan.value = ScanUiState(plant = _scan.value.plant)
    }

    fun showError(message: String) {
        _scan.value = _scan.value.copy(error = message)
    }

    fun refreshHistory() {
        viewModelScope.launch {
            updateHistory("Riwayat tidak dapat dimuat.") { repository.read() }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            updateHistory("Riwayat gagal dihapus.") {
                repository.deleteAll()
                emptyList()
            }
        }
    }

    // Keep each IO operation and its state publication in the same order.
    private suspend fun updateHistory(message: String, operation: suspend () -> List<DetectionRecord>) {
        historyUpdates.withLock {
            try {
                _history.value = operation()
                _historyError.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _historyError.value = message
                if (debug) Log.w("PredictionValidation", message)
            }
        }
    }
}
