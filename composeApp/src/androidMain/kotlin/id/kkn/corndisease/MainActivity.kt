package id.kkn.corndisease

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import id.kkn.corndisease.shared.CornApp
import id.kkn.corndisease.shared.PlantType
import java.io.File

class MainActivity : ComponentActivity() {
    private val model: CornViewModel by lazy { ViewModelProvider(this)[CornViewModel::class.java] }
    private var pendingCamera: File? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) model.receivePhoto(uri)
    }
    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingCamera
        pendingCamera = null
        if (file != null) {
            if (success && file.exists() && file.length() > 0) {
                val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
                model.receivePhoto(uri, file)
            } else file.delete()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingCamera = savedInstanceState?.getString("camera_file")?.let(::File)
        savedInstanceState?.getString("selected_plant")?.let { name ->
            PlantType.entries.firstOrNull { it.name == name }?.let(model::selectPlant)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val scan by model.scan.collectAsState()
            val history by model.history.collectAsState()
            val historyError by model.historyError.collectAsState()
            CornApp(scan, history, historyError,
                onCamera = ::openCamera, onGallery = ::openGallery,
                onAnalyze = model::analyze, onReset = model::reset, onSelectPlant = model::selectPlant,
                onClearHistory = model::clearHistory, onRefreshHistory = model::refreshHistory)
        }
    }

    private fun openCamera() {
        try {
            val folder = File(cacheDir, "camera").apply { mkdirs() }
            val file = File.createTempFile("leaf_", ".jpg", folder)
            pendingCamera?.delete()
            pendingCamera = file
            val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
            takePhoto.launch(uri)
        } catch (e: Exception) {
            pendingCamera?.delete()
            pendingCamera = null
            model.showError("Kamera tidak tersedia. Gunakan foto dari galeri.")
        }
    }

    private fun openGallery() {
        try {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (e: Exception) {
            model.showError("Galeri tidak dapat dibuka.")
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("camera_file", pendingCamera?.absolutePath)
        outState.putString("selected_plant", model.scan.value.plant.name)
        super.onSaveInstanceState(outState)
    }
}
