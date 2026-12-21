package com.alaa.aivideomaker

import android.graphics.Bitmap
import java.nio.ByteBuffer

/** JNI bridge to stable-diffusion.cpp. A compatible local model file is required. */
class NativeImageEngine {
    companion object {
        init {
            System.loadLibrary("stable-diffusion")
            System.loadLibrary("alaa-native-bridge")
        }
    }

    private external fun generate(
        modelPath: String, prompt: String, width: Int, height: Int,
        steps: Int, threads: Int, seed: Long
    ): ByteArray

    fun generateBitmap(
        modelPath: String, prompt: String, width: Int = 512, height: Int = 512,
        steps: Int = 20, threads: Int = 2, seed: Long = -1L
    ): Bitmap {
        require(modelPath.isNotBlank()) { "اختر ملف نموذج محلياً أولاً." }
        require(prompt.isNotBlank()) { "اكتب وصف الصورة أولاً." }
        require(width in 64..768 && height in 64..768) { "أبعاد الصورة غير مدعومة." }
        val packed = generate(modelPath, prompt, width, height, steps, threads, seed)
        require(packed.size > 8) { "لم يُرجع المحرك صورة صالحة." }
        val buffer = ByteBuffer.wrap(packed)
        val outWidth = buffer.int
        val outHeight = buffer.int
        require(outWidth > 0 && outHeight > 0 &&
            packed.size.toLong() == 8L + outWidth.toLong() * outHeight.toLong() * 3L) {
            "بيانات الصورة الناتجة غير صالحة."
        }
        val bitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(outWidth * outHeight)
        var offset = 8
        for (i in pixels.indices) {
            val red = packed[offset++].toInt() and 0xff
            val green = packed[offset++].toInt() and 0xff
            val blue = packed[offset++].toInt() and 0xff
            pixels[i] = (0xff shl 24) or (red shl 16) or (green shl 8) or blue
        }
        bitmap.setPixels(pixels, 0, outWidth, 0, 0, outWidth, outHeight)
        return bitmap
    }
}
