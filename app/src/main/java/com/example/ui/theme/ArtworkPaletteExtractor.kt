package com.example.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ArtworkPaletteExtractor {
    suspend fun extractVibrantAccent(thumbnailPath: String?): Color? = withContext(Dispatchers.IO) {
        if (thumbnailPath.isNullOrBlank()) return@withContext null
        val file = File(thumbnailPath)
        if (!file.exists()) return@withContext null

        val options = BitmapFactory.Options().apply {
            inSampleSize = 8
        }
        val bitmap = runCatching { BitmapFactory.decodeFile(file.absolutePath, options) }
            .getOrNull() ?: return@withContext null

        try {
            var bestScore = -1f
            var bestColor: Int? = null
            val stepX = (bitmap.width / 12).coerceAtLeast(1)
            val stepY = (bitmap.height / 12).coerceAtLeast(1)
            val hsv = FloatArray(3)

            var y = 0
            while (y < bitmap.height) {
                var x = 0
                while (x < bitmap.width) {
                    val pixel = bitmap.getPixel(x, y)
                    android.graphics.Color.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val valBright = hsv[2]
                    if (valBright in 0.25f..0.95f && sat > 0.2f) {
                        val score = sat * 2f + (1f - kotlin.math.abs(valBright - 0.65f))
                        if (score > bestScore) {
                            bestScore = score
                            bestColor = pixel
                        }
                    }
                    x += stepX
                }
                y += stepY
            }

            bestColor?.let { raw ->
                android.graphics.Color.colorToHSV(raw, hsv)
                hsv[1] = hsv[1].coerceAtLeast(0.55f)
                hsv[2] = hsv[2].coerceAtLeast(0.75f)
                Color(android.graphics.Color.HSVToColor(hsv))
            }
        } finally {
            bitmap.recycle()
        }
    }
}
