package com.aleister09.challenge.core.domain.usecase

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MutableClock
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import kotlin.time.toKotlinDuration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveSessionUseCaseTest {
    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val observeSession = ObserveSessionUseCase(sessionRepository, clock)

    @Test
    fun `emits null when nobody is signed in`() = runTest {
        assertThat(collectSessions()).containsExactly(null)
    }

    @Test
    fun `emits the active session`() = runTest {
        val session = openSession("user-a")

        assertThat(collectSessions()).containsExactly(session)
    }

    @Test
    fun `never emits a stored session that has expired`() = runTest {
        openSession("user-a")
        clock.advanceBy(Session.INACTIVITY_TIMEOUT)

        assertThat(collectSessions()).containsExactly(null)
        assertThat(sessionRepository.session.value).isNull()
    }

    @Test
    fun `closes the session after five minutes without activity`() = runTest {
        val session = openSession("user-a")
        val sessions = collectSessions()

        wait(Duration.ofMinutes(5) - Duration.ofSeconds(1))
        assertThat(sessions).containsExactly(session)

        wait(Duration.ofSeconds(1))
        assertThat(sessions).containsExactly(session, null).inOrder()
        assertThat(sessionRepository.session.value).isNull()
    }

    @Test
    fun `keeps the session open while there is activity`() = runTest {
        openSession("user-a")
        val sessions = collectSessions()

        repeat(3) {
            wait(Duration.ofMinutes(4))
            ExtendSessionUseCase(sessionRepository, clock)()
        }
        wait(Duration.ofMinutes(4))
        assertThat(sessions).doesNotContain(null)

        wait(Duration.ofMinutes(1))
        assertThat(sessions.last()).isNull()
    }

    @Test
    fun `emits null after logout`() = runTest {
        val session = openSession("user-a")
        val sessions = collectSessions()

        LogoutUseCase(sessionRepository)()
        runCurrent()

        assertThat(sessions).containsExactly(session, null).inOrder()
    }

    @Test
    fun `the expiry of one user does not close the session of the next one`() = runTest {
        openSession("user-a")
        val sessions = collectSessions()
        wait(Duration.ofMinutes(4))
        sessionRepository.logout()
        runCurrent()

        val nextSession = openSession("user-b")
        wait(Duration.ofMinutes(2))

        assertThat(sessions.last()).isEqualTo(nextSession)
        assertThat(sessionRepository.session.value).isEqualTo(nextSession)
    }

    private fun openSession(userId: String): Session {
        val session = Session(User(UserId(userId), "Name"), clock.instant() + Session.INACTIVITY_TIMEOUT)
        sessionRepository.session.value = session
        return session
    }

    /** Returns a list that keeps growing while the test runs. */
    private fun TestScope.collectSessions(): List<Session?> {
        val sessions = mutableListOf<Session?>()
        backgroundScope.launch { observeSession().toList(sessions) }
        runCurrent()
        return sessions
    }

    /** Moves the clock and the coroutine delays together. */
    private fun TestScope.wait(duration: Duration) {
        clock.advanceBy(duration)
        advanceTimeBy(duration.toKotlinDuration())
        runCurrent()
    }
}
