package com.mlbb.mapawareness.tracking

/** Small bounded in-memory history for the current capture session. */
class ObservationHistory(private val maxFrames: Int = 90) {
    private val frames = ArrayDeque<TrackingSnapshot>()

    @Synchronized
    fun add(snapshot: TrackingSnapshot) {
        frames.addLast(snapshot)
        while (frames.size > maxFrames) frames.removeFirst()
    }

    @Synchronized
    fun recent(): List<TrackingSnapshot> = frames.toList()

    @Synchronized
    fun clear() = frames.clear()
}
