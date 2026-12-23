package id.kkn.corndisease.shared.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

enum class Artwork { MARK, FIELD, LEAF, RUST, SPOT, BLIGHT }

internal val LocalArtwork = staticCompositionLocalOf<@Composable (Artwork) -> Painter> {
    error("Provide local artwork from the platform host")
}

@Composable
internal fun Photo(art: Artwork, description: String?, modifier: Modifier, scale: ContentScale = ContentScale.Crop) {
    Image(LocalArtwork.current(art), description, modifier, contentScale = scale)
}

@Composable
internal fun GlassPanel(modifier: Modifier = Modifier, dark: Boolean = true, content: @Composable () -> Unit) {
    Surface(
        modifier, shape = MaterialTheme.shapes.extraLarge,
        color = if (dark) CanopyInk.copy(alpha = .88f) else RicePaper.copy(alpha = .93f),
        contentColor = if (dark) RicePaper else CanopyInk,
        border = BorderStroke(1.dp, RicePaper.copy(alpha = if (dark) .28f else .85f)),
        shadowElevation = 1.dp, content = content
    )
}

@Composable
internal fun HarvestButton(label: String, icon: ImageVector, onClick: () -> Unit) {
    Button(
        onClick, Modifier.fillMaxWidth().heightIn(min = 58.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = HarvestAmber, contentColor = DeepCanopy),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) { ActionLabel(label, icon) }
}

@Composable
internal fun SecondaryButton(label: String, icon: ImageVector, onClick: () -> Unit) {
    val color = LocalContentColor.current
    OutlinedButton(
        onClick, Modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = BorderStroke(1.dp, color.copy(alpha = .55f)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) { ActionLabel(label, icon) }
}

@Composable
internal fun ActionLabel(label: String, icon: ImageVector) {
    Icon(icon, null, Modifier.size(23.dp))
    Spacer(Modifier.width(10.dp))
    Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
}

@Composable
internal fun Brand(modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Photo(Artwork.MARK, null, Modifier.size(36.dp), ContentScale.Fit)
        Spacer(Modifier.width(8.dp))
        Text("JagungSehat", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
internal fun GlassIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = CanopyInk.copy(.78f),
        border = BorderStroke(1.dp, RicePaper.copy(.4f)), contentColor = RicePaper) {
        Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) { Icon(icon, description) }
    }
}

@Composable
internal fun AppTopBar(title: String, onBack: () -> Unit, dark: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (dark) GlassIcon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", onBack)
        else IconButton(onClick = onBack, modifier = Modifier.size(48.dp).background(DividerColor, CircleShape)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali")
        }
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
internal fun ReadingPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.widthIn(max = ReadingWidth).fillMaxSize()
            .verticalScroll(rememberScrollState()).padding(horizontal = Gutter, vertical = 8.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp), content = content
    )
}

@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        content()
    }
}

@Composable
internal fun Notice(message: String, alert: Boolean = false) {
    Surface(Modifier.fillMaxWidth().then(if (alert) Modifier.semantics {
        liveRegion = LiveRegionMode.Polite
    } else Modifier), shape = MaterialTheme.shapes.medium,
        color = if (alert) ClayAlert else DividerColor,
        contentColor = if (alert) Color.White else CanopyInk) {
        Row(Modifier.padding(15.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(if (alert) Icons.Outlined.WarningAmber else Icons.Outlined.Info, null)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

internal enum class Tab(val title: String, val icon: ImageVector) {
    HOME("Beranda", Icons.Outlined.Home),
    HISTORY("Riwayat", Icons.Outlined.History),
    GUIDE("Panduan", Icons.AutoMirrored.Outlined.MenuBook)
}

@Composable
internal fun FloatingNavigation(tab: Tab, onTab: (Tab) -> Unit) {
    GlassPanel(Modifier.widthIn(max = ReadingWidth).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().selectableGroup().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Tab.entries.forEach { item ->
                val selected = item == tab
                val color = if (selected) HarvestAmber else RicePaper
                Column(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.large)
                        .selectable(selected, role = Role.Tab, onClick = { onTab(item) })
                        .heightIn(min = 58.dp).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    Icon(item.icon, null, tint = color, modifier = Modifier.size(25.dp))
                    Text(item.title, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = color)
                    Box(Modifier.height(3.dp).width(24.dp)
                        .background(if (selected) color else Color.Transparent, CircleShape))
                }
            }
        }
    }
}
