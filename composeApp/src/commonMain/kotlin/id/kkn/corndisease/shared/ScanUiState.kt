package id.kkn.corndisease.shared

import androidx.compose.ui.graphics.ImageBitmap

@kotlinx.serialization.Serializable
enum class PlantType(val displayName: String) { JAGUNG("Jagung"), PADI("Padi") }

data class ScanUiState(
    val plant: PlantType = PlantType.JAGUNG,
    val image: ImageBitmap? = null,
    val busy: Boolean = false,
    val status: String = "",
    val prediction: Prediction? = null,
    val error: String? = null,
)
