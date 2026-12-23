package id.kkn.corndisease.shared.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import id.kkn.corndisease.shared.Disease

private val Disease.reference: Artwork
    get() = when (this) {
        Disease.RUST -> Artwork.RUST
        Disease.GRAY_LEAF_SPOT -> Artwork.SPOT
        Disease.BLIGHT -> Artwork.BLIGHT
    }

@Composable
internal fun Guide(open: (Disease) -> Unit) {
    ReadingPage {
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Panduan", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            Text("Bandingkan gejala pada daun dengan tiga contoh penyakit ini.", color = MutedText)
        }
        Column {
            Disease.entries.forEach { disease ->
                HorizontalDivider()
                DiseaseListItem(disease) { open(disease) }
            }
            HorizontalDivider()
        }
        Section("Cara mengambil foto") {
            Text("1. Pilih satu daun yang bergejala dan cari tempat dengan cahaya merata.")
            Text("2. Dekatkan kamera hingga daun memenuhi foto. Hindari bayangan dan pantulan.")
            Text("3. Ketuk layar untuk memfokuskan kamera. Jika bercak terlihat jelas, tekan “Periksa sekarang” di pratinjau.")
        }
        Notice("Model selalu memilih salah satu dari tiga penyakit. Daun sehat, penyakit lain, dan objek lain tidak dapat dikenali.")
    }
}

@Composable
private fun DiseaseListItem(disease: Disease, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = open)
        .padding(vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Photo(disease.reference, null, Modifier.fillMaxWidth(.26f).aspectRatio(.85f)
            .clip(MaterialTheme.shapes.medium))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(disease.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Outlined.ChevronRight, null)
            }
            Text(disease.symptoms, color = MutedText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun DiseaseDetail(disease: Disease, back: () -> Unit, start: () -> Unit) {
    ReadingPage {
        AppTopBar("Panduan penyakit", back)
        Photo(disease.reference, "Contoh gejala ${disease.title.lowercase()} pada daun jagung",
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large), ContentScale.FillWidth)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(disease.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
            Text(disease.subtitle, color = MutedText)
        }
        HorizontalDivider()
        DiseaseAdvice(disease)
        HarvestButton("Periksa daun lain", Icons.Outlined.PhotoCamera, start)
    }
}
