package com.example.notes.domain

class SortNotesUseCase {
    operator fun invoke(titles: List<String>): List<String> = titles.sorted()
}
