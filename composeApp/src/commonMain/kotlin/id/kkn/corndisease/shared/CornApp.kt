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
import kotlin.math.roundToInt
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
private val DiseaseScore.percent: Int get() = (probability * 100).roundToInt()
private const val UNCERTAIN_RESULT_TITLE = "Hasil Belum Meyakinkan"
private const val OBJECT_WARNING = "Kesesuaian objek pada foto belum dapat dipastikan."
private val Amber = Color(0xFFFFF2D8)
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
    onDismissDialog: () -> Unit,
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
    backHandler(nav.tab != Tab.HOME || detail != null || scan.image != null || scan.validation != null || scan.busy, back)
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
                                    ResultCard(record.prediction, record.displayStatus, record.appearanceWarning, open)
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
                            Home(scan, onCamera, onGallery, onAnalyze, onDismissDialog, onReset, onSelectPlant,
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
                Text("KKN · Pemeriksaan jagung dan padi", fontSize = 13.sp, lineHeight = 18.sp, color = Quiet)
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
    PlantType.JAGUNG -> "Model membandingkan ${Disease.forPlant(this).size} kondisi daun jagung, termasuk Daun Sehat."
    PlantType.PADI -> "Model membandingkan ${Disease.forPlant(this).size} kondisi padi, meliputi 8 penyakit, 1 hama dan 1 kondisi sehat."
}

internal val PlantType.photoTip get() = when (this) {
    PlantType.JAGUNG -> "Dekatkan kamera hingga bagian daun jagung yang diperiksa memenuhi bingkai."
    PlantType.PADI -> "Dekatkan kamera hingga bagian daun padi yang diperiksa memenuhi bingkai. Untuk gejala pada pelepah bawah atau leher malai, arahkan kamera ke bagian tersebut."
}

internal val PlantType.previewTip get() = when (this) {
    PlantType.JAGUNG -> "Pastikan permukaan daun jagung terlihat jelas, tajam, dan memenuhi sebagian besar foto."
    PlantType.PADI -> "Pastikan daun padi atau bagian yang diperiksa terlihat jelas dan tajam."
}

private const val FOCUS_TIP = "Gunakan cahaya yang cukup. Mundur sedikit jika kamera sulit fokus dan kurangi latar belakang yang terlihat."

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
internal fun Action(label: String, onClick: () -> Unit, primary: Boolean = false, icon: ImageVector? = null) {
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
    PlantSelector(plant, !scan.busy, onSelectPlant)
    if (scan.image == null && !scan.busy && check == null) {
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
            if (!scan.busy && scan.prediction == null) Text(plant.previewTip, color = Ink)
        }
        if (scan.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(scan.stage.title, color = Quiet)
            if (scan.stage != ScanStage.SAVING) Action("Batalkan pemeriksaan", onReset)
        }
        scan.error?.let { InfoBox(Icons.Outlined.Info, it, MaterialTheme.colorScheme.errorContainer) }
        if (!scan.busy && scan.prediction == null) {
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
                Action(if (scan.canRetry) "Coba Lagi" else "Analisis Foto $name", { onAnalyze(false) }, primary = true)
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
        InfoBox(Icons.Outlined.Info, plant.coverage)
        Action("Lihat panduan $name", onGuide)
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
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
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

@Composable
private fun ResultCard(
    prediction: Prediction, status: ValidationStatus, appearanceWarning: Boolean, onOpen: (Disease) -> Unit,
    onCamera: (() -> Unit)? = null, onGallery: (() -> Unit)? = null,
) {
    val disease = if (status.accepted) prediction.best.disease else null
    val healthy = disease?.category == ConditionCategory.HEALTHY
    val surface = if (status == ValidationStatus.ACCEPTED) Leaf else Amber
    Surface(shape = RoundedCornerShape(23.dp), color = surface) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hasil pemeriksaan · ${prediction.plant.displayName}", fontWeight = FontWeight.SemiBold)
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
                Text(if (disease == Disease.CORN_HEALTHY) "Terindikasi Sehat" else "Indikasi awal · ${disease.category.title}", color = if (healthy) Forest else Color(0xFF903220))
                Text(disease.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Skor model ${prediction.best.percent}%", fontWeight = FontWeight.Bold)
                Text(disease.info.parts)
                Text(if (status == ValidationStatus.ACCEPTED_WITH_WARNING) {
                    ValidationReason.MODERATE_CONFIDENCE.message().description
                } else {
                    "Hasil ini merupakan identifikasi awal berdasarkan foto dan perlu dikonfirmasi melalui pemeriksaan lebih lanjut."
                })
                if (healthy) {
                    Text(disease.info.description)
                    Text(disease.info.cause)
                }
            }
        }
    }
    if (appearanceWarning) InfoBox(Icons.Outlined.WarningAmber, OBJECT_WARNING, Amber)
    if (disease != null) {
        Panel {
            SectionLabel("Langkah pertama")
            Text(disease.info.firstStep)
            Action(if (healthy) "Lihat panduan perawatan" else "Lihat panduan penanganan",
                { onOpen(disease) }, primary = true)
        }
    }
    Panel {
        if (disease == null) {
            Expandable("Lihat skor prediksi model") { ScoreList(prediction, Warning) }
        } else {
            SectionLabel("Skor prediksi model")
            ScoreList(prediction, Forest)
        }
    }
    InfoBox(Icons.Outlined.Info, FIELD_NOTE)
}

@Composable
private fun ScoreList(prediction: Prediction, barColor: Color) {
    Text("Skor menunjukkan pilihan model di antara kelas yang tersedia. Skor tidak mengukur tingkat keparahan.", color = Quiet)
    val scores = prediction.ranked
    var expanded by rememberSaveable { mutableStateOf(false) }
    (if (prediction.plant == PlantType.JAGUNG || expanded) scores else scores.take(3)).forEach { score ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(score.disease.title, Modifier.weight(1f))
            Text("${score.percent}%", fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(progress = { score.probability },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
            color = barColor, trackColor = Cream)
    }
    if (prediction.plant == PlantType.PADI && scores.size > 3) {
        Action(if (expanded) "Tampilkan 3 skor teratas" else "Lihat semua ${scores.size} skor",
            { expanded = !expanded })
    }
    Text(if (prediction.isLegacyCorn()) "Model lama hanya membandingkan tiga penyakit jagung." else prediction.plant.coverage, color = Quiet)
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
    val status = record.displayStatus
    val disease = if (status.accepted) prediction.best.disease else null
    ClickablePanel(onClick) {
        Text(prediction.plant.displayName, color = Forest, fontWeight = FontWeight.Bold)
        val label = if (status == ValidationStatus.INVALID) "Rekaman Tidak Lengkap" else UNCERTAIN_RESULT_TITLE
        SectionLabel(disease?.title ?: label, if (disease == null) Warning else Ink)
        if (status == ValidationStatus.ACCEPTED_WITH_WARNING) {
            Text(if (record.appearanceWarning) OBJECT_WARNING else "Perlu konfirmasi", color = Warning)
        }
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
            Text(FOCUS_TIP)
        }
        Expandable("Cara membaca hasil") {
            Text("Model membandingkan foto dengan kelas yang tersedia. Skor tinggi tidak menjamin hasil benar dan tidak mengukur keparahan.")
            Text("Cocokkan ciri di kebun. Bila ragu, ulangi foto atau hubungi penyuluh. Hasil yang belum meyakinkan tidak masuk riwayat.")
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
