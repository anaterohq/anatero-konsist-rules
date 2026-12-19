package com.example.features.notes.domain

@Factory
class FilterNotesUseCase {
    operator fun invoke(query: String): String = query
}
