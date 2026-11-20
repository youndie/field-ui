package io.github.youndie.field.draw

import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** B-62: the light's bytes reach Skia's memory in one block, every byte where it was, the last row included. */
class RgbaImageTest {
    @Test
    fun `the bitmap holds exactly the bytes given`() {
        for ((w, h) in listOf(1 to 1, 7 to 3, 98 to 211)) {
            val bytes = Random(w * 1000 + h).nextBytes(w * h * 4)
            val image = rgbaImage(w, h, bytes)
            assertEquals(w, image.width)
            assertEquals(h, image.height)
            val back =
                image.asSkiaBitmap().readPixels(
                    ImageInfo(w, h, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL),
                    w * 4,
                    0,
                    0,
                )
            assertContentEquals(bytes, back, "$w × $h")
        }
    }

    @Test
    fun `an empty image is made without copying`() {
        val image = rgbaImage(0, 0, ByteArray(0))
        assertEquals(0, image.width)
    }
}
