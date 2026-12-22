package com.aleister09.challenge.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.aleister09.challenge.feature.auth.presentation.LoginScreen
import com.aleister09.challenge.feature.transactions.presentation.TransactionsScreen
import com.aleister09.challenge.splash.SplashScreen

/** Joins the screens. Each one only says what happened, and here it becomes a destination. */
@Composable
fun AppNavigation(modifier: Modifier = Modifier, viewModel: NavigationViewModel = hiltViewModel()) {
    NavDisplay(
        backStack = viewModel.backStack,
        modifier = modifier,
        // The history always has one screen, so Android handles Back and leaves the app.
        onBack = {},
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            // Each ViewModel ends with its screen, so nothing of a user is left in memory for the next one.
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Route.Splash> {
                SplashScreen(onSignedOut = viewModel::openLogin, onSignedIn = viewModel::openTransactions)
            }
            entry<Route.Login> {
                LoginScreen(onLoggedIn = viewModel::openTransactions)
            }
            entry<Route.Transactions> {
                TransactionsScreen(onSessionEnded = viewModel::openLogin)
            }
        },
    )
}
