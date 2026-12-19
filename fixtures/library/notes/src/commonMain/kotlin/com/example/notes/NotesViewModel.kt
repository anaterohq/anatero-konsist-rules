package com.example.notes

import com.example.notes.domain.SortNotesUseCase

class NotesViewModel(
    private val repository: NoteRepository,
    private val sort: SortNotesUseCase,
) : MVIViewModel<NotesUiState, NotesUiEvent>() {
    override fun initialState() = NotesUiState()

    override fun handleEvent(event: NotesUiEvent) {
        if (state.value.titles.isEmpty()) reload()
    }
}

data class NotesUiState(val titles: List<String> = emptyList())

sealed interface NotesUiEvent {
    data object Retry : NotesUiEvent
}
