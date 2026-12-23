package id.kkn.corndisease

import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import id.kkn.corndisease.shared.CornApp
import id.kkn.corndisease.shared.presentation.Artwork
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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(
                if (Build.VERSION.SDK_INT < 26) 0xff122d29.toInt() else android.graphics.Color.TRANSPARENT
            )
        )
        val prefs = getSharedPreferences("canopy_ui", MODE_PRIVATE)
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            val showIntro = remember { !prefs.getBoolean("intro_done", false) }
            var largeText by remember { mutableStateOf(prefs.getBoolean("large_text", false)) }
            val scan by model.scan.collectAsState()
            val history by model.history.collectAsState()
            val historyError by model.historyError.collectAsState()
            CornApp(scan, history, historyError,
                onCamera = ::openCamera, onGallery = ::openGallery,
                onAnalyze = model::analyze, onReset = model::reset,
                onClearHistory = model::clearHistory, onRefreshHistory = model::refreshHistory,
                showIntro = showIntro,
                onIntroComplete = { prefs.edit().putBoolean("intro_done", true).apply() },
                largeText = largeText,
                onLargeText = {
                    largeText = it
                    prefs.edit().putBoolean("large_text", it).apply()
                },
                artwork = { art ->
                    painterResource(when (art) {
                        Artwork.MARK -> R.drawable.canopy_mark
                        Artwork.FIELD -> R.drawable.field
                        Artwork.LEAF -> R.drawable.leaf
                        Artwork.RUST -> R.drawable.rust
                        Artwork.SPOT -> R.drawable.spot
                        Artwork.BLIGHT -> R.drawable.blight
                    })
                },
                systemBack = { enabled, action -> BackHandler(enabled, action) },
                onDarkSurface = { dark ->
                    bars.isAppearanceLightStatusBars = !dark
                    bars.isAppearanceLightNavigationBars = !dark
                }
            )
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
        super.onSaveInstanceState(outState)
    }
}
