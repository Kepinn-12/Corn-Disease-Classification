package id.kkn.corndisease.shared.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import id.kkn.corndisease.shared.Disease
import id.kkn.corndisease.shared.Prediction

@Composable
internal fun PredictionResult(
    prediction: Prediction, back: () -> Unit, guide: (Disease) -> Unit, startOver: () -> Unit,
    image: ImageBitmap? = null, time: String? = null, historyError: String? = null,
    openHistory: (() -> Unit)? = null
) {
    val best = prediction.best
    val disease = best.disease
    ReadingPage {
        AppTopBar(if (time == null) "Hasil pemeriksaan" else "Detail riwayat", back)
        if (image != null) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val height = maxWidth * (image.height.toFloat() / image.width)
                ScanPhoto(image, Modifier.height(height.coerceIn(160.dp, 310.dp)))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (time != null) Text(time, color = MutedText)
            Text("Prediksi utama", style = MaterialTheme.typography.bodyMedium, color = MutedText)
            Text(disease.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
            Text("Skor model ${best.percent}%", style = MaterialTheme.typography.titleMedium)
        }
        if (prediction.lowConfidence) {
            Notice("Keyakinan rendah. Ambil ulang foto yang lebih jelas atau minta konfirmasi penyuluh pertanian.",
                alert = true)
        }
        Text("Ini prediksi awal, bukan diagnosis pasti. Model hanya membandingkan tiga penyakit dan tidak mengenali daun sehat.",
            style = MaterialTheme.typography.bodyMedium, color = MutedText)
        if (historyError != null) Notice(historyError, alert = true)
        HorizontalDivider()
        DiseaseAdvice(disease)
        SecondaryButton("Lihat panduan penyakit", Icons.AutoMirrored.Outlined.MenuBook) { guide(disease) }
        ScoreDetails(prediction)
        HarvestButton("Periksa daun lain", Icons.Outlined.PhotoCamera, startOver)
        if (openHistory != null) {
            TextButton(onClick = openHistory, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                ActionLabel("Lihat riwayat", Icons.Outlined.History)
            }
        }
    }
}

@Composable
internal fun DiseaseAdvice(disease: Disease) {
    Section("Ciri umum") { Text(disease.symptoms) }
    Section("Langkah berikutnya") {
        disease.actions.forEachIndexed { index, action ->
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${index + 1}.", style = MaterialTheme.typography.titleMedium)
                Text(action)
            }
        }
    }
}

@Composable
private fun ScoreDetails(prediction: Prediction) {
    var expanded by rememberSaveable(prediction) { mutableStateOf(false) }
    Column {
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().semantics {
            stateDescription = if (expanded) "Terbuka" else "Tertutup"
        }.clickable(role = Role.Button) { expanded = !expanded }.heightIn(min = 58.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Detail skor model", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
        }
        if (expanded) {
            prediction.ranked.forEach { score ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(score.disease.title, Modifier.weight(1f))
                    Text("${score.percent}%", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        HorizontalDivider()
    }
}
