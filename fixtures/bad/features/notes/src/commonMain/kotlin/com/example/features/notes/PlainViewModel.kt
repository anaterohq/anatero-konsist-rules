package com.example.features.notes

class PlainViewModel : ViewModel()

@KoinViewModel
class GreedyViewModel(private val client: HttpClient, private val source: NoteRemoteDataSource?) : MVIViewModel<Unit, Unit>()

@Suppress("anatero.view-models")
class SuppressedViewModel

class AllowedViewModel
