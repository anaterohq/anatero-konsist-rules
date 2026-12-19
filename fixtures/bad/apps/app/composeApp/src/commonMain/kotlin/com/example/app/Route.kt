package com.example.app

@Serializable
sealed interface Route {
    data object Board : Route

    @Serializable
    data object Home : Route
}
