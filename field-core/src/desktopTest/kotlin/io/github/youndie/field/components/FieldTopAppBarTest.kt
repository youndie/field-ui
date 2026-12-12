package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-33: the top app bar at rest, scrolled and large against the Navigation page, in both themes. */
class FieldTopAppBarTest {
    @Composable
    private fun Cell(state: String) {
        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
            FieldTopAppBar(
                "Устройства",
                Modifier.offset(8.dp, 8.dp).width(390.dp),
                navigationIcon =
                    if (state == "Large") {
                        { FieldIconButton(FieldIcons.ArrowBack, "Back", {}) }
                    } else {
                        null
                    },
                actions = { FieldIconButton(FieldIcons.MoreVert, "More", {}) },
                scrolled = state == "Scrolled",
                large = state == "Large",
            )
        }
    }

    @Test
    fun `every state matches the Navigation page in both themes`() {
        val results =
            listOf("Rest", "Scrolled", "Large").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldTopAppBar_${state}_$mode") { FieldTheme(mode) { Cell(state) } }
                }
            }
        results.forEach { println("bar $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20: all in the three dots of `more_vert`, circles of 0.75 stroked 1.5 whose
         * anti-aliasing Skia and Chrome draw apart (B-13 holds the icon alone at 6 px); everything else is 0 px. The
         * engine's plate under the bar (research X7, B-35) is 13–14 levels off the ground, under the threshold.
         */
        val KNOWN =
            mapOf(
                "FieldTopAppBar_Rest_Dark" to 6,
                "FieldTopAppBar_Rest_Light" to 6,
                "FieldTopAppBar_Scrolled_Dark" to 6,
                "FieldTopAppBar_Scrolled_Light" to 6,
                "FieldTopAppBar_Large_Dark" to 6,
                "FieldTopAppBar_Large_Light" to 6,
            )
    }
}
