package io.github.youndie.field

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

/**
 * A composable against the kit's own golden (`snapshots/kit/`): a state the design does not draw, which the kit
 * designed (research D14), recorded here once and looked at (B-109). Rendered at density 1 in [w] × [h]; a pixel
 * differs when a channel is more than 16 apart, the parity's measure. A golden that does not exist yet is recorded
 * from the render and the comparison fails, so that a new golden is never taken unseen; the render and the diff go to
 * `build/parity/` as the references' do.
 */
internal object KitGoldens {
    private val dir = File("src/desktopTest/snapshots/kit")

    @ExperimentalTestApi
    fun compare(
        stem: String,
        w: Int,
        h: Int,
        act: ComposeUiTest.() -> Unit = {},
        content: @Composable () -> Unit,
    ): DesignParity.Result {
        val file = File(dir, "$stem.png")
        var differ = 0
        var fine = 0
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    Box(Modifier.size(w.dp, h.dp).testTag("golden")) { content() }
                }
            }
            act()
            waitForIdle()
            val shot = onNodeWithTag("golden").captureToImage()
            File("build/parity").mkdirs()
            ImageIO.write(shot.toAwtImage(), "png", File("build/parity/${stem}_ACTUAL.png"))
            if (!file.exists()) {
                dir.mkdirs()
                ImageIO.write(shot.toAwtImage(), "png", file)
                error("$stem: no golden yet; recorded to $file — look at it, then run again")
            }
            val bitmap = Bitmap.makeFromImage(Image.makeFromEncoded(file.readBytes()))
            check(bitmap.width == w && bitmap.height == h) { "$stem: the golden is ${bitmap.width} x ${bitmap.height}" }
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
            ImageIO.write(diff, "png", File("build/parity/${stem}_DIFF.png"))
        }
        return DesignParity.Result(stem, differ, 100.0 * differ / (w * h), fine)
    }
}
