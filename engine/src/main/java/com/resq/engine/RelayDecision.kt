package com.resq.engine

sealed interface RelayDecision {
    /** Original incoming packet, if eligible for local delivery. */
    val local: Packet? get() = null

    class Forward(override val local: Packet, val bytes: ByteArray) : RelayDecision
    data class HopLimitReached(override val local: Packet) : RelayDecision
    object Duplicate : RelayDecision
    data class Invalid(val reason: RejectReason) : RelayDecision
}
