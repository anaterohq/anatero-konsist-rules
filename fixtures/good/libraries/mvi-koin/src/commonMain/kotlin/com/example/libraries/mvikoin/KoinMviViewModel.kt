package com.example.libraries.mvikoin

@Composable
inline fun <reified VM : MVIViewModel<*, *>> koinMviViewModel(key: String? = null): VM =
    koinViewModel<VM>(key = key).also { viewModel -> getKoin().getOrNull<MviObserver>()?.let(viewModel::attachObserver) }
