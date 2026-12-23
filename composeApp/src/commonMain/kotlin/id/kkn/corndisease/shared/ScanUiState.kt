package id.kkn.corndisease.shared

import androidx.compose.ui.graphics.ImageBitmap

data class ScanUiState(
    val image: ImageBitmap? = null,
    val busy: Boolean = false,
    val status: String = "",
    val prediction: Prediction? = null,
    val error: String? = null,
    val analyzing: Boolean = false,
)
