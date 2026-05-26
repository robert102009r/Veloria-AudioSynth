package com.example.audio

import kotlin.math.cos
import kotlin.math.sin

object VeloriaSimulation {

    fun generateDensityMatrix(
        resolution: Int,
        coeffX1: Float,
        coeffY1: Float,
        coeffX2: Float,
        coeffY2: Float,
        noiseIntensity: Float,
        seed: Long
    ): Array<FloatArray> {
        val matrix = Array(resolution) { FloatArray(resolution) }
        val random = java.util.Random(seed)

        // Evaluate coordinates over a normalized bounding range of 0.0 to 10.0
        val spaceMax = 10f
        val step = spaceMax / (resolution - 1).coerceAtLeast(1)

        var minVal = Float.MAX_VALUE
        var maxVal = -Float.MAX_VALUE

        for (r in 0 until resolution) {
            val y = r * step
            for (c in 0 until resolution) {
                val x = c * step

                // Base formula mirroring: sin(X * x1) * cos(Y * y1) + sin(X * x2) * cos(Y * y2)
                var density = (sin(x * coeffX1) * cos(y * coeffY1)) +
                              (sin(x * coeffX2) * cos(y * coeffY2))

                // Mix in randomized environmental fluctuations
                if (noiseIntensity > 0f) {
                    density += (random.nextFloat() * 2f - 1f) * noiseIntensity
                }

                matrix[r][c] = density
                if (density < minVal) minVal = density
                if (density > maxVal) maxVal = density
            }
        }

        // Standardize output to [0..1] range to avoid clipping or static gain
        val span = maxVal - minVal
        if (span > 0f) {
            for (r in 0 until resolution) {
                for (c in 0 until resolution) {
                    matrix[r][c] = (matrix[r][c] - minVal) / span
                }
            }
        } else {
            for (r in 0 until resolution) {
                for (c in 0 until resolution) {
                    matrix[r][c] = 0.5f
                }
            }
        }

        return matrix
    }
}
