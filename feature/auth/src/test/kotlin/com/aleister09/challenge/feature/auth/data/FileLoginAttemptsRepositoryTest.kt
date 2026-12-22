package com.aleister09.challenge.feature.auth.data

import com.aleister09.challenge.feature.auth.domain.model.LoginAttempts
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Instant
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileLoginAttemptsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "attempts.json") }

    @Test
    fun `starts without failures for any username`() = runTest {
        assertThat(repository().get("ana")).isEqualTo(LoginAttempts())
    }

    @Test
    fun `remembers a lockout after a restart`() = runTest {
        repository().save("ana", LOCKED)

        assertThat(repository().get("ana")).isEqualTo(LOCKED)
    }

    @Test
    fun `remembers failures without a lockout after a restart`() = runTest {
        repository().save("ana", LoginAttempts(failures = 3))

        assertThat(repository().get("ana")).isEqualTo(LoginAttempts(failures = 3))
    }

    @Test
    fun `keeps a separate count for each username`() = runTest {
        val repository = repository()
        repository.save("ana", LOCKED)
        repository.save("luis", LoginAttempts(failures = 1))

        repository.clear("luis")

        assertThat(repository.get("ana")).isEqualTo(LOCKED)
        assertThat(repository.get("luis")).isEqualTo(LoginAttempts())
        assertThat(repository().get("luis")).isEqualTo(LoginAttempts())
    }

    @Test
    fun `never writes the username`() = runTest {
        repository().save("typed-password", LOCKED)

        assertThat(file.readText()).doesNotContain("typed-password")
    }

    @Test
    fun `starts again when the file is damaged`() = runTest {
        file.writeText("{ damaged")
        val repository = repository()

        assertThat(repository.get("ana")).isEqualTo(LoginAttempts())
        repository.save("ana", LOCKED)
        assertThat(repository().get("ana")).isEqualTo(LOCKED)
    }

    @Test
    fun `keeps the lockout in memory when it cannot be written`() = runTest {
        // A folder in the place of the file makes every write fail.
        File(file, "child").mkdirs()
        val repository = repository()

        repository.save("ana", LOCKED)

        assertThat(repository.get("ana")).isEqualTo(LOCKED)
    }

    private fun TestScope.repository() = FileLoginAttemptsRepository(file, StandardTestDispatcher(testScheduler))

    private companion object {
        val LOCKED = LoginAttempts(failures = 5, lockedUntil = Instant.parse("2026-01-15T10:05:00Z"))
    }
}
