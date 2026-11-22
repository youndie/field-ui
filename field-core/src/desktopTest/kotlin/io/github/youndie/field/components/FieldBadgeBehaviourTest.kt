package io.github.youndie.field.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-21: a badge is at least 20 wide and grows with its number, a dot is 10, neither lights, and a badged icon keeps its size. */
@OptIn(ExperimentalTestApi::class)
class FieldBadgeBehaviourTest {
    @Test
    fun `sizes, the number said, no light, and the icon keeps its size under its badge`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(300.dp, 100.dp)) {
                        state = LocalFieldHost.current
                        Row {
                            FieldBadge("3", Modifier.testTag("one"))
                            FieldBadge("1280", Modifier.testTag("many"))
                            FieldBadge(modifier = Modifier.testTag("dot"))
                            FieldBadgedBox({ FieldBadge("999", compact = true) }, Modifier.testTag("bell")) {
                                FieldIcon(FieldIcons.Notifications, "Bell")
                            }
                        }
                    }
                }
            }
            onNodeWithTag("one").assertWidthIsEqualTo(20.dp)
            onNodeWithTag("one").assertHeightIsEqualTo(20.dp)
            onNodeWithTag("dot").assertWidthIsEqualTo(10.dp)
            onNodeWithTag("bell").assertWidthIsEqualTo(24.dp)
            onNodeWithTag("bell").assertHeightIsEqualTo(24.dp)
            onNodeWithContentDescription("1280").assertHeightIsEqualTo(20.dp)
            val host = assertNotNull(state)
            val many = host.registered.filter { it.k == "a" && it.h == 20.0 }.maxBy { it.w }
            assertTrue(many.w >= 36, "four figures grow it: ${many.w}")
            assertEquals(1, host.registered.count { it.k == "a" && it.h == 16.0 }, "the compact one is 16 tall")
            assertTrue(host.registered.all { it.e == null }, "static: no badge is a light source")
        }

    /**
     * B-89 F-badge-01: on an icon, the page's «3» has its end 10 dp past the icon's and its top 6 above; a longer
     * number keeps that badge's start, 10 dp inside the icon's end, and grows away from the icon. Grown from its end,
     * the compact «999+» stood over the whole 24 dp bell.
     */
    @Test
    fun `a longer number on an icon grows away from the icon, not over it`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(300.dp, 100.dp)) {
                        Row(Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                            for (n in listOf("3", "99", "999+")) {
                                FieldBadgedBox({ FieldBadge(n, compact = true) }) {
                                    FieldIcon(FieldIcons.Notifications, "bell $n", Modifier.testTag("bell $n"))
                                }
                            }
                        }
                    }
                }
            }
            for (n in listOf("3", "99", "999+")) {
                val bell = onNodeWithTag("bell $n").getBoundsInRoot()
                val badge = onNodeWithContentDescription(n).getBoundsInRoot()
                assertNear(bell.top - 6.dp, badge.top, "$n: the badge's top 6 above the icon's")
                if (n == "3") {
                    assertNear(bell.right + 10.dp, badge.right, "the page's «3»: its end 10 past the icon's")
                } else {
                    assertTrue(
                        badge.right - badge.left > 20.dp,
                        "$n is wider than the «3»: ${badge.right - badge.left}",
                    )
                    assertNear(bell.right - 10.dp, badge.left, "$n: its start 10 inside the icon's end, as the «3»'s")
                }
            }
        }

    /** B-89 F-badge-02: a blank number is the dot, 10 across, not a 20 dp disc with nothing in it. */
    @Test
    fun `a blank number is the dot`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(200.dp, 100.dp)) {
                        Row {
                            FieldBadge("", Modifier.testTag("empty"))
                            FieldBadge(" ", Modifier.testTag("blank"))
                        }
                    }
                }
            }
            for (tag in listOf("empty", "blank")) {
                onNodeWithTag(tag).assertWidthIsEqualTo(10.dp)
                onNodeWithTag(tag).assertHeightIsEqualTo(10.dp)
            }
        }

    private fun assertNear(
        expected: Dp,
        actual: Dp,
        what: String,
    ) = assertTrue(kotlin.math.abs((expected - actual).value) <= 0.5f, "$what: expected $expected, was $actual")
}
