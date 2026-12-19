package com.example.features.notes.presentation.notes

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anatero.kmp.mvi.koin.koinMviViewModel

@Composable
fun NotesScreen(onOpenNote: (String) -> Unit, viewModel: NotesViewModel = koinMviViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotesContent(state, viewModel::handleEvent, onOpenNote)
}

@Composable
private fun NotesContent(state: NotesUiState, onEvent: (NotesUiEvent) -> Unit, onOpenNote: (String) -> Unit) {
    Text(stringResource(Res.string.notes_title), style = MaterialTheme.typography.titleLarge)
    Text(text = state.query, modifier = Modifier.padding(start = 8.dp))
    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
}

@Preview
@Composable
private fun NotesPreview() = AppTheme { Text("Sample note") }
