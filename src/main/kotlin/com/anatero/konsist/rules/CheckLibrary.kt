package com.anatero.konsist.rules

/** Checks the library repository at the path given, strictly: what every library's CI runs, with no exception. */
internal fun main(args: Array<String>) {
    anateroRules {
        strict = true
        library(args.single())
    }.check()
}
