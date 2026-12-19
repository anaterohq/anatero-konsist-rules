package com.example.server

interface NoteRepository

@Single
class PgNoteRepository : NoteRepository

interface MailRemoteDataSource

class ResendMailRemoteDataSource : MailRemoteDataSource

@Single
class SendNoteUseCase(private val notes: NoteRepository, private val mail: MailRemoteDataSource)
