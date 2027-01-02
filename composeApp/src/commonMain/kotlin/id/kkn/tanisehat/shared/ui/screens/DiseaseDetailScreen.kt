package id.kkn.tanisehat.shared.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.components.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.theme.*

@Composable
internal fun ConditionDetail(disease: Disease) {
    val info = disease.info
    val healthy = disease.category == ConditionCategory.HEALTHY
    Panel {
        CategoryArt(disease)
        Text("${disease.plant.displayName} · ${disease.category.title}", color = Forest)
        Text(disease.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(info.description)
        Text("Bagian yang diperiksa", fontWeight = FontWeight.Bold)
        Text(info.parts)
    }
    Surface(color = Leaf.copy(alpha = .45f), shape = Curve) {
        Column(Modifier.fillMaxWidth().padding(Gutter), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Langkah pertama", Forest)
            Text(info.firstStep)
        }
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
