package com.example.notes.hilt

import dagger.Module
import dagger.hilt.InstallIn

@Module
@InstallIn(SingletonComponent::class)
interface NotesHiltModule
