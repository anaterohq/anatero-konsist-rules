package com.example.features.board

@KoinViewModel
class LooseViewModel(private val repository: BoardRepository) : MVIViewModel<List<String>, Nothing>() {
    override fun handleEvent(event: Nothing) = Unit
}

@KoinViewModel
class DoorsViewModel : MVIViewModel<DoorsUiState, DoorsUiEvent>() {
    override fun handleEvent(event: DoorsUiEvent) = Unit

    fun refresh() = Unit
}

data class DoorsUiState(val open: Boolean = false)

sealed interface DoorsUiEvent

@KoinViewModel
class EagerViewModel : MVIViewModel<EagerUiState, EagerUiEvent>() {
    private val extra = MutableStateFlow(0)

    init {
        viewModelScope.launch(Dispatchers.IO) { }
    }

    override fun handleEvent(event: EagerUiEvent) {
        if (uiState.value.open) Unit
    }
}

data class EagerUiState(var open: Boolean = false, val items: MutableList<String> = mutableListOf())

class EagerUiEvent

sealed interface StatusUiState

data class TapUiState(val onTap: () -> Unit = {})

data class BodyUiState(val open: Boolean = false) {
    var seen = 0
}
