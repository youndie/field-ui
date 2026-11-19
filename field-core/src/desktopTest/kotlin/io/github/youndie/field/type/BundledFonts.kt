package io.github.youndie.field.type

import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.Typeface
import java.io.File

/** The bundled font files as Skia sees them, read straight from the module's resources. */
internal object BundledFonts {
    private val dir = File("src/commonMain/composeResources/font")

    fun typeface(name: String): Typeface =
        FontMgr.default.makeFromData(Data.makeFromBytes(File(dir, "$name.ttf").readBytes()))
            ?: error("$name.ttf is not a font Skia can read")

    val light: Typeface by lazy { typeface("roboto_light") }
    val regular: Typeface by lazy { typeface("roboto_regular") }
    val medium: Typeface by lazy { typeface("roboto_medium") }
    val bold: Typeface by lazy { typeface("roboto_bold") }

    val all: List<Typeface> get() = listOf(light, regular, medium, bold)

    /** The vendored canvas's artboards, the corpus every string the kit renders is copied from. */
    val designPages: List<File> =
        File("../reference/design-system/canvas")
            .listFiles { f -> f.name.endsWith(".dc.html") }
            .orEmpty()
            .sortedBy { it.name }
}
