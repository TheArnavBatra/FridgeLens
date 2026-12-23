package com.cs407.fridgelens.data.scan

import org.junit.Assert.assertEquals
import org.junit.Test

class LightingCheckTest {

    private val width = 64
    private val height = 64

    private fun frame(fill: Int, spot: Int? = null, spotSize: Int = 0): ByteArray {
        val luma = ByteArray(width * height) { fill.toByte() }
        if (spot != null) {
            val start = (width - spotSize) / 2
            for (y in start until start + spotSize) {
                for (x in start until start + spotSize) luma[y * width + x] = spot.toByte()
            }
        }
        return luma
    }

    @Test
    fun measure_readsAverageBrightness() {
        val result = LightingCheck.measure(frame(fill = 200), width, height)

        assertEquals(200.0, result.mean, 0.01)
        assertEquals(0.0, result.brightSpotFraction, 0.0001)
    }

    @Test
    fun classify_darkFrameIsTooDark() {
        val result = LightingCheck.measure(frame(fill = 20), width, height)

        assertEquals(Lighting.TOO_DARK, LightingCheck.classify(result))
    }

    @Test
    fun classify_blownOutSpotInTheMiddleIsGlare() {
        val result = LightingCheck.measure(frame(fill = 140, spot = 255, spotSize = 16), width, height)

        assertEquals(Lighting.GLARE, LightingCheck.classify(result))
    }

    @Test
    fun classify_brightSpotAtTheEdgeIsIgnored() {
        val luma = frame(fill = 140)
        for (y in 0 until 8) for (x in 0 until 16) luma[y * width + x] = 255.toByte()

        val result = LightingCheck.measure(luma, width, height)

        assertEquals(Lighting.OK, LightingCheck.classify(result))
    }

    @Test
    fun classify_evenlyLitLabelIsOk() {
        val result = LightingCheck.measure(frame(fill = 150, spot = 230, spotSize = 20), width, height)

        assertEquals(Lighting.OK, LightingCheck.classify(result))
    }

    @Test
    fun measure_skipsRowPadding() {
        // Camera planes can have extra bytes at the end of each row; they must not count.
        val rowStride = width + 16
        val luma = ByteArray(rowStride * height) { 0 }
        for (y in 0 until height) for (x in 0 until width) luma[y * rowStride + x] = 180.toByte()

        val result = LightingCheck.measure(luma, width, height, rowStride)

        assertEquals(180.0, result.mean, 0.01)
    }

    @Test
    fun smoother_switchesOnlyAfterEnoughFramesInARow() {
        val smoother = LightingSmoother(framesToSwitch = 3)

        assertEquals(Lighting.OK, smoother.update(Lighting.TOO_DARK))
        assertEquals(Lighting.OK, smoother.update(Lighting.TOO_DARK))
        assertEquals(Lighting.TOO_DARK, smoother.update(Lighting.TOO_DARK))
    }

    @Test
    fun smoother_ignoresAOneFrameFlicker() {
        val smoother = LightingSmoother(framesToSwitch = 3)

        smoother.update(Lighting.GLARE)
        smoother.update(Lighting.GLARE)
        smoother.update(Lighting.OK)
        assertEquals(Lighting.OK, smoother.update(Lighting.GLARE))
        assertEquals(Lighting.OK, smoother.current)
    }
}
