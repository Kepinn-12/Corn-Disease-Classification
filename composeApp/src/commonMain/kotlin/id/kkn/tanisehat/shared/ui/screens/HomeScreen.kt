package id.kkn.tanisehat.shared.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import id.kkn.tanisehat.art.*
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.components.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.theme.*
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun Home(
    scan: ScanUiState, launchCamera: () -> Unit, onGallery: () -> Unit, onAnalyze: (Boolean) -> Unit,
    onDismissDialog: () -> Unit, onReset: () -> Unit, onSelectPlant: (PlantType) -> Unit, onHistory: () -> Unit,
    onGuide: () -> Unit, onOpen: (Disease) -> Unit,
) {
    val plant = scan.plant
    var showCameraGuide by rememberSaveable(plant) { mutableStateOf(false) }
    val onCamera: () -> Unit = { showCameraGuide = true }
    val name = plant.displayName
    val check = scan.validation
    val result = scan.decision
    val initial = scan.image == null && !scan.busy && check == null
    if (initial) {
        Column(Modifier.fillMaxWidth().clip(Curve)
            .background(Brush.linearGradient(listOf(Forest, Color(0xFF1F674C)))).padding(Gutter),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bagaimana kondisi tanaman Anda?", style = type.headlineMedium, color = Color.White)
            Text("Ambil foto tanaman untuk mengenali kemungkinan penyakit dan mengetahui langkah awal penanganannya.", color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Kenali tanaman, jaga kesehatan", Modifier.weight(1f), color = Color.White, style = type.labelLarge)
                Image(painterResource(Res.drawable.fields), null, Modifier.size(88.dp))
            }
        }
        SectionLabel("Pilih tanaman")
        PlantSelector(plant, onSelect = onSelectPlant)
//        if (plant == PlantType.PADI) Text("Model padi masih eksperimental.", color = Warning)
    }
    if (scan.busy) {
        AnalysisScreen(scan, onReset)
    } else {
        scan.image?.let { PhotoPreview(it, name, scan.prediction == null, plant.previewTip) }
        scan.error?.let { InfoBox(Icons.Outlined.Info, it, MaterialTheme.colorScheme.errorContainer) }
        if (scan.prediction == null) {
            val issue = result?.reasons?.firstOrNull() ?: check?.reason
            if (issue != null) {
                val message = issue.message()
                InfoBox(if (message.advisory) Icons.Outlined.WarningAmber else Icons.Outlined.ErrorOutline,
                    "${message.title}\n${message.description}",
                    if (message.advisory) Amber else MaterialTheme.colorScheme.errorContainer)
            } else if (check != null) {
                InfoBox(Icons.Outlined.CheckCircle, "Kualitas foto cukup. Pastikan tanaman yang dipilih sesuai.", Leaf)
            }
            if (check != null && check.severity != Severity.REJECT) {
                Action(if (scan.canRetry) "Coba Lagi" else "Periksa sekarang", { onAnalyze(false) }, primary = true)
            }
            PhotoActions(onCamera, onGallery, retry = check != null || scan.error != null)
            if (check != null) Action("Batalkan pemeriksaan", onReset)
        }
    }
    if (result?.prediction != null && !scan.busy) {
        ResultCard(result.prediction, result.status, result.appearanceWarning, onOpen, onCamera, onGallery)
        Action("Periksa foto lain", onReset, primary = true)
        Action("Lihat riwayat", onHistory)
    } else if (!scan.busy) {
        AnimatedContent(targetState = plant, transitionSpec = {
            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
        }) { selected ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Tips foto ${selected.displayName}")
                Text(selected.photoTip)
                Text(selected.coverage, color = Quiet)
            }
        }
        Action("Lihat panduan $name", onGuide)
    }
    if (!initial && !scan.busy) {
        Expandable("Ganti tanaman") {
            Text("Mengganti tanaman akan menutup foto dan hasil saat ini.")
            PlantSelector(plant, onSelect = onSelectPlant)
        }
    }
    scan.dialog?.let { reason ->
        ValidationDialog(
            reason, onCamera, onGallery, onDismissDialog,
            onConfirm = if (scan.needsConfirmation && scan.canAnalyze(true)) ({ onAnalyze(true) }) else null,
            onRetry = if (scan.canRetry) ({ onAnalyze(false) }) else null,
        )
    }
    if (showCameraGuide) {
        Dialog(onDismissRequest = { showCameraGuide = false }) {
            Surface(shape = Curve, color = MaterialTheme.colorScheme.surface) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Art(Res.drawable.camera, 112)
                    SectionLabel("Sebelum memotret")
                    Text(plant.photoTip)
                    Text(FOCUS_TIP)
                    Action("Lanjut ke kamera", {
                        showCameraGuide = false
                        launchCamera()
                    }, primary = true, icon = Icons.Outlined.PhotoCamera)
                    Action("Kembali", { showCameraGuide = false })
                }
            }
        }
    }
}
