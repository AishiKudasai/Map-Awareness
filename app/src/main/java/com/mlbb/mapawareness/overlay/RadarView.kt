package com.mlbb.mapawareness.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import com.mlbb.mapawareness.capture.AnalysisSnapshot
import com.mlbb.mapawareness.vision.IndicatorType
import kotlin.math.min

/**
 * Compact radar view.
 * Only confirmed, currently visible tracks are drawn as small filled markers.
 * Missing observations remain counts only; no guessed positions are displayed.
 */
class RadarView(context: Context) : View(context) {

    private var statusLines: List<String> = listOf("Waiting for capture...")
    private var snapshot: AnalysisSnapshot? = null
    private var bitmap: Bitmap? = null
    private val density = resources.displayMetrics.density

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B30B1426") // translucent panel
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E4ECF8")
        textSize = 9f * density
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val enemyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFFF5964")
        style = Paint.Style.FILL
    }
    private val allyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF42A5FF")
        style = Paint.Style.FILL
    }
    private val markerOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * density
    }

    fun setStatus(lines: List<String>) {
        statusLines = lines
        invalidate()
    }

    fun setAnalysis(s: AnalysisSnapshot?) {
        snapshot = s
        if (s != null && s.previewWidth > 0 && s.previewHeight > 0) {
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
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

        val footerH = 43f * density
        val availH = (height - footerH).coerceAtLeast(1f)
        val s = snapshot
        val b = bitmap

        if (s != null && b != null) {
            val aspect = b.height.toFloat() / b.width.toFloat()
            val mapW = min(width.toFloat(), availH / aspect)
            val mapH = mapW * aspect
            val left = (width - mapW) / 2f
            canvas.drawBitmap(b, null, RectF(left, 0f, left + mapW, mapH), bitmapPaint)

            val tracking = s.tracking
            if (tracking != null) {
                tracking.indicators.asSequence()
                    .filter { it.visible && it.history.size >= 2 }
                    .forEach { tracked ->
                        val x = left + tracked.x * mapW
                        val y = tracked.y * mapH
                        val radius = 3.2f * density
                        val fill = if (tracked.type == IndicatorType.ENEMY) enemyFill else allyFill
                        canvas.drawCircle(x, y, radius, fill)
                        canvas.drawCircle(x, y, radius, markerOutline)
                    }
            } else {
                // Until a track is confirmed, do not paint raw one-frame detections.
                // This prevents transient colour blobs from flooding the map.
            }
        } else {
            canvas.drawText("Waiting for minimap...", 7f * density, 16f * density, text)
        }

        val tracking = s?.tracking
        val first = statusLines.firstOrNull()?.take(34) ?: "Capture waiting"
        val y1 = height - 27f * density
        val y2 = height - 11f * density
        canvas.drawText(first, 7f * density, y1, text)
        if (tracking != null) {
            val summary = "ENEMY ${tracking.visibleEnemies}  ALLY ${tracking.visibleAllies}  |  NOT SEEN ${tracking.missingEnemies + tracking.missingAllies}"
            canvas.drawText(summary, 7f * density, y2, text)
        } else if (s?.analysis != null) {
            canvas.drawText("Recognition running", 7f * density, y2, text)
        } else {
            canvas.drawText("Check minimap calibration", 7f * density, y2, text)
        }
    }
}
