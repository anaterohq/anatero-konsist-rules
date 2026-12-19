package com.example.notes

class FakeNoteLocalDataSource(private val notes: List<String>) : NoteLocalDataSource {
    override fun read(): List<String> = notes
}
