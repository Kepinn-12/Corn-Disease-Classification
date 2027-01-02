package id.kkn.tanisehat.shared.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.components.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.theme.*
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun HistoryHeader(
    hasRecords: Boolean, error: String?, onRefresh: () -> Unit, onClear: () -> Unit,
    filter: PlantType?, onFilter: (PlantType?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Riwayat Pemeriksaan", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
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
internal fun HistoryCard(record: DetectionRecord, onClick: () -> Unit) {
    val prediction = record.prediction
    val status = record.displayStatus
    val disease = if (status.accepted) prediction.best.disease else null
    ClickablePanel(onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(prediction.plant.art), null, Modifier.size(48.dp))
            Column(Modifier.weight(1f)) {
                Text(prediction.plant.displayName, color = Forest, fontWeight = FontWeight.Bold)
                Text(record.timeText, color = Quiet, style = type.bodyMedium)
            }
        }
        val label = if (status == ValidationStatus.INVALID) "Rekaman Tidak Lengkap" else UNCERTAIN_RESULT_TITLE
        SectionLabel(disease?.title ?: label, if (disease == null) Warning else Ink)
        if (record.appearanceWarning) Text(OBJECT_WARNING, color = Warning)
        if (disease != null) Text("${disease.category.title} · Skor ${prediction.best.percent}%")
        StatusMark(disease, status)
    }
}
