package com.cs407.fridgelens.ui.screens.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.model.DateCandidate
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.scan.Lighting
import com.cs407.fridgelens.data.scan.RecognizedLine
import com.cs407.fridgelens.data.scan.RecognizedText
import com.cs407.fridgelens.ui.components.DateCandidateCard
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.components.Well
import com.cs407.fridgelens.ui.theme.AttentionText
import com.cs407.fridgelens.ui.theme.AttentionTint
import com.cs407.fridgelens.ui.theme.FridgeLensTheme
import com.cs407.fridgelens.ui.theme.HairlineSoft
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.Steel
import com.cs407.fridgelens.ui.theme.WarnText
import com.cs407.fridgelens.ui.theme.Paper
import com.cs407.fridgelens.ui.theme.OnInk
import java.io.File
import java.time.LocalDate

@Composable
fun ScanScreen(
    onContinue: (RecognizedText, List<DateCandidate>) -> Unit,
    onEnterManually: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScanViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    // Ask once when the tab opens; the button below covers the "denied" case.
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val photo = uiState.photo
    val recognized = uiState.recognized
    when {
        !hasCameraPermission -> PermissionRequest(
            onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            modifier = modifier
        )
        photo != null && recognized != null -> RecognizedTextResult(
            photo = photo,
            recognized = recognized,
            dates = uiState.dates,
            capturedLighting = uiState.capturedLighting,
            onRetake = viewModel::retake,
            onContinue = { onContinue(recognized, uiState.dates) },
            onEnterManually = onEnterManually,
            modifier = modifier
        )
        photo != null -> PhotoReview(
            photo = photo,
            isRecognizing = uiState.isRecognizing,
            showError = uiState.recognizeFailed,
            capturedLighting = uiState.capturedLighting,
            onRetake = viewModel::retake,
            onUsePhoto = viewModel::usePhoto,
            modifier = modifier
        )
        else -> CameraCapture(
            isCapturing = uiState.isCapturing,
            showError = uiState.error,
            lighting = uiState.lighting,
            flashAvailable = uiState.flashAvailable,
            torchOn = uiState.torchOn,
            onCapture = { imageCapture -> viewModel.takePhoto(imageCapture, context) },
            onLightingChanged = viewModel::onLightingChanged,
            onFlashAvailable = viewModel::onFlashAvailable,
            onToggleTorch = viewModel::toggleTorch,
            modifier = modifier
        )
    }
}

@Composable
private fun CameraCapture(
    isCapturing: Boolean,
    showError: Boolean,
    lighting: Lighting,
    flashAvailable: Boolean,
    torchOn: Boolean,
    onCapture: (ImageCapture) -> Unit,
    onLightingChanged: (Lighting) -> Unit,
    onFlashAvailable: (Boolean) -> Unit,
    onToggleTorch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        CameraPreview(
            onReady = { imageCapture = it },
            onLightingChanged = onLightingChanged,
            onFlashAvailable = onFlashAvailable,
            torchOn = torchOn,
            modifier = Modifier.fillMaxSize()
        )
        CameraHint(
            showError = showError,
            lighting = lighting,
            flashAvailable = flashAvailable,
            torchOn = torchOn,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp, start = 16.dp, end = 16.dp)
        )
        if (flashAvailable) {
            FilledTonalIconToggleButton(
                checked = torchOn,
                onCheckedChange = { onToggleTorch() },
                colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                    containerColor = Paper.copy(alpha = 0.85f),
                    contentColor = InkDeep,
                    checkedContainerColor = InkDeep,
                    checkedContentColor = OnInk
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 32.dp, bottom = 44.dp)
                    .size(48.dp)
            ) {
                Icon(
                    imageVector = if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = stringResource(
                        if (torchOn) R.string.scan_flash_turn_off else R.string.scan_flash_turn_on
                    )
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
        ) {
            if (isCapturing) {
                // White so it shows over the camera view.
                CircularProgressIndicator(
                    modifier = Modifier.size(72.dp),
                    color = Color.White,
                    trackColor = Color.Transparent
                )
            } else {
                FilledIconButton(
                    onClick = { imageCapture?.let(onCapture) },
                    enabled = imageCapture != null,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = InkDeep,
                        contentColor = OnInk,
                        disabledContainerColor = HairlineSoft,
                        disabledContentColor = Steel
                    ),
                    modifier = Modifier
                        .size(72.dp)
                        .border(3.dp, Color.White, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = stringResource(R.string.scan_capture)
                    )
                }
            }
        }
    }
}

/**
 * The chip at the top of the camera view. Normally a short instruction; switches to a
 * warning when the preview looks too dark or has glare on the label.
 */
