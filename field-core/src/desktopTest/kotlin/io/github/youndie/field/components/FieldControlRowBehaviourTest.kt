package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-108: a settings row is pressed as a whole, as the engine's settings panel takes a press anywhere in a row (R5-Medium
 * `hit`): the control's press, light and wave follow a press on the label, the release turns it, the keyboard stops on
 * the row with its ring, and a reader meets one control named by the label.
 */
@OptIn(ExperimentalTestApi::class)
class FieldControlRowBehaviourTest {
    /** A host of 400 × 300 dp at [density], the row at its top-left corner; [check] gets the host. */
    private fun scene(
        density: Float = 1f,
        mode: FieldMode = FieldMode.Dark,
        content: @Composable () -> Unit,
        check: SkikoComposeUiTest.(FieldHostState) -> Unit,
    ) = runSkikoComposeUiTest(Size(400f * density, 300f * density), Density(density)) {
        mainClock.autoAdvance = false
        var state: FieldHostState? = null
        setContent {
            FieldTheme(mode, breathe = false) {
                FieldHost(Modifier.size(400.dp, 300.dp).background(FieldTheme.colors.ground).testTag("root")) {
                    state = LocalFieldHost.current
                    content()
                }
            }
        }
        mainClock.advanceTimeBy(100)
        check(assertNotNull(state))
    }

    private fun FieldHostState.knob(): FieldPrim = registered.single { it.k == "a" && it.w == 22.0 }

    private fun FieldHostState.track(): FieldPrim = registered.single { it.w == 44.0 && it.h == 22.0 }

    private fun FieldHostState.form(): FieldPrim = registered.single { it.w == 20.0 && it.h == 20.0 }

    @Test
    fun `a press on the label holds the switch, waves from the finger and turns it on the release`() {
        var on by mutableStateOf(false)
        scene(content = {
            FieldSwitchRow("Bluetooth", on, { on = it }, Modifier.width(360.dp).height(56.dp).testTag("row"))
        }) { host ->
            // On the label's words, far from the switch.
            onNodeWithTag("row").performTouchInput { down(Offset(40f, 28f)) }
            mainClock.advanceTimeBy(150)
            assertEquals(1.0, host.knob().p, "the switch's block is held by a press on the label")
            assertEquals(false, on, "nothing turns while the finger is down")
            val tap = host.medium.live.single()
            assertEquals(1.0, tap.sign)
            assertEquals(40.0, tap.x, 0.01, "the wave starts where the finger landed, not on the switch")
            assertEquals(28.0, tap.y, 0.01)
            onNodeWithTag("row").performTouchInput { up() }
            mainClock.advanceTimeBy(200)
            assertEquals(true, on, "the release turns it")
            assertEquals(listOf(1.0, -1.0), host.medium.live.map { it.sign })
            assertEquals(0.0, host.knob().p, "and lets the block go")
        }
    }

    @Test
    fun `a press on a checkbox's or a radio's label holds its form and turns it`() {
        var checked by mutableStateOf(false)
        var band by mutableIntStateOf(0)
        for (radio in listOf(false, true)) {
            scene(content = {
                if (radio) {
                    FieldRadioRow("5 GHz", band == 1, { band = 1 }, Modifier.width(140.dp).testTag("row"))
                } else {
                    FieldCheckboxRow(
                        "Connect automatically",
                        checked,
                        { checked = it },
                        Modifier.width(300.dp).testTag("row"),
                    )
                }
            }) { host ->
                val at = if (radio) Offset(80f, 24f) else Offset(200f, 24f)
                onNodeWithTag("row").performTouchInput { down(at) }
                mainClock.advanceTimeBy(150)
                assertEquals(1.0, host.form().p, "radio $radio: the form is held by a press on the label")
                assertEquals(
                    at.x.toDouble(),
                    host.medium.live
                        .single()
                        .x,
                    0.01,
                    "radio $radio: the wave's start",
                )
                onNodeWithTag("row").performTouchInput { up() }
                mainClock.advanceTimeBy(200)
            }
        }
        assertEquals(true, checked, "a press on «Connect automatically» checks the box")
        assertEquals(1, band, "a press on «5 GHz» selects it")
    }

