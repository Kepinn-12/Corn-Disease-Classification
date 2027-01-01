package id.kkn.corndisease.shared

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF244E34)
private val Green = Color(0xFF3F7950)
private val Cream = Color(0xFFF5F6F0)
private val Leaf = Color(0xFFDFEDDC)
private val Ink = Color(0xFF182C20)
private val Quiet = Color(0xFF5A6D60)
private val Stroke = Color(0xFFDBE2D9)
private val Gold = Color(0xFFE7B956)
private val Warning = Color(0xFF795311)
private const val UNCERTAIN_RESULT_TITLE = "Hasil belum meyakinkan"
private val colors = lightColorScheme(
    primary = Forest, onPrimary = Color.White,
    primaryContainer = Leaf, onPrimaryContainer = Ink,
    secondary = Green, secondaryContainer = Leaf,
    background = Cream, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFECF0E9), onSurfaceVariant = Quiet,
    outline = Stroke, error = Color(0xFFBA3F31),
)

private enum class Tab(val title: String, val icon: ImageVector) {
    HOME("Beranda", Icons.Outlined.Home),
    HISTORY("Riwayat", Icons.Outlined.History),
    GUIDE("Panduan", Icons.Outlined.MenuBook)
}

@Composable
fun CornApp(
    scan: ScanUiState,
    history: List<DetectionRecord>,
    historyError: String?,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onAnalyze: () -> Unit,
    onReset: () -> Unit,
    onSelectPlant: (PlantType) -> Unit,
    onClearHistory: () -> Unit,
    onRefreshHistory: () -> Unit,
) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var detail by remember { mutableStateOf<DetectionRecord?>(null) }
    var clearDialog by remember { mutableStateOf(false) }
    MaterialTheme(colorScheme = colors) {
        Scaffold(
            containerColor = Cream,
            topBar = { Header() },
            bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    Tab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item; detail = null },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Forest, selectedTextColor = Forest,
                                indicatorColor = Leaf, unselectedIconColor = Quiet,
                                unselectedTextColor = Quiet,
                            ),
                        )
                    }
                }
            }
        ) { padding ->
            key(tab, detail?.id) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding)
                        .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Spacer(Modifier.height(2.dp))
                    when (tab) {
                        Tab.HOME -> Home(scan, onCamera, onGallery, onAnalyze, onReset, onSelectPlant,
                            onHistory = { tab = Tab.HISTORY })
                        Tab.HISTORY -> {
                            if (detail != null) {
                                TextButton(onClick = { detail = null }) {
                                    Icon(Icons.Filled.ArrowBack, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp)); Text("Kembali ke riwayat")
                                }
                                Text(detail!!.timeText, color = Quiet)
                                ResultCard(detail!!.prediction)
                            } else {
                                History(history, historyError, onRefreshHistory,
                                    onOpen = { detail = it }, onClear = { clearDialog = true })
                            }
                        }
                        Tab.GUIDE -> Guide()
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
        if (clearDialog) {
            AlertDialog(
                onDismissRequest = { clearDialog = false },
                title = { Text("Hapus riwayat?") },
                text = { Text("Semua hasil deteksi yang tersimpan di perangkat akan dihapus.") },
                confirmButton = { TextButton(onClick = {
                    clearDialog = false; onClearHistory()
                }) { Text("Hapus") } },
                dismissButton = { TextButton(onClick = { clearDialog = false }) { Text("Batal") } }
            )
        }
    }
}

