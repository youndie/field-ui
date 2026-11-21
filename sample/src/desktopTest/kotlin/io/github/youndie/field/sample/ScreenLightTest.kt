package io.github.youndie.field.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.sample.screens.ListScreen
import io.github.youndie.field.sample.screens.SettingsScreen
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-83: in the sample, a screen's selected and switched-on controls light the ground around them. The screens painted
 * a ground of their own over the host's, which the light reaches, so it showed only around the screens.
 */
@OptIn(ExperimentalTestApi::class)
class ScreenLightTest {
    /** The share of the screen's pixels that are the ground's colour to a level, the light breathing held. */
    private fun bareGround(screen: @androidx.compose.runtime.Composable () -> Unit): Double {
        var share = 0.0
        runSkikoComposeUiTest(Size(390f, 844f), Density(1f)) {
            mainClock.autoAdvance = false
            var ground = Color.Unspecified
            setContent {
                FieldTheme(breathe = false) {
                    ground = FieldTheme.colors.ground
                    // The sample's frame: the ground under the host, the host's light over it.
                    FieldHost(Modifier.fillMaxSize().background(ground).testTag("screen")) {
                        Box(Modifier.fillMaxSize()) { screen() }
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            val px = onNodeWithTag("screen").captureToImage().toPixelMap()
            var bare = 0
            for (y in 0 until px.height) {
                for (x in 0 until px.width) {
                    val c = px[x, y]
                    if (abs(c.red - ground.red) < 0.005f && abs(c.green - ground.green) < 0.005f &&
                        abs(c.blue - ground.blue) < 0.005f
                    ) {
                        bare++
                    }
                }
            }
            share = bare.toDouble() / (px.width * px.height)
        }
        return share
    }

    /**
     * Measured 2026-11-21: with a ground of their own the screens left 81 % (settings) and 49 % (list) bare; lit
     * through, 63 % and 39 %. The bounds stand between.
     */
    @Test
    fun `the lit controls of the screens light their ground`() {
        val settings = bareGround { SettingsScreen() }
        val list = bareGround { ListScreen() }
        println("screen light: bare ground settings $settings, list $list")
        assertTrue(settings < 0.72, "settings: $settings of the screen is bare ground")
        assertTrue(list < 0.44, "list: $list of the screen is bare ground")
    }
}
