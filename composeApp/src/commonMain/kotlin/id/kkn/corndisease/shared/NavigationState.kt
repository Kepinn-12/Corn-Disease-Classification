package id.kkn.corndisease.shared

import kotlinx.serialization.Serializable

enum class Tab(val title: String) { HOME("Beranda"), HISTORY("Riwayat"), GUIDE("Panduan") }

@Serializable
data class NavigationState(
    val tab: Tab = Tab.HOME,
    val guidePlant: PlantType = PlantType.JAGUNG,
    val filter: PlantType? = null,
    val recordId: String? = null,
    val guideDetail: Disease? = null,
    val historyDetail: Disease? = null,
    val homeDetail: Disease? = null,
) {
    val detail: Disease? get() = when (tab) {
        Tab.HOME -> homeDetail
        Tab.HISTORY -> historyDetail
        Tab.GUIDE -> guideDetail
    }

    fun open(condition: Disease) = when (tab) {
        Tab.HOME -> copy(homeDetail = condition)
        Tab.HISTORY -> copy(historyDetail = condition)
        Tab.GUIDE -> copy(guideDetail = condition)
    }

    fun back(): NavigationState = when (tab) {
        Tab.HOME -> copy(homeDetail = null)
        Tab.GUIDE -> if (guideDetail != null) copy(guideDetail = null) else copy(tab = Tab.HOME)
        Tab.HISTORY -> when {
            historyDetail != null -> copy(historyDetail = null)
            recordId != null -> copy(recordId = null)
            else -> copy(tab = Tab.HOME)
        }
    }

    fun filtered(records: List<DetectionRecord>) =
        records.filter { filter == null || it.prediction.plant == filter }
}
