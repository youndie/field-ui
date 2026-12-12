@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class, kotlin.wasm.ExperimentalWasmInterop::class)

package io.github.youndie.field.draw

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import kotlin.wasm.unsafe.UnsafeWasmMemoryApi
import kotlin.wasm.unsafe.WebAssembly
import kotlin.wasm.unsafe.wasmMemory
import kotlin.wasm.unsafe.withScopedMemoryAllocator

/**
 * Skia: the bytes written into a fresh bitmap, marked immutable so drawing it does not copy it each frame
 * (mutant-ui B-119 measured the copy at 12 ms a frame).
 *
 * Not through `Bitmap.installPixels`: on wasm Skiko moves a `ByteArray` into its memory one byte per call across the
 * JavaScript boundary, which took 47 % of the medium's tick under a tap in the browser (B-62). The bytes go into this
 * module's linear memory instead, then into the bitmap's pixels in Skiko's memory in one block.
 */
@OptIn(UnsafeWasmMemoryApi::class)
internal actual fun rgbaImage(
    width: Int,
    height: Int,
    rgba: ByteArray,
    reuse: ImageBitmap?,
): ImageBitmap {
    val bitmap = Bitmap()
    val info = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
    bitmap.allocPixels(info)
    val size = width * height * 4
    if (size > 0) {
        val pixmap = checkNotNull(bitmap.peekPixels()) { "a bitmap just allocated has its pixels" }
        val target = pixmap.addr
        check(pixmap.rowBytes == width * 4) { "rows packed" }
        pixmap.close()
        withScopedMemoryAllocator { allocator ->
            val source = allocator.allocate(size)
            for (i in 0 until size) (source + i).storeByte(rgba[i])
            copyIntoSkiko(loadedWasm, wasmMemory, source.address.toInt(), target, size)
        }
        bitmap.notifyPixelsChanged()
    }
    bitmap.setImmutable()
    return bitmap.asComposeImageBitmap()
}

/**
 * [size] bytes from [source] in this module's memory [own] to [target] in Skiko's. The module's memory comes in as an
 * argument, the stdlib's `wasmMemory`: Kotlin 2.5 imports it rather than exports it, and the `wasmExports` its glue
 * used to keep in scope for this code is gone, so a copy that named it threw in the browser.
 */
@JsFun(
    "(skiko, own, source, target, size) => new Uint8Array(skiko._.memory.buffer, target, size)" +
        ".set(new Uint8Array(own.buffer, source, size))",
)
private external fun copyIntoSkiko(
    skiko: JsAny,
    own: WebAssembly.Memory,
    source: Int,
    target: Int,
    size: Int,
)
