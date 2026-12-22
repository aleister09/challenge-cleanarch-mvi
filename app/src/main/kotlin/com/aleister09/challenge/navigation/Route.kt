package com.aleister09.challenge.navigation

import androidx.navigation3.runtime.NavKey

/** The screens of the app. None of them carries a user: who is signed in comes from the session. */
sealed interface Route : NavKey {
    data object Splash : Route

    data object Login : Route

    data object Transactions : Route
}
