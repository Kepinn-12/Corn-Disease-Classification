package id.kkn.corndisease.shared.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private data class Intro(val photo: Artwork, val title: String, val instruction: String)

private val steps = listOf(
    Intro(Artwork.FIELD, "Ambil foto daun jagung.",
        "Pilih satu daun yang bergejala. Pastikan bercaknya terang dan terlihat jelas."),
    Intro(Artwork.RUST, "Periksa kemungkinan penyakit.",
        "Tekan “Periksa sekarang” untuk membandingkan gejala dengan tiga penyakit. Pemeriksaan bisa dilakukan tanpa internet."),
    Intro(Artwork.LEAF, "Lihat langkah selanjutnya.",
        "Cocokkan gejala dengan panduan. Bawa hasilnya ke penyuluh pertanian untuk mendapat kepastian.")
)

@Composable
internal fun FieldBackdrop(introStep: Int?, hasError: Boolean) {
    Photo(introStep?.let { steps[it].photo } ?: Artwork.FIELD, null, Modifier.fillMaxSize())
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // On short displays the headline can move over the sky, including while scrolling.
        val dimSky = introStep == null && (maxHeight < 740.dp || maxWidth < 350.dp ||
            LocalDensity.current.fontScale > 1.05f || hasError)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to CanopyInk.copy(.86f), .1f to CanopyInk.copy(.69f),
            .23f to CanopyInk.copy(if (dimSky) .71f else .13f),
            .39f to DeepCanopy.copy(.72f), 1f to DeepCanopy.copy(.96f)
        )))
    }
}

@Composable
private fun WelcomeLayout(headerAction: @Composable () -> Unit, body: @Composable ColumnScope.(Boolean) -> Unit) {
    BoxWithConstraints(Modifier.widthIn(max = ReadingWidth).fillMaxSize()) {
        val compact = maxHeight < 530.dp || LocalDensity.current.fontScale > 1.2f
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                .padding(horizontal = Gutter, vertical = if (compact) 6.dp else 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Brand(Modifier.weight(1f))
                headerAction()
            }
            Column(Modifier.fillMaxWidth().padding(top = if (compact) 14.dp else 32.dp)) { body(compact) }
        }
    }
}

@Composable
internal fun Home(error: String?, camera: () -> Unit, gallery: () -> Unit, settings: () -> Unit) {
    WelcomeLayout(headerAction = { GlassIcon(Icons.Outlined.Settings, "Pengaturan", settings) }) { compact ->
        Text("Kenali penyakit daun jagung.", Modifier.semantics { heading() },
            style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
        Text(if (compact) "Foto satu daun untuk melihat dugaan penyakit."
            else "Foto satu daun yang bergejala untuk melihat prediksi dan langkah berikutnya.")
        Spacer(Modifier.height(if (compact) 12.dp else 22.dp))
        GlassPanel(Modifier.fillMaxWidth(), dark = false) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (error != null) Notice(error, alert = true)
                HarvestButton("Ambil foto", Icons.Outlined.PhotoCamera, camera)
                SecondaryButton("Pilih dari galeri", Icons.Outlined.PhotoLibrary, gallery)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.CloudOff, null, Modifier.size(19.dp))
                    Text("Bisa tanpa internet", style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun Onboarding(step: Int, next: (Int) -> Unit, finish: () -> Unit) {
    val page = steps[step]
    WelcomeLayout(headerAction = {
        TextButton(onClick = finish, colors = ButtonDefaults.textButtonColors(contentColor = RicePaper),
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Lewati") }
    }) {
        GlassPanel(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Langkah ${step + 1} dari ${steps.size}", Modifier.weight(1f),
                        color = HarvestAmber, style = MaterialTheme.typography.labelMedium)
                    steps.indices.forEach { i ->
                        Box(Modifier.padding(start = 5.dp).width(if (step == i) 26.dp else 8.dp).height(8.dp)
                            .background(if (step == i) HarvestAmber else MistSage, CircleShape))
                    }
                }
                Text(page.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
                Text(page.instruction)
                if (step == steps.lastIndex) HarvestButton("Mulai", Icons.Outlined.Check, finish)
                else HarvestButton("Lanjut", Icons.AutoMirrored.Outlined.ArrowForward) { next(step + 1) }
            }
        }
    }
}
