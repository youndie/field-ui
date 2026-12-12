package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-23: the snackbar with and without an action against the Communication page, in both themes. */
class FieldSnackbarTest {
    @Test
    fun `both states match the Communication page in both themes`() {
        val results =
            listOf("Message", "Action").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldSnackbar_${state}_$mode") {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                FieldSnackbar(
                                    "Устройство забыто",
                                    Modifier.offset(8.dp, 8.dp).width(480.dp),
                                    actionLabel = if (state == "Action") "Вернуть" else null,
                                    onAction = {},
                                )
                            }
                        }
                    }
                }
            }
        results.forEach { println("snackbar $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; the message alone is 0 px. With the action (176–224 px, each under 65
         * levels): «Вернуть» right-aligned 16 dp from the end stands at a fractional x on the page, which Chrome keeps
         * and Compose rounds to the pixel, so its glyphs anti-alias apart.
         */
        val KNOWN =
            mapOf(
                "FieldSnackbar_Action_Dark" to 176,
                "FieldSnackbar_Action_Light" to 224,
            )
    }
}
