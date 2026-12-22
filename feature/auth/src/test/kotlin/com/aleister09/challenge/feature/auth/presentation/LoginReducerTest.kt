package com.aleister09.challenge.feature.auth.presentation

import com.aleister09.challenge.feature.auth.domain.error.LoginError
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LoginReducerTest {
    @Test
    fun `starting shows the progress and removes the previous error`() {
        val failed = LoginState(error = LoginError.InvalidCredentials)

        assertThat(reduceLogin(failed, LoginResult.Started)).isEqualTo(LoginState(isLoading = true))
    }

    @Test
    fun `a failure stops the progress and shows the error`() {
        val loading = LoginState(isLoading = true)

        assertThat(reduceLogin(loading, LoginResult.Failed(LoginError.Unavailable)))
            .isEqualTo(LoginState(error = LoginError.Unavailable))
    }

    @Test
    fun `a success keeps the progress until the screen goes away`() {
        val loading = LoginState(isLoading = true)

        assertThat(reduceLogin(loading, LoginResult.Succeeded)).isEqualTo(LoginState(isLoading = true))
    }
}
