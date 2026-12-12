package io.github.youndie.field

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.type.fieldFontFamily
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-04: the parity floor — what is left between Chrome and Compose when both draw the same thing with nothing
 * of the kit in between (cmp-ui-parity §3). Every later parity number is read against these. Measured once
 * and held here, so a change of either renderer that moves the floor shows up as a failure, not as a
 * component that got worse.
 */
class ParityFloorTest {
    private val roles = listOf("Display", "Headline", "Title", "Body", "Label", "Tab", "Section")

    @Test
    fun `text in each type role, Chrome against Compose`() {
        val results =
            roles.map { role ->
                val stem = "Text_${role}_Dark"
                val r = DesignParity.reference(stem)
                val size = r["size"]!!.jsonPrimitive.int
                val line = r["line"]!!.jsonPrimitive.int
                val weight = r["weight"]!!.jsonPrimitive.int
                val tracking = r["tracking"]!!.jsonPrimitive.double
                val caps = r["caps"]!!.jsonPrimitive.boolean
                val text = r["text"]!!.jsonPrimitive.content
                DesignParity.compare(stem) {
                    Box(Modifier.fillMaxSize().background(DesignParity.hex(r["ground"]!!.jsonPrimitive.content))) {
                        BasicText(
                            if (caps) text.uppercase() else text,
                            Modifier.offset(10.dp, 4.dp),
                            style =
                                TextStyle(
                                    color = DesignParity.hex(r["ink"]!!.jsonPrimitive.content),
                                    fontFamily = fieldFontFamily(),
                                    fontWeight = FontWeight(weight),
                                    fontSize = size.sp,
                                    lineHeight = line.sp,
                                    letterSpacing = tracking.em,
                                    lineHeightStyle =
                                        LineHeightStyle(
                                            LineHeightStyle.Alignment.Center,
                                            LineHeightStyle.Trim.None,
                                        ),
                                ),
                        )
                    }
                }
            }
        results.forEach { println("floor $it") }
        for (r in results) {
            assertTrue(
                r.pixels <= (TEXT_FLOOR[r.stem] ?: 0) + HostAllowance.pixels(r.stem),
                "$r over its floor ${TEXT_FLOOR[r.stem] ?: 0} px",
            )
        }
    }

    @Test
    fun `text in each type role through the theme's styles matches Chrome to the pixel`() {
        val tokens =
            listOf(
                FieldTokens.Type.Display,
                FieldTokens.Type.Headline,
                FieldTokens.Type.Title,
                FieldTokens.Type.Body,
                FieldTokens.Type.Label,
                FieldTokens.Type.Tab,
                FieldTokens.Type.Section,
            )
        val results =
            roles.zip(tokens).map { (role, token) ->
                val stem = "Text_${role}_Dark"
                val r = DesignParity.reference(stem)
                val caps = r["caps"]!!.jsonPrimitive.boolean
                val text = r["text"]!!.jsonPrimitive.content
                DesignParity.compare(stem) {
                    Box(Modifier.fillMaxSize().background(DesignParity.hex(r["ground"]!!.jsonPrimitive.content))) {
                        BasicText(
                            if (caps) text.uppercase() else text,
                            Modifier.offset(10.dp, 4.dp),
                            style =
                                style(token, fieldFontFamily(), Density(1f))
                                    .copy(color = DesignParity.hex(r["ink"]!!.jsonPrimitive.content)),
                        )
                    }
                }
            }
        results.forEach { println("theme $it") }
        for (r in results) {
            assertTrue(
                r.pixels <= HostAllowance.pixels(r.stem),
                "$r: through the theme every role is Chrome's to the pixel",
            )
        }
    }

    @Test
    fun `the block of the static sheets, Chrome against Compose`() {
        val results =
            listOf("Whole", "Half").flatMap { name ->
                listOf("Dark", "Light").map { theme ->
                    val stem = "Box_Block${name}_$theme"
                    val r = DesignParity.reference(stem)
                    val left = r["left"]!!.jsonPrimitive.double.toFloat()
                    val top = r["top"]!!.jsonPrimitive.double.toFloat()
                    val bw = r["bw"]!!.jsonPrimitive.int.toFloat()
                    val bh = r["bh"]!!.jsonPrimitive.int.toFloat()
                    val line = DesignParity.hex(r["line"]!!.jsonPrimitive.content)
                    val surf = DesignParity.hex(r["surf"]!!.jsonPrimitive.content)
                    DesignParity.compare(stem) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    DesignParity.hex(r["ground"]!!.jsonPrimitive.content),
                                ).drawBehind {
                                    // As the engine's `layer` draws a block: the edge shape, then the fill inset by edge.width.
                                    drawRoundRect(line, Offset(left, top), Size(bw, bh), CornerRadius(2f))
                                    drawRoundRect(
                                        surf,
                                        Offset(left + 1.5f, top + 1.5f),
                                        Size(bw - 3f, bh - 3f),
                                        CornerRadius(0.5f),
                                    )
                                },
                        )
                    }
                }
            }
        results.forEach { println("floor $it") }
        for (r in results) assertTrue(r.pixels <= HostAllowance.pixels(r.stem), "$r: the block's floor is 0 px")
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-19 (research §1.11). Every role draws pixel for pixel as Chrome does
         * but `type.tab`, 13/20: Blink rounds the face's ascent and descent before it centres the line, so its
         * glyphs sit 1 px higher than Compose's, which centres the unrounded metrics. The kit's text helper
         * (B-08) answers that; this test holds the raw floor.
         */
        val TEXT_FLOOR = mapOf("Text_Tab_Dark" to 248)
    }
}
