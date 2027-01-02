package id.kkn.tanisehat.shared.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kkn.tanisehat.art.*
import id.kkn.tanisehat.shared.*
import id.kkn.tanisehat.shared.ui.illustrations.*
import id.kkn.tanisehat.shared.ui.theme.*
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun Page(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(Gutter),
        verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
}

@Composable
internal fun BackButton(label: String, onBack: () -> Unit) {
    TextButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
internal fun Expandable(label: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = Stroke)
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(label, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                if (expanded) "Tutup" else "Buka")
        }
        AnimatedVisibility(expanded, enter = expandVertically(tween(220)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(150))) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
internal fun ClickablePanel(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(onClick = onClick, color = Color.White, shape = Curve, shadowElevation = 1.dp) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
            Icon(Icons.Outlined.ChevronRight, "Buka detail", tint = Forest)
        }
    }
}

@Composable
internal fun SectionLabel(text: String, color: Color = Ink) {
    Text(text, style = type.titleLarge, color = color)
}

@Composable
internal fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
internal fun InfoBox(icon: ImageVector, message: String, color: Color = Color(0xFFEEF6F1)) {
    Surface(shape = RoundedCornerShape(16.dp), color = color) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = Forest, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(message, color = Ink, fontSize = 16.sp, lineHeight = 22.sp)
        }
    }
}

@Composable
internal fun CategoryArt(disease: Disease) {
    if (disease.category == ConditionCategory.HEALTHY)
        Image(painterResource(Res.drawable.leaf), null, Modifier.size(56.dp))
    else Icon(if (disease.category == ConditionCategory.PEST)
        Icons.Outlined.BugReport else Icons.Outlined.Search, null, Modifier.size(32.dp), tint = Green)
}

@Composable
internal fun StatusMark(disease: Disease?, status: ValidationStatus) {
    val (icon, label, tone) = when {
        disease == null -> Triple(Icons.AutoMirrored.Outlined.HelpOutline, "Belum dapat disimpulkan", Quiet)
        status == ValidationStatus.ACCEPTED_WITH_WARNING -> Triple(Icons.Outlined.WarningAmber, "Perlu konfirmasi", Warning)
        disease.category == ConditionCategory.HEALTHY -> Triple(Icons.Outlined.CheckCircle, "Terindikasi sehat", Forest)
        else -> Triple(Icons.Outlined.ErrorOutline, "Indikasi awal · ${disease.category.title}", Color(0xFF903220))
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = tone)
        Text(label, color = tone, style = type.labelLarge)
    }
}
