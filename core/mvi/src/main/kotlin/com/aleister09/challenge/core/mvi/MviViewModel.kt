package com.aleister09.challenge.core.mvi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/** Base of every screen's ViewModel: intents come in, and state and effects come out. */
abstract class MviViewModel<Intent : Any, State : Any, Effect : Any>(initialState: State) : ViewModel() {
    private val mutableState = MutableStateFlow(initialState)
    val state: StateFlow<State> = mutableState.asStateFlow()

    // Unlimited, so that sending an effect never fails or waits when the screen is not listening.
    private val effectChannel = Channel<Effect>(Channel.UNLIMITED)

    /** Things that happen once, like navigating. Each effect reaches a single collector. */
    val effects: Flow<Effect> = effectChannel.receiveAsFlow()

    /** The only way in for what the user does. */
    abstract fun onIntent(intent: Intent)

    /** Replaces the state. [reduce] must be pure, because it runs again when another change gets there first. */
    protected fun updateState(reduce: (State) -> State) = mutableState.update(reduce)

    protected fun sendEffect(effect: Effect) {
        effectChannel.trySend(effect)
    }
}
