package com.example.features.notes

import com.example.presentation.notes.NotesViewModel
import com.anatero.kmp.mvi.koin.koinMviViewModel

@Composable
fun NotesScreen(onBack: () -> Unit, viewModel: NotesViewModel = koinMviViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotesContent(state, viewModel::handleEvent, onBack)
}

@Composable
private fun NotesContent(state: NotesUiState, onEvent: (NotesUiEvent) -> Unit, onBack: () -> Unit) = Unit
