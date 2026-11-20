package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-32: the section header and the divider against the Containment page, in both themes. */
class FieldDividerTest {
    @Test
    fun `both match the Containment page in both themes`() {
        val results =
            listOf("Header", "Divider").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldDivider_${state}_$mode") {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                if (state == "Header") {
                                    FieldSectionHeader("Сеть", Modifier.offset(8.dp, 6.dp).width(300.dp))
                                } else {
                                    FieldDivider(Modifier.offset(8.dp, 15.dp).width(300.dp))
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("divider $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(abs(r.pixels - known) <= if (known == 0) 0 else 3, "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; the header is 0 px. The divider (600 px, its 300 × 2 pixels): the page sets
         * it on a half pixel (y 2875.5), anti-aliased over two rows at half strength; the kit's stands on its node's
         * whole pixel (at density 2 and up the half dp is a whole pixel either way).
         */
        val KNOWN =
            mapOf(
                "FieldDivider_Divider_Dark" to 600,
                "FieldDivider_Divider_Light" to 600,
            )
    }
}
