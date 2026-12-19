package com.example.services.api.notes.sources.remote

import com.example.services.api.ExampleApi

interface NoteRemoteDataSource

@Factory(binds = [NoteRemoteDataSource::class])
class DefaultNoteRemoteDataSource(private val api: ExampleApi) : NoteRemoteDataSource
