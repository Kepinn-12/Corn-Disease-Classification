package id.kkn.corndisease.shared.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun CameraGuide(error: String?, back: () -> Unit, camera: () -> Unit, gallery: () -> Unit) {
    ReadingPage {
        AppTopBar("Posisi daun", back, dark = true)
        Box(Modifier.fillMaxWidth().heightIn(max = 390.dp)
            .clip(MaterialTheme.shapes.large)) {
            Photo(Artwork.SPOT, "Contoh jarak foto satu daun bergejala",
                Modifier.fillMaxWidth().heightIn(min = 260.dp), ContentScale.Crop)
            Canvas(Modifier.matchParentSize().padding(20.dp)) {
                val width = 4.dp.toPx()
                val length = 32.dp.toPx()
                for (x in listOf(0f, size.width)) for (y in listOf(0f, size.height)) {
                    val corner = Offset(x, y)
                    drawLine(RicePaper, corner, Offset(if (x == 0f) length else x - length, y), width, StrokeCap.Round)
                    drawLine(RicePaper, corner, Offset(x, if (y == 0f) length else y - length), width, StrokeCap.Round)
                }
            }
            GlassPanel(Modifier.align(Alignment.BottomCenter).padding(10.dp)) {
                Text("Contoh foto", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium)
            }
        }
        Text("Arahkan kamera ke satu daun. Pastikan bercak terlihat jelas dan tidak tertutup bayangan.")
        if (error != null) Notice(error, alert = true)
        GlassPanel {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HarvestButton("Buka kamera", Icons.Outlined.PhotoCamera, camera)
                SecondaryButton("Pilih dari galeri", Icons.Outlined.PhotoLibrary, gallery)
            }
        }
    }
}

@Composable
internal fun ScanPhoto(image: ImageBitmap, modifier: Modifier) {
    Image(image, "Foto daun yang dipilih",
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(DeepCanopy),
        contentScale = ContentScale.Fit)
}

@Composable
internal fun Preview(image: ImageBitmap, error: String?, back: () -> Unit,
                     analyze: () -> Unit, camera: () -> Unit, gallery: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val imageHeight = (maxHeight * .43f).coerceIn(190.dp, 460.dp)
        ReadingPage {
            AppTopBar("Pratinjau foto", back)
            ScanPhoto(image, Modifier.height(imageHeight))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Foto sudah jelas?", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                Text("Pastikan bercak pada daun terlihat tajam dan cukup terang.", color = MutedText)
            }
            if (error != null) Notice(error, alert = true)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HarvestButton("Periksa sekarang", Icons.Outlined.CenterFocusStrong, analyze)
                SecondaryButton("Ambil ulang foto", Icons.Outlined.PhotoCamera, camera)
                TextButton(onClick = gallery, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    ActionLabel("Pilih dari galeri", Icons.Outlined.PhotoLibrary)
                }
            }
        }
    }
}

@Composable
internal fun Processing(analyzing: Boolean) {
    Column(Modifier.fillMaxSize().wrapContentHeight().verticalScroll(rememberScrollState())
        .padding(Gutter).semantics(mergeDescendants = true) {
        liveRegion = LiveRegionMode.Polite
    }, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = HarvestAmber, strokeWidth = 4.dp, modifier = Modifier.size(56.dp))
        Text(if (analyzing) "Memeriksa daun..." else "Membaca foto...",
            style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(if (analyzing) "Analisis dilakukan di perangkat ini." else "Menyiapkan pratinjau foto.",
            textAlign = TextAlign.Center)
    }
}
