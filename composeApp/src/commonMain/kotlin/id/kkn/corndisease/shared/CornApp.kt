package id.kkn.corndisease.shared

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

private val Forest = Color(0xFF244E34)
private val Green = Color(0xFF3F7950)
private val Cream = Color(0xFFF5F6F0)
private val Leaf = Color(0xFFDFEDDC)
private val Ink = Color(0xFF182C20)
private val Quiet = Color(0xFF5A6D60)
private val Stroke = Color(0xFFDBE2D9)
private val Gold = Color(0xFFE7B956)
private val Warning = Color(0xFF795311)
private const val UNCERTAIN_RESULT_TITLE = "Hasil pemeriksaan belum meyakinkan."
private val colors = lightColorScheme(
    primary = Forest, onPrimary = Color.White,
    primaryContainer = Leaf, onPrimaryContainer = Ink,
    secondary = Green, secondaryContainer = Leaf,
    background = Cream, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFECF0E9), onSurfaceVariant = Quiet,
    outline = Stroke, error = Color(0xFFBA3F31),
)

private val Tab.icon get() = when (this) {
    Tab.HOME -> Icons.Outlined.Home
    Tab.HISTORY -> Icons.Outlined.History
    Tab.GUIDE -> Icons.AutoMirrored.Outlined.MenuBook
}

private val navigationSaver = Saver<NavigationState, String>(
    save = { Json.encodeToString(NavigationState.serializer(), it) },
    restore = { Json.decodeFromString(NavigationState.serializer(), it) },
)

@Composable
fun CornApp(
    scan: ScanUiState,
    history: List<DetectionRecord>,
    historyError: String?,
    backHandler: @Composable (Boolean, () -> Unit) -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onAnalyze: (Boolean) -> Unit,
    onReset: () -> Unit,
    onSelectPlant: (PlantType) -> Unit,
    onClearHistory: () -> Unit,
    onRefreshHistory: () -> Unit,
) {
    var nav by rememberSaveable(stateSaver = navigationSaver) { mutableStateOf(NavigationState()) }
    var clearDialog by rememberSaveable { mutableStateOf(false) }
    val screens = rememberSaveableStateHolder()
    val historyScroll = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val detail = nav.detail
    val back: () -> Unit = {
        if (nav.tab == Tab.HOME && detail == null) onReset() else nav = nav.back()
    }
    backHandler(nav.tab != Tab.HOME || detail != null || scan.image != null || scan.busy, back)
    val open: (Disease) -> Unit = {
        screens.removeState("${nav.tab}-${it.name}")
        nav = nav.open(it)
    }
    MaterialTheme(colorScheme = colors) {
        Scaffold(
            containerColor = Cream,
            topBar = { Header() },
            bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    Tab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = nav.tab == item,
                            onClick = {
                                nav = if (nav.tab == item && (detail != null ||
                                    (item == Tab.HISTORY && nav.recordId != null))) nav.back()
                                else nav.copy(tab = item)
                            },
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
            val body = Modifier.fillMaxSize().padding(padding)
            when {
                detail != null -> screens.SaveableStateProvider("${nav.tab}-${detail.name}") {
                    Page(body) {
                        BackButton("Kembali", back)
                        ConditionDetail(detail)
                    }
                }
                nav.tab == Tab.HISTORY && nav.recordId != null -> {
                    val record = history.firstOrNull { it.id == nav.recordId }
                    screens.SaveableStateProvider("record") {
                        key(nav.recordId) {
                            Page(body) {
                                BackButton("Kembali ke riwayat", back)
                                if (record != null) {
                                    Text(record.timeText, color = Quiet)
                                    ResultCard(record.prediction, open)
                                } else {
                                    Text(historyError ?: "Hasil belum tersedia. Periksa kembali daftar riwayat.")
                                }
                            }
                        }
                    }
                }
                nav.tab == Tab.HISTORY -> {
                    val records = remember(history, nav.filter) { nav.filtered(history) }
                    LazyColumn(body, state = historyScroll, contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        item {
                            HistoryHeader(history.isNotEmpty(), historyError, onRefreshHistory,
                                onClear = { clearDialog = true }, filter = nav.filter,
                                onFilter = {
                                    nav = nav.copy(filter = it)
                                    scope.launch { historyScroll.scrollToItem(0) }
                                })
                        }
                        if (records.isEmpty()) item {
                            Panel {
                                SectionLabel("Belum ada riwayat" + (nav.filter?.let { " ${it.displayName}" } ?: ""))
                                Text("Hasil pemeriksaan akan muncul di sini.", color = Quiet)
                            }
                        }
                        items(records, key = { it.id }) { record ->
                            HistoryCard(record) {
                                screens.removeState("record")
                                nav = nav.copy(recordId = record.id)
                            }
                        }
                        item { Text("Maksimal 100 hasil terbaru untuk semua tanaman. Foto asli tidak disimpan.", color = Quiet) }
                    }
                }
                nav.tab == Tab.GUIDE -> screens.SaveableStateProvider("guide") {
                    Page(body) {
                        Guide(nav.guidePlant, { nav = nav.copy(guidePlant = it) }, open)
                    }
                }
                else -> screens.SaveableStateProvider("home") {
                    key(scan.plant, scan.image != null, scan.prediction != null) {
                        Page(body) {
                            Home(scan, onCamera, onGallery, onAnalyze, onReset, onSelectPlant,
                                onHistory = {
                                    scope.launch { historyScroll.scrollToItem(0) }
                                    nav = nav.copy(tab = Tab.HISTORY, filter = null, recordId = null, historyDetail = null)
                                },
                                onGuide = {
                                    screens.removeState("guide")
                                    nav = nav.copy(tab = Tab.GUIDE, guidePlant = scan.plant, guideDetail = null)
                                },
                                onOpen = open)
                        }
                    }
                }
            }
        }
        if (clearDialog) {
            AlertDialog(
                onDismissRequest = { clearDialog = false },
                title = { Text("Hapus semua riwayat?") },
                text = { Text("Semua hasil Jagung dan Padi di perangkat ini akan dihapus, termasuk yang tidak terlihat karena filter.") },
                confirmButton = { TextButton(onClick = {
                    clearDialog = false
                    onClearHistory()
                }) { Text("Hapus semua") } },
                dismissButton = { TextButton(onClick = { clearDialog = false }) { Text("Batal") } }
            )
        }
    }
}

