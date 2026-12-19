package com.example.presentation.notes

import com.example.services.api.notes.domain.SortNotesUseCase
import com.example.services.api.notes.repository.NoteRepository

@KoinViewModel
class NotesViewModel(private val notes: NoteRepository, private val sort: SortNotesUseCase) : MVIViewModel<NotesUiState, NotesUiEvent>() {
    override fun handleEvent(event: NotesUiEvent) = Unit
}

data class NotesUiState(val notes: List<String> = emptyList())

sealed interface NotesUiEvent
