package id.kkn.corndisease

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.kkn.corndisease.shared.DetectionRecord
import id.kkn.corndisease.shared.ScanUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CornViewModel(application: Application) : AndroidViewModel(application) {
    private val imageReader = AndroidImageReader(application)
    private val classifier = LiteRtCornClassifier(application)
    private val repository = LocalHistoryRepository(application)
    private var photo: Bitmap? = null

    private val _scan = MutableStateFlow(ScanUiState())
    val scan = _scan.asStateFlow()
    private val _history = MutableStateFlow<List<DetectionRecord>>(emptyList())
    val history = _history.asStateFlow()
    private val _historyError = MutableStateFlow<String?>(null)
    val historyError = _historyError.asStateFlow()

    init { refreshHistory() }

    fun receivePhoto(uri: Uri, temporary: File? = null) {
        if (_scan.value.busy) { temporary?.delete(); return }
        val previous = _scan.value
        _scan.value = previous.copy(busy = true, error = null, status = "Membaca foto...")
        viewModelScope.launch {
            try {
                val loaded = imageReader.read(uri)
                photo = loaded
                _scan.value = ScanUiState(image = loaded.asImageBitmap())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CornDisease", "Image read failed", e)
                _scan.value = previous.copy(busy = false, error = "Foto tidak dapat dibuka. Coba pilih foto lain.")
            } finally {
                temporary?.delete()
            }
        }
    }

    fun analyze() {
        val image = photo ?: return
        val previous = _scan.value
        if (previous.busy || previous.prediction != null) return
        _scan.value = previous.copy(busy = true, analyzing = true, status = "Menganalisis daun...", error = null)
        viewModelScope.launch {
            try {
                val result = classifier.classify(image)
                _scan.value = previous.copy(prediction = result, busy = false, status = "", error = null)
                val record = DetectionRecord(
                    id = UUID.randomUUID().toString(),
                    timeText = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id", "ID")).format(Date()),
                    prediction = result
                )
                try {
                    _history.value = repository.add(record)
                    _historyError.value = null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("CornDisease", "History save failed", e)
                    _historyError.value = "Hasil analisis tersedia, tetapi riwayat gagal disimpan."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CornDisease", "Inference failed", e)
                _scan.value = previous.copy(busy = false, status = "",
                    error = "Analisis tidak berhasil. Pastikan model dan perangkat kompatibel, lalu coba lagi.")
            } catch (e: LinkageError) {
                Log.e("CornDisease", "LiteRT runtime load failed", e)
                _scan.value = previous.copy(busy = false, status = "",
                    error = "Runtime LiteRT gagal dimuat pada perangkat ini.")
            }
        }
    }

    fun reset() {
        if (_scan.value.busy) return
        photo = null
        _scan.value = ScanUiState()
    }

    fun showError(message: String) {
        _scan.value = _scan.value.copy(error = message)
    }

    fun refreshHistory() {
        viewModelScope.launch {
            try {
                _history.value = repository.read()
                _historyError.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _historyError.value = "Riwayat tidak dapat dimuat."
                Log.w("CornDisease", "History read failed", e)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            try {
                repository.deleteAll()
                _history.value = emptyList()
                _historyError.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _historyError.value = "Riwayat gagal dihapus."
                Log.w("CornDisease", "History delete failed", e)
            }
        }
    }
}
