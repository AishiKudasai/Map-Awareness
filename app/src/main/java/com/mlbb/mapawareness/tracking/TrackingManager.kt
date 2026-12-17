package com.mlbb.mapawareness.tracking

import com.mlbb.mapawareness.vision.FrameAnalysis

/** Facade keeping tracker and bounded frame history independent from Android/UI code. */
class TrackingManager(
    private val tracker: MovementTracker = MovementTracker(),
    private val history: ObservationHistory = ObservationHistory()
) {
    @Synchronized
    fun process(frame: FrameAnalysis): TrackingSnapshot =
        tracker.update(frame).also(history::add)

    @Synchronized
    fun recentHistory(): List<TrackingSnapshot> = history.recent()

    @Synchronized
    fun reset() {
        tracker.reset()
        history.clear()
    }
}
