package com.aleister09.challenge.core.data.bank.model

/** What the bank sends after a login. [token] identifies the user in every later request. */
data class LoginResponse(val token: String, val userId: String, val userName: String) {
    /** Hides the token, so that it cannot end up in a log by accident. */
    override fun toString(): String = "LoginResponse(***)"
}
