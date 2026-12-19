package com.example.services.notes.di

import com.example.features.notes.PlainViewModel

@Module
@ComponentScan("com.example")
@Configuration
class WideModule

@Module
class BareModule

@Module
@ComponentScan("com.example.services.notes")
@Configuration
class Notes
