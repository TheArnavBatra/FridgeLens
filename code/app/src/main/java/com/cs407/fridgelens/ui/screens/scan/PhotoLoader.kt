package com.cs407.fridgelens.ui.screens.scan

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File

/** Half-resolution copy for showing on screen. */
fun loadPhotoForDisplay(photo: File): Bitmap? = loadPhotoUpright(photo, sampleSize = 2)

/** Full-resolution copy for text recognition, where small print matters. */
fun loadPhotoForRecognition(photo: File): Bitmap? = loadPhotoUpright(photo, sampleSize = 1)

/**
 * Decodes a captured JPEG and rotates it to match the EXIF orientation CameraX wrote,
 * so the photo appears the way the user saw it in the preview instead of sideways.
 */
private fun loadPhotoUpright(photo: File, sampleSize: Int): Bitmap? {
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val bitmap = BitmapFactory.decodeFile(photo.path, options) ?: return null

    val orientation = ExifInterface(photo.path)
        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees == 0f) return bitmap

    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
