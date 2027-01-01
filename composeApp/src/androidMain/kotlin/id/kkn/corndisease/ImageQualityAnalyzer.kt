package id.kkn.corndisease

import android.graphics.Bitmap
import id.kkn.corndisease.shared.ImageValidationPolicy
import id.kkn.corndisease.shared.evaluatePixels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal class ImageQualityAnalyzer(private val policy: ImageValidationPolicy = ImageValidationPolicy()) {
    suspend fun inspect(source: Bitmap) = withContext(Dispatchers.Default) {
        val scale = minOf(1f, policy.maxSide.toFloat() / maxOf(source.width, source.height))
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        val thumbnail = Bitmap.createScaledBitmap(source, width, height, true)
        try {
            val pixels = IntArray(width * height)
            thumbnail.getPixels(pixels, 0, width, 0, 0, width, height)
            evaluatePixels(pixels, width, height, policy)
        } finally {
            if (thumbnail !== source) thumbnail.recycle()
        }
    }
}
