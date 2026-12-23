package com.cs407.fridgelens.data.scan

/** How well lit the label looks in the camera preview. */
enum class Lighting { OK, TOO_DARK, GLARE }

/** Brightness summary of one camera frame, from its luma (Y) plane. */
data class FrameBrightness(
    /** Average brightness, 0 (black) to 255 (white). */
    val mean: Double,
    /** Share of sampled pixels in the middle of the frame that are blown out to near white. */
    val brightSpotFraction: Double
)

/** Decides from a frame's brightness whether the label is too dark or has glare. */
object LightingCheck {

    const val DARK_MEAN = 55.0
    const val GLARE_LEVEL = 250
    const val GLARE_FRACTION = 0.06

    /**
     * Samples every [step]th pixel of a luma plane. Glare is only measured in the middle
     * half of the frame, where the user is pointing the label, so a bright window or
     * ceiling light at the edge of the shot doesn't trigger the hint.
     */
    fun measure(
        luma: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int = width,
        step: Int = 8
    ): FrameBrightness {
        var total = 0L
        var count = 0
        var centerCount = 0
        var brightCount = 0
        val left = width / 4
        val right = width - width / 4
        val top = height / 4
        val bottom = height - height / 4

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val value = luma[y * rowStride + x].toInt() and 0xFF
                total += value
                count++
                if (x in left until right && y in top until bottom) {
                    centerCount++
                    if (value >= GLARE_LEVEL) brightCount++
                }
                x += step
            }
            y += step
        }
        if (count == 0) return FrameBrightness(0.0, 0.0)
        return FrameBrightness(
            mean = total.toDouble() / count,
            brightSpotFraction = if (centerCount == 0) 0.0 else brightCount.toDouble() / centerCount
        )
    }

    fun classify(frame: FrameBrightness): Lighting = when {
        frame.mean < DARK_MEAN -> Lighting.TOO_DARK
        frame.brightSpotFraction > GLARE_FRACTION -> Lighting.GLARE
        else -> Lighting.OK
    }
}

/**
 * Smooths per-frame results so the hint doesn't flicker: a new lighting state is only
 * reported after it has been seen in [framesToSwitch] frames in a row.
 */
class LightingSmoother(private val framesToSwitch: Int = 5) {

    var current: Lighting = Lighting.OK
        private set

    private var candidate: Lighting = Lighting.OK
    private var streak = 0

    /** Feeds one frame's result and returns the smoothed lighting. */
    fun update(frame: Lighting): Lighting {
        if (frame == current) {
            streak = 0
            return current
        }
        if (frame == candidate) streak++ else {
            candidate = frame
            streak = 1
        }
        if (streak >= framesToSwitch) {
            current = frame
            streak = 0
        }
        return current
    }
}
