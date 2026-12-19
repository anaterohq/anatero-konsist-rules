package com.example.services.notes.data.repository

import com.example.services.notes.data.sources.remote.NoteRemoteDataSource

interface NoteRepository

@Single(binds = [NoteRepository::class])
class DefaultNoteRepository(private val remote: NoteRemoteDataSource) : NoteRepository
