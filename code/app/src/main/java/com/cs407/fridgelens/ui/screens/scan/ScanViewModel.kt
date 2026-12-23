package com.cs407.fridgelens.ui.screens.scan

import android.content.Context
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.fridgelens.data.model.DateCandidate
import com.cs407.fridgelens.data.scan.DateParser
import com.cs407.fridgelens.data.scan.Lighting
import com.cs407.fridgelens.data.scan.MlKitTextRecognizer
import com.cs407.fridgelens.data.scan.RecognizedText
import com.cs407.fridgelens.data.scan.TextRecognizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** State for the Scan screen: the live preview, the captured photo, and what was read from it. */
data class ScanUiState(
    val photo: File? = null,
    val isCapturing: Boolean = false,
    val error: Boolean = false,
    val isRecognizing: Boolean = false,
    val recognized: RecognizedText? = null,
    val dates: List<DateCandidate> = emptyList(),
    val recognizeFailed: Boolean = false,
    /** Live lighting from the camera preview, used for the glare and low-light hints. */
    val lighting: Lighting = Lighting.OK,
    /** Lighting when the photo was taken, so the result screen can say why a read failed. */
    val capturedLighting: Lighting = Lighting.OK,
    val flashAvailable: Boolean = false,
    val torchOn: Boolean = false
)

/** Takes the photo, runs text recognition on it, and finds the dates printed on the label. */
class ScanViewModel(
    private val recognizer: TextRecognizer = MlKitTextRecognizer()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    /** Saves a JPEG to the app cache and shows it for review. */
    fun takePhoto(imageCapture: ImageCapture, context: Context) {
        if (_uiState.value.isCapturing) return
        _uiState.update { it.copy(isCapturing = true, error = false, capturedLighting = it.lighting) }

        val file = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(file).build()

        imageCapture.takePicture(
            options,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    _uiState.update { it.copy(photo = file, isCapturing = false) }
                }

                override fun onError(exception: ImageCaptureException) {
                    _uiState.update { it.copy(isCapturing = false, error = true) }
                }
            }
        )
    }

    /** Runs text recognition on the reviewed photo and pulls out any dates it finds. */
    fun usePhoto() {
        val photo = _uiState.value.photo ?: return
        if (_uiState.value.isRecognizing) return
        _uiState.update { it.copy(isRecognizing = true, recognizeFailed = false) }

        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.Default) {
                    val bitmap = loadPhotoForRecognition(photo) ?: error("Could not decode $photo")
                    recognizer.recognize(bitmap)
                }
            }
            val recognized = result.getOrNull()
            _uiState.update {
                it.copy(
                    isRecognizing = false,
                    recognized = recognized,
                    dates = recognized?.let(DateParser::parse) ?: emptyList(),
                    recognizeFailed = result.isFailure
                )
            }
        }
    }

    fun onLightingChanged(lighting: Lighting) {
        _uiState.update { it.copy(lighting = lighting) }
    }

    fun onFlashAvailable(available: Boolean) {
        _uiState.update { it.copy(flashAvailable = available, torchOn = it.torchOn && available) }
    }

    fun toggleTorch() {
        _uiState.update { if (it.flashAvailable) it.copy(torchOn = !it.torchOn) else it }
    }

    fun retake() {
        _uiState.value.photo?.delete()
        _uiState.update { ScanUiState() }
    }
}
