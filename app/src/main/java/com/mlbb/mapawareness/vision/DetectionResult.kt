package com.mlbb.mapawareness.vision

enum class IndicatorType { ENEMY, ALLY, PLAYER }

/**
 * A detected circular hero indicator. Coordinates are normalized to the
 * calibrated minimap crop (0..1, origin top-left).
 */
data class Detection(
    val type: IndicatorType,
    val x: Float,
    val y: Float,
    val radius: Float,
    val recognitionConfidence: Float,
    val colorConfidence: Float,
    val pixelCount: Int
)

data class ObjectiveReading(
    val id: ObjectiveId,
    val region: NormRect,
    val visibleEnemies: Int,
    val visibleAllies: Int
)

data class FrameAnalysis(
    val timestampMs: Long,
    val minimapWidth: Int,
    val minimapHeight: Int,
    val enemies: List<Detection>,
    val allies: List<Detection>,
    val objectives: List<ObjectiveReading>,
    val processingMs: Float,
    /** Gold/yellow circular player portrait, kept separate from team counts. */
    val player: Detection? = null
)
