package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-31: the plain and the rich tooltip against the Containment page, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldTooltipTest {
    @Test
    fun `both kinds match the Containment page in both themes`() {
        val results =
            listOf("Plain", "Rich").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldTooltip_${state}_$mode") {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                if (state == "Plain") {
                                    // The page's box is 256 wide.
                                    FieldPlainTooltip(
                                        "Вернуть настройки по умолчанию",
                                        Modifier.offset(8.dp, 16.dp).width(256.dp),
                                    )
                                } else {
                                    FieldRichTooltip(
                                        "Сброс настроек",
                                        "Вернёт значения по умолчанию. Устройства останутся.",
                                        Modifier.offset(8.dp, 8.dp),
                                        action = "Понятно",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("tip $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        val KNOWN = mapOf<String, Int>()
    }
}
