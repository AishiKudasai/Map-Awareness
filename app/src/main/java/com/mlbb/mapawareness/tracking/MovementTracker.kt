package com.mlbb.mapawareness.tracking

import com.mlbb.mapawareness.vision.Detection
import com.mlbb.mapawareness.vision.FrameAnalysis
import com.mlbb.mapawareness.vision.IndicatorType
import kotlin.math.hypot

/**
 * Greedy nearest-neighbour tracker for minimap observations.
 * IDs are local to this capture session; no position is extrapolated after an indicator vanishes.
 */
class MovementTracker(
    private val matchDistance: Float = 0.075f,
    private val retentionMs: Long = 12_000L,
    private val historyLimit: Int = 12,
    private val maxSpeedPerSecond: Float = 1.8f
) {
    private data class Track(
        val id: Long,
        val type: IndicatorType,
        var x: Float,
        var y: Float,
        var radius: Float,
        var recognition: Float,
        var color: Float,
        val firstSeen: Long,
        var lastSeen: Long,
        var previousX: Float? = null,
        var previousY: Float? = null,
        var velocityX: Float? = null,
        var velocityY: Float? = null,
        var directionConfidence: Float = 0f,
        var hitCount: Int = 1,
        val history: ArrayDeque<PositionSample> = ArrayDeque()
    )

    private val tracks = mutableListOf<Track>()
    private var nextId = 1L

    @Synchronized
    fun update(frame: FrameAnalysis): TrackingSnapshot {
        val now = frame.timestampMs
        val matched = HashSet<Long>()
        val detections = frame.enemies.map { it to IndicatorType.ENEMY } +
            frame.allies.map { it to IndicatorType.ALLY }

        // Process the strongest detections first to make ambiguous overlaps deterministic.
        for ((d, type) in detections.sortedByDescending { it.first.recognitionConfidence * it.first.colorConfidence }) {
            val candidate = tracks.asSequence()
                .filter { it.type == type && it.id !in matched && now - it.lastSeen <= retentionMs }
                .map { it to distance(it.x, it.y, d.x, d.y) }
                .filter { it.second <= matchDistance }
                .minByOrNull { it.second }
                ?.first

            if (candidate == null) {
                val t = Track(nextId++, type, d.x, d.y, d.radius,
                    d.recognitionConfidence, d.colorConfidence, now, now)
                t.history.addLast(PositionSample(d.x, d.y, now, combinedConfidence(d)))
                tracks.add(t)
                matched.add(t.id)
            } else {
                val dt = ((now - candidate.lastSeen).coerceAtLeast(1L)) / 1000f
                val dx = d.x - candidate.x
                val dy = d.y - candidate.y
                val speed = hypot(dx, dy) / dt
                candidate.hitCount += 1
                candidate.previousX = candidate.x
                candidate.previousY = candidate.y
                candidate.velocityX = if (speed <= maxSpeedPerSecond) dx / dt else null
                candidate.velocityY = if (speed <= maxSpeedPerSecond) dy / dt else null
                candidate.directionConfidence = if (speed <= maxSpeedPerSecond)
                    (combinedConfidence(d) * (dt / (dt + 0.35f))).coerceIn(0f, 1f) else 0f
                // A small smoothing step dampens single-frame detector jitter.
                candidate.x = candidate.x * 0.35f + d.x * 0.65f
                candidate.y = candidate.y * 0.35f + d.y * 0.65f
                candidate.radius = d.radius
                candidate.recognition = d.recognitionConfidence
                candidate.color = d.colorConfidence
                candidate.lastSeen = now
                candidate.history.addLast(PositionSample(candidate.x, candidate.y, now, combinedConfidence(d)))
                while (candidate.history.size > historyLimit) candidate.history.removeFirst()
                matched.add(candidate.id)
            }
        }

        tracks.removeAll { now - it.lastSeen > retentionMs }
        val results = tracks.filter { it.hitCount >= 2 }.map { t ->
            TrackedIndicator(
                id = t.id, type = t.type, x = t.x, y = t.y, radius = t.radius,
                recognitionConfidence = t.recognition, colorConfidence = t.color,
                firstSeenMs = t.firstSeen, lastSeenMs = t.lastSeen,
                visible = t.id in matched, previousX = t.previousX, previousY = t.previousY,
                velocityX = t.velocityX, velocityY = t.velocityY,
                directionConfidence = t.directionConfidence,
                history = t.history.toList()
            )
        }
        return TrackingSnapshot(
            timestampMs = now,
            indicators = results,
            visibleEnemies = results.count { it.type == IndicatorType.ENEMY && it.visible },
            visibleAllies = results.count { it.type == IndicatorType.ALLY && it.visible },
            missingEnemies = results.count { it.type == IndicatorType.ENEMY && !it.visible },
            missingAllies = results.count { it.type == IndicatorType.ALLY && !it.visible },
            player = frame.player
        )
    }

    @Synchronized
    fun reset() {
        tracks.clear()
        nextId = 1L
    }

    private fun distance(ax: Float, ay: Float, bx: Float, by: Float) = hypot(ax - bx, ay - by)
    private fun combinedConfidence(d: Detection) =
        (d.recognitionConfidence * d.colorConfidence).coerceIn(0f, 1f)
}
