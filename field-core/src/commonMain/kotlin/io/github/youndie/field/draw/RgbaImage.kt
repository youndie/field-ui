package io.github.youndie.field.draw

import androidx.compose.ui.graphics.ImageBitmap

/**
 * An image of [width] × [height] from [rgba], four bytes a pixel in R, G, B, A order, not premultiplied — the
 * layout of a canvas `ImageData`, which is what the engine's light and wave images are. Compose has no common
 * way to write pixels, so each platform builds the image its own way.
 */
internal expect fun rgbaImage(
    width: Int,
    height: Int,
    rgba: ByteArray,
): ImageBitmap
