package com.mlbb.mapawareness.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.min

/**
 * Phase 1 radar canvas: background grid and a status readout only.
 * It deliberately draws NO indicators: there is no detection yet, and
 * nothing may be drawn that was not actually observed.
 */
class RadarView(context: Context) : View(context) {

    private var lines: List<String> = listOf("Waiting for capture...")
    private val density = resources.displayMetrics.density

    private val bg = Paint().apply { color = Color.parseColor("#0B1426") }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22406E")
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C8D6EE")
        textSize = 11f * density
        typeface = android.graphics.Typeface.MONOSPACE
    }

    fun setStatus(newLines: List<String>) {
        lines = newLines
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - 4f * density
        canvas.drawCircle(cx, cy, r, ring)
        canvas.drawCircle(cx, cy, r * 2f / 3f, ring)
        canvas.drawCircle(cx, cy, r / 3f, ring)
        canvas.drawLine(cx - r, cy, cx + r, cy, ring)
        canvas.drawLine(cx, cy - r, cx, cy + r, ring)

        var y = 16f * density
        for (line in lines) {
            canvas.drawText(line, 8f * density, y, text)
            y += 14f * density
        }
    }
}
