package com.aleister09.challenge.navigation

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aleister09.challenge.R
import com.aleister09.challenge.core.designsystem.component.MessageState
import com.aleister09.challenge.core.domain.usecase.LogoutUseCase
import com.aleister09.challenge.core.domain.usecase.ObserveSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Temporary: shows who is signed in and lets them leave, until the transactions feature has its screen. */
@Composable
internal fun TransactionsPlaceholder(viewModel: TransactionsPlaceholderViewModel = hiltViewModel()) {
    val userName by viewModel.userName.collectAsStateWithLifecycle()

    Surface {
        MessageState(
            title = stringResource(R.string.placeholder_title, userName),
            message = stringResource(R.string.placeholder_message),
            actionText = stringResource(R.string.placeholder_logout),
            onAction = viewModel::onLogout,
        )
    }
}

@HiltViewModel
internal class TransactionsPlaceholderViewModel
@Inject
constructor(
    observeSession: ObserveSessionUseCase,
    private val logout: LogoutUseCase,
) : ViewModel() {
    val userName = observeSession().filterNotNull().map { it.user.name }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = "")

    fun onLogout() {
        viewModelScope.launch { logout() }
    }
}
