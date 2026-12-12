package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-21: the badge as a number, a dot and on an icon, against the Communication page in both themes. */
class FieldBadgeTest {
    @Test
    fun `every state matches the Communication page in both themes`() {
        val results =
            listOf("Number", "Dot", "OnIcon").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldBadge_${state}_$mode") {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                when (state) {
                                    "Number" -> {
                                        FieldBadge("12", Modifier.offset(8.dp, 8.dp))
                                    }

                                    "Dot" -> {
                                        FieldBadge(modifier = Modifier.offset(8.dp, 8.dp))
                                    }

                                    else -> {
                                        FieldBadgedBox(
                                            { FieldBadge("3", compact = true) },
                                            Modifier.offset(8.dp, 14.dp),
                                        ) {
                                            FieldIcon(FieldIcons.Notifications, "Notifications")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("badge $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20, the number re-measured 2026-11-21 against the page of that day (B-55):
         *
         * - the number (51 px): the page's capsule is now as wide as its number, 6 + figures + 6 (components.json
         *   `badge`), the kit's width; what is left is the capsule's rim, which the page traces as a polyline;
         * - the dot (6 px): the circle's rim, traced on the page as a polyline (research §1.13);
         * - on the bell (73–74 px): the «3» at 11 dp and the rim of the compact capsule, both anti-aliasing.
         */
        val KNOWN =
            mapOf(
                "FieldBadge_Number_Dark" to 51,
                "FieldBadge_Number_Light" to 51,
                "FieldBadge_Dot_Dark" to 6,
                "FieldBadge_Dot_Light" to 6,
                "FieldBadge_OnIcon_Dark" to 74,
                "FieldBadge_OnIcon_Light" to 73,
            )
    }
}
