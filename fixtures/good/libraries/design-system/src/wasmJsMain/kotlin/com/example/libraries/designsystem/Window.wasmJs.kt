package com.example.libraries.designsystem

@JsName("window")
private external object Window {
    val innerWidth: Int
}

actual object Clipboard {
    actual fun copy(text: String) = Unit
}