@Composable
private fun Header() {
    Surface(color = Cream) {
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(Forest),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Grass, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(27.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("JagungSehat", fontWeight = FontWeight.Bold, fontSize = 21.sp, color = Ink)
                Text("KKN · Deteksi penyakit jagung", fontSize = 11.sp, color = Quiet)
            }
            Surface(shape = RoundedCornerShape(50), color = Leaf) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CloudOff, null, tint = Forest, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Offline", color = Forest, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun Home(
    scan: ScanUiState, onCamera: () -> Unit, onGallery: () -> Unit, onAnalyze: () -> Unit,
    onReset: () -> Unit, onSelectPlant: (PlantType) -> Unit, onHistory: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PlantType.entries.forEach { plant ->
            FilterChip(selected = scan.plant == plant, onClick = { onSelectPlant(plant) },
                enabled = !scan.busy, label = { Text(plant.displayName) })
        }
    }
    if (scan.image == null) {
        Surface(shape = RoundedCornerShape(26.dp), color = Forest) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Spa, null, tint = Gold, modifier = Modifier.size(38.dp))
                Text("Kenali gejala pada\ndaun ${scan.plant.displayName.lowercase()}.", fontSize = 29.sp, lineHeight = 35.sp,
                    color = Color.White, fontWeight = FontWeight.Bold)
                Text("Ambil foto daun yang bergejala. Analisis gambar dilakukan langsung di perangkat.",
                    color = Color(0xFFDDEBDA), fontSize = 14.sp, lineHeight = 22.sp)
            }
        }
    }
    Text(if (scan.image == null) "Deteksi baru" else "Foto daun", fontSize = 22.sp, fontWeight = FontWeight.Bold)
    Panel {
        if (scan.image == null) {
            Box(Modifier.fillMaxWidth().height(152.dp).clip(RoundedCornerShape(16.dp))
                .background(Cream).border(1.dp, Stroke, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.CenterFocusStrong, null, tint = Green, modifier = Modifier.size(45.dp))
                    Text("Belum ada foto", color = Quiet, fontWeight = FontWeight.Medium)
                    Text("Gunakan foto daun yang jelas", color = Quiet, fontSize = 12.sp)
                }
            }
        } else {
            Image(scan.image, contentDescription = "Foto ${scan.plant.displayName} yang dipilih",
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 300.dp)
                    .clip(RoundedCornerShape(16.dp)).background(Cream),
                contentScale = ContentScale.Fit)
        }
        if (scan.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)))
            Text(scan.status.ifBlank { "Memproses..." }, color = Quiet, fontSize = 13.sp)
        }
        if (scan.error != null) {
            InfoBox(Icons.Outlined.Info, scan.error, color = MaterialTheme.colorScheme.errorContainer)
        }
        if (scan.image != null && scan.prediction == null) {
            Button(onClick = onAnalyze, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = !scan.busy, shape = RoundedCornerShape(15.dp)) {
                Icon(Icons.Outlined.AutoAwesome, null); Spacer(Modifier.width(9.dp)); Text("Analisis foto")
            }
        }
        if (scan.prediction != null) {
            OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                enabled = !scan.busy, shape = RoundedCornerShape(15.dp)) {
                Icon(Icons.Outlined.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Deteksi foto lain")
            }
        }
        if (scan.prediction == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onCamera, enabled = !scan.busy, modifier = Modifier.weight(1f)
                    .heightIn(min = 52.dp), shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Outlined.PhotoCamera, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(7.dp)); Text("Kamera")
                }
                OutlinedButton(onClick = onGallery, enabled = !scan.busy, modifier = Modifier.weight(1f)
                    .heightIn(min = 52.dp), shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Outlined.PhotoLibrary, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(7.dp)); Text("Galeri")
                }
            }
        }
    }
    if (scan.prediction != null) {
        ResultCard(scan.prediction, onRetake = onCamera.takeUnless { scan.busy })
        OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)) {
            Text("Lihat riwayat deteksi")
        }
    } else {
        SectionLabel("Agar foto lebih akurat")
        Panel {
            GuideLine(Icons.Outlined.WbSunny, "Cahaya cukup", "Hindari bayangan gelap dan pantulan yang kuat.")
            HorizontalDivider(color = Stroke)
            GuideLine(Icons.Outlined.CropFree, "Fokus pada daun", "Gunakan satu daun, tidak buram, dan penuhi area foto.")
        }
        InfoBox(Icons.Outlined.Info, if (scan.plant == PlantType.JAGUNG) "Model mengenali 3 penyakit saja. Model ini belum dapat mengenali daun sehat atau gambar di luar ketiga kelas." else "Model mengenali 10 kondisi padi. Hasil merupakan dugaan awal, bukan diagnosis pasti.")
    }
}

