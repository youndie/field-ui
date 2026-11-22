package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-19: the FAB and its morph into a sheet, against the Actions page and as an app uses them. */
@OptIn(ExperimentalTestApi::class)
class FieldFabTest {
    @Composable
    private fun Cell(state: String) {
        val source = remember { MutableInteractionSource() }
        val focus = remember { FocusRequester() }
        if (state == "Pressed") {
            LaunchedEffect(Unit) {
                withFrameMillis { }
                source.emit(PressInteraction.Press(Offset(28f, 28f)))
            }
        }
        if (state == "Focus") LaunchedEffect(Unit) { focus.requestFocus() }
        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
            FieldFab(
                FieldIcons.Add,
                "Add",
                {},
                Modifier.offset(8.dp, 8.dp).focusRequester(focus),
                enabled =
                    state != "Disabled",
                interactionSource = source,
            )
        }
    }

    @Test
    fun `the FAB and its morph match the Actions page`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).flatMap { mode ->
                listOf("Rest", "Pressed", "Focus", "Disabled").map { st ->
                    DesignParity.compare("FieldFab_${st}_$mode") { FieldTheme(mode) { Cell(st) } }
                } +
                    listOf(33 to 0.33, 66 to 0.66, 100 to 1.0).map { (name, m) ->
                        DesignParity.compare("FieldFab_Morph${name}_$mode") {
                            FieldTheme(mode) {
                                Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                    // The page's own box: the FAB at (0, 20), the sheet 160 × 96 from the top.
                                    Box(
                                        Modifier.offset(8.dp, 8.dp).size(160.dp, 96.dp),
                                    ) { FabMorph(m, 0.0, 20.0, 0.0, 160.0, 92.0) }
                                }
                            }
                        }
                    }
            }
        results.forEach { println("fab $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(
                kotlin.math.abs(r.pixels - known) <=
                    if (known ==
                        0
                    ) {
                        0
                    } else {
                        3
                    },
                "$r against its measured $known px",
            )
        }
    }

    @Test
    fun `the FAB is a light source and the sheet folds back from the scrim`() =
        runComposeUiTest {
            var expanded by mutableStateOf(false)
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldFabSheet(expanded, { expanded = it }, FieldIcons.Add, "New", 256.dp) {
                            BasicText("Заметка")
                        }
                    }
                }
            }
            waitForIdle()
            val host = assertNotNull(state)
            assertEquals(1.0, host.registered.single().e, "the resting FAB lights")
            onNodeWithContentDescription("New").performClick()
            waitForIdle()
            assertTrue(expanded)
            onNodeWithText("Заметка").assertIsDisplayed()
            val sheet = host.registered.first { it.k == "n" }
            assertEquals(390.0, sheet.w, 0.5)
            assertEquals(344.0, sheet.y, 0.5)
            assertEquals(2.0, sheet.r, 0.01)
            onNodeWithText("Заметка").performClick()
            assertTrue(expanded, "a press inside the sheet keeps it")
            expanded = false
            waitForIdle()
            assertFalse(expanded)
            assertEquals(56.0, host.registered.single().w, 0.5, "back to the circle")
        }

    /** B-95: the handle stands at the sheet's centre, at 390 as the prototype has it (x 179) and at 600. */
    @Test
    fun `the open sheet's handle stands at its centre, whatever its width`() {
        for (width in listOf(390, 600)) {
            runComposeUiTest {
                var state: FieldHostState? = null
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.size(width.dp, 600.dp)) {
                            state = LocalFieldHost.current
                            FieldFabSheet(true, {}, FieldIcons.Add, "New", 256.dp) { BasicText("Note") }
                        }
                    }
                }
                waitForIdle()
                val handle = assertNotNull(state).registered.single { it.w == 32.0 && it.h == 2.0 }
                assertEquals(width / 2.0, handle.x + handle.w / 2, "$width wide: the handle's centre")
                if (width == 390) assertEquals(179.0, handle.x, "the prototype's own x")
            }
        }
    }

    @Test
    fun `under reduced motion the button and the sheet cross-fade without travelling`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var expanded by mutableStateOf(false)
            var state: FieldHostState? = null
            setContent {
                FieldTheme(reducedMotion = true) {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldFabSheet(
                            expanded,
                            { expanded = it },
                            FieldIcons.Add,
                            "New",
                            256.dp,
                        ) { BasicText("Заметка") }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            expanded = true
            mainClock.advanceTimeBy(80)
            val host = assertNotNull(state)
            val kinds = host.registered.map { it.k }.sorted()
            assertEquals(listOf("a", "l", "n"), kinds, "the circle, the handle and the sheet at once")
            val circle = host.registered.single { it.k == "a" }
            assertEquals(56.0, circle.w, 0.5, "the circle does not grow")
            assertTrue((circle.al ?: 1.0) in 0.05..0.95, "it fades: ${circle.al}")
            mainClock.advanceTimeBy(200)
            assertTrue(
                host.registered.none { it.k == "a" && (it.al ?: 1.0) > 0.01 },
                "the circle has faded after 150 ms",
            )
        }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; the finished sheet is 0 px. The circle: anti-aliased pixels along its
         * edge, the page's arc traced on a 0.25 dp lattice (research §1.13). Disabled: X6. The morph's frames: the
         * page puts them at fractional places (y 13.4), which layout rounds, and draws the plus at 33 %, where the
         * engine has faded it to 1 % (`1 − 3m`; D4).
         */
        val KNOWN =
            mapOf(
                "FieldFab_Disabled_Dark" to 252,
                "FieldFab_Disabled_Light" to 189,
                "FieldFab_Focus_Dark" to 154,
                "FieldFab_Focus_Light" to 161,
                "FieldFab_Morph33_Dark" to 582,
                "FieldFab_Morph33_Light" to 587,
                "FieldFab_Morph66_Dark" to 854,
                "FieldFab_Morph66_Light" to 633,
                "FieldFab_Pressed_Dark" to 83,
                "FieldFab_Pressed_Light" to 86,
                "FieldFab_Rest_Dark" to 109,
                "FieldFab_Rest_Light" to 116,
            )
    }
}
