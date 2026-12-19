package com.example.notes

class DefaultNoteRepository(private val local: NoteLocalDataSource) : NoteRepository {
    override fun titles(): List<String> = local.read()
}