@Composable
private fun Page(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
}

@Composable
private fun BackButton(label: String, onBack: () -> Unit) {
    TextButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
        Spacer(Modifier.width(8.dp))
        Text(label)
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
                Text("JagungSehat", fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 26.sp, color = Ink)
                Text("KKN · Deteksi penyakit jagung dan padi", fontSize = 13.sp, lineHeight = 18.sp, color = Quiet)
            }
            Surface(shape = RoundedCornerShape(50), color = Leaf) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CloudOff, null, tint = Forest, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Offline", color = Forest, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private val PlantType.coverage get() = when (this) {
    PlantType.JAGUNG -> "Model membandingkan 3 penyakit daun jagung. Belum ada kelas jagung sehat."
    PlantType.PADI -> "Model membandingkan 10 kondisi padi, meliputi 8 penyakit, 1 hama dan 1 kondisi sehat."
}

private val PlantType.photoTip get() = when (this) {
    PlantType.JAGUNG -> "Foto satu daun jagung dari dekat. Sertakan tepi bercak dan bagian daun di sekitarnya."
    PlantType.PADI -> "Foto bagian yang bergejala. Pilih daun, pelepah dekat air atau pangkal malai. Untuk dugaan blas leher, sertakan leher malai."
}

private const val FIELD_NOTE = "Daun kuning, layu atau kering juga bisa disebabkan kekurangan air atau gangguan hara. " +
    "Aplikasi belum mengenali kekeringan. Konfirmasikan gejala dengan penyuluh sebelum bertindak. Jangan menyemprot hanya berdasarkan foto."

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlantSelector(plant: PlantType?, enabled: Boolean = true, onSelect: (PlantType) -> Unit,
                          onAll: (() -> Unit)? = null) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onAll != null) FilterChip(selected = plant == null, onClick = onAll,
            modifier = Modifier.heightIn(min = 48.dp), label = { Text("Semua") })
        PlantType.entries.forEach {
            FilterChip(selected = plant == it, onClick = { onSelect(it) }, enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp), label = { Text(it.displayName, fontSize = 16.sp) })
        }
    }
}