@Composable
private fun ResultCard(prediction: Prediction, onRetake: (() -> Unit)? = null) {
    val best = prediction.best
    val disease = prediction.suggestedDisease
    SectionLabel("Hasil analisis")
    Surface(shape = RoundedCornerShape(23.dp), color = if (disease == null) Color(0xFFFFF2D8) else Leaf) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (disease != null) {
                Text("Dugaan awal", color = Forest, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(disease.title, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${best.percent}%", color = Forest, fontSize = 35.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(10.dp))
                    Text("Skor model", color = Quiet, fontSize = 13.sp)
                }
            } else {
                Text(UNCERTAIN_RESULT_TITLE, color = Warning, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Panel {
        SectionLabel("Langkah setelah pemeriksaan")
        if (disease == null) {
            GuideLine(Icons.Outlined.PhotoCamera, "Perjelas foto daun",
                "Ambil ulang foto dari dekat dengan cahaya yang cukup. Pastikan gejala tampak tajam.")
            GuideLine(Icons.Outlined.Info, "Jika hasil masih meragukan",
                "Tunjukkan foto daun dan tanaman utuh kepada penyuluh pertanian setempat.")
            if (onRetake != null) {
                Button(onClick = onRetake, modifier = Modifier.fillMaxWidth()) { Text("Ambil ulang foto") }
            }
        } else {
            GuideLine(Icons.Outlined.Search, "Cocokkan gejalanya", disease.symptoms)
            GuideLine(Icons.Outlined.CheckCircle, "Yang bisa dilakukan sekarang", disease.fieldCheck)
            GuideLine(Icons.Outlined.Info, "Kapan perlu bantuan",
                "Jika bercak bertambah atau muncul di beberapa tanaman, hubungi penyuluh. " +
                    "Bawa foto dan catatan umur tanaman untuk membantu menentukan penanganan.")
            GuideLine(Icons.Outlined.Spa, if (disease == Disease.RICE_HEALTHY) "Perawatan" else "Pencegahan setelah kondisi dikonfirmasi", disease.prevention)
        }
    }
    Panel {
        Text("Skor per kelas", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        prediction.ranked.forEach { score ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(score.disease.title, fontSize = 13.sp)
                Text("${score.percent}%", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            LinearProgressIndicator(progress = { score.probability },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)),
                color = if (score == best) Forest else Color(0xFF95B49A), trackColor = Cream)
        }
    }
    InfoBox(Icons.Outlined.Info, "Model hanya membandingkan tiga penyakit. " +
        "Minta konfirmasi penyuluh sebelum menentukan perlakuan, termasuk penyemprotan.")
}

@Composable
private fun History(records: List<DetectionRecord>, error: String?, onRefresh: () -> Unit,
                    onOpen: (DetectionRecord) -> Unit, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Riwayat deteksi", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Tersimpan di perangkat ini", color = Quiet, fontSize = 13.sp)
        }
        if (records.isNotEmpty()) IconButton(onClick = onClear) {
            Icon(Icons.Outlined.DeleteOutline, "Hapus semua riwayat", tint = Quiet)
        }
    }
    if (error != null) {
        InfoBox(Icons.Outlined.Info, error)
        TextButton(onClick = onRefresh) { Text("Muat ulang") }
    }
    if (records.isEmpty()) {
        Panel {
            Box(Modifier.fillMaxWidth().height(155.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(Icons.Outlined.History, null, tint = Green, modifier = Modifier.size(40.dp))
                    Text("Belum ada riwayat", fontWeight = FontWeight.SemiBold)
                    Text("Hasil analisis akan muncul di sini.", fontSize = 13.sp, color = Quiet)
                }
            }
        }
    } else {
        Text("${records.size} hasil terbaru", color = Quiet, fontSize = 13.sp)
        records.forEach { record ->
            val disease = record.prediction.suggestedDisease
            Surface(onClick = { onOpen(record) }, color = Color.White, shape = RoundedCornerShape(19.dp)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(45.dp).clip(RoundedCornerShape(13.dp)).background(Leaf), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Grass, null, tint = Forest)
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(disease?.title ?: UNCERTAIN_RESULT_TITLE, fontWeight = FontWeight.SemiBold,
                            color = if (disease == null) Warning else Ink)
                        Text(record.timeText, color = Quiet, fontSize = 12.sp)
                    }
                    if (disease != null) {
                        Text("${record.prediction.best.percent}%", fontWeight = FontWeight.Bold, color = Forest)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = Quiet)
                }
            }
        }
    }
    Text("Foto asli tidak disimpan di riwayat. Maksimal 100 hasil terbaru.", fontSize = 12.sp, color = Quiet)
}

