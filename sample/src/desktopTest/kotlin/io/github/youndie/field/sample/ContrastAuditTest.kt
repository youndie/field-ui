package io.github.youndie.field.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.sample.screens.DesktopFormScreen
import io.github.youndie.field.sample.screens.DesktopListScreen
import io.github.youndie.field.sample.screens.DesktopSettingsScreen
import io.github.youndie.field.sample.screens.FormScreen
import io.github.youndie.field.sample.screens.ListScreen
import io.github.youndie.field.sample.screens.SettingsScreen
import io.github.youndie.field.theme.FieldAccent
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-48: the worst text contrast on the six demo screens, lit — the light sampled every 500 ms over its breath of 8 s,
 * a wave sent through the medium by a press at 2 s. Per text, its ground is the commonest colour of the largest family
 * of colours in its box (B-83: lit, the ground is a gradient) and its ink the pixel of its box farthest from that in
 * luminance; the pair's WCAG ratio is held at its least over time. Text
 * in a control that is not enabled is exempt (WCAG 1.4.3).
 */
@OptIn(ExperimentalTestApi::class)
class ContrastAuditTest {
    private class Pair(
        val screen: String,
        val text: String,
        val ratio: Double,
        val disabled: Boolean,
        /** The pair at its worst, ground and ink as RGB hex, and when: what a failure names. */
        val seen: String = "",
    )

    private fun SemanticsNode.walk(): Sequence<SemanticsNode> =
        sequenceOf(this) + children.asSequence().flatMap { it.walk() }

    private fun luminance(argb: Int): Double {
        fun ch(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(argb shr 16 and 0xFF) + 0.7152 * ch(argb shr 8 and 0xFF) + 0.0722 * ch(argb and 0xFF)
    }

    private fun ratio(
        a: Double,
        b: Double,
    ): Double = (max(a, b) + 0.05) / (min(a, b) + 0.05)

    private fun measure(
        name: String,
        mode: FieldMode,
        accent: FieldAccent,
        size: Size,
        lit: Boolean,
        content: @Composable () -> Unit,
    ): List<Pair> {
        val worst = HashMap<String, Pair>()
        runSkikoComposeUiTest(size, Density(1f)) {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(mode, accent) {
                    if (lit) {
                        // On the ground, under the host's light, as the sample lays its screens (B-83).
                        FieldHost(
                            Modifier.fillMaxSize().background(FieldTheme.colors.ground).testTag("screen"),
                        ) { Box(Modifier.fillMaxSize()) { content() } }
                    } else {
                        Box(Modifier.fillMaxSize().testTag("screen")) { OnGround { content() } }
                    }
                }
            }
            for (step in 0..16) {
                if (step ==
                    4
                ) {
                    onNodeWithTag("screen").performTouchInput { down(Offset(size.width / 2, size.height / 3)) }
                }
                if (step == 5) onNodeWithTag("screen").performTouchInput { up() }
                mainClock.advanceTimeBy(500)
                val map = onNodeWithTag("screen").captureToImage().toPixelMap()
                val nodes =
                    onAllNodes(
                        androidx.compose.ui.test
                            .isRoot(),
                    ).fetchSemanticsNodes().flatMap { it.walk().toList() }
                for (n in nodes) {
                    val texts = n.config.getOrNull(SemanticsProperties.Text) ?: continue
                    val text = texts.joinToString(" ") { it.text }
                    if (text.isBlank()) continue
                    val b = n.boundsInRoot
                    val x0 = b.left.toInt().coerceIn(0, map.width - 1)
                    val x1 = b.right.toInt().coerceIn(0, map.width)
                    val y0 = b.top.toInt().coerceIn(0, map.height - 1)
                    val y1 = b.bottom.toInt().coerceIn(0, map.height)
                    if (x1 - x0 < 2 || y1 - y0 < 2) continue
                    val counts = HashMap<Int, Int>()
                    for (y in y0 until y1) {
                        for (x in x0 until x1) {
                            val c = map[x, y]
                            val argb =
                                ((c.red * 255).toInt() shl 16) or ((c.green * 255).toInt() shl 8) or
                                    (c.blue * 255).toInt()
                            counts[argb] = (counts[argb] ?: 0) + 1
                        }
                    }
                    // The ground is the box's largest family of colours, 32 levels a channel, and its commonest
                    // colour: lit, the ground is a gradient of many colours, and the commonest single one was a flat
                    // selection bar under a tab's label, not the ground (B-83).
                    val family = { c: Int -> (c shr 5) and 0x070707 }
                    val families = counts.entries.groupBy { family(it.key) }
                    val widest = families.maxBy { (_, cs) -> cs.sumOf { it.value } }.value
                    val ground = widest.maxBy { it.value }.key
                    val lg = luminance(ground)
                    val ink = counts.keys.maxBy { kotlin.math.abs(luminance(it) - lg) }
                    val r = ratio(lg, luminance(ink))
                    val disabled = androidx.compose.ui.semantics.SemanticsProperties.Disabled in n.config
                    val key = "$text@${b.left.toInt()},${b.top.toInt()}"
                    val was = worst[key]
                    if (was == null || r < was.ratio) {
                        val seen = "ground #%06X ink #%06X at %d ms".format(ground, ink, step * 500)
                        worst[key] = Pair("$name $mode $accent", text, r, disabled, seen)
                    }
                }
            }
        }
        return worst.values.toList()
    }

