package com.example.ai

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.model.VisualTemplateSpec
import com.example.model.VisualTemplateType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class DiagramPalette(
    val primary: Int,
    val accent: Int,
    val secondary: Int,
    val tertiary: Int,
    val surface: Int,
    val cardBg: Int,
    val text: Int,
    val mutedText: Int,
    val seriesColors: List<Int>
)

internal object VisualRenderSupport {

    fun buildPalette(primary: Int, accent: Int, cardBg: Int, text: Int, surface: Int): DiagramPalette {
        val sec = blendColor(primary, Color.parseColor("#2A7B88"), 0.5f)
        val ter = blendColor(accent, Color.parseColor("#B55D3D"), 0.45f)
        val muted = Color.argb(185, Color.red(text), Color.green(text), Color.blue(text))
        val series = listOf(
            primary,
            accent,
            Color.parseColor("#2E7D6B"),
            Color.parseColor("#3B6EA5"),
            Color.parseColor("#C76B45"),
            Color.parseColor("#7E57A3")
        )
        return DiagramPalette(primary, accent, sec, ter, surface, cardBg, text, muted, series)
    }

    fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val r = (Color.red(c1) * (1f - ratio) + Color.red(c2) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) * (1f - ratio) + Color.green(c2) * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) * (1f - ratio) + Color.blue(c2) * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    fun alphaColor(c: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))

    fun drawTextBox(
        canvas: Canvas,
        text: String,
        rect: RectF,
        spSize: Float,
        color: Int,
        typeface: Typeface,
        bold: Boolean,
        isRtl: Boolean,
        center: Boolean = false
    ) {
        if (text.isBlank() || rect.width() < 12f || rect.height() < 8f) return
        val layout = buildLayout(
            text = text,
            widthPx = rect.width().toInt().coerceAtLeast(16),
            spSize = spSize,
            color = color,
            typeface = typeface,
            bold = bold,
            isRtl = isRtl,
            center = center
        )
        canvas.save()
        canvas.clipRect(rect)
        val dy = rect.top + ((rect.height() - layout.height).coerceAtLeast(0f) / 2f)
        canvas.translate(rect.left, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    fun buildLayout(
        text: String,
        widthPx: Int,
        spSize: Float,
        color: Int,
        typeface: Typeface,
        bold: Boolean,
        isRtl: Boolean,
        center: Boolean = false
    ): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = spSize
            this.typeface = if (bold) Typeface.create(typeface, Typeface.BOLD) else typeface
        }
        val alignment = if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        val dir = if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(24))
            .setAlignment(alignment)
            .setTextDirection(dir)
            .setLineSpacing(1f, 1.12f)
            .setIncludePad(false)
            .build()
    }

    fun formatValue(v: Float, unit: String): String {
        val core = if (v % 1f == 0f) v.roundToInt().toString() else String.format("%.1f", v)
        return if (unit.isBlank()) core else "$core $unit"
    }

    fun normalizedLabels(spec: VisualTemplateSpec, minCount: Int = 4): List<String> {
        val raw = spec.labels.filter { it.isNotBlank() }.take(8)
        if (raw.isNotEmpty()) return raw
        return (1..minCount).map { "مورد $it" }
    }

    fun normalizedValues(spec: VisualTemplateSpec, count: Int): List<Float> {
        val v = spec.values
        return (0 until count).map { idx ->
            v.getOrElse(idx) { ((idx + 1) * 18f) }
        }
    }
}

internal class VisualChartRenderer(private val typeface: Typeface) {

