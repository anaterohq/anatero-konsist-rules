package com.example.features.notes

import kotlinx.coroutines.CoroutineDispatcher
import org.koin.core.annotation.InjectedParam

@KoinViewModel
class ReportingViewModel(private val analytics: AnalyticsReporter) : MVIViewModel<ReportingUiState, ReportingUiEvent>() {
    override fun handleEvent(event: ReportingUiEvent) = Unit
}

data class ReportingUiState(val open: Boolean = false)

sealed interface ReportingUiEvent

@KoinViewModel
class TitledViewModel(private val title: String) : MVIViewModel<TitledUiState, TitledUiEvent>() {
    override fun handleEvent(event: TitledUiEvent) = Unit
}

data class TitledUiState(val open: Boolean = false)

sealed interface TitledUiEvent

@KoinViewModel
class SourcedViewModel(private val source: NoteLocalDataSource) : MVIViewModel<SourcedUiState, SourcedUiEvent>() {
    override fun handleEvent(event: SourcedUiEvent) = Unit
}

data class SourcedUiState(val open: Boolean = false)

sealed interface SourcedUiEvent

@KoinViewModel
class ProvidedViewModel(private val database: DatabaseProvider) : MVIViewModel<ProvidedUiState, ProvidedUiEvent>() {
    override fun handleEvent(event: ProvidedUiEvent) = Unit
}

data class ProvidedUiState(val open: Boolean = false)

sealed interface ProvidedUiEvent

@KoinViewModel
class OpenedViewModel(
    @InjectedParam private val noteId: String,
    @InjectedParam private val tags: List<String>?,
    private val notes: NoteRepository?,
    private val save: SaveNoteUseCase,
    private val clock: ClockProvider,
    private val dispatcher: CoroutineDispatcher,
    private val io: kotlinx.coroutines.CoroutineDispatcher,
    private val pages: PagedRepository<String>,
) : MVIViewModel<OpenedUiState, OpenedUiEvent>() {
    override fun handleEvent(event: OpenedUiEvent) = Unit
}

data class OpenedUiState(val open: Boolean = false)

sealed interface OpenedUiEvent
