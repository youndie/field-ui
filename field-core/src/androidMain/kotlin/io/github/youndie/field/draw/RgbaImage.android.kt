package io.github.youndie.field.draw

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Android: unpremultiplied ARGB packed from the bytes and written with `setPixels`, which premultiplies it, into
 * [reuse] when it is a mutable bitmap of this size, else into a new one (B-86).
 */
internal actual fun rgbaImage(
    width: Int,
    height: Int,
    rgba: ByteArray,
    reuse: ImageBitmap?,
): ImageBitmap {
    val colors = IntArray(width * height)
    for (i in colors.indices) {
        val o = i * 4
        colors[i] =
            (rgba[o + 3].toInt() and 0xFF shl 24) or (rgba[o].toInt() and 0xFF shl 16) or
            (rgba[o + 1].toInt() and 0xFF shl 8) or (rgba[o + 2].toInt() and 0xFF)
    }
    val into =
        reuse
            ?.asAndroidBitmap()
            ?.takeIf {
                it.isMutable && it.width == width && it.height == height && it.config == Bitmap.Config.ARGB_8888
            }
            ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    into.setPixels(colors, 0, width, 0, 0, width, height)
    return if (into === reuse?.asAndroidBitmap()) reuse else into.asImageBitmap()
}
