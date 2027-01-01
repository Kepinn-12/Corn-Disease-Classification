package id.kkn.corndisease

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.kkn.corndisease.shared.DetectionRecord
import id.kkn.corndisease.shared.ScanStage
import id.kkn.corndisease.shared.ScanUiState
import id.kkn.corndisease.shared.PlantType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CornViewModel(application: Application) : AndroidViewModel(application) {
    private val imageReader = AndroidImageReader(application)
    private val qualityAnalyzer = ImageQualityAnalyzer()
    private val classifier = LiteRtCornClassifier(application)
    private val repository = LocalHistoryRepository(application)
    private val historyUpdates = Mutex()
    private var photo: Bitmap? = null

    private val _scan = MutableStateFlow(ScanUiState())
    val scan = _scan.asStateFlow()
    private val _history = MutableStateFlow<List<DetectionRecord>>(emptyList())
    val history = _history.asStateFlow()
    private val _historyError = MutableStateFlow<String?>(null)
    val historyError = _historyError.asStateFlow()

    init { refreshHistory() }

    override fun onCleared() {
        classifier.close()
        super.onCleared()
    }

    fun receivePhoto(uri: Uri, temporary: File? = null) {
        if (_scan.value.busy) { temporary?.delete(); return }
        val plant = _scan.value.plant
        _scan.value = ScanUiState(plant, stage = ScanStage.READING)
        photo = null
        viewModelScope.launch {
            try {
                val loaded = imageReader.read(uri)
                val preview = ScanUiState(plant, loaded.asImageBitmap(), ScanStage.CHECKING)
                _scan.value = preview
                val quality = qualityAnalyzer.inspect(loaded)
                photo = loaded
                _scan.value = preview.copy(stage = ScanStage.IDLE, quality = quality)
            } catch (e: CancellationException) {
                throw e
            } catch (e: OutOfMemoryError) {
                _scan.value = ScanUiState(plant, error = "Foto terlalu besar. Pilih foto yang lebih kecil.")
            } catch (e: Exception) {
                Log.w("CornDisease", "Image read failed", e)
                _scan.value = ScanUiState(plant, error = "Foto tidak dapat dibaca. Pilih foto lain.")
            } finally {
                temporary?.delete()
            }
        }
    }

    fun analyze(confirmed: Boolean) {
        val image = photo ?: return
        val previous = _scan.value
        if (!previous.canAnalyze(confirmed)) return
        _scan.value = previous.copy(stage = ScanStage.ANALYZING, error = null)
        viewModelScope.launch {
            try {
                val result = classifier.classify(image, previous.plant)
                _scan.value = previous.copy(stage = ScanStage.PREPARING, error = null)
                val record = DetectionRecord(
                    id = UUID.randomUUID().toString(),
                    timeText = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id", "ID")).format(Date()),
                    prediction = result,
                    timestampMillis = System.currentTimeMillis(),
                    classId = result.suggestedDisease?.modelLabel
                )
                updateHistory("Hasil analisis tersedia, tetapi riwayat gagal disimpan.") {
                    repository.add(record)
                }
                _scan.value = previous.copy(prediction = result, error = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CornDisease", "Inference failed", e)
                _scan.value = previous.copy(
                    error = "Analisis tidak berhasil. Pastikan model dan perangkat kompatibel, lalu coba lagi.")
            } catch (e: OutOfMemoryError) {
                _scan.value = previous.copy(error = "Memori tidak cukup. Pilih foto yang lebih kecil.")
            } catch (e: LinkageError) {
                Log.e("CornDisease", "LiteRT runtime load failed", e)
                _scan.value = previous.copy(
                    error = "Runtime LiteRT gagal dimuat pada perangkat ini.")
            }
        }
    }

    fun selectPlant(plant: PlantType) {
        val next = _scan.value.select(plant)
        if (next === _scan.value) return
        photo = null
        _scan.value = next
    }

    fun reset() {
        if (_scan.value.busy) return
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
                Log.w("CornDisease", message, e)
            }
        }
    }
}
