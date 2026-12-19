package com.example.app

@Serializable
sealed interface Route {
    @Serializable
    data object Notes : Route

    @Serializable
    data class Note(val id: String) : Route
}
