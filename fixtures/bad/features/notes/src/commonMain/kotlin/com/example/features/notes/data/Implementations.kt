package com.example.features.notes.data

interface NoteRepository

class NoteRepositoryImpl : NoteRepository

class RealNoteRepository : NoteRepository

class DefaultNoteRepository : NoteRepository

class LonelyRepository

interface FeatureLocalDataSource