@Composable
private fun Guide() {
    Text("Panduan", fontSize = 26.sp, fontWeight = FontWeight.Bold)
    Text("Mengambil foto dan memahami hasil model.", color = Quiet)
    Panel {
        GuideLine(Icons.Outlined.PhotoCamera, "1. Siapkan foto", "Pilih daun jagung bergejala yang terang, tajam, dan tidak tertutup objek lain.")
        HorizontalDivider(color = Stroke)
        GuideLine(Icons.Outlined.AutoAwesome, "2. Analisis", "Gunakan kamera atau galeri, lalu tekan Analisis foto.")
        HorizontalDivider(color = Stroke)
        GuideLine(Icons.Outlined.Assessment, "3. Ikuti langkah setelah pemeriksaan",
            "Cocokkan gejala dengan kondisi tanaman. Ambil foto ulang jika hasil belum meyakinkan.")
    }
    SectionLabel("Penyakit yang dikenali")
    Disease.entries.filter { !it.modelLabel.startsWith("rice_") }.forEach { disease ->
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Spa, null, tint = Green, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(disease.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(disease.subtitle, fontSize = 12.sp, color = Quiet)
                }
            }
            Text(disease.symptoms, color = Quiet, lineHeight = 21.sp)
        }
    }
    SectionLabel("Tentang model")
    Panel {
        Text("MobileNetV3-Small", fontWeight = FontWeight.Bold)
        Text("Fine-tuning · LiteRT · 224 × 224 RGB", color = Quiet, fontSize = 13.sp)
        Text("85,88% akurasi pengujian pada 170 citra dataset evaluasi. Performa di lapangan dapat berbeda.",
            color = Quiet, lineHeight = 21.sp)
        Text("Dataset: Corn Diseases v2 (No tile), Corn Disease 7 — CC BY 4.0.",
            color = Quiet, fontSize = 12.sp, lineHeight = 18.sp)
        Text("universe.roboflow.com/corn-disease-7/corn-diseases-oxojk/dataset/2",
            fontSize = 12.sp, color = Forest, lineHeight = 18.sp)
    }
    InfoBox(Icons.Outlined.Info, "Gunakan aplikasi sebagai bantuan awal, bukan pengganti pemeriksaan ahli pertanian.")
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Ink)
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun GuideLine(icon: ImageVector, title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Leaf),
            contentAlignment = Alignment.Center) { Icon(icon, null, tint = Forest) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(description, color = Quiet, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun InfoBox(icon: ImageVector, message: String, color: Color = Color(0xFFE7EEE2)) {
    Surface(shape = RoundedCornerShape(15.dp), color = color) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = Forest, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(message, color = Ink, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}
