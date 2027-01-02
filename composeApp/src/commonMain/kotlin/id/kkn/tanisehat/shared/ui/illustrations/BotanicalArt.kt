package id.kkn.tanisehat.shared.ui.illustrations

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.kkn.tanisehat.art.*
import id.kkn.tanisehat.shared.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun Art(asset: DrawableResource, size: Int) {
    Image(painterResource(asset), null, Modifier.fillMaxWidth().height(size.dp))
}

internal val PlantType.art get() = when (this) {
    PlantType.JAGUNG -> Res.drawable.maize
    PlantType.PADI -> Res.drawable.rice
}
