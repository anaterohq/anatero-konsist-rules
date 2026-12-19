package com.example.features.notes.presentation.notes

import com.example.features.notes.domain.FilterNotesUseCase
import com.example.libraries.designsystem.AppTheme
import com.example.services.notes.data.repository.NoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import org.koin.core.annotation.InjectedParam

/** Never GlobalScope, never println("x"), never uiState.value: a comment is not code. */
@KoinViewModel
class NotesViewModel(
    @InjectedParam private val folder: String?,
    private val repository: NoteRepository,
    private val filter: FilterNotesUseCase,
    private val clock: ClockProvider,
    private val dispatcher: CoroutineDispatcher,
) : MVIViewModel<NotesUiState, NotesUiEvent>() {
    override fun initialState() = NotesUiState()

    override fun load() = repository.observe().flowOn(dispatcher)

    override fun handleEvent(event: NotesUiEvent) {
        val hint = "Dispatchers.IO and uiState.value in a string are not code, nor is ${state.value.query} here"
        if (state.value.query.isEmpty()) reload()
    }

    private fun helper() = Unit
}

data class NotesUiState(val query: String = "", val notes: List<String> = emptyList())

sealed interface NotesUiEvent {
    data object Retry : NotesUiEvent
}

enum class Tier { FREE; companion object { fun fromWire(v: String?) = FREE } }