@Composable
private fun CameraHint(
    showError: Boolean,
    lighting: Lighting,
    flashAvailable: Boolean,
    torchOn: Boolean,
    modifier: Modifier = Modifier
) {
    val warning = !showError && lighting != Lighting.OK
    val title = when {
        showError -> stringResource(R.string.scan_capture_failed)
        lighting == Lighting.TOO_DARK -> stringResource(R.string.scan_hint_dark)
        lighting == Lighting.GLARE -> stringResource(R.string.scan_hint_glare)
        else -> stringResource(R.string.scan_hint)
    }
    val tip = if (showError) null else when (lighting) {
        Lighting.TOO_DARK -> stringResource(
            if (flashAvailable && !torchOn) R.string.scan_tip_dark_flash else R.string.scan_tip_dark
        )
        Lighting.GLARE -> stringResource(R.string.scan_tip_glare)
        Lighting.OK -> null
    }

    Surface(
        color = if (warning) MaterialTheme.colorScheme.errorContainer
        else Paper.copy(alpha = 0.9f),
        contentColor = if (warning) MaterialTheme.colorScheme.onErrorContainer
        else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            if (tip != null) {
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PhotoReview(
    photo: File,
    isRecognizing: Boolean,
    showError: Boolean,
    capturedLighting: Lighting,
    onRetake: () -> Unit,
    onUsePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(photo) { loadPhotoForDisplay(photo) }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.scan_photo_description),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (isRecognizing) {
                Surface(
                    color = Paper.copy(alpha = 0.9f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(stringResource(R.string.scan_reading))
                    }
                }
            }
        }
        if (showError) {
            Text(
                text = stringResource(R.string.scan_recognize_failed),
                color = WarnText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        } else if (capturedLighting != Lighting.OK) {
            Text(
                text = stringResource(
                    if (capturedLighting == Lighting.TOO_DARK) R.string.scan_review_dark
                    else R.string.scan_review_glare
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GhostButton(
                onClick = onRetake,
                enabled = !isRecognizing,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.scan_retake))
            }
            PrimaryButton(
                onClick = onUsePhoto,
                enabled = !isRecognizing,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.scan_use_photo))
            }
        }
    }
}

@Composable
private fun RecognizedTextResult(
    photo: File,
    recognized: RecognizedText,
    dates: List<DateCandidate>,
    capturedLighting: Lighting,
    onRetake: () -> Unit,
    onContinue: () -> Unit,
    onEnterManually: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(photo) { loadPhotoForDisplay(photo) }

    Column(modifier = modifier.fillMaxSize()) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.scan_photo_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }
        RecognizedLines(
            recognized = recognized,
            dates = dates,
            capturedLighting = capturedLighting,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GhostButton(onClick = onRetake, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.scan_retake))
            }
            PrimaryButton(
                onClick = onContinue,
                enabled = !recognized.isEmpty,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.scan_continue))
            }
        }
        LinkButton(
            onClick = onEnterManually,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 8.dp)
        ) {
            Text(stringResource(R.string.scan_enter_manually))
        }
    }
}

@Composable
private fun RecognizedLines(
    recognized: RecognizedText,
    dates: List<DateCandidate>,
    modifier: Modifier = Modifier,
    capturedLighting: Lighting = Lighting.OK
) {
    val lightingTip = when (capturedLighting) {
        Lighting.TOO_DARK -> stringResource(R.string.scan_read_tip_dark)
        Lighting.GLARE -> stringResource(R.string.scan_read_tip_glare)
        Lighting.OK -> null
    }

    if (recognized.isEmpty) {
        Column(
            modifier = modifier.padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.scan_no_text_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkDeep
            )
            Text(
                text = lightingTip ?: stringResource(R.string.scan_no_text_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.scan_result_title),
                style = MaterialTheme.typography.headlineSmall,
                color = InkDeep
            )
            Text(
                text = stringResource(R.string.scan_result_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
            Text(
                text = stringResource(R.string.scan_dates_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (dates.isEmpty()) {
            item { NoDateCard(lightingTip = lightingTip) }
        }
        items(dates) { candidate ->
            DateCandidateCard(candidate)
        }
        item {
            Text(
                text = stringResource(R.string.scan_text_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        items(recognized.lines) { line ->
            Well(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkDeep
                )
            }
        }
    }
}

/** Shown in place of the date list when the label was read but no date was found on it. */
@Composable
private fun NoDateCard(lightingTip: String?, modifier: Modifier = Modifier) {
    // A missing date is a gentle heads-up, not an alarm, so it is amber rather than red.
    Well(
        background = AttentionTint,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.scan_no_date_title),
            style = MaterialTheme.typography.titleMedium,
            color = AttentionText
        )
        Text(
            text = lightingTip ?: stringResource(R.string.scan_no_date_body),
            style = MaterialTheme.typography.bodyMedium,
            color = AttentionText,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = stringResource(R.string.scan_no_date_next),
            style = MaterialTheme.typography.bodySmall,
            color = AttentionText,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun PermissionRequest(onRequest: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 28.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.scan_permission_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDeep
                )
                Text(
                    text = stringResource(R.string.scan_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                PrimaryButton(onClick = onRequest) {
                    Text(stringResource(R.string.scan_permission_button))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecognizedLinesPreview() {
    FridgeLensTheme {
        RecognizedLines(
            recognized = RecognizedText(
                listOf(
                    RecognizedLine("GREEK YOGURT"),
                    RecognizedLine("Plain, 32 oz"),
                    RecognizedLine("BEST BY 11/02/2026")
                )
            ),
            dates = listOf(
                DateCandidate(LocalDate.of(2026, 11, 2), DateKind.BEST_BY, "11/02/2026")
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecognizedLinesNoDatePreview() {
    FridgeLensTheme {
        RecognizedLines(
            recognized = RecognizedText(listOf(RecognizedLine("GREEK YOGURT"), RecognizedLine("Plain, 32 oz"))),
            dates = emptyList(),
            capturedLighting = Lighting.GLARE
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CameraHintDarkPreview() {
    FridgeLensTheme {
        CameraHint(showError = false, lighting = Lighting.TOO_DARK, flashAvailable = true, torchOn = false)
    }
}

@Preview(showBackground = true)
@Composable
private fun RecognizedLinesEmptyPreview() {
    FridgeLensTheme {
        RecognizedLines(recognized = RecognizedText.EMPTY, dates = emptyList())
    }
}
