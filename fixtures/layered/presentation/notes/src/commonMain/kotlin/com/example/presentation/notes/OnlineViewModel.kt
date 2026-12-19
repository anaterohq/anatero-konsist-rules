package com.example.presentation.notes

import org.koin.core.annotation.InjectedParam

@KoinViewModel
class OnlineViewModel(@InjectedParam private val noteId: String, private val connectivity: Connectivity) : MVIViewModel<OnlineUiState, OnlineUiEvent>() {
    override fun handleEvent(event: OnlineUiEvent) = Unit
}

data class OnlineUiState(val online: Boolean = true)

sealed interface OnlineUiEvent
