package com.cs407.fridgelens.data.scan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MlKitTextRecognizerTest {

    @Test
    fun recognize_readsPrintedLabelText() = runBlocking {
        val bitmap = Bitmap.createBitmap(1200, 600, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawColor(Color.WHITE)
            val paint = Paint().apply {
                color = Color.BLACK
                textSize = 90f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            drawText("GREEK YOGURT", 80f, 180f, paint)
            drawText("BEST BY 11/02/2026", 80f, 420f, paint)
        }

        val result = MlKitTextRecognizer().recognize(bitmap)

        val text = result.fullText.uppercase()
        assertTrue("got: $text", text.contains("GREEK YOGURT"))
        assertTrue("got: $text", text.contains("BEST BY"))
        assertTrue("got: $text", text.contains("11/02/2026"))
    }
}