    @Test
    fun `the worst text contrast on the lit demo screens`() {
        val phone = Size(390f, 844f)
        val desktop = Size(1280f, 800f)
        val screens: List<Triple<String, Size, @Composable () -> Unit>> =
            listOf(
                Triple("S1", phone, { SettingsScreen() }),
                Triple("S2", phone, { ListScreen() }),
                Triple("S3", phone, { FormScreen() }),
                Triple("D1", desktop, { DesktopSettingsScreen() }),
                Triple("D2", desktop, { DesktopListScreen() }),
                Triple("D3", desktop, { DesktopFormScreen() }),
            )
        // Every theme and every accent: the accent fill under the words differs per accent (B-64).
        val all =
            screens.flatMap { (n, s, c) ->
                FieldMode.entries.flatMap { m -> FieldAccent.entries.flatMap { a -> measure(n, m, a, s, true, c) } }
            }
        val flat =
            screens.flatMap { (n, s, c) ->
                FieldMode.entries.flatMap { m -> measure(n, m, FieldAccent.Cyan, s, false, c) }
            }
        for ((screen, pairs) in flat.groupBy { it.screen }) {
            val w = pairs.filter { !it.disabled }.minBy { it.ratio }
            println("contrast $screen unlit worst ${"%.2f".format(w.ratio)}:1 '${w.text}'")
        }
        for ((screen, pairs) in all.groupBy { it.screen }) {
            val shown = pairs.filter { !it.disabled }.sortedBy { it.ratio }
            val w = shown.first()
            println(
                "contrast $screen worst ${"%.2f".format(
                    w.ratio,
                )}:1 '${w.text}'; next ${shown.drop(
                    1,
                ).take(3).joinToString { "'${it.text}' ${"%.2f".format(it.ratio)}" }}",
            )
        }
        val under = all.filter { !it.disabled && it.ratio < 4.5 }
        under.sortedBy { it.ratio }.forEach {
            println(
                "contrast under ${it.screen} '${it.text}' ${"%.2f".format(it.ratio)}",
            )
        }
        // No exemption: the muted labels on a selected card's accent fill (4.35:1 in the light theme) are the text
        // colour since the owner's answer to B-58 #28 (tokens.json `color.rules.onAccentFill`, B-64).
        assertTrue(
            under.isEmpty(),
            under.joinToString { "${it.screen} '${it.text}' ${"%.2f".format(it.ratio)} (${it.seen})" },
        )
    }
}
