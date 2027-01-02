package id.kkn.tanisehat.shared

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import id.kkn.tanisehat.art.*
import id.kkn.tanisehat.shared.ui.components.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.screens.*
import id.kkn.tanisehat.shared.ui.theme.*
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

internal val navigationSaver = Saver<NavigationState, String>(
    save = { Json.encodeToString(NavigationState.serializer(), it) },
    restore = { Json.decodeFromString(NavigationState.serializer(), it) },
)

@Composable
fun TaniSehatApp(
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
    MaterialTheme(colorScheme = colors, typography = type, shapes = Shapes(large = Curve)) {
        Scaffold(
            modifier = Modifier.background(Brush.verticalGradient(listOf(Mist, Cream, Mist))),
            containerColor = Color.Transparent, contentColor = Ink,
            topBar = { if (nav.tab == Tab.HOME && detail == null && scan.image == null && !scan.busy) Header() },
            bottomBar = {
                BottomTabs(nav.tab) { item ->
                    nav = if (nav.tab == item && (detail != null ||
                        (item == Tab.HISTORY && nav.recordId != null))) nav.back()
                    else nav.copy(tab = item)
                }
            }
        ) { padding ->
            val entrance = remember(nav.tab, detail, nav.recordId, scan.image != null, scan.prediction != null) { Animatable(0f) }
            LaunchedEffect(entrance) { entrance.animateTo(1f, tween(220)) }
            val body = Modifier.fillMaxSize().padding(padding).graphicsLayer { alpha = entrance.value }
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
                    LazyColumn(body, state = historyScroll, contentPadding = PaddingValues(Gutter),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                                Art(Res.drawable.journal, 140)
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
                    key(scan.image != null, scan.prediction != null, scan.busy, scan.validation != null) {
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
            Dialog(onDismissRequest = { clearDialog = false }) {
                Surface(shape = Curve) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(Gutter),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(40.dp), tint = Trouble)
                        SectionLabel("Hapus semua riwayat?")
                        Text("Semua hasil Jagung dan Padi akan dihapus, termasuk yang tidak terlihat karena filter. Tindakan ini tidak bisa dibatalkan.")
                        Button(onClick = { clearDialog = false; onClearHistory() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Trouble)) { Text("Hapus semua") }
                        Action("Batal", { clearDialog = false })
                    }
                }
            }
        }
    }
}
