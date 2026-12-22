package com.aleister09.challenge.feature.transactions.presentation

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aleister09.challenge.core.designsystem.component.LoadingState
import com.aleister09.challenge.core.designsystem.component.MessageState
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme
import com.aleister09.challenge.core.designsystem.theme.Spacing
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.feature.transactions.R
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Money
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.model.TransactionId
import com.aleister09.challenge.feature.transactions.domain.model.TransactionType
import java.time.Instant
import java.time.ZoneId

/** Calls [onSessionEnded] when the list cannot load because nobody is signed in anymore. */
@Composable
fun TransactionsScreen(
    onSessionEnded: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TransactionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnSessionEnded by rememberUpdatedState(onSessionEnded)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TransactionsEffect.NavigateToLogin -> currentOnSessionEnded()
            }
        }
    }

    TransactionsContent(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionsContent(
    state: TransactionsState,
    onIntent: (TransactionsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    // The name arrives a moment later than the screen.
                    if (state.userName.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.transactions_title, state.userName),
                            modifier = Modifier.semantics { heading() },
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { onIntent(TransactionsIntent.Logout) }) {
                        Text(text = stringResource(R.string.transactions_logout))
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        when (val content = state.content) {
            TransactionsContent.Loading -> LoadingState(modifier = Modifier.padding(innerPadding))

            TransactionsContent.Empty -> MessageState(
                title = stringResource(R.string.transactions_empty_title),
                message = stringResource(R.string.transactions_empty_message),
                modifier = Modifier.padding(innerPadding),
            )

            is TransactionsContent.Loaded -> TransactionList(
                transactions = content.transactions,
                innerPadding = innerPadding,
            )

            is TransactionsContent.Failed -> FailedMessage(
                error = content.error,
                onRetry = { onIntent(TransactionsIntent.Retry) },
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun FailedMessage(error: TransactionsError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val (title, message) = when (error) {
        // The state never holds this one: the screen is already on its way to login.
        TransactionsError.NoSession -> return

        TransactionsError.OwnerMismatch ->
            R.string.transactions_owner_mismatch_title to R.string.transactions_owner_mismatch_message

        TransactionsError.Unavailable ->
            R.string.transactions_unavailable_title to R.string.transactions_unavailable_message
    }
    MessageState(
        title = stringResource(title),
        message = stringResource(message),
        modifier = modifier,
        actionText = stringResource(R.string.transactions_retry),
        onAction = onRetry,
    )
}

/** Groups the transactions by month. The month stays at the top while its transactions scroll. */
@Composable
private fun TransactionList(transactions: List<Transaction>, innerPadding: PaddingValues) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val formatter = remember(is24Hour) { TransactionFormatter(ZoneId.systemDefault(), is24Hour) }
    val months = remember(transactions, formatter) { transactions.groupBy { formatter.monthOf(it.date) } }
    val layoutDirection = LocalLayoutDirection.current

    LazyColumn(
        // The bottom is content padding, so that the list is also visible behind the navigation bar.
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            ),
        contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding()),
    ) {
        months.forEach { (month, transactionsOfMonth) ->
            stickyHeader(key = month.toString(), contentType = "month") {
                MonthHeader(text = formatter.month(month))
            }
            items(
                items = transactionsOfMonth,
                key = { it.id.value },
                contentType = { "transaction" },
            ) { transaction ->
                TransactionRow(transaction = transaction, formatter = formatter)
            }
        }
    }
}

@Composable
private fun MonthHeader(text: String) {
    Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer) {
        Text(
            text = text,
            modifier = Modifier
                .padding(horizontal = Spacing.medium, vertical = Spacing.small)
                .semantics { heading() },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun TransactionRow(transaction: Transaction, formatter: TransactionFormatter) {
    val isIncome = transaction.type == TransactionType.INCOME
    val amountDescription = stringResource(
        if (isIncome) R.string.transactions_income_description else R.string.transactions_expense_description,
        formatter.amount(transaction.amount),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Screen readers read the row as one item.
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = transaction.description, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = formatter.dayAndTime(transaction.date),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(
            text = formatter.signedAmount(transaction),
            modifier = Modifier.semantics { contentDescription = amountDescription },
            color = if (isIncome) ChallengeTheme.extendedColors.income else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

private class TransactionsStateProvider : PreviewParameterProvider<TransactionsState> {
    override val values = sequenceOf(
        TransactionsContent.Loaded(previewTransactions()),
        TransactionsContent.Loading,
        TransactionsContent.Empty,
        TransactionsContent.Failed(TransactionsError.Unavailable),
        TransactionsContent.Failed(TransactionsError.OwnerMismatch),
    ).map { TransactionsState(userName = "Ana López", content = it) }

    private fun previewTransactions() = listOf(
        previewTransaction("1", "Pago de nómina", 1_800_000, TransactionType.INCOME, "2026-01-15T16:00:00Z"),
        previewTransaction("2", "Cafetería", 12_814, TransactionType.EXPENSE, "2026-01-14T01:47:00Z"),
        previewTransaction("3", "Supermercado", 98_050, TransactionType.EXPENSE, "2025-12-28T19:20:00Z"),
    )

    private fun previewTransaction(id: String, description: String, cents: Long, type: TransactionType, date: String) =
        Transaction(TransactionId(id), UserId("user-1"), description, Money(cents), type, Instant.parse(date))
}

@PreviewLightDark
@Composable
private fun TransactionsContentPreview(@PreviewParameter(TransactionsStateProvider::class) state: TransactionsState) {
    ChallengeTheme {
        TransactionsContent(state = state, onIntent = {})
    }
}
