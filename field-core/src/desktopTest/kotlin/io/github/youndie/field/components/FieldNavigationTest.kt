package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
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

/** B-35: the navigation bar and rail in the states the Navigation page draws, acted on for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldNavigationTest {
    private val items =
        listOf(
            FieldNavItem("Главная", FieldIcons.Home),
            FieldNavItem("Поиск", FieldIcons.Search),
            FieldNavItem("Настройки", FieldIcons.Tune),
        )

    @Test
    fun `every state matches the Navigation page in both themes`() {
        val results =
            listOf("BarRest", "BarPressed", "BarFocus", "RailRest", "RailHover", "RailFocus").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldNavigation_${state}_$mode", {
                        when (state) {
                            "BarPressed" -> onNodeWithContentDescription("Поиск").performTouchInput { down(center) }
                            "RailHover" -> onNodeWithContentDescription("Поиск").performMouseInput { moveTo(center) }
                            "BarFocus", "RailFocus" -> repeat(2) { onRoot().performKeyInput { pressKey(Key.Tab) } }
                        }
                        mainClock.advanceTimeBy(200)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                val rail = state.startsWith("Rail")
                                // The page's rails show two items.
                                if (rail) {
                                    FieldNavigationRail(
                                        items.take(2),
                                        0,
                                        {},
                                        Modifier.offset(8.dp, 8.dp).height(160.dp),
                                    )
                                } else {
                                    FieldNavigationBar(items, 0, {}, Modifier.offset(8.dp, 8.dp).width(390.dp))
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("nav $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
        // The hover tint is 6 %, under the threshold: held to the page's pixels where it starts, 2 dp into the second
        // item (8 + 4 + 76 + 2), and just above, beside the icon and the label.
        for (mode in listOf("Dark", "Light")) {
            val ref = ImageIO.read(File("src/desktopTest/snapshots/design/FieldNavigation_RailHover_$mode.png"))
            val act = ImageIO.read(File("build/parity/FieldNavigation_RailHover_${mode}_ACTUAL.png"))
            for (y in listOf(8 + 4 + 76 + 1, 8 + 4 + 76 + 3)) {
                val e = ref.getRGB(20, y)
                val a = act.getRGB(20, y)
                for (shift in listOf(0, 8, 16)) {
                    val d = abs((e shr shift and 0xFF) - (a shr shift and 0xFF))
                    assertTrue(
                        d <= 2,
                        "rail hover $mode at y $y: page ${Integer.toHexString(e)}, kit ${Integer.toHexString(a)}",
                    )
                }
            }
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20:
         *
         * - the bar (29–39 px): the page fuses the selection bar with its line by a fillet of about 1 dp at both
         *   ends (research §1.4 X3), and the icons' anti-aliasing (B-13 holds `home`, `search`, `tune` alone);
         *   pressed (41–44 px, 2026-11-21), the pressed item's icon and label are the text colour on the accent fill
         *   (B-64), as on the page of that day, and its brighter `search` shows more of the same anti-aliasing;
         * - the rail (13–21 px): the same, standing; hovered (96–134 px), the page's mouse cursor besides;
         * - the plate under both (research X7) is 13–14 levels off the ground, under the threshold of 16.
         */
        val KNOWN =
            mapOf(
                "FieldNavigation_BarRest_Dark" to 29,
                "FieldNavigation_BarRest_Light" to 39,
                "FieldNavigation_BarPressed_Dark" to 44,
                "FieldNavigation_BarPressed_Light" to 41,
                "FieldNavigation_BarFocus_Dark" to 29,
                "FieldNavigation_BarFocus_Light" to 39,
                "FieldNavigation_RailRest_Dark" to 13,
                "FieldNavigation_RailRest_Light" to 21,
                "FieldNavigation_RailHover_Dark" to 134,
                "FieldNavigation_RailHover_Light" to 96,
                "FieldNavigation_RailFocus_Dark" to 13,
                "FieldNavigation_RailFocus_Light" to 21,
            )
    }
}
