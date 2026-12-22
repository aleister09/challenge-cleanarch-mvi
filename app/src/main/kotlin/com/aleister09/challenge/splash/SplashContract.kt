package com.aleister09.challenge.splash

sealed interface SplashIntent {
    data object CheckSession : SplashIntent
}

/** The splash always looks the same, so it has a single state and needs no reducer. */
data object SplashState

sealed interface SplashEffect {
    data object NavigateToLogin : SplashEffect

    data object NavigateToTransactions : SplashEffect
}
