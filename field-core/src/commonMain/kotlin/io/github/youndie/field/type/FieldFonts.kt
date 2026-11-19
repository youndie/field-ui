package io.github.youndie.field.type

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.youndie.field.resources.Res
import io.github.youndie.field.resources.roboto_bold
import io.github.youndie.field.resources.roboto_light
import io.github.youndie.field.resources.roboto_medium
import io.github.youndie.field.resources.roboto_regular
import org.jetbrains.compose.resources.Font

/**
 * The kit's one family, Roboto (research §1.6, D9), at the four weights the seven type roles of
 * `tokens.json` use: 300 (display, headline), 400 (title, body), 500 (label, tab) and 700 (section).
 *
 * Static instances cut by `scripts/fonts.py` from the variable file, `wdth` at its default 100.
 * Static, because a `wght` setting needs Android API 26, and under it the variable file would draw its
 * default instance, 400, for every weight. The family carries the whole Russian and Latin alphabets,
 * so no run of text needs a backing face.
 */
@Composable
internal fun fieldFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.roboto_light, FontWeight.Light),
        Font(Res.font.roboto_regular, FontWeight.Normal),
        Font(Res.font.roboto_medium, FontWeight.Medium),
        Font(Res.font.roboto_bold, FontWeight.Bold),
    )