@Composable
private fun Action(label: String, onClick: () -> Unit, primary: Boolean = false, icon: ImageVector? = null) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    val shape = RoundedCornerShape(15.dp)
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(icon, null)
            Spacer(Modifier.width(8.dp))
        }
        Text(label, fontSize = 16.sp)
    }
    if (primary) Button(onClick, modifier, shape = shape, content = content)
    else OutlinedButton(onClick, modifier, shape = shape, content = content)
}

@Composable
private fun PhotoActions(onCamera: () -> Unit, onGallery: () -> Unit, retry: Boolean) {
    Action(if (retry) "Ambil ulang foto" else "Buka kamera", onCamera, primary = !retry, icon = Icons.Outlined.PhotoCamera)
    Action(if (retry) "Pilih foto lain" else "Pilih dari galeri", onGallery, icon = Icons.Outlined.PhotoLibrary)
}

@Composable
private fun Home(
    scan: ScanUiState, onCamera: () -> Unit, onGallery: () -> Unit, onAnalyze: (Boolean) -> Unit,
    onReset: () -> Unit, onSelectPlant: (PlantType) -> Unit, onHistory: () -> Unit,
    onGuide: () -> Unit, onOpen: (Disease) -> Unit,
) {
    val plant = scan.plant
    val name = plant.displayName
    val quality = scan.quality
    var confirm by rememberSaveable { mutableStateOf(false) }
    PlantSelector(plant, !scan.busy, onSelectPlant)
    if (scan.image == null && !scan.busy) {
        Surface(shape = RoundedCornerShape(26.dp), color = Forest) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Spa, null, tint = Gold, modifier = Modifier.size(38.dp))
                Text(if (plant == PlantType.JAGUNG) "Periksa daun jagung" else "Periksa tanaman padi",
                    fontSize = 28.sp, lineHeight = 34.sp, color = Color.White, fontWeight = FontWeight.Bold)
                Text(plant.photoTip, color = Color.White)
            }
        }
    }
    Panel {
        if (scan.image != null) {
            SectionLabel(if (scan.prediction == null) "Pratinjau · $name" else "Foto · $name")
            Image(scan.image, contentDescription = "Foto $name yang dipilih",
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = if (scan.prediction == null) 280.dp else 190.dp)
                    .clip(RoundedCornerShape(16.dp)).background(Cream), contentScale = ContentScale.Fit)
        }
        if (scan.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(scan.stage.title, color = Quiet)
        }
        scan.error?.let { InfoBox(Icons.Outlined.Info, it, MaterialTheme.colorScheme.errorContainer) }
        if (!scan.busy && scan.prediction == null) {
            if (quality != null) {
                InfoBox(Icons.Outlined.Info, quality.status.message,
                    if (quality.status == ImageQualityStatus.ACCEPTABLE) Leaf else Color(0xFFECEFF1))
                if (!quality.blocked) Action("Analisis Foto $name", {
                    if (quality.needsConfirmation) confirm = true else onAnalyze(false)
                }, primary = true)
            }
            PhotoActions(onCamera, onGallery, retry = scan.image != null || scan.error != null)
            if (scan.image != null) Action("Batalkan pemeriksaan", onReset)
        }
    }
    if (scan.prediction != null) {
        ResultCard(scan.prediction, onOpen, onCamera, onGallery)
        Action("Periksa foto lain", onReset, primary = true)
        Action("Lihat riwayat", onHistory)
    } else if (!scan.busy) {
        InfoBox(Icons.Outlined.Info, plant.coverage)
        Action("Lihat panduan $name", onGuide)
        Panel {
            SectionLabel("Agar foto jelas")
            if (scan.image != null) Text(plant.photoTip)
            Text("Gunakan cahaya merata, hindari pantulan dan tahan kamera sampai gambar tajam.")
        }
    }
    if (confirm && quality?.needsConfirmation == true && !scan.busy) {
        Dialog(onDismissRequest = { confirm = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("Periksa kembali foto $name")
                    Text(quality.status.message)
                    Text("Pastikan foto yang dipilih merupakan bagian tanaman jagung atau padi sesuai pilihan Anda.")
                    Action("Ambil foto ulang", { confirm = false; onCamera() }, primary = true)
                    Action("Pilih dari galeri", { confirm = false; onGallery() })
                    Action("Tetap analisis", { confirm = false; onAnalyze(true) })
                }
            }
        }
    }
}

