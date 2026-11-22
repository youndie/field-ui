package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-33: the line turns accent when content scrolls under the bar; the title is a heading; the buttons are the app's. */
@OptIn(ExperimentalTestApi::class)
class FieldTopAppBarBehaviourTest {
    /** The accent line's alpha at 0, 140 and 320 ms after [scrolled] turns true; 0 when it is not drawn. */
    private fun fade(reduced: Boolean): List<Double> {
        val out = ArrayList<Double>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var scrolled by mutableStateOf(false)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldTopAppBar("Devices", Modifier.width(390.dp), scrolled = scrolled)
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            fun accent() = host.registered.singleOrNull { it.k == "a" }?.al ?: 0.0
            out += accent()
            scrolled = true
            for (t in listOf(16L, 140L, 180L)) {
                mainClock.advanceTimeBy(t)
                out += accent()
            }
        }
        return out
    }

    @Test
    fun `the line turns accent over field morph, and at once under reduced motion`() {
        val (rest, _, mid, end) = fade(reduced = false)
        assertEquals(0.0, rest)
        assertTrue(mid in 0.2..0.8, "mid-way at 156 ms: $mid")
        assertEquals(1.0, end, 1e-6)
        val r = fade(reduced = true)
        assertEquals(1.0, r[2], 1e-6, "under reduced motion the line is accent when the moving one is mid-way")
    }

    @Test
    fun `the title is a heading, a long one stays on one line, and the buttons are clicked`() =
        runComposeUiTest {
            var back = 0
            setContent {
                FieldTheme {
                    FieldTopAppBar(
                        "A title much too long to fit in the bar beside its buttons at this width",
                        Modifier.width(320.dp).testTag("bar"),
                        navigationIcon = { FieldIconButton(FieldIcons.ArrowBack, "Back", { back++ }) },
                        actions = { FieldIconButton(FieldIcons.MoreVert, "More", {}) },
                    )
                }
            }
            onNodeWithTag("bar").assertHeightIsEqualTo(56.dp)
            assertEquals(
                1,
                onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes().size,
            )
            onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertHeightIsEqualTo(28.dp)
            onNodeWithContentDescription("Back").performClick()
            assertEquals(1, back)
        }

    @Test
    fun `the large bar is 112 tall`() =
        runComposeUiTest {
            setContent { FieldTheme { FieldTopAppBar("Devices", Modifier.width(390.dp).testTag("bar"), large = true) } }
            onNodeWithTag("bar").assertHeightIsEqualTo(112.dp)
        }

    @Test
    fun `the title starts 56 dp in after a navigation button, 16 without`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    androidx.compose.foundation.layout.Column(Modifier.size(400.dp, 200.dp)) {
                        FieldTopAppBar(
                            "Devices",
                            navigationIcon = { FieldIconButton(FieldIcons.Menu, "Menu", {}) },
                        )
                        FieldTopAppBar("Settings")
                    }
                }
            }
            val withNav = onNode(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit) and hasText("Devices"))
            val without =
                onNode(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit) and hasText("Settings"))
            assertEquals(56f, withNav.fetchSemanticsNode().positionInRoot.x, "after a navigation button (B-65)")
            assertEquals(16f, without.fetchSemanticsNode().positionInRoot.x, "without one")
        }

    /**
     * B-89 F-app-bars-01: the top bar's buttons stand on the bar's surface as the bottom bar's do: a mouse tints the
     * button, and the keyboard's ring stands on its shape's edge, not 3 dp outside a shape the bar does not draw.
     */
    @Test
    fun `the bar's buttons are tinted under a mouse and ringed on their edge`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    FieldTheme(breathe = false) {
                        FieldHost(Modifier.size(390.dp, 120.dp).testTag("screen")) {
                            Box(Modifier.size(390.dp, 120.dp).background(FieldTheme.colors.ground)) {
                                FieldTopAppBar(
                                    "Devices",
                                    Modifier.offset(0.dp, 32.dp).width(390.dp),
                                    navigationIcon = { FieldIconButton(FieldIcons.Menu, "Menu", {}) },
                                    actions = { FieldIconButton(FieldIcons.Search, "Search", {}) },
                                )
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            val rest = onNodeWithTag("screen").captureToImage().toPixelMap()
            for (name in listOf("Menu", "Search")) {
                val button = onNodeWithContentDescription(name)
                val b = button.fetchSemanticsNode().boundsInRoot

                /** Pixels of the column [x] over the button's middle 30 dp that differ from rest. */
                fun changed(x: Int): Int {
                    val now = onNodeWithTag("screen").captureToImage().toPixelMap()
                    return (b.center.y.toInt() - 15..b.center.y.toInt() + 15).count { now[x, it] != rest[x, it] }
                }
                button.performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(200)
                val inside = b.left.toInt() + 12
                assertTrue(changed(inside) >= 20, "$name under a mouse is tinted: ${changed(inside)} px of 31 changed")
                button.performMouseInput { moveTo(Offset(-100f, -100f)) }
                mainClock.advanceTimeBy(200)
                button.requestFocus()
                mainClock.advanceTimeBy(200)
                val edge = b.left.toInt() + 2
                val outside = b.left.toInt() - 2
                assertTrue(changed(edge) >= 20, "$name's ring on the shape's edge: ${changed(edge)} px of 31 changed")
                assertEquals(0, changed(outside), "nothing drawn outside $name's target")
            }
        }

    /**
     * B-89 F-app-bars-02: at font scale 2 the large title's line is 80, and the bar grows to keep it whole above its
     * line, 10 below it as at scale 1, instead of letting it run 30 dp past its bottom.
     */
    @Test
    fun `at font scale 2 the large bar grows to hold its title`() =
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                    FieldTheme {
                        FieldTopAppBar("Devices", Modifier.width(390.dp).testTag("bar"), large = true)
                    }
                }
            }
            val bar = onNodeWithTag("bar").fetchSemanticsNode().boundsInRoot
            val title =
                onNode(
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
                ).fetchSemanticsNode().boundsInRoot
            assertTrue(title.height > 40f, "the title's line grows with the font scale: ${title.height}")
            assertEquals(62f, title.top - bar.top, "the title stands 62 from the bar's top")
            assertEquals(10f, bar.bottom - title.bottom, "and 10 above its bottom, its line under the title")
        }
}
