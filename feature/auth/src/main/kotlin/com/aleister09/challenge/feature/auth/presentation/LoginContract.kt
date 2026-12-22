package com.aleister09.challenge.feature.auth.presentation

import com.aleister09.challenge.feature.auth.domain.error.LoginError

sealed interface LoginIntent {
    /** Not a data class, so that its toString() never shows the password. */
    class Submit(val username: String, val password: String) : LoginIntent
}

/** The text fields keep their own text, so the username and the password are never part of the state. */
data class LoginState(val isLoading: Boolean = false, val error: LoginError? = null)

sealed interface LoginEffect {
    data object NavigateToTransactions : LoginEffect
}
