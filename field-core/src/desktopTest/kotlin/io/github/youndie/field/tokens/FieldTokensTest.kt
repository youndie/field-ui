package io.github.youndie.field.tokens

import androidx.compose.ui.graphics.Color
import io.github.youndie.field.engine.FieldEngineConstants
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-07: a second reading of tokens.json, independent of `scripts/tokens.mjs`: the generated colours are the
 * file's, the colour page's contrast claims recompute from them, the derived colours follow their stated rules,
 * and the engine's constants are the tokens' where both name a value.
 */
class FieldTokensTest {
    private val design = File("../reference/design-system")
    private val tokens = Json.parseToJsonElement(File(design, "tokens.json").readText()).jsonObject

    private fun JsonObject.o(key: String): JsonObject = this[key]!!.jsonObject

    private fun JsonObject.d(key: String): Double = this[key]!!.jsonPrimitive.double

    private fun JsonObject.hex(): Color =
        Color(
            0xFF000000 or
                this["hex"]!!
                    .jsonPrimitive.content
                    .removePrefix("#")
                    .toLong(16),
        )

    private val themes = mapOf("dark" to FieldTokens.Dark, "light" to FieldTokens.Light)
    private val accents =
        mapOf(
            "cyan" to mapOf("dark" to FieldTokens.CyanDark, "light" to FieldTokens.CyanLight),
            "amber" to mapOf("dark" to FieldTokens.AmberDark, "light" to FieldTokens.AmberLight),
            "violet" to mapOf("dark" to FieldTokens.VioletDark, "light" to FieldTokens.VioletLight),
        )

    @Test
    fun `every colour of both themes and three accents is the file's`() {
        val color = tokens.o("color")
        for ((name, t) in themes) {
            val roles = color.o("themes").o(name)
            val generated =
                mapOf(
                    "ground" to t.ground,
                    "surface" to t.surface,
                    "line" to t.line,
                    "text" to t.text,
                    "muted" to t.muted,
                    "disabled" to t.disabled,
                    "divider" to t.divider,
                )
            assertEquals(roles.keys, generated.keys, "$name: roles")
            for ((role, c) in generated) assertEquals(roles.o(role).hex(), c, "$name.$role")
            val semantic = color.o("semantic")
            assertEquals(semantic.o("error").o(name).hex(), t.error, "$name.error")
            assertEquals(semantic.o("success").o(name).hex(), t.success, "$name.success")
            assertEquals(semantic.o("warning").o(name).hex(), t.warning, "$name.warning")
            for ((accent, byTheme) in accents) {
                val a = color.o("accents").o(accent).o(name)
                assertEquals(a.o("accent").hex(), byTheme.getValue(name).accent, "$accent.$name.accent")
                assertEquals(a.o("accentFill").hex(), byTheme.getValue(name).accentFill, "$accent.$name.accentFill")
            }
        }
    }

    private fun lin(c: Float): Double =
        c.toDouble().let {
            if (it <=
                0.04045
            ) {
                it / 12.92
            } else {
                ((it + 0.055) / 1.055).pow(2.4)
            }
        }

