package com.cs407.fridgelens.ui.screens.scan

import android.graphics.Bitmap
import com.cs407.fridgelens.data.scan.Lighting
import com.cs407.fridgelens.data.scan.RecognizedText
import com.cs407.fridgelens.data.scan.TextRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanViewModelTest {

    private val noText = object : TextRecognizer {
        override suspend fun recognize(photo: Bitmap) = RecognizedText.EMPTY
    }

    @Test
    fun toggleTorch_doesNothingWithoutAFlash() {
        val viewModel = ScanViewModel(noText)

        viewModel.onFlashAvailable(false)
        viewModel.toggleTorch()

        assertFalse(viewModel.uiState.value.torchOn)
    }

    @Test
    fun toggleTorch_turnsTheFlashOnAndOff() {
        val viewModel = ScanViewModel(noText)
        viewModel.onFlashAvailable(true)

        viewModel.toggleTorch()
        assertTrue(viewModel.uiState.value.torchOn)

        viewModel.toggleTorch()
        assertFalse(viewModel.uiState.value.torchOn)
    }

    @Test
    fun onLightingChanged_updatesTheLiveHint() {
        val viewModel = ScanViewModel(noText)

        viewModel.onLightingChanged(Lighting.GLARE)

        assertEquals(Lighting.GLARE, viewModel.uiState.value.lighting)
    }

    @Test
    fun retake_turnsTheFlashOff() {
        val viewModel = ScanViewModel(noText)
        viewModel.onFlashAvailable(true)
        viewModel.toggleTorch()

        viewModel.retake()

        assertFalse(viewModel.uiState.value.torchOn)
    }
}