    fun draw(
        canvas: Canvas,
        bounds: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean
    ) {
        val scale = (bounds.width() / 760f).coerceIn(0.62f, 1.45f)
        val unitText = spec.unit.take(14)
        val plot = RectF(
            bounds.left + 32f * scale,
            bounds.top + 18f * scale,
            bounds.right - 22f * scale,
            bounds.bottom - 38f * scale
        )

        when (spec.type) {
            VisualTemplateType.BAR_VERTICAL, VisualTemplateType.HISTOGRAM ->
                drawVerticalBars(canvas, plot, spec, palette, isRtl, scale, histogram = spec.type == VisualTemplateType.HISTOGRAM, unitText)
            VisualTemplateType.BAR_HORIZONTAL ->
                drawHorizontalBars(canvas, plot, spec, palette, isRtl, scale, unitText)
            VisualTemplateType.BAR_GROUPED ->
                drawGroupedBars(canvas, plot, spec, palette, isRtl, scale, stacked = false)
            VisualTemplateType.BAR_STACKED ->
                drawGroupedBars(canvas, plot, spec, palette, isRtl, scale, stacked = true)
            VisualTemplateType.LINE_TREND, VisualTemplateType.AREA_CHART ->
                drawLineOrArea(canvas, plot, spec, palette, isRtl, scale, area = spec.type == VisualTemplateType.AREA_CHART, multi = false)
            VisualTemplateType.MULTI_LINE_COMPARE ->
                drawLineOrArea(canvas, plot, spec, palette, isRtl, scale, area = false, multi = true)
            VisualTemplateType.SCATTER_PLOT, VisualTemplateType.BUBBLE_CHART ->
                drawScatterOrBubble(canvas, plot, spec, palette, isRtl, scale, bubble = spec.type == VisualTemplateType.BUBBLE_CHART)
            VisualTemplateType.PIE_CHART, VisualTemplateType.DONUT_CHART ->
                drawPieOrDonut(canvas, bounds, spec, palette, isRtl, scale, donut = spec.type == VisualTemplateType.DONUT_CHART)
            VisualTemplateType.RADAR_SPIDER ->
                drawRadar(canvas, bounds, spec, palette, isRtl, scale)
            VisualTemplateType.BOX_WHISKER_PLOT ->
                drawBoxWhisker(canvas, plot, spec, palette, isRtl, scale)
            VisualTemplateType.WATERFALL_CHART ->
                drawWaterfall(canvas, plot, spec, palette, isRtl, scale)
            VisualTemplateType.GAUGE_METER ->
                drawGauge(canvas, bounds, spec, palette, isRtl, scale)
            else -> Unit
        }
    }

