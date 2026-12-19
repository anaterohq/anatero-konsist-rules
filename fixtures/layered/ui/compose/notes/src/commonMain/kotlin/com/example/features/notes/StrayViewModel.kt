package com.example.features.notes

@KoinViewModel
class StrayViewModel : MVIViewModel<StrayUiState, StrayUiEvent>() {
    override fun handleEvent(event: StrayUiEvent) = Unit
}

data class StrayUiState(val open: Boolean = false)

sealed interface StrayUiEvent
