package com.aleister09.challenge.core.domain

/** The result of an operation that can fail in an expected way, described by [E]. */
sealed interface Outcome<out T, out E> {
    data class Success<out T>(val value: T) : Outcome<T, Nothing>

    data class Failure<out E>(val error: E) : Outcome<Nothing, E>
}
