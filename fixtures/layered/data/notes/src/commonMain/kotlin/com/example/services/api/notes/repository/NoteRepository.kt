package com.example.services.api.notes.repository

import com.example.services.api.notes.sources.remote.NoteRemoteDataSource

interface NoteRepository

@Single(binds = [NoteRepository::class])
class DefaultNoteRepository(private val remote: NoteRemoteDataSource) : NoteRepository
