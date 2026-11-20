package io.github.youndie.field.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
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
                            FieldBadgedBox({ FieldBadge("1280", compact = true) }, Modifier.testTag("bell")) {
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
}
