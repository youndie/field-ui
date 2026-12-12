package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-16: the toggle button with a label and with an icon in every state the Actions page draws, reached for real. */
@OptIn(ExperimentalTestApi::class)
class FieldToggleButtonTest {
    @Test
    fun `every state matches the Actions page in both themes`() {
        val cells =
            listOf("Label", "Icon").flatMap { k ->
                listOf("Off", "On", "Hover", "Focus", "Pressed", "Disabled").map {
                    k to
                        it
                }
            }
        val results =
            cells.flatMap { (kind, state) ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldToggle_$kind${state}_$mode", {
                        when (state) {
                            "Pressed" -> onNodeWithTag("t").performTouchInput { down(center) }
                            "Hover" -> onNodeWithTag("t").performMouseInput { moveTo(center) }
                            "Focus" -> onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        mainClock.advanceTimeBy(200)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                val on = state == "On" || state == "Focus"
                                val enabled = state != "Disabled"
                                if (kind == "Label") {
                                    FieldToggleButton(
                                        on,
                                        {},
                                        "Звук",
                                        Modifier.offset(8.dp, 6.dp).width(132.dp).testTag("t"),
                                        enabled,
                                    )
                                } else {
                                    FieldIconToggleButton(
                                        on,
                                        {
                                        },
                                        FieldIcons.Notifications,
                                        "Notifications",
                                        Modifier
                                            .offset(
                                                6.dp,
                                                6.dp,
                                            ).testTag("t"),
                                        enabled,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        // The hovered icon toggle shows the surface, 13–14 levels off the ground and under the threshold: held to the
        // page's pixel inside the shape, clear of the icon.
        for (mode in listOf("Dark", "Light")) {
            val ref = ImageIO.read(File("src/desktopTest/snapshots/design/FieldToggle_IconHover_$mode.png"))
            val act = ImageIO.read(File("build/parity/FieldToggle_IconHover_${mode}_ACTUAL.png"))
            val e = ref.getRGB(12, 12)
            val k = act.getRGB(12, 12)
            for (shift in listOf(0, 8, 16)) {
                assertTrue(
                    abs((e shr shift and 0xFF) - (k shr shift and 0xFF)) <= 2,
                    "hover surface $mode: page ${Integer.toHexString(e)}, kit ${Integer.toHexString(k)}",
                )
            }
        }
        results.forEach { println("toggle $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20 (off and pressed with a label are 0 px): on and focused (3–4 px), the
         * label's or the icon's anti-aliasing on the accent fill; the icon off and pressed (2 px), the bell's; hovered
         * (81–97 px), the page's mouse cursor; disabled (172–684 px), the engine's disabled block, research §1.4 X6.
         */
        val KNOWN =
            mapOf(
                "FieldToggle_LabelOn_Dark" to 3,
                "FieldToggle_LabelOn_Light" to 3,
                "FieldToggle_LabelHover_Dark" to 91,
                "FieldToggle_LabelHover_Light" to 97,
                "FieldToggle_LabelFocus_Dark" to 3,
                "FieldToggle_LabelFocus_Light" to 3,
                "FieldToggle_LabelDisabled_Dark" to 684,
                "FieldToggle_LabelDisabled_Light" to 346,
                "FieldToggle_IconOff_Dark" to 2,
                "FieldToggle_IconOff_Light" to 2,
                "FieldToggle_IconOn_Dark" to 4,
                "FieldToggle_IconOn_Light" to 4,
                "FieldToggle_IconHover_Dark" to 81,
                "FieldToggle_IconHover_Light" to 88,
                "FieldToggle_IconFocus_Dark" to 4,
                "FieldToggle_IconFocus_Light" to 4,
                "FieldToggle_IconPressed_Dark" to 2,
                "FieldToggle_IconPressed_Light" to 2,
                "FieldToggle_IconDisabled_Dark" to 334,
                "FieldToggle_IconDisabled_Light" to 172,
            )
    }
}
