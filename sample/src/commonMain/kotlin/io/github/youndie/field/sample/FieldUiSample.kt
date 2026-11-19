package io.github.youndie.field.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle

/**
 * The sample's root, shared by the desktop window and the browser. Until the tokens (B-07) and the
 * theme (B-08) exist it is the dark theme's ground with the kit's name; the colours are the tokens'
 * dark `ground` and `text`, written here once and replaced by the tokens.
 */
@Composable
fun FieldUiSample() {
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0B1014)).testTag("sample-root"),
        contentAlignment = Alignment.Center,
    ) {
        BasicText("field-ui", style = TextStyle(color = Color(0xFFECEFF1)))
    }
}
