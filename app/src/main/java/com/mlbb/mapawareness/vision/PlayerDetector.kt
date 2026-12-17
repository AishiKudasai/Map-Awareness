package com.mlbb.mapawareness.vision

/**
 * Detects the user's own gold/yellow circular hero portrait.
 *
 * This deliberately uses the same circular-ring checks as hero indicators.
 * It does NOT classify every yellow object as the player: tower silhouettes
 * should fail the circular shape/ring checks. The highest-confidence candidate
 * is selected because the minimap should contain one local-player marker.
 *
 * Hue limits are initial values and must be calibrated against real captures.
 */
class PlayerDetector : IndicatorDetector(
    IndicatorType.PLAYER,
    hueMin = 32f,
    hueMax = 68f
) {
    fun detectPlayer(hsv: HsvImage, config: DetectionConfig): Detection? =
        detect(hsv, config)
            .maxByOrNull { it.recognitionConfidence * it.colorConfidence }
}
