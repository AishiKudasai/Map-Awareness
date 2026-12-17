package com.mlbb.mapawareness.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import com.mlbb.mapawareness.capture.AnalysisSnapshot
import com.mlbb.mapawareness.vision.Detection
import com.mlbb.mapawareness.vision.ObjectiveId
import kotlin.math.max
import kotlin.math.min

/**
 * Phase 2 radar: shows the minimap crop being analysed, the calibrated Turtle/Lord regions,
 * and the indicators that were actually recognised in this frame. Nothing is drawn for
 * enemies that are not currently visible.
 */
class RadarView(context: Context) : View(context) {

    private var statusLines: List<String> = listOf("Waiting for capture...")
    private var snapshot: AnalysisSnapshot? = null
    private var bitmap: Bitmap? = null
    private val density = resources.displayMetrics.density

    private val bg = Paint().apply { color = Color.parseColor("#0B1426") }
    private val bitmapPaint = Paint().apply { isFilterBitmap = false }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C8D6EE")
        textSize = 11f * density
        typeface = Typeface.MONOSPACE
    }
    private val enemyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF4D4D")
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private val allyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3D8BFF")
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private val regionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF9800")
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
    }

    fun setStatus(lines: List<String>) {
        statusLines = lines
        invalidate()
    }

    fun setAnalysis(s: AnalysisSnapshot?) {
        snapshot = s
        if (s != null) {
            var b = bitmap
            if (b == null || b.width != s.previewWidth || b.height != s.previewHeight) {
                b = Bitmap.createBitmap(s.previewWidth, s.previewHeight, Bitmap.Config.ARGB_8888)
                bitmap = b
            }
            b.setPixels(s.preview, 0, s.previewWidth, 0, 0, s.previewWidth, s.previewHeight)
        } else {
            bitmap = null
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
        val footerH = 62f * density
        val availH = height - footerH
        val s = snapshot
        val b = bitmap

        if (s != null && b != null) {
            val aspect = s.previewHeight.toFloat() / s.previewWidth
            val mapW = min(width.toFloat(), availH / aspect)
            val mapH = mapW * aspect
            val left = (width - mapW) / 2f
            canvas.drawBitmap(b, null, RectF(left, 0f, left + mapW, mapH), bitmapPaint)

            val a = s.analysis
            if (a != null) {
                for (o in a.objectives) {
                    val r = o.region
                    canvas.drawRect(
                        left + r.left * mapW, r.top * mapH,
                        left + (r.left + r.width) * mapW, (r.top + r.height) * mapH, regionPaint
                    )
                    canvas.drawText(
                        if (o.id == ObjectiveId.TURTLE) "T" else "L",
                        left + r.left * mapW + 3f * density, r.top * mapH + 12f * density, text
                    )
                }
                a.enemies.forEach { drawDetection(canvas, it, enemyPaint, left, mapW, mapH) }
                a.allies.forEach { drawDetection(canvas, it, allyPaint, left, mapW, mapH) }
            }
        } else {
            canvas.drawText("No minimap frame yet", 8f * density, 20f * density, text)
        }

        val lines = ArrayList<String>(statusLines)
        val a = snapshot?.analysis
        if (snapshot != null && a == null) {
            lines.add("Crop is not a usable minimap")
            lines.add("Check calibration")
        } else if (a != null) {
            lines.add("Enemies " + a.enemies.size + "  Allies " + a.allies.size)
            lines.add("Analysis " + String.format("%.1f", a.processingMs) + " ms")
        }
        var y = height - footerH + 14f * density
        for (line in lines) {
            canvas.drawText(line, 8f * density, y, text)
            y += 14f * density
        }
    }

    private fun drawDetection(c: Canvas, d: Detection, p: Paint, left: Float, mapW: Float, mapH: Float) {
        val r = max(d.radius * mapW, 6f * density)
        c.drawCircle(left + d.x * mapW, d.y * mapH, r, p)
    }
}
