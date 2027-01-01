package id.kkn.corndisease.shared

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
enum class Disease(
    val modelLabel: String,
    val title: String,
    val subtitle: String,
    val symptoms: String,
    val fieldCheck: String,
    val prevention: String,
) {
    RUST(
        "karat_daun", "Karat daun", "Common rust",
        "Bintil kecil berwarna cokelat hingga kemerahan pada permukaan daun.",
        "Periksa kedua sisi daun dan beberapa tanaman di sekitarnya. Foto bintil cokelat kemerahan " +
            "dari dekat dan catat apakah bintil muncul di daun lain.",
        "Untuk tanam berikutnya, tanyakan kepada penyuluh tentang varietas tahan karat yang sesuai " +
            "dengan kondisi lahan setempat.",
    ),
    GRAY_LEAF_SPOT(
        "bercak_daun_abu_abu", "Bercak daun abu-abu", "Gray leaf spot",
        "Bercak memanjang berbentuk persegi panjang, sering dibatasi tulang daun.",
        "Periksa daun bagian bawah di beberapa titik kebun. Foto bercak yang sisinya mengikuti " +
            "tulang daun dan catat bagian kebun yang daunnya sering lembap.",
        "Untuk mengurangi risiko musim berikutnya, diskusikan rotasi dengan tanaman selain jagung " +
            "dan pilihan varietas yang lebih tahan dengan penyuluh.",
    ),
    BLIGHT(
        "hawar_daun", "Hawar daun", "Leaf blight",
        "Bercak memanjang yang dapat meluas dan menyebabkan bagian daun mengering.",
        "Periksa daun dari bagian bawah hingga atas. Foto satu tanaman utuh dan bercak dari dekat " +
            "agar penyuluh bisa melihat posisi dan luas gejalanya.",
        "Untuk tanam berikutnya, diskusikan varietas yang tahan terhadap jenis hawar yang " +
            "dikonfirmasi serta cara mengelola sisa tanaman jagung yang sesuai dengan lahan.",
    ),

    RICE_BACTERIAL("rice_bacterial_leaf_blight", "Hawar Daun Bakteri", "Padi", "Daun dapat menguning dan mengering dari tepi atau ujung.", "Periksa beberapa rumpun dan konsultasikan gejala kepada penyuluh.", "Gunakan benih sehat dan diskusikan varietas tahan dengan penyuluh."),
    RICE_BROWN("rice_brown_spot", "Bercak Cokelat", "Padi", "Bercak cokelat muncul pada daun.", "Periksa daun dan kondisi pertumbuhan tanaman di beberapa titik.", "Jaga pemupukan seimbang sesuai anjuran setempat."),
    RICE_HEALTHY("rice_healthy", "Padi Sehat", "Padi", "Foto menyerupai daun padi sehat.", "Tetap pantau tanaman secara berkala; hasil foto bukan diagnosis pasti.", "Pertahankan pengelolaan air dan pemupukan yang sesuai."),
    RICE_LEAF_BLAST("rice_leaf_blast", "Blas Daun", "Padi", "Bercak pada daun dapat membesar dan mengering.", "Periksa daun di beberapa rumpun dan mintalah konfirmasi penyuluh.", "Diskusikan varietas tahan dan pemupukan berimbang dengan penyuluh."),
    RICE_SCALD("rice_leaf_scald", "Lepuh Daun", "Padi", "Bagian daun mengering dengan perubahan warna pada jaringan.", "Amati batas bercak dan kondisi beberapa rumpun.", "Gunakan benih sehat dan pemupukan sesuai anjuran setempat."),
    RICE_NARROW("rice_narrow_brown_spot", "Bercak Cokelat Sempit", "Padi", "Bercak cokelat sempit memanjang dapat muncul pada daun.", "Periksa daun pada beberapa rumpun dan minta konfirmasi penyuluh.", "Jaga pertumbuhan tanaman dan pemupukan seimbang."),
    RICE_NECK_BLAST("rice_neck_blast", "Blas Leher", "Padi - leher malai", "Leher malai dapat berubah warna dan malai mengering.", "Periksa leher malai dan foto tanaman utuh untuk penyuluh.", "Diskusikan varietas tahan dan pengelolaan tanaman dengan penyuluh."),
    RICE_HISPA("rice_hispa", "Serangan Hispa Padi", "Padi - hama", "Kerusakan daun dapat berupa garis putih akibat aktivitas serangga.", "Periksa daun dan cari serangga; mintalah identifikasi penyuluh.", "Pantau populasi hama dan ikuti anjuran pengendalian setempat."),
    RICE_SHEATH("rice_sheath_blight", "Hawar Pelepah", "Padi - pelepah", "Bercak dapat muncul pada pelepah dekat permukaan air.", "Periksa pelepah bagian bawah dan foto rumpun utuh.", "Diskusikan pengelolaan jarak tanam dan pemupukan dengan penyuluh."),
    RICE_TUNGRO("rice_tungro", "Tungro", "Padi", "Tanaman dapat menguning dan tumbuh kerdil.", "Periksa beberapa rumpun dan konsultasikan dengan penyuluh.", "Gunakan varietas sesuai anjuran setempat dan pantau wereng hijau.");

    companion object {
        fun fromLabel(label: String): Disease = entries.firstOrNull { it.modelLabel == label }
            ?: error("Label model tidak dikenali: $label")
    }
}

@Serializable
data class DiseaseScore(val disease: Disease, val probability: Float) {
    val percent: Int get() = (probability * 100).roundToInt()
}

@Serializable
data class Prediction(val scores: List<DiseaseScore>, val plant: PlantType = PlantType.JAGUNG) {
    init {
        require(scores.isNotEmpty() && scores.map { it.disease }.distinct().size == scores.size)
        require(scores.all { (it.disease.modelLabel.startsWith("rice_") == (plant == PlantType.PADI)) })
        require(scores.all { it.probability.isFinite() && it.probability in 0f..1f })
        require(abs(scores.sumOf { it.probability.toDouble() } - 1.0) < 0.01)
    }
    val ranked: List<DiseaseScore> get() = scores.sortedByDescending { it.probability }
    val best: DiseaseScore get() = ranked.first()
    // Product heuristic only; not a calibrated reliability/out-of-distribution test.
    val lowConfidence: Boolean get() = plant == PlantType.JAGUNG && best.probability < 0.60f
    val suggestedDisease: Disease? get() = if (lowConfidence) null else best.disease
}

fun makePrediction(labels: List<String>, output: FloatArray): Prediction {
    require(output.size == labels.size)
    return Prediction(labels.zip(output.toList()).map { (label, value) ->
        DiseaseScore(Disease.fromLabel(label), value)
    }, if (labels.firstOrNull()?.startsWith("rice_") == true) PlantType.PADI else PlantType.JAGUNG)
}

@Serializable
data class DetectionRecord(
    val id: String,
    val timeText: String,
    val prediction: Prediction,
    val timestampMillis: Long? = null,
    val classId: String? = null,
)

interface HistoryRepository {
    suspend fun read(): List<DetectionRecord>
    suspend fun add(record: DetectionRecord): List<DetectionRecord>
    suspend fun deleteAll()
}
