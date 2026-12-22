package com.aleister09.challenge.feature.auth.domain.error

import java.time.Instant

sealed interface LoginError {
    /** The username or the password is blank. */
    data object MissingCredentials : LoginError

    /** Covers both an unknown user and a wrong password, so that nobody can find out which users exist. */
    data object InvalidCredentials : LoginError

    /** Too many failed attempts. Login is blocked until [until]. */
    data class LockedOut(val until: Instant) : LoginError

    /** The login could not be checked, for example because the data is damaged. */
    data object Unavailable : LoginError
}
