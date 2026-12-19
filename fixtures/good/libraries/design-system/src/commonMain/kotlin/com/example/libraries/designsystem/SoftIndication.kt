package com.example.libraries.designsystem

object SoftIndication : IndicationNodeFactory {
    override fun create(source: InteractionSource): DelegatableNode = Node(source)

    override fun hashCode(): Int = 0
}
