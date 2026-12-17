package com.mlbb.mapawareness.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.mlbb.mapawareness.capture.AnalysisSnapshot
import kotlin.math.max

/**
 * Two-window overlay:
 * - Header window receives touches for drag/SNAP/minimize/close.
 * - Map window is NOT_TOUCHABLE, so game taps pass through the map itself.
 */
class RadarOverlayManager(
    private val context: Context,
    private val onStopRequested: () -> Unit,
    private val onSnapshotRequested: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var headerRoot: LinearLayout? = null
    private var radarView: RadarView? = null
    private var headerParams: WindowManager.LayoutParams? = null
    private var mapParams: WindowManager.LayoutParams? = null
    private var minimized = false

    fun show() {
        if (headerRoot != null) return
        val dm = context.resources.displayMetrics
        fun dp(v: Int) = (v * dm.density).toInt()

        val mapSize = dp(220)
        val headerHeight = dp(38)
        val radar = RadarView(context).apply {
            layoutParams = LinearLayout.LayoutParams(mapSize, mapSize)
        }

        val title = TextView(context).apply {
            text = "MLBB MAP"
            setTextColor(Color.WHITE)
            textSize = 12f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, headerHeight, 1f)
        }

        fun button(label: String, width: Int, action: () -> Unit) =
            TextView(context).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 14f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(width), headerHeight)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { action() }
            }

        val snap = button("SNAP", 52) { onSnapshotRequested() }
        val minimize = button("−", 38) { toggleMinimized() }
        val close = button("×", 38) { onStopRequested() }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(0xB3101B2D.toInt())
            addView(title)
            addView(snap)
            addView(minimize)
            addView(close)
        }

        val headerLp = WindowManager.LayoutParams(
            dp(220), headerHeight,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = max(dm.widthPixels, dm.heightPixels) - dp(220) - dp(10)
            y = dp(42)
        }

        val mapLp = WindowManager.LayoutParams(
            mapSize, mapSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = headerLp.x
            y = headerLp.y + headerHeight
        }

        // Drag only from the title area; map area never intercepts game input.
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        title.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = headerLp.x
                    startY = headerLp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    headerLp.x = startX + (event.rawX - touchX).toInt()
                    headerLp.y = startY + (event.rawY - touchY).toInt()
                    mapLp.x = headerLp.x
                    mapLp.y = headerLp.y + headerHeight
                    headerRoot?.let { windowManager.updateViewLayout(it, headerLp) }
                    radarView?.let { windowManager.updateViewLayout(it, mapLp) }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }

        windowManager.addView(radar, mapLp)
        windowManager.addView(header, headerLp)
        headerRoot = header
        radarView = radar
        headerParams = headerLp
        mapParams = mapLp
    }

    fun updateStatus(lines: List<String>) {
        radarView?.setStatus(lines)
    }

    fun updateAnalysis(snapshot: AnalysisSnapshot?) {
        radarView?.setAnalysis(snapshot)
    }

    private fun toggleMinimized() {
        minimized = !minimized
        radarView?.visibility = if (minimized) View.GONE else View.VISIBLE
    }

    fun hide() {
        radarView?.let {
            try { windowManager.removeView(it) } catch (_: Exception) {}
        }
        headerRoot?.let {
            try { windowManager.removeView(it) } catch (_: Exception) {}
        }
        headerRoot = null
        radarView = null
        headerParams = null
        mapParams = null
        minimized = false
    }
}
