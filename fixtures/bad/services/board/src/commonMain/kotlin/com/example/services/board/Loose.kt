package com.example.services.board

import org.koin.core.component.KoinComponent

class Printer : KoinComponent {
    fun go() {
        println("x")
        GlobalScope.launch { }
    }
}

expect object Clock

interface BoardRemoteDataSource
