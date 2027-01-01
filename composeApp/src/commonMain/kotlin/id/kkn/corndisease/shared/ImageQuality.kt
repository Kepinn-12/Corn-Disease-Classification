package id.kkn.corndisease.shared

enum class ImageQualityStatus(val message: String) {
    ACCEPTABLE("Cahaya dan detail foto cukup untuk dianalisis."),
    TOO_BLURRY("Foto terlalu buram. Dekatkan kamera dan pastikan bagian tanaman terlihat jelas."),
    TOO_DARK("Foto terlalu gelap. Coba ambil gambar di tempat dengan pencahayaan yang lebih baik."),
    TOO_BRIGHT("Foto terlalu terang. Hindari pantulan dan cahaya langsung."),
    LOW_INFORMATION("Foto hampir polos atau tertutup. Pastikan bagian tanaman terlihat jelas."),
    POSSIBLY_UNSUITABLE("Warna atau detail foto kurang jelas. Periksa lagi objek foto."),
    ERROR("Foto tidak dapat diperiksa. Pilih foto lain."),
}

data class ImageQualityResult(
    val status: ImageQualityStatus,
    val blocked: Boolean = false,
) {
    val needsConfirmation get() = !blocked && status != ImageQualityStatus.ACCEPTABLE
}

// Starting points for field calibration at a maximum side of 192 px.
data class ImageValidationPolicy(
    val maxSide: Int = 192,
    val black: Int = 10,
    val white: Int = 245,
    val clippedFraction: Double = .98,
    val darkMean: Double = 38.0,
    val brightMean: Double = 220.0,
    val flatVariance: Double = 9.0,
    val blurVariance: Double = 12.0,
    val weakDetailVariance: Double = 40.0,
    val blueExcess: Int = 24,
    val blueFraction: Double = .55,
)

// Pure math on a thumbnail. Color may trigger a warning but never a rejection.
fun evaluatePixels(
    pixels: IntArray,
    width: Int,
    height: Int,
    policy: ImageValidationPolicy = ImageValidationPolicy(),
): ImageQualityResult = with(policy) {
    if (width < 3 || height < 3 || width.toLong() * height != pixels.size.toLong()) {
        return ImageQualityResult(ImageQualityStatus.ERROR, blocked = true)
    }
    var dark = 0
    var bright = 0
    var blue = 0
    var sum = 0.0
    var squares = 0.0
    val luma = IntArray(pixels.size) { i ->
        val pixel = pixels[i]
        val r = (pixel ushr 16) and 255
        val g = (pixel ushr 8) and 255
        val b = pixel and 255
        val y = (77 * r + 150 * g + 29 * b) shr 8
        if (y <= black) dark++
        if (y >= white) bright++
        if (b - maxOf(r, g) > blueExcess) blue++
        sum += y
        squares += y * y
        y
    }
    val count = pixels.size.toDouble()
    val mean = sum / count
    val variance = squares / count - mean * mean
    var edges = 0.0
    var edgeSquares = 0.0
    for (y in 1 until height - 1) {
        for (x in 1 until width - 1) {
            val i = y * width + x
            val laplacian = 4 * luma[i] - luma[i - 1] - luma[i + 1] - luma[i - width] - luma[i + width]
            edges += laplacian
            edgeSquares += laplacian * laplacian
        }
    }
    val interior = (width - 2).toDouble() * (height - 2)
    val detail = edgeSquares / interior - (edges / interior) * (edges / interior)
    val flat = variance < flatVariance && detail < blurVariance
    val clipped = dark / count >= clippedFraction || bright / count >= clippedFraction
    val status = when {
        dark / count >= clippedFraction || mean < darkMean -> ImageQualityStatus.TOO_DARK
        bright / count >= clippedFraction || mean > brightMean -> ImageQualityStatus.TOO_BRIGHT
        flat -> ImageQualityStatus.LOW_INFORMATION
        detail < blurVariance -> ImageQualityStatus.TOO_BLURRY
        detail < weakDetailVariance || blue / count > blueFraction -> ImageQualityStatus.POSSIBLY_UNSUITABLE
        else -> ImageQualityStatus.ACCEPTABLE
    }
    ImageQualityResult(status, blocked = flat || clipped)
}
