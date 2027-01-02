package id.kkn.tanisehat.shared.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.kkn.tanisehat.art.*
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.theme.*
import org.jetbrains.compose.resources.painterResource

internal val Tab.icon get() = when (this) {
    Tab.HOME -> Icons.Outlined.Home
    Tab.HISTORY -> Icons.Outlined.History
    Tab.GUIDE -> Icons.AutoMirrored.Outlined.MenuBook
}

@Composable
internal fun BottomTabs(active: Tab, choose: (Tab) -> Unit) {
    Surface(Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).padding(horizontal = 12.dp, vertical = 8.dp),
        shape = Curve, color = Color.White.copy(alpha = .94f), shadowElevation = 4.dp) {
        Row(Modifier.fillMaxWidth().padding(4.dp).selectableGroup()) {
            Tab.entries.forEach { tab ->
                val selected = tab == active
                val fill by animateColorAsState(if (selected) Leaf else Color.Transparent, tween(200))
                Column(Modifier.weight(1f).clip(Curve).background(fill)
                    .selectable(selected, role = Role.Tab) { choose(tab) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(tab.icon, null, tint = Forest)
                    Text(tab.title, style = type.labelMedium, color = Forest, textAlign = TextAlign.Center,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
internal fun Header() {
    Surface(color = Color.White.copy(alpha = .82f)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Gutter, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(Res.drawable.logo), null, Modifier.size(48.dp))
            Column(Modifier.weight(1f)) {
                Text("TaniSehat", style = type.titleLarge, color = Forest)
                Text("Tersedia offline", style = type.labelMedium, color = Green)
            }
            Icon(Icons.Outlined.OfflineBolt, null, tint = Green)
        }
    }
}
