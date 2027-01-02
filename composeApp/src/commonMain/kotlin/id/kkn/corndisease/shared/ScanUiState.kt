package id.kkn.corndisease.shared

import androidx.compose.ui.graphics.ImageBitmap

@kotlinx.serialization.Serializable
enum class PlantType(val displayName: String) { JAGUNG("Jagung"), PADI("Padi") }

data class ScanUiState(
    val plant: PlantType = PlantType.JAGUNG,
    val image: ImageBitmap? = null,
    val stage: ScanStage = ScanStage.IDLE,
    val validation: PhotoValidation? = null,
    val decision: AnalysisDecision? = null,
    val dialog: ValidationReason? = null,
    val error: String? = null,
) {
    val busy get() = stage != ScanStage.IDLE
    val prediction get() = decision?.prediction
    val status get() = if (validation?.severity == Severity.REJECT) ValidationStatus.INVALID else decision?.status
    val canRetry get() = status == ValidationStatus.INVALID && validation?.severity != Severity.REJECT
    val needsConfirmation get() = validation?.severity == Severity.WARNING && decision?.appearanceWarning != true

    fun select(plant: PlantType): ScanUiState =
        if (busy || this.plant == plant) this else ScanUiState(plant)

    fun inspected(check: PhotoValidation) = copy(
        stage = ScanStage.IDLE, validation = check, dialog = check.reason,
    )

    fun canAnalyze(confirmed: Boolean): Boolean = !busy && (decision == null || canRetry) &&
        validation?.allows(plant, confirmed || decision?.appearanceWarning == true) == true

    fun completed(result: AnalysisDecision) = copy(
        stage = ScanStage.IDLE, decision = result, error = null,
        dialog = if (result.status.accepted) null else result.reasons.first(),
    )
}

enum class ScanStage(val title: String) {
    IDLE(""), READING("Membaca foto…"), CHECKING("Memeriksa kualitas foto…"),
    APPEARANCE("Memeriksa tampilan daun…"), ANALYZING("Menganalisis kondisi daun…"),
    EVALUATING("Menilai hasil pemeriksaan…"), SAVING("Menyimpan hasil pemeriksaan…")
}
