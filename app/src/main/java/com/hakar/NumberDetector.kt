package com.hakar

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class NumberDetector {

    private val recognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun scan(bitmap: Bitmap, onResult: (String) -> Unit) {
        val image = InputImage.fromBitmap(bitmap, 0)

        recognizer.process(image)
            .addOnSuccessListener { result ->
                val number = Regex("""(?<![0-9])[0-9]{1,2}(?![0-9])""")
                    .find(result.text)?.value

                onResult(number ?: "NOT FOUND")
            }
            .addOnFailureListener {
                onResult("ERROR")
            }
    }

    fun close() {
        recognizer.close()
    }
}
