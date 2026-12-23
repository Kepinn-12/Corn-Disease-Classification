package id.kkn.corndisease.shared.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun Settings(largeText: Boolean, changeText: (Boolean) -> Unit, back: () -> Unit) {
    ReadingPage {
        AppTopBar("Pengaturan", back)
        Row(Modifier.fillMaxWidth().toggleable(largeText, role = Role.Switch, onValueChange = changeText)
            .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Perbesar tulisan", style = MaterialTheme.typography.titleMedium)
                Text("Tambahan ukuran di atas pengaturan ponsel.", style = MaterialTheme.typography.bodyMedium, color = MutedText)
            }
            Switch(checked = largeText, onCheckedChange = null)
        }
        HorizontalDivider()
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.CloudOff, null)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Bisa tanpa internet", style = MaterialTheme.typography.titleMedium)
                Text("Pemeriksaan dilakukan di perangkat ini. Riwayat menyimpan hasil tanpa menyimpan foto.", color = MutedText)
            }
        }
        HorizontalDivider()
        Section("Tentang JagungSehat") {
            Text("Aplikasi KKN untuk membantu petani mengenali gejala penyakit pada daun jagung.")
            Text("Model MobileNetV3-Small menggunakan LiteRT dengan gambar RGB 224 × 224 piksel.")
            Text("Model hanya membandingkan karat daun, bercak daun abu-abu, dan hawar daun. Skor di bawah 60% ditandai sebagai keyakinan rendah.")
        }
        HorizontalDivider()
        Section("Sumber data") {
            Credit("Corn Diseases v2 (No tile) · Corn Disease 7 · CC BY 4.0\n" +
                "Seleksi anotasi satu kelas, pelabelan gambar utuh, perubahan ukuran, pembagian kelompok, dan pelatihan lanjutan.\n" +
                "https://universe.roboflow.com/corn-disease-7/corn-diseases-oxojk/dataset/2\n" +
                "https://creativecommons.org/licenses/by/4.0/")
        }
        Section("Kredit foto") {
            Text("Foto dari Wikimedia Commons. Tampilan disesuaikan dengan ukuran layar.", style = MaterialTheme.typography.bodyMedium)
            Credit("Kebun dan daun · Sensitivegut dan Cbaile19 · CC0")
            Credit("Karat daun · University of Georgia Plant Pathology Archive, Bugwood.org · CC BY 3.0 US\n" +
                "https://commons.wikimedia.org/wiki/File:Puccinia_sorghi_Schwein._1538032.jpg")
            Credit("Bercak daun abu-abu · Daren Mueller, Iowa State University, Bugwood.org · CC BY 3.0 US\n" +
                "https://commons.wikimedia.org/wiki/File:Gray_leaf_spot_Cercospora_zeae-maydis_5465607.png\n" +
                "https://creativecommons.org/licenses/by/3.0/us/")
            Credit("Hawar daun · Chroanch · CC BY-SA 4.0\n" +
                "https://commons.wikimedia.org/wiki/File:Northern_corn_leaf_blight.JPG\n" +
                "https://creativecommons.org/licenses/by-sa/4.0/")
        }
    }
}

@Composable
private fun Credit(text: String) {
    SelectionContainer { Text(text, style = MaterialTheme.typography.bodySmall, color = MutedText) }
}
