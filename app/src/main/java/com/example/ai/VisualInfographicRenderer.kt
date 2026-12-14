package com.example.ai

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.model.VisualTemplateSpec
import com.example.model.VisualTemplateType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal class VisualInfographicRenderer(private val typeface: Typeface) {

    fun draw(
        canvas: Canvas,
        bounds: RectF,
        spec: VisualTemplateSpec,
        palette: DiagramPalette,
        isRtl: Boolean
    ) {
        val scale = (bounds.width() / 760f).coerceIn(0.60f, 1.45f)
        val items = VisualRenderSupport.normalizedLabels(spec, 4)

        when (spec.type) {
            VisualTemplateType.LINEAR_FLOW -> drawLinearFlow(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.CHEVRON_PIPELINE -> drawChevronPipeline(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.FUNNEL_STAGES -> drawFunnel(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.STAIRCASE_GROWTH -> drawStaircase(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.SPIRAL_ITERATION -> drawSpiralOrCycle(canvas, bounds, items, palette, isRtl, scale, spiral = true)
            VisualTemplateType.BRIDGE_TRANSITION -> drawBridge(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.CIRCULAR_CYCLE -> drawSpiralOrCycle(canvas, bounds, items, palette, isRtl, scale, spiral = false)
            VisualTemplateType.FEEDBACK_LOOP -> drawFeedbackLoop(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.DECISION_TREE_FLOW -> drawDecisionFlow(canvas, bounds, items, spec.annotations, palette, isRtl, scale)
            VisualTemplateType.SWIMLANE_WORKFLOW -> drawSwimlanes(canvas, bounds, items, spec.seriesNames, palette, isRtl, scale)

            VisualTemplateType.PYRAMID_HIERARCHY -> drawPyramid(canvas, bounds, items, palette, isRtl, scale, inverted = false)
            VisualTemplateType.INVERTED_PYRAMID -> drawPyramid(canvas, bounds, items, palette, isRtl, scale, inverted = true)
            VisualTemplateType.ORG_TREE_TOP_DOWN -> drawOrgTree(canvas, bounds, spec.subtitle.ifBlank { spec.title }, items, palette, isRtl, scale)
            VisualTemplateType.CLADOGRAM_PHYLOGENY -> drawCladogram(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.CONCENTRIC_ONION -> drawConcentricOnion(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.LAYERED_STACK_ANATOMY -> drawLayeredStack(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.RADIAL_MIND_MAP, VisualTemplateType.HUB_AND_SPOKE ->
                drawHubRadial(canvas, bounds, spec.subtitle.ifBlank { spec.title }, items, palette, isRtl, scale, hubStyle = spec.type == VisualTemplateType.HUB_AND_SPOKE)

            VisualTemplateType.QUADRANT_MATRIX_2X2 -> drawQuadrants(canvas, bounds, items, palette, isRtl, scale, swot = false)
            VisualTemplateType.SWOT_BOARD -> drawQuadrants(canvas, bounds, items, palette, isRtl, scale, swot = true)
            VisualTemplateType.VENN_TWO_SETS -> drawVenn(canvas, bounds, items, palette, isRtl, scale, threeSets = false)
            VisualTemplateType.VENN_THREE_SETS -> drawVenn(canvas, bounds, items, palette, isRtl, scale, threeSets = true)
            VisualTemplateType.PROS_CONS_BALANCE -> drawTwoColumnSplit(canvas, bounds, items, spec.annotations, palette, isRtl, scale, prosCons = true)
            VisualTemplateType.BEFORE_AFTER_SPLIT -> drawTwoColumnSplit(canvas, bounds, items, spec.annotations, palette, isRtl, scale, prosCons = false)
            VisualTemplateType.SPECTRUM_CONTINUUM -> drawSpectrum(canvas, bounds, items, spec.values, palette, isRtl, scale)
            VisualTemplateType.HEATMAP_GRID -> drawHeatmap(canvas, bounds, items, spec.values, palette, isRtl, scale)
            VisualTemplateType.SCORECARD_MATRIX -> drawScorecard(canvas, bounds, items, spec.values, spec.annotations, palette, isRtl, scale)

            VisualTemplateType.TIMELINE_HORIZONTAL -> drawTimelineHorizontal(canvas, bounds, items, spec.annotations, palette, isRtl, scale)
            VisualTemplateType.TIMELINE_VERTICAL -> drawTimelineVertical(canvas, bounds, items, spec.annotations, palette, isRtl, scale)
            VisualTemplateType.GANTT_SCHEDULE -> drawGantt(canvas, bounds, items, spec.values, palette, isRtl, scale)
            VisualTemplateType.LIFECYCLE_ARC -> drawLifecycleArc(canvas, bounds, items, palette, isRtl, scale)
            VisualTemplateType.MILESTONE_ERAS -> drawMilestoneEras(canvas, bounds, items, spec.annotations, palette, isRtl, scale)

            VisualTemplateType.ISHIKAWA_FISHBONE -> drawFishbone(canvas, bounds, spec.subtitle.ifBlank { spec.title }, items, palette, isRtl, scale)
            VisualTemplateType.REACTION_ENERGY_PROFILE -> drawReactionEnergy(canvas, bounds, items, spec.values, palette, isRtl, scale)
            VisualTemplateType.CHEMICAL_PATHWAY_NODES -> drawBiochemPathway(canvas, bounds, items, spec.annotations, palette, isRtl, scale)
            VisualTemplateType.FORCE_VECTOR_FREE_BODY -> drawForceVectors(canvas, bounds, items, spec.values, palette, isRtl, scale)
            VisualTemplateType.KPI_STAT_CARDS -> drawKpiCards(canvas, bounds, items, spec.values, spec.unit, palette, isRtl, scale)
            VisualTemplateType.ANATOMICAL_CALLOUT_DOSSIER -> drawCalloutDossier(canvas, bounds, spec.subtitle.ifBlank { spec.title }, items, spec.annotations, palette, isRtl, scale)
            else -> drawLinearFlow(canvas, bounds, items, palette, isRtl, scale)
        }
    }

    private fun cardPaints(palette: DiagramPalette, accentStroke: Boolean = false): Pair<Paint, Paint> {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (accentStroke) palette.accent else palette.primary
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        return fill to stroke
    }

    private fun drawLinearFlow(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val n = items.size.coerceAtLeast(1)
        val gap = 22f * scale
        val cardW = (b.width() - gap * (n - 1)) / n
        val cardH = min(b.height() * 0.72f, 200f * scale)
        val top = b.centerY() - cardH / 2f
        val (fill, stroke) = cardPaints(p)
        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 3f * scale }

        items.forEachIndexed { idx, txt ->
            val pos = if (isRtl) (n - 1 - idx) else idx
            val left = b.left + pos * (cardW + gap)
            val rect = RectF(left, top, left + cardW, top + cardH)
            canvas.drawRoundRect(rect, 14f * scale, 14f * scale, fill)
            canvas.drawRoundRect(rect, 14f * scale, 14f * scale, stroke)

            val badgeY = rect.top + 22f * scale
            canvas.drawCircle(rect.centerX(), badgeY, 15f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
            VisualRenderSupport.drawTextBox(canvas, "${idx + 1}", RectF(rect.centerX() - 14f * scale, badgeY - 12f * scale, rect.centerX() + 14f * scale, badgeY + 12f * scale), 12f * scale, Color.WHITE, typeface, true, false, true)
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(rect.left + 8f * scale, rect.top + 44f * scale, rect.right - 8f * scale, rect.bottom - 8f * scale), 12f * scale, p.text, typeface, true, isRtl, true)

            if (idx < n - 1) {
                val x1 = if (isRtl) left - 3f else rect.right + 3f
                val x2 = if (isRtl) left - gap + 3f else rect.right + gap - 3f
                canvas.drawLine(x1, rect.centerY(), x2, rect.centerY(), arrowPaint)
            }
        }
    }

    private fun drawChevronPipeline(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val n = items.size.coerceAtLeast(1)
        val h = min(b.height() * 0.56f, 145f * scale)
        val top = b.centerY() - h / 2f
        val stepW = b.width() / n
        val tip = 18f * scale

        items.forEachIndexed { idx, txt ->
            val pos = if (isRtl) n - 1 - idx else idx
            val l = b.left + pos * stepW + 3f * scale
            val r = b.left + (pos + 1) * stepW - 3f * scale
            val path = Path().apply {
                if (!isRtl) {
                    moveTo(l, top)
                    lineTo(r - tip, top)
                    lineTo(r, top + h / 2f)
                    lineTo(r - tip, top + h)
                    lineTo(l, top + h)
                    if (pos > 0) lineTo(l + tip, top + h / 2f)
                    close()
                } else {
                    moveTo(r, top)
                    lineTo(l + tip, top)
                    lineTo(l, top + h / 2f)
                    lineTo(l + tip, top + h)
                    lineTo(r, top + h)
                    if (pos < n - 1) lineTo(r - tip, top + h / 2f)
                    close()
                }
            }
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.seriesColors[idx % p.seriesColors.size]
            })
            VisualRenderSupport.drawTextBox(
                canvas, txt,
                RectF(l + tip * 0.9f, top + 10f * scale, r - tip * 0.9f, top + h - 10f * scale),
                12f * scale, Color.WHITE, typeface, true, isRtl, center = true
            )
        }
    }

    private fun drawFunnel(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val n = items.size.coerceAtLeast(1)
        val gap = 8f * scale
        val layerH = (b.height() - gap * (n - 1)) / n
        val maxW = b.width() * 0.88f

        items.forEachIndexed { idx, txt ->
            val topRatio = 1f - (idx.toFloat() / (n + 0.6f)) * 0.65f
            val botRatio = 1f - ((idx + 1).toFloat() / (n + 0.6f)) * 0.65f
            val y1 = b.top + idx * (layerH + gap)
            val y2 = y1 + layerH
            val wt = maxW * topRatio
            val wb = maxW * botRatio
            val cx = b.centerX()
            val path = Path().apply {
                moveTo(cx - wt / 2f, y1)
                lineTo(cx + wt / 2f, y1)
                lineTo(cx + wb / 2f, y2)
                lineTo(cx - wb / 2f, y2)
                close()
            }
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.seriesColors[idx % p.seriesColors.size] })
            VisualRenderSupport.drawTextBox(
                canvas, txt, RectF(cx - wb / 2f + 8f, y1 + 4f, cx + wb / 2f - 8f, y2 - 4f),
                12.5f * scale, Color.WHITE, typeface, true, isRtl, true
            )
        }
    }

    private fun drawStaircase(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val n = items.size.coerceAtLeast(1)
        val stepW = b.width() / n
        val minH = b.height() * 0.28f
        val maxH = b.height() * 0.90f
        items.forEachIndexed { idx, txt ->
            val ratio = (idx + 1f) / n
            val h = minH + (maxH - minH) * ratio
            val pos = if (isRtl) n - 1 - idx else idx
            val rect = RectF(b.left + pos * stepW + 5f * scale, b.bottom - h, b.left + (pos + 1) * stepW - 5f * scale, b.bottom)
            canvas.drawRoundRect(rect, 10f * scale, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.seriesColors[idx % p.seriesColors.size]
            })
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(rect.left + 6f, rect.top + 8f, rect.right - 6f, rect.bottom - 8f), 11.5f * scale, Color.WHITE, typeface, true, isRtl, true)
        }
    }

    private fun drawSpiralOrCycle(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float, spiral: Boolean) {
        val items = raw.take(6)
        val n = items.size.coerceAtLeast(3)
        val cx = b.centerX()
        val cy = b.centerY()
        val rx = b.width() * 0.34f
        val ry = b.height() * 0.34f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = VisualRenderSupport.alphaColor(p.accent, 140)
            style = Paint.Style.STROKE
            strokeWidth = 4f * scale
        }
        if (spiral) {
            canvas.drawOval(RectF(cx - rx * 0.7f, cy - ry * 0.7f, cx + rx * 0.7f, cy + ry * 0.7f), ringPaint)
        }
        canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), ringPaint)

        val (fill, stroke) = cardPaints(p, accentStroke = true)
        val boxW = 148f * scale
        val boxH = 54f * scale
        items.forEachIndexed { idx, txt ->
            val mult = if (spiral) (0.72f + 0.35f * idx / n) else 1f
            val angle = -PI / 2 + 2 * PI * idx / n
            val px = (cx + rx * mult * cos(angle)).toFloat()
            val py = (cy + ry * mult * sin(angle)).toFloat()
            val rect = RectF(px - boxW / 2f, py - boxH / 2f, px + boxW / 2f, py + boxH / 2f)
            canvas.drawRoundRect(rect, 12f * scale, 12f * scale, fill)
            canvas.drawRoundRect(rect, 12f * scale, 12f * scale, stroke)
            VisualRenderSupport.drawTextBox(canvas, "${idx + 1}. $txt", RectF(rect.left + 8f, rect.top + 4f, rect.right - 8f, rect.bottom - 4f), 11.5f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawBridge(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val leftTxt = raw.getOrElse(0) { if (isRtl) "وضعیت فعلی" else "Current" }
        val midTxt = raw.getOrElse(1) { if (isRtl) "پل گذار / راهکار" else "Bridge Mechanism" }
        val rightTxt = raw.getOrElse(2) { if (isRtl) "وضعیت هدف" else "Target" }
        val colW = b.width() * 0.28f
        val pillarH = b.height() * 0.74f
        val rLeft = RectF(b.left + 10f * scale, b.bottom - pillarH, b.left + colW, b.bottom - 10f * scale)
        val rRight = RectF(b.right - colW, b.bottom - pillarH, b.right - 10f * scale, b.bottom - 10f * scale)
        val bridgeRect = RectF(rLeft.right + 8f * scale, rLeft.top + 10f * scale, rRight.left - 8f * scale, rLeft.top + 78f * scale)

        canvas.drawRoundRect(rLeft, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
        canvas.drawRoundRect(rRight, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.secondary })
        canvas.drawRoundRect(bridgeRect, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })

        VisualRenderSupport.drawTextBox(canvas, leftTxt, rLeft, 13f * scale, Color.WHITE, typeface, true, isRtl, true)
        VisualRenderSupport.drawTextBox(canvas, midTxt, bridgeRect, 13f * scale, Color.WHITE, typeface, true, isRtl, true)
        VisualRenderSupport.drawTextBox(canvas, rightTxt, rRight, 13f * scale, Color.WHITE, typeface, true, isRtl, true)
    }

    private fun drawFeedbackLoop(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = (0 until 4).map { raw.getOrElse(it) { "مرحله ${it + 1}" } }
        val w = b.width() * 0.36f
        val h = b.height() * 0.32f
        val rects = listOf(
            RectF(b.centerX() - w / 2f, b.top + 8f * scale, b.centerX() + w / 2f, b.top + h),
            RectF(b.right - w, b.centerY() - h / 2f, b.right - 8f * scale, b.centerY() + h / 2f),
            RectF(b.centerX() - w / 2f, b.bottom - h, b.centerX() + w / 2f, b.bottom - 8f * scale),
            RectF(b.left + 8f * scale, b.centerY() - h / 2f, b.left + w, b.centerY() + h / 2f)
        )
        val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accent
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * scale
        }
        canvas.drawOval(RectF(b.left + w * 0.45f, b.top + h * 0.45f, b.right - w * 0.45f, b.bottom - h * 0.45f), lineP)
        val (fill, stroke) = cardPaints(p)
        rects.forEachIndexed { idx, r ->
            canvas.drawRoundRect(r, 14f * scale, 14f * scale, fill)
            canvas.drawRoundRect(r, 14f * scale, 14f * scale, stroke)
            VisualRenderSupport.drawTextBox(canvas, items[idx], RectF(r.left + 8f, r.top + 6f, r.right - 8f, r.bottom - 6f), 12f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawDecisionFlow(canvas: Canvas, b: RectF, raw: List<String>, annotations: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val rootQ = raw.getOrElse(0) { if (isRtl) "شرط کلیدی" else "Decision Condition" }
        val yesNode = raw.getOrElse(1) { if (isRtl) "مسیر بله / تایید" else "True Branch" }
        val noNode = raw.getOrElse(2) { if (isRtl) "مسیر خیر / جایگزین" else "False Branch" }
        val yesLbl = annotations.getOrElse(0) { if (isRtl) "بله" else "YES" }
        val noLbl = annotations.getOrElse(1) { if (isRtl) "خیر" else "NO" }

        val cx = b.centerX()
        val topCy = b.top + b.height() * 0.25f
        val dW = 140f * scale
        val dH = 68f * scale
        val diamond = Path().apply {
            moveTo(cx, topCy - dH)
            lineTo(cx + dW, topCy)
            lineTo(cx, topCy + dH)
            lineTo(cx - dW, topCy)
            close()
        }
        val lRect = RectF(b.left + 20f * scale, b.bottom - 120f * scale, b.centerX() - 28f * scale, b.bottom - 14f * scale)
        val rRect = RectF(b.centerX() + 28f * scale, b.bottom - 120f * scale, b.right - 20f * scale, b.bottom - 14f * scale)
        val conn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 3f * scale }
        canvas.drawLine(cx - dW * 0.5f, topCy + dH * 0.5f, lRect.centerX(), lRect.top, conn)
        canvas.drawLine(cx + dW * 0.5f, topCy + dH * 0.5f, rRect.centerX(), rRect.top, conn)

        canvas.drawPath(diamond, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
        VisualRenderSupport.drawTextBox(canvas, rootQ, RectF(cx - dW * 0.72f, topCy - dH * 0.55f, cx + dW * 0.72f, topCy + dH * 0.55f), 12f * scale, Color.WHITE, typeface, true, isRtl, true)

        val (fill, stroke) = cardPaints(p)
        canvas.drawRoundRect(lRect, 14f * scale, 14f * scale, fill); canvas.drawRoundRect(lRect, 14f * scale, 14f * scale, stroke)
        canvas.drawRoundRect(rRect, 14f * scale, 14f * scale, fill); canvas.drawRoundRect(rRect, 14f * scale, 14f * scale, stroke)
        VisualRenderSupport.drawTextBox(canvas, "$yesLbl: $yesNode", RectF(lRect.left + 10f, lRect.top + 8f, lRect.right - 10f, lRect.bottom - 8f), 12f * scale, p.text, typeface, true, isRtl, true)
        VisualRenderSupport.drawTextBox(canvas, "$noLbl: $noNode", RectF(rRect.left + 10f, rRect.top + 8f, rRect.right - 10f, rRect.bottom - 8f), 12f * scale, p.text, typeface, true, isRtl, true)
    }

    private fun drawSwimlanes(canvas: Canvas, b: RectF, raw: List<String>, series: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val laneH = (b.height() - 18f * scale) / 2f
        val lane1Name = series.getOrElse(0) { if (isRtl) "مسیر A" else "Lane A" }
        val lane2Name = series.getOrElse(1) { if (isRtl) "مسیر B" else "Lane B" }
        val half = (raw.size + 1) / 2
        val l1Items = raw.take(half.coerceAtLeast(1))
        val l2Items = raw.drop(half.coerceAtLeast(1)).ifEmpty { listOf(raw.last()) }

        listOf(lane1Name to l1Items, lane2Name to l2Items).forEachIndexed { laneIdx, (name, items) ->
            val top = b.top + laneIdx * (laneH + 18f * scale)
            val laneRect = RectF(b.left, top, b.right, top + laneH)
            canvas.drawRoundRect(laneRect, 12f * scale, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = VisualRenderSupport.alphaColor(if (laneIdx == 0) p.primary else p.accent, 22)
            })
            val labelW = 92f * scale
            val badgeRect = if (isRtl) RectF(laneRect.right - labelW, top, laneRect.right, top + laneH) else RectF(laneRect.left, top, laneRect.left + labelW, top + laneH)
            canvas.drawRoundRect(badgeRect, 12f * scale, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (laneIdx == 0) p.primary else p.accent })
            VisualRenderSupport.drawTextBox(canvas, name, badgeRect, 12f * scale, Color.WHITE, typeface, true, isRtl, true)

            val contentLeft = if (isRtl) laneRect.left + 10f else badgeRect.right + 10f
            val contentRight = if (isRtl) badgeRect.left - 10f else laneRect.right - 10f
            val subRect = RectF(contentLeft, top + 12f * scale, contentRight, top + laneH - 12f * scale)
            drawLinearFlow(canvas, subRect, items, p, isRtl, scale * 0.88f)
        }
    }

    private fun drawPyramid(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float, inverted: Boolean) {
        val items = raw.take(5)
        val n = items.size.coerceAtLeast(1)
        val gap = 6f * scale
        val layerH = (b.height() - gap * (n - 1)) / n
        val cx = b.centerX()
        val maxW = b.width() * 0.88f

        items.forEachIndexed { idx, txt ->
            val tTop = if (inverted) 1f - idx.toFloat() / n else idx.toFloat() / n
            val tBot = if (inverted) 1f - (idx + 1).toFloat() / n else (idx + 1).toFloat() / n
            val wt = maxW * (0.22f + 0.78f * tTop)
            val wb = maxW * (0.22f + 0.78f * tBot)
            val y1 = b.top + idx * (layerH + gap)
            val y2 = y1 + layerH
            val path = Path().apply {
                moveTo(cx - wt / 2f, y1); lineTo(cx + wt / 2f, y1)
                lineTo(cx + wb / 2f, y2); lineTo(cx - wb / 2f, y2); close()
            }
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.seriesColors[idx % p.seriesColors.size] })
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(cx - maxOf(wt, wb) * 0.42f, y1 + 4f, cx + maxOf(wt, wb) * 0.42f, y2 - 4f), 12f * scale, Color.WHITE, typeface, true, isRtl, true)
        }
    }

    private fun drawOrgTree(canvas: Canvas, b: RectF, rootTitle: String, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val rootRect = RectF(b.centerX() - 140f * scale, b.top + 8f * scale, b.centerX() + 140f * scale, b.top + 74f * scale)
        canvas.drawRoundRect(rootRect, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
        VisualRenderSupport.drawTextBox(canvas, rootTitle.take(40), rootRect, 13f * scale, Color.WHITE, typeface, true, isRtl, true)

        val n = items.size.coerceAtLeast(1)
        val gap = 14f * scale
        val childW = (b.width() - gap * (n - 1)) / n
        val childTop = b.bottom - min(b.height() * 0.48f, 150f * scale)
        val midY = (rootRect.bottom + childTop) / 2f
        val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 2.6f * scale }
        canvas.drawLine(rootRect.centerX(), rootRect.bottom, rootRect.centerX(), midY, lineP)

        val (fill, stroke) = cardPaints(p)
        items.forEachIndexed { idx, txt ->
            val l = b.left + idx * (childW + gap)
            val rect = RectF(l, childTop, l + childW, b.bottom - 10f * scale)
            canvas.drawLine(rootRect.centerX(), midY, rect.centerX(), midY, lineP)
            canvas.drawLine(rect.centerX(), midY, rect.centerX(), rect.top, lineP)
            canvas.drawRoundRect(rect, 12f * scale, 12f * scale, fill)
            canvas.drawRoundRect(rect, 12f * scale, 12f * scale, stroke)
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(rect.left + 6f, rect.top + 6f, rect.right - 6f, rect.bottom - 6f), 11.5f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawCladogram(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(6)
        val n = items.size.coerceAtLeast(2)
        val stemP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary; strokeWidth = 3.5f * scale }
        val startX = if (isRtl) b.right - 40f * scale else b.left + 40f * scale
        val endX = if (isRtl) b.left + 210f * scale else b.right - 210f * scale
        canvas.drawLine(startX, b.bottom - 24f * scale, endX, b.top + 28f * scale, stemP)

        items.forEachIndexed { idx, txt ->
            val t = (idx + 0.5f) / n
            val sx = startX + (endX - startX) * t
            val sy = (b.bottom - 24f * scale) + ((b.top + 28f * scale) - (b.bottom - 24f * scale)) * t
            val bx = if (isRtl) sx - 70f * scale else sx + 70f * scale
            val by = sy - 24f * scale
            canvas.drawLine(sx, sy, bx, by, stemP)
            val box = if (isRtl) RectF(b.left + 8f, by - 22f * scale, bx - 6f, by + 22f * scale) else RectF(bx + 6f, by - 22f * scale, b.right - 8f, by + 22f * scale)
            canvas.drawRoundRect(box, 10f * scale, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg })
            canvas.drawRoundRect(box, 10f * scale, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; style = Paint.Style.STROKE; strokeWidth = 2f })
            VisualRenderSupport.drawTextBox(canvas, txt, box, 11.5f * scale, p.text, typeface, true, isRtl, false)
        }
    }

    private fun drawConcentricOnion(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val n = items.size.coerceAtLeast(2)
        val maxR = min(b.width() * 0.42f, b.height() * 0.46f)
        val cx = b.centerX() - if (isRtl) -b.width() * 0.14f else b.width() * 0.14f
        val cy = b.centerY()
        for (i in n - 1 downTo 0) {
            val r = maxR * ((i + 1f) / n)
            canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = VisualRenderSupport.alphaColor(p.seriesColors[i % p.seriesColors.size], 210)
            })
        }
        val listLeft = if (isRtl) b.left + 14f * scale else cx + maxR + 18f * scale
        val listRight = if (isRtl) cx - maxR - 18f * scale else b.right - 14f * scale
        val rowH = b.height() / n
        items.forEachIndexed { idx, txt ->
            val y = b.top + idx * rowH
            canvas.drawCircle(if (isRtl) listRight - 8f * scale else listLeft + 8f * scale, y + rowH / 2f, 7f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.seriesColors[idx % p.seriesColors.size]
            })
            val rect = if (isRtl) RectF(listLeft, y, listRight - 20f * scale, y + rowH) else RectF(listLeft + 20f * scale, y, listRight, y + rowH)
            VisualRenderSupport.drawTextBox(canvas, txt, rect, 12f * scale, p.text, typeface, true, isRtl, false)
        }
    }

    private fun drawLayeredStack(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(6)
        val n = items.size.coerceAtLeast(1)
        val gap = 8f * scale
        val h = (b.height() - gap * (n - 1)) / n
        items.forEachIndexed { idx, txt ->
            val y = b.top + idx * (h + gap)
            val rect = RectF(b.left + 20f * scale, y, b.right - 20f * scale, y + h)
            canvas.drawRoundRect(rect, 12f * scale, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.seriesColors[idx % p.seriesColors.size]
            })
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(rect.left + 12f, rect.top + 4f, rect.right - 12f, rect.bottom - 4f), 12.5f * scale, Color.WHITE, typeface, true, isRtl, true)
        }
    }

    private fun drawHubRadial(canvas: Canvas, b: RectF, centerLabel: String, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float, hubStyle: Boolean) {
        val items = raw.take(6)
        val cx = b.centerX()
        val cy = b.centerY()
        val rx = b.width() * 0.35f
        val ry = b.height() * 0.34f
        val conn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 2.8f * scale }
        val (fill, stroke) = cardPaints(p)
        val nodeW = 165f * scale
        val nodeH = 56f * scale

        items.forEachIndexed { idx, txt ->
            val angle = -PI / 2 + 2 * PI * idx / items.size.coerceAtLeast(1)
            val nx = (cx + rx * cos(angle)).toFloat()
            val ny = (cy + ry * sin(angle)).toFloat()
            canvas.drawLine(cx, cy, nx, ny, conn)
            val rect = RectF(nx - nodeW / 2f, ny - nodeH / 2f, nx + nodeW / 2f, ny + nodeH / 2f)
            canvas.drawRoundRect(rect, if (hubStyle) 10f * scale else 22f * scale, if (hubStyle) 10f * scale else 22f * scale, fill)
            canvas.drawRoundRect(rect, if (hubStyle) 10f * scale else 22f * scale, if (hubStyle) 10f * scale else 22f * scale, stroke)
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(rect.left + 8f, rect.top + 4f, rect.right - 8f, rect.bottom - 4f), 11.5f * scale, p.text, typeface, true, isRtl, true)
        }

        val hubR = 54f * scale
        if (hubStyle) {
            val hr = RectF(cx - 88f * scale, cy - 42f * scale, cx + 88f * scale, cy + 42f * scale)
            canvas.drawRoundRect(hr, 16f * scale, 16f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
            VisualRenderSupport.drawTextBox(canvas, centerLabel.take(36), hr, 12.5f * scale, Color.WHITE, typeface, true, isRtl, true)
        } else {
            canvas.drawCircle(cx, cy, hubR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
            VisualRenderSupport.drawTextBox(canvas, centerLabel.take(32), RectF(cx - hubR * 0.85f, cy - hubR * 0.65f, cx + hubR * 0.85f, cy + hubR * 0.65f), 12f * scale, Color.WHITE, typeface, true, isRtl, true)
        }
    }

    private fun drawQuadrants(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float, swot: Boolean) {
        val labels = (0 until 4).map { idx ->
            val prefix = if (swot) listOf("S • نقاط قوت: ", "W • نقاط ضعف: ", "O • فرصت‌ها: ", "T • تهدیدها: ")[idx] else ""
            prefix + raw.getOrElse(idx) { "بخش ${idx + 1}" }
        }
        val gap = 12f * scale
        val qw = (b.width() - gap) / 2f
        val qh = (b.height() - gap) / 2f
        val rects = listOf(
            RectF(b.left, b.top, b.left + qw, b.top + qh),
            RectF(b.left + qw + gap, b.top, b.right, b.top + qh),
            RectF(b.left, b.top + qh + gap, b.left + qw, b.bottom),
            RectF(b.left + qw + gap, b.top + qh + gap, b.right, b.bottom)
        )
        rects.forEachIndexed { idx, r ->
            val col = p.seriesColors[idx % p.seriesColors.size]
            canvas.drawRoundRect(r, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VisualRenderSupport.alphaColor(col, 30) })
            canvas.drawRoundRect(r, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.STROKE; strokeWidth = 2.2f * scale })
            VisualRenderSupport.drawTextBox(canvas, labels[idx], RectF(r.left + 12f, r.top + 10f, r.right - 12f, r.bottom - 10f), 12.5f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawVenn(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float, threeSets: Boolean) {
        val r = min(b.width() * 0.25f, b.height() * 0.36f)
        val centers = if (threeSets) {
            listOf(
                b.centerX() - r * 0.52f to b.centerY() - r * 0.22f,
                b.centerX() + r * 0.52f to b.centerY() - r * 0.22f,
                b.centerX() to b.centerY() + r * 0.52f
            )
        } else {
            listOf(b.centerX() - r * 0.56f to b.centerY(), b.centerX() + r * 0.56f to b.centerY())
        }
        centers.forEachIndexed { idx, (cx, cy) ->
            val col = p.seriesColors[idx % p.seriesColors.size]
            canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VisualRenderSupport.alphaColor(col, 72) })
            canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.STROKE; strokeWidth = 2.5f * scale })
            VisualRenderSupport.drawTextBox(canvas, raw.getOrElse(idx) { "مجموعه ${idx + 1}" }, RectF(cx - r * 0.72f, cy - 30f * scale, cx + r * 0.72f, cy + 30f * scale), 12f * scale, p.text, typeface, true, isRtl, true)
        }
        if (raw.size > centers.size) {
            VisualRenderSupport.drawTextBox(canvas, raw[centers.size], RectF(b.centerX() - 60f * scale, b.centerY() - 22f * scale, b.centerX() + 60f * scale, b.centerY() + 22f * scale), 11f * scale, p.primary, typeface, true, isRtl, true)
        }
    }

    private fun drawTwoColumnSplit(canvas: Canvas, b: RectF, raw: List<String>, annotations: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float, prosCons: Boolean) {
        val leftHead = annotations.getOrElse(0) { if (prosCons) (if (isRtl) "مزایا و نقاط قوت" else "Pros") else (if (isRtl) "وضعیت قبل" else "Before") }
        val rightHead = annotations.getOrElse(1) { if (prosCons) (if (isRtl) "معایب و چالش‌ها" else "Cons") else (if (isRtl) "وضعیت بعد" else "After") }
        val half = (raw.size + 1) / 2
        val leftItems = raw.take(half.coerceAtLeast(1)).joinToString("\n• ", prefix = "• ")
        val rightItems = raw.drop(half.coerceAtLeast(1)).ifEmpty { listOf(raw.last()) }.joinToString("\n• ", prefix = "• ")

        val gap = 16f * scale
        val colW = (b.width() - gap) / 2f
        val r1 = RectF(b.left, b.top, b.left + colW, b.bottom)
        val r2 = RectF(b.left + colW + gap, b.top, b.right, b.bottom)
        val c1 = if (prosCons) Color.parseColor("#2E7D6B") else p.primary
        val c2 = if (prosCons) Color.parseColor("#B55D3D") else p.accent

        listOf(Triple(r1, leftHead, leftItems to c1), Triple(r2, rightHead, rightItems to c2)).forEach { (r, head, pair) ->
            canvas.drawRoundRect(r, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg })
            canvas.drawRoundRect(r, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pair.second; style = Paint.Style.STROKE; strokeWidth = 2.2f })
            val hRect = RectF(r.left, r.top, r.right, r.top + 42f * scale)
            canvas.drawRoundRect(hRect, 12f * scale, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pair.second })
            VisualRenderSupport.drawTextBox(canvas, head, hRect, 13f * scale, Color.WHITE, typeface, true, isRtl, true)
            VisualRenderSupport.drawTextBox(canvas, pair.first, RectF(r.left + 12f, hRect.bottom + 10f, r.right - 12f, r.bottom - 10f), 12f * scale, p.text, typeface, false, isRtl, false)
        }
    }

    private fun drawSpectrum(canvas: Canvas, b: RectF, raw: List<String>, values: List<Float>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val barRect = RectF(b.left + 32f * scale, b.centerY() - 12f * scale, b.right - 32f * scale, b.centerY() + 12f * scale)
        canvas.drawRoundRect(barRect, 12f * scale, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VisualRenderSupport.alphaColor(p.primary, 65) })
        val n = raw.size.coerceAtLeast(2).coerceAtMost(6)
        raw.take(n).forEachIndexed { idx, txt ->
            val pct = values.getOrNull(idx)?.coerceIn(0f, 100f)?.div(100f) ?: (idx.toFloat() / (n - 1).coerceAtLeast(1))
            val x = barRect.left + pct * barRect.width()
            canvas.drawCircle(x, barRect.centerY(), 11f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.seriesColors[idx % p.seriesColors.size] })
            val above = idx % 2 == 0
            val y1 = if (above) barRect.top - 64f * scale else barRect.bottom + 10f * scale
            val y2 = if (above) barRect.top - 8f * scale else barRect.bottom + 66f * scale
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(x - 64f * scale, y1, x + 64f * scale, y2), 11.5f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawHeatmap(canvas: Canvas, b: RectF, raw: List<String>, values: List<Float>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val cols = 3
        val rows = 3
        val cellW = b.width() / cols
        val cellH = b.height() / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                val intensity = (values.getOrNull(idx) ?: ((idx * 17 % 90) + 15f)).coerceIn(10f, 100f) / 100f
                val rect = RectF(b.left + c * cellW + 4f, b.top + r * cellH + 4f, b.left + (c + 1) * cellW - 4f, b.top + (r + 1) * cellH - 4f)
                canvas.drawRoundRect(rect, 10f * scale, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = VisualRenderSupport.alphaColor(p.primary, (45 + intensity * 195).toInt())
                })
                val lbl = raw.getOrNull(idx) ?: "${(intensity * 100).toInt()}%"
                VisualRenderSupport.drawTextBox(canvas, lbl, rect, 12f * scale, if (intensity > 0.55f) Color.WHITE else p.text, typeface, true, isRtl, true)
            }
        }
    }

    private fun drawScorecard(canvas: Canvas, b: RectF, raw: List<String>, values: List<Float>, annotations: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val rowH = b.height() / items.size.coerceAtLeast(1)
        items.forEachIndexed { idx, txt ->
            val top = b.top + idx * rowH + 4f * scale
            val rect = RectF(b.left + 8f, top, b.right - 8f, top + rowH - 8f * scale)
            canvas.drawRoundRect(rect, 10f * scale, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg })
            canvas.drawRoundRect(rect, 10f * scale, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VisualRenderSupport.alphaColor(p.accent, 140); style = Paint.Style.STROKE; strokeWidth = 1.6f })
            val score = (values.getOrNull(idx) ?: (90f - idx * 8f)).coerceIn(0f, 100f)
            val note = annotations.getOrNull(idx) ?: "${score.toInt()}/100"
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(rect.left + 12f, rect.top, rect.right - 95f * scale, rect.bottom), 12f * scale, p.text, typeface, true, isRtl, false)
            VisualRenderSupport.drawTextBox(canvas, note, RectF(rect.right - 90f * scale, rect.top, rect.right - 10f, rect.bottom), 12.5f * scale, p.primary, typeface, true, false, true)
        }
    }

    private fun drawTimelineHorizontal(canvas: Canvas, b: RectF, raw: List<String>, annotations: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val n = items.size.coerceAtLeast(1)
        val cy = b.centerY()
        canvas.drawLine(b.left + 28f * scale, cy, b.right - 28f * scale, cy, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 4f * scale })
        val stepW = (b.width() - 56f * scale) / n
        items.forEachIndexed { idx, txt ->
            val pos = if (isRtl) n - 1 - idx else idx
            val cx = b.left + 28f * scale + stepW * (pos + 0.5f)
            canvas.drawCircle(cx, cy, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
            val above = idx % 2 == 0
            val box = if (above) RectF(cx - stepW * 0.45f, b.top + 10f * scale, cx + stepW * 0.45f, cy - 20f * scale)
            else RectF(cx - stepW * 0.45f, cy + 20f * scale, cx + stepW * 0.45f, b.bottom - 10f * scale)
            val date = annotations.getOrNull(idx)?.let { "$it — " }.orEmpty()
            canvas.drawRoundRect(box, 10f * scale, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg })
            VisualRenderSupport.drawTextBox(canvas, "$date$txt", RectF(box.left + 6f, box.top + 4f, box.right - 6f, box.bottom - 4f), 11.5f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawTimelineVertical(canvas: Canvas, b: RectF, raw: List<String>, annotations: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val spineX = if (isRtl) b.right - 64f * scale else b.left + 64f * scale
        canvas.drawLine(spineX, b.top + 16f, spineX, b.bottom - 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 3.5f * scale })
        val rowH = b.height() / items.size.coerceAtLeast(1)
        items.forEachIndexed { idx, txt ->
            val cy = b.top + rowH * (idx + 0.5f)
            canvas.drawCircle(spineX, cy, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
            val card = if (isRtl) RectF(b.left + 12f, cy - rowH * 0.4f, spineX - 24f * scale, cy + rowH * 0.4f)
            else RectF(spineX + 24f * scale, cy - rowH * 0.4f, b.right - 12f, cy + rowH * 0.4f)
            canvas.drawRoundRect(card, 12f * scale, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg })
            val prefix = annotations.getOrNull(idx)?.let { "$it: " }.orEmpty()
            VisualRenderSupport.drawTextBox(canvas, "$prefix$txt", RectF(card.left + 10f, card.top + 4f, card.right - 10f, card.bottom - 4f), 12f * scale, p.text, typeface, true, isRtl, false)
        }
    }

    private fun drawGantt(canvas: Canvas, b: RectF, raw: List<String>, values: List<Float>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(6)
        val n = items.size.coerceAtLeast(1)
        val rowH = b.height() / n
        val labelW = b.width() * 0.30f
        val barAreaLeft = b.left + labelW + 12f * scale
        val barAreaW = b.right - barAreaLeft - 12f * scale
        items.forEachIndexed { idx, txt ->
            val y = b.top + idx * rowH
            val startFrac = (idx.toFloat() / (n + 1)).coerceIn(0f, 0.7f)
            val durFrac = (values.getOrNull(idx)?.div(100f) ?: 0.35f).coerceIn(0.18f, 1f - startFrac)
            val rect = RectF(barAreaLeft + startFrac * barAreaW, y + rowH * 0.22f, barAreaLeft + (startFrac + durFrac) * barAreaW, y + rowH * 0.78f)
            canvas.drawRoundRect(rect, 8f * scale, 8f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.seriesColors[idx % p.seriesColors.size] })
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(b.left + 4f, y, b.left + labelW, y + rowH), 11.5f * scale, p.text, typeface, true, isRtl, false)
        }
    }

    private fun drawLifecycleArc(canvas: Canvas, b: RectF, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(5)
        val oval = RectF(b.left + 50f * scale, b.top + 30f * scale, b.right - 50f * scale, b.bottom + b.height() * 0.45f)
        canvas.drawArc(oval, 195f, 150f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accent; style = Paint.Style.STROKE; strokeWidth = 4f * scale
        })
        val n = items.size.coerceAtLeast(1)
        val (fill, stroke) = cardPaints(p)
        items.forEachIndexed { idx, txt ->
            val angleDeg = 200f + (140f * idx / maxOf(1, n - 1))
            val rad = Math.toRadians(angleDeg.toDouble())
            val cx = oval.centerX() + (oval.width() / 2f) * cos(rad).toFloat()
            val cy = oval.centerY() + (oval.height() / 2f) * sin(rad).toFloat()
            val card = RectF(cx - 64f * scale, cy - 26f * scale, cx + 64f * scale, cy + 26f * scale)
            canvas.drawRoundRect(card, 12f * scale, 12f * scale, fill)
            canvas.drawRoundRect(card, 12f * scale, 12f * scale, stroke)
            VisualRenderSupport.drawTextBox(canvas, txt, card, 11f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawMilestoneEras(canvas: Canvas, b: RectF, raw: List<String>, annotations: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(4)
        val gap = 12f * scale
        val colW = (b.width() - gap * (items.size - 1)) / items.size.coerceAtLeast(1)
        items.forEachIndexed { idx, txt ->
            val pos = if (isRtl) items.size - 1 - idx else idx
            val r = RectF(b.left + pos * (colW + gap), b.top + 8f, b.left + (pos + 1) * colW + pos * gap - gap, b.bottom - 8f)
            val col = p.seriesColors[idx % p.seriesColors.size]
            canvas.drawRoundRect(r, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg })
            canvas.drawRoundRect(RectF(r.left, r.top, r.right, r.top + 48f * scale), 12f * scale, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
            val era = annotations.getOrNull(idx) ?: "${idx + 1}"
            VisualRenderSupport.drawTextBox(canvas, era, RectF(r.left + 6f, r.top + 4f, r.right - 6f, r.top + 44f * scale), 12.5f * scale, Color.WHITE, typeface, true, isRtl, true)
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(r.left + 8f, r.top + 56f * scale, r.right - 8f, r.bottom - 10f), 11.5f * scale, p.text, typeface, false, isRtl, true)
        }
    }

    private fun drawFishbone(canvas: Canvas, b: RectF, effectTitle: String, raw: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val cy = b.centerY()
        val tailX = if (isRtl) b.right - 24f * scale else b.left + 24f * scale
        val headX = if (isRtl) b.left + 150f * scale else b.right - 150f * scale
        val boneP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary; strokeWidth = 3.5f * scale }
        canvas.drawLine(tailX, cy, headX, cy, boneP)
        val headRect = if (isRtl) RectF(b.left + 8f, cy - 42f * scale, headX, cy + 42f * scale) else RectF(headX, cy - 42f * scale, b.right - 8f, cy + 42f * scale)
        canvas.drawRoundRect(headRect, 14f * scale, 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
        VisualRenderSupport.drawTextBox(canvas, effectTitle.take(30), headRect, 12f * scale, Color.WHITE, typeface, true, isRtl, true)

        val causes = raw.take(6)
        causes.forEachIndexed { idx, txt ->
            val topSide = idx % 2 == 0
            val pairIdx = idx / 2
            val xFrac = (pairIdx + 0.5f) / ((causes.size + 1) / 2).coerceAtLeast(1)
            val sx = tailX + (headX - tailX) * xFrac * 0.85f
            val ex = sx - (if (isRtl) -42f else 42f) * scale
            val ey = if (topSide) b.top + 42f * scale else b.bottom - 42f * scale
            canvas.drawLine(sx, cy, ex, ey, boneP)
            val box = RectF(ex - 72f * scale, if (topSide) b.top + 4f else ey + 4f, ex + 72f * scale, if (topSide) ey - 4f else b.bottom - 4f)
            VisualRenderSupport.drawTextBox(canvas, txt, box, 11f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawReactionEnergy(canvas: Canvas, b: RectF, raw: List<String>, values: List<Float>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val rLvl = b.bottom - ((values.getOrElse(0) { 42f }).coerceIn(15f, 80f) / 100f) * b.height() * 0.7f
        val eaPeak = b.top + 34f * scale
        val pLvl = b.bottom - ((values.getOrElse(1) { 24f }).coerceIn(10f, 80f) / 100f) * b.height() * 0.7f
        val path = Path().apply {
            moveTo(b.left + 32f * scale, rLvl)
            lineTo(b.left + b.width() * 0.28f, rLvl)
            cubicTo(b.left + b.width() * 0.40f, rLvl, b.centerX() - 40f * scale, eaPeak, b.centerX(), eaPeak)
            cubicTo(b.centerX() + 40f * scale, eaPeak, b.left + b.width() * 0.62f, pLvl, b.left + b.width() * 0.72f, pLvl)
            lineTo(b.right - 32f * scale, pLvl)
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary; style = Paint.Style.STROKE; strokeWidth = 4.2f * scale })
        VisualRenderSupport.drawTextBox(canvas, raw.getOrElse(0) { if (isRtl) "واکنش‌دهنده‌ها" else "Reactants" }, RectF(b.left + 20f, rLvl - 32f * scale, b.left + b.width() * 0.30f, rLvl - 4f), 11.5f * scale, p.text, typeface, true, isRtl, true)
        VisualRenderSupport.drawTextBox(canvas, raw.getOrElse(1) { if (isRtl) "انرژی فعال‌سازی (Ea)" else "Activation Energy (Ea)" }, RectF(b.centerX() - 90f * scale, eaPeak - 28f * scale, b.centerX() + 90f * scale, eaPeak), 11.5f * scale, p.accent, typeface, true, isRtl, true)
        VisualRenderSupport.drawTextBox(canvas, raw.getOrElse(2) { if (isRtl) "فرآورده‌ها" else "Products" }, RectF(b.left + b.width() * 0.68f, pLvl - 32f * scale, b.right - 20f, pLvl - 4f), 11.5f * scale, p.text, typeface, true, isRtl, true)
    }

    private fun drawBiochemPathway(canvas: Canvas, b: RectF, raw: List<String>, enzymes: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(4)
        val n = items.size.coerceAtLeast(2)
        val gap = 42f * scale
        val nodeW = (b.width() - gap * (n - 1)) / n
        val cy = b.centerY()
        val arrowP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 3.2f * scale }
        items.forEachIndexed { idx, txt ->
            val pos = if (isRtl) n - 1 - idx else idx
            val left = b.left + pos * (nodeW + gap)
            val oval = RectF(left, cy - 36f * scale, left + nodeW, cy + 36f * scale)
            canvas.drawRoundRect(oval, 24f * scale, 24f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.seriesColors[idx % p.seriesColors.size] })
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(oval.left + 8f, oval.top + 4f, oval.right - 8f, oval.bottom - 4f), 11.5f * scale, Color.WHITE, typeface, true, isRtl, true)
            if (idx < n - 1) {
                val x1 = if (isRtl) left - 4f else oval.right + 4f
                val x2 = if (isRtl) left - gap + 4f else oval.right + gap - 4f
                canvas.drawLine(x1, cy, x2, cy, arrowP)
                val cat = enzymes.getOrNull(idx).orEmpty()
                if (cat.isNotBlank()) {
                    VisualRenderSupport.drawTextBox(canvas, cat, RectF(minOf(x1, x2) - 18f, cy - 36f * scale, maxOf(x1, x2) + 18f, cy - 6f * scale), 10f * scale, p.primary, typeface, true, isRtl, true)
                }
            }
        }
    }

    private fun drawForceVectors(canvas: Canvas, b: RectF, raw: List<String>, values: List<Float>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val cx = b.centerX()
        val cy = b.centerY()
        val box = RectF(cx - 46f * scale, cy - 36f * scale, cx + 46f * scale, cy + 36f * scale)
        canvas.drawRoundRect(box, 10f * scale, 10f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
        val dirs = listOf(0f to -1f, 1f to 0f, 0f to 1f, -1f to 0f)
        val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 4.2f * scale; strokeCap = Paint.Cap.ROUND }
        raw.take(4).forEachIndexed { idx, txt ->
            val (dx, dy) = dirs[idx % 4]
            val mag = (values.getOrElse(idx) { 75f }).coerceIn(35f, 100f) / 100f
            val len = (min(b.width(), b.height()) * 0.30f) * mag
            val sx = cx + dx * 48f * scale
            val sy = cy + dy * 38f * scale
            val ex = sx + dx * len
            val ey = sy + dy * len
            canvas.drawLine(sx, sy, ex, ey, vp)
            canvas.drawCircle(ex, ey, 6f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent })
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(ex - 68f * scale, ey - 26f * scale, ex + 68f * scale, ey + 26f * scale), 11.5f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawKpiCards(canvas: Canvas, b: RectF, raw: List<String>, values: List<Float>, unit: String, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val items = raw.take(4)
        val n = items.size.coerceAtLeast(1)
        val gap = 14f * scale
        val w = (b.width() - gap * (n - 1)) / n
        items.forEachIndexed { idx, txt ->
            val r = RectF(b.left + idx * (w + gap), b.top + 18f * scale, b.left + (idx + 1) * w + idx * gap - gap, b.bottom - 18f * scale)
            val col = p.seriesColors[idx % p.seriesColors.size]
            canvas.drawRoundRect(r, 16f * scale, 16f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg })
            canvas.drawRoundRect(r, 16f * scale, 16f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.STROKE; strokeWidth = 2.4f })
            val num = VisualRenderSupport.formatValue(values.getOrElse(idx) { ((idx + 1) * 24f) }, unit)
            VisualRenderSupport.drawTextBox(canvas, num, RectF(r.left + 8f, r.top + 16f * scale, r.right - 8f, r.centerY() + 8f * scale), 20f * scale, col, typeface, true, false, true)
            VisualRenderSupport.drawTextBox(canvas, txt, RectF(r.left + 8f, r.centerY() + 10f * scale, r.right - 8f, r.bottom - 10f * scale), 12f * scale, p.text, typeface, true, isRtl, true)
        }
    }

    private fun drawCalloutDossier(canvas: Canvas, b: RectF, centerTitle: String, raw: List<String>, annotations: List<String>, p: DiagramPalette, isRtl: Boolean, scale: Float) {
        val core = RectF(b.centerX() - 95f * scale, b.centerY() - 56f * scale, b.centerX() + 95f * scale, b.centerY() + 56f * scale)
        canvas.drawRoundRect(core, 22f * scale, 22f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.primary })
        VisualRenderSupport.drawTextBox(canvas, centerTitle.take(36), core, 13f * scale, Color.WHITE, typeface, true, isRtl, true)

        val items = raw.take(4)
        val slots = listOf(
            RectF(b.left + 8f, b.top + 10f, b.centerX() - 115f * scale, b.centerY() - 10f),
            RectF(b.centerX() + 115f * scale, b.top + 10f, b.right - 8f, b.centerY() - 10f),
            RectF(b.left + 8f, b.centerY() + 10f, b.centerX() - 115f * scale, b.bottom - 10f),
            RectF(b.centerX() + 115f * scale, b.centerY() + 10f, b.right - 8f, b.bottom - 10f)
        )
        val conn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent; strokeWidth = 2.4f * scale }
        val (fill, stroke) = cardPaints(p, accentStroke = true)
        items.forEachIndexed { idx, txt ->
            val r = slots.getOrNull(idx) ?: return@forEachIndexed
            canvas.drawLine(core.centerX(), core.centerY(), r.centerX(), r.centerY(), conn)
            canvas.drawRoundRect(r, 12f * scale, 12f * scale, fill)
            canvas.drawRoundRect(r, 12f * scale, 12f * scale, stroke)
            val note = annotations.getOrNull(idx)?.let { "$txt\n($it)" } ?: txt
            VisualRenderSupport.drawTextBox(canvas, note, RectF(r.left + 8f, r.top + 6f, r.right - 8f, r.bottom - 6f), 11.5f * scale, p.text, typeface, true, isRtl, true)
        }
    }
}
