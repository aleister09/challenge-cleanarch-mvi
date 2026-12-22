package com.aleister09.challenge.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aleister09.challenge.core.domain.usecase.ExtendSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Starts the inactivity time again when the user does something, on any screen. */
@HiltViewModel
class UserActivityViewModel
@Inject
constructor(
    private val extendSession: ExtendSessionUseCase,
    private val clock: Clock,
) : ViewModel() {
    private var lastExtension: Instant? = null

    /** Also closes the session when it expired while the phone was asleep, because coroutine delays stop there. */
    fun onUserActivity() {
        val now = clock.instant()
        // Each extension encrypts and writes a file, so a scroll must not cause dozens of them.
        if (lastExtension?.let { isRecent(it, now) } == true) return
        lastExtension = now
        viewModelScope.launch { extendSession() }
    }

    /** The difference is absolute, so that moving the clock back does not stop the extensions. */
    private fun isRecent(extension: Instant, now: Instant): Boolean =
        Duration.between(extension, now).abs() < EXTENSION_INTERVAL

    companion object {
        /** A session can end this much earlier than five minutes after the last touch. */
        val EXTENSION_INTERVAL: Duration = Duration.ofSeconds(10)
    }
}
