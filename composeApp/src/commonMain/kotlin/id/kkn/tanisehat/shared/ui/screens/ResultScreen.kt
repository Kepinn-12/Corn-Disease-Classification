package id.kkn.tanisehat.shared.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.components.*
import id.kkn.tanisehat.shared.ui.theme.*

@Composable
internal fun ResultCard(
    prediction: Prediction, status: ValidationStatus, appearanceWarning: Boolean, onOpen: (Disease) -> Unit,
    onCamera: (() -> Unit)? = null, onGallery: (() -> Unit)? = null,
) {
    val disease = if (status.accepted) prediction.best.disease else null
    val healthy = disease?.category == ConditionCategory.HEALTHY
    val surface = when {
        disease == null -> Mist
        status == ValidationStatus.ACCEPTED_WITH_WARNING -> Amber
        healthy -> Leaf.copy(alpha = .55f)
        else -> Color(0xFFFFEAE6)
    }
    Surface(shape = RoundedCornerShape(23.dp), color = surface) {
        Column(Modifier.fillMaxWidth().padding(Gutter), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hasil pemeriksaan · ${prediction.plant.displayName}", fontWeight = FontWeight.SemiBold)
            if (prediction.plant == PlantType.PADI) Text("Model padi eksperimental", color = Quiet)
            StatusMark(disease, status)
            if (disease == null) {
                if (status == ValidationStatus.INVALID) {
                    SectionLabel("Rekaman Tidak Lengkap", Warning)
                    Text("Skor tersimpan belum cukup untuk menentukan kondisi.")
                } else {
                    SectionLabel(UNCERTAIN_RESULT_TITLE, Warning)
                    Text(ValidationReason.LOW_CONFIDENCE.message().description)
                }
                if (onCamera != null && onGallery != null) PhotoActions(onCamera, onGallery, retry = true)
            } else {
                Text(disease.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Skor prediksi model ${prediction.best.percent}%", fontWeight = FontWeight.Bold)
                Text(disease.info.parts)
                Text(if (status == ValidationStatus.ACCEPTED_WITH_WARNING) {
                    ValidationReason.MODERATE_CONFIDENCE.message().description
                } else {
                    "Hasil ini merupakan identifikasi awal berdasarkan foto dan perlu dikonfirmasi melalui pemeriksaan lebih lanjut."
                })
                Text(disease.info.description)
                if (healthy) Text(disease.info.cause)
            }
        }
    }
    if (appearanceWarning) InfoBox(Icons.Outlined.WarningAmber, OBJECT_WARNING, Amber)
    if (disease != null) {
        Panel {
            SectionLabel("Langkah pertama")
            Text(disease.info.firstStep)
            Expandable(if (healthy) "Perawatan" else "Penanganan") { Text(disease.info.care) }
            Expandable("Pencegahan") { Text(disease.info.prevention) }
            Action(if (healthy) "Lihat panduan perawatan" else "Lihat panduan penanganan",
                { onOpen(disease) }, primary = true)
        }
    }
    Panel {
        if (disease == null) {
            Expandable("Lihat skor prediksi model") { ScoreList(prediction, Warning) }
        } else {
            SectionLabel("Kemungkinan kondisi lainnya")
            ScoreList(prediction, Forest)
        }
    }
    InfoBox(Icons.Outlined.Info, FIELD_NOTE)
}

@Composable
internal fun ScoreList(prediction: Prediction, barColor: Color) {
    Text("Skor menunjukkan pilihan model di antara kelas yang tersedia. Skor tidak mengukur tingkat keparahan.", color = Quiet)
    val scores = prediction.ranked
    var expanded by rememberSaveable { mutableStateOf(false) }
    (if (prediction.plant == PlantType.JAGUNG || expanded) scores else scores.take(3)).forEach { score ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(score.disease.title, Modifier.weight(1f))
            Text("${score.percent}%", fontWeight = FontWeight.SemiBold)
        }
        val progress = remember(score) { Animatable(0f) }
        LaunchedEffect(progress) { progress.animateTo(score.probability, tween(320)) }
        LinearProgressIndicator(progress = { progress.value },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
            color = barColor, trackColor = Cream)
    }
    if (prediction.plant == PlantType.PADI && scores.size > 3) {
        Action(if (expanded) "Tampilkan 3 skor teratas" else "Lihat semua ${scores.size} skor",
            { expanded = !expanded })
    }
    Text(if (prediction.isLegacyCorn()) "Model lama hanya membandingkan tiga penyakit jagung." else prediction.plant.coverage, color = Quiet)
}
