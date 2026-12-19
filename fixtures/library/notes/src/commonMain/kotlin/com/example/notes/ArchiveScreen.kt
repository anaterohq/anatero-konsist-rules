package com.example.notes

import com.example.notes.domain.SortNotesUseCase

@Composable
fun ArchiveScreen(viewModel: NotesViewModel = NotesViewModel(DefaultNoteRepository(FakeNoteLocalDataSource(emptyList())), SortNotesUseCase())) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ArchiveContent(state)
}

@Composable
private fun ArchiveContent(state: NotesUiState) = Unit
