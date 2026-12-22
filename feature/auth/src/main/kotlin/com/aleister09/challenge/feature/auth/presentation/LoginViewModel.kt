package com.aleister09.challenge.feature.auth.presentation

import androidx.lifecycle.viewModelScope
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.mvi.MviViewModel
import com.aleister09.challenge.feature.auth.domain.usecase.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class LoginViewModel
@Inject
constructor(private val login: LoginUseCase) :
    MviViewModel<LoginIntent, LoginState, LoginEffect>(LoginState()) {
    override fun onIntent(intent: LoginIntent) = when (intent) {
        is LoginIntent.Submit -> submit(intent.username, intent.password)
    }

    private fun submit(username: String, password: String) {
        // A double tap must not count as two attempts.
        if (state.value.isLoading) return
        updateState { reduceLogin(it, LoginResult.Started) }

        viewModelScope.launch {
            when (val outcome = login(username, password)) {
                is Outcome.Success -> {
                    updateState { reduceLogin(it, LoginResult.Succeeded) }
                    sendEffect(LoginEffect.NavigateToTransactions)
                }

                is Outcome.Failure -> updateState { reduceLogin(it, LoginResult.Failed(outcome.error)) }
            }
        }
    }
}
