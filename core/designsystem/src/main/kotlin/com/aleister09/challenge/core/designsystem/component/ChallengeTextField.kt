package com.aleister09.challenge.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.aleister09.challenge.core.designsystem.R
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme
import com.aleister09.challenge.core.designsystem.theme.Spacing

/** Single-line text field. A non-null [errorText] marks the field as invalid and explains why. */
@Composable
fun ChallengeTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    OutlinedTextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        label = { Text(text = label) },
        supportingText = errorText?.let { { Text(text = it) } },
        isError = errorText != null,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

/**
 * Password field that starts hidden.
 *
 * Create [state] with `remember { TextFieldState() }`. `rememberTextFieldState` would write the password to the
 * saved instance state.
 */
@Composable
fun ChallengePasswordField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorText: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    var visible by remember { mutableStateOf(false) }

    OutlinedSecureTextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        label = { Text(text = label) },
        trailingIcon = {
            VisibilityToggle(visible = visible, enabled = enabled, onToggle = { visible = !visible })
        },
        supportingText = errorText?.let { { Text(text = it) } },
        isError = errorText != null,
        textObfuscationMode = if (visible) {
            TextObfuscationMode.Visible
        } else {
            TextObfuscationMode.Hidden
        },
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
        ),
        onKeyboardAction = onKeyboardAction,
    )
}

@Composable
private fun VisibilityToggle(visible: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val icon = if (visible) R.drawable.designsystem_ic_visibility_off else R.drawable.designsystem_ic_visibility
    val description = if (visible) R.string.designsystem_hide_password else R.string.designsystem_show_password

    IconButton(onClick = onToggle, enabled = enabled) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(description))
    }
}

@PreviewLightDark
@Composable
private fun ChallengeTextFieldPreview() {
    ChallengeTheme {
        Surface {
            Column(
                modifier = Modifier.padding(Spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                ChallengeTextField(state = TextFieldState("ana"), label = "Usuario")
                ChallengePasswordField(state = TextFieldState("secreto"), label = "Contraseña")
                ChallengePasswordField(
                    state = TextFieldState(),
                    label = "Contraseña",
                    errorText = "Escribe tu contraseña",
                )
            }
        }
    }
}