@Composable
private fun ResultCard(
    prediction: Prediction, onOpen: (Disease) -> Unit,
    onCamera: (() -> Unit)? = null, onGallery: (() -> Unit)? = null,
) {
    val disease = prediction.suggestedDisease
    val healthy = disease?.category == ConditionCategory.HEALTHY
    val surface = when {
        disease == null -> Color(0xFFFFF2D8)
        healthy -> Leaf
        else -> Color(0xFFFFE9E3)
    }
    Surface(shape = RoundedCornerShape(23.dp), color = surface) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hasil pemeriksaan · ${prediction.plant.displayName}", fontWeight = FontWeight.SemiBold)
            if (disease == null) {
                SectionLabel(UNCERTAIN_RESULT_TITLE, Warning)
                Text("Silakan ambil foto ulang dari jarak yang lebih dekat dengan pencahayaan yang cukup.")
                if (onCamera != null && onGallery != null) PhotoActions(onCamera, onGallery, retry = true)
            } else {
                Text("Dugaan awal · ${disease.category.title}", color = if (healthy) Forest else Color(0xFF903220))
                Text(disease.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Skor model ${prediction.best.percent}%", fontWeight = FontWeight.Bold)
                Text(disease.info.parts)
                if (healthy) {
                    Text(disease.info.description)
                    Text(disease.info.cause)
                }
            }
        }
    }
    if (disease != null) {
        Panel {
            SectionLabel("Langkah pertama")
            Text(disease.info.firstStep)
            Action(if (healthy) "Lihat panduan perawatan" else "Lihat panduan penanganan",
                { onOpen(disease) }, primary = true)
        }
    }
    Panel {
        SectionLabel("Skor prediksi model")
        Text("Skor menunjukkan pilihan model di antara kelas yang tersedia. Skor tidak mengukur tingkat keparahan.", color = Quiet)
        val scores = prediction.ranked
        var expanded by rememberSaveable { mutableStateOf(false) }
        (if (expanded) scores else scores.take(3)).forEach { score ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(score.disease.title, Modifier.weight(1f))
                Text("${score.percent}%", fontWeight = FontWeight.SemiBold)
            }
            LinearProgressIndicator(progress = { score.probability },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                color = if (disease == null) Warning else Forest, trackColor = Cream)
        }
        if (scores.size > 3) {
            Action(if (expanded) "Tampilkan 3 skor teratas" else "Lihat semua ${scores.size} skor",
                { expanded = !expanded })
        }
        Text(prediction.plant.coverage, color = Quiet)
    }
    InfoBox(Icons.Outlined.Info, FIELD_NOTE)
}

@Composable
private fun HistoryHeader(
    hasRecords: Boolean, error: String?, onRefresh: () -> Unit, onClear: () -> Unit,
    filter: PlantType?, onFilter: (PlantType?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Riwayat pemeriksaan", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
            if (hasRecords) IconButton(onClick = onClear) {
                Icon(Icons.Outlined.DeleteOutline, "Hapus semua riwayat Jagung dan Padi", tint = Quiet)
            }
        }
        PlantSelector(filter, onSelect = onFilter, onAll = { onFilter(null) })
        if (error != null) {
            InfoBox(Icons.Outlined.Info, error)
            Action("Muat ulang", onRefresh)
        }
    }
}

@Composable
private fun HistoryCard(record: DetectionRecord, onClick: () -> Unit) {
    val prediction = record.prediction
    val disease = prediction.suggestedDisease
    ClickablePanel(onClick) {
        Text(prediction.plant.displayName, color = Forest, fontWeight = FontWeight.Bold)
        SectionLabel(disease?.title ?: UNCERTAIN_RESULT_TITLE, if (disease == null) Warning else Ink)
        if (disease != null) Text("${disease.category.title} · Skor ${prediction.best.percent}%")
        Text(record.timeText, color = Quiet)
    }
}