    private fun drawGridLines(canvas: Canvas, plot: RectF, palette: DiagramPalette, steps: Int = 4) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = VisualRenderSupport.alphaColor(palette.text, 34)
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
        }
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = VisualRenderSupport.alphaColor(palette.text, 120)
            strokeWidth = 2f
        }
        for (i in 1..steps) {
            val y = plot.bottom - (plot.height() * i / steps)
            canvas.drawLine(plot.left, y, plot.right, y, gridPaint)
        }
        canvas.drawLine(plot.left, plot.top, plot.left, plot.bottom, axisPaint)
        canvas.drawLine(plot.left, plot.bottom, plot.right, plot.bottom, axisPaint)
    }

    private fun drawVerticalBars(
        canvas: Canvas,
        plot: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float,
        histogram: Boolean,
        unit: String
    ) {
        val labels = VisualRenderSupport.normalizedLabels(spec)
        val vals = VisualRenderSupport.normalizedValues(spec, labels.size)
        val maxVal = max(1f, vals.maxOrNull() ?: 1f) * 1.15f
        drawGridLines(canvas, plot, palette)

        val n = labels.size.coerceAtLeast(1)
        val slotW = plot.width() / n
        val barW = if (histogram) slotW * 0.90f else (slotW * 0.56f).coerceAtMost(72f * scale)

        labels.forEachIndexed { i, label ->
            val v = vals[i].coerceAtLeast(0f)
            val barH = (v / maxVal) * plot.height()
            val cx = plot.left + slotW * (i + 0.5f)
            val rect = RectF(cx - barW / 2f, plot.bottom - barH, cx + barW / 2f, plot.bottom)
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.seriesColors[i % palette.seriesColors.size]
            }
            val radius = if (histogram) 3f else 8f * scale
            canvas.drawRoundRect(rect, radius, radius, fill)

            VisualRenderSupport.drawTextBox(
                canvas,
                VisualRenderSupport.formatValue(v, if (i == 0) unit else ""),
                RectF(cx - slotW * 0.48f, (rect.top - 26f * scale).coerceAtLeast(plot.top - 8f), cx + slotW * 0.48f, rect.top),
                12f * scale,
                palette.text,
                typeface,
                bold = true,
                isRtl = false,
                center = true
            )
            VisualRenderSupport.drawTextBox(
                canvas,
                label.take(18),
                RectF(cx - slotW * 0.48f, plot.bottom + 4f * scale, cx + slotW * 0.48f, plot.bottom + 34f * scale),
                11.5f * scale,
                palette.mutedText,
                typeface,
                bold = false,
                isRtl = isRtl,
                center = true
            )
        }
    }

    private fun drawHorizontalBars(
        canvas: Canvas,
        plot: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float,
        unit: String
    ) {
        val labels = VisualRenderSupport.normalizedLabels(spec).take(7)
        val vals = VisualRenderSupport.normalizedValues(spec, labels.size)
        val maxVal = max(1f, vals.maxOrNull() ?: 1f) * 1.15f
        val labelColW = plot.width() * 0.32f
        val barArea = RectF(plot.left + labelColW + 10f * scale, plot.top, plot.right - 46f * scale, plot.bottom)
        val rowH = barArea.height() / labels.size.coerceAtLeast(1)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = VisualRenderSupport.alphaColor(palette.text, 22)
        }

        labels.forEachIndexed { i, label ->
            val v = vals[i].coerceAtLeast(0f)
            val cy = barArea.top + rowH * (i + 0.5f)
            val bh = (rowH * 0.52f).coerceIn(14f * scale, 34f * scale)
            val trackRect = RectF(barArea.left, cy - bh / 2f, barArea.right, cy + bh / 2f)
            canvas.drawRoundRect(trackRect, bh / 2f, bh / 2f, trackPaint)

            val fillW = (v / maxVal) * barArea.width()
            val fillRect = RectF(barArea.left, cy - bh / 2f, barArea.left + max(bh, fillW), cy + bh / 2f)
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.seriesColors[i % palette.seriesColors.size]
            }
            canvas.drawRoundRect(fillRect, bh / 2f, bh / 2f, barPaint)

            VisualRenderSupport.drawTextBox(
                canvas,
                label.take(22),
                RectF(plot.left, cy - rowH * 0.45f, plot.left + labelColW, cy + rowH * 0.45f),
                12f * scale,
                palette.text,
                typeface,
                bold = true,
                isRtl = isRtl,
                center = false
            )
            VisualRenderSupport.drawTextBox(
                canvas,
                VisualRenderSupport.formatValue(v, if (i == 0) unit else ""),
                RectF(barArea.right + 6f * scale, cy - bh, plot.right + 14f * scale, cy + bh),
                11.5f * scale,
                palette.primary,
                typeface,
                bold = true,
                isRtl = false,
                center = false
            )
        }
    }

    private fun drawGroupedBars(
        canvas: Canvas,
        plot: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float,
        stacked: Boolean
    ) {
        val labels = VisualRenderSupport.normalizedLabels(spec).take(6)
        val v1 = VisualRenderSupport.normalizedValues(spec, labels.size)
        val v2 = (0 until labels.size).map { idx ->
            spec.secondaryValues.getOrElse(idx) { v1[idx] * 0.68f }
        }
        val maxVal = if (stacked) {
            max(1f, labels.indices.maxOf { v1[it].coerceAtLeast(0f) + v2[it].coerceAtLeast(0f) }) * 1.18f
        } else {
            max(1f, max(v1.maxOrNull() ?: 1f, v2.maxOrNull() ?: 1f)) * 1.18f
        }
        val innerPlot = RectF(plot.left, plot.top + 26f * scale, plot.right, plot.bottom)
        drawLegend(canvas, RectF(plot.left, plot.top - 4f, plot.right, plot.top + 22f * scale), spec, palette, isRtl, scale)
        drawGridLines(canvas, innerPlot, palette)

        val n = labels.size.coerceAtLeast(1)
        val slotW = innerPlot.width() / n
        val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.primary }
        val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }

        labels.forEachIndexed { i, label ->
            val cx = innerPlot.left + slotW * (i + 0.5f)
            if (stacked) {
                val bw = (slotW * 0.46f).coerceAtMost(58f * scale)
                val h1 = (v1[i].coerceAtLeast(0f) / maxVal) * innerPlot.height()
                val h2 = (v2[i].coerceAtLeast(0f) / maxVal) * innerPlot.height()
                val r1 = RectF(cx - bw / 2f, innerPlot.bottom - h1, cx + bw / 2f, innerPlot.bottom)
                val r2 = RectF(cx - bw / 2f, innerPlot.bottom - h1 - h2, cx + bw / 2f, innerPlot.bottom - h1)
                canvas.drawRect(r1, p1)
                canvas.drawRoundRect(r2, 6f * scale, 6f * scale, p2)
            } else {
                val bw = (slotW * 0.28f).coerceAtMost(32f * scale)
                val h1 = (v1[i].coerceAtLeast(0f) / maxVal) * innerPlot.height()
                val h2 = (v2[i].coerceAtLeast(0f) / maxVal) * innerPlot.height()
                canvas.drawRoundRect(RectF(cx - bw - 2f, innerPlot.bottom - h1, cx - 2f, innerPlot.bottom), 5f * scale, 5f * scale, p1)
                canvas.drawRoundRect(RectF(cx + 2f, innerPlot.bottom - h2, cx + bw + 2f, innerPlot.bottom), 5f * scale, 5f * scale, p2)
            }
            VisualRenderSupport.drawTextBox(
                canvas, label.take(15),
                RectF(cx - slotW * 0.48f, innerPlot.bottom + 4f * scale, cx + slotW * 0.48f, innerPlot.bottom + 34f * scale),
                11f * scale, palette.mutedText, typeface, false, isRtl, center = true
            )
        }
    }

    private fun drawLineOrArea(
        canvas: Canvas,
        plot: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float,
        area: Boolean,
        multi: Boolean
    ) {
        val labels = VisualRenderSupport.normalizedLabels(spec)
        val v1 = VisualRenderSupport.normalizedValues(spec, labels.size)
        val v2 = if (multi) (0 until labels.size).map { spec.secondaryValues.getOrElse(it) { v1[it] * 0.72f + 5f } } else emptyList()
        val innerPlot = RectF(plot.left, plot.top + if (multi) 26f * scale else 4f, plot.right, plot.bottom)
        if (multi) {
            drawLegend(canvas, RectF(plot.left, plot.top - 4f, plot.right, plot.top + 22f * scale), spec, palette, isRtl, scale)
        }
        drawGridLines(canvas, innerPlot, palette)

        val maxVal = max(1f, max(v1.maxOrNull() ?: 1f, v2.maxOrNull() ?: 0f)) * 1.16f
        val minVal = min(0f, min(v1.minOrNull() ?: 0f, v2.minOrNull() ?: 0f))
        val range = max(1f, maxVal - minVal)

        fun pointsFor(vals: List<Float>): List<Pair<Float, Float>> {
            val stepX = innerPlot.width() / max(1, vals.size - 1)
            return vals.mapIndexed { idx, value ->
                val x = if (vals.size == 1) innerPlot.centerX() else innerPlot.left + idx * stepX
                val y = innerPlot.bottom - ((value - minVal) / range) * innerPlot.height()
                x to y
            }
        }

        val pts1 = pointsFor(v1)
        if (area && pts1.size >= 2) {
            val fillPath = Path().apply {
                moveTo(pts1.first().first, innerPlot.bottom)
                pts1.forEach { (x, y) -> lineTo(x, y) }
                lineTo(pts1.last().first, innerPlot.bottom)
                close()
            }
            val areaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = VisualRenderSupport.alphaColor(palette.primary, 65)
            }
            canvas.drawPath(fillPath, areaPaint)
        }

        drawSeriesLine(canvas, pts1, palette.primary, palette.cardBg, scale)
        if (multi && v2.isNotEmpty()) {
            drawSeriesLine(canvas, pointsFor(v2), palette.accent, palette.cardBg, scale)
        }

        val slotW = innerPlot.width() / labels.size.coerceAtLeast(1)
        pts1.forEachIndexed { idx, (px, py) ->
            VisualRenderSupport.drawTextBox(
                canvas, VisualRenderSupport.formatValue(v1[idx], ""),
                RectF(px - 28f * scale, py - 24f * scale, px + 28f * scale, py - 5f * scale),
                11f * scale, palette.primary, typeface, true, false, center = true
            )
            VisualRenderSupport.drawTextBox(
                canvas, labels[idx].take(14),
                RectF(px - slotW * 0.45f, innerPlot.bottom + 4f * scale, px + slotW * 0.45f, innerPlot.bottom + 34f * scale),
                11f * scale, palette.mutedText, typeface, false, isRtl, center = true
            )
        }
    }

    private fun drawSeriesLine(
        canvas: Canvas,
        pts: List<Pair<Float, Float>>,
        color: Int,
        innerFill: Int,
        scale: Float
    ) {
        if (pts.isEmpty()) return
        val path = Path().apply {
            moveTo(pts.first().first, pts.first().second)
            pts.drop(1).forEach { (x, y) -> lineTo(x, y) }
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3.6f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = innerFill }
        val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3f * scale
        }
        canvas.drawPath(path, stroke)
        pts.forEach { (x, y) ->
            canvas.drawCircle(x, y, 5.5f * scale, dotFill)
            canvas.drawCircle(x, y, 5.5f * scale, dotRing)
        }
    }

    private fun drawScatterOrBubble(
        canvas: Canvas,
        plot: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float,
        bubble: Boolean
    ) {
        drawGridLines(canvas, plot, palette)
        val count = max(4, max(spec.labels.size, spec.values.size)).coerceAtMost(10)
        val xs = (0 until count).map { i -> spec.values.getOrElse(i) { (i + 1) * 12f } }
        val ys = (0 until count).map { i -> spec.secondaryValues.getOrElse(i) { 20f + ((i * 23) % 70) } }
        val zs = (0 until count).map { i -> spec.tertiaryValues.getOrElse(i) { 12f + (i % 4) * 7f } }
        val maxX = max(1f, xs.maxOrNull() ?: 100f) * 1.15f
        val maxY = max(1f, ys.maxOrNull() ?: 100f) * 1.15f
        val maxZ = max(1f, zs.maxOrNull() ?: 30f)

        xs.indices.forEach { i ->
            val cx = plot.left + (xs[i].coerceAtLeast(0f) / maxX) * (plot.width() - 28f * scale) + 14f * scale
            val cy = plot.bottom - (ys[i].coerceAtLeast(0f) / maxY) * (plot.height() - 28f * scale) - 14f * scale
            val radius = if (bubble) (10f + (zs[i] / maxZ) * 20f) * scale else 7.5f * scale
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = VisualRenderSupport.alphaColor(palette.seriesColors[i % palette.seriesColors.size], if (bubble) 185 else 230)
            }
            canvas.drawCircle(cx, cy, radius, fill)
            val lbl = spec.labels.getOrNull(i)?.take(14).orEmpty()
            if (lbl.isNotBlank()) {
                VisualRenderSupport.drawTextBox(
                    canvas, lbl,
                    RectF(cx - 42f * scale, cy - radius - 20f * scale, cx + 42f * scale, cy - radius),
                    10.5f * scale, palette.text, typeface, true, isRtl, center = true
                )
            }
        }
    }

    private fun drawPieOrDonut(
        canvas: Canvas,
        bounds: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float,
        donut: Boolean
    ) {
        val labels = VisualRenderSupport.normalizedLabels(spec).take(6)
        val vals = VisualRenderSupport.normalizedValues(spec, labels.size).map { max(1f, it) }
        val total = vals.sum().coerceAtLeast(1f)

        val dia = min(bounds.width() * 0.46f, bounds.height() * 0.78f)
        val cx = if (isRtl) bounds.right - dia * 0.62f else bounds.left + dia * 0.62f
        val cy = bounds.centerY()
        val oval = RectF(cx - dia / 2f, cy - dia / 2f, cx + dia / 2f, cy + dia / 2f)

        var startAngle = -90f
        vals.forEachIndexed { idx, v ->
            val sweep = (v / total) * 360f
            val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.seriesColors[idx % palette.seriesColors.size]
            }
            canvas.drawArc(oval, startAngle, sweep - 1.5f, true, slicePaint)
            startAngle += sweep
        }

        if (donut) {
            val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
            canvas.drawCircle(cx, cy, dia * 0.27f, hole)
            VisualRenderSupport.drawTextBox(
                canvas,
                spec.unit.ifBlank { "${total.roundToInt()}" },
                RectF(cx - dia * 0.24f, cy - 22f * scale, cx + dia * 0.24f, cy + 22f * scale),
                15f * scale, palette.primary, typeface, true, isRtl, center = true
            )
        }

        val legendLeft = if (isRtl) bounds.left + 16f * scale else cx + dia * 0.56f
        val legendRight = if (isRtl) cx - dia * 0.56f else bounds.right - 16f * scale
        val itemH = (bounds.height() * 0.76f) / labels.size.coerceAtLeast(1)
        val topY = bounds.centerY() - (labels.size * itemH) / 2f

        labels.forEachIndexed { idx, lbl ->
            val y = topY + idx * itemH
            val pct = ((vals[idx] / total) * 100f).roundToInt()
            val dotX = if (isRtl) legendRight - 10f * scale else legendLeft + 10f * scale
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.seriesColors[idx % palette.seriesColors.size]
            }
            canvas.drawCircle(dotX, y + itemH / 2f, 6.5f * scale, dotPaint)
            val txtRect = if (isRtl) {
                RectF(legendLeft, y, legendRight - 22f * scale, y + itemH)
            } else {
                RectF(legendLeft + 22f * scale, y, legendRight, y + itemH)
            }
            VisualRenderSupport.drawTextBox(
                canvas, "${lbl.take(22)} ($pct%)",
                txtRect, 12f * scale, palette.text, typeface, true, isRtl, center = false
            )
        }
    }

    private fun drawRadar(
        canvas: Canvas,
        bounds: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float
    ) {
        val labels = VisualRenderSupport.normalizedLabels(spec, 5).take(7)
        val count = labels.size.coerceAtLeast(3)
        val vals = VisualRenderSupport.normalizedValues(spec, count)
        val maxVal = max(1f, vals.maxOrNull() ?: 100f)
        val cx = bounds.centerX()
        val cy = bounds.centerY() + 6f * scale
        val r = min(bounds.width(), bounds.height()) * 0.34f

        val webPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = VisualRenderSupport.alphaColor(palette.text, 55)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        for (ring in 1..4) {
            val rr = r * ring / 4f
            val poly = Path()
            for (i in 0 until count) {
                val angle = -PI / 2 + 2 * PI * i / count
                val px = (cx + rr * cos(angle)).toFloat()
                val py = (cy + rr * sin(angle)).toFloat()
                if (i == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
            }
            poly.close()
            canvas.drawPath(poly, webPaint)
        }

        val dataPoly = Path()
        for (i in 0 until count) {
            val angle = -PI / 2 + 2 * PI * i / count
            val ax = (cx + r * cos(angle)).toFloat()
            val ay = (cy + r * sin(angle)).toFloat()
            canvas.drawLine(cx, cy, ax, ay, webPaint)

            val vr = r * (vals[i].coerceAtLeast(0f) / maxVal).coerceIn(0.12f, 1f)
            val dx = (cx + vr * cos(angle)).toFloat()
            val dy = (cy + vr * sin(angle)).toFloat()
            if (i == 0) dataPoly.moveTo(dx, dy) else dataPoly.lineTo(dx, dy)

            val lx = (cx + (r + 36f * scale) * cos(angle)).toFloat()
            val ly = (cy + (r + 28f * scale) * sin(angle)).toFloat()
            VisualRenderSupport.drawTextBox(
                canvas, labels[i].take(16),
                RectF(lx - 58f * scale, ly - 16f * scale, lx + 58f * scale, ly + 16f * scale),
                11.5f * scale, palette.text, typeface, true, isRtl, center = true
            )
        }
        dataPoly.close()
        canvas.drawPath(dataPoly, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = VisualRenderSupport.alphaColor(palette.primary, 85)
        })
        canvas.drawPath(dataPoly, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            style = Paint.Style.STROKE
            strokeWidth = 3f * scale
        })
    }

    private fun drawBoxWhisker(
        canvas: Canvas,
        plot: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float
    ) {
        val labels = VisualRenderSupport.normalizedLabels(spec).take(6)
        val medians = VisualRenderSupport.normalizedValues(spec, labels.size)
        val spreads = (0 until labels.size).map { idx ->
            spec.secondaryValues.getOrElse(idx) { medians[idx] * 0.35f }.coerceAtLeast(4f)
        }
        val maxVal = max(1f, labels.indices.maxOf { medians[it] + spreads[it] }) * 1.15f
        drawGridLines(canvas, plot, palette)

        val slotW = plot.width() / labels.size.coerceAtLeast(1)
        val boxW = (slotW * 0.44f).coerceAtMost(54f * scale)
        val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            strokeWidth = 2.6f * scale
        }
        val boxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = VisualRenderSupport.alphaColor(palette.primary, 58)
        }
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            style = Paint.Style.STROKE
            strokeWidth = 2.4f * scale
        }
        val medPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            strokeWidth = 3.8f * scale
        }

        labels.forEachIndexed { i, lbl ->
            val cx = plot.left + slotW * (i + 0.5f)
            val m = medians[i].coerceAtLeast(2f)
            val s = spreads[i]
            val q1Y = plot.bottom - ((m - s * 0.55f).coerceAtLeast(0f) / maxVal) * plot.height()
            val q3Y = plot.bottom - ((m + s * 0.55f) / maxVal) * plot.height()
            val minY = plot.bottom - ((m - s).coerceAtLeast(0f) / maxVal) * plot.height()
            val maxY = plot.bottom - ((m + s) / maxVal) * plot.height()
            val medY = plot.bottom - (m / maxVal) * plot.height()

            canvas.drawLine(cx, maxY, cx, minY, stemPaint)
            canvas.drawLine(cx - boxW * 0.3f, maxY, cx + boxW * 0.3f, maxY, stemPaint)
            canvas.drawLine(cx - boxW * 0.3f, minY, cx + boxW * 0.3f, minY, stemPaint)
            val rect = RectF(cx - boxW / 2f, q3Y, cx + boxW / 2f, q1Y)
            canvas.drawRoundRect(rect, 5f * scale, 5f * scale, boxFill)
            canvas.drawRoundRect(rect, 5f * scale, 5f * scale, boxStroke)
            canvas.drawLine(rect.left, medY, rect.right, medY, medPaint)

            VisualRenderSupport.drawTextBox(
                canvas, lbl.take(15),
                RectF(cx - slotW * 0.48f, plot.bottom + 4f * scale, cx + slotW * 0.48f, plot.bottom + 34f * scale),
                11f * scale, palette.mutedText, typeface, false, isRtl, center = true
            )
        }
    }

    private fun drawWaterfall(
        canvas: Canvas,
        plot: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float
    ) {
        val labels = VisualRenderSupport.normalizedLabels(spec).take(6)
        val deltas = (0 until labels.size).map { idx ->
            spec.values.getOrElse(idx) { if (idx == 0) 45f else if (idx % 2 == 1) 18f else -12f }
        }
        var running = 0f
        val ranges = deltas.map { d ->
            val start = running
            running += d
            start to running
        }
        val minVal = min(0f, ranges.minOf { min(it.first, it.second) })
        val maxVal = max(1f, ranges.maxOf { max(it.first, it.second) }) * 1.15f
        val span = max(1f, maxVal - minVal)
        drawGridLines(canvas, plot, palette)

        val slotW = plot.width() / labels.size.coerceAtLeast(1)
        val bw = (slotW * 0.52f).coerceAtMost(60f * scale)
        val posPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2E7D6B") }
        val negPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C75A44") }

        ranges.forEachIndexed { i, (s, e) ->
            val cx = plot.left + slotW * (i + 0.5f)
            val y1 = plot.bottom - ((s - minVal) / span) * plot.height()
            val y2 = plot.bottom - ((e - minVal) / span) * plot.height()
            val rect = RectF(cx - bw / 2f, min(y1, y2), cx + bw / 2f, max(y1, y2).coerceAtLeast(min(y1, y2) + 8f))
            canvas.drawRoundRect(rect, 5f * scale, 5f * scale, if (e >= s) posPaint else negPaint)
            VisualRenderSupport.drawTextBox(
                canvas, VisualRenderSupport.formatValue(deltas[i], ""),
                RectF(cx - slotW * 0.45f, rect.top - 22f * scale, cx + slotW * 0.45f, rect.top),
                11f * scale, palette.text, typeface, true, false, center = true
            )
            VisualRenderSupport.drawTextBox(
                canvas, labels[i].take(14),
                RectF(cx - slotW * 0.45f, plot.bottom + 4f * scale, cx + slotW * 0.45f, plot.bottom + 34f * scale),
                11f * scale, palette.mutedText, typeface, false, isRtl, center = true
            )
        }
    }

    private fun drawGauge(
        canvas: Canvas,
        bounds: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float
    ) {
        val value = (spec.values.firstOrNull() ?: 74f).coerceIn(0f, 100f)
        val radius = min(bounds.width() * 0.36f, bounds.height() * 0.60f)
        val cx = bounds.centerX()
        val cy = bounds.bottom - 52f * scale
        val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = VisualRenderSupport.alphaColor(palette.text, 32)
            style = Paint.Style.STROKE
            strokeWidth = 26f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primary
            style = Paint.Style.STROKE
            strokeWidth = 26f * scale
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(oval, 180f, 180f, false, trackPaint)
        canvas.drawArc(oval, 180f, 180f * (value / 100f), false, progPaint)

        val rad = (PI + PI * (value / 100.0))
        val nx = (cx + (radius - 28f * scale) * cos(rad)).toFloat()
        val ny = (cy + (radius - 28f * scale) * sin(rad)).toFloat()
        canvas.drawLine(cx, cy, nx, ny, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            strokeWidth = 5f * scale
            strokeCap = Paint.Cap.ROUND
        })
        canvas.drawCircle(cx, cy, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent })

        val label = spec.labels.firstOrNull().orEmpty().ifBlank { spec.subtitle }
        VisualRenderSupport.drawTextBox(
            canvas, VisualRenderSupport.formatValue(value, spec.unit.ifBlank { "%" }),
            RectF(cx - 100f * scale, cy - 68f * scale, cx + 100f * scale, cy - 16f * scale),
            24f * scale, palette.primary, typeface, true, false, center = true
        )
        if (label.isNotBlank()) {
            VisualRenderSupport.drawTextBox(
                canvas, label.take(40),
                RectF(bounds.left + 24f, cy + 12f * scale, bounds.right - 24f, bounds.bottom - 4f),
                13f * scale, palette.mutedText, typeface, true, isRtl, center = true
            )
        }
    }

    private fun drawLegend(
        canvas: Canvas,
        rect: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean,
        scale: Float
    ) {
        val s1 = spec.seriesNames.getOrElse(0) { if (isRtl) "سری اول" else "Series A" }
        val s2 = spec.seriesNames.getOrElse(1) { if (isRtl) "سری دوم" else "Series B" }
        val midX = rect.centerX()
        canvas.drawCircle(midX - 90f * scale, rect.centerY(), 5.5f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.primary })
        VisualRenderSupport.drawTextBox(
            canvas, s1.take(18), RectF(midX - 80f * scale, rect.top, midX - 4f, rect.bottom),
            11f * scale, palette.text, typeface, true, isRtl, center = false
        )
        canvas.drawCircle(midX + 14f * scale, rect.centerY(), 5.5f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent })
        VisualRenderSupport.drawTextBox(
            canvas, s2.take(18), RectF(midX + 24f * scale, rect.top, rect.right, rect.bottom),
            11f * scale, palette.text, typeface, true, isRtl, center = false
        )
    }
}
