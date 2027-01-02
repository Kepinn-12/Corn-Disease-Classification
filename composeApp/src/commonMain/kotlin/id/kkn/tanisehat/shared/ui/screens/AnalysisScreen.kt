package id.kkn.tanisehat.shared.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import id.kkn.tanisehat.art.*
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.components.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.theme.*

@Composable
internal fun AnalysisScreen(scan: ScanUiState, cancel: () -> Unit) {
    val image = scan.image
    if (image == null) Art(Res.drawable.scan, 160)
    else {
        val motion = rememberInfiniteTransition()
        val line = motion.animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse))
        Image(image, "Foto ${scan.plant.displayName}", Modifier.fillMaxWidth().height(300.dp)
            .clip(Curve).background(Forest).border(3.dp, Leaf, Curve).drawWithContent {
                drawContent()
                val y = size.height * line.value
                drawLine(Gold, Offset(0f, y), Offset(size.width, y), 3.dp.toPx())
            }, contentScale = ContentScale.Fit)
    }
    SectionLabel("Sedang memeriksa tanaman Anda...")
    LinearProgressIndicator(Modifier.fillMaxWidth())
    Text(scan.stage.title, color = Quiet)
    if (scan.stage != ScanStage.SAVING) Action("Batalkan pemeriksaan", cancel)
}
