package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CropRectNorm(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    fun isFullFrame(epsilon: Float = 0.015f): Boolean =
        left <= epsilon && top <= epsilon && right >= 1f - epsilon && bottom >= 1f - epsilon

    fun toFloatList(): List<Float> = listOf(left, top, right, bottom)
}

/**
 * Pure Kotlin geometric and border-detection helpers for image cropping & auto-trim.
 */
object ImageCropMath {

    fun normalize(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        minSpan: Float = 0.08f
    ): CropRectNorm {
        val safeMin = minSpan.coerceIn(0.02f, 0.45f)
        var l = left.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        var t = top.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        var r = right.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f
        var b = bottom.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f

        if (r < l) {
            val tmp = l; l = r; r = tmp
        }
        if (b < t) {
            val tmp = t; t = b; b = tmp
        }
        if (r - l < safeMin) {
            r = (l + safeMin).coerceAtMost(1f)
            if (r - l < safeMin) {
                l = (r - safeMin).coerceAtLeast(0f)
            }
        }
        if (b - t < safeMin) {
            b = (t + safeMin).coerceAtMost(1f)
            if (b - t < safeMin) {
                t = (b - safeMin).coerceAtLeast(0f)
            }
        }
        return CropRectNorm(left = l, top = t, right = r, bottom = b)
    }

    /**
     * Parses a 4-float bounding box `[left, top, right, bottom]` either in `[0..1]`
     * or `[0..1000]` scale, returning null if invalid or trivially small.
     */
    fun fromBoxArray(values: List<Float>): CropRectNorm? {
        if (values.size < 4) return null
        val slice = values.take(4)
        if (slice.any { !it.isFinite() }) return null
        val scale = if (slice.any { it > 1.05f } && slice.all { it in 0f..1000f }) 1000f else 1f
        val l = (slice[0] / scale).coerceIn(0f, 1f)
        val t = (slice[1] / scale).coerceIn(0f, 1f)
        val r = (slice[2] / scale).coerceIn(0f, 1f)
        val b = (slice[3] / scale).coerceIn(0f, 1f)
        if (abs(r - l) < 0.04f || abs(b - t) < 0.04f) return null
        return normalize(l, t, r, b, minSpan = 0.08f)
    }

    /**
     * Detects uniform bright white paper borders (>= 242 luma) or dark scanner bezels (<= 22 luma)
     * across an integer luminance grid and computes a safe padded crop box.
     */
    fun computeAutoTrimNorm(lumaGrid: IntArray, width: Int, height: Int): CropRectNorm {
        if (width < 4 || height < 4 || lumaGrid.size < width * height) {
            return CropRectNorm()
        }

        fun isContentPixel(luma: Int): Boolean = luma in 23..241

        fun rowHasContent(y: Int): Boolean {
            val base = y * width
            var hits = 0
            val needed = max(2, (width * 0.015f).roundToInt())
            for (x in 0 until width) {
                if (isContentPixel(lumaGrid[base + x])) {
                    hits++
                    if (hits >= needed) return true
                }
            }
            return false
        }

        fun colHasContent(x: Int, topRow: Int, bottomRow: Int): Boolean {
            var hits = 0
            val span = (bottomRow - topRow + 1).coerceAtLeast(1)
            val needed = max(2, (span * 0.015f).roundToInt())
            for (y in topRow..bottomRow) {
                if (isContentPixel(lumaGrid[y * width + x])) {
                    hits++
                    if (hits >= needed) return true
                }
            }
            return false
        }

        var top = 0
        while (top < height - 1 && !rowHasContent(top)) top++
        var bottom = height - 1
        while (bottom > top && !rowHasContent(bottom)) bottom--

        if (bottom - top < (height * 0.12f).roundToInt()) {
            return CropRectNorm()
        }

        var left = 0
        while (left < width - 1 && !colHasContent(left, top, bottom)) left++
        var right = width - 1
        while (right > left && !colHasContent(right, top, bottom)) right--

        if (right - left < (width * 0.12f).roundToInt()) {
            return CropRectNorm()
        }

        val pad = 0.02f
        val normL = (left.toFloat() / width.toFloat() - pad).coerceIn(0f, 0.85f)
        val normT = (top.toFloat() / height.toFloat() - pad).coerceIn(0f, 0.85f)
        val normR = ((right + 1).toFloat() / width.toFloat() + pad).coerceIn(0.15f, 1f)
        val normB = ((bottom + 1).toFloat() / height.toFloat() + pad).coerceIn(0.15f, 1f)

        val trimmedFraction = normL + (1f - normR) + normT + (1f - normB)
        return if (trimmedFraction < 0.03f) CropRectNorm() else normalize(normL, normT, normR, normB)
    }
}

/**
 * Local bitmap processing tools (normalized cropping, automatic border trimming,
 * source document figure extraction, offline diagram clarity enhancement,
 * and zero-permission Photo Picker ingestion) that save Gemini API quota.
 */
class ImageToolProcessor(private val context: Context) {

