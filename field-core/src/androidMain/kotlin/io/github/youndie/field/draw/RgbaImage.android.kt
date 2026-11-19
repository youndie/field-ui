package io.github.youndie.field.draw

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** Android: `Bitmap.createBitmap(int[] colors, …)` takes unpremultiplied ARGB, packed here from the bytes. */
internal actual fun rgbaImage(
    width: Int,
    height: Int,
    rgba: ByteArray,
): ImageBitmap {
    val colors = IntArray(width * height)
    for (i in colors.indices) {
        val o = i * 4
        colors[i] =
            (rgba[o + 3].toInt() and 0xFF shl 24) or (rgba[o].toInt() and 0xFF shl 16) or
            (rgba[o + 1].toInt() and 0xFF shl 8) or (rgba[o + 2].toInt() and 0xFF)
    }
    return Bitmap.createBitmap(colors, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}
