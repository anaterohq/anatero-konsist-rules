package com.example.libraries.navigation

class Navigator(private val backStack: MutableList<Any>) {
    fun navigate(key: Any) {
        backStack.add(key)
    }
}
