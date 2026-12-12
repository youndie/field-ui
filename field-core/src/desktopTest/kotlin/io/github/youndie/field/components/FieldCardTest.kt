package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.engine.SwipeRow
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTypeRole
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-25: the card and the panel in every state the Containment page draws, in both themes. */
class FieldCardTest {
    private val states =
        listOf(
            "Rest",
            "Hover",
            "Selected",
            "PanelJoined",
            "PanelTearing",
            "PanelSeparated",
            "Dragged",
            "Focus",
            "Disabled",
        )

    @Composable
    private fun Rows(vararg names: String): @Composable androidx.compose.foundation.layout.BoxScope.(Int) -> Unit =
        { i -> BasicText(names[i], style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text)) }

    @Composable
    private fun Cell(state: String) {
        val focus = remember { FocusRequester() }
        if (state == "Focus") LaunchedEffect(Unit) { focus.requestFocus() }
        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
            when (state) {
                "PanelJoined", "PanelTearing", "PanelSeparated" -> {
                    // The page's tearing neck stands under a finger 187 dp in; its bridge is centred at 183.
                    val apart = mapOf("PanelJoined" to null, "PanelTearing" to 0.5, "PanelSeparated" to 1.0)[state]
                    PanelLayout(
                        listOf(SwipeRow(), SwipeRow(apart = apart)),
                        183.0,
                        44.dp,
                        Modifier.offset(8.dp, 8.dp).width(300.dp),
                        row = Rows("Наушники", "Клавиатура"),
                    )
                }

                "Dragged" -> {
                    // A card of its own dragged 24 dp: lit fully, its gap 8 dp — 24 right of and 8 under where it rests.
                    PanelLayout(
                        listOf(SwipeRow(dx = 24.0)),
                        Double.NaN,
                        88.dp,
                        Modifier.offset(0.dp, 4.dp).width(300.dp),
                    ) { CardText(enabled = true) }
                }

                else -> {
                    FieldCard(
                        "Клавиатура",
                        Modifier.offset(8.dp, 8.dp).width(300.dp).focusRequester(focus),
                        subtitle = "Подключена",
                        onClick = {},
                        selected = state == "Selected",
                        enabled = state != "Disabled",
                    )
                }
            }
        }
    }

    /** A card's title and subtitle laid as [FieldCard] lays them, for a card that is a panel's only row. */
    @Composable
    private fun CardText(enabled: Boolean) {
        val colors = FieldTheme.colors
        val family = FieldTheme.typography.body.fontFamily!!
        val density = LocalDensity.current
        Column(Modifier.fillMaxSize().padding(vertical = 16.dp)) {
            BasicText(
                "Клавиатура",
                style =
                    style(
                        FieldTypeRole(18.0, 24.0, 500, false, 0.0),
                        family,
                        density,
                    ).copy(color = if (enabled) colors.text else colors.disabled),
            )
            Spacer(Modifier.height(8.dp))
            BasicText(
                "Подключена",
                style =
                    style(
                        FieldTypeRole(14.0, 20.0, 400, false, 0.0),
                        family,
                        density,
                    ).copy(
                        color =
                            when {
                                !enabled -> colors.disabled

                                // On a dragged or selected row's accent fill, the text colour (B-64).
                                FieldTheme.onAccentFill -> colors.text

                                else -> colors.muted
                            },
                    ),
            )
        }
    }

    @Test
    fun `every state matches the Containment page in both themes`() {
        val results =
            states.flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldCard_${state}_$mode") { FieldTheme(mode) { Cell(state) } }
                }
            }
        results.forEach { println("card $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; every other cell (rest, focus, separated) is 0 px:
         *
         * - hovered (78–92 px): the page draws a mouse cursor; the kit only changes the pointer (research D18);
         * - selected and dragged (2 px): two anti-aliased pixels of one glyph on the accent fill, as the filled button's;
         * - joined (1192 px): the page traces both rows' edges with a 3 dp band between them under the divider; the
         *   engine joins them without an edge (research §1.4 X3, D4);
         * - tearing (745–750 px): the page's traced union sets the rows' edges 0.17 dp off and flares the neck
         *   wider than the engine's fillets (§1.13), and draws the finger's dashed circle;
         * - disabled (770–1532 px): the engine's disabled block, research §1.4 X6, and the text in `color.disabled`.
         */
        val KNOWN =
            mapOf(
                "FieldCard_Hover_Dark" to 78,
                "FieldCard_Hover_Light" to 92,
                "FieldCard_Selected_Dark" to 2,
                "FieldCard_Selected_Light" to 2,
                "FieldCard_PanelJoined_Dark" to 1192,
                "FieldCard_PanelJoined_Light" to 1192,
                "FieldCard_PanelTearing_Dark" to 745,
                "FieldCard_PanelTearing_Light" to 750,
                "FieldCard_Dragged_Dark" to 2,
                "FieldCard_Dragged_Light" to 2,
                "FieldCard_Disabled_Dark" to 1532,
                "FieldCard_Disabled_Light" to 770,
            )
    }
}
