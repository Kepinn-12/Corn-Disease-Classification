package id.kkn.corndisease.shared.presentation

import androidx.compose.runtime.saveable.listSaver
import id.kkn.corndisease.shared.Disease
import id.kkn.corndisease.shared.ScanUiState

internal enum class Page {
    INTRO, HOME, CAMERA, PREVIEW, PROCESSING, RESULT, HISTORY, RECORD, GUIDE, DISEASE, SETTINGS;

    val tab: Tab? get() = when (this) {
        HOME -> Tab.HOME
        HISTORY -> Tab.HISTORY
        GUIDE -> Tab.GUIDE
        else -> null
    }
    val dark get() = this == INTRO || this == HOME || this == CAMERA || this == PROCESSING
}

// Store only navigation identifiers. Photos and predictions stay with the existing scan state.
internal data class Navigation(
    val base: Page = Page.HOME,
    val step: Int = 0,
    val recordId: String? = null,
    val disease: Disease? = null
) {
    fun page(scan: ScanUiState, hasRecord: Boolean): Page = when {
        scan.busy -> Page.PROCESSING
        disease != null -> Page.DISEASE
        scan.prediction != null -> Page.RESULT
        scan.image != null -> Page.PREVIEW
        hasRecord -> Page.RECORD
        else -> base
    }

    fun back(page: Page): Navigation = when (page) {
        Page.INTRO -> copy(step = (step - 1).coerceAtLeast(0))
        Page.DISEASE -> copy(disease = null)
        Page.RECORD -> copy(recordId = null)
        Page.PROCESSING -> this
        else -> Navigation()
    }

    companion object {
        val Saver = listSaver<Navigation, Any>(
            save = { listOf(it.base.name, it.step, it.recordId.orEmpty(), it.disease?.name.orEmpty()) },
            restore = { values ->
                Navigation(Page.valueOf(values[0] as String), values[1] as Int,
                    (values[2] as String).ifEmpty { null },
                    (values[3] as String).takeIf(String::isNotEmpty)?.let(Disease::valueOf))
            }
        )
    }
}