@Composable
private fun Guide(plant: PlantType, onPlant: (PlantType) -> Unit, onOpen: (Disease) -> Unit) {
    val conditions = Disease.forPlant(plant)
    val rice = plant == PlantType.PADI
    var search by rememberSaveable(plant) { mutableStateOf("") }
    SectionLabel("Panduan tanaman")
    PlantSelector(plant, onSelect = {
        search = ""
        onPlant(it)
    })
    Panel {
        SectionLabel("Cara menggunakan aplikasi")
        Text("Pilih ${plant.displayName} di Beranda. Buka kamera atau galeri. Cek pratinjau dan pesan kualitas sebelum menekan Analisis Foto ${plant.displayName}.")
        Expandable("Cara mengambil foto") {
            Text(plant.photoTip)
            Text("Gunakan cahaya merata. Dekatkan kamera sampai bagian yang diperiksa memenuhi foto dan tampak tajam.")
        }
        Expandable("Cara membaca hasil") {
            Text("Model membandingkan foto dengan kelas yang tersedia. Skor tinggi tidak menjamin hasil benar dan tidak mengukur keparahan.")
            Text("Cocokkan ciri di kebun. Bila ragu, ulangi foto atau hubungi penyuluh.")
        }
    }
    SectionLabel("Katalog ${plant.displayName} · ${conditions.size} kondisi")
    Text(plant.coverage)
    if (rice) OutlinedTextField(value = search, onValueChange = { search = it },
        modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Cari nama kondisi") },
        trailingIcon = {
            if (search.isNotEmpty()) IconButton(onClick = { search = "" }) {
                Icon(Icons.Outlined.Clear, "Hapus pencarian")
            }
        })
    val matches = conditions.filter { it.title.contains(search.trim(), ignoreCase = true) }
    if (matches.isEmpty()) Text("Nama tidak ditemukan. Coba kata lain.")
    matches.forEach { disease ->
        ClickablePanel({ onOpen(disease) }) {
            SectionLabel(disease.title)
            Text("${disease.category.title} · ${disease.info.parts}", color = Forest)
            Text(disease.info.description, color = Quiet)
        }
    }
    Panel {
        Expandable("Informasi model AI") {
            Text("LiteRT · RGB 224 × 224 · Analisis langsung di perangkat")
            Text(if (rice) "Model padi eksperimental. Metrik uji independen belum tersedia."
                else "MobileNetV3-Small · 156 dari 170 foto uji dataset diprediksi benar (91,76%). Hasil di kebun dapat berbeda.")
        }
        Expandable("Keterbatasan model") {
            Text(plant.coverage)
            Text("Pemeriksaan kualitas hanya memperkirakan cahaya, warna dan ketajaman. Objek lain tetap bisa mendapat skor tinggi.")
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

@Composable
private fun ConditionDetail(disease: Disease) {
    val info = disease.info
    val healthy = disease.category == ConditionCategory.HEALTHY
    Panel {
        Text("${disease.plant.displayName} · ${disease.category.title}", color = Forest)
        Text(disease.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(info.description)
        Text("Bagian yang diperiksa", fontWeight = FontWeight.Bold)
        Text(info.parts)
        SectionLabel("Langkah pertama")
        Text(info.firstStep)
    }
    Panel {
        Expandable(if (healthy) "Makna hasil sehat" else "Penyebab") {
            Text(info.cause)
            info.scientificName?.let { Text("Nama ilmiah penyebab · $it", color = Quiet) }
        }
        Expandable(if (healthy) "Tanda yang perlu dipantau" else "Ciri-ciri") { Text(info.signs) }
        Expandable("Pemeriksaan lapangan") { Text(info.inspect) }
        Expandable(if (healthy) "Perawatan rutin" else "Cara mengatasi") { Text(info.care) }
        Expandable(if (healthy) "Pemeriksaan berkala" else "Pencegahan") { Text(info.prevention) }
        Expandable("Kapan menghubungi penyuluh?") { Text(info.consult) }
        Expandable("Referensi") { info.references.forEach { Text(it, color = Quiet) } }
    }
    InfoBox(Icons.Outlined.Info, FIELD_NOTE)
}

@Composable
private fun Expandable(label: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = Stroke)
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(label, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                if (expanded) "Tutup" else "Buka")
        }
        if (expanded) content()
    }
}

@Composable
private fun ClickablePanel(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(onClick = onClick, color = Color.White, shape = RoundedCornerShape(19.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
            Icon(Icons.Outlined.ChevronRight, "Buka detail", tint = Forest)
        }
    }
}

@Composable
private fun SectionLabel(text: String, color: Color = Ink) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = color, lineHeight = 25.sp)
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun InfoBox(icon: ImageVector, message: String, color: Color = Color(0xFFE7EEE2)) {
    Surface(shape = RoundedCornerShape(15.dp), color = color) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = Forest, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(message, color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
        }
    }
}
