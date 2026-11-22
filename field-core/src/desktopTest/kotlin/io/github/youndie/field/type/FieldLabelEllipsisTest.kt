package io.github.youndie.field.type

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldChip
import io.github.youndie.field.components.FieldSegmented
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-94: an ellipsized label is not centred by its line width, which leaves out the ellipsis; it starts at its box
 * and ends inside it. Read from the pixels drawn, at densities 1 and 2.
 */
@OptIn(ExperimentalTestApi::class)
class FieldLabelEllipsisTest {
    private val long = "Notifications and alerts"

    /** The first and last columns of [image] within [rows] and [columns] that differ from [ground]. */
    private fun ink(
        image: PixelMap,
        rows: IntRange = 0 until image.height,
        columns: IntRange = 0 until image.width,
        ground: Color = image[0, 0],
    ): IntRange {
        var first = Int.MAX_VALUE
        var last = -1
        for (y in rows) {
            for (x in columns) {
                val p = image[x, y]
                if (abs(p.red - ground.red) + abs(p.green - ground.green) + abs(p.blue - ground.blue) > 0.06f) {
                    first = minOf(first, x)
                    last = maxOf(last, x)
                }
            }
        }
        return first..last
    }

    @Test
    fun `an ellipsized label draws from its box's start to inside its end, at every width`() {
        // In groups that fit the test's window at density 2.
        for ((d, widths) in listOf(1f, 2f).flatMap { d -> (100..140 step 2).chunked(7).map { d to it } }) {
            runComposeUiTest {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(d)) {
                        FieldTheme {
                            Column(Modifier.background(FieldTheme.colors.ground)) {
                                for (w in widths) {
                                    // The label's box stands 20 dp in, in a strip 40 dp wider.
                                    Box(Modifier.testTag("w$w").width((w + 40).dp).padding(20.dp, 2.dp)) {
                                        val style = FieldTheme.typography.label.copy(color = FieldTheme.colors.text)
                                        FieldLabel(long, style, Modifier.width(w.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                for (w in widths) {
                    val ink = ink(onNodeWithTag("w$w").captureToImage().toPixelMap())
                    val box = (20 * d).toInt() until ((20 + w) * d).toInt()
                    assertTrue(
                        ink.last in box,
                        "density $d, $w dp: the ellipsis ends at ${ink.last}, the box at ${box.last}",
                    )
                    assertTrue(
                        ink.first - box.first <= 2 * d,
                        "density $d, $w dp: the word starts at ${ink.first}, the box at ${box.first}",
                    )
                }
            }
        }
    }

    @Test
    fun `a long label in a centred chip and in a tab stays inside its box`() {
        for (d in listOf(1f, 2f)) {
            runComposeUiTest {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(d)) {
                        FieldTheme {
                            Column(Modifier.background(FieldTheme.colors.ground)) {
                                Box(Modifier.testTag("chip")) { FieldChip(false, {}, long, Modifier.width(140.dp)) }
                                Box(Modifier.testTag("tabs")) {
                                    val labels = listOf(long, "Account settings", "Privacy")
                                    FieldSegmented(labels, 2, {}, Modifier.width(320.dp))
                                }
                            }
                        }
                    }
                }

                fun px(dp: Float) = (dp * d).toInt()
                // The chip's label box: its 140 dp less 12 dp of padding each side; read against its fill in the 34 dp
                // chip's middle (its touch target is 48 tall), clear of its edge, which the medium moves.
                val chip = onNodeWithTag("chip").captureToImage().toPixelMap()
                val chipInk =
                    ink(chip, px(12f) until px(36f), px(4f) until px(140f - 6f), chip[px(6f), px(24f)])
                val chipBox = px(12f) until px(140f - 12f)
                assertTrue(
                    chipInk.last in chipBox,
                    "density $d, chip: the ellipsis ends at ${chipInk.last}, the box at ${chipBox.last}",
                )
                // The first tab's label box: its cell less 8 dp each side, in the label's 20 dp line from 9 dp down.
                val roleTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                val tab = onAllNodes(roleTab)[0].getBoundsInRoot()
                val tabs = onNodeWithTag("tabs").captureToImage().toPixelMap()
                val line = px(9f) until px(29f)
                val tabInk =
                    ink(
                        tabs,
                        line,
                        px(tab.left.value) until px(tab.right.value - 2),
                        tabs[px(tab.left.value + 2), px(9f)],
                    )
                val tabBox = px(tab.left.value + 8) until px(tab.right.value - 8)
                assertTrue(
                    tabInk.last in tabBox,
                    "density $d, tab: the ellipsis ends at ${tabInk.last}, the box at ${tabBox.last}",
                )
            }
        }
    }
}
