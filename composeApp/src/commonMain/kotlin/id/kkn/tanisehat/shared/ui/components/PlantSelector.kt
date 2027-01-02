package id.kkn.tanisehat.shared.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.theme.*
import org.jetbrains.compose.resources.painterResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlantSelector(plant: PlantType?, enabled: Boolean = true, onSelect: (PlantType) -> Unit,
                          onAll: (() -> Unit)? = null) {
    if (onAll == null) {
        FlowRow(Modifier.fillMaxWidth().selectableGroup(), maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.5f) 1 else 2,
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlantType.entries.forEach { item ->
                val active = item == plant
                val fill by animateColorAsState(if (active) Leaf.copy(alpha = .45f) else Color.White, tween(220))
                val zoom by animateFloatAsState(if (active) 1f else .88f, tween(220))
                Column(Modifier.weight(1f).clip(Curve).background(fill)
                    .border(if (active) 2.dp else 1.dp, if (active) Green else Stroke, Curve)
                    .selectable(active, enabled, Role.RadioButton) { onSelect(item) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth()) {
                        Image(painterResource(item.art), null, Modifier.fillMaxWidth().height(100.dp).scale(zoom))
                        Icon(if (active) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            null, Modifier.align(Alignment.TopEnd).background(Color.White, CircleShape), tint = Forest)
                    }
                    Text(item.displayName, color = Forest, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = plant == null, onClick = onAll,
            modifier = Modifier.heightIn(min = 48.dp), label = { Text("Semua") })
        PlantType.entries.forEach {
            FilterChip(selected = plant == it, onClick = { onSelect(it) }, enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp), label = { Text(it.displayName, fontSize = 16.sp) })
        }
    }
}
