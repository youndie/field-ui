package io.github.youndie.field.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

/**
 * A screen against its Chrome reference in field-core (`snapshots/design/ScreenUnlit_*`): rendered at density 1 in
 * a window of the reference's size — a desktop screen is wider than the default test window —, a pixel differing when
 * a channel is more than 16 apart, [Result.fine] counting those more than 3 apart; the images are written to
 * `build/parity/` to be looked at. The same measure as field-core's `DesignParity` (B-04).
 */
internal object ScreenParity {
    private val dir = File("../field-core/src/desktopTest/snapshots/design")
    private val manifest by lazy { Json.parseToJsonElement(File(dir, "manifest.json").readText()).jsonObject }

    class Result(
        val stem: String,
        val pixels: Int,
        val percent: Double,
        val fine: Int,
    ) {
        override fun toString(): String = "$stem: ${"%.3f".format(percent)} %, $pixels px (fine $fine)"
    }

    @OptIn(ExperimentalTestApi::class)
    fun compare(
        stem: String,
        act: SkikoComposeUiTest.() -> Unit = {},
        content: @Composable () -> Unit,
    ): Result {
        val ref =
            manifest["references"]!!.jsonArray.map { it.jsonObject }.single {
                it["stem"]!!.jsonPrimitive.content ==
                    stem
            }
        val w = ref["w"]!!.jsonPrimitive.int
        val h = ref["h"]!!.jsonPrimitive.int
        val bitmap = Bitmap.makeFromImage(Image.makeFromEncoded(File(dir, "$stem.png").readBytes()))
        var differ = 0
        var fine = 0
        runSkikoComposeUiTest(Size(w.toFloat(), h.toFloat()), Density(1f)) {
            setContent { Box(Modifier.size(w.dp, h.dp).testTag("parity")) { content() } }
            act()
            waitForIdle()
            val shot = onNodeWithTag("parity").captureToImage()
            val actual = shot.toPixelMap()
            val diff = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val a = actual[x, y]
                    val c = bitmap.getColor(x, y)
                    val m =
                        maxOf(
                            abs((a.red * 255).toInt() - (c shr 16 and 0xFF)),
                            abs((a.green * 255).toInt() - (c shr 8 and 0xFF)),
                            abs((a.blue * 255).toInt() - (c and 0xFF)),
                        )
                    if (m > 16) differ++
                    if (m > 3) fine++
                    diff.setRGB(x, y, if (m > 16) 0xFF2020 else (c and 0xFFFFFF).let { (it shr 2) and 0x3F3F3F })
                }
            }
            File("build/parity").mkdirs()
            ImageIO.write(shot.toAwtImage(), "png", File("build/parity/${stem}_ACTUAL.png"))
            ImageIO.write(diff, "png", File("build/parity/${stem}_DIFF.png"))
        }
        return Result(stem, differ, 100.0 * differ / (w * h), fine)
    }
}

/**
 * The ground a screen stands on outside a host: the screens paint none of their own, so the host's ground, which the
 * light reaches, shows through them in the sample (B-83).
 */
@Composable
internal fun OnGround(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) { content() }
}
