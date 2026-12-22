package com.aleister09.challenge.feature.transactions.presentation

import androidx.lifecycle.viewModelScope
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.usecase.LogoutUseCase
import com.aleister09.challenge.core.domain.usecase.ObserveSessionUseCase
import com.aleister09.challenge.core.mvi.MviViewModel
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.usecase.GetTransactionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Loads the list as soon as the screen opens. A rotation keeps it, so the list is not loaded again. */
@HiltViewModel
class TransactionsViewModel
@Inject
constructor(
    private val observeSession: ObserveSessionUseCase,
    private val getTransactions: GetTransactionsUseCase,
    private val logout: LogoutUseCase,
) : MviViewModel<TransactionsIntent, TransactionsState, TransactionsEffect>(TransactionsState()) {
    private var loadJob: Job? = null

    init {
        findUser()
        load()
    }

    override fun onIntent(intent: TransactionsIntent) = when (intent) {
        TransactionsIntent.Retry -> retry()
        TransactionsIntent.Logout -> leave()
    }

    private fun retry() {
        // A double tap must not load the list twice.
        if (state.value.content == TransactionsContent.Loading) return
        load()
    }

    /** The navigation opens login by itself when the session closes. */
    private fun leave() {
        // A list that arrives late must not come back to the screen.
        loadJob?.cancel()
        updateState { reduceTransactions(it, TransactionsResult.LoggedOut) }
        viewModelScope.launch { logout() }
    }

    private fun findUser() {
        viewModelScope.launch {
            val user = observeSession().first()?.user ?: return@launch
            updateState { reduceTransactions(it, TransactionsResult.UserFound(user.name)) }
        }
    }

    private fun load() {
        updateState { reduceTransactions(it, TransactionsResult.Started) }

        loadJob = viewModelScope.launch {
            when (val outcome = getTransactions()) {
                is Outcome.Success -> updateState {
                    reduceTransactions(it, TransactionsResult.Succeeded(outcome.value))
                }

                is Outcome.Failure -> {
                    updateState { reduceTransactions(it, TransactionsResult.Failed(outcome.error)) }
                    if (outcome.error == TransactionsError.NoSession) sendEffect(TransactionsEffect.NavigateToLogin)
                }
            }
        }
    }
}
