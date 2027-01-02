package id.kkn.tanisehat.shared.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import id.kkn.tanisehat.art.*
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.theme.*

internal data class ValidationMessage(val title: String, val description: String, val advisory: Boolean = false)

internal fun ValidationReason.message(): ValidationMessage = when (this) {
    ValidationReason.LOW_RESOLUTION -> ValidationMessage(
        "Resolusi Foto Terlalu Rendah", "Gunakan foto yang lebih jelas agar kondisi daun dapat diperiksa.",
    )
    ValidationReason.BLURRY -> ValidationMessage(
        "Foto Kurang Jelas", "Foto terlihat buram. Pegang ponsel dengan stabil dan pastikan daun terlihat fokus.",
    )
    ValidationReason.TOO_DARK -> ValidationMessage(
        "Pencahayaan Terlalu Gelap", "Ambil foto di tempat yang lebih terang agar kondisi daun terlihat jelas.",
    )
    ValidationReason.TOO_BRIGHT -> ValidationMessage(
        "Foto Terlalu Terang", "Hindari pantulan cahaya langsung pada permukaan daun. Coba tempat yang lebih teduh.",
    )
    ValidationReason.LOW_CONTRAST -> ValidationMessage(
        "Detail Foto Kurang Terlihat", "Pastikan bagian daun dan permukaannya terlihat dengan jelas.",
    )
    ValidationReason.INVALID_IMAGE -> ValidationMessage(
        "Foto Tidak Dapat Dibaca", "Foto mungkin rusak atau kosong. Ambil foto baru atau pilih foto lain.",
    )
    ValidationReason.INSUFFICIENT_MEMORY -> ValidationMessage(
        "Memori Tidak Cukup", "Pilih foto yang lebih kecil atau tutup aplikasi lain dan coba lagi.",
    )
    ValidationReason.APPEARANCE -> ValidationMessage(
        "Daun Belum Terlihat Jelas",
        "Pastikan foto memperlihatkan daun jagung atau padi dan bagian yang ingin diperiksa terlihat jelas.",
        advisory = true,
    )
    ValidationReason.NON_LEAF, ValidationReason.PLANT_MISMATCH -> ValidationMessage(
        "Periksa Kembali Foto", "Gunakan foto daun yang sesuai dengan tanaman pilihan Anda.",
    )
    ValidationReason.LOW_CONFIDENCE, ValidationReason.LOW_MARGIN, ValidationReason.HIGH_ENTROPY -> ValidationMessage(
        "Hasil Belum Meyakinkan",
        "Aplikasi belum dapat mengenali kondisi daun dengan cukup yakin. Coba ambil foto dari jarak yang lebih dekat dengan pencahayaan yang cukup.",
        advisory = true,
    )
    ValidationReason.MODERATE_CONFIDENCE -> ValidationMessage(
        "Perlu Konfirmasi", "Model menemukan indikasi kondisi ini, tetapi hasilnya masih perlu dikonfirmasi.",
        advisory = true,
    )
    ValidationReason.INVALID_OUTPUT -> ValidationMessage(
        "Keluaran Model Tidak Valid", "Skor dari model tidak dapat digunakan untuk menentukan kondisi daun. Silakan coba kembali.",
    )
    ValidationReason.ANALYSIS_FAILED, ValidationReason.VALIDATION_FAILED ->
        ValidationMessage("Foto Belum Dapat Dianalisis", "Terjadi kendala saat memeriksa foto. Silakan coba kembali.")
}

@Composable
internal fun ValidationDialog(
    reason: ValidationReason,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
) {
    val message = reason.message()
    val accent = if (message.advisory) Color(0xFF795311) else MaterialTheme.colorScheme.error
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().semantics { paneTitle = message.title },
            shape = Curve,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Art(when (reason) {
                    ValidationReason.BLURRY, ValidationReason.LOW_CONTRAST -> Res.drawable.blur
                    ValidationReason.APPEARANCE, ValidationReason.PLANT_MISMATCH,
                    ValidationReason.NON_LEAF -> Res.drawable.camera
                    else -> Res.drawable.failure
                }, 96)
                Icon(
                    if (message.advisory) Icons.Outlined.WarningAmber else Icons.Outlined.ErrorOutline,
                    if (message.advisory) "Perhatian" else "Pemeriksaan dihentikan",
                    Modifier.size(36.dp), tint = accent,
                )
                Text(message.title, Modifier.semantics { heading() }, color = accent,
                    fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp)
                Text(message.description, fontSize = 16.sp, lineHeight = 24.sp)
                if (onRetry != null) Action("Coba Lagi", onRetry, primary = true)
                Action("Ambil Foto Ulang", { onDismiss(); onCamera() }, primary = onRetry == null)
                Action("Pilih Foto Lain", { onDismiss(); onGallery() })
                if (reason == ValidationReason.APPEARANCE && onConfirm != null) {
                    Action("Tetap Periksa", onConfirm)
                }
                Action("Kembali", onDismiss)
            }
        }
    }
}
