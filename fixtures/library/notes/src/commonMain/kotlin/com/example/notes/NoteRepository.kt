package com.example.notes

/** The notes, wherever they are kept. */
interface NoteRepository {
    fun titles(): List<String>
}
