package com.example.notes

interface NoteLocalDataSource {
    fun read(): List<String>
}
