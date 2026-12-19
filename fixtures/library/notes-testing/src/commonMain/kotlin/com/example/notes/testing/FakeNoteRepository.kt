package com.example.notes.testing

import com.example.notes.NoteRepository

class FakeNoteRepository(private val titles: List<String> = emptyList()) : NoteRepository {
    override fun titles(): List<String> = titles
}
