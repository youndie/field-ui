package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldStrings
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-107, the designer's 40 (a): the top app bar, the bottom app bar and the toolbar put the actions that do not fit
 * into an overflow menu, so that at 260 dp no title or action is squeezed to nothing (B-89 F-app-bars-03).
 */
@OptIn(ExperimentalTestApi::class)
class FieldBarOverflowTest {
    private val more = FieldStrings().moreOptions
    private val icons =
        listOf(
            FieldIcons.Search,
            FieldIcons.Edit,
            FieldIcons.Delete,
            FieldIcons.Tune,
            FieldIcons.Person,
            FieldIcons.Home,
            FieldIcons.Add,
        )

    private fun actions(
        prefix: String,
        n: Int,
        acted: MutableList<String> = mutableListOf(),
        always: Set<Int> = emptySet(),
    ): List<FieldBarAction> =
        (0 until n).map { i ->
            FieldBarAction(icons[i], "$prefix$i", { acted += "$prefix$i" }, alwaysShown = i in always)
        }

    @Test
    fun `the actions that do not fit go into the menu from the end, the always shown kept`() {
        assertEquals(List(3) { false }, barOverflow(List(3) { false }, 3), "all fit: no menu")
        assertEquals(listOf(false, true, true, true), barOverflow(List(4) { false }, 2), "one slot is the menu's")
        assertEquals(
            listOf(false, true, true, false),
            barOverflow(listOf(false, false, false, true), 3),
            "an action always shown keeps its slot, the others go from the end",
        )
        assertEquals(List(3) { true }, barOverflow(List(3) { false }, 0), "no room: all in the menu")
        assertEquals(
            listOf(true, false, false),
            barOverflow(listOf(false, true, true), 1),
            "always shown even past the room",
        )
    }

    @Test
    fun `at 260 dp the bars keep their title and every action they show whole, the rest in the menu`() =
        runComposeUiTest {
            val acted = mutableListOf<String>()
            setContent {
                FieldTheme {
                    FieldHost(Modifier.width(260.dp)) {
                        Column(Modifier.width(260.dp)) {
                            FieldTopAppBar(
                                "A long title of the screen",
                                actions("T", 5, acted),
                                Modifier.testTag("top"),
                                navigationIcon = { FieldIconButton(FieldIcons.ArrowBack, "Back", {}) },
                            )
                            FieldBottomAppBar(
                                actions("B", 6, acted),
                                Modifier.testTag("bottom"),
                                fabIcon = FieldIcons.Add,
                                fabContentDescription = "Create",
                            )
                            FieldToolbar(actions("K", 7, acted), Modifier.testTag("toolbar"))
                        }
                    }
                }
            }
            waitForIdle()

            fun bounds(label: String): Rect? =
                onAllNodesWithContentDescription(label).fetchSemanticsNodes().singleOrNull()?.boundsInRoot

            val title =
                onNodeWithText("A long title of the screen", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(title.width >= 48f, "the title keeps its room: ${title.width}")
            for ((bar, n) in listOf("T" to 5, "B" to 6, "K" to 7)) {
                val shown = (0 until n).mapNotNull { i -> bounds("$bar$i")?.let { i to it } }
                assertTrue(
                    shown.isNotEmpty() && shown.size < n,
                    "$bar: some actions stand, some are in the menu: $shown",
                )
                assertEquals((0 until shown.size).toList(), shown.map { it.first }, "$bar: the last go into the menu")
                for ((i, b) in shown) assertEquals(48f, b.width, "$bar$i stands whole, 48 wide")
            }
            val fab = assertNotNull(bounds("Create"), "the FAB stands")
            for (i in 0 until 6) {
                val b = bounds("B$i") ?: continue
                assertTrue(b.right <= fab.left, "B$i stands clear of the FAB: $b against $fab")
            }
            val toolbar = onNodeWithTag("toolbar").fetchSemanticsNode().boundsInRoot
            assertTrue(toolbar.right <= 260f, "the toolbar stays inside its 260: $toolbar")
            assertEquals(3, onAllNodesWithContentDescription(more).fetchSemanticsNodes().size, "each bar has its menu")

            // The top bar's menu lists the actions that did not fit, in their order, and one of them acts.
            onAllNodesWithContentDescription(more)
                .fetchSemanticsNodes()
                .minBy { it.boundsInRoot.top }
                .let { top -> onNode(SemanticsMatcher("the top bar's more") { it.id == top.id }).performClick() }
            waitForIdle()
            val firstHidden = (0 until 5).first { bounds("T$it") == null }
            val listed = (firstHidden until 5).map { onNodeWithText("T$it").fetchSemanticsNode().boundsInRoot.top }
            assertEquals(listed.sorted(), listed, "the menu lists them in their order")
            onNodeWithText("T4").performClick()
            waitForIdle()
            assertEquals(listOf("T4"), acted, "the menu's item acts")
            onNodeWithText("T4").assertDoesNotExist()
        }

    @Test
    fun `at the design's 390 dp the sample's three actions stand without a menu`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    FieldHost(Modifier.width(390.dp)) {
                        Column(Modifier.width(390.dp)) {
                            FieldTopAppBar(
                                "Inbox",
                                actions("T", 3),
                                navigationIcon = { FieldIconButton(FieldIcons.ArrowBack, "Back", {}) },
                            )
                            FieldBottomAppBar(actions("B", 4), fabIcon = FieldIcons.Add)
                            FieldToolbar(actions("K", 3))
                        }
                    }
                }
            }
            waitForIdle()
            onNodeWithContentDescription(more).assertDoesNotExist()
            for (label in listOf("T0", "T2", "B3", "K2")) onNodeWithContentDescription(label).assertExists()
        }
}
