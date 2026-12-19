package com.example.features.board

import androidx.compose.material.icons.filled.ArrowBack
import com.example.services.api.ApiClient
import com.example.services.board.data.sources.remote.BoardCalls

@Composable
fun BoardScreen(navigator: Navigator, viewModel: DoorsViewModel) {
    val state by viewModel.uiState.collectAsState()
    viewModel.refresh()
    Text("Your board", fontSize = 18.sp, textAlign = TextAlign.Left)
    backStack.add(Route.Board)
}

@Composable
fun OtherScreen() = Unit
