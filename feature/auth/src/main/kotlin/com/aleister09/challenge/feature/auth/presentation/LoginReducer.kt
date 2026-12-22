package com.aleister09.challenge.feature.auth.presentation

import com.aleister09.challenge.feature.auth.domain.error.LoginError

/** What happens during a login, from the point of view of the screen. */
internal sealed interface LoginResult {
    data object Started : LoginResult

    data object Succeeded : LoginResult

    data class Failed(val error: LoginError) : LoginResult
}

internal fun reduceLogin(state: LoginState, result: LoginResult): LoginState = when (result) {
    LoginResult.Started -> state.copy(isLoading = true, error = null)

    // Still loading until the screen goes away, so that nobody can submit again in between.
    LoginResult.Succeeded -> state.copy(isLoading = true, error = null)

    is LoginResult.Failed -> state.copy(isLoading = false, error = result.error)
}
