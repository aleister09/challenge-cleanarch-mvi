package com.aleister09.challenge.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aleister09.challenge.core.domain.usecase.ObserveSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps the navigation history.
 *
 * It lives in memory on purpose: a rotation keeps the history, but when Android closes the app in the background,
 * it starts again from the splash, which checks the session.
 */
@HiltViewModel
class NavigationViewModel
@Inject
constructor(private val observeSession: ObserveSessionUseCase) : ViewModel() {
    private val mutableBackStack = mutableStateListOf<Route>(Route.Splash)
    val backStack: List<Route> = mutableBackStack

    private var sessionWatcher: Job? = null

    fun openLogin() = replaceHistory(Route.Login)

    /** Opens the transactions, and goes back to login as soon as the session closes for any reason. */
    fun openTransactions() {
        replaceHistory(Route.Transactions)
        sessionWatcher?.cancel()
        sessionWatcher = viewModelScope.launch {
            observeSession().first { it == null }
            openLogin()
        }
    }

    /** No screen stays behind the new one, so that Back never returns to the data of a closed session. */
    private fun replaceHistory(route: Route) {
        mutableBackStack.add(route)
        mutableBackStack.removeRange(0, mutableBackStack.lastIndex)
    }
}
