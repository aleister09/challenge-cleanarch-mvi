package com.aleister09.challenge.splash

import androidx.lifecycle.viewModelScope
import com.aleister09.challenge.core.domain.usecase.ObserveSessionUseCase
import com.aleister09.challenge.core.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Chooses the first screen of the app. */
@HiltViewModel
class SplashViewModel
@Inject
constructor(private val observeSession: ObserveSessionUseCase) :
    MviViewModel<SplashIntent, SplashState, SplashEffect>(SplashState) {
    private var hasStarted = false

    override fun onIntent(intent: SplashIntent) = when (intent) {
        SplashIntent.CheckSession -> checkSession()
    }

    private fun checkSession() {
        // The screen asks again after a rotation, and the app must navigate only once.
        if (hasStarted) return
        hasStarted = true

        viewModelScope.launch {
            val session = observeSession().first()
            sendEffect(if (session == null) SplashEffect.NavigateToLogin else SplashEffect.NavigateToTransactions)
        }
    }
}
