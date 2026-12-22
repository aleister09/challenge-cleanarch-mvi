package com.aleister09.challenge.core.domain.model

@JvmInline
value class UserId(val value: String)

data class User(val id: UserId, val name: String)
