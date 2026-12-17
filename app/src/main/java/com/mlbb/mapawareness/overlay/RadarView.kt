package com.mlbb.mapawareness.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import com.mlbb.mapawareness.capture.AnalysisSnapshot
import com.mlbb.mapawareness.vision.IndicatorType
import kotlin.math.min

/**
 * Map-only visual surface. The containing WindowManager window is NOT_TOUCHABLE,
 * so taps in the map area pass through to the game underneath.
 */
class RadarView(context: Context) : View(context) {
    private var snapshot: AnalysisSnapshot? = null
    private var bitmap: Bitmap? = null
    private val density = resources.displayMetrics.density
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        alpha = 190
    }
    private val enemyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFF5964.toInt()
        style = Paint.Style.FILL
    }
    private val allyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF42A5FF.toInt()
        style = Paint.Style.FILL
    }
    private val playerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFD54F.toInt()
        style = Paint.Style.FILL
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }

    init {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
    }

    fun setStatus(lines: List<String>) {
        // Kept for compatibility with the existing service; status text is intentionally hidden.
    }

    fun setAnalysis(s: AnalysisSnapshot?) {
        snapshot = s
        if (s != null && s.previewWidth > 0 && s.previewHeight > 0 &&
            s.preview.size >= s.previewWidth * s.previewHeight) {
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
        val b = bitmap ?: return // transparent until a calibrated minimap frame is available
        val scale = min(width.toFloat() / b.width, height.toFloat() / b.height)
        val mapW = b.width * scale
        val mapH = b.height * scale
        val left = (width - mapW) / 2f
        val top = (height - mapH) / 2f
        canvas.drawBitmap(b, null, RectF(left, top, left + mapW, top + mapH), bitmapPaint)

        // Draw the local player separately in gold. Enemy and ally tracking remains
        // independent, so the player is never counted as an allied hero.
        // Tower/objective classification is not inferred from team colour.
        val tracking = snapshot?.tracking ?: return
        tracking.player?.let { player ->
            val px = left + player.x * mapW
            val py = top + player.y * mapH
            canvas.drawCircle(px, py, 5.0f * density, playerPaint)
            canvas.drawCircle(px, py, 5.0f * density, outlinePaint)
        }

        tracking.indicators.asSequence()
            .filter { it.visible && it.history.size >= 2 }
            .forEach { tracked ->
                val x = left + tracked.x * mapW
                val y = top + tracked.y * mapH
                val radius = 3.0f * density
                val paint = if (tracked.type == IndicatorType.ENEMY) enemyPaint else allyPaint
                canvas.drawCircle(x, y, radius, paint)
                canvas.drawCircle(x, y, radius, outlinePaint)
            }
    }
}
