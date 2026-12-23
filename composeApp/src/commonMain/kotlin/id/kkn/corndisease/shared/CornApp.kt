package id.kkn.corndisease.shared

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import id.kkn.corndisease.shared.presentation.*

@Composable
fun CornApp(
    scan: ScanUiState,
    history: List<DetectionRecord>,
    historyError: String?,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onAnalyze: () -> Unit,
    onReset: () -> Unit,
    onClearHistory: () -> Unit,
    onRefreshHistory: () -> Unit,
    showIntro: Boolean,
    onIntroComplete: () -> Unit,
    largeText: Boolean,
    onLargeText: (Boolean) -> Unit,
    artwork: @Composable (Artwork) -> Painter,
    systemBack: @Composable (Boolean, () -> Unit) -> Unit,
    onDarkSurface: (Boolean) -> Unit
) {
    var nav by rememberSaveable(stateSaver = Navigation.Saver) {
        mutableStateOf(Navigation(if (showIntro) Page.INTRO else Page.HOME))
    }
    val record = nav.recordId?.let { id -> history.find { it.id == id } }
    val page = nav.page(scan, record != null)
    val holder = rememberSaveableStateHolder()
    fun leaveScan(target: Page = Page.HOME) {
        if (scan.busy) return
        onReset()
        nav = Navigation(target)
        holder.removeState(Page.RESULT.name)
        holder.removeState(Page.PREVIEW.name)
        holder.removeState(Page.CAMERA.name)
    }
    val back = {
        if (page == Page.PREVIEW || page == Page.RESULT || page == Page.CAMERA) leaveScan()
        else nav = nav.back(page)
    }
    systemBack(page != Page.HOME && (page != Page.INTRO || nav.step > 0), back)
    LaunchedEffect(page.dark) { onDarkSurface(page.dark) }

    val density = LocalDensity.current
    val textDensity = remember(density, largeText) {
        if (largeText) Density(density.density, density.fontScale * 1.15f) else density
    }
    CanopyTheme {
        CompositionLocalProvider(
            LocalArtwork provides artwork, LocalDensity provides textDensity,
            LocalContentColor provides if (page.dark) RicePaper else CanopyInk
        ) {
            Box(Modifier.fillMaxSize().background(if (page.dark) DeepCanopy else RicePaper)) {
                if (page == Page.HOME || page == Page.INTRO)
                    FieldBackdrop(if (page == Page.INTRO) nav.step else null, scan.error != null)
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    val fade = remember(page, nav.step) {
                        Animatable(if (page == Page.PROCESSING) 1f else .35f)
                    }
                    LaunchedEffect(fade) { fade.animateTo(1f, tween(220)) }
                    Box(Modifier.fillMaxWidth().weight(1f).graphicsLayer { alpha = fade.value },
                        contentAlignment = Alignment.TopCenter) {
                        val start = { leaveScan() }
                        val guide: (Disease) -> Unit = {
                            holder.removeState("disease-$it")
                            nav = nav.copy(disease = it)
                        }
                        val screenKey = when (page) {
                            Page.INTRO -> "intro-${nav.step}"
                            Page.DISEASE -> "disease-${nav.disease}"
                            else -> page.name
                        }
                        holder.SaveableStateProvider(screenKey) {
                            when (page) {
                                Page.INTRO -> Onboarding(nav.step, next = { step -> nav = nav.copy(step = step) }) {
                                    onIntroComplete()
                                    nav = Navigation()
                                }
                                Page.HOME -> Home(scan.error, { nav = Navigation(Page.CAMERA) },
                                    onGallery, { nav = Navigation(Page.SETTINGS) })
                                Page.CAMERA -> CameraGuide(scan.error, back, onCamera, onGallery)
                                Page.PREVIEW -> Preview(requireNotNull(scan.image), scan.error, back,
                                    onAnalyze, onCamera, onGallery)
                                Page.PROCESSING -> Processing(scan.analyzing)
                                Page.RESULT -> PredictionResult(requireNotNull(scan.prediction), back, guide, start,
                                    image = scan.image, historyError = historyError,
                                    openHistory = { leaveScan(Page.HISTORY) })
                                Page.HISTORY -> History(history, historyError, onRefreshHistory,
                                    open = {
                                        holder.removeState(Page.RECORD.name)
                                        nav = nav.copy(recordId = it.id)
                                    }, onClearHistory, start)
                                Page.RECORD -> PredictionResult(requireNotNull(record).prediction,
                                    back, guide, start, time = record.timeText)
                                Page.GUIDE -> Guide(guide)
                                Page.DISEASE -> DiseaseDetail(requireNotNull(nav.disease), back, start)
                                Page.SETTINGS -> Settings(largeText, onLargeText, back)
                            }
                        }
                    }
                    page.tab?.let { current ->
                        FloatingNavigation(current) { tab ->
                            nav = Navigation(when (tab) {
                                Tab.HOME -> Page.HOME
                                Tab.HISTORY -> Page.HISTORY
                                Tab.GUIDE -> Page.GUIDE
                            })
                        }
                    }
                }
            }
        }
    }
}
