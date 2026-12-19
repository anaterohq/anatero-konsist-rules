package com.example.features.tasks

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anatero.kmp.mvi.koin.koinMviViewModel

@Composable
fun TasksScreen(viewModel: TasksViewModel = koinMviViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ListContent(state)
}

@Composable
private fun ListContent(state: TasksUiState) = Unit
