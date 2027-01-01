package id.kkn.corndisease.shared

import androidx.compose.ui.graphics.ImageBitmap

@kotlinx.serialization.Serializable
enum class PlantType(val displayName: String) { JAGUNG("Jagung"), PADI("Padi") }

data class ScanUiState(
    val plant: PlantType = PlantType.JAGUNG,
    val image: ImageBitmap? = null,
    val stage: ScanStage = ScanStage.IDLE,
    val quality: ImageQualityResult? = null,
    val prediction: Prediction? = null,
    val error: String? = null,
) {
    val busy get() = stage != ScanStage.IDLE

    fun select(plant: PlantType): ScanUiState =
        if (busy || this.plant == plant) this else ScanUiState(plant)

    fun canAnalyze(confirmed: Boolean): Boolean = !busy && prediction == null &&
        quality != null && !quality.blocked && (confirmed || !quality.needsConfirmation)
}

enum class ScanStage(val title: String) {
    IDLE(""), READING("Membaca foto…"), CHECKING("Memeriksa kualitas foto…"),
    ANALYZING("Menganalisis tanaman…"), PREPARING("Menyiapkan hasil…")
}
