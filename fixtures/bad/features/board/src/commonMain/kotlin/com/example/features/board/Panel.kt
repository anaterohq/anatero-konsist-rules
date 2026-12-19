package com.example.features.board

import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BoardPanel() {
    val viewModel: DoorsViewModel = koinViewModel()
    PanelContent(viewModel)
}

@Composable
private fun PanelContent(viewModel: DoorsViewModel) = Unit
