package com.aleister09.challenge.core.domain.usecase

import com.aleister09.challenge.core.domain.repository.SessionRepository
import javax.inject.Inject

/** Closes the session and deletes everything stored for it. */
class LogoutUseCase
@Inject
constructor(private val sessionRepository: SessionRepository) {
    suspend operator fun invoke() = sessionRepository.logout()
}
