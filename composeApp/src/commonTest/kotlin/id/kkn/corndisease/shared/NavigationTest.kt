package id.kkn.corndisease.shared

import id.kkn.corndisease.shared.presentation.Navigation
import id.kkn.corndisease.shared.presentation.Page
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class NavigationTest {
    private val empty = ScanUiState()
    private val result = ScanUiState(prediction = makePrediction(
        Disease.entries.map { it.modelLabel }, floatArrayOf(.4f, .35f, .25f)
    ))

    @Test fun onlyRootPagesShowTabs() {
        assertEquals(listOf(Page.HOME, Page.HISTORY, Page.GUIDE), Page.entries.filter { it.tab != null })
    }

    @Test fun busyBlocksBackForReadingAndAnalysis() {
        val nav = Navigation(Page.CAMERA)
        listOf(false, true).forEach { analyzing ->
            val page = nav.page(ScanUiState(busy = true, analyzing = analyzing), false)
            assertEquals(Page.PROCESSING, page)
            assertSame(nav, nav.back(page))
        }
    }

    @Test fun resultAndHistoryKeepTheirOwnReturnPaths() {
        val guide = Navigation(disease = Disease.RUST)
        assertEquals(Page.DISEASE, guide.page(result, false))
        assertEquals(Page.RESULT, guide.back(Page.DISEASE).page(result, false))
        val record = guide.copy(base = Page.HISTORY, recordId = "old").back(Page.DISEASE)
        assertEquals(Page.RECORD, record.page(empty, true))
        assertEquals(Page.HISTORY, record.back(Page.RECORD).page(empty, false))
        assertEquals(Page.HISTORY, record.page(empty, false))
    }

    @Test fun backFromIntroductionAndSecondaryScreens() {
        assertEquals(0, Navigation(Page.INTRO, step = 1).back(Page.INTRO).step)
        listOf(Page.CAMERA, Page.SETTINGS, Page.GUIDE, Page.HISTORY).forEach {
            assertEquals(Page.HOME, Navigation(it).back(it).base)
        }
    }
}
