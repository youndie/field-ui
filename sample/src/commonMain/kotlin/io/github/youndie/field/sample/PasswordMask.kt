package io.github.youndie.field.sample

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer

/**
 * A password drawn as dots, one for each character, as Compose's password transformation drew it before 1.13. Each
 * character is replaced on its own, so the caret and the selection keep their places.
 */
internal object PasswordMask : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        for (i in 0 until length) replace(i, i + 1, "•")
    }
}
