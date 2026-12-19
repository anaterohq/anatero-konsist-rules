package com.example.services.notes.data.sources.remote

import io.ktor.client.HttpClient

interface NoteRemoteDataSource

@Factory(binds = [NoteRemoteDataSource::class])
class DefaultNoteRemoteDataSource(private val client: HttpClient) : NoteRemoteDataSource
