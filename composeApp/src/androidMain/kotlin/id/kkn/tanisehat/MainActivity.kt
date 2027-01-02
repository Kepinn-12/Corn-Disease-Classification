package id.kkn.tanisehat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import id.kkn.tanisehat.shared.TaniSehatApp
import id.kkn.tanisehat.shared.PlantType
import id.kkn.tanisehat.shared.ValidationReason
import java.io.File

class MainActivity : ComponentActivity() {
    private val model: PlantViewModel by lazy { ViewModelProvider(this)[PlantViewModel::class.java] }
    private var pendingCamera: File? = null
    private var pickingImage = false

    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        pickingImage = false
        if (uri != null) model.receivePhoto(uri)
    }
    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingCamera
        pendingCamera = null
        if (file != null) {
            if (success && file.exists() && file.length() > 0) {
                val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
                model.receivePhoto(uri, file)
            } else {
                file.delete()
                if (success) model.rejectPhoto(ValidationReason.INVALID_IMAGE)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(R.color.forest)
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            splashScreen.setOnExitAnimationListener { splash ->
                splash.animate().alpha(0f).setDuration(200).withEndAction { splash.remove() }.start()
            }
        }
        pickingImage = savedInstanceState?.getBoolean("picking_image") == true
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
            TaniSehatApp(scan, history, historyError,
                backHandler = { enabled, onBack -> BackHandler(enabled, onBack) },
                onCamera = ::openCamera, onGallery = ::openGallery,
                onDismissDialog = model::dismissDialog,
                onAnalyze = model::analyze, onReset = model::reset, onSelectPlant = model::selectPlant,
                onClearHistory = model::clearHistory, onRefreshHistory = model::refreshHistory)
        }
    }

    private fun openCamera() {
        if (pendingCamera != null || pickingImage || model.scan.value.busy) return
        try {
            val folder = File(cacheDir, "camera").apply { mkdirs() }
            val file = File.createTempFile("leaf_", ".jpg", folder)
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
        if (pendingCamera != null || pickingImage || model.scan.value.busy) return
        pickingImage = true
        try {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (e: Exception) {
            pickingImage = false
            model.showError("Galeri tidak dapat dibuka.")
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("picking_image", pickingImage)
        outState.putString("camera_file", pendingCamera?.absolutePath)
        outState.putString("selected_plant", model.scan.value.plant.name)
        super.onSaveInstanceState(outState)
    }
}
