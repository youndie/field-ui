package io.github.youndie.field.sample.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonStyle
import io.github.youndie.field.components.FieldCheckbox
import io.github.youndie.field.components.FieldRadio
import io.github.youndie.field.components.FieldSectionHeader
import io.github.youndie.field.components.FieldTextField
import io.github.youndie.field.components.FieldTextFieldStatus
import io.github.youndie.field.theme.FieldTheme

/** The words and the starting values of the form screens, English by default (research D13). */
class FormWords(
    val title: String = "New network",
    val name: String = "Network name",
    val nameValue: String = "Home",
    val nameFree: String = "Name available",
    val password: String = "Password",
    val passwordValue: String = "secret",
    val passwordShort: String = "At least 8 characters",
    val proxy: String = "Proxy",
    val proxyValue: String = "192.168.",
    val optional: String = "Optional",
    val port: String = "Port",
    val portValue: String = "8080",
    val autoConnect: String = "Connect automatically",
    val band: String = "Band",
    val bands: List<String> = listOf("2.4 GHz", "5 GHz"),
    val cancel: String = "Cancel",
    val save: String = "Save",
)

/**
 * The phone's form (round 2, S3): four fields — a name the app accepts, a password too short, a proxy, a port not
 * editable —, an option, a choice of two, and its two actions, Save only while the form is valid (designed here,
 * research D14: a name not empty, a password of 8 or more).
 */
@Composable
fun FormScreen(
    modifier: Modifier = Modifier,
    words: FormWords = FormWords(),
) {
    var name by remember { mutableStateOf(words.nameValue) }
    var password by remember { mutableStateOf(words.passwordValue) }
    var proxy by remember { mutableStateOf(words.proxyValue) }
    var auto by remember { mutableStateOf(true) }
    var band by remember { mutableIntStateOf(0) }
    val colors = FieldTheme.colors
    val nameOk = name.isNotBlank()
    val passwordOk = password.length >= 8
    // No ground of its own: the host's ground, which the light reaches, shows through (B-83).
    Box(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Box(Modifier.offset(y = 52.dp).height(40.dp), contentAlignment = Alignment.CenterStart) {
            BasicText(words.title, style = FieldTheme.typography.headline.copy(color = colors.text))
        }
        FieldTextField(
            name,
            { name = it },
            Modifier.offset(y = 120.dp),
            label = words.name,
            helper = if (nameOk) words.nameFree else null,
            status = if (nameOk) FieldTextFieldStatus.Success else FieldTextFieldStatus.Neutral,
        )
        FieldTextField(
            password,
            { password = it },
            Modifier.offset(y = 204.dp),
            label = words.password,
            helper = if (passwordOk) null else words.passwordShort,
            status = if (passwordOk) FieldTextFieldStatus.Success else FieldTextFieldStatus.Error,
            visualTransformation = PasswordVisualTransformation(),
        )
        FieldTextField(
            proxy,
            { proxy = it },
            Modifier.offset(y = 288.dp).testTag("proxy"),
            label = words.proxy,
            helper = words.optional,
        )
        FieldTextField(words.portValue, {}, Modifier.offset(y = 372.dp), label = words.port, enabled = false)
        // The page's option: its box 24 dp at the start, the label 14 after it (38 in); the checkbox's target of 48 round it.
        Row(Modifier.offset(y = 456.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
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
            // The label toggles the option, over the row's whole 48 (B-89 F-screens-03).
            Box(
                Modifier.offset(x = (-10).dp).fillMaxHeight().usesControl { auto = !auto },
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicText(words.autoConnect, style = FieldTheme.typography.body.copy(color = colors.text))
            }
        }
        FieldSectionHeader(words.band, Modifier.offset(y = 528.dp))
        words.bands.forEachIndexed { i, label ->
            Choice(label, band == i, { band = i }, Modifier.offset(x = (150 * i).dp, y = 560.dp))
        }
        Box(Modifier.offset(y = 704.dp).height(44.dp)) {
            Row(Modifier.wrapContentHeight(unbounded = true), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldButton(words.cancel, {}, Modifier.weight(1f), FieldButtonStyle.Tonal)
                FieldButton(words.save, {}, Modifier.weight(1f), FieldButtonStyle.Tonal, enabled = nameOk && passwordOk)
            }
        }
    }
}

/** A choice of the page's: the radio centred 12 dp in, its label 36 in; a tap on the label selects it. */
@Composable
internal fun Choice(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier,
    width: Dp = 140.dp,
) {
    Row(modifier.width(width).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.offset(x = (-12).dp)) {
            FieldRadio(
                selected,
                onSelect,
                Modifier.semantics {
                    contentDescription =
                        label
                },
            )
        }
        // The label selects the choice, over the rest of its 140 and the row's 48 (B-89 F-screens-03).
        Box(
            Modifier
                .offset(x = (-12).dp)
                .weight(1f)
                .fillMaxHeight()
                .usesControl(onSelect),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicText(label, style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text))
        }
    }
}
