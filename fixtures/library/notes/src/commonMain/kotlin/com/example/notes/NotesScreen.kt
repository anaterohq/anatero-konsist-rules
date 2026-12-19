package com.example.notes

@Composable
fun NotesScreen(viewModel: NotesViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotesContent(state, onEvent = viewModel::handleEvent)
}

@Composable
fun NotesContent(state: NotesUiState, onEvent: (NotesUiEvent) -> Unit) = Unit