    private fun luminance(c: Color): Double = 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)

    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun `the colour page's contrast claims recompute from the generated colours`() {
        val text =
            File(design, "canvas/R2-Colors.dc.html")
                .readText()
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ")
        val split = text.indexOf("Светлая тема")
        assertTrue(split > 0, "the page has a light section")
        val claim = Regex("""#([0-9A-F]{6}) (\d+\.\d+):1""")
        var checked = 0
        for ((section, theme) in listOf(text.substring(0, split) to "dark", text.substring(split) to "light")) {
            val ground = themes.getValue(theme).ground
            for (m in claim.findAll(section)) {
                val c = Color(0xFF000000 or m.groupValues[1].toLong(16))
                val claimed = m.groupValues[2].toDouble()
                val actual = contrast(c, ground)
                assertTrue(
                    abs(actual - claimed) <= 0.05,
                    "$theme #${m.groupValues[1]}: the page says $claimed, recomputed ${"%.2f".format(actual)}",
                )
                checked++
            }
        }
        // Five roles, three accents and three semantic colours in each theme.
        assertEquals(22, checked, "claims read from the page")
    }

    /** What tokens.json's rules derive, rounded half to even as the file's values are (research §1.4 X5). */
    private fun over(
        top: Color,
        ground: Color,
        share: Double,
    ): Color {
        fun ch(
            t: Float,
            g: Float,
        ): Int {
            // The channels as the file writes them, whole numbers, before the share is applied.
            val tb = (t * 255).roundToInt()
            val gb = (g * 255).roundToInt()
            return Math.rint(gb + (tb - gb) * share).roundToInt()
        }
        return Color(ch(top.red, ground.red), ch(top.green, ground.green), ch(top.blue, ground.blue))
    }

    @Test
    fun `the accent fill and the divider follow their stated rules`() {
        val fill = tokens.o("color").o("rules").d("accent.fill")
        assertEquals(FieldTokens.ACCENT_FILL, fill)
        for ((name, t) in themes) {
            for ((accent, byTheme) in accents) {
                val a = byTheme.getValue(name)
                assertEquals(
                    over(a.accent, t.ground, fill),
                    a.accentFill,
                    "$accent.$name: the accent at $fill over the ground",
                )
            }
            assertEquals(over(t.line, t.ground, 0.45), t.divider, "$name: line 45 % over ground")
        }
    }

    @Test
    fun `the engine's constants are the tokens' where both name a value`() {
        val e = FieldEngineConstants
        val light = tokens.o("light")
        val field = tokens.o("field")
        val medium = tokens.o("medium")
        val shape = tokens.o("shape")
        val pairs =
            listOf(
                "field.press" to (field.d("field.press") to e.PRESS),
                "medium.contour" to (medium.d("medium.contour") to e.AMP),
                "edge.width" to (shape.d("edge.width") to e.EDGE_WIDTH),
                "medium.brightness" to (medium.d("medium.brightness") to e.BRIGHT),
                "light.radius" to (light.d("light.radius") to e.LIGHT_RADIUS),
                "light.ground" to (light.d("light.ground") to e.LIGHT_GROUND),
                "light.fill" to (light.d("light.fill") to e.LIGHT_FILL),
                "light.edge" to (light.d("light.edge") to e.LIGHT_EDGE),
                "light.mask.floor" to (light.o("light.mask").d("floor") to e.CLOUD_FLOOR),
                "light.mask.patchMin" to (light.o("light.mask").d("patchMin") to e.CLOUD_SCALE_B),
                "light.mask.patchMax" to (light.o("light.mask").d("patchMax") to e.CLOUD_SCALE_A),
                "field.morph" to (field.d("field.morph") to e.MORPH_MS),
                "field.split" to (field.d("field.split") to e.SPLIT_MS),
                "field.merge" to (field.d("field.merge") to e.MERGE_MS),
                "card.gap" to (shape.d("card.gap") to e.GAP),
                "medium.speed" to (medium.d("medium.speed") to e.WAVE_SPEED),
                "medium.wavelength" to (medium.d("medium.wavelength") to e.WAVE_LENGTH),
                "medium.damping" to (medium.d("medium.damping") to e.WAVE_DAMP * 1000),
                "medium.reach" to (medium.d("medium.reach") to e.WAVE_REACH),
                "medium.cell" to (medium.d("medium.cell") to e.CELL),
            )
        for ((name, v) in pairs) assertEquals(v.first, v.second, 1e-9, name)
        // The one known disagreement, as scripts/tokens.mjs lists it: the breath's period.
        assertEquals(8000.0, light.d("light.breath"))
        assertEquals(8004.0, Math.rint(2 * Math.PI / e.BREATH_RATE * 1000))
    }

    @Test
    fun `the field's durations are the file's, overlay fade included`() {
        val field = tokens.o("field")
        assertEquals(field.d("field.morph"), FieldTokens.Field.MORPH_MS)
        assertEquals(field.d("field.split"), FieldTokens.Field.SPLIT_MS)
        assertEquals(field.d("field.merge"), FieldTokens.Field.MERGE_MS)
        // 2026-11-21 (B-55): the dialog's fade with its scrim, and a menu's under reduced motion.
        assertEquals(field.d("overlay.fade"), FieldTokens.Field.OVERLAY_FADE_MS)
        assertEquals(150.0, FieldTokens.Field.OVERLAY_FADE_MS)
    }

    @Test
    fun `the motion and layers groups are the file's, every member of them`() {
        // 2026-11-22 (B-97): the designer's answers to the B-89 questions named the kit's durations and the
        // overlays' distances. Every numeric member of both groups is generated; a new one fails here.
        val motion = tokens.o("motion")
        val generatedMotion =
            mapOf(
                "select.change" to FieldTokens.Motion.SELECT_CHANGE_MS,
                "press.fade" to FieldTokens.Motion.PRESS_FADE_MS,
                "overlay.fade" to FieldTokens.Motion.OVERLAY_FADE_MS,
                "value.change" to FieldTokens.Motion.VALUE_CHANGE_MS,
            )
        assertEquals(motion.keys - "easing", generatedMotion.keys, "motion's numeric members")
        for ((name, v) in generatedMotion) assertEquals(motion.d(name), v, "motion.$name")
        assertEquals(
            listOf(160.0, 70.0, 150.0, 200.0),
            listOf("select.change", "press.fade", "overlay.fade", "value.change").map(generatedMotion::getValue),
        )
        // Named twice in the file, once in `field` (2026-11-21) and once in `motion`.
        assertEquals(tokens.o("field").d("overlay.fade"), motion.d("overlay.fade"))
        assertEquals(FieldTokens.Field.OVERLAY_FADE_MS, FieldTokens.Motion.OVERLAY_FADE_MS)

        val layers = tokens.o("layers")
        val generatedLayers =
            mapOf(
                "overlay.inset" to FieldTokens.Layers.OVERLAY_INSET,
                "sheet.overhang" to FieldTokens.Layers.SHEET_OVERHANG,
                "sheet.scrimStrip" to FieldTokens.Layers.SHEET_SCRIM_STRIP,
            )
        assertEquals(layers.keys - setOf("light", "medium"), generatedLayers.keys, "layers' numeric members")
        for ((name, v) in generatedLayers) assertEquals(layers.d(name), v, "layers.$name")
        assertEquals(listOf(8.0, 4.0, 56.0), generatedLayers.values.toList())

        // All seven are provisional (meta.provisional), as overlay.fade was.
        val provisional =
            tokens
                .o("meta")["provisional"]!!
                .jsonArray
                .map { it.jsonPrimitive.content }
        assertTrue(provisional.containsAll(generatedMotion.keys + generatedLayers.keys), "provisional: $provisional")
    }

    @Test
    fun `the type roles are the file's`() {
        val roles = tokens.o("typography").o("roles")
        val generated =
            mapOf(
                "type.display" to FieldTokens.Type.Display,
                "type.headline" to FieldTokens.Type.Headline,
                "type.title" to FieldTokens.Type.Title,
                "type.body" to FieldTokens.Type.Body,
                "type.label" to FieldTokens.Type.Label,
                "type.tab" to FieldTokens.Type.Tab,
                "type.section" to FieldTokens.Type.Section,
            )
        assertEquals(roles.keys, generated.keys)
        for ((name, r) in generated) {
            val j = roles.o(name)
            assertEquals(j.d("size"), r.size, name)
            assertEquals(j.d("lineHeight"), r.lineHeight, name)
            assertEquals(j["weight"]!!.jsonPrimitive.int, r.weight, name)
            assertEquals(j["caps"]?.jsonPrimitive?.content == "true", r.caps, name)
            assertEquals(j["tracking"]?.jsonPrimitive?.double ?: 0.0, r.tracking, name)
        }
    }
}
