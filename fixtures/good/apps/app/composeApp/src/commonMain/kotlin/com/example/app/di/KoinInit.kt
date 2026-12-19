package com.example.app.di

import io.ktor.client.HttpClient
import org.koin.core.annotation.KoinApplication

@KoinApplication
object KoinApp

fun client(): HttpClient = HttpClient()
