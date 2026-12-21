package com.example.foodbill.core.domain.capture

import kotlin.math.abs

data class FrameReadiness(
    val progress: Float,
    val ready: Boolean,
    val tooDark: Boolean,
)

class SteadyFrameDetector(
    private val requiredFrames: Int = DEFAULT_REQUIRED_FRAMES,
) {
    private var previous: IntArray? = null
    private var steadyFrames = 0

    fun reset() {
        previous = null
        steadyFrames = 0
    }

    fun onFrame(luma: ByteArray, width: Int, height: Int, rowStride: Int = width): FrameReadiness {
        val signature = IntArray(GRID * GRID)
        val cellWidth = (width / GRID).coerceAtLeast(1)
        val cellHeight = (height / GRID).coerceAtLeast(1)
        var gradientSum = 0L
        var gradientSamples = 0
        for (gy in 0 until GRID) {
            for (gx in 0 until GRID) {
                val x = (gx * cellWidth + cellWidth / 2).coerceAtMost(width - 2)
                val y = (gy * cellHeight + cellHeight / 2).coerceAtMost(height - 1)
                val index = y * rowStride + x
                val value = luma[index].toInt() and BYTE_MASK
                signature[gy * GRID + gx] = value
                gradientSum += abs(value - (luma[index + 1].toInt() and BYTE_MASK))
                gradientSamples++
            }
        }
        val brightness = signature.average()
        val sharpness = gradientSum.toDouble() / gradientSamples
        val motion = previous?.let { last ->
            signature.indices.sumOf { abs(signature[it] - last[it]) }.toDouble() / signature.size
        }
        previous = signature

        val tooDark = brightness < MIN_BRIGHTNESS
        val steady = motion != null && motion <= MAX_MOTION
        val good = !tooDark && brightness <= MAX_BRIGHTNESS && sharpness >= MIN_SHARPNESS && steady
        steadyFrames = if (good) (steadyFrames + 1).coerceAtMost(requiredFrames) else 0
        return FrameReadiness(
            progress = steadyFrames.toFloat() / requiredFrames,
            ready = steadyFrames >= requiredFrames,
            tooDark = tooDark,
        )
    }

    private companion object {
        const val DEFAULT_REQUIRED_FRAMES = 12
        const val GRID = 32
        const val BYTE_MASK = 0xFF
        const val MIN_BRIGHTNESS = 50.0
        const val MAX_BRIGHTNESS = 225.0
        const val MIN_SHARPNESS = 6.0
        const val MAX_MOTION = 4.0
    }
}
