package com.aleister09.challenge.feature.auth.presentation

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aleister09.challenge.core.designsystem.component.ChallengeButton
import com.aleister09.challenge.core.designsystem.component.ChallengePasswordField
import com.aleister09.challenge.core.designsystem.component.ChallengeTextField
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme
import com.aleister09.challenge.core.designsystem.theme.Sizing
import com.aleister09.challenge.core.designsystem.theme.Spacing
import com.aleister09.challenge.feature.auth.R
import com.aleister09.challenge.feature.auth.domain.error.LoginError
import java.time.Instant
import java.util.Date

/** Calls [onLoggedIn] once, after the session is open. */
@Composable
fun LoginScreen(onLoggedIn: () -> Unit, modifier: Modifier = Modifier, viewModel: LoginViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                LoginEffect.NavigateToTransactions -> currentOnLoggedIn()
            }
        }
    }

    LoginContent(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}

@Composable
internal fun LoginContent(
    state: LoginState,
    onIntent: (LoginIntent) -> Unit,
    modifier: Modifier = Modifier,
    username: TextFieldState = rememberTextFieldState(),
    // Not rememberTextFieldState, which would write the password to the saved instance state.
    password: TextFieldState = remember { TextFieldState() },
) {
    val submit = { onIntent(LoginIntent.Submit(username.text.toString(), password.text.toString())) }
    val isMissing = state.error == LoginError.MissingCredentials

    // safeDrawing includes the keyboard, so the button stays reachable while typing.
    Scaffold(modifier = modifier, contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.large),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = Sizing.formMaxWidth),
                verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            ) {
                LoginHeader()
                ChallengeTextField(
                    state = username,
                    label = stringResource(R.string.auth_username),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    errorText = stringResource(R.string.auth_missing_username)
                        .takeIf { isMissing && username.text.isBlank() },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                )
                ChallengePasswordField(
                    state = password,
                    label = stringResource(R.string.auth_password),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    errorText = stringResource(R.string.auth_missing_password)
                        .takeIf { isMissing && password.text.isBlank() },
                    onKeyboardAction = { submit() },
                )
                state.error?.let { LoginErrorMessage(error = it) }
                ChallengeButton(
                    text = stringResource(R.string.auth_login_action),
                    onClick = submit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.small),
                    loading = state.isLoading,
                )
            }
        }
    }
}

@Composable
private fun LoginHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Text(
            text = stringResource(R.string.auth_login_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.auth_login_subtitle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** The errors that belong to the whole form. Each field shows by itself that it is empty. */
@Composable
private fun LoginErrorMessage(error: LoginError) {
    val message = when (error) {
        LoginError.MissingCredentials -> return
        LoginError.InvalidCredentials -> stringResource(R.string.auth_invalid_credentials)
        is LoginError.LockedOut -> stringResource(R.string.auth_locked_out, formatTime(error.until.roundUpToMinute()))
        LoginError.Unavailable -> stringResource(R.string.auth_unavailable)
    }
    Text(
        text = message,
        // Screen readers announce the error as soon as it appears.
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Uses the time zone of the phone and its 12 or 24 hour setting. */
@Composable
private fun formatTime(time: Instant): String = DateFormat.getTimeFormat(LocalContext.current).format(Date.from(time))

private class LoginStateProvider : PreviewParameterProvider<LoginState> {
    override val values = sequenceOf(
        LoginState(),
        LoginState(isLoading = true),
        LoginState(error = LoginError.MissingCredentials),
        LoginState(error = LoginError.InvalidCredentials),
        LoginState(error = LoginError.LockedOut(until = Instant.parse("2026-01-15T16:05:00Z"))),
        LoginState(error = LoginError.Unavailable),
    )
}

@PreviewLightDark
@Composable
private fun LoginContentPreview(@PreviewParameter(LoginStateProvider::class) state: LoginState) {
    val isFilled = state != LoginState() && state.error != LoginError.MissingCredentials
    ChallengeTheme {
        LoginContent(
            state = state,
            onIntent = {},
            username = TextFieldState(if (isFilled) "ana" else ""),
            password = TextFieldState(if (isFilled) "secreto" else ""),
        )
    }
}