    private fun imageDir(projectId: String? = null): File {
        val dir = if (!projectId.isNullOrBlank()) {
            File(context.filesDir, "projects/$projectId/images")
        } else {
            File(context.filesDir, "images")
        }
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun cropNormalizedRegion(
        imagePath: String,
        rect: CropRectNorm,
        projectId: String? = null,
        prefix: String = "crop"
    ): String? = withContext(Dispatchers.IO) {
        val norm = ImageCropMath.normalize(rect.left, rect.top, rect.right, rect.bottom)
        val src = decodeBounded(imagePath, maxDim = 1800) ?: return@withContext null
        try {
            val cropX = (norm.left * src.width).roundToInt().coerceIn(0, src.width - 2)
            val cropY = (norm.top * src.height).roundToInt().coerceIn(0, src.height - 2)
            val cropW = ((norm.right - norm.left) * src.width).roundToInt().coerceIn(2, src.width - cropX)
            val cropH = ((norm.bottom - norm.top) * src.height).roundToInt().coerceIn(2, src.height - cropY)
            if (cropW < 40 || cropH < 40) return@withContext null

            val cropped = Bitmap.createBitmap(src, cropX, cropY, cropW, cropH)
            try {
                saveJpeg(cropped, prefix, projectId, quality = 90)
            } finally {
                if (cropped !== src) cropped.recycle()
            }
        } finally {
            src.recycle()
        }
    }

    suspend fun autoTrimMargins(
        imagePath: String,
        projectId: String? = null
    ): String? = withContext(Dispatchers.IO) {
        val sampled = decodeBounded(imagePath, maxDim = 260) ?: return@withContext null
        val norm = try {
            val grid = extractLumaGrid(sampled)
            ImageCropMath.computeAutoTrimNorm(grid, sampled.width, sampled.height)
        } finally {
            sampled.recycle()
        }
        if (norm.isFullFrame()) {
            return@withContext imagePath
        }
        cropNormalizedRegion(imagePath, norm, projectId, prefix = "trim")
    }

    suspend fun extractFigureFromSourcePage(
        pageImagePath: String,
        rect: CropRectNorm,
        projectId: String? = null
    ): String? = withContext(Dispatchers.IO) {
        val croppedPath = cropNormalizedRegion(pageImagePath, rect, projectId, prefix = "srcfig")
            ?: return@withContext null
        val trimmedPath = autoTrimMargins(croppedPath, projectId) ?: croppedPath
        val enhancedPath = enhanceOfflineClarity(trimmedPath, projectId)
        enhancedPath ?: trimmedPath
    }

    suspend fun enhanceOfflineClarity(
        imagePath: String,
        projectId: String? = null
    ): String? = withContext(Dispatchers.IO) {
        val src = decodeBounded(imagePath, maxDim = 1500) ?: return@withContext null
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        try {
            val w = src.width
            val h = src.height
            val pixels = IntArray(w * h)
            src.getPixels(pixels, 0, w, 0, 0, w, h)

            // Adaptive white-paper lift + dark-ink contrast without clipping colored figures
            for (i in pixels.indices) {
                val c = pixels[i]
                val a = Color.alpha(c)
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val luma = (r * 3 + g * 6 + b) / 10
                val chroma = max(r, max(g, b)) - min(r, min(g, b))
                pixels[i] = if (luma >= 232 && chroma < 18) {
                    Color.argb(a, 255, 255, 255)
                } else {
                    val nr = (((r - 128) * 1.12f) + 128f).roundToInt().coerceIn(0, 255)
                    val ng = (((g - 128) * 1.12f) + 128f).roundToInt().coerceIn(0, 255)
                    val nb = (((b - 128) * 1.12f) + 128f).roundToInt().coerceIn(0, 255)
                    Color.argb(a, nr, ng, nb)
                }
            }
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            saveJpeg(out, "clar", projectId, quality = 89)
        } finally {
            src.recycle()
            out.recycle()
        }
    }

    suspend fun savePickedGalleryImage(
        uri: Uri,
        projectId: String? = null
    ): String? = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        var sample = 1
        while ((bounds.outWidth / (sample * 2)) >= 1400 && (bounds.outHeight / (sample * 2)) >= 1400) {
            sample *= 2
        }
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@withContext null
        try {
            saveJpeg(bmp, "gal", projectId, quality = 88)
        } finally {
            bmp.recycle()
        }
    }

    fun isUsableImageFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        if (!file.exists() || file.length() < 2_048L) return false
        val bmp = decodeBounded(path, maxDim = 96) ?: return false
        return try {
            if (bmp.width < 32 || bmp.height < 24) return false
            var minLuma = 255
            var maxLuma = 0
            val stepX = max(1, bmp.width / 20)
            val stepY = max(1, bmp.height / 20)
            var y = 0
            while (y < bmp.height) {
                var x = 0
                while (x < bmp.width) {
                    val p = bmp.getPixel(x, y)
                    val luma = (Color.red(p) + Color.green(p) + Color.blue(p)) / 3
                    if (luma < minLuma) minLuma = luma
                    if (luma > maxLuma) maxLuma = luma
                    x += stepX
                }
                y += stepY
            }
            (maxLuma - minLuma) >= 14
        } finally {
            bmp.recycle()
        }
    }

    private fun extractLumaGrid(bmp: Bitmap): IntArray {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        for (i in px.indices) {
            val c = px[i]
            out[i] = (Color.red(c) * 3 + Color.green(c) * 6 + Color.blue(c)) / 10
        }
        return out
    }

    private fun decodeBounded(path: String, maxDim: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while ((bounds.outWidth / (sample * 2)) >= maxDim && (bounds.outHeight / (sample * 2)) >= maxDim) {
            sample *= 2
        }
        return runCatching {
            BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        }.getOrNull()
    }

    private fun saveJpeg(bitmap: Bitmap, prefix: String, projectId: String?, quality: Int): String {
        val outFile = File(imageDir(projectId), "${prefix}_${UUID.randomUUID().toString().take(8)}.jpg")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)
        }
        return outFile.absolutePath
    }
}
