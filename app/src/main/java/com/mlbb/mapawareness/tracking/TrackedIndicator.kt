package com.mlbb.mapawareness.tracking

import com.mlbb.mapawareness.vision.IndicatorType
import com.mlbb.mapawareness.vision.Detection

/** One observed position. Coordinates are normalized to the calibrated minimap (0..1). */
data class PositionSample(
    val x: Float,
    val y: Float,
    val timestampMs: Long,
    val confidence: Float
)

data class TrackedIndicator(
    val id: Long,
    val type: IndicatorType,
    val x: Float,
    val y: Float,
    val radius: Float,
    val recognitionConfidence: Float,
    val colorConfidence: Float,
    val firstSeenMs: Long,
    val lastSeenMs: Long,
    val visible: Boolean,
    val previousX: Float?,
    val previousY: Float?,
    /** Normalized minimap units per second. Null until two observations exist. */
    val velocityX: Float?,
    val velocityY: Float?,
    val directionConfidence: Float,
    val history: List<PositionSample>
) {
    val missingForMs: Long get() = 0L
}

data class TrackingSnapshot(
    val timestampMs: Long,
    val indicators: List<TrackedIndicator>,
    val visibleEnemies: Int,
    val visibleAllies: Int,
    val missingEnemies: Int,
    val missingAllies: Int,
    /** Current local-player observation; never included in ally/enemy totals. */
    val player: Detection? = null
)
