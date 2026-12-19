package com.example.notes.koin

import com.example.notes.DefaultNoteRepository
import com.example.notes.NoteRepository
import org.koin.dsl.module

/** How an app that uses Koin wires the notes, in an artifact of its own. */
fun notesModule() = module {
    single<NoteRepository> { DefaultNoteRepository(get()) }
}
