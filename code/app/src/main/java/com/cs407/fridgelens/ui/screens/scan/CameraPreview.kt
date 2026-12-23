package com.cs407.fridgelens.ui.screens.scan

import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cs407.fridgelens.data.scan.Lighting
import com.cs407.fridgelens.data.scan.LightingCheck
import com.cs407.fridgelens.data.scan.LightingSmoother
import java.util.concurrent.Executors

/**
 * Live camera feed. Binds a Preview, an ImageCapture and a small ImageAnalysis use case
 * to the screen's lifecycle so the camera is released automatically when the user leaves
 * the Scan tab. The analysis stream only measures brightness, to warn about low light
 * and glare before the photo is taken.
 */
@Composable
fun CameraPreview(
    onReady: (ImageCapture) -> Unit,
    onLightingChanged: (Lighting) -> Unit,
    onFlashAvailable: (Boolean) -> Unit,
    torchOn: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnLightingChanged by rememberUpdatedState(onLightingChanged)
    var camera by remember { mutableStateOf<Camera?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    LaunchedEffect(camera, torchOn) {
        val bound = camera ?: return@LaunchedEffect
        if (bound.cameraInfo.hasFlashUnit()) bound.cameraControl.enableTorch(torchOn)
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            val previewView = PreviewView(context)
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(640, 480),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                                )
                            )
                            .build()
                    )
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(analysisExecutor, LightingAnalyzer { currentOnLightingChanged(it) })

                provider.unbindAll()
                val bound = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture,
                    analysis
                )
                camera = bound
                onFlashAvailable(bound.cameraInfo.hasFlashUnit())
                onReady(imageCapture)
            }, ContextCompat.getMainExecutor(context))
            previewView
        }
    )
}

/** Measures each preview frame and reports the smoothed lighting only when it changes. */
private class LightingAnalyzer(
    private val onChanged: (Lighting) -> Unit
) : ImageAnalysis.Analyzer {

    private val smoother = LightingSmoother()
    private var reported: Lighting? = null
    private var buffer = ByteArray(0)

    override fun analyze(image: ImageProxy) {
        image.use {
            val plane = it.planes[0]
            val data = plane.buffer
            if (buffer.size != data.remaining()) buffer = ByteArray(data.remaining())
            data.get(buffer)
            val frame = LightingCheck.measure(buffer, it.width, it.height, plane.rowStride)
            val lighting = smoother.update(LightingCheck.classify(frame))
            if (lighting != reported) {
                reported = lighting
                onChanged(lighting)
            }
        }
    }
}
