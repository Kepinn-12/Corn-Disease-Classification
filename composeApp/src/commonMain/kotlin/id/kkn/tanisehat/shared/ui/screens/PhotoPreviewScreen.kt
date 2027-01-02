package id.kkn.tanisehat.shared.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.components.*
import id.kkn.tanisehat.shared.ui.theme.*

@Composable
internal fun PhotoPreview(image: ImageBitmap, name: String, preview: Boolean, tip: String) {
    Image(image, "Foto $name yang dipilih", Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 360.dp)
        .clip(Curve).background(Forest), contentScale = ContentScale.Fit)
    if (preview) {
        SectionLabel("Pratinjau · $name")
        Text(tip)
    }
}
