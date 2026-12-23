package com.cs407.fridgelens.data.scan

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Reads the text printed on a food label. Kept behind an interface so screens can be tested with canned results. */
interface TextRecognizer {
    suspend fun recognize(photo: Bitmap): RecognizedText
}

/**
 * On-device OCR with ML Kit Text Recognition v2 (Latin script). The model ships inside the
 * APK, so this works offline and in the emulator without Google Play downloads.
 */
class MlKitTextRecognizer : TextRecognizer {

    private val client by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun recognize(photo: Bitmap): RecognizedText {
        // The bitmap is already rotated upright (see PhotoLoader), so no extra rotation here.
        val image = InputImage.fromBitmap(photo, 0)
        val lines = suspendCancellableCoroutine { continuation ->
            client.process(image)
                .addOnSuccessListener { text ->
                    val found = text.textBlocks.flatMap { block ->
                        block.lines.map { line ->
                            RecognizedLine(
                                text = line.text,
                                top = line.boundingBox?.top ?: 0,
                                left = line.boundingBox?.left ?: 0
                            )
                        }
                    }
                    continuation.resume(found)
                }
                .addOnFailureListener { continuation.resumeWithException(it) }
        }
        return RecognizedText.ordered(lines)
    }
}
