package io.github.youndie.field.draw

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo

/**
 * Skia: the bytes installed into a fresh bitmap, marked immutable so drawing it does not copy it each frame
 * (mutant-ui B-119 measured the copy at 12 ms a frame).
 */
internal actual fun rgbaImage(
    width: Int,
    height: Int,
    rgba: ByteArray,
    reuse: ImageBitmap?,
): ImageBitmap {
    val bitmap = Bitmap()
    val info = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
    bitmap.allocPixels(info)
    bitmap.installPixels(info, rgba, width * 4)
    bitmap.setImmutable()
    return bitmap.asComposeImageBitmap()
}
