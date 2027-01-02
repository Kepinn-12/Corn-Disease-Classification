package id.kkn.tanisehat.shared.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.theme.*

@Composable
internal fun Action(label: String, onClick: () -> Unit, primary: Boolean = false, icon: ImageVector? = null) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    val shape = RoundedCornerShape(16.dp)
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
internal fun PhotoActions(onCamera: () -> Unit, onGallery: () -> Unit, retry: Boolean) {
    Action(if (retry) "Ambil ulang foto" else "Ambil foto", onCamera, primary = !retry, icon = Icons.Outlined.PhotoCamera)
    Action(if (retry) "Pilih foto lain" else "Pilih dari galeri", onGallery, icon = Icons.Outlined.PhotoLibrary)
}
