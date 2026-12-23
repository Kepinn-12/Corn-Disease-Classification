package id.kkn.corndisease.shared.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.kkn.corndisease.shared.DetectionRecord

@Composable
internal fun History(records: List<DetectionRecord>, error: String?, refresh: () -> Unit,
                     open: (DetectionRecord) -> Unit, clear: () -> Unit, start: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.widthIn(max = ReadingWidth).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Gutter, vertical = 20.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Riwayat", Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium)
                if (records.isNotEmpty()) {
                    IconButton(onClick = { confirm = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, "Hapus semua riwayat", tint = ClayAlert)
                    }
                }
            }
            if (records.isNotEmpty()) Text("Maksimal 100 hasil tersimpan di perangkat ini tanpa foto.",
                Modifier.padding(bottom = 18.dp), style = MaterialTheme.typography.bodyMedium, color = MutedText)
        }
        if (error != null) item {
            Notice(error, alert = true)
            TextButton(onClick = refresh, modifier = Modifier.heightIn(min = 48.dp)) { Text("Muat ulang") }
        }
        if (records.isEmpty() && error == null) item {
            Column(Modifier.fillMaxWidth().padding(top = 70.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Outlined.History, null, Modifier.size(60.dp), tint = MutedText)
                Text("Belum ada riwayat", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text("Hasil pemeriksaan akan tersimpan di sini. Foto asli tidak ikut disimpan.",
                    textAlign = TextAlign.Center, color = MutedText)
                HarvestButton("Periksa daun", Icons.Outlined.PhotoCamera, start)
            }
        }
        items(records, key = { it.id }) { record ->
            HorizontalDivider()
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open(record) }
                .padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(record.prediction.best.disease.title, style = MaterialTheme.typography.titleMedium)
                    Text(record.timeText, style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    if (record.prediction.lowConfidence)
                        Text("Keyakinan rendah", style = MaterialTheme.typography.labelMedium, color = ClayAlert)
                }
                Text("${record.prediction.best.percent}%", style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Outlined.ChevronRight, null)
            }
        }
    }
    if (confirm && records.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirm = false }, containerColor = RicePaper,
            title = { Text("Hapus semua riwayat?") },
            text = { Text("Semua hasil pemeriksaan di perangkat ini akan hilang dan tidak dapat dikembalikan.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    clear()
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Hapus semua", color = ClayAlert) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Batal") }
            }
        )
    }
}
