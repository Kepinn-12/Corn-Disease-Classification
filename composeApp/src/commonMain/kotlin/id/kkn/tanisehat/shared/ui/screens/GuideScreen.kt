package id.kkn.tanisehat.shared.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.components.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.theme.*

@Composable
internal fun Guide(plant: PlantType, onPlant: (PlantType) -> Unit, onOpen: (Disease) -> Unit) {
    val conditions = Disease.forPlant(plant)
    val rice = plant == PlantType.PADI
    var search by rememberSaveable(plant) { mutableStateOf("") }
    Text("Panduan Tanaman", style = type.headlineSmall)
    PlantSelector(plant, onSelect = {
        search = ""
        onPlant(it)
    })
    SectionLabel("Katalog ${plant.displayName} · ${conditions.size} kondisi")
    Text(plant.coverage)
    OutlinedTextField(value = search, onValueChange = { search = it },
        modifier = Modifier.fillMaxWidth(), shape = Curve, singleLine = true, placeholder = { Text("Cari kondisi") },
        leadingIcon = { Icon(Icons.Outlined.Search, "Cari nama kondisi") },
        trailingIcon = {
            if (search.isNotEmpty()) IconButton(onClick = { search = "" }) {
                Icon(Icons.Outlined.Clear, "Hapus pencarian")
            }
        })
    val matches = conditions.filter { it.title.contains(search.trim(), ignoreCase = true) }
    if (matches.isEmpty()) Text("Nama tidak ditemukan. Coba kata lain.")
    matches.forEach { disease ->
        ClickablePanel({ onOpen(disease) }) {
            CategoryArt(disease)
            SectionLabel(disease.title)
            Text("${disease.category.title} · ${disease.info.parts}", color = Forest)
            Text(disease.info.description, color = Quiet)
        }
    }
    Panel {
        SectionLabel("Cara menggunakan aplikasi")
        Text("Pilih ${plant.displayName} di Beranda. Buka kamera atau galeri. Cek pratinjau dan pesan kualitas sebelum menekan Periksa sekarang.")
        Expandable("Cara mengambil foto") {
            Text(plant.photoTip)
            Text(FOCUS_TIP)
        }
        Expandable("Cara membaca hasil") {
            Text("Model membandingkan foto dengan kelas yang tersedia. Skor tinggi tidak menjamin hasil benar dan tidak mengukur keparahan.")
            Text("Cocokkan ciri di kebun. Bila ragu, ulangi foto atau hubungi penyuluh. Hasil yang belum meyakinkan tidak masuk riwayat.")
        }
    }
    Panel {
        Expandable("Informasi model AI") {
            Text("Pemeriksaan kesehatan tanaman berbasis AI.")
            Text("LiteRT · RGB 224 × 224 · Analisis langsung di perangkat")
            Text(if (rice) "Model padi eksperimental. Metrik uji independen belum tersedia."
                else "MobileNetV3-Small · 783 dari 837 foto uji internal diprediksi benar (93,55%). Hasil di kebun dapat berbeda.")
        }
        Expandable("Keterbatasan model") {
            Text(plant.coverage)
            Text("Pemeriksaan cahaya, ketajaman, warna dan pola foto belum bisa memastikan jenis tanaman. Objek lain tetap bisa mendapat skor tinggi.")
            Text(FIELD_NOTE)
        }
        Expandable("Sumber informasi") {
            Text(if (rice) "Dataset padi · Hasan, Hossain dan Biswas · CC BY 4.0 · DOI 10.17632/n8jpkpfz5p.1"
                else "Corn Diseases v2 (No tile) · Corn Disease 7 · CC BY 4.0\nhttps://universe.roboflow.com/corn-disease-7/corn-diseases-oxojk/dataset/2")
            Text(if (rice) "Panduan merujuk Kementan, IRRI dan mitra, serta publikasi penyuluhan pertanian."
                else "Panduan merujuk University of Minnesota Extension.")
            Text("Buka kartu kondisi untuk membaca rujukan lengkap.")
        }
    }
}
