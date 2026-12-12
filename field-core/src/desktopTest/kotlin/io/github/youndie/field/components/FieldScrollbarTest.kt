package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-46: the scrollbar's thumb at rest, hovered and grabbed, as the Navigation page draws them in a row. */
@OptIn(ExperimentalTestApi::class)
class FieldScrollbarTest {
    @Test
    fun `the three thumbs match the Navigation page in both themes`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                DesignParity.compare("FieldScrollbar_Row_$mode") {
                    FieldTheme(mode) {
                        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                            // The page's three thumbs, 110 tall from 28 down, at 18, 78 and 140.
                            ScrollbarThumb(false, false, Modifier.offset(18.dp, 28.dp), 110.dp)
                            ScrollbarThumb(true, false, Modifier.offset(78.dp, 28.dp), 110.dp)
                            ScrollbarThumb(false, true, Modifier.offset(140.dp, 28.dp), 110.dp)
                        }
                    }
                }
            }
        results.forEach { println("bar $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /** Pixels apart, measured 2026-11-20: the page's mouse cursor beside the hovered thumb (93 px); the thumbs are the page's. */
        val KNOWN = mapOf("FieldScrollbar_Row_Dark" to 93, "FieldScrollbar_Row_Light" to 93)
    }
}
