package com.aleister09.challenge.core.mvi

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MviViewModelTest {
    private val viewModel = CounterViewModel()

    @Test
    fun `starts with the initial state`() {
        assertThat(viewModel.state.value).isEqualTo(CounterState(count = 0))
    }

    @Test
    fun `each intent reduces the current state`() = runTest {
        viewModel.state.test {
            assertThat(awaitItem()).isEqualTo(CounterState(count = 0))

            viewModel.onIntent(CounterIntent.Add(2))
            assertThat(awaitItem()).isEqualTo(CounterState(count = 2))

            viewModel.onIntent(CounterIntent.Add(3))
            assertThat(awaitItem()).isEqualTo(CounterState(count = 5))
        }
    }

    @Test
    fun `changes made at the same time are not lost`() = runTest {
        List(100) {
            launch(Dispatchers.Default) {
                repeat(100) { viewModel.onIntent(CounterIntent.Add(1)) }
            }
        }.joinAll()

        assertThat(viewModel.state.value).isEqualTo(CounterState(count = 10_000))
    }

    @Test
    fun `effects arrive in order`() = runTest {
        viewModel.effects.test {
            viewModel.onIntent(CounterIntent.Finish("first"))
            viewModel.onIntent(CounterIntent.Finish("second"))

            assertThat(awaitItem()).isEqualTo(CounterEffect.Finished("first"))
            assertThat(awaitItem()).isEqualTo(CounterEffect.Finished("second"))
        }
    }

    @Test
    fun `an effect waits until the screen listens`() = runTest {
        viewModel.onIntent(CounterIntent.Finish("early"))

        viewModel.effects.test {
            assertThat(awaitItem()).isEqualTo(CounterEffect.Finished("early"))
        }
    }

    @Test
    fun `an effect is not repeated when the screen listens again`() = runTest {
        viewModel.onIntent(CounterIntent.Finish("once"))
        viewModel.effects.test { awaitItem() }

        viewModel.effects.test { expectNoEvents() }
    }

    private sealed interface CounterIntent {
        data class Add(val amount: Int) : CounterIntent

        data class Finish(val name: String) : CounterIntent
    }

    private data class CounterState(val count: Int)

    private sealed interface CounterEffect {
        data class Finished(val name: String) : CounterEffect
    }

    private class CounterViewModel : MviViewModel<CounterIntent, CounterState, CounterEffect>(CounterState(count = 0)) {
        override fun onIntent(intent: CounterIntent) = when (intent) {
            is CounterIntent.Add -> updateState { it.copy(count = it.count + intent.amount) }
            is CounterIntent.Finish -> sendEffect(CounterEffect.Finished(intent.name))
        }
    }
}
