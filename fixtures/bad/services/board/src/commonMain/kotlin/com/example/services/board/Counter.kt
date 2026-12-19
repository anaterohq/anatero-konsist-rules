package com.example.services.board

object Counter : Comparator<Int> {
    var calls = 0

    override fun compare(a: Int, b: Int): Int = a - b
}

class Tally {
    companion object {
        var count = 0

        fun bump() = count++
    }
}
