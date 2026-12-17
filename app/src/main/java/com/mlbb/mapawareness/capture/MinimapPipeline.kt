package com.mlbb.mapawareness.capture

import android.media.Image
import com.mlbb.mapawareness.data.CalibrationStore
import com.mlbb.mapawareness.vision.MinimapProcessor
import com.mlbb.mapawareness.vision.MinimapRegionDetector
import com.mlbb.mapawareness.vision.PixelFrame
import com.mlbb.mapawareness.tracking.TrackingManager

/**
 * Glue between captured frames and the pure-Kotlin vision core.
 * Runs on the capture thread. Frames arriving faster than the configured
 * interval are skipped without being read.
 */
class MinimapPipeline(private val store: CalibrationStore) {
    private var calibration = store.load()
    private var lastReloadMs = 0L
    private var lastProcessMs = 0L
    private val processor = MinimapProcessor()
    private val trackingManager = TrackingManager()
    private var pixels = IntArray(0)
    private var rowBuf = ByteArray(0)
    private var framesProcessed = 0L
    @Volatile private var snapshotRequested = false

    fun requestSnapshot() {
        snapshotRequested = true
    }

    /** Returns true if the frame was analysed. The caller still owns (and closes) the image. */
    fun onImage(image: Image, nowMs: Long): Boolean {
        if (nowMs - lastReloadMs > 1000) {
            calibration = store.load()
            lastReloadMs = nowMs
        }
        if (snapshotRequested) {
            snapshotRequested = false
            AnalysisState.publishSnapshot(FrameCropper.snapshot(image, 640))
        }
        if (nowMs - lastProcessMs < calibration.intervalMs) return false
        lastProcessMs = nowMs

        val rect = calibration.minimap.toPixelRect(image.width, image.height) ?: return false
        val n = rect.width * rect.height
        if (pixels.size != n) pixels = IntArray(n)
        if (rowBuf.size < rect.width * 4) rowBuf = ByteArray(rect.width * 4)
        if (!FrameCropper.crop(image, rect, pixels, rowBuf)) return false

        val frame = PixelFrame(rect.width, rect.height, pixels)
        val usable = MinimapRegionDetector.looksUsable(frame)
        val analysis = if (usable) processor.process(frame, calibration, nowMs) else null
        val tracking = analysis?.let { trackingManager.process(it) }

        val pw = 120
        val ph = (pw.toLong() * rect.height / rect.width).toInt().coerceAtLeast(1)
        val preview = IntArray(pw * ph)
        for (y in 0 until ph) {
            val sy = y * rect.height / ph
            for (x in 0 until pw) {
                preview[y * pw + x] = pixels[sy * rect.width + x * rect.width / pw]
            }
        }
        framesProcessed++
        AnalysisState.publish(AnalysisSnapshot(analysis, pw, ph, preview, usable, framesProcessed, tracking))
        return true
    }
}
