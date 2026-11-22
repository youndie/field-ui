package io.github.youndie.field.draw

import androidx.compose.ui.graphics.ImageBitmap

/**
 * An image of [width] × [height] from [rgba], four bytes a pixel in R, G, B, A order, not premultiplied — the
 * layout of a canvas `ImageData`, which is what the engine's light and wave images are. Compose has no common
 * way to write pixels, so each platform builds the image its own way.
 *
 * [reuse] is an image of the same size this function made earlier and nothing draws any more: a platform that can
 * write into it does (Android, B-86: a new bitmap a breath was a heap allocation, a pixel copy and a texture upload),
 * and Skia's platforms make a new one, since drawing a mutable bitmap copies it each frame there (mutant-ui B-119).
 */
internal expect fun rgbaImage(
    width: Int,
    height: Int,
    rgba: ByteArray,
    reuse: ImageBitmap? = null,
): ImageBitmap
