package io.github.youndie.field.sample.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonStyle
import io.github.youndie.field.components.FieldCheckbox
import io.github.youndie.field.components.FieldRadio
import io.github.youndie.field.components.FieldSectionHeader
import io.github.youndie.field.components.FieldTextField
import io.github.youndie.field.components.FieldTextFieldStatus
import io.github.youndie.field.theme.FieldTheme

/**
 * The desktop's form (round 2, D3): the rail, the title, and the phone's form in two columns of 520 — the name and
 * the password on the left, the proxy and the port on the right — with the option, the choice and the actions under
 * the left one; Save only while the form is valid.
 */
@Composable
fun DesktopFormScreen(
    modifier: Modifier = Modifier,
    words: FormWords = FormWords(),
    sections: List<String> = listOf("Home", "Search", "Settings"),
) {
    var name by remember { mutableStateOf(words.nameValue) }
    var password by remember { mutableStateOf(words.passwordValue) }
    var proxy by remember { mutableStateOf(words.proxyValue) }
    var auto by remember { mutableStateOf(true) }
    var band by remember { mutableIntStateOf(0) }
    var section by remember { mutableIntStateOf(2) }
    val colors = FieldTheme.colors
    val nameOk = name.isNotBlank()
    val passwordOk = password.length >= 8
    val column = Modifier.width(520.dp)
    // No ground of its own: the host's ground, which the light reaches, shows through (B-83).
    Box(modifier.fillMaxSize()) {
        DesktopRail(sections, section) { section = it }
        Box(Modifier.offset(128.dp, 48.dp).height(44.dp), contentAlignment = Alignment.CenterStart) {
            BasicText(words.title, style = FieldTheme.typography.display.copy(color = colors.text))
        }
        FieldTextField(
            name,
            { name = it },
            Modifier.offset(128.dp, 128.dp).then(column),
            label = words.name,
            helper = if (nameOk) words.nameFree else null,
            status = if (nameOk) FieldTextFieldStatus.Success else FieldTextFieldStatus.Neutral,
        )
        FieldTextField(
            password,
            { password = it },
            Modifier.offset(128.dp, 212.dp).then(column),
            label = words.password,
            helper = if (passwordOk) null else words.passwordShort,
            status = if (passwordOk) FieldTextFieldStatus.Success else FieldTextFieldStatus.Error,
            visualTransformation = PasswordVisualTransformation(),
        )
        FieldTextField(
            proxy,
            { proxy = it },
            Modifier.offset(712.dp, 128.dp).then(column).testTag("proxy"),
            label = words.proxy,
            helper = words.optional,
        )
        FieldTextField(
            words.portValue,
            {},
            Modifier.offset(712.dp, 212.dp).then(column),
            label = words.port,
            enabled = false,
        )
        // The option as the phone's: the box 24 dp at the start, the label 38 in.
        Row(Modifier.offset(128.dp, 312.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.offset(x = (-12).dp)) {
                FieldCheckbox(
                    auto,
                    { auto = it },
                    Modifier.semantics {
                        contentDescription =
                            words.autoConnect
                    },
                )
            }
            BasicText(
                words.autoConnect,
                Modifier.offset(x = (-10).dp),
                style = FieldTheme.typography.body.copy(color = colors.text),
            )
        }
        FieldSectionHeader(words.band, Modifier.offset(128.dp, 384.dp).then(column))
        words.bands.forEachIndexed { i, label ->
            Row(
                Modifier.offset((128 + 150 * i).dp, 418.dp).width(140.dp).height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.offset(x = (-12).dp)) {
                    FieldRadio(
                        band == i,
                        { band = i },
                        Modifier.semantics {
                            contentDescription =
                                label
                        },
                    )
                }
                BasicText(
                    label,
                    Modifier.offset(x = (-12).dp),
                    style = FieldTheme.typography.body.copy(color = colors.text),
                )
            }
        }
        Box(Modifier.offset(128.dp, 520.dp).height(44.dp)) {
            Row(Modifier.wrapContentHeight(unbounded = true), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldButton(words.cancel, {}, Modifier.width(160.dp), FieldButtonStyle.Tonal)
                FieldButton(
                    words.save,
                    {},
                    Modifier.width(160.dp),
                    FieldButtonStyle.Tonal,
                    enabled =
                        nameOk && passwordOk,
                )
            }
        }
    }
}
