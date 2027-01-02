package id.kkn.corndisease

import android.graphics.Bitmap
import id.kkn.corndisease.shared.ImageQualityConfig
import id.kkn.corndisease.shared.ValidationImage
import kotlin.math.roundToInt

internal class ImageQualityAnalyzer(private val policy: ImageQualityConfig) {
    // Called on Dispatchers.Default. The source is shared by preview and disease inference.
    fun extract(photo: DecodedPhoto): ValidationImage {
        val source = photo.bitmap
        val scale = minOf(1f, policy.maxSide.toFloat() / maxOf(source.width, source.height))
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        val thumbnail = Bitmap.createScaledBitmap(source, width, height, true)
        try {
            val pixels = IntArray(width * height)
            thumbnail.getPixels(pixels, 0, width, 0, 0, width, height)
            return ValidationImage(width, height, pixels, photo.originalWidth, photo.originalHeight)
        } finally {
            if (thumbnail !== source) thumbnail.recycle()
        }
    }
}
