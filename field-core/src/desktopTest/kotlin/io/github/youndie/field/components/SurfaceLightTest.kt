package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-79: a pressed control's light reaches the surface it stands on — a side sheet's, a bottom app bar's plate — as
 * it reaches a top bar's (research X7). The sheet's surface was a Compose background and the bar's plate had its
 * colour given, and both kept the light off: it showed only on the ground around them.
 */
@OptIn(ExperimentalTestApi::class)
class SurfaceLightTest {
    /** The surface's brightness 12 dp to the start of the control named [desc], at rest and held. */
    private fun litBeside(
        desc: String,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ): Pair<Float, Float> {
        var out = 0f to 0f
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    FieldTheme(breathe = false) {
                        FieldHost(Modifier.size(600.dp, 400.dp).testTag("screen")) {
                            Box(Modifier.size(600.dp, 400.dp).background(FieldTheme.colors.ground)) { content() }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            val b = onNodeWithContentDescription(desc).fetchSemanticsNode().boundsInRoot

            fun at(): Float {
                val c = onNodeWithTag("screen").captureToImage().toPixelMap()[(b.left - 12).toInt(), b.center.y.toInt()]
                return c.red + c.green + c.blue
            }
            val rest = at()
            onNodeWithContentDescription(desc).performTouchInput { down(center) }
            repeat(6) { mainClock.advanceTimeBy(100) }
            out = rest to at()
        }
        return out
    }

    @Test
    fun `a pressed close button lights the side sheet's surface`() {
        val (rest, held) =
            litBeside("Close") {
                FieldSideSheet("Filters", Modifier.offset(200.dp, 20.dp), onClose = {}) {}
            }
        assertTrue(held > rest + 0.005f, "the sheet beside the button: $rest → $held")
    }

    @Test
    fun `a pressed action lights the bottom app bar's plate`() {
        val (rest, held) =
            litBeside("Edit") {
                FieldBottomAppBar(
                    {
                        FieldIconButton(FieldIcons.Search, "Search", {})
                        FieldIconButton(FieldIcons.Edit, "Edit", {})
                    },
                    Modifier.offset(0.dp, 200.dp).width(390.dp),
                )
            }
        assertTrue(held > rest + 0.005f, "the plate beside the button: $rest → $held")
    }
}
