package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.DeckLanguage
import com.example.model.PdfSectionItem
import com.example.model.PresentationStyle
import com.example.model.VisualTemplateCategory
import com.example.model.VisualTemplateSpec
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Renders 54+ quantitative charts, process flows, hierarchies, comparisons, timelines,
 * and scientific infographics both into standalone project-scoped image files and directly
 * onto high-DPI PDF / Compose vector canvases.
 */
class ScientificDiagramRenderer(private val context: Context) {

    private val vazirmatn: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
    }

    private val chartRenderer by lazy { VisualChartRenderer(vazirmatn) }
    private val infographicRenderer by lazy { VisualInfographicRenderer(vazirmatn) }

    private fun outputDir(projectId: String? = null): File {
        val dir = if (!projectId.isNullOrBlank()) {
            File(context.filesDir, "projects/$projectId/images")
        } else {
            File(context.filesDir, "images")
        }
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun renderSectionSchematic(
        section: PdfSectionItem,
        style: PresentationStyle,
        language: DeckLanguage,
        projectId: String? = null
    ): String? {
        val spec = VisualTemplateSpec.fromSectionFallback(section) ?: return null
        val width = 1080
        val height = 760
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            drawTemplateToCanvas(
                canvas = canvas,
                bounds = RectF(0f, 0f, width.toFloat(), height.toFloat()),
                spec = spec,
                section = section,
                style = style,
                language = language,
                darkMode = style.bgHex.equals("#121E18", true)
            )
            val file = File(outputDir(projectId), "diag_${UUID.randomUUID().toString().take(8)}.jpg")
            FileOutputStream(file).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            file.absolutePath
        } finally {
            bitmap.recycle()
        }
    }

    fun drawTemplateToCanvas(
        canvas: Canvas,
        bounds: RectF,
        spec: VisualTemplateSpec,
        section: PdfSectionItem,
        style: PresentationStyle,
        language: DeckLanguage,
        darkMode: Boolean = false
    ) {
        val isRtl = language != DeckLanguage.ENGLISH
        val primary = section.customAccentHex?.let { runCatching { Color.parseColor(it) }.getOrNull() }
            ?: Color.parseColor(style.primaryHex)
        val accent = Color.parseColor(style.accentHex)
        val surface = Color.parseColor(if (darkMode) "#16261E" else "#F9F6EE")
        val cardBg = Color.parseColor(if (darkMode) "#1F352A" else "#FFFFFF")
        val textCol = Color.parseColor(if (darkMode) "#F2EDE2" else "#15201A")
        val palette = VisualRenderSupport.buildPalette(primary, accent, cardBg, textCol, surface)

        val scale = (bounds.width() / 840f).coerceIn(0.55f, 1.45f)
        canvas.save()
        canvas.drawRoundRect(bounds, 18f * scale, 18f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surface })
        canvas.drawRoundRect(
            bounds,
            18f * scale,
            18f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = VisualRenderSupport.alphaColor(accent, 115)
                this.style = Paint.Style.STROKE
                strokeWidth = 2f * scale
            }
        )

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            alpha = 26
        }
        val step = 36f * scale
        var gx = bounds.left + 20f * scale
        while (gx < bounds.right - 14f) {
            var gy = bounds.top + 20f * scale
            while (gy < bounds.bottom - 14f) {
                canvas.drawCircle(gx, gy, 1.6f * scale, dotPaint)
                gy += step
            }
            gx += step
        }

        val headerH = 56f * scale
        val headerRect = RectF(bounds.left + 16f * scale, bounds.top + 14f * scale, bounds.right - 16f * scale, bounds.top + 14f * scale + headerH)
        canvas.drawRoundRect(headerRect, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary })

        val heading = spec.title.ifBlank { section.title.ifBlank { if (isRtl) spec.type.titleFa else spec.type.titleEn } }
        val badgeTxt = if (isRtl) spec.type.titleFa else spec.type.titleEn
        VisualRenderSupport.drawTextBox(
            canvas,
            heading,
            RectF(headerRect.left + 16f * scale, headerRect.top + 6f * scale, headerRect.right - 16f * scale, headerRect.bottom - 20f * scale),
            17f * scale,
            Color.WHITE,
            vazirmatn,
            bold = true,
            isRtl = isRtl,
            center = false
        )
        VisualRenderSupport.drawTextBox(
            canvas,
            badgeTxt,
            RectF(headerRect.left + 16f * scale, headerRect.bottom - 22f * scale, headerRect.right - 16f * scale, headerRect.bottom - 4f * scale),
            10.5f * scale,
            Color.parseColor("#F3D58A"),
            vazirmatn,
            bold = true,
            isRtl = isRtl,
            center = false
        )

        val contentBounds = RectF(
            bounds.left + 18f * scale,
            headerRect.bottom + 14f * scale,
            bounds.right - 18f * scale,
            bounds.bottom - 16f * scale
        )
        if (spec.type.category == VisualTemplateCategory.QUANTITATIVE_CHARTS) {
            chartRenderer.draw(canvas, contentBounds, spec, palette, isRtl)
        } else {
            infographicRenderer.draw(canvas, contentBounds, spec, palette, isRtl)
        }
        canvas.restore()
    }
}