    /** The rows draw where the screens drew them: the pages' boxes of 52 and 24, the labels 38 and 36 in. */
    @Test
    fun `the control and the label stand where the pages set them, at density 1 and 2`() {
        for (d in listOf(1f, 2f)) {
            scene(d, content = {
                Column {
                    FieldSwitchRow("Wi-Fi", true, {}, Modifier.width(358.dp).height(55.dp))
                    FieldCheckboxRow("Connect automatically", false, {}, Modifier.padding(start = 16.dp).width(300.dp))
                }
            }) { host ->
                // The switch's box of 52 ends the row, its target of 48 centred in it, the track of 44 in that.
                assertEquals(358.0 - 48.0, host.track().x, 0.01, "density $d: the track's start")
                assertEquals((55.0 - 22.0) / 2, host.track().y, 0.5, "density $d: the track centred in 55")
                // The checkbox's form of 20 centred on the row's first 24 dp.
                assertEquals(16.0 + 2.0, host.form().x, 0.01, "density $d: the form's start")
                assertEquals(55.0 + 14.0, host.form().y, 0.01, "density $d: the form centred in 48")
                val label =
                    onNodeWithText("Connect automatically", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertEquals(16f + 38f, label.left / d, 0.01f, "density $d: the option's label 38 in")
                val wifi = onNodeWithText("Wi-Fi", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertEquals(0f, wifi.left / d, 0.01f, "density $d: the switch row's label at its start")
            }
        }
        scene(content = { FieldRadioRow("5 GHz", false, {}, Modifier.width(140.dp)) }) { host ->
            assertEquals(2.0, host.form().x, 0.01, "the radio's form centred on the first 24 dp")
            val label = onNodeWithText("5 GHz", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals(36f, label.left, 0.01f, "the choice's label 36 in")
        }
    }

    @Test
    fun `a long label ends before the switch's box and its gap`() =
        scene(content = {
            FieldSwitchRow(
                "Share the connection with every device in the house and the garden",
                true,
                {},
                Modifier.width(300.dp).testTag("row"),
            )
        }) { host ->
            val word =
                onNodeWithText("Share the connection", substring = true, useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .boundsInRoot
            assertTrue(word.right <= 300f - 52f - 16f + 0.5f, "the label ends at ${word.right}")
            assertEquals(300.0 - 48.0, host.track().x, 0.01, "the switch keeps its box")
        }

    @Test
    fun `the keyboard stops on the row, rings it, and Space and Enter turn it`() {
        var on by mutableStateOf(false)
        var focus = Color.Unspecified
        // The light theme: its ring is the accent, which neither the label nor the switch that is off draws.
        scene(mode = FieldMode.Light, content = {
            focus = FieldTheme.colors.focus
            FieldSwitchRow(
                "Bluetooth",
                on,
                { on = it },
                Modifier
                    .padding(20.dp)
                    .width(300.dp)
                    .height(56.dp)
                    .testTag("row"),
            )
        }) {
            fun ringPixels(inside: Boolean): Int {
                val px = onNodeWithTag("root").captureToImage().toPixelMap()
                var n = 0
                for (y in 0 until 120) {
                    for (x in 0 until 360) {
                        val inRow = x in 20 until 320 && y in 20 until 76
                        if (inRow != inside) continue
                        val c = px[x, y]
                        if (abs(c.red - focus.red) < 0.02f && abs(c.green - focus.green) < 0.02f &&
                            abs(c.blue - focus.blue) < 0.02f
                        ) {
                            n++
                        }
                    }
                }
                return n
            }
            assertEquals(0, ringPixels(inside = false), "no ring at rest")
            onRoot().performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("row").assertIsFocused()
            assertTrue(ringPixels(inside = false) > 300, "the ring round the row: ${ringPixels(false)} px")
            assertEquals(0, ringPixels(inside = true), "and none round the switch inside it")
            onNodeWithTag("row").performKeyInput { pressKey(Key.Spacebar) }
            mainClock.advanceTimeBy(100)
            assertEquals(true, on, "Space turns it")
            onNodeWithTag("row").performKeyInput { pressKey(Key.Enter) }
            mainClock.advanceTimeBy(100)
            assertEquals(false, on, "Enter turns it back")
        }
    }

    @Test
    fun `a reader meets one control named by its label, and turns it`() {
        var on by mutableStateOf(false)
        var checked by mutableStateOf(true)
        var selected by mutableStateOf(false)
        scene(content = {
            Column {
                FieldSwitchRow("Bluetooth", on, { on = it })
                FieldCheckboxRow("Connect automatically", checked, { checked = it })
                FieldRadioRow("5 GHz", selected, { selected = true })
            }
        }) {
            assertEquals(3, onAllNodes(isFocusable()).fetchSemanticsNodes().size, "one node per row, none inside")
            val cases =
                listOf(
                    Triple("Bluetooth", Role.Switch, { on }),
                    Triple("Connect automatically", Role.Checkbox, { !checked }),
                    Triple("5 GHz", Role.RadioButton, { selected }),
                )
            for ((label, role, turned) in cases) {
                val node = onNodeWithText(label)
                val config = node.fetchSemanticsNode().config
                assertEquals(role, config.getOrNull(SemanticsProperties.Role), label)
                assertEquals(listOf(label), config.getOrNull(SemanticsProperties.Text)?.map { it.text }, label)
                if (role == Role.RadioButton) {
                    assertEquals(false, config.getOrNull(SemanticsProperties.Selected), label)
                } else {
                    val expected = if (role == Role.Switch) ToggleableState.Off else ToggleableState.On
                    assertEquals(expected, config.getOrNull(SemanticsProperties.ToggleableState), label)
                }
                node.performSemanticsAction(SemanticsActions.OnClick)
                mainClock.advanceTimeBy(100)
                assertTrue(turned(), "the reader's action turns $label")
            }
            assertEquals(
                ToggleableState.On,
                onNodeWithText("Bluetooth").fetchSemanticsNode().config[SemanticsProperties.ToggleableState],
            )
        }
    }

    @Test
    fun `a disabled row neither acts nor takes the focus`() {
        var on by mutableStateOf(false)
        scene(content = {
            Column {
                FieldSwitchRow("Airplane mode", on, { on = it }, Modifier.width(300.dp).testTag("off"), enabled = false)
                FieldSwitchRow("Bluetooth", false, {}, Modifier.width(300.dp).testTag("next"))
            }
        }) { host ->
            onNodeWithTag("off").assertIsNotEnabled()
            onNodeWithTag("off").performTouchInput { click(Offset(40f, 24f)) }
            mainClock.advanceTimeBy(200)
            assertEquals(false, on, "a press on a disabled row does nothing")
            assertTrue(host.medium.live.isEmpty(), "and sends nothing to the medium")
            onRoot().performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("next").assertIsFocused()
        }
    }
}
