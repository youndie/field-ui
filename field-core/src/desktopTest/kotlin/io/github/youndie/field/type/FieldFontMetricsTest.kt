package io.github.youndie.field.type

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Font
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Surface
import org.jetbrains.skia.Typeface
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-02: the metrics later items rest on, pinned to the files. A changed font file changes one of
 * these numbers and fails here first.
 */
@OptIn(ExperimentalTestApi::class)
class FieldFontMetricsTest {
    /** At 1000 px a metric reads in thousandths of an em, whatever the file's units per em. */
    private fun font(face: Typeface) = Font(face, 1000f)

    private fun advances(
        face: Typeface,
        text: String,
    ): List<Float> = font(face).getWidths(face.getStringGlyphs(text)).toList()

    @Test
    fun `every weight has a 711 cap height, a 528 x-height and a 928 by 244 line`() {
        for (face in BundledFonts.all) {
            val f = font(face)
            // 1456, 1082, 1900 and 500 of 2048 units per em.
            assertEquals(710.94f, f.metrics.capHeight, 0.5f, "cap height")
            assertEquals(528.32f, f.metrics.xHeight, 0.5f, "x-height")
            assertEquals(-927.73f, f.metrics.ascent, 0.5f, "ascent")
            assertEquals(244.14f, f.metrics.descent, 0.5f, "descent")
        }
    }

    @Test
    fun `advances move with weight, and not in one direction`() {
        // Roboto's capitals narrow as the weight rises while its lower case widens: a layout set in one
        // weight is not a layout set in another.
        assertEquals(listOf(708.0f, 713.4f, 709.5f, 706.1f), BundledFonts.all.map { advances(it, "Н").single() }, 0.1f)
        assertEquals(listOf(549.8f, 552.2f, 556.6f, 560.5f), BundledFonts.all.map { advances(it, "n").single() }, 0.1f)
    }

    @Test
    fun `the instances are static and weigh 300, 400, 500 and 700`() {
        assertEquals(listOf(300, 400, 500, 700), BundledFonts.all.map { it.fontStyle.weight.value })
        // A static instance draws its weight with no axis setting, which is the point on Android 24.
        val inks = BundledFonts.all.map { ink(it) }
        for (i in 1 until inks.size) assertTrue(inks[i] > inks[i - 1] * 1.05f, "weight ${i + 1} inks more: $inks")
    }

    private fun assertEquals(
        expected: List<Float>,
        actual: List<Float>,
        tolerance: Float,
    ) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, tolerance, "$actual") }
    }

    /** Dark pixels of "Н" drawn at 100 px in black on white. */
    private fun ink(face: Typeface): Int {
        val surface = Surface.makeRasterN32Premul(120, 120)
        surface.canvas.clear(0xFFFFFFFF.toInt())
        surface.canvas.drawString("Н", 10f, 100f, Font(face, 100f), Paint().apply { color = 0xFF000000.toInt() })
        val pixels = Bitmap().apply { allocN32Pixels(120, 120) }
        surface.readPixels(pixels, 0, 0)
        return (0 until 120).sumOf { y -> (0 until 120).count { x -> (pixels.getColor(x, y) and 0xFF) < 128 } }
    }

    @Test
    fun `the family loads through compose resources and lays out with the files' advances`() =
        runComposeUiTest {
            val weights = listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.Bold)
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    val family = fieldFontFamily()
                    Column {
                        for (w in weights) {
                            BasicText(
                                "Наушники",
                                Modifier.testTag("w${w.weight}"),
                                style = TextStyle(fontFamily = family, fontWeight = w, fontSize = 20.sp),
                            )
                        }
                    }
                }
            }
            for ((w, face) in weights.zip(BundledFonts.all)) {
                val expected = advances(face, "Наушники").sum() / 1000f * 20f
                val bounds = onNodeWithTag("w${w.weight}").getBoundsInRoot()
                val width = (bounds.right - bounds.left).value
                assertTrue(abs(width - expected) <= 1f, "${w.weight} laid out at $width dp, the file says $expected")
            }
        }
}
